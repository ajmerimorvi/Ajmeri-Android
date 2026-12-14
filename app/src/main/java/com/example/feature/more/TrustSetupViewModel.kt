package com.example.feature.more

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrustProfileFormInput(
    val nameGu: String,
    val nameEn: String,
    val registrationNo: String,
    val registrationDate: String,
    val addressGu: String,
    val addressEn: String,
    val panLast4: String,
    val reg12aNo: String,
    val reg80gNo: String,
    val reg80gValidUntil: String,
    val certificatePath: String?,
)

data class TrusteeFormInput(
    val existingId: String? = null,
    val displayNameGu: String,
    val displayNameEn: String,
    val roleKey: TrusteeRoleKey,
    val roleLabelGu: String,
    val roleLabelEn: String,
    val termStart: String,
    val termEnd: String,
    val phonePublic: String,
    val sortOrder: Int,
    val isActive: Boolean,
    val photoPath: String?,
)

data class ReportFormInput(
    val titleGu: String,
    val titleEn: String,
    val financialYear: String,
    val reportType: TrustReportTypeOption,
    val filePath: String?,
)

data class EducationFundFormInput(
    val fundId: String,
    val financialYear: String,
    val upiId: String,
    val upiPayeeName: String,
    val bankName: String,
    val accountName: String,
    val accountNo: String,
    val ifsc: String,
    val instructionsGu: String,
    val instructionsEn: String,
    val upiQrPath: String?,
    val annualTargetText: String,
    val descriptionGu: String,
    val descriptionEn: String,
    val studentsSupportedText: String,
)

data class AidSettingsFormInput(
    val applicationsOpen: Boolean,
    val maxAmountText: String,
    val guidelinesGu: String,
    val guidelinesEn: String,
)

data class TrustSetupUiState(
    val selectedSection: TrustSetupSection = TrustSetupSection.PROFILE,
    val bannerMessage: String? = null,
    val actionBusy: Boolean = false,
    val actionError: String? = null,
    val isUploadingFile: Boolean = false,
    // 1. Trust profile
    val profileLoading: Boolean = false,
    val profileLoaded: Boolean = false,
    val profile: TrustProfileFull? = null,
    val profileError: String? = null,
    // 2. Trustees
    val trusteesLoading: Boolean = false,
    val trusteesLoaded: Boolean = false,
    val trustees: List<TrusteeDisplayModel> = emptyList(),
    val trusteesError: String? = null,
    // 3. Reports
    val reportsLoading: Boolean = false,
    val reportsLoaded: Boolean = false,
    val reports: List<TrustReportItem> = emptyList(),
    val reportsError: String? = null,
    val openingReportId: String? = null,
    // 4. Education fund
    val eduLoading: Boolean = false,
    val eduLoaded: Boolean = false,
    val eduBundle: EducationFundSetupBundle? = null,
    val eduError: String? = null,
    // 5. Student aid settings
    val aidLoading: Boolean = false,
    val aidLoaded: Boolean = false,
    val aidSettings: TrustAidSettingsFull? = null,
    val aidError: String? = null,
    // 6. Officers
    val officersLoading: Boolean = false,
    val officersLoaded: Boolean = false,
    val officers: List<TrustOfficerSummary> = emptyList(),
    val officersError: String? = null,
    val officerSearchQuery: String = "",
    val officerSearchLoading: Boolean = false,
    val officerSearchResults: List<TrustAccountSearchResult> = emptyList(),
    val officerSearchError: String? = null,
)

