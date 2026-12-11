package com.example.feature.tree

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

data class TreeSearchUiState(
    val query: String = "",
    val hits: List<TreeSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearchedOnce: Boolean = false,
    val searchError: String? = null,
    val myTreePersonId: String? = null,
)

data class FamilyTreeUiState(
    val rootPersonId: String? = null,
    val selectedRange: TreeRangeOption = TreeRangeOption.CLOSE_FAMILY,
    val viewMode: TreeViewMode = TreeViewMode.FULL,
    val isLoading: Boolean = false,
    val response: FamilyTreeResponse? = null,
    val errorMessage: String? = null,
)

private data class TreeLoadKey(
    val rootPersonId: String,
    val range: TreeRangeOption,
    val viewMode: TreeViewMode,
)

class FamilyTreeViewModel(
    private val repository: FamilyTreeRepository = FamilyTreeRepository(),
) : ViewModel() {

    private val _searchState = MutableStateFlow(TreeSearchUiState())
    val searchState: StateFlow<TreeSearchUiState> = _searchState.asStateFlow()

    private val _treeState = MutableStateFlow(FamilyTreeUiState())
    val treeState: StateFlow<FamilyTreeUiState> = _treeState.asStateFlow()

    private var searchDebounceJob: Job? = null
    private var searchRequestSeq: Long = 0L
    private var inFlightSearchQuery: String? = null
    private var myTreeJob: Job? = null
    private var myTreeLoaded: Boolean = false

    private var treeRequestSeq: Long = 0L
    private var activeTreeLoadKey: TreeLoadKey? = null
    private var loadedTreeKey: TreeLoadKey? = null

    fun ensureSearchInitialized(isGuest: Boolean = false) {
        if (!isGuest) {
            ensureMyTreePersonLoaded()
        }
        val current = _searchState.value
        if (!current.hasSearchedOnce && !current.isSearching && current.query.isBlank()) {
            scheduleSearch(query = "", immediate = true)
        }
    }

    fun ensureMyTreePersonLoaded() {
        if (myTreeLoaded || myTreeJob?.isActive == true) return
        myTreeJob = viewModelScope.launch {
            repository.getMyTreePerson().fold(
                onSuccess = { personId ->
                    myTreeLoaded = true
                    _searchState.update { it.copy(myTreePersonId = personId) }
                },
                onFailure = {
                    // Gracefully keep "My tree" hidden if user has no linked person or RPC returns null/error
                    myTreeLoaded = true
                    _searchState.update { it.copy(myTreePersonId = null) }
                },
            )
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        if (_searchState.value.query == newQuery) return
        _searchState.update { it.copy(query = newQuery) }
        scheduleSearch(query = newQuery, immediate = false)
    }

    fun onSearchSubmit() {
        scheduleSearch(query = _searchState.value.query, immediate = true)
    }

    fun onClearSearch() {
        if (_searchState.value.query.isEmpty()) return
        _searchState.update { it.copy(query = "") }
        scheduleSearch(query = "", immediate = true)
    }

    fun retrySearch() {
        scheduleSearch(query = _searchState.value.query, immediate = true, force = true)
    }

    private fun scheduleSearch(
        query: String,
        immediate: Boolean,
        force: Boolean = false,
    ) {
        // Cancel only the pending debounce timer — never abort an in-flight Supabase HTTP call.
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            if (!immediate) {
                delay(SEARCH_DEBOUNCE_MS)
            }
            executeSearch(query = query, force = force)
        }
    }

    private fun executeSearch(query: String, force: Boolean = false) {
        val normalized = query.trim()
        if (!force && _searchState.value.isSearching && inFlightSearchQuery == normalized) {
            return
        }

        val requestSeq = ++searchRequestSeq
        inFlightSearchQuery = normalized

        viewModelScope.launch {
            _searchState.update {
                it.copy(
                    isSearching = true,
                    searchError = null,
                )
            }

            try {
                val result = repository.searchTreePeople(
                    search = normalized,
                    limit = FamilyTreeRepository.DEFAULT_SEARCH_LIMIT,
                )

                // Ignore stale responses if a newer search has been dispatched
                if (requestSeq != searchRequestSeq) return@launch

                result.fold(
                    onSuccess = { results ->
                        _searchState.update {
                            it.copy(
                                hits = results,
                                isSearching = false,
                                hasSearchedOnce = true,
                                searchError = null,
                            )
                        }
                    },
                    onFailure = { error ->
                        _searchState.update {
                            it.copy(
                                hits = emptyList(),
                                isSearching = false,
                                hasSearchedOnce = true,
                                searchError = error.toDisplayMessage(),
                            )
                        }
                    },
                )
            } finally {
                if (requestSeq == searchRequestSeq) {
                    inFlightSearchQuery = null
                }
            }
        }
    }

    fun applySavedViewMode(savedMode: TreeViewMode) {
        val current = _treeState.value
        if (current.viewMode == savedMode) return
        _treeState.update { it.copy(viewMode = savedMode) }
        val rootId = current.rootPersonId
        if (!rootId.isNullOrBlank() && loadedTreeKey != null) {
            fetchTree(
                TreeLoadKey(
                    rootPersonId = rootId,
                    range = current.selectedRange,
                    viewMode = savedMode,
                ),
            )
        }
    }

    fun loadTree(rootPersonId: String, forceRefresh: Boolean = false) {
        val trimmedId = rootPersonId.trim()
        if (trimmedId.isEmpty()) return

        val current = _treeState.value
        val targetKey = TreeLoadKey(
            rootPersonId = trimmedId,
            range = current.selectedRange,
            viewMode = current.viewMode,
        )

        if (!forceRefresh) {
            if (activeTreeLoadKey == targetKey && current.isLoading) return
            if (loadedTreeKey == targetKey && current.response != null && current.errorMessage == null) return
        }

        fetchTree(targetKey)
    }

    /**
     * Loops RPC `export_community_tree_phase5` with p_offset = 0, 1000, 2000... and p_limit = 1000
     * until a page returns fewer than 1000 rows.
     */
    suspend fun exportWholeCommunity(
        onProgress: (loadedRows: Int) -> Unit,
    ): Result<List<JsonObject>> {
        val pageSize = FamilyTreeRepository.COMMUNITY_EXPORT_PAGE_SIZE
        val allRows = mutableListOf<JsonObject>()
        var offset = 0
        while (true) {
            val pageResult = repository.exportCommunityTreePage(
                offset = offset,
                limit = pageSize,
            )
            val page = pageResult.getOrElse { error ->
                return Result.failure(error)
            }
            allRows.addAll(page)
            onProgress(allRows.size)
            if (page.size < pageSize) {
                break
            }
            offset += pageSize
        }
        return Result.success(allRows)
    }

    fun onSelectRange(range: TreeRangeOption) {
        val current = _treeState.value
        val rootId = current.rootPersonId ?: return
        if (current.selectedRange == range && current.viewMode == TreeViewMode.FULL) return

        _treeState.update {
            it.copy(
                selectedRange = range,
                viewMode = TreeViewMode.FULL,
            )
        }
        fetchTree(
            TreeLoadKey(
                rootPersonId = rootId,
                range = range,
                viewMode = TreeViewMode.FULL,
            ),
        )
    }

    fun onSelectViewMode(mode: TreeViewMode) {
        val current = _treeState.value
        val rootId = current.rootPersonId ?: return
        if (current.viewMode == mode) return

        _treeState.update { it.copy(viewMode = mode) }
        fetchTree(
            TreeLoadKey(
                rootPersonId = rootId,
                range = current.selectedRange,
                viewMode = mode,
            ),
        )
    }

    fun retryTree() {
        val current = _treeState.value
        val rootId = current.rootPersonId ?: return
        fetchTree(
            TreeLoadKey(
                rootPersonId = rootId,
                range = current.selectedRange,
                viewMode = current.viewMode,
            ),
        )
    }

    private fun fetchTree(key: TreeLoadKey) {
        val requestSeq = ++treeRequestSeq
        activeTreeLoadKey = key
        val params = key.viewMode.resolveQueryParams(key.range)

        viewModelScope.launch {
            _treeState.update {
                it.copy(
                    rootPersonId = key.rootPersonId,
                    selectedRange = key.range,
                    viewMode = key.viewMode,
                    isLoading = true,
                    errorMessage = null,
                )
            }

            try {
                val result = repository.getFamilyTreeGenerations(
                    rootPersonId = key.rootPersonId,
                    up = params.up,
                    down = params.down,
                    side = params.side,
                    nodeLimit = FamilyTreeRepository.DEFAULT_NODE_LIMIT,
                )

                // Ignore stale responses if range/mode/root changed while in-flight
                if (requestSeq != treeRequestSeq) return@launch

                result.fold(
                    onSuccess = { response ->
                        loadedTreeKey = key
                        _treeState.update {
                            it.copy(
                                isLoading = false,
                                response = response,
                                errorMessage = null,
                            )
                        }
                    },
                    onFailure = { error ->
                        _treeState.update {
                            it.copy(
                                isLoading = false,
                                response = null,
                                errorMessage = error.toDisplayMessage(),
                            )
                        }
                    },
                )
            } finally {
                if (requestSeq == treeRequestSeq && activeTreeLoadKey == key) {
                    activeTreeLoadKey = null
                }
            }
        }
    }

    private fun Throwable.toDisplayMessage(): String =
        formatCleanSupabaseError(this)

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 400L
    }
}
