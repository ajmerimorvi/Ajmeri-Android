package com.example.feature.business

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BusinessUiState(
    val query: String = "",
    val category: BusinessCategoryOption = BusinessCategoryOption.ALL,
    val listingType: BusinessListingTypeOption = BusinessListingTypeOption.ALL,
    val serviceMode: BusinessServiceModeOption = BusinessServiceModeOption.ALL,
    val area: String? = null,
    val city: String? = null,
    val pincode: String? = null,
    val emergencyOnly: Boolean = false,
    val verifiedOnly: Boolean = false,
    val homeBasedOnly: Boolean = false,
    val sortOption: BusinessSortOption = BusinessSortOption.RECOMMENDED,
    val listings: List<BusinessListingItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val scrollResetToken: Int = 0,
) {
    val activeSheetFilterCount: Int
        get() {
            var count = 0
            if (category != BusinessCategoryOption.ALL) count++
            if (listingType != BusinessListingTypeOption.ALL) count++
            if (serviceMode != BusinessServiceModeOption.ALL) count++
            if (!area.isNullOrBlank()) count++
            if (!city.isNullOrBlank()) count++
            if (!pincode.isNullOrBlank()) count++
            return count
        }

    val hasAnyFilterOrQuery: Boolean
        get() = query.isNotBlank() ||
            activeSheetFilterCount > 0 ||
            emergencyOnly ||
            verifiedOnly ||
            homeBasedOnly
}

enum class BusinessDetailBanner {
    CREATED_PENDING,
    UPDATED,
}

sealed interface BusinessDetailUiState {
    data object Closed : BusinessDetailUiState
    data class Loading(val businessId: String) : BusinessDetailUiState
    data class NotAvailable(val businessId: String) : BusinessDetailUiState
    data class Error(val businessId: String, val message: String) : BusinessDetailUiState
    data class Loaded(
        val businessId: String,
        val detail: BusinessListingDetail,
        val hasRecommended: Boolean = false,
        val recommendCount: Int = 0,
        val isTogglingRecommend: Boolean = false,
        val recommendError: String? = null,
        val hasSaved: Boolean = false,
        val isTogglingSave: Boolean = false,
        val saveError: String? = null,
        val isSubmittingReport: Boolean = false,
        val reportError: String? = null,
        val reportSubmitted: Boolean = false,
        val ownerStats: BusinessOwnerStats? = null,
        val statusBanner: BusinessDetailBanner? = null,
    ) : BusinessDetailUiState
}

