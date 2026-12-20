package com.example.feature.business

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.CompactLanguageToggleButton
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.ActiveFiltersSummaryRow
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CompactHeaderActionButton
import com.example.core.ui.CompactSearchField
import com.example.core.ui.CopyErrorButton
import com.example.feature.synnera.SynneraPlacementViewModel
import com.example.feature.synnera.SynneraRepository
import com.example.feature.synnera.SynneraSponsoredCard

internal fun businessSponsoredSplitIndex(itemCount: Int): Int =
    if (itemCount <= 0) 0 else minOf(5, itemCount)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessScreen(
    isGuest: Boolean = false,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSignOut: () -> Unit = {},
    onOpenBrandHub: () -> Unit = {},
    onOpenMyBusinesses: (showEditBanner: Boolean) -> Unit = {},
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
    modifier: Modifier = Modifier,
    viewModel: BusinessViewModel = viewModel(),
    formViewModel: BusinessFormViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val businessSponsored by synneraPlacementViewModel.businessSponsored.collectAsStateWithLifecycle()
    val listState = viewModel.listState
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showBusinessForm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.scrollResetToken) {
        if (uiState.scrollResetToken > 0) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(currentLanguage) {
        synneraPlacementViewModel.ensureBusinessSponsoredLoaded(currentLanguage)
    }

    if (!isGuest && showBusinessForm) {
        BusinessFormScreen(
            formViewModel = formViewModel,
            currentLanguage = currentLanguage,
            onBackClick = { showBusinessForm = false },
            onSaved = { businessId, isCreated ->
                showBusinessForm = false
                viewModel.refreshList()
                if (isCreated) {
                    viewModel.openListingDetail(
                        businessId = businessId,
                        banner = BusinessDetailBanner.CREATED_PENDING,
                        isGuest = false,
                    )
                } else {
                    viewModel.closeListingDetail()
                    onOpenMyBusinesses(true)
                }
            },
            modifier = modifier,
        )
        return
    }

    if (detailState !is BusinessDetailUiState.Closed) {
        BusinessDetailScreen(
            detailState = detailState,
            currentLanguage = currentLanguage,
            onBackClick = viewModel::closeListingDetail,
            onRetryClick = viewModel::retryListingDetail,
            onTrackCall = viewModel::trackCallStat,
            onTrackWhatsApp = viewModel::trackWhatsAppStat,
            onToggleRecommend = viewModel::toggleRecommend,
            onToggleSave = viewModel::toggleSave,
            onSubmitReport = viewModel::submitReport,
            onResetReportState = viewModel::resetReportDialogState,
            isGuest = isGuest,
            onOpenLogin = onOpenLogin,
            onEditListing = if (isGuest) {
                null
            } else {
                { id, detail ->
                    formViewModel.startEdit(id, detail)
                    showBusinessForm = true
                }
            },
            onOpenMyBusinesses = if (isGuest) null else { { onOpenMyBusinesses(false) } },
            modifier = modifier,
        )
        return
    }

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_business")
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.10f),
                            colorScheme.primary.copy(alpha = 0.0f),
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.06f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.90f, size.height * 0.06f),
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
        ) {
            // Scroll-away 56 dp TopAppBar
            TopAppBar(
                expandedHeight = 56.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                title = {
                    Text(
                        text = strings.businessTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("business_title"),
                    )
                },
                actions = {
                    CompactLanguageToggleButton(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )
                    if (isGuest) {
                        IconButton(
                            onClick = onOpenLogin,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("business_login_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Login,
                                contentDescription = strings.guestLoginButton,
                                tint = colorScheme.primary,
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { onOpenMyBusinesses(false) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("business_my_businesses_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = strings.myBusinessesTitle,
                                tint = colorScheme.primary,
                            )
                        }
                    }
                },
            )

            // Pinned 52 dp search + Filter + Sort row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                CompactSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    placeholder = strings.businessSearchPlaceholder,
                    clearContentDescription = strings.directoryClearSearchCd,
                    onClear = viewModel::onClearSearch,
                    onSearch = {
                        keyboardController?.hide()
                        viewModel.onSearchSubmit()
                    },
                    testTag = "business_search_input",
                    clearButtonTestTag = "business_clear_search_button",
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                )

                CompactHeaderActionButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = strings.filterButtonCd,
                    onClick = { showFilterSheet = true },
                    testTag = "business_filter_button",
                    badgeCount = uiState.activeSheetFilterCount,
                    badgeTestTag = "business_filter_badge",
                )

                Box {
                    CompactHeaderActionButton(
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = strings.sortLabel,
                        onClick = { sortMenuExpanded = true },
                        testTag = "business_sort_button",
                        isActive = uiState.sortOption != BusinessSortOption.entries.first(),
                    )
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        modifier = Modifier.testTag("business_sort_menu"),
                    ) {
                        BusinessSortOption.entries.forEach { option ->
                            val isSelected = option == uiState.sortOption
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label(strings),
                                        color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    viewModel.onSortSelected(option)
                                },
                                modifier = Modifier.testTag("business_sort_${option.rpcValue}"),
                            )
                        }
                    }
                }
            }

            if (uiState.activeSheetFilterCount > 0) {
                ActiveFiltersSummaryRow(
                    summaryText = strings.activeFiltersCountLabel(uiState.activeSheetFilterCount),
                    clearLabel = strings.filterClear,
                    onClear = viewModel::clearSheetFilters,
                    rowTestTag = "business_active_filters_row",
                    clearTestTag = "business_active_filters_clear",
                )
            }

            // Body states
            when {
                uiState.isLoadingInitial && uiState.listings.isEmpty() -> {
                    BusinessQuickChipsRow(
                        emergencyOnly = uiState.emergencyOnly,
                        verifiedOnly = uiState.verifiedOnly,
                        homeBasedOnly = uiState.homeBasedOnly,
                        onToggleEmergency = viewModel::toggleEmergencyOnly,
                        onToggleVerified = viewModel::toggleVerifiedOnly,
                        onToggleHomeBased = viewModel::toggleHomeBasedOnly,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                            Text(
                                text = strings.businessLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                uiState.errorMessage != null && uiState.listings.isEmpty() -> {
                    BusinessQuickChipsRow(
                        emergencyOnly = uiState.emergencyOnly,
                        verifiedOnly = uiState.verifiedOnly,
                        homeBasedOnly = uiState.homeBasedOnly,
                        onToggleEmergency = viewModel::toggleEmergencyOnly,
                        onToggleVerified = viewModel::toggleVerifiedOnly,
                        onToggleHomeBased = viewModel::toggleHomeBasedOnly,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    BusinessStatusView(
                        icon = Icons.Outlined.ErrorOutline,
                        title = strings.businessErrorTitle,
                        message = uiState.errorMessage.orEmpty(),
                        actionLabel = strings.directoryRetry,
                        onAction = viewModel::retryList,
                        showCopyError = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                uiState.listings.isEmpty() -> {
                    BusinessQuickChipsRow(
                        emergencyOnly = uiState.emergencyOnly,
                        verifiedOnly = uiState.verifiedOnly,
                        homeBasedOnly = uiState.homeBasedOnly,
                        onToggleEmergency = viewModel::toggleEmergencyOnly,
                        onToggleVerified = viewModel::toggleVerifiedOnly,
                        onToggleHomeBased = viewModel::toggleHomeBasedOnly,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    BusinessStatusView(
                        icon = Icons.Outlined.Storefront,
                        title = if (isGuest) strings.guestNoResults else strings.businessEmptyTitle,
                        message = if (isGuest && !uiState.hasAnyFilterOrQuery) "" else strings.businessEmptyMessage,
                        actionLabel = if (uiState.hasAnyFilterOrQuery) strings.filterClear else null,
                        onAction = if (uiState.hasAnyFilterOrQuery) viewModel::clearAllFilters else null,
                        modifier = Modifier.weight(1f),
                    )
                }

                else -> {
                    val splitIndex = businessSponsoredSplitIndex(uiState.listings.size)
                    val firstListings = uiState.listings.take(splitIndex)
                    val remainingListings = uiState.listings.drop(splitIndex)

                    com.example.core.ui.LoadMoreOnScroll(
                        listState = listState,
                        enabled = uiState.hasMore && !uiState.isLoadingInitial && !uiState.isLoadingMore,
                        hasError = uiState.errorMessage != null,
                        onLoadMore = viewModel::loadMore,
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .testTag("business_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = if (isGuest) 8.dp else 76.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Quick chips scroll away with the list
                        item(key = "business_quick_chips_row") {
                            BusinessQuickChipsRow(
                                emergencyOnly = uiState.emergencyOnly,
                                verifiedOnly = uiState.verifiedOnly,
                                homeBasedOnly = uiState.homeBasedOnly,
                                onToggleEmergency = viewModel::toggleEmergencyOnly,
                                onToggleVerified = viewModel::toggleVerifiedOnly,
                                onToggleHomeBased = viewModel::toggleHomeBasedOnly,
                            )
                        }

                        itemsIndexed(
                            items = firstListings,
                            key = { index, item -> item.id ?: "business_$index" },
                        ) { index, item ->
                            BusinessListingCard(
                                item = item,
                                currentLanguage = currentLanguage,
                                onClick = {
                                    item.id?.takeIf { it.isNotBlank() }?.let { id ->
                                        viewModel.openListingDetail(id, isGuest = isGuest)
                                    }
                                },
                                modifier = Modifier.testTag("business_card_$index"),
                            )
                        }

                        if (businessSponsored != null) {
                            item(key = "synnera_business_sponsored") {
                                val sponsored = businessSponsored!!
                                SynneraSponsoredCard(
                                    placement = sponsored,
                                    fallbackPlacementKey = SynneraRepository.PLACEMENT_BUSINESS_SPONSORED,
                                    currentLanguage = currentLanguage,
                                    onImpression = {
                                        synneraPlacementViewModel.recordImpressionOnce(
                                            placement = sponsored,
                                            fallbackPlacementKey = SynneraRepository.PLACEMENT_BUSINESS_SPONSORED,
                                            language = currentLanguage,
                                        )
                                    },
                                    onActionTap = { dest ->
                                        synneraPlacementViewModel.recordPlacementTap(
                                            placement = sponsored,
                                            fallbackPlacementKey = SynneraRepository.PLACEMENT_BUSINESS_SPONSORED,
                                            language = currentLanguage,
                                            resolvedDestination = dest,
                                        )
                                    },
                                    onOpenBrandHub = onOpenBrandHub,
                                )
                            }
                        }

                        itemsIndexed(
                            items = remainingListings,
                            key = { idx, item -> item.id ?: "business_${splitIndex + idx}" },
                        ) { idx, item ->
                            val absoluteIndex = splitIndex + idx
                            BusinessListingCard(
                                item = item,
                                currentLanguage = currentLanguage,
                                onClick = {
                                    item.id?.takeIf { it.isNotBlank() }?.let { id ->
                                        viewModel.openListingDetail(id, isGuest = isGuest)
                                    }
                                },
                                modifier = Modifier.testTag("business_card_$absoluteIndex"),
                            )
                        }

                        if (uiState.isLoadingMore || uiState.errorMessage != null) {
                            item(key = "business_pagination_footer") {
                                com.example.core.ui.PaginationFooter(
                                    isLoadingMore = uiState.isLoadingMore,
                                    errorMessage = uiState.errorMessage,
                                    onRetry = viewModel::retryList,
                                    loadingTestTag = "business_loading_more",
                                    errorTestTag = "business_load_more_error",
                                    retryTestTag = "business_load_more_retry",
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isGuest) {
            ExtendedFloatingActionButton(
                onClick = {
                    formViewModel.startCreate()
                    showBusinessForm = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(strings.businessAddListingButton) },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 12.dp)
                    .testTag("business_add_listing_fab"),
            )
        }
    }

    if (showFilterSheet) {
        BusinessFilterSheet(
            initialCategory = uiState.category,
            initialListingType = uiState.listingType,
            initialServiceMode = uiState.serviceMode,
            initialArea = uiState.area,
            initialCity = uiState.city,
            initialPincode = uiState.pincode,
            onApply = { category, listingType, serviceMode, area, city, pincode ->
                viewModel.applySheetFilters(
                    category = category,
                    listingType = listingType,
                    serviceMode = serviceMode,
                    area = area,
                    city = city,
                    pincode = pincode,
                )
                showFilterSheet = false
            },
            onClear = {
                viewModel.clearSheetFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun BusinessQuickChipsRow(
    emergencyOnly: Boolean,
    verifiedOnly: Boolean,
    homeBasedOnly: Boolean,
    onToggleEmergency: () -> Unit,
    onToggleVerified: () -> Unit,
    onToggleHomeBased: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("business_quick_chips"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = emergencyOnly,
            onClick = onToggleEmergency,
            label = {
                Text(
                    text = strings.businessChipEmergency,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.LocalHospital,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = colorScheme.errorContainer,
                selectedLabelColor = colorScheme.onErrorContainer,
                selectedLeadingIconColor = colorScheme.onErrorContainer,
            ),
            modifier = Modifier.testTag("business_chip_emergency"),
        )

        FilterChip(
            selected = verifiedOnly,
            onClick = onToggleVerified,
            label = {
                Text(
                    text = strings.businessChipVerified,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = colorScheme.primaryContainer,
                selectedLabelColor = colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.testTag("business_chip_verified"),
        )

        FilterChip(
            selected = homeBasedOnly,
            onClick = onToggleHomeBased,
            label = {
                Text(
                    text = strings.businessChipHomeBased,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.HomeWork,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = colorScheme.primaryContainer,
                selectedLabelColor = colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.testTag("business_chip_home_based"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessListingCard(
    item: BusinessListingItem,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val name = item.displayName(currentLanguage)
    val categoryLabel = BusinessCategoryOption.localizedCategoryLabel(item.category, strings)
    val locationLine = item.displayLocationLine(currentLanguage)
    val subtitle = listOfNotNull(categoryLabel, locationLine)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" - ")
    val isVerified = item.isVerified == true
    val isEmergency = item.isEmergency24x7 == true
    val recommendCount = (item.recommendCount ?: 0).coerceAtLeast(0)

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = com.example.core.ui.AjmeriCardDefaults.colors(),
        border = com.example.core.ui.AjmeriCardDefaults.border(),
        elevation = com.example.core.ui.AjmeriCardDefaults.elevation(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BusinessLogoAvatar(
                logoUrl = item.cardImageUrl,
                initial = item.avatarInitial(currentLanguage),
                contentDescription = name,
                size = 40.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    // Recommend count with thumbs-up icon
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ThumbUp,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = recommendCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isVerified || isEmergency) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        if (isVerified) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = strings.businessBadgeVerified,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (isEmergency) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                            ) {
                                Text(
                                    text = strings.businessBadge24x7,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BusinessLogoAvatar(
    logoUrl: String?,
    initial: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    var imageFailed by remember(logoUrl) { mutableStateOf(false) }
    val shape = if (size <= 48.dp) RoundedCornerShape(12.dp) else RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = when {
                size >= 72.dp -> MaterialTheme.typography.headlineMedium
                size >= 48.dp -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            },
            color = colorScheme.onPrimaryContainer,
        )

        if (logoUrl != null && !imageFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .clip(shape),
            )
        }
    }
}

@Composable
internal fun BusinessStatusView(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showCopyError: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (showCopyError && message.isNotBlank()) {
                CopyErrorButton(errorText = message)
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