class TrustSetupViewModel(
    private val repository: TrustSetupRepository = TrustSetupRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrustSetupUiState())
    val uiState: StateFlow<TrustSetupUiState> = _uiState.asStateFlow()

    private var officerSearchJob: Job? = null

    init {
        loadTrustProfile()
    }

    fun selectSection(section: TrustSetupSection) {
        _uiState.update { it.copy(selectedSection = section, actionError = null, bannerMessage = null) }
        val state = _uiState.value
        when (section) {
            TrustSetupSection.PROFILE -> if (!state.profileLoaded && !state.profileLoading) loadTrustProfile()
            TrustSetupSection.TRUSTEES -> if (!state.trusteesLoaded && !state.trusteesLoading) loadTrustees()
            TrustSetupSection.REPORTS -> if (!state.reportsLoaded && !state.reportsLoading) loadReports()
            TrustSetupSection.EDUCATION_FUND -> if (!state.eduLoaded && !state.eduLoading) loadEducationFund()
            TrustSetupSection.AID_SETTINGS -> if (!state.aidLoaded && !state.aidLoading) loadAidSettings()
            TrustSetupSection.OFFICERS -> if (!state.officersLoaded && !state.officersLoading) loadOfficers()
        }
    }

    fun refreshCurrentSection() {
        when (_uiState.value.selectedSection) {
            TrustSetupSection.PROFILE -> loadTrustProfile()
            TrustSetupSection.TRUSTEES -> loadTrustees()
            TrustSetupSection.REPORTS -> loadReports()
            TrustSetupSection.EDUCATION_FUND -> loadEducationFund()
            TrustSetupSection.AID_SETTINGS -> loadAidSettings()
            TrustSetupSection.OFFICERS -> loadOfficers()
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, actionError = null) }
    }

    internal fun uploadFile(
        folder: String,
        file: OfficerPickedFile,
        onResult: (path: String?, error: String?) -> Unit,
    ) {
        if (_uiState.value.isUploadingFile) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFile = true, actionError = null) }
            repository.uploadTrustPublicFile(
                folder = folder,
                fileName = file.fileName,
                mimeType = file.mimeType,
                bytes = file.bytes,
            ).fold(
                onSuccess = { path ->
                    _uiState.update { it.copy(isUploadingFile = false) }
                    onResult(path, null)
                },
                onFailure = { err ->
                    val msg = formatCleanSupabaseError(err)
                    _uiState.update { it.copy(isUploadingFile = false, actionError = msg) }
                    onResult(null, msg)
                },
            )
        }
    }

    internal fun uploadImageToImageKit(
        context: Context,
        uri: Uri,
        folder: String,
        strings: AppStrings,
        onResult: (url: String?, error: String?) -> Unit,
    ) {
        if (_uiState.value.isUploadingFile) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFile = true, actionError = null) }
            photoUploadService.uploadImageToFolder(
                context = context,
                uri = uri,
                folder = folder,
            ).fold(
                onSuccess = { url ->
                    _uiState.update { it.copy(isUploadingFile = false) }
                    onResult(url, null)
                },
                onFailure = { err ->
                    val msg = formatPhotoUploadError(err, strings)
                    _uiState.update { it.copy(isUploadingFile = false, actionError = msg) }
                    onResult(null, msg)
                },
            )
        }
    }

    // ---- 1. Trust Profile ----

    fun loadTrustProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(profileLoading = true, profileError = null) }
            repository.fetchTrustProfileFull().fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            profileLoading = false,
                            profileLoaded = true,
                            profile = profile,
                            profileError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            profileLoading = false,
                            profileLoaded = true,
                            profileError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun saveTrustProfile(
        input: TrustProfileFormInput,
        strings: AppStrings,
        onValidationError: (String?) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidOptionalPanLast4(input.panLast4)) {
            onValidationError(strings.trustSetupErrPanLast4)
            return
        }
        onValidationError(null)
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.updateTrustProfile(
                nameGu = input.nameGu,
                nameEn = input.nameEn,
                registrationNo = input.registrationNo,
                registrationDate = input.registrationDate,
                addressGu = input.addressGu,
                addressEn = input.addressEn,
                panLast4 = normalizePanLast4(input.panLast4),
                reg12aNo = input.reg12aNo,
                reg80gNo = input.reg80gNo,
                reg80gValidUntil = input.reg80gValidUntil,
                certificatePath = input.certificatePath,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadTrustProfile()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    // ---- 2. Trustees ----

    fun loadTrustees() {
        viewModelScope.launch {
            _uiState.update { it.copy(trusteesLoading = true, trusteesError = null) }
            repository.fetchAllTrustees().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            trusteesLoading = false,
                            trusteesLoaded = true,
                            trustees = list,
                            trusteesError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            trusteesLoading = false,
                            trusteesLoaded = true,
                            trusteesError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun saveTrustee(
        input: TrusteeFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (input.displayNameGu.trim().isEmpty() || input.displayNameEn.trim().isEmpty()) {
            onComplete(strings.trustSetupErrNameGuEnRequired, false)
            return
        }
        val phoneTrim = input.phonePublic.trim()
        val sanitizedPhone: String? = if (phoneTrim.isEmpty()) {
            null
        } else {
            val valid = sanitizeIndianMobile(phoneTrim)
            if (valid == null) {
                onComplete(strings.trustSetupErrInvalidIndianPhone, false)
                return
            }
            valid
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            val result = if (input.existingId.isNullOrBlank()) {
                repository.createTrustee(
                    displayNameGu = input.displayNameGu,
                    displayNameEn = input.displayNameEn,
                    roleKey = input.roleKey.dbValue,
                    roleLabelGu = input.roleLabelGu,
                    roleLabelEn = input.roleLabelEn,
                    termStart = input.termStart,
                    termEnd = input.termEnd,
                    phonePublic = sanitizedPhone,
                    sortOrder = input.sortOrder,
                    isActive = input.isActive,
                    photoPath = input.photoPath,
                )
            } else {
                repository.updateTrustee(
                    id = input.existingId,
                    displayNameGu = input.displayNameGu,
                    displayNameEn = input.displayNameEn,
                    roleKey = input.roleKey.dbValue,
                    roleLabelGu = input.roleLabelGu,
                    roleLabelEn = input.roleLabelEn,
                    termStart = input.termStart,
                    termEnd = input.termEnd,
                    phonePublic = sanitizedPhone,
                    sortOrder = input.sortOrder,
                    isActive = input.isActive,
                    photoPath = input.photoPath,
                )
            }

            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    onComplete(null, true)
                    loadTrustees()
                },
                onFailure = { err ->
                    val msg = formatCleanSupabaseError(err)
                    _uiState.update { it.copy(actionBusy = false, actionError = msg) }
                    onComplete(msg, false)
                },
            )
        }
    }

    fun deleteTrustee(id: String, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.deleteTrustee(id).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadTrustees()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    // ---- 3. Reports ----

    fun loadReports() {
        viewModelScope.launch {
            _uiState.update { it.copy(reportsLoading = true, reportsError = null) }
            repository.fetchAllReports().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            reportsLoading = false,
                            reportsLoaded = true,
                            reports = list,
                            reportsError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            reportsLoading = false,
                            reportsLoaded = true,
                            reportsError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun addReport(
        input: ReportFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (input.titleGu.trim().isEmpty() || input.titleEn.trim().isEmpty()) {
            onComplete(strings.trustSetupErrTitleGuEnRequired, false)
            return
        }
        if (!isValidFinancialYear(input.financialYear)) {
            onComplete(strings.trustSetupErrInvalidFy, false)
            return
        }
        val cleanPath = input.filePath?.trim().orEmpty()
        if (cleanPath.isEmpty()) {
            onComplete(strings.trustSetupErrReportFileRequired, false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.createReport(
                titleGu = input.titleGu,
                titleEn = input.titleEn,
                financialYear = input.financialYear,
                reportType = input.reportType.dbValue,
                filePath = cleanPath,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    onComplete(null, true)
                    loadReports()
                },
                onFailure = { err ->
                    val msg = formatCleanSupabaseError(err)
                    _uiState.update { it.copy(actionBusy = false, actionError = msg) }
                    onComplete(msg, false)
                },
            )
        }
    }

    fun toggleReportPublished(report: TrustReportItem, published: Boolean, strings: AppStrings) {
        val id = report.id?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.setReportPublished(id, published).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadReports()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    fun openReportFile(report: TrustReportItem, onSignedUrlReady: (String) -> Unit) {
        val path = report.cleanFilePath ?: return
        val key = report.stableKey ?: path
        if (_uiState.value.openingReportId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(openingReportId = key, actionError = null) }
            repository.createPublicSignedUrl(path).fold(
                onSuccess = { url ->
                    _uiState.update { it.copy(openingReportId = null) }
                    onSignedUrlReady(url)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(openingReportId = null, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    // ---- 4. Education Fund Settings ----

    fun loadEducationFund() {
        viewModelScope.launch {
            _uiState.update { it.copy(eduLoading = true, eduError = null) }
            repository.fetchEducationFundBundle().fold(
                onSuccess = { bundle ->
                    _uiState.update {
                        it.copy(
                            eduLoading = false,
                            eduLoaded = true,
                            eduBundle = bundle,
                            eduError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            eduLoading = false,
                            eduLoaded = true,
                            eduError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun saveEducationFund(
        input: EducationFundFormInput,
        strings: AppStrings,
        onValidationError: (String?) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidOptionalUpiId(input.upiId)) {
            onValidationError(strings.trustSetupErrInvalidUpi)
            return
        }
        if (!isValidOptionalIfsc(input.ifsc)) {
            onValidationError(strings.trustSetupErrInvalidIfsc)
            return
        }
        val targetTrim = input.annualTargetText.trim().replace(",", "")
        val parsedTarget: Double? = if (targetTrim.isEmpty()) {
            null
        } else {
            val d = targetTrim.toDoubleOrNull()
            if (d == null || d < 0.0) {
                onValidationError(strings.trustSetupErrInvalidAmount)
                return
            }
            d
        }
        val studentsTrim = input.studentsSupportedText.trim()
        val parsedStudents = if (studentsTrim.isEmpty()) {
            0
        } else {
            studentsTrim.toIntOrNull()?.takeIf { it >= 0 } ?: run {
                onValidationError(strings.trustSetupErrInvalidWholeNumber)
                return
            }
        }
        onValidationError(null)

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveEducationFundBundle(
                fundId = input.fundId,
                financialYear = input.financialYear,
                upiId = input.upiId,
                upiPayeeName = input.upiPayeeName,
                bankName = input.bankName,
                accountName = input.accountName,
                accountNo = input.accountNo,
                ifsc = normalizeIfsc(input.ifsc),
                instructionsGu = input.instructionsGu,
                instructionsEn = input.instructionsEn,
                upiQrPath = input.upiQrPath,
                annualTarget = parsedTarget,
                descriptionGu = input.descriptionGu,
                descriptionEn = input.descriptionEn,
                studentsSupported = parsedStudents,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadEducationFund()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    // ---- 5. Student Aid Settings ----

    fun loadAidSettings() {
        viewModelScope.launch {
            _uiState.update { it.copy(aidLoading = true, aidError = null) }
            repository.fetchAidSettingsFull().fold(
                onSuccess = { settings ->
                    _uiState.update {
                        it.copy(
                            aidLoading = false,
                            aidLoaded = true,
                            aidSettings = settings,
                            aidError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            aidLoading = false,
                            aidLoaded = true,
                            aidError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun saveAidSettings(
        input: AidSettingsFormInput,
        strings: AppStrings,
        onValidationError: (String?) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        val parsedMax = input.maxAmountText.trim().replace(",", "").toDoubleOrNull()
        if (parsedMax == null || parsedMax < 1.0) {
            onValidationError(strings.trustSetupErrMaxAmountMin1)
            return
        }
        onValidationError(null)
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.updateAidSettings(
                applicationsOpen = input.applicationsOpen,
                maxAmount = parsedMax,
                guidelinesGu = input.guidelinesGu,
                guidelinesEn = input.guidelinesEn,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadAidSettings()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    // ---- 6. Officers ----

    fun loadOfficers() {
        viewModelScope.launch {
            _uiState.update { it.copy(officersLoading = true, officersError = null) }
            repository.listOfficers().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            officersLoading = false,
                            officersLoaded = true,
                            officers = list,
                            officersError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            officersLoading = false,
                            officersLoaded = true,
                            officersError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun setOfficerPermission(
        profileId: String,
        canRecord: Boolean,
        canApprove: Boolean,
        canViewPrivate: Boolean,
        strings: AppStrings,
    ) {
        if (_uiState.value.actionBusy || profileId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.setOfficerPermission(
                profileId = profileId,
                canRecord = canRecord,
                canApprove = canApprove,
                canViewPrivate = canViewPrivate,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.trustSetupSaved) }
                    loadOfficers()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(err)) }
                },
            )
        }
    }

    fun onOfficerSearchQueryChanged(query: String) {
        _uiState.update { it.copy(officerSearchQuery = query, officerSearchError = null) }
        officerSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(officerSearchLoading = false, officerSearchResults = emptyList()) }
            return
        }
        officerSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(officerSearchLoading = true, officerSearchError = null) }
            delay(300L)
            repository.findAccounts(trimmed).fold(
                onSuccess = { rows ->
                    _uiState.update {
                        it.copy(
                            officerSearchLoading = false,
                            officerSearchResults = rows,
                            officerSearchError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            officerSearchLoading = false,
                            officerSearchResults = emptyList(),
                            officerSearchError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }
}
