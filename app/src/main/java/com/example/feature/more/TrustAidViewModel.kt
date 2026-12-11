package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class AidApplyFormState(
    val isExpanded: Boolean = false,
    val relation: AidRelationOption = AidRelationOption.SELF,
    val studentName: String = "",
    val course: String = "",
    val academicYear: String = "",
    val institution: String = "",
    val amountInput: String = "",
    val purpose: AidPurposeOption = AidPurposeOption.TUITION,
    val needStatement: String = "",
    val familyIncome: AidIncomeOption = AidIncomeOption.PREFER_NOT,
    val contactPhone: String = "",
    val payeeDetails: String = "",
    val documents: List<PendingAidDocument> = emptyList(),
    val documentError: String? = null,
    val declarationAccepted: Boolean = false,
    val validationError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccess: Boolean = false,
    val failedDocuments: List<FailedAidDocumentUpload> = emptyList(),
)

data class TrustAidUiState(
    // Section 1: Settings / guidelines
    val isSettingsLoading: Boolean = false,
    val settings: TrustAidSettings? = null,
    val settingsError: String? = null,
    val hasLoadedSettings: Boolean = false,
    // Section 2: Summary
    val isSummaryLoading: Boolean = false,
    val summary: TrustAidSummary? = null,
    val summaryError: String? = null,
    val hasLoadedSummary: Boolean = false,
    // Section 3: My applications
    val isMyAppsLoading: Boolean = false,
    val myApplications: List<TrustAidApplication> = emptyList(),
    val myAppsError: String? = null,
    val hasLoadedMyApps: Boolean = false,
    val withdrawingAppId: String? = null,
    val withdrawError: String? = null,
    // Section 4: Apply form
    val form: AidApplyFormState = AidApplyFormState(),
)

