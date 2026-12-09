package com.example.feature.directory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DirectoryUiState(
    val query: String = "",
    val subCaste: String? = null,
    val village: String? = null,
    val area: String? = null,
    val occupation: String? = null,
    val sortOption: DirectorySortOption = DirectorySortOption.NAME,
    val viewMode: DirectoryViewMode = DirectoryViewMode.CARDS,
    val subCasteOptions: List<String> = emptyList(),
    val villageCityOptions: List<String> = emptyList(),
    val isLoadingFilterOptions: Boolean = false,
    val filterOptionsError: String? = null,
    val loadedOptionsLanguage: AppLanguage? = null,
    val families: List<Family> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
) {
    val activeFilterCount: Int
        get() = listOf(subCaste, village, area, occupation).count { !it.isNullOrBlank() }
}

sealed interface FamilyProfileState {
    data object Closed : FamilyProfileState
    data class Loading(val familyId: String) : FamilyProfileState
    data class Error(val familyId: String, val message: String) : FamilyProfileState
    data class Loaded(val familyId: String, val details: FamilyDetails) : FamilyProfileState
}

class DirectoryViewModel(
    private val repository: DirectoryRepository = DirectoryRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(DirectoryUiState())
    val uiState: StateFlow<DirectoryUiState> = _uiState.asStateFlow()

    private val _profileState = MutableStateFlow<FamilyProfileState>(FamilyProfileState.Closed)
    val profileState: StateFlow<FamilyProfileState> = _profileState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var filterOptionsJob: Job? = null
    private var loadingOptionsLanguage: AppLanguage? = null
    private var profileJob: Job? = null
    private var currentOffset: Int = 0

    init {
        loadFirstPage()
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadFirstPage()
        }
    }

    fun onSearchSubmit() {
        searchJob?.cancel()
        loadFirstPage()
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        _uiState.update { it.copy(query = "") }
        searchJob?.cancel()
        loadFirstPage()
    }

    fun onSortSelected(option: DirectorySortOption) {
        if (_uiState.value.sortOption == option) return
        _uiState.update { it.copy(sortOption = option) }
        searchJob?.cancel()
        loadFirstPage()
    }

    fun onViewModeSelected(mode: DirectoryViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun ensureFilterOptionsLoaded(language: AppLanguage, forceRefresh: Boolean = false) {
        val current = _uiState.value
        if (!forceRefresh) {
            // Do not cancel an already in-flight request for the exact same language
            if (current.isLoadingFilterOptions && loadingOptionsLanguage == language) {
                return
            }
            if (current.loadedOptionsLanguage == language && current.filterOptionsError == null) {
                return
            }
        }

        filterOptionsJob?.cancel()
        loadingOptionsLanguage = language
        filterOptionsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingFilterOptions = true,
                    filterOptionsError = null,
                )
            }

            try {
                val subCasteDeferred = async {
                    repository.getFilterOptions(DirectoryRepository.FIELD_SUB_CASTE, language)
                }
                val villageDeferred = async {
                    repository.getFilterOptions(DirectoryRepository.FIELD_VILLAGE_CITY, language)
                }

                val subCasteResult = subCasteDeferred.await()
                val villageResult = villageDeferred.await()

                val firstError = subCasteResult.exceptionOrNull() ?: villageResult.exceptionOrNull()

                _uiState.update {
                    it.copy(
                        subCasteOptions = subCasteResult.getOrDefault(it.subCasteOptions),
                        villageCityOptions = villageResult.getOrDefault(it.villageCityOptions),
                        isLoadingFilterOptions = false,
                        filterOptionsError = firstError?.toDisplayMessage(),
                        loadedOptionsLanguage = if (firstError == null) language else it.loadedOptionsLanguage,
                    )
                }
            } finally {
                if (loadingOptionsLanguage == language) {
                    loadingOptionsLanguage = null
                }
            }
        }
    }

    fun applyFilters(
        subCaste: String?,
        village: String?,
        area: String?,
        occupation: String?,
    ) {
        _uiState.update {
            it.copy(
                subCaste = subCaste?.trim()?.takeIf { v -> v.isNotEmpty() },
                village = village?.trim()?.takeIf { v -> v.isNotEmpty() },
                area = area?.trim()?.takeIf { v -> v.isNotEmpty() },
                occupation = occupation?.trim()?.takeIf { v -> v.isNotEmpty() },
            )
        }
        loadFirstPage()
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                subCaste = null,
                village = null,
                area = null,
                occupation = null,
            )
        }
        loadFirstPage()
    }

    fun clearSearchAndFilters() {
        _uiState.update {
            it.copy(
                query = "",
                subCaste = null,
                village = null,
                area = null,
                occupation = null,
            )
        }
        loadFirstPage()
    }

    fun retry() {
        if (_uiState.value.families.isEmpty()) {
            loadFirstPage()
        } else {
            loadMore()
        }
    }

    fun loadFirstPage() {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentOffset = 0
        val snapshot = _uiState.value

        searchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }

            val result = repository.searchFamilies(
                SearchFamiliesParams(
                    query = snapshot.query,
                    subCaste = snapshot.subCaste,
                    village = snapshot.village,
                    area = snapshot.area,
                    occupation = snapshot.occupation,
                    offset = 0,
                    limit = PAGE_SIZE,
                    sort = snapshot.sortOption.rpcValue,
                ),
            )

            result.fold(
                onSuccess = { page ->
                    currentOffset = page.size
                    _uiState.update {
                        it.copy(
                            families = page,
                            isLoadingInitial = false,
                            hasMore = page.size >= PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            families = emptyList(),
                            isLoadingInitial = false,
                            hasMore = false,
                            errorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun loadMore() {
        val snapshot = _uiState.value
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return

        loadMoreJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMore = true,
                    errorMessage = null,
                )
            }

            val result = repository.searchFamilies(
                SearchFamiliesParams(
                    query = snapshot.query,
                    subCaste = snapshot.subCaste,
                    village = snapshot.village,
                    area = snapshot.area,
                    occupation = snapshot.occupation,
                    offset = currentOffset,
                    limit = PAGE_SIZE,
                    sort = snapshot.sortOption.rpcValue,
                ),
            )

            result.fold(
                onSuccess = { page ->
                    val combined = snapshot.families + page
                    currentOffset = combined.size
                    _uiState.update {
                        it.copy(
                            families = combined,
                            isLoadingMore = false,
                            hasMore = page.size >= PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun openFamilyProfile(familyId: String) {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            _profileState.value = FamilyProfileState.Loading(familyId)
            repository.getFamilyDetails(familyId).fold(
                onSuccess = { details ->
                    _profileState.value = FamilyProfileState.Loaded(
                        familyId = familyId,
                        details = details,
                    )
                },
                onFailure = { error ->
                    _profileState.value = FamilyProfileState.Error(
                        familyId = familyId,
                        message = error.toDisplayMessage(),
                    )
                },
            )
        }
    }

    fun retryFamilyProfile() {
        val id = when (val state = _profileState.value) {
            is FamilyProfileState.Error -> state.familyId
            is FamilyProfileState.Loading -> state.familyId
            is FamilyProfileState.Loaded -> state.familyId
            FamilyProfileState.Closed -> return
        }
        openFamilyProfile(id)
    }

    fun closeFamilyProfile() {
        profileJob?.cancel()
        _profileState.value = FamilyProfileState.Closed
    }

    private fun Throwable.toDisplayMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: toString()

    companion object {
        const val PAGE_SIZE = 10
        private const val SEARCH_DEBOUNCE_MS = 350L
    }
}
