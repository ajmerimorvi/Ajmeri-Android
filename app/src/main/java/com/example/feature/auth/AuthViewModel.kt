package com.example.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.SupabaseConfig
import com.example.core.i18n.AppStrings
import com.example.core.model.UserProfile
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushNotificationsRepository
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

const val SESSION_REVERIFY_INTERVAL_MS = 5L * 60L * 1000L

enum class LoginMode {
    MEMBER,
    ADMIN,
}

sealed interface AuthSessionState {
    data object Checking : AuthSessionState
    data object Reconnecting : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val profile: UserProfile) : AuthSessionState
}

enum class LoginErrorType {
    EMPTY_IDENTIFIER,
    EMPTY_EMAIL,
    INVALID_EMAIL,
    EMPTY_PASSWORD,
    CONFIG_MISSING,
    ORIGIN_NOT_ALLOWED,
    GENERIC,
}

data class LoginFormState(
    val mode: LoginMode = LoginMode.MEMBER,
    val identifier: String = "",
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorType: LoginErrorType? = null,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
)

data class ForgotPasswordUiState(
    val isDialogVisible: Boolean = false,
    val email: String = "",
    val isSubmitting: Boolean = false,
    val validationError: LoginErrorType? = null,
    val showNeutralSuccess: Boolean = false,
)