class TrustAidViewModel(
    private val repository: TrustPhase8Repository = TrustPhase8Repository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrustAidUiState())
    val uiState: StateFlow<TrustAidUiState> = _uiState.asStateFlow()

    private var settingsSeq = 0L
    private var summarySeq = 0L
    private var myAppsSeq = 0L
    private var docCounter = 0

    fun ensureLoaded() {
        val current = _uiState.value
        if (!current.hasLoadedSettings && !current.isSettingsLoading) {
            loadSettings()
        }
        if (!current.hasLoadedSummary && !current.isSummaryLoading) {
            loadSummary()
        }
        if (!current.hasLoadedMyApps && !current.isMyAppsLoading) {
            loadMyApplications()
        }
    }

    fun loadSettings() {
        val seq = ++settingsSeq
        viewModelScope.launch {
            _uiState.update { it.copy(isSettingsLoading = true, settingsError = null) }
            val result = repository.fetchAidSettings()
            if (seq != settingsSeq) return@launch

            result.fold(
                onSuccess = { settings ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            settings = settings,
                            settingsError = null,
                            hasLoadedSettings = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            settingsError = formatCleanSupabaseError(error),
                            hasLoadedSettings = true,
                        )
                    }
                },
            )
        }
    }

    fun loadSummary() {
        val seq = ++summarySeq
        viewModelScope.launch {
            _uiState.update { it.copy(isSummaryLoading = true, summaryError = null) }
            val result = repository.fetchAidSummary()
            if (seq != summarySeq) return@launch

            result.fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            isSummaryLoading = false,
                            summary = summary,
                            summaryError = null,
                            hasLoadedSummary = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSummaryLoading = false,
                            summaryError = formatCleanSupabaseError(error),
                            hasLoadedSummary = true,
                        )
                    }
                },
            )
        }
    }

    fun loadMyApplications() {
        val seq = ++myAppsSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isMyAppsLoading = true,
                    myAppsError = null,
                    withdrawError = null,
                )
            }
            val result = repository.fetchMyAidApplications()
            if (seq != myAppsSeq) return@launch

            result.fold(
                onSuccess = { apps ->
                    _uiState.update {
                        it.copy(
                            isMyAppsLoading = false,
                            myApplications = apps,
                            myAppsError = null,
                            hasLoadedMyApps = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isMyAppsLoading = false,
                            myAppsError = formatCleanSupabaseError(error),
                            hasLoadedMyApps = true,
                        )
                    }
                },
            )
        }
    }

    fun withdrawApplication(applicationId: String) {
        if (_uiState.value.withdrawingAppId != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(withdrawingAppId = applicationId, withdrawError = null)
            }
            val result = repository.withdrawAidApplication(applicationId)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(withdrawingAppId = null, withdrawError = null) }
                    loadMyApplications()
                    loadSummary()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            withdrawingAppId = null,
                            withdrawError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // --- Apply form state updates ---

    fun toggleFormExpanded() {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    isExpanded = !state.form.isExpanded,
                    validationError = null,
                    submitError = null,
                ),
            )
        }
    }

    fun onRelationSelected(relation: AidRelationOption) = updateForm {
        copy(relation = relation, validationError = null, submitError = null, submitSuccess = false)
    }

    fun onStudentNameChanged(value: String) = updateForm {
        copy(studentName = value.take(120), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onCourseChanged(value: String) = updateForm {
        copy(course = value.take(160), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onAcademicYearChanged(value: String) = updateForm {
        copy(academicYear = value.take(40), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onInstitutionChanged(value: String) = updateForm {
        copy(institution = value.take(200), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onAmountChanged(value: String) = updateForm {
        copy(
            amountInput = value.filter { it.isDigit() || it == '.' },
            validationError = null,
            submitError = null,
            submitSuccess = false,
        )
    }

    fun onPurposeSelected(purpose: AidPurposeOption) = updateForm {
        copy(purpose = purpose, validationError = null, submitError = null, submitSuccess = false)
    }

    fun onNeedStatementChanged(value: String) = updateForm {
        copy(needStatement = value.take(2000), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onFamilyIncomeSelected(income: AidIncomeOption) = updateForm {
        copy(familyIncome = income, validationError = null, submitError = null, submitSuccess = false)
    }

    fun onContactPhoneChanged(value: String) = updateForm {
        copy(contactPhone = value.take(20), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onPayeeDetailsChanged(value: String) = updateForm {
        copy(payeeDetails = value.take(500), validationError = null, submitError = null, submitSuccess = false)
    }

    fun onDeclarationChanged(checked: Boolean) = updateForm {
        copy(declarationAccepted = checked, validationError = null, submitError = null, submitSuccess = false)
    }

    fun addDocumentRow() = updateForm {
        if (documents.size >= AID_MAX_DOCUMENT_ROWS) return@updateForm this
        val newId = "doc_${++docCounter}"
        copy(
            documents = documents + PendingAidDocument(localId = newId),
            documentError = null,
        )
    }

    fun removeDocumentRow(localId: String) = updateForm {
        copy(
            documents = documents.filterNot { it.localId == localId },
            documentError = null,
        )
    }

    fun updateDocumentType(localId: String, docType: AidDocumentTypeOption) = updateForm {
        copy(
            documents = documents.map { doc ->
                if (doc.localId == localId) doc.copy(docType = docType) else doc
            },
            documentError = null,
        )
    }

    fun attachDocumentFile(
        localId: String,
        fileName: String,
        mimeType: String?,
        bytes: ByteArray,
        strings: AppStrings,
    ) = updateForm {
        if (bytes.size.toLong() > AID_MAX_DOCUMENT_BYTES) {
            return@updateForm copy(documentError = strings.trustAidErrFileTooLarge)
        }
        copy(
            documents = documents.map { doc ->
                if (doc.localId == localId) {
                    doc.copy(
                        fileName = fileName,
                        mimeType = mimeType,
                        sizeBytes = bytes.size.toLong(),
                        bytes = bytes,
                    )
                } else {
                    doc
                }
            },
            documentError = null,
        )
    }

    fun setDocumentPickError(message: String) = updateForm {
        copy(documentError = message)
    }

    fun submitApplication(strings: AppStrings) {
        val state = _uiState.value
        val form = state.form
        if (form.isSubmitting) return

        val studentName = form.studentName.trim()
        if (studentName.isEmpty() || studentName.length > 120) {
            setValidationError(strings.trustAidErrStudentName)
            return
        }
        val course = form.course.trim()
        if (course.isEmpty() || course.length > 160) {
            setValidationError(strings.trustAidErrCourse)
            return
        }
        val academicYear = form.academicYear.trim()
        if (academicYear.isEmpty() || academicYear.length > 40) {
            setValidationError(strings.trustAidErrAcademicYear)
            return
        }
        val institution = form.institution.trim()
        if (institution.isEmpty() || institution.length > 200) {
            setValidationError(strings.trustAidErrInstitution)
            return
        }
        val amount = form.amountInput.trim().toDoubleOrNull()
        if (amount == null || amount < 1.0) {
            setValidationError(strings.trustAidErrAmountMin)
            return
        }
        val maxLimit = state.settings?.maxAmountLimit
        if (maxLimit != null && amount > maxLimit) {
            setValidationError(
                String.format(
                    Locale.getDefault(),
                    strings.trustAidErrAmountMaxFormat,
                    formatIndianRupees(maxLimit),
                ),
            )
            return
        }
        val needStatement = form.needStatement.trim()
        if (needStatement.length < 20 || needStatement.length > 2000) {
            setValidationError(strings.trustAidErrNeedStatement)
            return
        }
        if (!isValidOptionalAidPhone(form.contactPhone)) {
            setValidationError(strings.trustAidErrPhone)
            return
        }
        if (!form.declarationAccepted) {
            setValidationError(strings.trustAidErrDeclaration)
            return
        }

        viewModelScope.launch {
            updateForm {
                copy(
                    isSubmitting = true,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                )
            }

            val result = repository.submitAidApplication(
                SubmitAidParams(
                    relation = form.relation,
                    studentName = studentName,
                    course = course,
                    academicYear = academicYear,
                    institution = institution,
                    amountRequested = amount,
                    purpose = form.purpose,
                    needStatement = needStatement,
                    familyIncome = form.familyIncome,
                    contactPhone = form.contactPhone.trim(),
                    payeeDetails = form.payeeDetails.trim(),
                    consent = form.declarationAccepted,
                    documents = form.documents,
                ),
            )

            result.fold(
                onSuccess = { outcome ->
                    _uiState.update { current ->
                        current.copy(
                            form = AidApplyFormState(
                                isExpanded = false,
                                submitSuccess = true,
                                failedDocuments = outcome.failedDocuments,
                            ),
                        )
                    }
                    loadMyApplications()
                    loadSummary()
                },
                onFailure = { error ->
                    updateForm {
                        copy(
                            isSubmitting = false,
                            submitError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    private fun setValidationError(message: String) = updateForm {
        copy(validationError = message, submitError = null, submitSuccess = false)
    }

    private fun updateForm(transform: AidApplyFormState.() -> AidApplyFormState) {
        _uiState.update { state -> state.copy(form = state.form.transform()) }
    }
}
