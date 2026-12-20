package com.example.feature.more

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

data class TrustOverviewState(
    val isProfileLoading: Boolean = false,
    val profile: TrustProfile? = null,
    val profileError: String? = null,
    val hasLoadedProfile: Boolean = false,
    val isFundsLoading: Boolean = false,
    val funds: List<TrustFundSummary> = emptyList(),
    val fundsError: String? = null,
    val hasLoadedFunds: Boolean = false,
)

data class TrustLedgerState(
    val isFundsLoading: Boolean = false,
    val funds: List<TrustFundOption> = emptyList(),
    val fundsError: String? = null,
    val hasLoadedFunds: Boolean = false,
    val selectedFund: TrustFundOption? = null,
    val selectedDirection: LedgerDirectionFilter = LedgerDirectionFilter.ALL,
    val isCategoriesLoading: Boolean = false,
    val categories: List<TrustCategoryOption> = emptyList(),
    val hasLoadedCategories: Boolean = false,
    val selectedCategory: TrustCategoryOption? = null,
    val financialYears: List<FinancialYearOption> = FinancialYearOption.recentOptions(),
    val selectedFinancialYear: FinancialYearOption? = null,
    val selectedMonth: Int? = null,
    val items: List<TrustLedgerItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val scrollResetToken: Int = 0,
)

