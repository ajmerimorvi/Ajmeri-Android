package com.example.feature.admin

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ArchiveBinTab {
    ARCHIVED,
    RECYCLE_BIN,
}

data class ArchivedTabState(
    val items: List<ArchivedFamilyItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val busyFamilyId: String? = null,
    val actionError: String? = null,
)

data class RecycleBinTabState(
    val items: List<RecycleBinFamilyItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val busyFamilyId: String? = null,
    val actionError: String? = null,
)

data class AdminArchiveBinUiState(
    val selectedTab: ArchiveBinTab = ArchiveBinTab.ARCHIVED,
    val archived: ArchivedTabState = ArchivedTabState(),
    val recycleBin: RecycleBinTabState = RecycleBinTabState(),
)

class AdminArchiveBinViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminArchiveBinUiState())
    val uiState: StateFlow<AdminArchiveBinUiState> = _uiState.asStateFlow()

    val archivedListState: LazyListState = LazyListState()
    val binListState: LazyListState = LazyListState()

    private var archivedOffset = 0
    private var binOffset = 0
    private var archivedSeq = 0L
    private var binSeq = 0L
    private var archivedLoadJob: Job? = null
    private var archivedLoadMoreJob: Job? = null
    private var binLoadJob: Job? = null
    private var binLoadMoreJob: Job? = null

    fun ensureLoaded() {
        val current = _uiState.value
        if (!current.archived.hasLoaded && !current.archived.isLoadingInitial) {
            loadArchivedFirstPage()
        }
    }

    fun onTabSelected(tab: ArchiveBinTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            ArchiveBinTab.ARCHIVED -> {
                if (!_uiState.value.archived.hasLoaded && !_uiState.value.archived.isLoadingInitial) {
                    loadArchivedFirstPage()
                }
            }
            ArchiveBinTab.RECYCLE_BIN -> {
                if (!_uiState.value.recycleBin.hasLoaded && !_uiState.value.recycleBin.isLoadingInitial) {
                    loadBinFirstPage()
                }
            }
        }
    }

    fun loadArchivedFirstPage() {
        archivedLoadJob?.cancel()
        archivedLoadMoreJob?.cancel()
        val seq = ++archivedSeq
        archivedOffset = 0
        archivedLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    archived = state.archived.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        actionError = null,
                    ),
                )
            }
            val result = repository.listArchivedFamilies(offset = 0)
            if (seq != archivedSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    archivedOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                items = page,
                                isLoadingInitial = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                isLoadingInitial = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreArchived() {
        val snapshot = _uiState.value.archived
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = archivedSeq
        val offset = archivedOffset

        archivedLoadMoreJob?.cancel()
        archivedLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(archived = state.archived.copy(isLoadingMore = true, errorMessage = null))
            }
            val result = repository.listArchivedFamilies(offset = offset)
            if (seq != archivedSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.items.mapNotNull { it.id?.takeIf(String::isNotBlank) }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.id?.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.items + uniqueNew
                    archivedOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreArchived(familyId: String, onMutated: () -> Unit) {
        if (_uiState.value.archived.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    archived = state.archived.copy(busyFamilyId = familyId, actionError = null),
                )
            }
            val result = repository.restoreFamilyRecord(familyId)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                busyFamilyId = null,
                                items = state.archived.items.filterNot { it.id == familyId },
                            ),
                        )
                    }
                    onMutated()
                    loadArchivedFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadBinFirstPage() {
        binLoadJob?.cancel()
        binLoadMoreJob?.cancel()
        val seq = ++binSeq
        binOffset = 0
        binLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        actionError = null,
                    ),
                )
            }
            val result = repository.listRecycleBin(offset = 0)
            if (seq != binSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    binOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                items = page,
                                isLoadingInitial = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                isLoadingInitial = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreBin() {
        val snapshot = _uiState.value.recycleBin
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = binSeq
        val offset = binOffset

        binLoadMoreJob?.cancel()
        binLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(recycleBin = state.recycleBin.copy(isLoadingMore = true, errorMessage = null))
            }
            val result = repository.listRecycleBin(offset = offset)
            if (seq != binSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.items.mapNotNull {
                        it.familyRecordId?.takeIf(String::isNotBlank)
                    }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.familyRecordId?.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.items + uniqueNew
                    binOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreFromBin(familyRecordId: String, onMutated: () -> Unit) {
        if (_uiState.value.recycleBin.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(busyFamilyId = familyRecordId, actionError = null),
                )
            }
            val result = repository.restoreFromRecycleBin(familyRecordId)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                items = state.recycleBin.items.filterNot { it.familyRecordId == familyRecordId },
                            ),
                        )
                    }
                    onMutated()
                    loadBinFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun permanentlyDelete(familyRecordId: String, onMutated: () -> Unit) {
        if (_uiState.value.recycleBin.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(busyFamilyId = familyRecordId, actionError = null),
                )
            }
            val result = repository.permanentlyDeleteFamilyRecord(
                familyRecordId = familyRecordId,
                confirm = "DELETE",
            )
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                items = state.recycleBin.items.filterNot { it.familyRecordId == familyRecordId },
                            ),
                        )
                    }
                    onMutated()
                    loadBinFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }
}
