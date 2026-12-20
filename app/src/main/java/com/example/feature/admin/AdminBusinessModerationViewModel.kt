package com.example.feature.admin

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.business.AdminBusinessListingItem
import com.example.feature.business.AdminBusinessStatusFilter
import com.example.feature.business.BusinessAuditItem
import com.example.feature.business.BusinessRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminBusinessModerationUiState(
    val selectedStatus: AdminBusinessStatusFilter = AdminBusinessStatusFilter.ALL,
    val query: String = "",
    val listings: List<AdminBusinessListingItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val busyItemId: String? = null,
    val actionError: String? = null,
    val successBanner: String? = null,
    val scrollResetToken: Int = 0,
    val expandedAuditIds: Set<String> = emptySet(),
    val auditById: Map<String, List<BusinessAuditItem>> = emptyMap(),
    val auditLoadingIds: Set<String> = emptySet(),
    val auditErrorById: Map<String, String> = emptyMap(),
)

class AdminBusinessModerationViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminBusinessModerationUiState())
    val uiState: StateFlow<AdminBusinessModerationUiState> = _uiState.asStateFlow()

    val listState: LazyListState = LazyListState()

    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var requestSeq: Long = 0L
    private var currentOffset: Int = 0

    init {
        loadFirstPage(resetScroll = false)
    }

    fun onStatusSelected(status: AdminBusinessStatusFilter) {
        if (_uiState.value.selectedStatus == status) return
        _uiState.update { it.copy(selectedStatus = status, actionError = null) }
        loadFirstPage(resetScroll = true)
    }

    fun clearSuccessBanner() {
        _uiState.update { it.copy(successBanner = null) }
    }

    fun onQueryChanged(newQuery: String) {
        if (_uiState.value.query == newQuery) return
        _uiState.update { it.copy(query = newQuery, actionError = null) }
        loadMoreJob?.cancel()
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadFirstPage(resetScroll = true)
        }
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        searchJob?.cancel()
        _uiState.update { it.copy(query = "", actionError = null) }
        loadFirstPage(resetScroll = true)
    }

    fun refresh() {
        loadFirstPage(resetScroll = false)
    }

    fun retry() {
        if (_uiState.value.listings.isEmpty()) {
            loadFirstPage(resetScroll = false)
        } else {
            loadMore()
        }
    }

    private fun loadFirstPage(resetScroll: Boolean = false) {
        val snapshot = _uiState.value
        loadJob?.cancel()
        loadMoreJob?.cancel()
        val seq = ++requestSeq
        currentOffset = 0

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    scrollResetToken = if (resetScroll) it.scrollResetToken + 1 else it.scrollResetToken,
                )
            }

            val result = repository.listBusinessListingsAdmin(
                status = snapshot.selectedStatus.rpcValue,
                query = snapshot.query,
                offset = 0,
                limit = BusinessRepository.ADMIN_PAGE_SIZE,
            )
            if (seq != requestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    // Ensure live listings with pending_business_changes always appear under Pending
                    val combinedPage = if (snapshot.selectedStatus == AdminBusinessStatusFilter.PENDING) {
                        val livePendingEdits = repository.listBusinessListingsAdmin(
                            status = AdminBusinessStatusFilter.LIVE.rpcValue,
                            query = snapshot.query,
                            offset = 0,
                            limit = BusinessRepository.ADMIN_PAGE_SIZE,
                        ).getOrNull().orEmpty().filter { it.hasPendingEdit }
                        if (seq != requestSeq) return@launch
                        val seenIds = HashSet<String>()
                        (page + livePendingEdits).filter { item ->
                            val id = item.id.takeIf(String::isNotBlank)
                            id == null || seenIds.add(id)
                        }
                    } else {
                        page
                    }
                    currentOffset = page.size
                    _uiState.update {
                        it.copy(
                            listings = combinedPage,
                            isLoadingInitial = false,
                            hasMore = page.size >= BusinessRepository.ADMIN_PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            listings = emptyList(),
                            isLoadingInitial = false,
                            hasMore = false,
                            errorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun loadMore() {
        val snapshot = _uiState.value
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return

        val seq = requestSeq
        val offset = currentOffset

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }

            val result = repository.listBusinessListingsAdmin(
                status = snapshot.selectedStatus.rpcValue,
                query = snapshot.query,
                offset = offset,
                limit = BusinessRepository.ADMIN_PAGE_SIZE,
            )
            if (seq != requestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.listings.mapNotNull { it.id.takeIf(String::isNotBlank) }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.id.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.listings + uniqueNew
                    currentOffset = offset + page.size
                    _uiState.update {
                        it.copy(
                            listings = combined,
                            isLoadingMore = false,
                            hasMore = page.size >= BusinessRepository.ADMIN_PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun verifyListing(id: String) {
        if (_uiState.value.busyItemId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemId = id, actionError = null) }
            val result = repository.verifyBusinessListing(id)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemId = null) }
                    loadFirstPage()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            actionError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun setStatus(
        id: String,
        newStatus: String,
        reason: String? = null,
    ) {
        if (_uiState.value.busyItemId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemId = id, actionError = null) }
            val result = repository.setBusinessStatus(id = id, status = newStatus, reason = reason)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(busyItemId = null) }
                    loadFirstPage()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            actionError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun approveOwnerChanges(
        id: String,
        successMessage: String,
    ) {
        if (_uiState.value.busyItemId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemId = id, actionError = null, successBanner = null) }
            val result = repository.approveMyBusinessEdit(id)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            successBanner = successMessage,
                            expandedAuditIds = it.expandedAuditIds + id,
                        )
                    }
                    loadFirstPage()
                    refreshAuditHistory(id)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            actionError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun rejectOwnerChanges(
        id: String,
        reason: String,
        successMessage: String,
    ) {
        val trimmedReason = reason.trim()
        if (_uiState.value.busyItemId != null || trimmedReason.length < MIN_REJECT_REASON_CHARS) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyItemId = id, actionError = null, successBanner = null) }
            val result = repository.rejectMyBusinessEdit(id = id, reason = trimmedReason)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            successBanner = successMessage,
                            expandedAuditIds = it.expandedAuditIds + id,
                        )
                    }
                    loadFirstPage()
                    refreshAuditHistory(id)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            actionError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    fun toggleAuditHistory(id: String) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        val currentlyExpanded = cleanId in _uiState.value.expandedAuditIds
        if (currentlyExpanded) {
            _uiState.update { it.copy(expandedAuditIds = it.expandedAuditIds - cleanId) }
            return
        }
        _uiState.update { it.copy(expandedAuditIds = it.expandedAuditIds + cleanId) }
        if (cleanId !in _uiState.value.auditById && cleanId !in _uiState.value.auditLoadingIds) {
            refreshAuditHistory(cleanId)
        }
    }

    fun refreshAuditHistory(id: String) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    auditLoadingIds = it.auditLoadingIds + cleanId,
                    auditErrorById = it.auditErrorById - cleanId,
                )
            }
            repository.listBusinessAudit(cleanId).fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            auditById = it.auditById + (cleanId to items),
                            auditLoadingIds = it.auditLoadingIds - cleanId,
                            auditErrorById = it.auditErrorById - cleanId,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            auditLoadingIds = it.auditLoadingIds - cleanId,
                            auditErrorById = it.auditErrorById + (cleanId to formatCleanSupabaseError(err)),
                        )
                    }
                },
            )
        }
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 350L
        const val MIN_REJECT_REASON_CHARS = 5
    }
}
