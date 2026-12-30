package com.example.feature.directory

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import com.example.core.ui.ActiveFiltersSummaryRow
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CollapsibleScrollAwayBox
import com.example.core.ui.CompactHeaderActionButton
import com.example.core.ui.CompactSearchField
import com.example.core.ui.CopyErrorButton
import com.example.core.ui.HeaderProfileButton
import com.example.core.ui.shouldShowFamilyTreeEntryPoints
import com.example.feature.admin.AdminFamilyFormScreen
import com.example.feature.admin.FamilyFormMode
import com.example.feature.admin.FamilyVisibilityScreen
import com.example.feature.admin.SuggestCorrectionScreen
import com.example.feature.synnera.ResolvedSynneraDestination
import com.example.feature.synnera.SynneraPlacement
import com.example.feature.synnera.SynneraPlacementViewModel
import com.example.feature.synnera.SynneraRepository
import com.example.feature.synnera.SynneraSponsoredCard
import com.example.feature.tree.FamilyPeoplePickerDialog
import com.example.feature.tree.FamilyTreeOpenResult
import com.example.feature.tree.FamilyTreePickerDialogState
import com.example.feature.tree.FamilyTreeRepository
import com.example.feature.tree.FamilyTreeScreen
import com.example.feature.tree.FamilyTreeViewModel
import com.example.feature.tree.resolveFamilyTreeOpenResult
import com.example.core.config.formatCleanSupabaseError
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.feature.tree.TreeSearchScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    userProfile: UserProfile?,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit = {},
    onOpenMyProfile: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenBrandHub: () -> Unit = {},
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
    modifier: Modifier = Modifier,
    directoryRefreshSignal: Int = 0,
    viewModel: DirectoryViewModel = viewModel(),
    familyTreeViewModel: FamilyTreeViewModel = viewModel(),
    onTreeFullScreenChanged: (Boolean) -> Unit = {},
) {
    val isGuest = userProfile == null
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val familyAdminState by viewModel.familyAdminState.collectAsStateWithLifecycle()
    val directoryBanner by synneraPlacementViewModel.directoryBanner.collectAsStateWithLifecycle()
    val familiesListState = viewModel.familiesListState
    val personsListState = viewModel.personsListState

    LaunchedEffect(uiState.familiesScrollResetToken) {
        if (uiState.familiesScrollResetToken > 0) {
            familiesListState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.personsScrollResetToken) {
        if (uiState.personsScrollResetToken > 0) {
            personsListState.scrollToItem(0)
        }
    }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var editingFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var editFormInstance by rememberSaveable { mutableStateOf(0) }
    var suggestingFor by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }
    var visibilityFor by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }
    var pendingPhotoFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var treePickerState by remember { mutableStateOf<FamilyTreePickerDialogState>(FamilyTreePickerDialogState.Closed) }
    val treePickerScope = rememberCoroutineScope()
    val familyTreeRepository = remember { FamilyTreeRepository() }
    val treeLookupLauncher: (String) -> Unit = { familyId ->
        treePickerState = FamilyTreePickerDialogState.Loading(familyId)
        treePickerScope.launch {
            familyTreeRepository.getFamilyPeoplePhase5(familyId).fold(
                onSuccess = { people ->
                    when (val resolved = resolveFamilyTreeOpenResult(people)) {
                        FamilyTreeOpenResult.Empty -> {
                            treePickerState = FamilyTreePickerDialogState.Empty(familyId)
                        }
                        is FamilyTreeOpenResult.Single -> {
                            treePickerState = FamilyTreePickerDialogState.Closed
                            viewModel.openFamilyTree(resolved.personId)
                        }
                        is FamilyTreeOpenResult.Multiple -> {
                            treePickerState = FamilyTreePickerDialogState.Picking(familyId, resolved.people)
                        }
                    }
                },
                onFailure = { error ->
                    treePickerState = FamilyTreePickerDialogState.Error(
                        familyId = familyId,
                        message = formatCleanSupabaseError(error),
                    )
                },
            )
        }
    }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isAdmin = userProfile?.role?.isAdmin == true

    val familyPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val targetFamilyId = pendingPhotoFamilyId
        pendingPhotoFamilyId = null
        if (uri != null && !targetFamilyId.isNullOrBlank() && isAdmin) {
            viewModel.uploadFamilyPhoto(
                context = context,
                familyId = targetFamilyId,
                imageUri = uri,
                strings = strings,
            )
        }
    }

    LaunchedEffect(directoryRefreshSignal) {
        if (directoryRefreshSignal > 0) {
            viewModel.refreshDirectory()
        }
    }

    LaunchedEffect(currentLanguage) {
        synneraPlacementViewModel.ensureDirectoryBannerLoaded(currentLanguage)
    }

    LaunchedEffect(currentLanguage, showFilterSheet) {
        if (showFilterSheet) {
            viewModel.ensureFilterOptionsLoaded(currentLanguage)
        }
    }

    val activeEditId = editingFamilyId
    if (!isGuest && !activeEditId.isNullOrBlank()) {
        AdminFamilyFormScreen(
            mode = FamilyFormMode.Edit(activeEditId),
            currentLanguage = currentLanguage,
            onBackClick = { editingFamilyId = null },
            onCreated = { _, _ -> },
            onUpdated = {
                editingFamilyId = null
                viewModel.refreshFamilyAfterEdit(activeEditId, strings.adminFamilySaved)
            },
            viewModelKey = "dir_edit_${activeEditId}_$editFormInstance",
            modifier = modifier,
        )
        return
    }

    val activeSuggest = suggestingFor
    if (!isGuest && activeSuggest != null) {
        SuggestCorrectionScreen(
            familyId = activeSuggest.first,
            details = activeSuggest.second,
            onBackClick = { suggestingFor = null },
            modifier = modifier,
        )
        return
    }

    val activeVisibility = visibilityFor
    if (!isGuest && activeVisibility != null) {
        FamilyVisibilityScreen(
            familyId = activeVisibility.first,
            familyTitle = activeVisibility.second.displayHeadName(currentLanguage),
            initialRecordVisibility = activeVisibility.second.recordVisibility,
            onBackClick = { visibilityFor = null },
            onVisibilityChanged = {
                viewModel.refreshFamilyAfterEdit(activeVisibility.first, strings.familyVisibilityUpdatedBanner)
            },
            modifier = modifier,
        )
        return
    }

    when (val activeDetail = detailState) {
        DirectoryDetailState.Closed -> Unit
        is DirectoryDetailState.FamilyDetail -> {
            FamilyProfileScreen(
                profileState = activeDetail.state,
                currentLanguage = currentLanguage,
                onBackClick = viewModel::navigateBackFromDetail,
                onRetryClick = viewModel::retryActiveDetail,
                userRole = userProfile?.role,
                isGuest = isGuest,
                onOpenLogin = onOpenLogin,
                statusBannerMessage = if (isGuest) null else familyAdminState.bannerMessage,
                adminActionBusy = if (isGuest) false else familyAdminState.isBusy,
                adminBusyMessage = if (isGuest) null else familyAdminState.busyMessage,
                adminActionError = if (isGuest) null else familyAdminState.errorMessage,
                onEditFamily = if (!isAdmin) {
                    null
                } else {
                    { fid ->
                        editFormInstance++
                        editingFamilyId = fid
                    }
                },
                onChangePhoto = if (!isAdmin) {
                    null
                } else {
                    { fid ->
                        pendingPhotoFamilyId = fid
                        familyPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                },
                onRemovePhoto = if (!isAdmin) {
                    null
                } else {
                    { fid -> viewModel.removeFamilyPhoto(fid, strings) }
                },
                onManageVisibility = if (!isAdmin) {
                    null
                } else {
                    { fid, details -> visibilityFor = fid to details }
                },
                onArchiveFamily = if (!isAdmin) null else viewModel::archiveFamilyAndReturn,
                onSoftDeleteFamily = if (!isAdmin) null else viewModel::softDeleteFamilyAndReturn,
                onSuggestCorrection = if (isGuest) {
                    null
                } else {
                    { fid, details -> suggestingFor = fid to details }
                },
                onViewFamilyTree = if (shouldShowFamilyTreeEntryPoints(isGuest)) {
                    { fid -> treeLookupLauncher(fid) }
                } else {
                    null
                },
                isFromSharedLink = when (val s = activeDetail.state) {
                    is FamilyProfileState.Error -> viewModel.isFromSharedLink(s.familyId)
                    is FamilyProfileState.Loading -> viewModel.isFromSharedLink(s.familyId)
                    is FamilyProfileState.Loaded -> viewModel.isFromSharedLink(s.familyId)
                    FamilyProfileState.Closed -> false
                },
                modifier = modifier,
            )
            FamilyPeoplePickerDialog(
                state = treePickerState,
                currentLanguage = currentLanguage,
                onSelectPerson = { person ->
                    treePickerState = FamilyTreePickerDialogState.Closed
                    viewModel.openFamilyTree(person.id)
                },
                onRetry = { fid -> treeLookupLauncher(fid) },
                onDismiss = { treePickerState = FamilyTreePickerDialogState.Closed },
            )
            return
        }
        is DirectoryDetailState.PersonDetail -> {
            PersonProfileScreen(
                profileState = activeDetail.state,
                currentLanguage = currentLanguage,
                onBackClick = viewModel::navigateBackFromDetail,
                onRetryClick = viewModel::retryActiveDetail,
                onRelativeClick = viewModel::openPersonProfile,
                onFamilyClick = viewModel::openFamilyProfile,
                onViewFamilyTree = if (shouldShowFamilyTreeEntryPoints(isGuest)) {
                    viewModel::openFamilyTree
                } else {
                    null
                },
                modifier = modifier,
            )
            return
        }
        DirectoryDetailState.TreeSearch -> {
            if (!shouldShowFamilyTreeEntryPoints(isGuest)) {
                LaunchedEffect(Unit) { viewModel.navigateBackFromDetail() }
                return
            }
            TreeSearchScreen(
                viewModel = familyTreeViewModel,
                onBackClick = viewModel::navigateBackFromDetail,
                onSelectPerson = viewModel::openFamilyTree,
                isGuest = isGuest,
                modifier = modifier,
            )
            return
        }
        is DirectoryDetailState.FamilyTree -> {
            if (!shouldShowFamilyTreeEntryPoints(isGuest)) {
                LaunchedEffect(Unit) { viewModel.navigateBackFromDetail() }
                return
            }
            FamilyTreeScreen(
                rootPersonId = activeDetail.rootPersonId,
                currentLanguage = currentLanguage,
                viewModel = familyTreeViewModel,
                onBackClick = viewModel::navigateBackFromDetail,
                onOpenPersonProfile = viewModel::openPersonProfile,
                onMakeRoot = { newRootId ->
                    viewModel.replaceFamilyTreeRoot(newRootId)
                    familyTreeViewModel.loadTree(newRootId, forceRefresh = true)
                },
                userRole = userProfile?.role,
                isGuest = isGuest,
                onFullScreenChanged = onTreeFullScreenChanged,
                modifier = modifier,
            )
            return
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_directory")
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
            // 1a. Scroll-away 56 dp TopAppBar (single row)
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
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("directory_title"),
                    )
                },
                actions = {
                    if (shouldShowFamilyTreeEntryPoints(isGuest)) {
                        IconButton(
                            onClick = viewModel::openTreeSearch,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("directory_family_tree_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountTree,
                                contentDescription = strings.familyTreeButton,
                                tint = colorScheme.primary,
                            )
                        }
                    }
                    CompactLanguageToggleButton(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )
                    HeaderProfileButton(
                        isSignedIn = !isGuest,
                        onOpenLogin = onOpenLogin,
                        onOpenMyProfile = onOpenMyProfile,
                        onSignOut = onSignOut,
                        testTag = "directory_profile_button",
                    )
                },
            )

            // 1b. Compact 36 dp Families | Persons pill switch that scrolls away with the top bar
            CollapsibleScrollAwayBox(
                collapsedFraction = { scrollBehavior.state.collapsedFraction },
            ) {
                DirectorySegmentPillSwitch(
                    activeSegment = uiState.activeSegment,
                    onSegmentSelected = viewModel::onSegmentSelected,
                    familiesLabel = strings.segmentFamilies,
                    personsLabel = strings.segmentPersons,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }

            // 1c. Pinned 52 dp search + Filter + Sort + View mode toggle row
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
                    placeholder = strings.directorySearchPlaceholder,
                    clearContentDescription = strings.directoryClearSearchCd,
                    onClear = viewModel::onClearSearch,
                    onSearch = {
                        keyboardController?.hide()
                        viewModel.onSearchSubmit()
                    },
                    testTag = "directory_search_input",
                    clearButtonTestTag = "directory_clear_search_button",
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                )

                CompactHeaderActionButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = strings.filterButtonCd,
                    onClick = { showFilterSheet = true },
                    testTag = "directory_filter_button",
                    badgeCount = uiState.activeFilterCount,
                    badgeTestTag = "directory_filter_badge",
                )

                Box {
                    CompactHeaderActionButton(
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = strings.sortLabel,
                        onClick = { sortMenuExpanded = true },
                        testTag = "directory_sort_button",
                        isActive = uiState.sortOption != DirectorySortOption.entries.first(),
                    )
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        modifier = Modifier.testTag("directory_sort_menu"),
                    ) {
                        DirectorySortOption.entries.forEach { option ->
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
                                modifier = Modifier.testTag("sort_option_${option.rpcValue}"),
                            )
                        }
                    }
                }

                val isCards = uiState.viewMode == DirectoryViewMode.CARDS
                CompactHeaderActionButton(
                    icon = if (isCards) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.ViewAgenda,
                    contentDescription = if (isCards) strings.viewModeListCd else strings.viewModeCardsCd,
                    onClick = {
                        viewModel.onViewModeSelected(
                            if (isCards) DirectoryViewMode.LIST else DirectoryViewMode.CARDS,
                        )
                    },
                    testTag = "directory_view_mode_toggle",
                )
            }

            // 1d-e. Slim active filter summary row (only shown when filters are active)
            if (uiState.activeFilterCount > 0) {
                ActiveFiltersSummaryRow(
                    summaryText = strings.activeFiltersCountLabel(uiState.activeFilterCount),
                    clearLabel = strings.filterClear,
                    onClear = viewModel::clearFilters,
                    rowTestTag = "directory_active_filters_row",
                    clearTestTag = "directory_active_filters_clear",
                )
            }

            // Content body per selected segment
            val hasSearchOrFilters = uiState.query.isNotBlank() || uiState.activeFilterCount > 0
            val onBannerImpression: (SynneraPlacement) -> Unit = { banner ->
                synneraPlacementViewModel.recordImpressionOnce(
                    placement = banner,
                    fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                    language = currentLanguage,
                )
            }
            val onBannerTap: (SynneraPlacement, ResolvedSynneraDestination) -> Unit = { banner, dest ->
                synneraPlacementViewModel.recordPlacementTap(
                    placement = banner,
                    fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                    language = currentLanguage,
                    resolvedDestination = dest,
                )
            }

            val contentModifier = Modifier
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection)

            if (uiState.activeSegment == DirectorySegment.FAMILIES) {
                FamiliesDirectoryContent(
                    uiState = uiState,
                    listState = familiesListState,
                    currentLanguage = currentLanguage,
                    isGuest = isGuest,
                    hasSearchOrFilters = hasSearchOrFilters,
                    directoryBanner = directoryBanner,
                    onBannerImpression = onBannerImpression,
                    onBannerTap = onBannerTap,
                    onOpenBrandHub = onOpenBrandHub,
                    onFamilyClick = viewModel::openFamilyProfile,
                    onRetry = viewModel::retryFamilies,
                    onLoadMore = viewModel::loadMoreFamilies,
                    onClearSearchAndFilters = viewModel::clearSearchAndFilters,
                    modifier = contentModifier,
                )
            } else {
                PersonsDirectoryContent(
                    uiState = uiState,
                    listState = personsListState,
                    currentLanguage = currentLanguage,
                    isGuest = isGuest,
                    hasSearchOrFilters = hasSearchOrFilters,
                    directoryBanner = directoryBanner,
                    onBannerImpression = onBannerImpression,
                    onBannerTap = onBannerTap,
                    onOpenBrandHub = onOpenBrandHub,
                    onPersonClick = { person ->
                        person.id?.takeIf { it.isNotBlank() }?.let(viewModel::openPersonProfile)
                    },
                    onRetry = viewModel::retryPersons,
                    onLoadMore = viewModel::loadMorePersons,
                    onClearSearchAndFilters = viewModel::clearSearchAndFilters,
                    modifier = contentModifier,
                )
            }
        }
    }

    if (showFilterSheet) {
        DirectoryFilterSheet(
            initialSubCaste = uiState.subCaste,
            initialVillage = uiState.village,
            initialArea = uiState.area,
            initialOccupation = uiState.occupation,
            subCasteOptions = uiState.subCasteOptions,
            villageCityOptions = uiState.villageCityOptions,
            isLoadingOptions = uiState.isLoadingFilterOptions,
            optionsError = uiState.filterOptionsError,
            onRetryOptions = {
                viewModel.ensureFilterOptionsLoaded(currentLanguage, forceRefresh = true)
            },
            onApply = { subCaste, village, area, occupation ->
                viewModel.applyFilters(
                    subCaste = subCaste,
                    village = village,
                    area = area,
                    occupation = occupation,
                )
                showFilterSheet = false
            },
            onClear = {
                viewModel.clearFilters()
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun FamiliesDirectoryContent(
    uiState: DirectoryUiState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    isGuest: Boolean,
    hasSearchOrFilters: Boolean,
    directoryBanner: SynneraPlacement?,
    onBannerImpression: (SynneraPlacement) -> Unit,
    onBannerTap: (SynneraPlacement, ResolvedSynneraDestination) -> Unit,
    onOpenBrandHub: () -> Unit,
    onFamilyClick: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onClearSearchAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    when {
        uiState.isLoadingInitial && uiState.families.isEmpty() -> {
            DirectoryLoadingView(
                label = strings.directoryLoading,
                modifier = modifier,
            )
        }

        uiState.errorMessage != null && uiState.families.isEmpty() -> {
            DirectoryStatusView(
                icon = Icons.Outlined.ErrorOutline,
                title = strings.directoryErrorTitle,
                message = uiState.errorMessage,
                actionLabel = strings.directoryRetry,
                onAction = onRetry,
                showCopyError = true,
                modifier = modifier,
            )
        }

        uiState.families.isEmpty() -> {
            Column(modifier = modifier.fillMaxWidth()) {
                if (directoryBanner != null) {
                    SynneraSponsoredCard(
                        placement = directoryBanner,
                        fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                        currentLanguage = currentLanguage,
                        onImpression = { onBannerImpression(directoryBanner) },
                        onActionTap = { dest -> onBannerTap(directoryBanner, dest) },
                        onOpenBrandHub = onOpenBrandHub,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                DirectoryStatusView(
                    icon = Icons.Outlined.SearchOff,
                    title = if (isGuest) strings.guestNoResults else strings.directoryEmptyTitle,
                    message = if (isGuest && !hasSearchOrFilters) "" else strings.directoryEmptyMessage,
                    actionLabel = if (hasSearchOrFilters) strings.filterClear else null,
                    onAction = if (hasSearchOrFilters) onClearSearchAndFilters else null,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        else -> {
            val isCards = uiState.viewMode == DirectoryViewMode.CARDS
            val verticalSpacing = if (isCards) 8.dp else 0.dp
            val itemHorizontalPad = if (isCards) 0.dp else 16.dp
            com.example.core.ui.LoadMoreOnScroll(
                listState = listState,
                enabled = uiState.hasMore && !uiState.isLoadingInitial && !uiState.isLoadingMore,
                hasError = uiState.errorMessage != null,
                onLoadMore = onLoadMore,
            )
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("directory_family_list"),
                contentPadding = if (isCards) {
                    PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                } else {
                    PaddingValues(top = 0.dp, bottom = 8.dp)
                },
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            ) {
                if (directoryBanner != null) {
                    item(key = "synnera_directory_banner") {
                        SynneraSponsoredCard(
                            placement = directoryBanner,
                            fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                            currentLanguage = currentLanguage,
                            onImpression = { onBannerImpression(directoryBanner) },
                            onActionTap = { dest -> onBannerTap(directoryBanner, dest) },
                            onOpenBrandHub = onOpenBrandHub,
                            modifier = Modifier.padding(horizontal = itemHorizontalPad, vertical = if (isCards) 0.dp else 4.dp),
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.families,
                    key = { _, item -> item.id },
                ) { index, family ->
                    if (isCards) {
                        FamilyCard(
                            family = family,
                            currentLanguage = currentLanguage,
                            onClick = { onFamilyClick(family.id) },
                            modifier = Modifier.testTag("directory_family_card_$index"),
                        )
                    } else {
                        FamilyCompactListItem(
                            family = family,
                            currentLanguage = currentLanguage,
                            onClick = { onFamilyClick(family.id) },
                            modifier = Modifier.testTag("directory_family_row_$index"),
                        )
                    }
                }

                if (uiState.isLoadingMore || uiState.errorMessage != null) {
                    item(key = "families_pagination_footer") {
                        Box(modifier = Modifier.padding(horizontal = itemHorizontalPad)) {
                            com.example.core.ui.PaginationFooter(
                                isLoadingMore = uiState.isLoadingMore,
                                errorMessage = uiState.errorMessage,
                                onRetry = onRetry,
                                loadingTestTag = "directory_loading_more",
                                errorTestTag = "directory_load_more_error",
                                retryTestTag = "directory_load_more_retry",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonsDirectoryContent(
    uiState: DirectoryUiState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    isGuest: Boolean,
    hasSearchOrFilters: Boolean,
    directoryBanner: SynneraPlacement?,
    onBannerImpression: (SynneraPlacement) -> Unit,
    onBannerTap: (SynneraPlacement, ResolvedSynneraDestination) -> Unit,
    onOpenBrandHub: () -> Unit,
    onPersonClick: (DirectoryPerson) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onClearSearchAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    when {
        uiState.isLoadingPersonsInitial && uiState.persons.isEmpty() -> {
            DirectoryLoadingView(
                label = strings.personsLoading,
                modifier = modifier,
            )
        }

        uiState.personsErrorMessage != null && uiState.persons.isEmpty() -> {
            DirectoryStatusView(
                icon = Icons.Outlined.ErrorOutline,
                title = strings.directoryErrorTitle,
                message = uiState.personsErrorMessage,
                actionLabel = strings.directoryRetry,
                onAction = onRetry,
                showCopyError = true,
                modifier = modifier,
            )
        }

        uiState.persons.isEmpty() -> {
            Column(modifier = modifier.fillMaxWidth()) {
                if (directoryBanner != null) {
                    SynneraSponsoredCard(
                        placement = directoryBanner,
                        fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                        currentLanguage = currentLanguage,
                        onImpression = { onBannerImpression(directoryBanner) },
                        onActionTap = { dest -> onBannerTap(directoryBanner, dest) },
                        onOpenBrandHub = onOpenBrandHub,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                DirectoryStatusView(
                    icon = Icons.Outlined.SearchOff,
                    title = if (isGuest) strings.guestNoResults else strings.personsEmptyTitle,
                    message = if (isGuest && !hasSearchOrFilters) "" else strings.personsEmptyMessage,
                    actionLabel = if (hasSearchOrFilters) strings.filterClear else null,
                    onAction = if (hasSearchOrFilters) onClearSearchAndFilters else null,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        else -> {
            val isCards = uiState.viewMode == DirectoryViewMode.CARDS
            val verticalSpacing = if (isCards) 8.dp else 0.dp
            val itemHorizontalPad = if (isCards) 0.dp else 16.dp
            com.example.core.ui.LoadMoreOnScroll(
                listState = listState,
                enabled = uiState.hasMorePersons && !uiState.isLoadingPersonsInitial && !uiState.isLoadingPersonsMore,
                hasError = uiState.personsErrorMessage != null,
                onLoadMore = onLoadMore,
            )
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("directory_persons_list"),
                contentPadding = if (isCards) {
                    PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                } else {
                    PaddingValues(top = 0.dp, bottom = 8.dp)
                },
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            ) {
                if (directoryBanner != null) {
                    item(key = "synnera_directory_banner_persons") {
                        SynneraSponsoredCard(
                            placement = directoryBanner,
                            fallbackPlacementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                            currentLanguage = currentLanguage,
                            onImpression = { onBannerImpression(directoryBanner) },
                            onActionTap = { dest -> onBannerTap(directoryBanner, dest) },
                            onOpenBrandHub = onOpenBrandHub,
                            modifier = Modifier.padding(horizontal = itemHorizontalPad, vertical = if (isCards) 0.dp else 4.dp),
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.persons,
                    key = { index, item -> item.id ?: "person_$index" },
                ) { index, person ->
                    if (isCards) {
                        PersonCard(
                            person = person,
                            currentLanguage = currentLanguage,
                            onClick = { onPersonClick(person) },
                            modifier = Modifier.testTag("directory_person_card_$index"),
                        )
                    } else {
                        PersonCompactListItem(
                            person = person,
                            currentLanguage = currentLanguage,
                            onClick = { onPersonClick(person) },
                            modifier = Modifier.testTag("directory_person_row_$index"),
                        )
                    }
                }

                if (uiState.isLoadingPersonsMore || uiState.personsErrorMessage != null) {
                    item(key = "persons_pagination_footer") {
                        Box(modifier = Modifier.padding(horizontal = itemHorizontalPad)) {
                            com.example.core.ui.PaginationFooter(
                                isLoadingMore = uiState.isLoadingPersonsMore,
                                errorMessage = uiState.personsErrorMessage,
                                onRetry = onRetry,
                                loadingTestTag = "directory_persons_loading_more",
                                errorTestTag = "directory_persons_load_more_error",
                                retryTestTag = "directory_persons_load_more_retry",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryLoadingView(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(color = colorScheme.primary)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DirectorySegmentPillSwitch(
    activeSegment: DirectorySegment,
    onSegmentSelected: (DirectorySegment) -> Unit,
    familiesLabel: String,
    personsLabel: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .testTag("directory_segment_switch"),
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DirectorySegmentPillOption(
                selected = activeSegment == DirectorySegment.FAMILIES,
                icon = Icons.Outlined.Groups,
                label = familiesLabel,
                onClick = { onSegmentSelected(DirectorySegment.FAMILIES) },
                testTag = "directory_segment_families",
                modifier = Modifier.weight(1f),
            )
            DirectorySegmentPillOption(
                selected = activeSegment == DirectorySegment.PERSONS,
                icon = Icons.Outlined.Person,
                label = personsLabel,
                onClick = { onSegmentSelected(DirectorySegment.PERSONS) },
                testTag = "directory_segment_persons",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DirectorySegmentPillOption(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(if (selected) colorScheme.primaryContainer else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FamilyCard(
    family: Family,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val headName = family.displayHeadName(currentLanguage)
    val subCaste = family.displaySubCaste(currentLanguage)
    val locationLine = family.displayLocationLine(currentLanguage)
    val familyCode = family.familyCode?.trim()?.takeIf { it.isNotEmpty() }
    val subtitle = listOfNotNull(subCaste, locationLine)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" - ")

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
            DirectoryAvatar(
                photoUrl = family.safePhotoUrl,
                initial = family.avatarInitial(currentLanguage),
                contentDescription = headName,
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
                        text = headName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (familyCode != null) {
                        FamilyCodeChip(code = familyCode)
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
            }
        }
    }
}

@Composable
private fun FamilyCompactListItem(
    family: Family,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val headName = family.displayHeadName(currentLanguage)
    val subCaste = family.displaySubCaste(currentLanguage)
    val locationLine = family.displayLocationLine(currentLanguage)
    val familyCode = family.familyCode?.trim()?.takeIf { it.isNotEmpty() }
    val subtitle = listOfNotNull(subCaste, locationLine)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" - ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DirectoryAvatar(
                photoUrl = family.safePhotoUrl,
                initial = family.avatarInitial(currentLanguage),
                contentDescription = headName,
                size = 36.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = headName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (familyCode != null) {
                FamilyCodeChip(code = familyCode)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun FamilyCodeChip(code: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun DirectoryAvatar(
    photoUrl: String?,
    initial: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    var imageFailed by remember(photoUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = if (size >= 48.dp) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleSmall
            },
            color = colorScheme.onPrimaryContainer,
        )

        if (photoUrl != null && !imageFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun DirectoryStatusView(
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
                modifier = Modifier.testTag("directory_status_message"),
            )

            if (showCopyError && message.isNotBlank()) {
                CopyErrorButton(errorText = message)
            }

            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("directory_status_action_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