class BusinessViewModel(
    private val repository: BusinessRepository = BusinessRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusinessUiState())
    val uiState: StateFlow<BusinessUiState> = _uiState.asStateFlow()

    private val _detailState = MutableStateFlow<BusinessDetailUiState>(BusinessDetailUiState.Closed)
    val detailState: StateFlow<BusinessDetailUiState> = _detailState.asStateFlow()

    val listState = LazyListState()

    private var searchDebounceJob: Job? = null
    private var listJob: Job? = null
    private var loadMoreJob: Job? = null
    private var listRequestSeq: Long = 0L
    private var detailRequestSeq: Long = 0L
    private var currentOffset: Int = 0
    private var loadedOnce: Boolean = false
    private var lastDetailIsGuest: Boolean = false
    private val savedBusinessIds = mutableSetOf<String>()

    init {
        loadFirstPage()
    }

    fun onQueryChanged(newQuery: String) {
        if (_uiState.value.query == newQuery) return
        _uiState.update { it.copy(query = newQuery) }
        searchDebounceJob?.cancel()
        loadMoreJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadFirstPage()
        }
    }

    fun onSearchSubmit() {
        searchDebounceJob?.cancel()
        loadFirstPage()
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        searchDebounceJob?.cancel()
        _uiState.update { it.copy(query = "") }
        loadFirstPage()
    }

    fun toggleEmergencyOnly() {
        _uiState.update { it.copy(emergencyOnly = !it.emergencyOnly) }
        loadFirstPage()
    }

    fun toggleVerifiedOnly() {
        _uiState.update { it.copy(verifiedOnly = !it.verifiedOnly) }
        loadFirstPage()
    }

    fun toggleHomeBasedOnly() {
        _uiState.update { it.copy(homeBasedOnly = !it.homeBasedOnly) }
        loadFirstPage()
    }

    fun onSortSelected(option: BusinessSortOption) {
        if (_uiState.value.sortOption == option) return
        _uiState.update { it.copy(sortOption = option) }
        loadFirstPage()
    }

    fun applySheetFilters(
        category: BusinessCategoryOption,
        listingType: BusinessListingTypeOption,
        serviceMode: BusinessServiceModeOption,
        area: String?,
        city: String?,
        pincode: String?,
    ) {
        _uiState.update {
            it.copy(
                category = category,
                listingType = listingType,
                serviceMode = serviceMode,
                area = area?.trim()?.takeIf { v -> v.isNotEmpty() },
                city = city?.trim()?.takeIf { v -> v.isNotEmpty() },
                pincode = pincode?.trim()?.takeIf { v -> v.isNotEmpty() },
            )
        }
        loadFirstPage()
    }

    fun clearSheetFilters() {
        _uiState.update {
            it.copy(
                category = BusinessCategoryOption.ALL,
                listingType = BusinessListingTypeOption.ALL,
                serviceMode = BusinessServiceModeOption.ALL,
                area = null,
                city = null,
                pincode = null,
            )
        }
        loadFirstPage()
    }

    fun clearAllFilters() {
        searchDebounceJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                category = BusinessCategoryOption.ALL,
                listingType = BusinessListingTypeOption.ALL,
                serviceMode = BusinessServiceModeOption.ALL,
                area = null,
                city = null,
                pincode = null,
                emergencyOnly = false,
                verifiedOnly = false,
                homeBasedOnly = false,
            )
        }
        loadFirstPage()
    }

    fun refreshList() {
        loadFirstPage()
    }

    fun retryList() {
        if (_uiState.value.listings.isEmpty()) {
            loadFirstPage()
        } else {
            loadMore()
        }
    }

    private fun buildSearchParams(snapshot: BusinessUiState, offset: Int): SearchBusinessParams =
        SearchBusinessParams(
            query = snapshot.query,
            category = snapshot.category.rpcValue,
            listingType = snapshot.listingType.rpcValue,
            area = snapshot.area,
            city = snapshot.city,
            pincode = snapshot.pincode,
            serviceMode = snapshot.serviceMode.rpcValue,
            verifiedOnly = snapshot.verifiedOnly,
            emergencyOnly = snapshot.emergencyOnly,
            homeBasedOnly = snapshot.homeBasedOnly,
            sort = snapshot.sortOption.rpcValue,
            offset = offset,
            limit = BusinessRepository.PAGE_SIZE,
        )

    private fun loadFirstPage() {
        listJob?.cancel()
        loadMoreJob?.cancel()
        val snapshot = _uiState.value
        val requestSeq = ++listRequestSeq
        currentOffset = 0

        listJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }

            val result = repository.searchBusinesses(buildSearchParams(snapshot, offset = 0))
            if (requestSeq != listRequestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val deduped = page.distinctBy { it.id ?: "${it.nameEn}_${it.nameGu}" }
                    val hadDataBefore = loadedOnce
                    loadedOnce = true
                    currentOffset = page.size
                    _uiState.update {
                        it.copy(
                            listings = deduped,
                            isLoadingInitial = false,
                            hasMore = page.size >= BusinessRepository.PAGE_SIZE,
                            errorMessage = null,
                            scrollResetToken = if (hadDataBefore) it.scrollResetToken + 1 else it.scrollResetToken,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            listings = emptyList(),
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

        val requestSeq = listRequestSeq
        val offset = currentOffset
        loadMoreJob?.cancel()

        loadMoreJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMore = true,
                    errorMessage = null,
                )
            }

            val result = repository.searchBusinesses(buildSearchParams(snapshot, offset = offset))
            if (requestSeq != listRequestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    currentOffset += page.size
                    _uiState.update { current ->
                        val combined = (current.listings + page).distinctBy {
                            it.id ?: "${it.nameEn}_${it.nameGu}"
                        }
                        current.copy(
                            listings = combined,
                            isLoadingMore = false,
                            hasMore = page.size >= BusinessRepository.PAGE_SIZE,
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

    // --- Listing Detail, Stats, Recommend, Report ---

    fun openListingDetail(
        businessId: String,
        banner: BusinessDetailBanner? = null,
        isGuest: Boolean = false,
    ) {
        val trimmedId = businessId.trim()
        if (trimmedId.isEmpty()) return
        lastDetailIsGuest = isGuest
        loadListingDetail(trimmedId, banner, isGuest)
    }

    fun retryListingDetail() {
        val id = when (val state = _detailState.value) {
            is BusinessDetailUiState.Error -> state.businessId
            is BusinessDetailUiState.NotAvailable -> state.businessId
            is BusinessDetailUiState.Loaded -> state.businessId
            is BusinessDetailUiState.Loading -> state.businessId
            BusinessDetailUiState.Closed -> null
        } ?: return
        loadListingDetail(id, banner = null, isGuest = lastDetailIsGuest)
    }

    fun closeListingDetail() {
        detailRequestSeq++
        _detailState.value = BusinessDetailUiState.Closed
    }

    private fun loadListingDetail(
        businessId: String,
        banner: BusinessDetailBanner? = null,
        isGuest: Boolean = false,
    ) {
        val requestSeq = ++detailRequestSeq
        viewModelScope.launch {
            _detailState.value = BusinessDetailUiState.Loading(businessId)

            val detailDeferred = async { repository.getBusinessListing(businessId) }
            // NEVER call login-only RPCs (has_recommended_business, get_business_owner_stats) for guests.
            val recommendedDeferred = if (isGuest) null else async { repository.hasRecommendedBusiness(businessId) }
            val ownerStatsDeferred = if (isGuest) null else async { repository.getBusinessOwnerStats(businessId) }

            val detailResult = detailDeferred.await()
            if (requestSeq != detailRequestSeq) return@launch

            detailResult.fold(
                onSuccess = { detail ->
                    if (detail == null) {
                        _detailState.value = BusinessDetailUiState.NotAvailable(businessId)
                        return@launch
                    }

                    // Track "view" metric silently (allowed for guests & signed-in; ignore any error)
                    launch {
                        repository.incrementBusinessStat(
                            businessId = businessId,
                            metric = BusinessRepository.METRIC_VIEW,
                        )
                    }

                    val hasRecommended = recommendedDeferred?.await()?.getOrDefault(false) ?: false
                    // Per spec: if get_business_owner_stats returns null or fails, hide panel silently with no error.
                    val ownerStats = ownerStatsDeferred?.await()?.getOrNull()
                    if (requestSeq != detailRequestSeq) return@launch

                    val hasSaved = when (detail.isSaved) {
                        true -> {
                            savedBusinessIds.add(businessId)
                            true
                        }
                        false -> {
                            savedBusinessIds.remove(businessId)
                            false
                        }
                        null -> businessId in savedBusinessIds
                    }

                    _detailState.value = BusinessDetailUiState.Loaded(
                        businessId = businessId,
                        detail = detail,
                        hasRecommended = hasRecommended,
                        recommendCount = (detail.recommendCount ?: 0).coerceAtLeast(0),
                        hasSaved = hasSaved,
                        ownerStats = ownerStats,
                        statusBanner = banner,
                    )
                },
                onFailure = { error ->
                    _detailState.value = BusinessDetailUiState.Error(
                        businessId = businessId,
                        message = error.toDisplayMessage(),
                    )
                },
            )
        }
    }

    fun trackCallStat(businessId: String) {
        viewModelScope.launch {
            repository.incrementBusinessStat(
                businessId = businessId,
                metric = BusinessRepository.METRIC_CALL,
            )
        }
    }

    fun trackWhatsAppStat(businessId: String) {
        viewModelScope.launch {
            repository.incrementBusinessStat(
                businessId = businessId,
                metric = BusinessRepository.METRIC_WHATSAPP,
            )
        }
    }

    fun toggleRecommend() {
        if (lastDetailIsGuest) return
        val loaded = _detailState.value as? BusinessDetailUiState.Loaded ?: return
        if (loaded.isTogglingRecommend) return

        val businessId = loaded.businessId
        val currentlyRecommended = loaded.hasRecommended
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            _detailState.update { current ->
                if (current is BusinessDetailUiState.Loaded) {
                    current.copy(isTogglingRecommend = true, recommendError = null)
                } else {
                    current
                }
            }

            val result = if (currentlyRecommended) {
                repository.unrecommendBusiness(businessId)
            } else {
                repository.recommendBusiness(businessId)
            }

            if (requestSeq != detailRequestSeq) return@launch

            result.fold(
                onSuccess = {
                    val newRecommended = !currentlyRecommended
                    val newCount = (loaded.recommendCount + if (newRecommended) 1 else -1).coerceAtLeast(0)
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                hasRecommended = newRecommended,
                                recommendCount = newCount,
                                isTogglingRecommend = false,
                                recommendError = null,
                            )
                        } else {
                            current
                        }
                    }
                    // Keep matching list card count in sync
                    _uiState.update { state ->
                        state.copy(
                            listings = state.listings.map { item ->
                                if (item.id == businessId) {
                                    item.copy(recommendCount = newCount)
                                } else {
                                    item
                                }
                            },
                        )
                    }
                },
                onFailure = { error ->
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                isTogglingRecommend = false,
                                recommendError = error.toDisplayMessage(),
                            )
                        } else {
                            current
                        }
                    }
                },
            )
        }
    }

    fun toggleSave() {
        if (lastDetailIsGuest) return
        val loaded = _detailState.value as? BusinessDetailUiState.Loaded ?: return
        if (loaded.isTogglingSave) return

        val businessId = loaded.businessId
        val currentlySaved = loaded.hasSaved
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            _detailState.update { current ->
                if (current is BusinessDetailUiState.Loaded) {
                    current.copy(isTogglingSave = true, saveError = null)
                } else {
                    current
                }
            }

            val result = if (currentlySaved) {
                repository.unsaveBusiness(businessId)
            } else {
                repository.saveBusiness(businessId)
            }

            if (requestSeq != detailRequestSeq) return@launch

            result.fold(
                onSuccess = {
                    val newSaved = !currentlySaved
                    if (newSaved) {
                        savedBusinessIds.add(businessId)
                        launch {
                            repository.incrementBusinessStat(
                                businessId = businessId,
                                metric = BusinessRepository.METRIC_SAVE,
                            )
                        }
                    } else {
                        savedBusinessIds.remove(businessId)
                    }
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                hasSaved = newSaved,
                                isTogglingSave = false,
                                saveError = null,
                            )
                        } else {
                            current
                        }
                    }
                },
                onFailure = { error ->
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                isTogglingSave = false,
                                saveError = error.toDisplayMessage(),
                            )
                        } else {
                            current
                        }
                    }
                },
            )
        }
    }

    fun submitReport(reason: String) {
        if (lastDetailIsGuest) return
        val loaded = _detailState.value as? BusinessDetailUiState.Loaded ?: return
        if (loaded.isSubmittingReport) return
        val trimmedReason = reason.trim()
        if (trimmedReason.length < MIN_REPORT_REASON_LENGTH) return

        val businessId = loaded.businessId
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            _detailState.update { current ->
                if (current is BusinessDetailUiState.Loaded) {
                    current.copy(
                        isSubmittingReport = true,
                        reportError = null,
                        reportSubmitted = false,
                    )
                } else {
                    current
                }
            }

            val result = repository.reportBusiness(businessId, trimmedReason)
            if (requestSeq != detailRequestSeq) return@launch

            result.fold(
                onSuccess = {
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                isSubmittingReport = false,
                                reportError = null,
                                reportSubmitted = true,
                            )
                        } else {
                            current
                        }
                    }
                },
                onFailure = { error ->
                    _detailState.update { current ->
                        if (current is BusinessDetailUiState.Loaded) {
                            current.copy(
                                isSubmittingReport = false,
                                reportError = error.toDisplayMessage(),
                            )
                        } else {
                            current
                        }
                    }
                },
            )
        }
    }

    fun resetReportDialogState() {
        _detailState.update { current ->
            if (current is BusinessDetailUiState.Loaded) {
                current.copy(reportError = null, reportSubmitted = false)
            } else {
                current
            }
        }
    }

    private fun Throwable.toDisplayMessage(): String =
        formatCleanSupabaseError(this)

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 400L
        const val MIN_REPORT_REASON_LENGTH = 10
    }
}
