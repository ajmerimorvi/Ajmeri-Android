package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.UserProfile
import com.example.feature.auth.AuthRepository
import com.example.feature.auth.PasswordValidationError
import com.example.feature.auth.validateChangePassword
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordsVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationError: PasswordValidationError? = null,
    val submitFailed: Boolean = false,
    val isSuccess: Boolean = false,
)

class ChangePasswordViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun onCurrentPasswordChanged(value: String) {
        _uiState.update {
            it.copy(currentPassword = value, validationError = null, submitFailed = false, isSuccess = false)
        }
    }

    fun onNewPasswordChanged(value: String) {
        _uiState.update {
            it.copy(newPassword = value, validationError = null, submitFailed = false, isSuccess = false)
        }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update {
            it.copy(confirmPassword = value, validationError = null, submitFailed = false, isSuccess = false)
        }
    }

    fun onToggleVisibility() {
        _uiState.update { it.copy(passwordsVisible = !it.passwordsVisible) }
    }

    fun submit(userProfile: UserProfile) {
        val state = _uiState.value
        if (state.isSubmitting) return

        val validationError = validateChangePassword(
            currentPassword = state.currentPassword,
            newPassword = state.newPassword,
            confirmPassword = state.confirmPassword,
        )
        if (validationError != null) {
            _uiState.update { it.copy(validationError = validationError, submitFailed = false, isSuccess = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationError = null, submitFailed = false, isSuccess = false) }
            val result = authRepository.changePassword(
                userProfile = userProfile,
                currentPassword = state.currentPassword,
                newPassword = state.newPassword,
            )
            if (result.isSuccess) {
                _uiState.value = ChangePasswordUiState(isSuccess = true)
            } else {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitFailed = true,
                    )
                }
            }
        }
    }
}
