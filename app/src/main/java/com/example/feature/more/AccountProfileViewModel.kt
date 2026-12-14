package com.example.feature.more

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.IMAGEKIT_PERSON_FOLDER
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.core.media.isValidHttpsPhotoUrl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountProfileUiState(
    val isLoadingProfile: Boolean = true,
    val profile: MemberOwnProfile? = null,
    val profileLoadError: String? = null,
    val isUploadingPhoto: Boolean = false,
    val isSavingPhoto: Boolean = false,
    val photoError: String? = null,
) {
    val isPhotoBusy: Boolean get() = isUploadingPhoto || isSavingPhoto
}

class AccountProfileViewModel(
    private val repository: AccountProfileRepository = AccountProfileRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountProfileUiState())
    val uiState: StateFlow<AccountProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingProfile = true, profileLoadError = null) }
            repository.getMyMemberProfile().fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            profile = profile,
                            profileLoadError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            profileLoadError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun uploadProfilePhoto(
        context: Context,
        uri: Uri,
        strings: AppStrings,
        onPhotoChanged: () -> Unit,
    ) {
        if (_uiState.value.isPhotoBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true, photoError = null) }
            photoUploadService.uploadImageToFolder(
                context = context,
                uri = uri,
                folder = IMAGEKIT_PERSON_FOLDER,
            ).fold(
                onSuccess = { uploadedUrl ->
                    if (!isValidHttpsPhotoUrl(uploadedUrl)) {
                        _uiState.update {
                            it.copy(
                                isUploadingPhoto = false,
                                photoError = strings.photoErrUploadFailed,
                            )
                        }
                        return@launch
                    }
                    _uiState.update { it.copy(isUploadingPhoto = false, isSavingPhoto = true) }
                    repository.setMyPersonPhoto(uploadedUrl).fold(
                        onSuccess = {
                            _uiState.update { it.copy(isSavingPhoto = false, photoError = null) }
                            reloadProfileSilently()
                            onPhotoChanged()
                        },
                        onFailure = { saveErr ->
                            _uiState.update {
                                it.copy(
                                    isSavingPhoto = false,
                                    photoError = formatCleanSupabaseError(saveErr),
                                )
                            }
                        },
                    )
                },
                onFailure = { uploadErr ->
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            photoError = formatPhotoUploadError(uploadErr, strings),
                        )
                    }
                },
            )
        }
    }

    fun removeProfilePhoto(onPhotoChanged: () -> Unit) {
        if (_uiState.value.isPhotoBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPhoto = true, photoError = null) }
            repository.setMyPersonPhoto(null).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSavingPhoto = false, photoError = null) }
                    reloadProfileSilently()
                    onPhotoChanged()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingPhoto = false,
                            photoError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    private suspend fun reloadProfileSilently() {
        repository.getMyMemberProfile().onSuccess { refreshed ->
            _uiState.update { it.copy(profile = refreshed, profileLoadError = null) }
        }
    }
}
