package com.example.feature.admin

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.model.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RelationshipsTab {
    REQUESTS,
    LIST,
    ADD_PROPOSE,
}

data class RelationshipProposalFormState(
    val action: RelationshipAction = RelationshipAction.ADD,
    val existingRelationship: RelationshipListItem? = null,
    val personA: PersonRef? = null,
    val personB: PersonRef? = null,
    val relationshipType: RelationshipTypeOption = RelationshipTypeOption.PARENT_CHILD,
    val validFrom: String = "",
    val validTo: String = "",
    val note: String = "",
    val isSubmitting: Boolean = false,
    val validationError: String? = null,
    val submitError: String? = null,
    val successBanner: String? = null,
    val duplicateLoading: Boolean = false,
    val duplicateMatches: List<RelationshipListItem> = emptyList(),
    val duplicateLookupError: String? = null,
)

data class AdminRelationshipsUiState(
    val selectedTab: RelationshipsTab = RelationshipsTab.REQUESTS,
    // Tab 1: Requests
    val requestsScope: RelationshipScope = RelationshipScope.PENDING,
    val requestsLoading: Boolean = false,
    val requestsLoaded: Boolean = false,
    val requests: List<RelationshipRequestItem> = emptyList(),
    val requestsError: String? = null,
    val requestActionBusy: Boolean = false,
    // Tab 2: Relationships List
    val listSearch: String = "",
    val listStatusFilter: RelationshipStatusFilter = RelationshipStatusFilter.ALL,
    val listLoadingInitial: Boolean = false,
    val listLoadingMore: Boolean = false,
    val listLoaded: Boolean = false,
    val listItems: List<RelationshipListItem> = emptyList(),
    val listTotalCount: Int? = null,
    val listHasMore: Boolean = false,
    val listError: String? = null,
    val listActionBusy: Boolean = false,
    val listScrollResetToken: Int = 0,
    // Tab 3: Add / Propose
    val proposal: RelationshipProposalFormState = RelationshipProposalFormState(),
)

