package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class AidDocumentsState(
    val isLoading: Boolean = false,
    val items: List<TrustAidDocumentRecord> = emptyList(),
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

data class TrustOfficerUiState(
    val isLoadingPermissions: Boolean = true,
    val permissionsError: String? = null,
    val permissions: TrustOfficerPermissions = TrustOfficerPermissions(),
    val currentUserId: String? = null,
    val selectedSection: TrustOfficerSection? = null,
    val isRefreshing: Boolean = false,
    val bannerMessage: String? = null,
    val actionErrorMessage: String? = null,
    val busyItemKey: String? = null,
    val openingAttachmentKey: String? = null,
    // Reference data
    val activeFunds: List<TrustFundOption> = emptyList(),
    val activeCategories: List<TrustCategoryOption> = emptyList(),
    val referenceError: String? = null,
    // Badges
    val pendingPledgesCount: Int = 0,
    val openAidCount: Int = 0,
    // Entries
    val entriesTab: OfficerEntriesTab = OfficerEntriesTab.IN_PROGRESS,
    val isLoadingEntries: Boolean = false,
    val inProgressTxns: List<TrustTransactionRecord> = emptyList(),
    val approvedTxns: List<TrustTransactionRecord> = emptyList(),
    val entriesError: String? = null,
    val isSavingEntry: Boolean = false,
    val entrySaveError: String? = null,
    // Approvals
    val isLoadingApprovals: Boolean = false,
    val pendingTxns: List<TrustTransactionRecord> = emptyList(),
    val pendingStatements: List<TrustStatementRecord> = emptyList(),
    val approvalsError: String? = null,
    // Donations (Pledges)
    val isLoadingPledges: Boolean = false,
    val submittedPledges: List<TrustOfficerPledgeRecord> = emptyList(),
    val pledgesError: String? = null,
    // Student Aid
    val aidFilter: OfficerAidFilter = OfficerAidFilter.OPEN,
    val isLoadingAid: Boolean = false,
    val aidApplications: List<TrustOfficerAidApplication> = emptyList(),
    val aidError: String? = null,
    val aidDocumentsByAppId: Map<String, AidDocumentsState> = emptyMap(),
    // Balances (Statements)
    val isLoadingStatements: Boolean = false,
    val myStatements: List<TrustStatementRecord> = emptyList(),
    val statementsError: String? = null,
    val isSavingStatement: Boolean = false,
    val statementSaveError: String? = null,
)

class TrustOfficerViewModel(
    private val repository: TrustOfficerRepository = TrustOfficerRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TrustOfficerUiState(currentUserId = repository.currentUserId()),
    )
    val uiState: StateFlow<TrustOfficerUiState> = _uiState.asStateFlow()

    init {
        loadPermissionsAndInitialData()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionErrorMessage = null) }
    }

    fun clearEntrySaveError() {
        _uiState.update { it.copy(entrySaveError = null) }
    }

    fun clearStatementSaveError() {
        _uiState.update { it.copy(statementSaveError = null) }
    }

    fun loadPermissionsAndInitialData(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingPermissions = !isPullRefresh,
                    isRefreshing = isPullRefresh,
                    permissionsError = null,
                    currentUserId = repository.currentUserId(),
                )
            }
            val permResult = repository.fetchMyPermissions()
            permResult.fold(
                onSuccess = { perms ->
                    val sections = perms.visibleSections()
                    val currentSelected = _uiState.value.selectedSection
                    val resolvedSection = if (currentSelected != null && currentSelected in sections) {
                        currentSelected
                    } else {
                        sections.firstOrNull()
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingPermissions = false,
                            permissions = perms,
                            selectedSection = resolvedSection,
                            permissionsError = null,
                        )
                    }
                    if (perms.hasAnyOfficerAccess) {
                        coroutineScope {
                            val refsJob = async { loadReferenceDataSuspend() }
                            val badgesJob = async { refreshBadgesSuspend(perms) }
                            val sectionJob = async {
                                resolvedSection?.let { loadSectionSuspend(it, perms) }
                            }
                            refsJob.await()
                            badgesJob.await()
                            sectionJob.await()
                        }
                    }
                    _uiState.update { it.copy(isRefreshing = false) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingPermissions = false,
                            isRefreshing = false,
                            permissionsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun onSectionSelected(section: TrustOfficerSection) {
        if (_uiState.value.selectedSection == section) return
        _uiState.update {
            it.copy(
                selectedSection = section,
                actionErrorMessage = null,
            )
        }
        viewModelScope.launch {
            loadSectionSuspend(section, _uiState.value.permissions)
        }
    }

    fun onEntriesTabSelected(tab: OfficerEntriesTab) {
        _uiState.update { it.copy(entriesTab = tab) }
    }

    fun onAidFilterSelected(filter: OfficerAidFilter) {
        if (_uiState.value.aidFilter == filter) return
        _uiState.update { it.copy(aidFilter = filter) }
        viewModelScope.launch { loadAidSuspend(filter) }
    }

    fun refreshCurrentSection() {
        val perms = _uiState.value.permissions
        val section = _uiState.value.selectedSection
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, actionErrorMessage = null) }
            if (!perms.hasAnyOfficerAccess) {
                loadPermissionsAndInitialData(isPullRefresh = true)
                return@launch
            }
            coroutineScope {
                val refs = async { loadReferenceDataSuspend() }
                val badges = async { refreshBadgesSuspend(perms) }
                val sec = async { section?.let { loadSectionSuspend(it, perms) } }
                refs.await()
                badges.await()
                sec.await()
            }
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun retryEntries() {
        viewModelScope.launch { loadEntriesSuspend() }
    }

    fun retryApprovals() {
        viewModelScope.launch { loadApprovalsSuspend() }
    }

    fun retryPledges() {
        viewModelScope.launch { loadPledgesSuspend() }
    }

    fun retryAid() {
        viewModelScope.launch { loadAidSuspend(_uiState.value.aidFilter) }
    }

    fun retryStatements() {
        viewModelScope.launch { loadStatementsSuspend() }
    }

    // --- Reference & Badges ---

    private suspend fun loadReferenceDataSuspend() {
        coroutineScope {
            val fundsDeferred = async { repository.fetchActiveFunds() }
            val categoriesDeferred = async { repository.fetchActiveCategories() }
            val fundsRes = fundsDeferred.await()
            val catsRes = categoriesDeferred.await()
            _uiState.update { state ->
                state.copy(
                    activeFunds = fundsRes.getOrElse { state.activeFunds },
                    activeCategories = catsRes.getOrElse { state.activeCategories },
                    referenceError = fundsRes.exceptionOrNull()?.let { formatCleanSupabaseError(it) }
                        ?: catsRes.exceptionOrNull()?.let { formatCleanSupabaseError(it) },
                )
            }
        }
    }

    private suspend fun refreshBadgesSuspend(perms: TrustOfficerPermissions) {
        coroutineScope {
            val pledgesJob = if (perms.canAccessDonations) {
                async { repository.fetchSubmittedPledges() }
            } else {
                null
            }
            val openAidJob = if (perms.canAccessStudentAid) {
                async { repository.fetchAidApplications(OfficerAidFilter.OPEN) }
            } else {
                null
            }
            val pledgesRes = pledgesJob?.await()
            val openAidRes = openAidJob?.await()
            _uiState.update { state ->
                state.copy(
                    pendingPledgesCount = pledgesRes?.getOrNull()?.size ?: state.pendingPledgesCount,
                    openAidCount = openAidRes?.getOrNull()?.size ?: state.openAidCount,
                )
            }
        }
    }

    private suspend fun loadSectionSuspend(
        section: TrustOfficerSection,
        perms: TrustOfficerPermissions,
    ) {
        when (section) {
            TrustOfficerSection.ENTRIES -> if (perms.canAccessEntries) loadEntriesSuspend()
            TrustOfficerSection.APPROVALS -> if (perms.canAccessApprovals) loadApprovalsSuspend()
            TrustOfficerSection.DONATIONS -> if (perms.canAccessDonations) loadPledgesSuspend()
            TrustOfficerSection.STUDENT_AID -> if (perms.canAccessStudentAid) loadAidSuspend(_uiState.value.aidFilter)
            TrustOfficerSection.BALANCES -> if (perms.canAccessBalances) loadStatementsSuspend()
        }
    }

    private suspend fun loadEntriesSuspend() {
        _uiState.update { it.copy(isLoadingEntries = true, entriesError = null) }
        val userId = repository.currentUserId()
        coroutineScope {
            val inProgressJob = async {
                if (userId != null) repository.fetchInProgressTransactions(userId)
                else Result.success(emptyList())
            }
            val approvedJob = async { repository.fetchApprovedTransactions() }
            val inProgRes = inProgressJob.await()
            val appRes = approvedJob.await()
            val error = inProgRes.exceptionOrNull() ?: appRes.exceptionOrNull()
            _uiState.update { state ->
                state.copy(
                    isLoadingEntries = false,
                    inProgressTxns = inProgRes.getOrElse { state.inProgressTxns },
                    approvedTxns = appRes.getOrElse { state.approvedTxns },
                    entriesError = error?.let { formatCleanSupabaseError(it) },
                )
            }
        }
    }

    private suspend fun loadApprovalsSuspend() {
        _uiState.update { it.copy(isLoadingApprovals = true, approvalsError = null) }
        coroutineScope {
            val txnsJob = async { repository.fetchPendingApprovalTransactions() }
            val stmtsJob = async { repository.fetchPendingApprovalStatements() }
            val txnsRes = txnsJob.await()
            val stmtsRes = stmtsJob.await()
            val error = txnsRes.exceptionOrNull() ?: stmtsRes.exceptionOrNull()
            _uiState.update { state ->
                state.copy(
                    isLoadingApprovals = false,
                    pendingTxns = txnsRes.getOrElse { state.pendingTxns },
                    pendingStatements = stmtsRes.getOrElse { state.pendingStatements },
                    approvalsError = error?.let { formatCleanSupabaseError(it) },
                )
            }
        }
    }

    private suspend fun loadPledgesSuspend() {
        _uiState.update { it.copy(isLoadingPledges = true, pledgesError = null) }
        val res = repository.fetchSubmittedPledges()
        res.fold(
            onSuccess = { list ->
                _uiState.update {
                    it.copy(
                        isLoadingPledges = false,
                        submittedPledges = list,
                        pendingPledgesCount = list.size,
                        pledgesError = null,
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isLoadingPledges = false,
                        pledgesError = formatCleanSupabaseError(error),
                    )
                }
            },
        )
    }

    private suspend fun loadAidSuspend(filter: OfficerAidFilter) {
        _uiState.update { it.copy(isLoadingAid = true, aidError = null) }
        val res = repository.fetchAidApplications(filter)
        res.fold(
            onSuccess = { list ->
                _uiState.update { state ->
                    state.copy(
                        isLoadingAid = false,
                        aidApplications = list,
                        openAidCount = if (filter == OfficerAidFilter.OPEN) list.size else state.openAidCount,
                        aidError = null,
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isLoadingAid = false,
                        aidError = formatCleanSupabaseError(error),
                    )
                }
            },
        )
    }

    private suspend fun loadStatementsSuspend() {
        _uiState.update { it.copy(isLoadingStatements = true, statementsError = null) }
        val userId = repository.currentUserId()
        if (userId == null) {
            _uiState.update { it.copy(isLoadingStatements = false, myStatements = emptyList()) }
            return
        }
        val res = repository.fetchMyStatements(userId)
        res.fold(
            onSuccess = { list ->
                _uiState.update {
                    it.copy(
                        isLoadingStatements = false,
                        myStatements = list,
                        statementsError = null,
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isLoadingStatements = false,
                        statementsError = formatCleanSupabaseError(error),
                    )
                }
            },
        )
    }

    // --- Entries Actions ---

    fun saveTransaction(
        existingId: String?,
        fundId: String,
        txnDate: String,
        direction: String,
        amount: Double,
        categoryId: String,
        descriptionGu: String?,
        descriptionEn: String?,
        voucherNo: String?,
        existingAttachmentPath: String?,
        newFileName: String?,
        newMimeType: String?,
        newFileBytes: ByteArray?,
        internalRef: String?,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingEntry = true, entrySaveError = null) }
            val attachmentPath = if (newFileBytes != null) {
                val uploadRes = repository.uploadPrivateFile(
                    folder = "vouchers",
                    fileName = newFileName,
                    mimeType = newMimeType,
                    bytes = newFileBytes,
                )
                uploadRes.getOrElse { err ->
                    _uiState.update {
                        it.copy(
                            isSavingEntry = false,
                            entrySaveError = formatCleanSupabaseError(err),
                        )
                    }
                    return@launch
                }
            } else {
                existingAttachmentPath
            }

            val saveRes = repository.saveTransaction(
                id = existingId,
                fundId = fundId,
                txnDate = txnDate,
                direction = direction,
                amount = amount,
                categoryId = categoryId,
                descriptionGu = descriptionGu,
                descriptionEn = descriptionEn,
                voucherNo = voucherNo,
                attachmentPath = attachmentPath,
                internalRef = internalRef,
            )
            saveRes.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSavingEntry = false, entrySaveError = null) }
                    onSaved()
                    loadEntriesSuspend()
                    if (_uiState.value.permissions.canAccessApprovals) {
                        loadApprovalsSuspend()
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingEntry = false,
                            entrySaveError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun runWorkflowAction(
        kind: String,
        id: String,
        action: String,
        reason: String? = null,
    ) {
        val key = "$kind:$id:$action"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.callWorkflow(kind = kind, id = id, action = action, reason = reason)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemKey = null) }
                    val perms = _uiState.value.permissions
                    if (kind == "transaction" && perms.canAccessEntries) loadEntriesSuspend()
                    if (kind == "statement" && perms.canAccessBalances) loadStatementsSuspend()
                    if (perms.canAccessApprovals) loadApprovalsSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun createReversal(id: String, reason: String, successBanner: String) {
        val key = "reversal:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.createReversal(id = id, reason = reason)
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            bannerMessage = successBanner,
                        )
                    }
                    loadEntriesSuspend()
                    if (_uiState.value.permissions.canAccessApprovals) loadApprovalsSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    // --- Donations Pledge Actions ---

    fun confirmPledge(id: String, bannerFormat: String) {
        val key = "pledge_confirm:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.confirmPledge(id)
            res.fold(
                onSuccess = { receiptNo ->
                    val displayReceipt = receiptNo.ifBlank { "—" }
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            bannerMessage = String.format(Locale.getDefault(), bannerFormat, displayReceipt),
                        )
                    }
                    loadPledgesSuspend()
                    if (_uiState.value.permissions.canAccessApprovals) loadApprovalsSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun rejectPledge(id: String, reason: String) {
        val key = "pledge_reject:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.rejectPledge(id = id, reason = reason)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemKey = null) }
                    loadPledgesSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    // --- Student Aid Officer Actions ---

    fun loadAidDocumentsIfNeeded(applicationId: String, force: Boolean = false) {
        val existing = _uiState.value.aidDocumentsByAppId[applicationId]
        if (!force && existing != null && (existing.hasLoaded || existing.isLoading)) return
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = state.aidDocumentsByAppId.toMutableMap()
                updated[applicationId] = (existing ?: AidDocumentsState()).copy(
                    isLoading = true,
                    errorMessage = null,
                )
                state.copy(aidDocumentsByAppId = updated)
            }
            val res = repository.fetchAidDocuments(applicationId)
            res.fold(
                onSuccess = { docs ->
                    _uiState.update { state ->
                        val updated = state.aidDocumentsByAppId.toMutableMap()
                        updated[applicationId] = AidDocumentsState(
                            isLoading = false,
                            items = docs,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                        state.copy(aidDocumentsByAppId = updated)
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        val updated = state.aidDocumentsByAppId.toMutableMap()
                        updated[applicationId] = AidDocumentsState(
                            isLoading = false,
                            items = emptyList(),
                            errorMessage = formatCleanSupabaseError(err),
                            hasLoaded = true,
                        )
                        state.copy(aidDocumentsByAppId = updated)
                    }
                },
            )
        }
    }

    fun startAidReview(id: String) {
        val key = "aid_review:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.aidStartReview(id)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemKey = null) }
                    loadAidSuspend(_uiState.value.aidFilter)
                    refreshBadgesSuspend(_uiState.value.permissions)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun decideAid(id: String, approve: Boolean, amount: Double?, note: String?) {
        val key = "aid_decide:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.aidDecide(id = id, approve = approve, amount = amount, note = note)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemKey = null) }
                    loadAidSuspend(_uiState.value.aidFilter)
                    refreshBadgesSuspend(_uiState.value.permissions)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun disburseAid(id: String, bannerFormat: String) {
        val key = "aid_disburse:$id"
        if (_uiState.value.busyItemKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemKey = key, actionErrorMessage = null) }
            val res = repository.aidDisburse(id)
            res.fold(
                onSuccess = { entryId ->
                    val displayId = entryId.ifBlank { "—" }
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            bannerMessage = String.format(Locale.getDefault(), bannerFormat, displayId),
                        )
                    }
                    loadAidSuspend(_uiState.value.aidFilter)
                    refreshBadgesSuspend(_uiState.value.permissions)
                    if (_uiState.value.permissions.canAccessApprovals) loadApprovalsSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    // --- Balances (Bank Statements) Actions ---

    fun saveAndSubmitStatement(
        fundId: String,
        asOfDate: String,
        closingBalance: Double,
        fileName: String?,
        mimeType: String?,
        fileBytes: ByteArray,
        successBanner: String,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStatement = true, statementSaveError = null) }
            val uploadRes = repository.uploadPrivateFile(
                folder = "statements",
                fileName = fileName,
                mimeType = mimeType,
                bytes = fileBytes,
            )
            val statementPath = uploadRes.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        isSavingStatement = false,
                        statementSaveError = formatCleanSupabaseError(err),
                    )
                }
                return@launch
            }

            val res = repository.saveAndSubmitStatement(
                fundId = fundId,
                asOfDate = asOfDate,
                closingBalance = closingBalance,
                statementPath = statementPath,
            )
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSavingStatement = false,
                            statementSaveError = null,
                            bannerMessage = successBanner,
                        )
                    }
                    onSaved()
                    loadStatementsSuspend()
                    if (_uiState.value.permissions.canAccessApprovals) loadApprovalsSuspend()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingStatement = false,
                            statementSaveError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    // --- Signed Attachment Open ---

    fun openSignedAttachment(
        bucket: String,
        rawPath: String,
        itemKey: String,
        onUrlReady: (String) -> Unit,
    ) {
        if (_uiState.value.openingAttachmentKey != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(openingAttachmentKey = itemKey, actionErrorMessage = null) }
            val res = repository.createSignedUrl(bucket = bucket, rawPath = rawPath)
            res.fold(
                onSuccess = { url ->
                    _uiState.update { it.copy(openingAttachmentKey = null) }
                    onUrlReady(url)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            openingAttachmentKey = null,
                            actionErrorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }
}
