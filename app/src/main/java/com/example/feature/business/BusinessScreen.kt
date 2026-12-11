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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LanguageTogglePill
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CopyErrorButton
import com.example.feature.synnera.SynneraPlacementViewModel
import com.example.feature.synnera.SynneraRepository
import com.example.feature.synnera.SynneraSponsoredCard

internal fun businessSponsoredSplitIndex(itemCount: Int): Int =
    if (itemCount <= 0) 0 else minOf(5, itemCount)

@Composable
fun BusinessScreen(
    isGuest: Boolean = false,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenBrandHub: () -> Unit = {},
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
    modifier: Modifier = Modifier,
    viewModel: BusinessViewModel = viewModel(),
    formViewModel: BusinessFormViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val businessSponsored by synneraPlacementViewModel.businessSponsored.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showBusinessForm by remember { mutableStateOf(false) }

    LaunchedEffect(currentLanguage) {
        synneraPlacementViewModel.ensureBusinessSponsoredLoaded(currentLanguage)
    }

    if (!isGuest && showBusinessForm) {
        BusinessFormScreen(
            formViewModel = formViewModel,
            onBackClick = { showBusinessForm = false },
            onSaved = { businessId, isCreated ->
                showBusinessForm = false
                viewModel.refreshList()
                viewModel.openListingDetail(
                    businessId = businessId,
                    banner = if (isCreated) {
                        BusinessDetailBanner.CREATED_PENDING
                    } else {
                        BusinessDetailBanner.UPDATED
                    },
                    isGuest = false,
                )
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
            modifier = modifier,
        )
        return
    }

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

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
            // Header + Search + Filter + Quick chips + Sort
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = strings.businessTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("business_title"),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LanguageTogglePill(
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                        )
                        if (isGuest) {
                            Surface(
                                onClick = onOpenLogin,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("business_login_button"),
                                shape = CircleShape,
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = strings.guestLoginButton,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("business_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = strings.signOutCd,
                                    tint = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar + Filter button with active badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = viewModel::onQueryChanged,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("business_search_input"),
                        placeholder = {
                            Text(
                                text = strings.businessSearchPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colorScheme.primary,
                            )
                        },
                        trailingIcon = {
                            if (uiState.query.isNotEmpty()) {
                                IconButton(
                                    onClick = viewModel::onClearSearch,
                                    modifier = Modifier.testTag("business_clear_search_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = strings.directoryClearSearchCd,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = colorScheme.surfaceContainerLow,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                viewModel.onSearchSubmit()
                            },
                        ),
                    )

                    BusinessFilterActionButton(
                        activeFilterCount = uiState.activeSheetFilterCount,
                        contentDescription = strings.filterButtonCd,
                        onClick = { showFilterSheet = true },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick chips: Emergency 24x7, Verified, Home-based
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("business_quick_chips"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = uiState.emergencyOnly,
                        onClick = viewModel::toggleEmergencyOnly,
                        label = { Text(strings.businessChipEmergency) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.LocalHospital,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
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
                        selected = uiState.verifiedOnly,
                        onClick = viewModel::toggleVerifiedOnly,
                        label = { Text(strings.businessChipVerified) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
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
                        selected = uiState.homeBasedOnly,
                        onClick = viewModel::toggleHomeBasedOnly,
                        label = { Text(strings.businessChipHomeBased) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.HomeWork,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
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

                Spacer(modifier = Modifier.height(8.dp))

                // Sort dropdown
                BusinessSortDropdown(
                    selectedSort = uiState.sortOption,
                    onSortSelected = viewModel::onSortSelected,
                )
            }

            // Body states
            when {
                uiState.isLoadingInitial && uiState.listings.isEmpty() -> {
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

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("business_list"),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = if (isGuest) 24.dp else 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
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

                        if (uiState.errorMessage != null) {
                            item(key = "business_load_more_error") {
                                CleanErrorBox(
                                    message = uiState.errorMessage.orEmpty(),
                                    onRetry = viewModel::retryList,
                                )
                            }
                        }

                        if (uiState.hasMore) {
                            item(key = "business_load_more") {
                                FilledTonalButton(
                                    onClick = viewModel::loadMore,
                                    enabled = !uiState.isLoadingMore,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("business_load_more_button"),
                                ) {
                                    if (uiState.isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = strings.directoryLoadMore,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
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
                    .padding(20.dp)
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
private fun BusinessFilterActionButton(
    activeFilterCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasActive = activeFilterCount > 0

    BadgedBox(
        badge = {
            if (hasActive) {
                Badge(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.testTag("business_filter_badge"),
                ) {
                    Text(activeFilterCount.toString())
                }
            }
        },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(54.dp)
                .testTag("business_filter_button"),
            shape = RoundedCornerShape(16.dp),
            color = if (hasActive) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
            contentColor = if (hasActive) colorScheme.onPrimaryContainer else colorScheme.onSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (hasActive) {
                    colorScheme.primary.copy(alpha = 0.4f)
                } else {
                    colorScheme.outlineVariant.copy(alpha = 0.7f)
                },
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = contentDescription,
                )
            }
        }
    }
}

@Composable
private fun BusinessSortDropdown(
    selectedSort: BusinessSortOption,
    onSortSelected: (BusinessSortOption) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("business_sort_button"),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLow,
            contentColor = colorScheme.onSurface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "${strings.sortLabel}: ${selectedSort.label(strings)}",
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
            modifier = Modifier.testTag("business_sort_menu"),
        ) {
            BusinessSortOption.entries.forEach { option ->
                val isSelected = option == selectedSort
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
                        expanded = false
                        onSortSelected(option)
                    },
                    modifier = Modifier.testTag("business_sort_${option.rpcValue}"),
                )
            }
        }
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
    val isVerified = item.isVerified == true
    val isEmergency = item.isEmergency24x7 == true
    val recommendCount = (item.recommendCount ?: 0).coerceAtLeast(0)

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BusinessLogoAvatar(
                logoUrl = item.safeLogoUrl,
                initial = item.avatarInitial(currentLanguage),
                contentDescription = name,
                size = 54.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    // Recommend count with thumbs-up icon
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ThumbUp,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = recommendCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                // Category chip + Verified badge + 24x7 badge
                if (categoryLabel != null || isVerified || isEmergency) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (categoryLabel != null) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                            ) {
                                Text(
                                    text = categoryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (isVerified) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = strings.businessBadgeVerified,
                                        style = MaterialTheme.typography.labelSmall,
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
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                if (locationLine != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = locationLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = if (size >= 72.dp) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.titleMedium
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
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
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
                    .background(colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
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