data class PasswordRecoveryUiState(
    val isActive: Boolean = false,
    val isEstablishingSession: Boolean = false,
    val isLinkInvalid: Boolean = false,
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationError: PasswordValidationError? = null,
    val submitFailed: Boolean = false,
    val isSuccess: Boolean = false,
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val pushRepository: PushNotificationsRepository = PushNotificationsRepository(),
    private val isNetworkAvailable: () -> Boolean = { true },
    private val autoStart: Boolean = true,
) : ViewModel() {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Checking)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _formState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = _formState.asStateFlow()

    private val _sessionEndedBanner = MutableStateFlow(false)
    val sessionEndedBanner: StateFlow<Boolean> = _sessionEndedBanner.asStateFlow()

    private val _sessionEndReason = MutableStateFlow<SessionEndReason?>(null)
    val sessionEndReason: StateFlow<SessionEndReason?> = _sessionEndReason.asStateFlow()

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _recoveryState = MutableStateFlow(PasswordRecoveryUiState())
    val recoveryState: StateFlow<PasswordRecoveryUiState> = _recoveryState.asStateFlow()

    private val reverifyMutex = Mutex()
    private val restoreMutex = Mutex()
    private var reconnectRetryJob: Job? = null
    private var reconnectAttemptIndex = 0
    @Volatile
    private var isUserInitiatedSignOut = false

    private var networkCheckProvider: () -> Boolean = isNetworkAvailable

    init {
        if (autoStart) {
            observeSupabaseSessionStatus()
            restoreSession()
        }
    }

    fun setNetworkAvailabilityProvider(provider: () -> Boolean) {
        networkCheckProvider = provider
    }

    private fun observeSupabaseSessionStatus() {
        val statusFlow = authRepository.observeSessionStatus() ?: return
        viewModelScope.launch {
            statusFlow.collect { status ->
                when (status) {
                    is SessionStatus.NotAuthenticated -> {
                        if (_sessionState.value is AuthSessionState.Authenticated &&
                            !isUserInitiatedSignOut &&
                            !_recoveryState.value.isActive
                        ) {
                            _sessionEndReason.value = SessionEndReason.SIGNED_OUT_ELSEWHERE
                            _sessionEndedBanner.value = true
                            _sessionState.value = AuthSessionState.Unauthenticated
                        }
                    }
                    is SessionStatus.RefreshFailure -> {
                        // Refresh failures from network/server errors are transient: stay signed in.
                    }
                    is SessionStatus.Authenticated -> {
                        if (_sessionState.value is AuthSessionState.Reconnecting) {
                            retryRestoreSession()
                        }
                    }
                    SessionStatus.Initializing -> Unit
                }
            }
        }
    }

    internal fun restoreSession() {
        viewModelScope.launch {
            restoreSessionOnce()
        }
    }

    private suspend fun restoreSessionOnce() {
        restoreMutex.withLock {
            when (val result = authRepository.restoreSessionResult()) {
                is SessionRestoreResult.Authenticated -> {
                    cancelReconnectBackoff()
                    _sessionState.value = AuthSessionState.Authenticated(result.profile)
                }
                SessionRestoreResult.NoSession -> {
                    cancelReconnectBackoff()
                    _sessionState.value = AuthSessionState.Unauthenticated
                }
                is SessionRestoreResult.Invalid -> {
                    cancelReconnectBackoff()
                    _sessionEndReason.value = result.endReason
                    _sessionEndedBanner.value = true
                    _sessionState.value = AuthSessionState.Unauthenticated
                }
                is SessionRestoreResult.TransientError -> {
                    _sessionState.value = AuthSessionState.Reconnecting
                    scheduleReconnectRetry()
                }
            }
        }
    }

    private fun scheduleReconnectRetry() {
        reconnectRetryJob?.cancel()
        val delayMs = RECONNECT_BACKOFF_MS[reconnectAttemptIndex.coerceAtMost(RECONNECT_BACKOFF_MS.lastIndex)]
        reconnectAttemptIndex = (reconnectAttemptIndex + 1).coerceAtMost(RECONNECT_BACKOFF_MS.lastIndex)
        reconnectRetryJob = viewModelScope.launch {
            delay(delayMs)
            if (_sessionState.value is AuthSessionState.Reconnecting) {
                restoreSessionOnce()
            }
        }
    }

    private fun cancelReconnectBackoff() {
        reconnectRetryJob?.cancel()
        reconnectRetryJob = null
        reconnectAttemptIndex = 0
    }

    fun retryRestoreSession() {
        cancelReconnectBackoff()
        if (_sessionState.value is AuthSessionState.Reconnecting || _sessionState.value is AuthSessionState.Checking) {
            _sessionState.value = AuthSessionState.Reconnecting
            restoreSession()
        }
    }

    fun onNetworkAvailable() {
        if (_sessionState.value is AuthSessionState.Reconnecting) {
            retryRestoreSession()
        }
    }

    fun onAppResumed() {
        when (_sessionState.value) {
            is AuthSessionState.Reconnecting -> retryRestoreSession()
            is AuthSessionState.Authenticated -> reverifyCurrentSession()
            else -> Unit
        }
    }

    fun onSignInAgainFromReconnecting() {
        cancelReconnectBackoff()
        viewModelScope.launch {
            isUserInitiatedSignOut = true
            try {
                authRepository.signOutLocally()
            } finally {
                isUserInitiatedSignOut = false
            }
            _sessionEndedBanner.value = false
            _sessionEndReason.value = null
            _sessionState.value = AuthSessionState.Unauthenticated
        }
    }

    /**
     * Re-verifies the active session against `get_my_profile` / `profiles`.
     * Skips when offline, refreshes expiring tokens first, and never signs out on transient errors.
     * If a previously valid session becomes definitively invalid, signs out locally and raises the banner.
     */
    fun reverifyCurrentSession() {
        val current = _sessionState.value as? AuthSessionState.Authenticated ?: return
        if (!networkCheckProvider()) return
        viewModelScope.launch {
            reverifyMutex.withLock {
                if (_sessionState.value !is AuthSessionState.Authenticated) return@withLock
                if (!networkCheckProvider()) return@withLock

                val refreshResult = authRepository.refreshSessionIfExpiringSoon(TOKEN_EXPIRY_REFRESH_THRESHOLD_MS)
                val refreshErr = refreshResult.exceptionOrNull()
                if (refreshErr != null) {
                    if (isDefiniteAuthRejection(refreshErr)) {
                        authRepository.signOutLocally()
                        _sessionEndReason.value = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED
                        _sessionEndedBanner.value = true
                        _sessionState.value = AuthSessionState.Unauthenticated
                    }
                    // Transient refresh failure: keep user signed in.
                    return@withLock
                }

                when (val result = authRepository.verifyActiveSession()) {
                    is ProfileVerificationResult.Valid -> {
                        if (result.profile != current.profile) {
                            _sessionState.value = AuthSessionState.Authenticated(result.profile)
                        }
                    }
                    is ProfileVerificationResult.TransientError -> {
                        // Never sign the user out on network or transient errors.
                    }
                    is ProfileVerificationResult.Invalid -> {
                        authRepository.signOutLocally()
                        _sessionEndReason.value = result.endReason
                        _sessionEndedBanner.value = true
                        _sessionState.value = AuthSessionState.Unauthenticated
                    }
                }
            }
        }
    }

    fun dismissSessionEndedBanner() {
        _sessionEndedBanner.value = false
        _sessionEndReason.value = null
    }

    fun onModeSelected(mode: LoginMode) {
        _formState.update {
            it.copy(
                mode = mode,
                password = "",
                passwordVisible = false,
                errorType = null,
            )
        }
    }

    fun onIdentifierChanged(value: String) {
        _formState.update { it.copy(identifier = value, errorType = null) }
    }

    fun onEmailChanged(value: String) {
        _formState.update { it.copy(email = value, errorType = null) }
    }

    fun onPasswordChanged(value: String) {
        _formState.update { it.copy(password = value, errorType = null) }
    }

    fun onTogglePasswordVisibility() {
        _formState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitLogin() {
        val state = _formState.value
        if (state.isSubmitting) return

        val validationError = validate(state)
        if (validationError != null) {
            _formState.update { it.copy(errorType = validationError) }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, errorType = null) }

            val result = when (state.mode) {
                LoginMode.MEMBER -> authRepository.signInMember(
                    identifier = state.identifier,
                    password = state.password,
                )
                LoginMode.ADMIN -> authRepository.signInAdmin(
                    email = state.email,
                    password = state.password,
                )
            }

            result.fold(
                onSuccess = { profile ->
                    _sessionEndedBanner.value = false
                    _sessionEndReason.value = null
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            password = "",
                            errorType = null,
                        )
                    }
                    _sessionState.value = AuthSessionState.Authenticated(profile)
                },
                onFailure = { error ->
                    val mappedType = when (error) {
                        is SupabaseNotConfiguredException -> LoginErrorType.CONFIG_MISSING
                        is LoginOriginNotAllowedException -> LoginErrorType.ORIGIN_NOT_ALLOWED
                        // Always generic — never reveal whether an account exists.
                        else -> LoginErrorType.GENERIC
                    }
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            errorType = mappedType,
                        )
                    }
                },
            )
        }
    }

    // ---- Forgot password (Admin/Super Admin email only) ----

    fun openForgotPasswordDialog() {
        _forgotPasswordState.value = ForgotPasswordUiState(
            isDialogVisible = true,
            email = _formState.value.email.trim(),
        )
    }

    fun dismissForgotPasswordDialog() {
        _forgotPasswordState.value = ForgotPasswordUiState()
    }

    fun onForgotPasswordEmailChanged(value: String) {
        _forgotPasswordState.update {
            it.copy(email = value, validationError = null, showNeutralSuccess = false)
        }
    }

    fun submitForgotPassword() {
        val state = _forgotPasswordState.value
        if (state.isSubmitting) return
        val trimmed = state.email.trim()
        val error = when {
            trimmed.isEmpty() -> LoginErrorType.EMPTY_EMAIL
            !EMAIL_REGEX.matches(trimmed) -> LoginErrorType.INVALID_EMAIL
            !SupabaseConfig.isConfigured -> LoginErrorType.CONFIG_MISSING
            else -> null
        }
        if (error != null) {
            _forgotPasswordState.update { it.copy(validationError = error) }
            return
        }

        viewModelScope.launch {
            _forgotPasswordState.update { it.copy(isSubmitting = true, validationError = null) }
            authRepository.sendPasswordResetEmail(trimmed)
            // Always show the exact same neutral success message.
            _forgotPasswordState.update {
                it.copy(
                    isSubmitting = false,
                    showNeutralSuccess = true,
                    validationError = null,
                )
            }
        }
    }

    // ---- Password recovery link -> Set new password ----

    fun handleRecoveryLink(rawUrl: String) {
        val parsed = parsePasswordRecoveryUrl(rawUrl)
        if (parsed == null) {
            _recoveryState.value = PasswordRecoveryUiState(
                isActive = true,
                isLinkInvalid = true,
            )
            return
        }

        viewModelScope.launch {
            _recoveryState.value = PasswordRecoveryUiState(
                isActive = true,
                isEstablishingSession = true,
            )
            val result = authRepository.establishRecoverySession(parsed)
            _recoveryState.value = if (result.isSuccess) {
                PasswordRecoveryUiState(isActive = true)
            } else {
                PasswordRecoveryUiState(
                    isActive = true,
                    isLinkInvalid = true,
                )
            }
        }
    }

    fun onRecoveryNewPasswordChanged(value: String) {
        _recoveryState.update {
            it.copy(newPassword = value, validationError = null, submitFailed = false)
        }
    }

    fun onRecoveryConfirmPasswordChanged(value: String) {
        _recoveryState.update {
            it.copy(confirmPassword = value, validationError = null, submitFailed = false)
        }
    }

    fun onToggleRecoveryPasswordVisibility() {
        _recoveryState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitRecoveredPassword() {
        val state = _recoveryState.value
        if (state.isSubmitting || state.isEstablishingSession || state.isLinkInvalid) return

        val validationError = validateNewPassword(state.newPassword, state.confirmPassword)
        if (validationError != null) {
            _recoveryState.update { it.copy(validationError = validationError) }
            return
        }

        viewModelScope.launch {
            _recoveryState.update { it.copy(isSubmitting = true, validationError = null, submitFailed = false) }
            val result = authRepository.updateRecoveredPassword(state.newPassword)
            if (result.isSuccess) {
                _recoveryState.update {
                    it.copy(
                        isSubmitting = false,
                        newPassword = "",
                        confirmPassword = "",
                        isSuccess = true,
                    )
                }
            } else {
                _recoveryState.update {
                    it.copy(
                        isSubmitting = false,
                        submitFailed = true,
                    )
                }
            }
        }
    }

    fun closeRecoveryFlow(signOutIfIncomplete: Boolean = true) {
        val wasSuccess = _recoveryState.value.isSuccess
        _recoveryState.value = PasswordRecoveryUiState()
        viewModelScope.launch {
            if (wasSuccess) {
                val profile = authRepository.restoreSession()
                _sessionState.value = if (profile != null) {
                    AuthSessionState.Authenticated(profile)
                } else {
                    AuthSessionState.Unauthenticated
                }
            } else if (signOutIfIncomplete && _sessionState.value !is AuthSessionState.Authenticated) {
                authRepository.signOutLocally()
            }
        }
    }

    fun signOut() {
        cancelReconnectBackoff()
        viewModelScope.launch {
            isUserInitiatedSignOut = true
            try {
                val fcmToken = withTimeoutOrNull(3_000L) {
                    PushNotificationHelper.fetchCurrentFcmToken()
                }
                if (!fcmToken.isNullOrBlank()) {
                    withTimeoutOrNull(4_000L) {
                        pushRepository.unregisterDevice(fcmToken)
                    }
                }
                authRepository.signOut()
            } finally {
                isUserInitiatedSignOut = false
            }
            _sessionEndedBanner.value = false
            _sessionEndReason.value = null
            _formState.update {
                it.copy(
                    password = "",
                    isSubmitting = false,
                    errorType = null,
                )
            }
            _sessionState.value = AuthSessionState.Unauthenticated
        }
    }

    private fun validate(state: LoginFormState): LoginErrorType? {
        when (state.mode) {
            LoginMode.MEMBER -> {
                if (state.identifier.trim().isEmpty()) return LoginErrorType.EMPTY_IDENTIFIER
            }
            LoginMode.ADMIN -> {
                val trimmedEmail = state.email.trim()
                if (trimmedEmail.isEmpty()) return LoginErrorType.EMPTY_EMAIL
                if (!EMAIL_REGEX.matches(trimmedEmail)) return LoginErrorType.INVALID_EMAIL
            }
        }
        if (state.password.isEmpty()) return LoginErrorType.EMPTY_PASSWORD
        return null
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        internal val RECONNECT_BACKOFF_MS = listOf(2_000L, 5_000L, 10_000L, 30_000L)
    }
}

fun LoginFormState.resolveErrorMessage(strings: AppStrings): String? = when (errorType) {
    null -> null
    LoginErrorType.EMPTY_IDENTIFIER -> strings.errorEmptyIdentifier
    LoginErrorType.EMPTY_EMAIL -> strings.errorEmptyEmail
    LoginErrorType.INVALID_EMAIL -> strings.errorInvalidEmail
    LoginErrorType.EMPTY_PASSWORD -> strings.errorEmptyPassword
    LoginErrorType.CONFIG_MISSING -> strings.errorConfigMissing
    LoginErrorType.ORIGIN_NOT_ALLOWED -> strings.errorLoginOriginNotAllowed
    LoginErrorType.GENERIC -> strings.errorLoginGeneric
}

fun PasswordValidationError.resolveMessage(strings: AppStrings): String = when (this) {
    PasswordValidationError.CURRENT_REQUIRED -> strings.errorCurrentPasswordRequired
    PasswordValidationError.LENGTH_OUT_OF_RANGE -> strings.errorPasswordLengthRange
    PasswordValidationError.MISMATCH -> strings.errorPasswordMismatch
}
