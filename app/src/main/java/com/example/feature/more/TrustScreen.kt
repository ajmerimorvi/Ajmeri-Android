package com.example.feature.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CompactScrollableTabRow
import com.example.core.ui.CompactTabSpec
import com.example.core.ui.LoadMoreOnScroll
import com.example.core.ui.PaginationFooter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrustScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    userRole: UserRole = UserRole.MEMBER,
    userDisplayName: String? = null,
    modifier: Modifier = Modifier,
    viewModel: TrustViewModel = viewModel(),
) {
    var activeReceipt by remember { mutableStateOf<Pair<TrustDonationPledge, String?>?>(null) }

    activeReceipt?.let { (pledge, fundName) ->
        TrustDonationReceiptScreen(
            pledge = pledge,
            fallbackDonorName = userDisplayName,
            fallbackFundName = fundName,
            currentLanguage = currentLanguage,
            onBackClick = { activeReceipt = null },
            modifier = modifier,
        )
        return
    }

    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val isSuperAdmin = userRole == UserRole.SUPER_ADMIN
    val tabs = remember(uiState.officerPermissions, isSuperAdmin) {
        TrustSubTab.entries.filter { tab ->
            when (tab) {
                TrustSubTab.OFFICER_TOOLS -> uiState.officerPermissions.hasAnyOfficerAccess
                TrustSubTab.SETUP -> isSuperAdmin
                else -> true
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_trust"),
        containerColor = colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.trustTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("trust_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.profileBackCd,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.background,
                        titleContentColor = colorScheme.onBackground,
                        navigationIconContentColor = colorScheme.onBackground,
                    ),
                )

                CompactScrollableTabRow(
                    tabs = tabs.map { tab ->
                        CompactTabSpec(
                            title = tab.label(strings),
                            testTag = "trust_tab_${tab.name.lowercase()}",
                        )
                    },
                    selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0),
                    onSelectIndex = { index -> tabs.getOrNull(index)?.let(viewModel::onTabSelected) },
                    modifier = Modifier.testTag("trust_sub_tabs"),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState.selectedTab) {
                TrustSubTab.OVERVIEW -> TrustOverviewTab(
                    state = uiState.overview,
                    currentLanguage = currentLanguage,
                    onRetryProfile = viewModel::loadTrustProfile,
                    onRetryFunds = viewModel::loadFundSummaries,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.LEDGER -> TrustLedgerTab(
                    state = uiState.ledger,
                    listState = viewModel.ledgerListState,
                    currentLanguage = currentLanguage,
                    onFundSelected = viewModel::onLedgerFundSelected,
                    onDirectionSelected = viewModel::onLedgerDirectionSelected,
                    onCategorySelected = viewModel::onLedgerCategorySelected,
                    onFinancialYearSelected = viewModel::onLedgerFinancialYearSelected,
                    onMonthSelected = viewModel::onLedgerMonthSelected,
                    onLoadMore = viewModel::loadMoreLedger,
                    onRetryFunds = viewModel::loadLedgerFundOptions,
                    onRetryEntries = viewModel::retryLedgerEntries,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.TRUSTEES -> TrustTrusteesTab(
                    state = uiState.trustees,
                    currentLanguage = currentLanguage,
                    onRetry = viewModel::loadTrustees,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.REPORTS -> TrustReportsTab(
                    state = uiState.reports,
                    currentLanguage = currentLanguage,
                    onRetry = viewModel::loadReports,
                    onOpenReport = viewModel::openReport,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.DONATE -> TrustDonateTab(
                    currentLanguage = currentLanguage,
                    onOpenReceipt = { pledge, fundName ->
                        activeReceipt = pledge to fundName
                    },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.STUDENT_AID -> TrustAidTab(
                    currentLanguage = currentLanguage,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.OFFICER_TOOLS -> TrustOfficerTab(
                    currentLanguage = currentLanguage,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                TrustSubTab.SETUP -> if (isSuperAdmin) {
                    TrustSetupTab(
                        currentLanguage = currentLanguage,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustOverviewTab(
    state: TrustOverviewState,
    currentLanguage: AppLanguage,
    onRetryProfile: () -> Unit,
    onRetryFunds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Section A: Trust profile (loaded independently)
        when {
            state.isProfileLoading -> {
                TrustSectionLoadingCard(
                    title = strings.trustProfileSectionTitle,
                    modifier = Modifier.testTag("trust_profile_loading"),
                )
            }

            state.profileError != null -> {
                CleanErrorBox(
                    title = strings.trustProfileSectionTitle,
                    message = state.profileError,
                    onRetry = onRetryProfile,
                    modifier = Modifier.testTag("trust_profile_error"),
                )
            }

            state.profile != null && state.profile.hasVisibleContent -> {
                TrustProfileCard(
                    profile = state.profile,
                    currentLanguage = currentLanguage,
                )
            }

            else -> {
                TrustSectionEmptyCard(
                    title = strings.trustProfileSectionTitle,
                    message = strings.trustProfileNotSetUp,
                    modifier = Modifier.testTag("trust_profile_empty"),
                )
            }
        }

        // Section B: Fund summaries (loaded independently)
        Text(
            text = strings.trustFundsSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
        )

        when {
            state.isFundsLoading -> {
                TrustSectionLoadingCard(
                    title = null,
                    modifier = Modifier.testTag("trust_funds_loading"),
                )
            }

            state.fundsError != null -> {
                CleanErrorBox(
                    title = strings.trustFundsSectionTitle,
                    message = state.fundsError,
                    onRetry = onRetryFunds,
                    modifier = Modifier.testTag("trust_funds_error"),
                )
            }

            state.funds.isEmpty() -> {
                TrustSectionEmptyCard(
                    title = null,
                    message = strings.trustFundsEmpty,
                    modifier = Modifier.testTag("trust_funds_empty"),
                )
            }

            else -> {
                state.funds.forEachIndexed { index, fund ->
                    TrustFundSummaryCard(
                        fund = fund,
                        currentLanguage = currentLanguage,
                        modifier = Modifier.testTag("trust_fund_card_$index"),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun TrustSectionLoadingCard(
    title: String?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.primary,
                )
                Text(
                    text = strings.trustLoading,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun TrustSectionEmptyCard(
    title: String?,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrustProfileCard(
    profile: TrustProfile,
    currentLanguage: AppLanguage,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val rows = buildList {
        profile.registrationNo?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(strings.trustRegistrationNo to it)
        }
        formatShortDate(profile.registrationDate, currentLanguage)?.let {
            add(strings.trustRegistrationDate to it)
        }
        profile.displayAddress(currentLanguage)?.let {
            add(strings.trustAddress to it)
        }
        profile.reg12aNo?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(strings.trustReg12aNo to it)
        }
        profile.reg80gNo?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(strings.trustReg80gNo to it)
        }
        formatShortDate(profile.reg80gValidUntil, currentLanguage)?.let {
            add(strings.trustReg80gValidUntil to it)
        }
    }

    val trustName = profile.displayName(currentLanguage)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_profile_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = strings.trustProfileSectionTitle,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
            )

            if (trustName != null) {
                Text(
                    text = trustName,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )
            }

            if (rows.isNotEmpty()) {
                HorizontalDivider(color = colorScheme.outlineVariant)
                rows.forEachIndexed { index, (label, value) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                        )
                    }
                    if (index < rows.lastIndex) {
                        HorizontalDivider(color = colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustFundSummaryCard(
    fund: TrustFundSummary,
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val fundName = fund.displayName(currentLanguage)
    val balanceAsOf = formatShortDate(fund.balanceAsOf, currentLanguage)
    val annualTarget = fund.annualTargetValue

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = fundName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                    if (balanceAsOf != null) {
                        Text(
                            text = String.format(Locale.getDefault(), strings.trustBalanceAsOfFormat, balanceAsOf),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.trustBalanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatIndianRupees(fund.balanceValue),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary,
                    )
                }
            }

            // FY Credits & Debits
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primaryContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.trustFyCreditsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatIndianRupees(fund.fyCreditsValue, explicitSign = '+'),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.primary,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.errorContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.trustFyDebitsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatIndianRupees(fund.fyDebitsValue, explicitSign = '-'),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.error,
                        )
                    }
                }
            }

            // Progress bar toward annual_target (only when annual_target is non-null and positive)
            if (annualTarget != null) {
                val fraction = safeProgressFraction(fund.fyCreditsValue, annualTarget)
                val percentText = progressPercentText(fund.fyCreditsValue, annualTarget)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${strings.trustAnnualTargetLabel}: ${formatIndianRupees(annualTarget)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceContainerHighest,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustLedgerTab(
    state: TrustLedgerState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    onFundSelected: (TrustFundOption?) -> Unit,
    onDirectionSelected: (LedgerDirectionFilter) -> Unit,
    onCategorySelected: (TrustCategoryOption?) -> Unit,
    onFinancialYearSelected: (FinancialYearOption?) -> Unit,
    onMonthSelected: (Int?) -> Unit,
    onLoadMore: () -> Unit,
    onRetryFunds: () -> Unit,
    onRetryEntries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    LaunchedEffect(state.scrollResetToken) {
        if (state.scrollResetToken > 0) {
            listState.scrollToItem(0)
        }
    }

    Column(modifier = modifier) {
        // Filter dropdown bar: Fund, Direction, Financial Year
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("trust_ledger_filters"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrustFilterDropdownChip(
                label = strings.trustLedgerFundLabel,
                selectedValue = if (state.isFundsLoading && state.funds.isEmpty()) {
                    strings.trustLoading
                } else {
                    state.selectedFund?.displayName(currentLanguage) ?: strings.filterAllOption
                },
                options = listOf<TrustFundOption?>(null) + state.funds,
                optionLabel = { option -> option?.displayName(currentLanguage) ?: strings.filterAllOption },
                isSelected = { option -> option?.idString == state.selectedFund?.idString },
                onSelected = onFundSelected,
                testTag = "trust_ledger_fund_dropdown",
            )

            TrustFilterDropdownChip(
                label = strings.trustLedgerDirectionLabel,
                selectedValue = state.selectedDirection.label(strings),
                options = LedgerDirectionFilter.entries,
                optionLabel = { it.label(strings) },
                isSelected = { it == state.selectedDirection },
                onSelected = onDirectionSelected,
                testTag = "trust_ledger_direction_dropdown",
            )

            TrustFilterDropdownChip(
                label = strings.trustLedgerCategoryLabel,
                selectedValue = if (state.isCategoriesLoading && state.categories.isEmpty()) {
                    strings.trustLoading
                } else {
                    state.selectedCategory?.displayName(currentLanguage) ?: strings.filterAllOption
                },
                options = listOf<TrustCategoryOption?>(null) + state.categories,
                optionLabel = { option -> option?.displayName(currentLanguage) ?: strings.filterAllOption },
                isSelected = { option -> option?.id == state.selectedCategory?.id },
                onSelected = onCategorySelected,
                testTag = "trust_ledger_category_dropdown",
            )

            TrustFilterDropdownChip(
                label = strings.trustLedgerFyLabel,
                selectedValue = state.selectedFinancialYear?.label ?: strings.filterAllOption,
                options = listOf<FinancialYearOption?>(null) + state.financialYears,
                optionLabel = { fy -> fy?.label ?: strings.filterAllOption },
                isSelected = { fy -> fy == state.selectedFinancialYear },
                onSelected = onFinancialYearSelected,
                testTag = "trust_ledger_fy_dropdown",
            )

            TrustFilterDropdownChip(
                label = strings.trustLedgerMonthLabel,
                selectedValue = LedgerMonthOption.fromMonthNumber(state.selectedMonth)?.label(currentLanguage)
                    ?: strings.filterAllOption,
                options = listOf<LedgerMonthOption?>(null) + LedgerMonthOption.entries,
                optionLabel = { month -> month?.label(currentLanguage) ?: strings.filterAllOption },
                isSelected = { month -> month?.monthNumber == state.selectedMonth },
                onSelected = { month -> onMonthSelected(month?.monthNumber) },
                testTag = "trust_ledger_month_dropdown",
            )
        }

        if (state.fundsError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                CleanErrorBox(
                    title = strings.trustLedgerFundLabel,
                    message = state.fundsError,
                    onRetry = onRetryFunds,
                    modifier = Modifier.testTag("trust_ledger_funds_error"),
                )
            }
        }

        when {
            state.isLoadingInitial && state.items.isEmpty() -> {
                TrustLoadingView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    CleanErrorBox(
                        title = strings.trustErrorTitle,
                        message = state.errorMessage,
                        onRetry = onRetryEntries,
                        modifier = Modifier.testTag("trust_ledger_entries_error"),
                    )
                }
            }

            state.items.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = strings.trustLedgerEmptyTitle,
                    message = strings.trustLedgerEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LoadMoreOnScroll(
                    listState = listState,
                    enabled = state.hasMore && !state.isLoadingInitial && !state.isLoadingMore,
                    hasError = state.errorMessage != null,
                    onLoadMore = onLoadMore,
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("trust_ledger_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> item.stableKey ?: "ledger_$index" },
                    ) { index, item ->
                        TrustLedgerRowCard(
                            item = item,
                            currentLanguage = currentLanguage,
                            modifier = Modifier.testTag("trust_ledger_row_$index"),
                        )
                    }

                    if (state.isLoadingMore || state.errorMessage != null) {
                        item(key = "ledger_pagination_footer") {
                            PaginationFooter(
                                isLoadingMore = state.isLoadingMore,
                                errorMessage = state.errorMessage,
                                onRetry = onRetryEntries,
                                loadingTestTag = "trust_ledger_loading_footer",
                                errorTestTag = "trust_ledger_error_footer",
                                retryTestTag = "trust_ledger_retry_button",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustLedgerRowCard(
    item: TrustLedgerItem,
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val dateLabel = formatShortDate(item.txnDate, currentLanguage)
    val description = item.displayDescription(currentLanguage)
    val category = item.displayCategory(currentLanguage)
    val voucherNo = item.cleanVoucherNo
    val amountSign = if (item.isCredit) '+' else if (item.isDebit) '-' else null
    val amountColor = when {
        item.isCredit -> colorScheme.primary
        item.isDebit -> colorScheme.error
        else -> colorScheme.onSurface
    }
    val formattedAmount = formatIndianRupees(item.amountValue, explicitSign = amountSign)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (dateLabel != null) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    if (description != null) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor,
                )
            }

            if (category != null || voucherNo != null || item.isReversal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (category != null) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (voucherNo != null) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), strings.trustLedgerVoucherFormat, voucherNo),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (item.isReversal) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.errorContainer,
                            contentColor = colorScheme.onErrorContainer,
                            modifier = Modifier.testTag("trust_ledger_reversal_tag"),
                        ) {
                            Text(
                                text = strings.trustLedgerReversalBadge,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> TrustFilterDropdownChip(
    label: String,
    selectedValue: String,
    options: List<T>,
    optionLabel: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelected: (T) -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLow,
            contentColor = colorScheme.onSurface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$label: $selectedValue",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                val selected = isSelected(option)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            color = if (selected) colorScheme.primary else colorScheme.onSurface,
                        )
                    },
                    trailingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

@Composable
internal fun TrustLoadingView(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(color = colorScheme.primary)
            Text(
                text = strings.trustLoading,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun TrustErrorBanner(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    CleanErrorBox(
        message = message,
        onRetry = onRetry,
        modifier = modifier,
    )
}
