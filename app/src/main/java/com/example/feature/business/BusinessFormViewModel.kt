package com.example.feature.business

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BusinessFormValidationError {
    NAME_GU_REQUIRED,
    NAME_EN_REQUIRED,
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
    data class Edit(val businessId: String) : BusinessFormMode
}

data class BusinessFormUiState(
    val mode: BusinessFormMode = BusinessFormMode.Create,
    val form: BusinessFormData = BusinessFormData(),
    val originalForm: BusinessFormData? = null,
    val validationError: BusinessFormValidationError? = null,
    val submitError: String? = null,
    val isSubmitting: Boolean = false,
) {
    val isEditMode: Boolean get() = mode is BusinessFormMode.Edit
}

class BusinessFormViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusinessFormUiState())
    val uiState: StateFlow<BusinessFormUiState> = _uiState.asStateFlow()

    fun startCreate() {
        _uiState.value = BusinessFormUiState(
            mode = BusinessFormMode.Create,
            form = BusinessFormData(),
            originalForm = null,
        )
    }

    fun startEdit(businessId: String, detail: BusinessListingDetail) {
        val mapped = BusinessFormData.fromDetail(detail)
        _uiState.value = BusinessFormUiState(
            mode = BusinessFormMode.Edit(businessId = businessId),
            form = mapped,
            originalForm = mapped,
        )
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

    fun addPhotoUrlSlot() {
        updateForm { it.copy(photoUrls = it.photoUrls + "") }
    }

    fun updatePhotoUrl(index: Int, value: String) {
        updateForm { current ->
            val mutable = current.photoUrls.toMutableList()
            if (index in mutable.indices) {
                mutable[index] = value
            }
            current.copy(photoUrls = mutable)
        }
    }

    fun removePhotoUrl(index: Int) {
        updateForm { current ->
            val mutable = current.photoUrls.toMutableList()
            if (index in mutable.indices) {
                mutable.removeAt(index)
            }
            current.copy(photoUrls = mutable)
        }
    }

    fun submit(onSuccess: (businessId: String, isCreated: Boolean) -> Unit) {
        val state = _uiState.value
        if (state.isSubmitting) return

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
                    val result = repository.updateBusinessListing(id = mode.businessId, payload = diff)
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
