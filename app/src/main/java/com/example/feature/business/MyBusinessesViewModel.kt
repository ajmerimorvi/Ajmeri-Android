package com.example.feature.business

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BusinessAuditLoadState {
    data object Loading : BusinessAuditLoadState
    data class Loaded(val items: List<BusinessAuditItem>) : BusinessAuditLoadState
    data class Error(val message: String) : BusinessAuditLoadState
}

data class MyBusinessesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val listings: List<MyBusinessListingItem> = emptyList(),
    val errorMessage: String? = null,
    val statsById: Map<String, BusinessOwnerStats?> = emptyMap(),
    val expandedAuditIds: Set<String> = emptySet(),
    val auditById: Map<String, BusinessAuditLoadState> = emptyMap(),
    val deletingId: String? = null,
    val actionErrorMessage: String? = null,
    val showEditSubmittedBanner: Boolean = false,
)

class MyBusinessesViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyBusinessesUiState())
    val uiState: StateFlow<MyBusinessesUiState> = _uiState.asStateFlow()

    init {
        load(isRefresh = false)
    }

    fun load(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoading = !isRefresh && state.listings.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = if (isRefresh) state.errorMessage else null,
                    actionErrorMessage = null,
                )
            }
            repository.listMyBusinessListings().fold(
                onSuccess = { rows ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            listings = rows,
                            errorMessage = null,
                        )
                    }
                    loadStatsForListings(rows)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun refresh() {
        load(isRefresh = true)
    }

    fun showEditSubmittedBanner() {
        _uiState.update { it.copy(showEditSubmittedBanner = true) }
    }

    fun dismissEditSubmittedBanner() {
        _uiState.update { it.copy(showEditSubmittedBanner = false) }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionErrorMessage = null) }
    }

    fun toggleHistory(businessId: String) {
        val id = businessId.trim()
        if (id.isEmpty()) return
        val currentlyExpanded = id in _uiState.value.expandedAuditIds
        if (currentlyExpanded) {
            _uiState.update { it.copy(expandedAuditIds = it.expandedAuditIds - id) }
            return
        }
        _uiState.update { it.copy(expandedAuditIds = it.expandedAuditIds + id) }
        val existing = _uiState.value.auditById[id]
        if (existing !is BusinessAuditLoadState.Loaded && existing !is BusinessAuditLoadState.Loading) {
            loadAuditHistory(id)
        }
    }

    fun retryHistory(businessId: String) {
        val id = businessId.trim()
        if (id.isEmpty()) return
        _uiState.update { it.copy(expandedAuditIds = it.expandedAuditIds + id) }
        loadAuditHistory(id)
    }

    fun deleteListing(
        businessId: String,
        onDeleted: () -> Unit,
    ) {
        val id = businessId.trim()
        if (id.isEmpty() || _uiState.value.deletingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingId = id, actionErrorMessage = null) }
            repository.deleteMyBusinessListing(id).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            deletingId = null,
                            expandedAuditIds = state.expandedAuditIds - id,
                            auditById = state.auditById - id,
                        )
                    }
                    onDeleted()
                    load(isRefresh = true)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            deletingId = null,
                            actionErrorMessage = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    private fun loadAuditHistory(businessId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(auditById = state.auditById + (businessId to BusinessAuditLoadState.Loading))
            }
            repository.listBusinessAudit(businessId).fold(
                onSuccess = { items ->
                    _uiState.update { state ->
                        state.copy(auditById = state.auditById + (businessId to BusinessAuditLoadState.Loaded(items)))
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            auditById = state.auditById + (
                                businessId to BusinessAuditLoadState.Error(formatCleanSupabaseError(error))
                            ),
                        )
                    }
                },
            )
        }
    }

    private fun loadStatsForListings(rows: List<MyBusinessListingItem>) {
        val ids = rows.mapNotNull { it.id?.trim()?.takeIf { id -> id.isNotEmpty() } }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val fetched = coroutineScope {
                ids.map { id ->
                    async {
                        val stats = repository.getBusinessOwnerStats(id).getOrNull()
                        id to stats
                    }
                }.awaitAll()
            }.toMap()
            _uiState.update { state ->
                state.copy(statsById = state.statsById + fetched)
            }
        }
    }
}
