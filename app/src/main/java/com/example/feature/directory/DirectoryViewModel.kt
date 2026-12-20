package com.example.feature.directory

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.core.preferences.AppLanguage
import com.example.feature.admin.AdminRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FamilyProfileAdminState(
    val isBusy: Boolean = false,
    val busyMessage: String? = null,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
)

data class DirectoryUiState(
    val activeSegment: DirectorySegment = DirectorySegment.FAMILIES,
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
    // Families list state
    val families: List<Family> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val familiesScrollResetToken: Int = 0,
    // Persons list state
    val persons: List<DirectoryPerson> = emptyList(),
    val isLoadingPersonsInitial: Boolean = false,
    val isLoadingPersonsMore: Boolean = false,
    val hasMorePersons: Boolean = false,
    val personsErrorMessage: String? = null,
    val personsScrollResetToken: Int = 0,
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

sealed interface PersonProfileState {
    data class Loading(val personId: String) : PersonProfileState
    data class NotAvailable(val personId: String) : PersonProfileState
    data class Error(val personId: String, val message: String) : PersonProfileState
    data class Loaded(
        val personId: String,
        val details: PersonProfileDetails,
        val relationships: List<PersonRelationship>,
        val relationshipsError: String? = null,
        val families: List<PersonFamilyLink>,
        val familiesError: String? = null,
    ) : PersonProfileState
}

sealed interface DirectoryDetailState {
    data object Closed : DirectoryDetailState
    data class FamilyDetail(val state: FamilyProfileState) : DirectoryDetailState
    data class PersonDetail(val state: PersonProfileState) : DirectoryDetailState
    data object TreeSearch : DirectoryDetailState
    data class FamilyTree(val rootPersonId: String) : DirectoryDetailState
}

private sealed interface DetailEntry {
    data class Family(val id: String) : DetailEntry
    data class Person(val id: String) : DetailEntry
    data object TreeSearch : DetailEntry
    data class FamilyTree(val rootPersonId: String) : DetailEntry
}

class DirectoryViewModel(
    private val repository: DirectoryRepository = DirectoryRepository(),
    private val adminRepository: AdminRepository = AdminRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(DirectoryUiState())
    val uiState: StateFlow<DirectoryUiState> = _uiState.asStateFlow()

    private val _detailState = MutableStateFlow<DirectoryDetailState>(DirectoryDetailState.Closed)
    val detailState: StateFlow<DirectoryDetailState> = _detailState.asStateFlow()

    private val _familyAdminState = MutableStateFlow(FamilyProfileAdminState())
    val familyAdminState: StateFlow<FamilyProfileAdminState> = _familyAdminState.asStateFlow()

    val familiesListState = LazyListState()
    val personsListState = LazyListState()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var personsSearchJob: Job? = null
    private var personsLoadMoreJob: Job? = null
    private var filterOptionsJob: Job? = null
    private var loadingOptionsLanguage: AppLanguage? = null
    private var detailJob: Job? = null

    private var currentFamiliesOffset: Int = 0
    private var currentPersonsOffset: Int = 0
    private var familiesLoadedOnce: Boolean = false
    private var personsLoadedOnce: Boolean = false
    private var familiesDirty: Boolean = false
    private var personsDirty: Boolean = true

    private val detailStack = mutableListOf<DetailEntry>()
    private val familyCache = mutableMapOf<String, FamilyProfileState.Loaded>()
    private val personCache = mutableMapOf<String, PersonProfileState.Loaded>()
    private val sharedLinkFamilyIds = mutableSetOf<String>()

    fun isFromSharedLink(familyId: String): Boolean = familyId in sharedLinkFamilyIds

    init {
        loadFirstFamiliesPage()
    }

    fun onSegmentSelected(segment: DirectorySegment) {
        if (_uiState.value.activeSegment == segment) return
        _uiState.update { it.copy(activeSegment = segment) }
        when (segment) {
            DirectorySegment.FAMILIES -> {
                if (!familiesLoadedOnce || familiesDirty) {
                    loadFirstFamiliesPage()
                }
            }
            DirectorySegment.PERSONS -> {
                if (!personsLoadedOnce || personsDirty) {
                    loadFirstPersonsPage()
                }
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        if (_uiState.value.activeSegment == DirectorySegment.FAMILIES) {
            personsDirty = true
            searchJob?.cancel()
            loadMoreJob?.cancel()
            searchJob = viewModelScope.launch {
                delay(SEARCH_DEBOUNCE_MS)
                loadFirstFamiliesPage()
            }
        } else {
            familiesDirty = true
            personsSearchJob?.cancel()
            personsLoadMoreJob?.cancel()
            personsSearchJob = viewModelScope.launch {
                delay(SEARCH_DEBOUNCE_MS)
                loadFirstPersonsPage()
            }
        }
    }

    fun onSearchSubmit() {
        reloadActiveSegment()
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        _uiState.update { it.copy(query = "") }
        reloadActiveSegment()
    }

    fun onSortSelected(option: DirectorySortOption) {
        if (_uiState.value.sortOption == option) return
        _uiState.update { it.copy(sortOption = option) }
        reloadActiveSegment()
    }

    fun onViewModeSelected(mode: DirectoryViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun ensureFilterOptionsLoaded(language: AppLanguage, forceRefresh: Boolean = false) {
        val current = _uiState.value
        if (!forceRefresh) {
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
        reloadActiveSegment()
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
        reloadActiveSegment()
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
        reloadActiveSegment()
    }

    fun refreshDirectory() {
        familyCache.clear()
        personCache.clear()
        familiesDirty = true
        personsDirty = true
        reloadActiveSegment()
    }

    private fun reloadActiveSegment() {
        if (_uiState.value.activeSegment == DirectorySegment.FAMILIES) {
            personsDirty = true
            loadFirstFamiliesPage()
        } else {
            familiesDirty = true
            loadFirstPersonsPage()
        }
    }

    // --- Families pagination ---

    fun retryFamilies() {
        if (_uiState.value.families.isEmpty()) {
            loadFirstFamiliesPage()
        } else {
            loadMoreFamilies()
        }
    }

    fun loadFirstFamiliesPage() {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentFamiliesOffset = 0
        familiesDirty = false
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
                    val deduped = page.distinctBy { it.id }
                    val hadDataBefore = familiesLoadedOnce
                    familiesLoadedOnce = true
                    currentFamiliesOffset = page.size
                    _uiState.update {
                        it.copy(
                            families = deduped,
                            isLoadingInitial = false,
                            hasMore = page.size >= PAGE_SIZE,
                            errorMessage = null,
                            familiesScrollResetToken = if (hadDataBefore) it.familiesScrollResetToken + 1 else it.familiesScrollResetToken,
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

    fun loadMoreFamilies() {
        val snapshot = _uiState.value
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return

        loadMoreJob?.cancel()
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
                    offset = currentFamiliesOffset,
                    limit = PAGE_SIZE,
                    sort = snapshot.sortOption.rpcValue,
                ),
            )

            result.fold(
                onSuccess = { page ->
                    currentFamiliesOffset += page.size
                    _uiState.update { current ->
                        val combined = (current.families + page).distinctBy { it.id }
                        current.copy(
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

    // --- Persons pagination ---

    fun retryPersons() {
        if (_uiState.value.persons.isEmpty()) {
            loadFirstPersonsPage()
        } else {
            loadMorePersons()
        }
    }

    fun loadFirstPersonsPage() {
        personsSearchJob?.cancel()
        personsLoadMoreJob?.cancel()
        currentPersonsOffset = 0
        personsDirty = false
        val snapshot = _uiState.value

        personsSearchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingPersonsInitial = true,
                    isLoadingPersonsMore = false,
                    personsErrorMessage = null,
                )
            }

            val result = repository.searchPersons(
                SearchPersonsParams(
                    search = snapshot.query,
                    offset = 0,
                    limit = PAGE_SIZE,
                    subCaste = snapshot.subCaste,
                    village = snapshot.village,
                    area = snapshot.area,
                    occupation = snapshot.occupation,
                    sort = snapshot.sortOption.rpcValue,
                ),
            )

            result.fold(
                onSuccess = { page ->
                    val deduped = page.distinctBy { it.id ?: "${it.personCode}_${it.firstNameEn}_${it.firstNameGu}" }
                    val hadDataBefore = personsLoadedOnce
                    personsLoadedOnce = true
                    currentPersonsOffset = page.size
                    _uiState.update {
                        it.copy(
                            persons = deduped,
                            isLoadingPersonsInitial = false,
                            hasMorePersons = page.size >= PAGE_SIZE,
                            personsErrorMessage = null,
                            personsScrollResetToken = if (hadDataBefore) it.personsScrollResetToken + 1 else it.personsScrollResetToken,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            persons = emptyList(),
                            isLoadingPersonsInitial = false,
                            hasMorePersons = false,
                            personsErrorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun loadMorePersons() {
        val snapshot = _uiState.value
        if (snapshot.isLoadingPersonsInitial || snapshot.isLoadingPersonsMore || !snapshot.hasMorePersons) return

        personsLoadMoreJob?.cancel()
        personsLoadMoreJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingPersonsMore = true,
                    personsErrorMessage = null,
                )
            }

            val result = repository.searchPersons(
                SearchPersonsParams(
                    search = snapshot.query,
                    offset = currentPersonsOffset,
                    limit = PAGE_SIZE,
                    subCaste = snapshot.subCaste,
                    village = snapshot.village,
                    area = snapshot.area,
                    occupation = snapshot.occupation,
                    sort = snapshot.sortOption.rpcValue,
                ),
            )

            result.fold(
                onSuccess = { page ->
                    currentPersonsOffset += page.size
                    _uiState.update { current ->
                        val combined = (current.persons + page).distinctBy {
                            it.id ?: "${it.personCode}_${it.firstNameEn}_${it.firstNameGu}"
                        }
                        current.copy(
                            persons = combined,
                            isLoadingPersonsMore = false,
                            hasMorePersons = page.size >= PAGE_SIZE,
                            personsErrorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingPersonsMore = false,
                            personsErrorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    // --- Detail backstack (Family Profile & Person Profile) ---

    fun openFamilyProfile(familyId: String) {
        val trimmedId = familyId.trim()
        if (trimmedId.isEmpty()) return
        sharedLinkFamilyIds.remove(trimmedId)
        val top = detailStack.lastOrNull()
        if (top is DetailEntry.Family && top.id == trimmedId) return

        _familyAdminState.value = FamilyProfileAdminState()
        detailStack.add(DetailEntry.Family(trimmedId))
        loadFamilyDetail(trimmedId, useCache = false)
    }

    fun openFamilyProfileFromSharedLink(familyId: String) {
        val trimmedId = familyId.trim()
        if (trimmedId.isEmpty()) return
        sharedLinkFamilyIds.add(trimmedId)
        _familyAdminState.value = FamilyProfileAdminState()
        detailStack.clear()
        detailStack.add(DetailEntry.Family(trimmedId))
        loadFamilyDetail(trimmedId, useCache = false)
    }

    fun refreshFamilyAfterEdit(familyId: String, savedMessage: String) {
        familyCache.remove(familyId)
        _familyAdminState.value = FamilyProfileAdminState(bannerMessage = savedMessage)
        loadFamilyDetail(familyId, useCache = false)
        familiesDirty = true
        personsDirty = true
        reloadActiveSegment()
    }

    fun uploadFamilyPhoto(
        context: Context,
        familyId: String,
        imageUri: Uri,
        strings: AppStrings,
    ) {
        if (_familyAdminState.value.isBusy) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _familyAdminState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = strings.photoUploadingLabel,
                    errorMessage = null,
                    bannerMessage = null,
                )
            }
            photoUploadService.uploadFamilyPhoto(
                context = appContext,
                familyId = familyId,
                imageUri = imageUri,
            ).fold(
                onSuccess = {
                    refreshFamilyAfterEdit(familyId, strings.photoUpdatedBanner)
                },
                onFailure = { error ->
                    _familyAdminState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            errorMessage = formatPhotoUploadError(error, strings),
                        )
                    }
                },
            )
        }
    }

    fun removeFamilyPhoto(
        familyId: String,
        strings: AppStrings,
    ) {
        if (_familyAdminState.value.isBusy) return
        viewModelScope.launch {
            _familyAdminState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = strings.photoRemovingLabel,
                    errorMessage = null,
                    bannerMessage = null,
                )
            }
            photoUploadService.removeFamilyPhoto(familyId = familyId).fold(
                onSuccess = {
                    refreshFamilyAfterEdit(familyId, strings.photoRemovedBanner)
                },
                onFailure = { error ->
                    _familyAdminState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            errorMessage = formatPhotoUploadError(error, strings),
                        )
                    }
                },
            )
        }
    }

    fun archiveFamilyAndReturn(familyId: String) {
        if (_familyAdminState.value.isBusy) return
        viewModelScope.launch {
            _familyAdminState.update { it.copy(isBusy = true, errorMessage = null, bannerMessage = null) }
            adminRepository.archiveFamilyRecord(familyId).fold(
                onSuccess = {
                    _familyAdminState.value = FamilyProfileAdminState()
                    detailJob?.cancel()
                    detailStack.clear()
                    _detailState.value = DirectoryDetailState.Closed
                    refreshDirectory()
                },
                onFailure = { error ->
                    _familyAdminState.update {
                        it.copy(isBusy = false, errorMessage = error.toDisplayMessage())
                    }
                },
            )
        }
    }

    fun softDeleteFamilyAndReturn(familyId: String) {
        if (_familyAdminState.value.isBusy) return
        viewModelScope.launch {
            _familyAdminState.update { it.copy(isBusy = true, errorMessage = null, bannerMessage = null) }
            adminRepository.softDeleteFamilyRecord(familyId).fold(
                onSuccess = {
                    _familyAdminState.value = FamilyProfileAdminState()
                    detailJob?.cancel()
                    detailStack.clear()
                    _detailState.value = DirectoryDetailState.Closed
                    refreshDirectory()
                },
                onFailure = { error ->
                    _familyAdminState.update {
                        it.copy(isBusy = false, errorMessage = error.toDisplayMessage())
                    }
                },
            )
        }
    }

    fun openPersonProfile(personId: String) {
        val trimmedId = personId.trim()
        if (trimmedId.isEmpty()) return
        val top = detailStack.lastOrNull()
        if (top is DetailEntry.Person && top.id == trimmedId) return

        detailStack.add(DetailEntry.Person(trimmedId))
        loadPersonDetail(trimmedId, useCache = false)
    }

    fun openTreeSearch() {
        val top = detailStack.lastOrNull()
        if (top is DetailEntry.TreeSearch) return

        detailJob?.cancel()
        detailStack.add(DetailEntry.TreeSearch)
        _detailState.value = DirectoryDetailState.TreeSearch
    }

    fun openFamilyTree(rootPersonId: String) {
        val trimmedId = rootPersonId.trim()
        if (trimmedId.isEmpty()) return
        val top = detailStack.lastOrNull()
        if (top is DetailEntry.FamilyTree && top.rootPersonId == trimmedId) return

        detailJob?.cancel()
        detailStack.add(DetailEntry.FamilyTree(trimmedId))
        _detailState.value = DirectoryDetailState.FamilyTree(trimmedId)
    }

    fun replaceFamilyTreeRoot(rootPersonId: String) {
        val trimmedId = rootPersonId.trim()
        if (trimmedId.isEmpty()) return
        detailJob?.cancel()
        if (detailStack.lastOrNull() is DetailEntry.FamilyTree) {
            detailStack[detailStack.lastIndex] = DetailEntry.FamilyTree(trimmedId)
        } else {
            detailStack.add(DetailEntry.FamilyTree(trimmedId))
        }
        _detailState.value = DirectoryDetailState.FamilyTree(trimmedId)
    }

    fun retryActiveDetail() {
        when (val top = detailStack.lastOrNull()) {
            is DetailEntry.Family -> loadFamilyDetail(top.id, useCache = false)
            is DetailEntry.Person -> loadPersonDetail(top.id, useCache = false)
            DetailEntry.TreeSearch,
            is DetailEntry.FamilyTree,
            null,
            -> Unit
        }
    }

    fun navigateBackFromDetail() {
        detailJob?.cancel()
        _familyAdminState.value = FamilyProfileAdminState()
        if (detailStack.isNotEmpty()) {
            detailStack.removeAt(detailStack.lastIndex)
        }
        when (val previous = detailStack.lastOrNull()) {
            null -> _detailState.value = DirectoryDetailState.Closed
            is DetailEntry.Family -> loadFamilyDetail(previous.id, useCache = true)
            is DetailEntry.Person -> loadPersonDetail(previous.id, useCache = true)
            DetailEntry.TreeSearch -> _detailState.value = DirectoryDetailState.TreeSearch
            is DetailEntry.FamilyTree -> _detailState.value = DirectoryDetailState.FamilyTree(previous.rootPersonId)
        }
    }

    private fun loadFamilyDetail(familyId: String, useCache: Boolean) {
        detailJob?.cancel()
        if (useCache) {
            familyCache[familyId]?.let { cached ->
                _detailState.value = DirectoryDetailState.FamilyDetail(cached)
                return
            }
        }

        detailJob = viewModelScope.launch {
            _detailState.value = DirectoryDetailState.FamilyDetail(
                FamilyProfileState.Loading(familyId),
            )
            repository.getFamilyDetails(familyId).fold(
                onSuccess = { details ->
                    val loaded = FamilyProfileState.Loaded(familyId = familyId, details = details)
                    familyCache[familyId] = loaded
                    _detailState.value = DirectoryDetailState.FamilyDetail(loaded)
                },
                onFailure = { error ->
                    _detailState.value = DirectoryDetailState.FamilyDetail(
                        FamilyProfileState.Error(
                            familyId = familyId,
                            message = error.toDisplayMessage(),
                        ),
                    )
                },
            )
        }
    }

    private fun loadPersonDetail(personId: String, useCache: Boolean) {
        detailJob?.cancel()
        if (useCache) {
            personCache[personId]?.let { cached ->
                _detailState.value = DirectoryDetailState.PersonDetail(cached)
                return
            }
        }

        detailJob = viewModelScope.launch {
            _detailState.value = DirectoryDetailState.PersonDetail(
                PersonProfileState.Loading(personId),
            )

            val profileDeferred = async { repository.getPersonProfile(personId) }
            val relationshipsDeferred = async { repository.getPersonRelationships(personId) }
            val familiesDeferred = async { repository.getPersonFamilies(personId) }

            val profileResult = profileDeferred.await()

            profileResult.fold(
                onSuccess = { details ->
                    if (details == null) {
                        relationshipsDeferred.cancel()
                        familiesDeferred.cancel()
                        _detailState.value = DirectoryDetailState.PersonDetail(
                            PersonProfileState.NotAvailable(personId),
                        )
                        return@launch
                    }

                    val relResult = relationshipsDeferred.await()
                    val famResult = familiesDeferred.await()

                    val loaded = PersonProfileState.Loaded(
                        personId = personId,
                        details = details,
                        relationships = relResult.getOrDefault(emptyList()),
                        relationshipsError = relResult.exceptionOrNull()?.toDisplayMessage(),
                        families = famResult.getOrDefault(emptyList()),
                        familiesError = famResult.exceptionOrNull()?.toDisplayMessage(),
                    )
                    personCache[personId] = loaded
                    _detailState.value = DirectoryDetailState.PersonDetail(loaded)
                },
                onFailure = { error ->
                    relationshipsDeferred.cancel()
                    familiesDeferred.cancel()
                    _detailState.value = DirectoryDetailState.PersonDetail(
                        PersonProfileState.Error(
                            personId = personId,
                            message = error.toDisplayMessage(),
                        ),
                    )
                },
            )
        }
    }

    private fun Throwable.toDisplayMessage(): String =
        formatCleanSupabaseError(this)

    companion object {
        const val PAGE_SIZE = 30
        private const val SEARCH_DEBOUNCE_MS = 350L
    }
}
