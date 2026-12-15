package com.example.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.SupabaseConfig
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.model.UserProfile
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushNotificationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class LoginMode {
    MEMBER,
    ADMIN,
}

sealed interface AuthSessionState {
    data object Checking : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val profile: UserProfile) : AuthSessionState
}

enum class LoginErrorType {
    EMPTY_IDENTIFIER,
    EMPTY_EMAIL,
    INVALID_EMAIL,
    EMPTY_PASSWORD,
    CONFIG_MISSING,
    PROFILE_ROLE_MISSING,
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
    val errorDetail: String? = null,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val pushRepository: PushNotificationsRepository = PushNotificationsRepository(),
) : ViewModel() {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Checking)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _formState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = _formState.asStateFlow()

    init {
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            val profile = authRepository.restoreSession()
            _sessionState.value = if (profile != null) {
                AuthSessionState.Authenticated(profile)
            } else {
                AuthSessionState.Unauthenticated
            }
        }
    }

    fun onModeSelected(mode: LoginMode) {
        _formState.update {
            it.copy(
                mode = mode,
                errorType = null,
                errorDetail = null,
            )
        }
    }

    fun onIdentifierChanged(value: String) {
        _formState.update { it.copy(identifier = value, errorType = null, errorDetail = null) }
    }

    fun onEmailChanged(value: String) {
        _formState.update { it.copy(email = value, errorType = null, errorDetail = null) }
    }

    fun onPasswordChanged(value: String) {
        _formState.update { it.copy(password = value, errorType = null, errorDetail = null) }
    }

    fun onTogglePasswordVisibility() {
        _formState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitLogin() {
        val state = _formState.value
        if (state.isSubmitting) return

        val validationError = validate(state)
        if (validationError != null) {
            _formState.update { it.copy(errorType = validationError, errorDetail = null) }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, errorType = null, errorDetail = null) }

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
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            password = "",
                            errorType = null,
                            errorDetail = null,
                        )
                    }
                    _sessionState.value = AuthSessionState.Authenticated(profile)
                },
                onFailure = { error ->
                    val mappedType = when (error) {
                        is SupabaseNotConfiguredException -> LoginErrorType.CONFIG_MISSING
                        is ProfileRoleVerificationException -> LoginErrorType.PROFILE_ROLE_MISSING
                        is LoginOriginNotAllowedException -> LoginErrorType.ORIGIN_NOT_ALLOWED
                        else -> LoginErrorType.GENERIC
                    }
                    val detail = if (mappedType == LoginErrorType.GENERIC) {
                        formatCleanSupabaseError(error)
                    } else {
                        null
                    }
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            errorType = mappedType,
                            errorDetail = detail,
                        )
                    }
                },
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val fcmToken = withTimeoutOrNull(3_000L) {
                PushNotificationHelper.fetchCurrentFcmToken()
            }
            if (!fcmToken.isNullOrBlank()) {
                withTimeoutOrNull(4_000L) {
                    pushRepository.unregisterDevice(fcmToken)
                }
            }
            authRepository.signOut()
            _formState.update {
                it.copy(
                    password = "",
                    isSubmitting = false,
                    errorType = null,
                    errorDetail = null,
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
    }
}

fun LoginFormState.resolveErrorMessage(strings: AppStrings): String? = when (errorType) {
    null -> null
    LoginErrorType.EMPTY_IDENTIFIER -> strings.errorEmptyIdentifier
    LoginErrorType.EMPTY_EMAIL -> strings.errorEmptyEmail
    LoginErrorType.INVALID_EMAIL -> strings.errorInvalidEmail
    LoginErrorType.EMPTY_PASSWORD -> strings.errorEmptyPassword
    LoginErrorType.CONFIG_MISSING -> strings.errorConfigMissing
    LoginErrorType.PROFILE_ROLE_MISSING -> strings.errorProfileRoleMissing
    LoginErrorType.ORIGIN_NOT_ALLOWED -> strings.errorLoginOriginNotAllowed
    LoginErrorType.GENERIC -> errorDetail?.takeIf { it.isNotBlank() } ?: strings.errorLoginFailed
}