class AdminRelationshipsViewModel(
    val repository: AdminRelationshipRepository = AdminRelationshipRepository(),
    val personRepository: AdminPersonRepository = AdminPersonRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminRelationshipsUiState())
    val uiState: StateFlow<AdminRelationshipsUiState> = _uiState.asStateFlow()

    val listState: LazyListState = LazyListState()

    private var requestsSeq = 0L
    private var listSeq = 0L
    private var currentListOffset = 0
    private var listSearchJob: Job? = null
    private var listLoadJob: Job? = null
    private var listLoadMoreJob: Job? = null

    fun ensureLoaded() {
        if (!_uiState.value.requestsLoaded && !_uiState.value.requestsLoading) {
            loadRequests()
        }
    }

    fun selectTab(tab: RelationshipsTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            RelationshipsTab.REQUESTS -> {
                if (!_uiState.value.requestsLoaded && !_uiState.value.requestsLoading) {
                    loadRequests()
                }
            }

            RelationshipsTab.LIST -> {
                if (!_uiState.value.listLoaded && !_uiState.value.listLoadingInitial) {
                    loadRelationshipsFirstPage()
                }
            }

            RelationshipsTab.ADD_PROPOSE -> Unit
        }
    }

    // ---- Tab 1: Requests ----

    fun onScopeSelected(scope: RelationshipScope) {
        if (_uiState.value.requestsScope == scope) return
        _uiState.update { it.copy(requestsScope = scope) }
        loadRequests()
    }

    fun loadRequests() {
        val seq = ++requestsSeq
        val scope = _uiState.value.requestsScope
        viewModelScope.launch {
            _uiState.update { it.copy(requestsLoading = true, requestsError = null) }
            val result = repository.listRelationshipRequests(scope = scope)
            if (seq != requestsSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            requestsLoading = false,
                            requestsLoaded = true,
                            requests = list,
                            requestsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            requestsLoading = false,
                            requestsLoaded = true,
                            requestsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun submitSubAdminRecommendation(
        requestId: String,
        recommend: Boolean,
        note: String?,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.requestActionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(requestActionBusy = true, requestsError = null) }
            repository.recommendRelationship(
                requestId = requestId,
                recommend = recommend,
                note = note,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(requestActionBusy = false) }
                    loadRequests()
                    onMutated()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            requestActionBusy = false,
                            requestsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun submitSuperAdminDecision(
        requestId: String,
        approve: Boolean,
        note: String?,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.requestActionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(requestActionBusy = true, requestsError = null) }
            repository.decideRelationship(
                requestId = requestId,
                approve = approve,
                note = note,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(requestActionBusy = false) }
                    loadRequests()
                    if (_uiState.value.listLoaded) {
                        loadRelationshipsFirstPage()
                    }
                    onMutated()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            requestActionBusy = false,
                            requestsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 2: Relationships List ----

    fun onListSearchChanged(query: String) {
        _uiState.update { it.copy(listSearch = query) }
        listLoadMoreJob?.cancel()
        listSearchJob?.cancel()
        listSearchJob = viewModelScope.launch {
            delay(300)
            loadRelationshipsFirstPage(resetScroll = true)
        }
    }

    fun onListStatusFilterSelected(filter: RelationshipStatusFilter) {
        if (_uiState.value.listStatusFilter == filter) return
        _uiState.update { it.copy(listStatusFilter = filter) }
        loadRelationshipsFirstPage(resetScroll = true)
    }

    fun loadRelationshipsFirstPage(resetScroll: Boolean = false) {
        listLoadJob?.cancel()
        listLoadMoreJob?.cancel()
        val seq = ++listSeq
        val state = _uiState.value
        currentListOffset = 0
        listLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    listLoadingInitial = true,
                    listLoadingMore = false,
                    listError = null,
                    listScrollResetToken = if (resetScroll) it.listScrollResetToken + 1 else it.listScrollResetToken,
                )
            }
            val result = repository.listRelationshipsDetailed(
                search = state.listSearch,
                limit = AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE,
                offset = 0,
                status = state.listStatusFilter.rpcValue,
            )
            if (seq != listSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    currentListOffset = page.size
                    val total = page.firstOrNull()?.totalCount
                    val hasMore = if (total != null) {
                        page.size < total
                    } else {
                        page.size >= AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE
                    }
                    _uiState.update {
                        it.copy(
                            listLoadingInitial = false,
                            listLoadingMore = false,
                            listLoaded = true,
                            listItems = page,
                            listTotalCount = total,
                            listHasMore = hasMore,
                            listError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            listLoadingInitial = false,
                            listLoadingMore = false,
                            listLoaded = true,
                            listError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun loadRelationshipsNextPage() {
        val state = _uiState.value
        if (state.listLoadingInitial || state.listLoadingMore || !state.listHasMore) return
        val seq = listSeq
        val offset = currentListOffset
        listLoadMoreJob?.cancel()
        listLoadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(listLoadingMore = true, listError = null) }
            val result = repository.listRelationshipsDetailed(
                search = state.listSearch,
                limit = AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE,
                offset = offset,
                status = state.listStatusFilter.rpcValue,
            )
            if (seq != listSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val combined = (state.listItems + page).distinctBy { it.id }
                    currentListOffset = offset + page.size
                    val total = page.firstOrNull()?.totalCount ?: state.listTotalCount
                    val hasMore = when {
                        page.isEmpty() -> false
                        total != null -> combined.size < total
                        else -> page.size >= AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE
                    }
                    _uiState.update {
                        it.copy(
                            listLoadingMore = false,
                            listItems = combined,
                            listTotalCount = total,
                            listHasMore = hasMore,
                            listError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            listLoadingMore = false,
                            listError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun resolvePendingRelationship(
        relationshipId: String,
        approve: Boolean,
        note: String?,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.listActionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(listActionBusy = true, listError = null) }
            repository.resolvePendingRelationship(
                relationshipId = relationshipId,
                approve = approve,
                note = note,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(listActionBusy = false) }
                    loadRelationshipsFirstPage()
                    if (_uiState.value.requestsLoaded) {
                        loadRequests()
                    }
                    onMutated()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            listActionBusy = false,
                            listError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun openProposalFromExisting(
        item: RelationshipListItem,
        action: RelationshipAction,
    ) {
        val personA = item.personAId?.takeIf { it.isNotBlank() }?.let { id ->
            PersonRef(
                id = id,
                nameGu = item.personANameGu,
                nameEn = item.personANameEn,
                personCode = item.personACode,
            )
        }
        val personB = item.personBId?.takeIf { it.isNotBlank() }?.let { id ->
            PersonRef(
                id = id,
                nameGu = item.personBNameGu,
                nameEn = item.personBNameEn,
                personCode = item.personBCode,
            )
        }
        _uiState.update {
            it.copy(
                selectedTab = RelationshipsTab.ADD_PROPOSE,
                proposal = RelationshipProposalFormState(
                    action = action,
                    existingRelationship = item,
                    personA = personA,
                    personB = personB,
                    relationshipType = RelationshipTypeOption.fromRaw(item.relationshipType),
                    validFrom = item.validFrom?.take(10).orEmpty(),
                    validTo = item.validTo?.take(10).orEmpty(),
                ),
            )
        }
    }

    // ---- Tab 3: Add / Propose ----

    fun updateProposal(transform: (RelationshipProposalFormState) -> RelationshipProposalFormState) {
        _uiState.update { state ->
            state.copy(
                proposal = transform(state.proposal).copy(
                    validationError = null,
                    submitError = null,
                    successBanner = null,
                ),
            )
        }
    }

    fun onSelectExistingRelationship(item: RelationshipListItem) {
        val personA = item.personAId?.takeIf { it.isNotBlank() }?.let { id ->
            PersonRef(
                id = id,
                nameGu = item.personANameGu,
                nameEn = item.personANameEn,
                personCode = item.personACode,
            )
        }
        val personB = item.personBId?.takeIf { it.isNotBlank() }?.let { id ->
            PersonRef(
                id = id,
                nameGu = item.personBNameGu,
                nameEn = item.personBNameEn,
                personCode = item.personBCode,
            )
        }
        _uiState.update { state ->
            state.copy(
                proposal = state.proposal.copy(
                    existingRelationship = item,
                    personA = personA ?: state.proposal.personA,
                    personB = personB ?: state.proposal.personB,
                    relationshipType = RelationshipTypeOption.fromRaw(item.relationshipType),
                    validFrom = item.validFrom?.take(10).orEmpty(),
                    validTo = item.validTo?.take(10).orEmpty(),
                    validationError = null,
                    submitError = null,
                    successBanner = null,
                    duplicateMatches = emptyList(),
                    duplicateLookupError = null,
                ),
            )
        }
    }

    fun validateProposal(strings: AppStrings): Boolean {
        val p = _uiState.value.proposal
        if (p.action.requiresExistingRelationship && p.existingRelationship == null) {
            _uiState.update { it.copy(proposal = it.proposal.copy(validationError = strings.relErrExistingRequired)) }
            return false
        }
        val a = p.personA
        val b = p.personB
        if (a == null || b == null || a.id.isBlank() || b.id.isBlank()) {
            _uiState.update { it.copy(proposal = it.proposal.copy(validationError = strings.relErrPersonsRequired)) }
            return false
        }
        if (a.id == b.id) {
            _uiState.update { it.copy(proposal = it.proposal.copy(validationError = strings.relErrSamePerson)) }
            return false
        }
        return true
    }

    fun submitProposalOrCreate(
        userRole: UserRole,
        strings: AppStrings,
        onMutated: () -> Unit,
    ) {
        val p = _uiState.value.proposal
        if (p.isSubmitting) return
        if (!validateProposal(strings)) return

        val personAId = p.personA!!.id
        val personBId = p.personB!!.id
        val isImmediateSuperAdminCreate = userRole == UserRole.SUPER_ADMIN && p.action == RelationshipAction.ADD

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    proposal = it.proposal.copy(
                        isSubmitting = true,
                        validationError = null,
                        submitError = null,
                        successBanner = null,
                        duplicateMatches = emptyList(),
                        duplicateLookupError = null,
                    ),
                )
            }

            val result = if (isImmediateSuperAdminCreate) {
                val data = buildAdminCreateRelationshipPayload(
                    personAId = personAId,
                    personBId = personBId,
                    relationshipType = p.relationshipType,
                    validFrom = p.validFrom,
                    validTo = p.validTo,
                )
                repository.adminCreateRelationship(data)
            } else {
                val data = buildProposeRelationshipPayload(
                    action = p.action,
                    existingRelationshipId = p.existingRelationship?.id,
                    personAId = personAId,
                    personBId = personBId,
                    relationshipType = p.relationshipType,
                    validFrom = p.validFrom,
                    validTo = p.validTo,
                    note = p.note,
                )
                repository.proposeRelationship(data)
            }

            result.fold(
                onSuccess = {
                    val banner = if (isImmediateSuperAdminCreate) {
                        strings.relAddCreatedBanner
                    } else {
                        strings.relAddProposalSentBanner
                    }
                    _uiState.update {
                        it.copy(
                            proposal = RelationshipProposalFormState(
                                action = RelationshipAction.ADD,
                                successBanner = banner,
                            ),
                        )
                    }
                    loadRequests()
                    if (_uiState.value.listLoaded) {
                        loadRelationshipsFirstPage()
                    }
                    onMutated()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    val isDup = isDuplicateRelationshipError(clean) ||
                        isDuplicateRelationshipError(error.message)
                    _uiState.update {
                        it.copy(
                            proposal = it.proposal.copy(
                                isSubmitting = false,
                                submitError = clean,
                                duplicateLoading = isDup,
                            ),
                        )
                    }
                    if (isDup) {
                        loadDuplicatePairRelationships(personAId = personAId, personBId = personBId)
                    }
                },
            )
        }
    }

    private fun loadDuplicatePairRelationships(personAId: String, personBId: String) {
        viewModelScope.launch {
            repository.listRelationshipsDetailed(
                search = null,
                limit = AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE,
                offset = 0,
                status = null,
                personAId = personAId,
                personBId = personBId,
            ).fold(
                onSuccess = { matches ->
                    _uiState.update {
                        it.copy(
                            proposal = it.proposal.copy(
                                duplicateLoading = false,
                                duplicateMatches = matches,
                                duplicateLookupError = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            proposal = it.proposal.copy(
                                duplicateLoading = false,
                                duplicateLookupError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }
}
