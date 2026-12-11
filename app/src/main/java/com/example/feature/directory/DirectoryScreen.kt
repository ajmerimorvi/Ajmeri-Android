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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.semantics.Role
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
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CopyErrorButton
import com.example.feature.admin.AdminFamilyFormScreen
import com.example.feature.admin.FamilyFormMode
import com.example.feature.admin.FamilyVisibilityScreen
import com.example.feature.admin.SuggestCorrectionScreen
import com.example.feature.synnera.ResolvedSynneraDestination
import com.example.feature.synnera.SynneraPlacement
import com.example.feature.synnera.SynneraPlacementViewModel
import com.example.feature.synnera.SynneraRepository
import com.example.feature.synnera.SynneraSponsoredCard
import com.example.feature.tree.FamilyTreeScreen
import com.example.feature.tree.FamilyTreeViewModel
import com.example.feature.tree.TreeSearchScreen

@Composable
fun DirectoryScreen(
    userProfile: UserProfile?,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenBrandHub: () -> Unit = {},
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
    modifier: Modifier = Modifier,
    directoryRefreshSignal: Int = 0,
    viewModel: DirectoryViewModel = viewModel(),
    familyTreeViewModel: FamilyTreeViewModel = viewModel(),
) {
    val isGuest = userProfile == null
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val familyAdminState by viewModel.familyAdminState.collectAsStateWithLifecycle()
    val directoryBanner by synneraPlacementViewModel.directoryBanner.collectAsStateWithLifecycle()
    val familiesListState = rememberLazyListState()
    val personsListState = rememberLazyListState()
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var editingFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var editFormInstance by rememberSaveable { mutableStateOf(0) }
    var suggestingFor by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }
    var visibilityFor by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }
    var pendingPhotoFamilyId by rememberSaveable { mutableStateOf<String?>(null) }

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
                modifier = modifier,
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
                onViewFamilyTree = viewModel::openFamilyTree,
                modifier = modifier,
            )
            return
        }
        DirectoryDetailState.TreeSearch -> {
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
                modifier = modifier,
            )
            return
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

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
            // Header + Segmented Switch + Search + Filter + Sort + View Mode controls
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
                            text = strings.directoryTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("directory_title"),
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
                                    .testTag("directory_login_button"),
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
                                modifier = Modifier.testTag("directory_sign_out_button"),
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

                Spacer(modifier = Modifier.height(6.dp))

                // Verified role badge from `profiles` table (signed-in only) + Family Tree entry point
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isGuest) Arrangement.End else Arrangement.SpaceBetween,
                ) {
                    if (userProfile != null) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("directory_user_role_badge"),
                        ) {
                            Text(
                                text = strings.roleLabel(userProfile.role),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = viewModel::openTreeSearch,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("directory_family_tree_button"),
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountTree,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.familyTreeButton,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Families | Persons segmented switch
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_segment_switch"),
                ) {
                    SegmentedButton(
                        selected = uiState.activeSegment == DirectorySegment.FAMILIES,
                        onClick = { viewModel.onSegmentSelected(DirectorySegment.FAMILIES) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("directory_segment_families"),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(strings.segmentFamilies) },
                    )
                    SegmentedButton(
                        selected = uiState.activeSegment == DirectorySegment.PERSONS,
                        onClick = { viewModel.onSegmentSelected(DirectorySegment.PERSONS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("directory_segment_persons"),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(strings.segmentPersons) },
                    )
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
                            .testTag("directory_search_input"),
                        placeholder = {
                            Text(
                                text = strings.directorySearchPlaceholder,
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
                                    modifier = Modifier.testTag("directory_clear_search_button"),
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

                    FilterActionButton(
                        activeFilterCount = uiState.activeFilterCount,
                        contentDescription = strings.filterButtonCd,
                        onClick = { showFilterSheet = true },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sort dropdown + Cards/List view mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SortDropdownButton(
                        selectedSort = uiState.sortOption,
                        onSortSelected = viewModel::onSortSelected,
                    )

                    ViewModeToggle(
                        viewMode = uiState.viewMode,
                        onViewModeSelected = viewModel::onViewModeSelected,
                    )
                }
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
                    modifier = Modifier.weight(1f),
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
                    modifier = Modifier.weight(1f),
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
            val verticalSpacing = if (uiState.viewMode == DirectoryViewMode.CARDS) 12.dp else 8.dp
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("directory_family_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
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
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.families,
                    key = { _, item -> item.id },
                ) { index, family ->
                    if (uiState.viewMode == DirectoryViewMode.CARDS) {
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

                if (uiState.errorMessage != null) {
                    item(key = "families_load_more_error") {
                        LoadMoreErrorBanner(
                            message = uiState.errorMessage,
                            onRetry = onRetry,
                            testTag = "directory_load_more_error",
                        )
                    }
                }

                if (uiState.hasMore) {
                    item(key = "families_load_more_button") {
                        LoadMoreButtonItem(
                            isLoadingMore = uiState.isLoadingMore,
                            onLoadMore = onLoadMore,
                            testTag = "directory_load_more_button",
                        )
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
            val verticalSpacing = if (uiState.viewMode == DirectoryViewMode.CARDS) 12.dp else 8.dp
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("directory_persons_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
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
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.persons,
                    key = { index, item -> item.id ?: "person_$index" },
                ) { index, person ->
                    if (uiState.viewMode == DirectoryViewMode.CARDS) {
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

                if (uiState.personsErrorMessage != null) {
                    item(key = "persons_load_more_error") {
                        LoadMoreErrorBanner(
                            message = uiState.personsErrorMessage,
                            onRetry = onRetry,
                            testTag = "directory_persons_load_more_error",
                        )
                    }
                }

                if (uiState.hasMorePersons) {
                    item(key = "persons_load_more_button") {
                        LoadMoreButtonItem(
                            isLoadingMore = uiState.isLoadingPersonsMore,
                            onLoadMore = onLoadMore,
                            testTag = "directory_persons_load_more_button",
                        )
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
private fun LoadMoreErrorBanner(
    message: String,
    onRetry: () -> Unit,
    testTag: String,
) {
    CleanErrorBox(
        message = message,
        onRetry = onRetry,
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun LoadMoreButtonItem(
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FilledTonalButton(
            onClick = onLoadMore,
            enabled = !isLoadingMore,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (isLoadingMore) {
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

@Composable
private fun FilterActionButton(
    activeFilterCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasActiveFilters = activeFilterCount > 0

    BadgedBox(
        badge = {
            if (hasActiveFilters) {
                Badge(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.testTag("directory_filter_badge"),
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
                .testTag("directory_filter_button"),
            shape = RoundedCornerShape(16.dp),
            color = if (hasActiveFilters) {
                colorScheme.primaryContainer
            } else {
                colorScheme.surfaceContainerLow
            },
            contentColor = if (hasActiveFilters) {
                colorScheme.onPrimaryContainer
            } else {
                colorScheme.onSurface
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (hasActiveFilters) {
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
private fun SortDropdownButton(
    selectedSort: DirectorySortOption,
    onSortSelected: (DirectorySortOption) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("directory_sort_button"),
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
            modifier = Modifier.testTag("directory_sort_menu"),
        ) {
            DirectorySortOption.entries.forEach { option ->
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
                    modifier = Modifier.testTag("sort_option_${option.rpcValue}"),
                )
            }
        }
    }
}

@Composable
private fun ViewModeToggle(
    viewMode: DirectoryViewMode,
    onViewModeSelected: (DirectoryViewMode) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.testTag("directory_view_mode_toggle"),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ViewModeButton(
                icon = Icons.Outlined.ViewAgenda,
                contentDescription = strings.viewModeCardsCd,
                selected = viewMode == DirectoryViewMode.CARDS,
                onClick = { onViewModeSelected(DirectoryViewMode.CARDS) },
                testTag = "view_mode_cards",
            )
            ViewModeButton(
                icon = Icons.AutoMirrored.Outlined.ViewList,
                contentDescription = strings.viewModeListCd,
                selected = viewMode == DirectoryViewMode.LIST,
                onClick = { onViewModeSelected(DirectoryViewMode.LIST) },
                testTag = "view_mode_list",
            )
        }
    }
}

@Composable
private fun ViewModeButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
        contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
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

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerLow,
        ),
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
            DirectoryAvatar(
                photoUrl = family.safePhotoUrl,
                initial = family.avatarInitial(currentLanguage),
                contentDescription = headName,
                size = 52.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = headName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (familyCode != null) {
                        FamilyCodeChip(code = familyCode)
                    }
                }

                if (subCaste != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = subCaste,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (locationLine != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
        ?.joinToString(" • ")

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                Text(
                    text = headName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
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
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
