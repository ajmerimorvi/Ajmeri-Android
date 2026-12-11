package com.example.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FamilyFormMode {
    data object Create : FamilyFormMode
    data class Edit(val familyId: String) : FamilyFormMode
}

data class AdminFamilyFormUiState(
    val mode: FamilyFormMode = FamilyFormMode.Create,
    val isLoadingInitial: Boolean = false,
    val initialLoadError: String? = null,
    val fields: FamilyFormFields = FamilyFormFields(),
    val validationError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val pendingDuplicates: List<FamilyDuplicateCandidate>? = null,
)

class AdminFamilyFormViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminFamilyFormUiState())
    val uiState: StateFlow<AdminFamilyFormUiState> = _uiState.asStateFlow()

    private var rowCounter = 0
    private var loadedKey: String? = null

    fun initialize(mode: FamilyFormMode) {
        val key = when (mode) {
            FamilyFormMode.Create -> "create"
            is FamilyFormMode.Edit -> "edit_${mode.familyId}"
        }
        if (loadedKey == key) return
        loadedKey = key
        rowCounter = 0

        when (mode) {
            FamilyFormMode.Create -> {
                _uiState.value = AdminFamilyFormUiState(mode = FamilyFormMode.Create)
            }
            is FamilyFormMode.Edit -> {
                loadFamilyForEdit(mode.familyId)
            }
        }
    }

    fun retryInitialLoad() {
        val mode = _uiState.value.mode as? FamilyFormMode.Edit ?: return
        loadFamilyForEdit(mode.familyId)
    }

    private fun loadFamilyForEdit(familyId: String) {
        viewModelScope.launch {
            _uiState.value = AdminFamilyFormUiState(
                mode = FamilyFormMode.Edit(familyId),
                isLoadingInitial = true,
            )
            repository.getFamilyDetails(familyId).fold(
                onSuccess = { details ->
                    val mobileRows = details.mobileNumbers.orEmpty().take(ADMIN_MAX_MOBILES).map {
                        EditableMobileRow(
                            localId = "mob_${++rowCounter}",
                            mobileNumber = it.mobileNumber.orEmpty().take(ADMIN_MAX_MOBILE_LEN),
                            label = it.label.orEmpty().take(ADMIN_MAX_MOBILE_LABEL_LEN),
                        )
                    }
                    val occupationRows = details.occupations.orEmpty().take(ADMIN_MAX_OCCUPATIONS).map {
                        EditableOccupationRow(
                            localId = "occ_${++rowCounter}",
                            occupationType = OccupationTypeOption.fromRaw(it.occupationType),
                            titleGu = it.titleGu.orEmpty(),
                            titleEn = it.titleEn.orEmpty(),
                            organizationGu = it.organizationGu.orEmpty(),
                            organizationEn = it.organizationEn.orEmpty(),
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            initialLoadError = null,
                            fields = FamilyFormFields(
                                headNameGu = details.headNameGu.orEmpty(),
                                headNameEn = details.headNameEn.orEmpty(),
                                fatherNameGu = details.fatherNameGu.orEmpty(),
                                fatherNameEn = details.fatherNameEn.orEmpty(),
                                subCasteGu = details.subCasteGu.orEmpty(),
                                subCasteEn = details.subCasteEn.orEmpty(),
                                villageCityGu = details.villageCityGu.orEmpty(),
                                villageCityEn = details.villageCityEn.orEmpty(),
                                areaGu = details.areaGu.orEmpty(),
                                areaEn = details.areaEn.orEmpty(),
                                addressGu = details.addressGu.orEmpty(),
                                addressEn = details.addressEn.orEmpty(),
                                homeMapUrl = details.homeMapUrl.orEmpty(),
                                mobiles = mobileRows,
                                occupations = occupationRows,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            initialLoadError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun updateFields(transform: FamilyFormFields.() -> FamilyFormFields) {
        _uiState.update {
            it.copy(
                fields = it.fields.transform(),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun addMobileRow() = updateFields {
        if (mobiles.size >= ADMIN_MAX_MOBILES) return@updateFields this
        copy(mobiles = mobiles + EditableMobileRow(localId = "mob_${++rowCounter}"))
    }

    fun removeMobileRow(localId: String) = updateFields {
        copy(mobiles = mobiles.filterNot { it.localId == localId })
    }

    fun updateMobileNumber(localId: String, value: String) = updateFields {
        copy(
            mobiles = mobiles.map { row ->
                if (row.localId == localId) row.copy(mobileNumber = value.take(ADMIN_MAX_MOBILE_LEN)) else row
            },
        )
    }

    fun updateMobileLabel(localId: String, value: String) = updateFields {
        copy(
            mobiles = mobiles.map { row ->
                if (row.localId == localId) row.copy(label = value.take(ADMIN_MAX_MOBILE_LABEL_LEN)) else row
            },
        )
    }

    fun addOccupationRow() = updateFields {
        if (occupations.size >= ADMIN_MAX_OCCUPATIONS) return@updateFields this
        copy(occupations = occupations + EditableOccupationRow(localId = "occ_${++rowCounter}"))
    }

    fun removeOccupationRow(localId: String) = updateFields {
        copy(occupations = occupations.filterNot { it.localId == localId })
    }

    fun updateOccupationRow(
        localId: String,
        transform: EditableOccupationRow.() -> EditableOccupationRow,
    ) = updateFields {
        copy(
            occupations = occupations.map { row ->
                if (row.localId == localId) row.transform() else row
            },
        )
    }

    fun dismissDuplicatesDialog() {
        _uiState.update { it.copy(pendingDuplicates = null) }
    }

    fun submit(
        strings: AppStrings,
        confirmDuplicates: Boolean = false,
        onCreated: (familyId: String?, familyCode: String?) -> Unit,
        onUpdated: () -> Unit,
    ) {
        val current = _uiState.value
        if (current.isSubmitting) return

        val fields = current.fields
        if (fields.headNameGu.trim().isEmpty() && fields.headNameEn.trim().isEmpty()) {
            _uiState.update { it.copy(validationError = strings.adminErrHeadNameRequired) }
            return
        }
        if (!isValidOptionalHttpsUrl(fields.homeMapUrl)) {
            _uiState.update { it.copy(validationError = strings.adminErrHomeMapHttps) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    submitError = null,
                    pendingDuplicates = if (confirmDuplicates) null else it.pendingDuplicates,
                )
            }

            when (val mode = current.mode) {
                FamilyFormMode.Create -> {
                    val payload = buildCreateFamilyPayload(fields)
                    repository.createFamilyRecord(
                        data = payload,
                        confirmDuplicates = confirmDuplicates,
                    ).fold(
                        onSuccess = { res ->
                            if (res.created) {
                                _uiState.update {
                                    it.copy(
                                        isSubmitting = false,
                                        pendingDuplicates = null,
                                    )
                                }
                                onCreated(res.familyId, res.familyCode)
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isSubmitting = false,
                                        pendingDuplicates = res.duplicates,
                                    )
                                }
                            }
                        },
                        onFailure = { error ->
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    submitError = formatCleanSupabaseError(error),
                                )
                            }
                        },
                    )
                }

                is FamilyFormMode.Edit -> {
                    val payload = buildUpdateFamilyPayload(fields)
                    repository.updateFamilyRecord(
                        familyId = mode.familyId,
                        data = payload,
                    ).fold(
                        onSuccess = {
                            _uiState.update { it.copy(isSubmitting = false) }
                            onUpdated()
                        },
                        onFailure = { error ->
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    submitError = formatCleanSupabaseError(error),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
