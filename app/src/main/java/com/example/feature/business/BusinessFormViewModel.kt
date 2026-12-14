package com.example.feature.business

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.IMAGEKIT_BUSINESS_LOGOS_FOLDER
import com.example.core.media.IMAGEKIT_BUSINESS_PHOTOS_FOLDER
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BusinessFormValidationError {
    NAME_GU_REQUIRED,
    NAME_EN_REQUIRED,
    ACTIVITIES_REQUIRED,
    CONTACT_REQUIRED,
    INVALID_PHONE,
    INVALID_WHATSAPP,
    INVALID_PINCODE,
    INVALID_MAP_URL,
    INVALID_WEBSITE,
    INVALID_YEAR,
    NO_CHANGES;

    fun message(strings: AppStrings): String = when (this) {
        NAME_GU_REQUIRED -> strings.businessErrNameGuRequired
        NAME_EN_REQUIRED -> strings.businessErrNameEnRequired
        ACTIVITIES_REQUIRED -> strings.businessErrActivitiesRequired
        CONTACT_REQUIRED -> strings.businessErrContactRequired
        INVALID_PHONE -> strings.businessErrInvalidPhone
        INVALID_WHATSAPP -> strings.businessErrInvalidWhatsapp
        INVALID_PINCODE -> strings.businessErrInvalidPincode
        INVALID_MAP_URL -> strings.businessErrInvalidMapUrl
        INVALID_WEBSITE -> strings.businessErrInvalidWebsite
        INVALID_YEAR -> String.format(strings.businessErrInvalidYearFormat, currentCalendarYear())
        NO_CHANGES -> strings.businessErrNoChanges
    }
}

sealed interface BusinessFormMode {
    data object Create : BusinessFormMode
    data class Edit(
        val businessId: String,
        val isAdminEdit: Boolean = false,
    ) : BusinessFormMode
}

data class BusinessFormUiState(
    val mode: BusinessFormMode = BusinessFormMode.Create,
    val form: BusinessFormData = BusinessFormData(),
    val originalForm: BusinessFormData? = null,
    val taxonomy: BusinessTaxonomy? = null,
    val isLoadingTaxonomy: Boolean = false,
    val taxonomyError: String? = null,
    val isUploadingLogo: Boolean = false,
    val isUploadingPhotos: Boolean = false,
    val mediaError: String? = null,
    val validationError: BusinessFormValidationError? = null,
    val submitError: String? = null,
    val isSubmitting: Boolean = false,
) {
    val isEditMode: Boolean get() = mode is BusinessFormMode.Edit
    val isUploadingAnyMedia: Boolean get() = isUploadingLogo || isUploadingPhotos
}

class BusinessFormViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusinessFormUiState())
    val uiState: StateFlow<BusinessFormUiState> = _uiState.asStateFlow()

    fun startCreate() {
        val currentTaxonomy = _uiState.value.taxonomy
        val defaultCategoryId = currentTaxonomy?.categories?.firstOrNull()?.id.orEmpty()
        _uiState.value = BusinessFormUiState(
            mode = BusinessFormMode.Create,
            form = BusinessFormData(
                categoryId = defaultCategoryId,
                workLocation = DEFAULT_WORK_LOCATION,
            ),
            originalForm = null,
            taxonomy = currentTaxonomy,
        )
        loadTaxonomy(forceRefresh = false)
    }

    fun startEdit(
        businessId: String,
        detail: BusinessListingDetail,
        isAdminEdit: Boolean = false,
    ) {
        val mapped = BusinessFormData.fromDetail(detail)
        val currentTaxonomy = _uiState.value.taxonomy
        _uiState.value = BusinessFormUiState(
            mode = BusinessFormMode.Edit(businessId = businessId, isAdminEdit = isAdminEdit),
            form = mapped,
            originalForm = mapped,
            taxonomy = currentTaxonomy,
        )
        loadTaxonomy(forceRefresh = false)
    }

    fun startEditFromMyListing(item: MyBusinessListingItem) {
        val businessId = item.id.orEmpty().trim()
        val mapped = BusinessFormData.fromMyListing(item)
        val currentTaxonomy = _uiState.value.taxonomy
        _uiState.value = BusinessFormUiState(
            mode = BusinessFormMode.Edit(businessId = businessId, isAdminEdit = false),
            form = mapped,
            originalForm = mapped,
            taxonomy = currentTaxonomy,
        )
        loadTaxonomy(forceRefresh = false)
    }

    fun loadTaxonomy(forceRefresh: Boolean = false) {
        if (_uiState.value.isLoadingTaxonomy && !forceRefresh) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoadingTaxonomy = true,
                    taxonomyError = null,
                )
            }
            repository.getBusinessTaxonomy(forceRefresh = forceRefresh).fold(
                onSuccess = { taxonomy ->
                    _uiState.update { state ->
                        val updatedForm = if (!state.isEditMode && state.form.categoryId.isBlank()) {
                            state.form.copy(
                                categoryId = taxonomy.categories.firstOrNull()?.id.orEmpty(),
                            )
                        } else {
                            state.form
                        }
                        state.copy(
                            taxonomy = taxonomy,
                            isLoadingTaxonomy = false,
                            taxonomyError = null,
                            form = updatedForm,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoadingTaxonomy = false,
                            taxonomyError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun updateForm(transform: (BusinessFormData) -> BusinessFormData) {
        _uiState.update {
            it.copy(
                form = transform(it.form),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun toggleActivity(activityId: String) {
        val cleanId = activityId.trim()
        if (cleanId.isEmpty()) return
        updateForm { current ->
            val currentList = current.cleanActivities
            val nextList = if (cleanId in currentList) {
                currentList.filterNot { it == cleanId }
            } else {
                currentList + cleanId
            }
            current.copy(listingActivities = nextList)
        }
    }

    fun selectCategory(categoryId: String) {
        val cleanId = categoryId.trim()
        updateForm { current ->
            val changed = !current.categoryId.equals(cleanId, ignoreCase = false)
            current.copy(
                categoryId = cleanId,
                subCategory = if (changed) "" else current.subCategory,
            )
        }
    }

    fun selectWorkLocation(workLocationId: String) {
        val cleanId = workLocationId.trim().ifEmpty { DEFAULT_WORK_LOCATION }
        updateForm { current ->
            current.copy(workLocation = cleanId)
        }
    }

    fun uploadLogo(
        context: Context,
        uri: Uri,
        strings: AppStrings,
    ) {
        if (_uiState.value.isUploadingAnyMedia) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingLogo = true, mediaError = null) }
            photoUploadService.uploadImageToFolder(
                context = context,
                uri = uri,
                folder = IMAGEKIT_BUSINESS_LOGOS_FOLDER,
            ).fold(
                onSuccess = { url ->
                    _uiState.update { state ->
                        state.copy(
                            isUploadingLogo = false,
                            mediaError = null,
                            form = state.form.copy(logoUrl = url),
                            validationError = null,
                            submitError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            isUploadingLogo = false,
                            mediaError = formatPhotoUploadError(err, strings),
                        )
                    }
                },
            )
        }
    }

    fun removeLogo() {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(logoUrl = ""),
                mediaError = null,
                validationError = null,
                submitError = null,
            )
        }
    }

    fun uploadPhotos(
        context: Context,
        uris: List<Uri>,
        strings: AppStrings,
    ) {
        if (uris.isEmpty() || _uiState.value.isUploadingAnyMedia) return
        val existingPhotos = capBusinessPhotoList(_uiState.value.form.photoUrls)
        val remainingSlots = (MAX_BUSINESS_PHOTOS - existingPhotos.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            _uiState.update { it.copy(mediaError = strings.businessErrMaxPhotos) }
            return
        }

        val exceeded = uris.size > remainingSlots
        val urisToUpload = uris.take(remainingSlots)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingPhotos = true,
                    mediaError = if (exceeded) strings.businessErrMaxPhotos else null,
                )
            }
            var firstError: String? = if (exceeded) strings.businessErrMaxPhotos else null
            val uploadedUrls = mutableListOf<String>()

            for (uri in urisToUpload) {
                photoUploadService.uploadImageToFolder(
                    context = context,
                    uri = uri,
                    folder = IMAGEKIT_BUSINESS_PHOTOS_FOLDER,
                ).fold(
                    onSuccess = { url ->
                        uploadedUrls.add(url)
                    },
                    onFailure = { err ->
                        if (firstError == null) {
                            firstError = formatPhotoUploadError(err, strings)
                        }
                    },
                )
            }

            _uiState.update { state ->
                val (merged, hitLimit) = enforceBusinessPhotoLimit(
                    existing = state.form.photoUrls,
                    added = uploadedUrls,
                    maxPhotos = MAX_BUSINESS_PHOTOS,
                )
                state.copy(
                    isUploadingPhotos = false,
                    form = state.form.copy(photoUrls = merged),
                    mediaError = firstError ?: if (hitLimit) strings.businessErrMaxPhotos else null,
                    validationError = null,
                    submitError = null,
                )
            }
        }
    }

    fun removePhotoUrl(index: Int) {
        _uiState.update { state ->
            val mutable = state.form.photoUrls.toMutableList()
            if (index in mutable.indices) {
                mutable.removeAt(index)
            }
            state.copy(
                form = state.form.copy(photoUrls = mutable),
                mediaError = null,
                validationError = null,
                submitError = null,
            )
        }
    }

    fun submit(onSuccess: (businessId: String, isCreated: Boolean) -> Unit) {
        val state = _uiState.value
        if (state.isSubmitting || state.isUploadingAnyMedia) return

        val validation = validate(state)
        if (validation != null) {
            _uiState.update { it.copy(validationError = validation, submitError = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    submitError = null,
                )
            }

            when (val mode = state.mode) {
                BusinessFormMode.Create -> {
                    val payload = buildCreateBusinessPayload(state.form)
                    val result = repository.createBusinessListing(payload)
                    result.fold(
                        onSuccess = { newId ->
                            _uiState.update { it.copy(isSubmitting = false) }
                            onSuccess(newId, true)
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    submitError = formatCleanSupabaseError(err),
                                )
                            }
                        },
                    )
                }

                is BusinessFormMode.Edit -> {
                    val original = state.originalForm ?: state.form
                    val diff = buildUpdateBusinessDiffPayload(original = original, edited = state.form)
                    if (diff.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                validationError = BusinessFormValidationError.NO_CHANGES,
                            )
                        }
                        return@launch
                    }
                    // Member owner edits stage via submit_my_business_edit;
                    // Admin moderation retains update_business_listing untouched.
                    val result = if (mode.isAdminEdit) {
                        repository.updateBusinessListing(id = mode.businessId, payload = diff)
                    } else {
                        repository.submitMyBusinessEdit(id = mode.businessId, payload = diff)
                    }
                    result.fold(
                        onSuccess = {
                            _uiState.update { it.copy(isSubmitting = false) }
                            onSuccess(mode.businessId, false)
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    submitError = formatCleanSupabaseError(err),
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    private fun validate(state: BusinessFormUiState): BusinessFormValidationError? {
        val f = state.form
        if (f.nameGu.trim().isEmpty()) return BusinessFormValidationError.NAME_GU_REQUIRED
        if (f.nameEn.trim().isEmpty()) return BusinessFormValidationError.NAME_EN_REQUIRED
        if (f.cleanActivities.isEmpty()) return BusinessFormValidationError.ACTIVITIES_REQUIRED

        val phoneTrim = f.phone.trim()
        val waTrim = f.whatsapp.trim()
        if (phoneTrim.isEmpty() && waTrim.isEmpty()) {
            return BusinessFormValidationError.CONTACT_REQUIRED
        }
        if (phoneTrim.isNotEmpty() && sanitizeIndianMobile(phoneTrim) == null) {
            return BusinessFormValidationError.INVALID_PHONE
        }
        if (waTrim.isNotEmpty() && sanitizeIndianMobile(waTrim) == null) {
            return BusinessFormValidationError.INVALID_WHATSAPP
        }
        if (!isValidOptionalPincode(f.pincode)) {
            return BusinessFormValidationError.INVALID_PINCODE
        }
        if (!isValidOptionalHttpsMapUrl(f.mapUrl)) {
            return BusinessFormValidationError.INVALID_MAP_URL
        }
        if (!isValidOptionalHttpWebsite(f.website)) {
            return BusinessFormValidationError.INVALID_WEBSITE
        }
        if (!isValidOptionalYearEstablished(f.yearEstablished)) {
            return BusinessFormValidationError.INVALID_YEAR
        }
        if (state.isEditMode) {
            val orig = state.originalForm
            if (orig != null && buildUpdateBusinessDiffPayload(orig, f).isEmpty()) {
                return BusinessFormValidationError.NO_CHANGES
            }
        }
        return null
    }
}