data class TrustTrusteesState(
    val isLoading: Boolean = false,
    val items: List<TrusteeDisplayModel> = emptyList(),
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

data class TrustReportsState(
    val isLoading: Boolean = false,
    val items: List<TrustReportItem> = emptyList(),
    val errorMessage: String? = null,
    val openingReportKey: String? = null,
    val openErrorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

data class TrustUiState(
    val selectedTab: TrustSubTab = TrustSubTab.OVERVIEW,
    val overview: TrustOverviewState = TrustOverviewState(),
    val ledger: TrustLedgerState = TrustLedgerState(),
    val trustees: TrustTrusteesState = TrustTrusteesState(),
    val reports: TrustReportsState = TrustReportsState(),
    val officerPermissions: TrustOfficerPermissions = TrustOfficerPermissions(),
)

class TrustViewModel(
    private val repository: TrustRepository = TrustRepository(),
    private val officerRepository: TrustOfficerRepository = TrustOfficerRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrustUiState())
    val uiState: StateFlow<TrustUiState> = _uiState.asStateFlow()

    val ledgerListState: LazyListState = LazyListState()

    private var profileSeq: Long = 0L
    private var overviewFundsSeq: Long = 0L
    private var ledgerFundsSeq: Long = 0L
    private var ledgerCategoriesSeq: Long = 0L
    private var ledgerSeq: Long = 0L
    private var trusteesSeq: Long = 0L
    private var reportsSeq: Long = 0L
    private var currentLedgerOffset: Int = 0
    private var ledgerLoadJob: Job? = null
    private var ledgerLoadMoreJob: Job? = null

    init {
        loadTrustProfile()
        loadFundSummaries()
        loadOfficerPermissions()
    }

    fun loadOfficerPermissions() {
        viewModelScope.launch {
            officerRepository.fetchMyPermissions().onSuccess { perms ->
                _uiState.update { state ->
                    val nextSelected = if (
                        state.selectedTab == TrustSubTab.OFFICER_TOOLS && !perms.hasAnyOfficerAccess
                    ) {
                        TrustSubTab.OVERVIEW
                    } else {
                        state.selectedTab
                    }
                    state.copy(
                        selectedTab = nextSelected,
                        officerPermissions = perms,
                    )
                }
            }
        }
    }

    fun onTabSelected(tab: TrustSubTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            TrustSubTab.OVERVIEW -> {
                val overview = _uiState.value.overview
                if (!overview.hasLoadedProfile && !overview.isProfileLoading) {
                    loadTrustProfile()
                }
                if (!overview.hasLoadedFunds && !overview.isFundsLoading) {
                    loadFundSummaries()
                }
            }
            TrustSubTab.LEDGER -> {
                val ledger = _uiState.value.ledger
                if (!ledger.hasLoadedFunds && !ledger.isFundsLoading) {
                    loadLedgerFundOptions()
                }
                if (!ledger.hasLoadedCategories && !ledger.isCategoriesLoading) {
                    loadLedgerCategoryOptions()
                }
                if (!ledger.hasLoaded && !ledger.isLoadingInitial) {
                    loadLedgerFirstPage()
                }
            }
            TrustSubTab.TRUSTEES -> {
                if (!_uiState.value.trustees.hasLoaded && !_uiState.value.trustees.isLoading) {
                    loadTrustees()
                }
            }
            TrustSubTab.REPORTS -> {
                if (!_uiState.value.reports.hasLoaded && !_uiState.value.reports.isLoading) {
                    loadReports()
                }
            }
            TrustSubTab.DONATE, TrustSubTab.STUDENT_AID, TrustSubTab.OFFICER_TOOLS, TrustSubTab.SETUP -> Unit
        }
    }

    // --- Overview (Profile and Fund Summaries loaded independently) ---

    fun loadTrustProfile() {
        val seq = ++profileSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    overview = state.overview.copy(
                        isProfileLoading = true,
                        profileError = null,
                    ),
                )
            }

            val result = repository.fetchTrustProfile()
            if (seq != profileSeq) return@launch

            result.fold(
                onSuccess = { profile ->
                    _uiState.update { state ->
                        state.copy(
                            overview = state.overview.copy(
                                isProfileLoading = false,
                                profile = profile,
                                profileError = null,
                                hasLoadedProfile = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            overview = state.overview.copy(
                                isProfileLoading = false,
                                profile = null,
                                profileError = formatCleanSupabaseError(error),
                                hasLoadedProfile = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadFundSummaries() {
        val seq = ++overviewFundsSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    overview = state.overview.copy(
                        isFundsLoading = true,
                        fundsError = null,
                    ),
                )
            }

            val result = repository.fetchFundSummaries()
            if (seq != overviewFundsSeq) return@launch

            result.fold(
                onSuccess = { funds ->
                    _uiState.update { state ->
                        state.copy(
                            overview = state.overview.copy(
                                isFundsLoading = false,
                                funds = funds,
                                fundsError = null,
                                hasLoadedFunds = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            overview = state.overview.copy(
                                isFundsLoading = false,
                                funds = emptyList(),
                                fundsError = formatCleanSupabaseError(error),
                                hasLoadedFunds = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    // --- Ledger (Fund options and Ledger rows loaded independently) ---

    fun loadLedgerFundOptions() {
        val seq = ++ledgerFundsSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    ledger = state.ledger.copy(
                        isFundsLoading = true,
                        fundsError = null,
                    ),
                )
            }

            val result = repository.fetchActiveFunds()
            if (seq != ledgerFundsSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                isFundsLoading = false,
                                funds = list,
                                fundsError = null,
                                hasLoadedFunds = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                isFundsLoading = false,
                                fundsError = formatCleanSupabaseError(error),
                                hasLoadedFunds = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadLedgerCategoryOptions() {
        val seq = ++ledgerCategoriesSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(ledger = state.ledger.copy(isCategoriesLoading = true))
            }
            val result = repository.fetchActiveCategories()
            if (seq != ledgerCategoriesSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                isCategoriesLoading = false,
                                categories = list,
                                hasLoadedCategories = true,
                            ),
                        )
                    }
                },
                onFailure = {
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                isCategoriesLoading = false,
                                hasLoadedCategories = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun onLedgerFundSelected(fund: TrustFundOption?) {
        if (_uiState.value.ledger.selectedFund?.idString == fund?.idString) return
        _uiState.update { state ->
            state.copy(ledger = state.ledger.copy(selectedFund = fund))
        }
        loadLedgerFirstPage(resetScroll = true)
    }

    fun onLedgerDirectionSelected(direction: LedgerDirectionFilter) {
        if (_uiState.value.ledger.selectedDirection == direction) return
        _uiState.update { state ->
            state.copy(ledger = state.ledger.copy(selectedDirection = direction))
        }
        loadLedgerFirstPage(resetScroll = true)
    }

    fun onLedgerCategorySelected(category: TrustCategoryOption?) {
        if (_uiState.value.ledger.selectedCategory?.id == category?.id) return
        _uiState.update { state ->
            state.copy(ledger = state.ledger.copy(selectedCategory = category))
        }
        loadLedgerFirstPage(resetScroll = true)
    }

    fun onLedgerFinancialYearSelected(fy: FinancialYearOption?) {
        if (_uiState.value.ledger.selectedFinancialYear == fy) return
        _uiState.update { state ->
            state.copy(ledger = state.ledger.copy(selectedFinancialYear = fy))
        }
        loadLedgerFirstPage(resetScroll = true)
    }

    fun onLedgerMonthSelected(month: Int?) {
        val normalized = month?.takeIf { it in 1..12 }
        if (_uiState.value.ledger.selectedMonth == normalized) return
        _uiState.update { state ->
            state.copy(ledger = state.ledger.copy(selectedMonth = normalized))
        }
        loadLedgerFirstPage(resetScroll = true)
    }

    fun loadLedgerFirstPage(resetScroll: Boolean = false) {
        val snapshot = _uiState.value.ledger
        ledgerLoadJob?.cancel()
        ledgerLoadMoreJob?.cancel()
        val seq = ++ledgerSeq
        currentLedgerOffset = 0

        ledgerLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    ledger = state.ledger.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        scrollResetToken = if (resetScroll) {
                            state.ledger.scrollResetToken + 1
                        } else {
                            state.ledger.scrollResetToken
                        },
                    ),
                )
            }

            val result = repository.fetchLedgerPage(
                fundId = snapshot.selectedFund?.idString,
                direction = snapshot.selectedDirection,
                financialYear = snapshot.selectedFinancialYear,
                offset = 0,
                categoryId = snapshot.selectedCategory?.id,
                month = snapshot.selectedMonth,
            )
            if (seq != ledgerSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    currentLedgerOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                items = page,
                                isLoadingInitial = false,
                                hasMore = page.size >= TrustRepository.LEDGER_PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                items = emptyList(),
                                isLoadingInitial = false,
                                hasMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreLedger() {
        val snapshot = _uiState.value.ledger
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return

        val seq = ledgerSeq
        val offset = currentLedgerOffset

        ledgerLoadMoreJob?.cancel()
        ledgerLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    ledger = state.ledger.copy(
                        isLoadingMore = true,
                        errorMessage = null,
                    ),
                )
            }

            val result = repository.fetchLedgerPage(
                fundId = snapshot.selectedFund?.idString,
                direction = snapshot.selectedDirection,
                financialYear = snapshot.selectedFinancialYear,
                offset = offset,
                categoryId = snapshot.selectedCategory?.id,
                month = snapshot.selectedMonth,
            )
            if (seq != ledgerSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.items.mapNotNull { it.stableKey?.takeIf(String::isNotBlank) }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val key = item.stableKey?.takeIf(String::isNotBlank)
                        key == null || seen.add(key)
                    }
                    val combined = snapshot.items + uniqueNew
                    currentLedgerOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= TrustRepository.LEDGER_PAGE_SIZE,
                                errorMessage = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            ledger = state.ledger.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun retryLedgerEntries() {
        if (_uiState.value.ledger.items.isEmpty()) {
            loadLedgerFirstPage()
        } else {
            loadMoreLedger()
        }
    }

    // --- Trustees ---

    fun loadTrustees() {
        val seq = ++trusteesSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    trustees = state.trustees.copy(
                        isLoading = true,
                        errorMessage = null,
                    ),
                )
            }

            val result = repository.fetchActiveTrustees()
            if (seq != trusteesSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            trustees = TrustTrusteesState(
                                isLoading = false,
                                items = list,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            trustees = TrustTrusteesState(
                                isLoading = false,
                                items = emptyList(),
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    // --- Reports ---

    fun loadReports() {
        val seq = ++reportsSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    reports = state.reports.copy(
                        isLoading = true,
                        errorMessage = null,
                        openErrorMessage = null,
                    ),
                )
            }

            val result = repository.fetchPublishedReports()
            if (seq != reportsSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            reports = TrustReportsState(
                                isLoading = false,
                                items = list,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            reports = TrustReportsState(
                                isLoading = false,
                                items = emptyList(),
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun openReport(
        report: TrustReportItem,
        onSignedUrlReady: (String) -> Unit,
    ) {
        val filePath = report.cleanFilePath ?: return
        val key = report.stableKey ?: filePath
        if (_uiState.value.reports.openingReportKey != null) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    reports = state.reports.copy(
                        openingReportKey = key,
                        openErrorMessage = null,
                    ),
                )
            }

            val result = repository.createReportSignedUrl(filePath)
            result.fold(
                onSuccess = { url ->
                    _uiState.update { state ->
                        state.copy(
                            reports = state.reports.copy(
                                openingReportKey = null,
                                openErrorMessage = null,
                            ),
                        )
                    }
                    onSignedUrlReady(url)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            reports = state.reports.copy(
                                openingReportKey = null,
                                openErrorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }
}
