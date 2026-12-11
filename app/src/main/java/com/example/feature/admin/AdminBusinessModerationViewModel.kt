package com.example.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.business.AdminBusinessListingItem
import com.example.feature.business.AdminBusinessStatusFilter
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
)

class AdminBusinessModerationViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminBusinessModerationUiState())
    val uiState: StateFlow<AdminBusinessModerationUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var requestSeq: Long = 0L
    private var currentOffset: Int = 0

    init {
        loadFirstPage()
    }

    fun onStatusSelected(status: AdminBusinessStatusFilter) {
        if (_uiState.value.selectedStatus == status) return
        _uiState.update { it.copy(selectedStatus = status, actionError = null) }
        loadFirstPage()
    }

    fun onQueryChanged(newQuery: String) {
        if (_uiState.value.query == newQuery) return
        _uiState.update { it.copy(query = newQuery, actionError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadFirstPage()
        }
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        searchJob?.cancel()
        _uiState.update { it.copy(query = "", actionError = null) }
        loadFirstPage()
    }

    fun refresh() {
        loadFirstPage()
    }

    fun retry() {
        if (_uiState.value.listings.isEmpty()) {
            loadFirstPage()
        } else {
            loadMore()
        }
    }

    private fun loadFirstPage() {
        val snapshot = _uiState.value
        val seq = ++requestSeq
        currentOffset = 0

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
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
                    currentOffset = page.size
                    _uiState.update {
                        it.copy(
                            listings = page,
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

        viewModelScope.launch {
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
                    val combined = snapshot.listings + page
                    currentOffset = combined.size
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

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 350L
        const val MIN_REJECT_REASON_CHARS = 5
    }
}
