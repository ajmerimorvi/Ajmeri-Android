package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushNotificationTypes
import com.example.core.push.PushNotificationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PushPreferencesUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val saveError: String? = null,
    val pushEnabled: Boolean = true,
    val mutedTypes: Set<String> = emptySet(),
    val deviceCount: Int = 0,
    val thisDeviceRegistered: Boolean = false,
) {
    fun isTypeEnabled(type: String): Boolean = type !in mutedTypes
}

class PushPreferencesViewModel(
    private val repository: PushNotificationsRepository = PushNotificationsRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(PushPreferencesUiState())
    val uiState: StateFlow<PushPreferencesUiState> = _uiState.asStateFlow()

    init {
        loadStatus()
    }

    fun loadStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null, saveError = null) }
            val token = PushNotificationHelper.fetchCurrentFcmToken().orEmpty()
            repository.getPushStatus(token).fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = null,
                            pushEnabled = status.effectivePushEnabled,
                            mutedTypes = status.effectiveMutedTypes,
                            deviceCount = status.deviceCount ?: 0,
                            thisDeviceRegistered = status.thisDeviceRegistered == true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun onToggleMaster(enabled: Boolean) {
        val current = _uiState.value
        if (current.isLoading || current.isSaving) return
        savePreferences(
            newPushEnabled = enabled,
            newMutedTypes = current.mutedTypes,
            ensureDeviceRegistered = enabled && !current.thisDeviceRegistered,
        )
    }

    fun onToggleType(type: String, enabled: Boolean) {
        if (type !in PushNotificationTypes.ALLOWED_MUTABLE_TYPES) return
        val current = _uiState.value
        if (current.isLoading || current.isSaving) return
        val nextMuted = if (enabled) {
            current.mutedTypes - type
        } else {
            current.mutedTypes + type
        }
        savePreferences(
            newPushEnabled = current.pushEnabled,
            newMutedTypes = nextMuted,
            ensureDeviceRegistered = false,
        )
    }

    private fun savePreferences(
        newPushEnabled: Boolean,
        newMutedTypes: Set<String>,
        ensureDeviceRegistered: Boolean,
    ) {
        val previous = _uiState.value
        val sanitized = PushNotificationTypes.sanitizeMutedTypes(newMutedTypes).toSet()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    saveError = null,
                    pushEnabled = newPushEnabled,
                    mutedTypes = sanitized,
                )
            }

            if (ensureDeviceRegistered) {
                val token = PushNotificationHelper.fetchCurrentFcmToken()
                if (!token.isNullOrBlank()) {
                    repository.registerDevice(token).onSuccess {
                        _uiState.update { it.copy(thisDeviceRegistered = true) }
                    }
                }
            }

            repository.setPushPreferences(
                pushEnabled = newPushEnabled,
                mutedTypes = sanitized,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, saveError = null) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            pushEnabled = previous.pushEnabled,
                            mutedTypes = previous.mutedTypes,
                            saveError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }
}
