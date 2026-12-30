package com.example.feature.tree

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreeScreen(
    rootPersonId: String,
    currentLanguage: AppLanguage,
    viewModel: FamilyTreeViewModel,
    onBackClick: () -> Unit,
    onOpenPersonProfile: (String) -> Unit,
    onMakeRoot: (String) -> Unit,
    modifier: Modifier = Modifier,
    userRole: UserRole? = null,
    isGuest: Boolean = userRole == null,
    onFullScreenChanged: (Boolean) -> Unit = {},
) {
    val uiState by viewModel.treeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val hostActivity = remember(view) { view.context.findActivity() }
    val coroutineScope = rememberCoroutineScope()

    val treePrefs = remember(context) { TreePreferences(context.applicationContext) }
    var prefsLoaded by remember { mutableStateOf(false) }
    var displayType by remember { mutableStateOf(TreeDisplayType.TREE) }
    var orientation by remember { mutableStateOf(TreeOrientation.HORIZONTAL) }
    var isFullScreen by rememberSaveable { mutableStateOf(false) }
    var pendingFocusMeId by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedNode by remember { mutableStateOf<FamilyTreeNode?>(null) }
    var focusedNodeId by remember { mutableStateOf<String?>(null) }
    var focusNonce by remember { mutableLongStateOf(0L) }
    var focusRequest by remember { mutableStateOf<FocusRequest?>(null) }

    // Export menu & progress/error states
    var showExportMenu by remember { mutableStateOf(false) }
    var exportProgressMessage by remember { mutableStateOf<String?>(null) }
    var exportErrorMessage by remember { mutableStateOf<String?>(null) }

    val activeFullScreen = isFullScreen && displayType == TreeDisplayType.TREE
    val latestOnFullScreenChanged by rememberUpdatedState(onFullScreenChanged)

    LaunchedEffect(activeFullScreen) {
        latestOnFullScreenChanged(activeFullScreen)
    }

    DisposableEffect(Unit) {
        onDispose {
            latestOnFullScreenChanged(false)
        }
    }

    DisposableEffect(activeFullScreen, hostActivity, view) {
        val window = hostActivity?.window
        val controller = if (window != null) {
            WindowInsetsControllerCompat(window, view)
        } else {
            null
        }
        if (activeFullScreen && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (activeFullScreen && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullScreen) {
            isFullScreen = false
        } else {
            onBackClick()
        }
    }

    // Restore persisted displayType, viewMode, and orientation before loading tree
    LaunchedEffect(isGuest) {
        if (!isGuest) {
            viewModel.ensureMyTreePersonLoaded()
        }
        val saved = treePrefs.readCurrent()
        displayType = saved.displayType
        orientation = saved.orientation
        viewModel.applySavedViewMode(saved.viewMode)
        prefsLoaded = true
    }

    LaunchedEffect(rootPersonId, prefsLoaded) {
        if (prefsLoaded) {
            focusedNodeId = null
            viewModel.loadTree(rootPersonId)
        }
    }

    val organizedTree = remember(uiState.response, rootPersonId, currentLanguage) {
        uiState.response?.let { response ->
            organizeFamilyTree(
                rootPersonId = rootPersonId,
                response = response,
                language = currentLanguage,
                nodeLimit = FamilyTreeRepository.DEFAULT_NODE_LIMIT,
            )
        }
    }

    val treeLayout = remember(organizedTree, rootPersonId, orientation) {
        organizedTree?.let { tree ->
            computeFamilyTreeLayout(
                tree = tree,
                rootPersonId = rootPersonId,
                orientation = orientation,
            )
        }
    }

    val avatarBitmaps = rememberTreeAvatarBitmaps(treeLayout?.nodes.orEmpty())
    val myTreePersonId = if (isGuest) null else searchState.myTreePersonId

    fun handleSelectDisplayType(newType: TreeDisplayType) {
        displayType = newType
        if (newType == TreeDisplayType.LIST) {
            isFullScreen = false
        }
        coroutineScope.launch { treePrefs.saveDisplayType(newType) }
    }

    fun handleToggleOrientation() {
        val next = orientation.toggled()
        orientation = next
        coroutineScope.launch { treePrefs.saveOrientation(next) }
    }

    fun handleSelectViewMode(mode: TreeViewMode) {
        viewModel.onSelectViewMode(mode)
        coroutineScope.launch { treePrefs.saveViewMode(mode) }
    }

    fun handleSelectRange(range: TreeRangeOption) {
        viewModel.onSelectRange(range)
        coroutineScope.launch { treePrefs.saveViewMode(TreeViewMode.FULL) }
    }

    LaunchedEffect(treeLayout, pendingFocusMeId) {
        val pendingId = pendingFocusMeId ?: return@LaunchedEffect
        val layout = treeLayout ?: return@LaunchedEffect
        if (pendingId in layout.nodeById) {
            focusedNodeId = pendingId
            focusNonce++
            focusRequest = FocusRequest(nodeId = pendingId, nonce = focusNonce)
            pendingFocusMeId = null
        }
    }

    fun handleGoToMe() {
        val meId = myTreePersonId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val inCurrentTree = treeLayout?.nodeById?.containsKey(meId) == true
        if (inCurrentTree) {
            focusedNodeId = meId
            focusNonce++
            focusRequest = FocusRequest(nodeId = meId, nonce = focusNonce)
        } else {
            // Stay in full screen and reload the tree centered on the current user.
            pendingFocusMeId = meId
            onMakeRoot(meId)
        }
    }

    fun handleFocusRelative(relativeId: String) {
        selectedNode = null
        if (displayType != TreeDisplayType.TREE) {
            handleSelectDisplayType(TreeDisplayType.TREE)
        }
        focusedNodeId = relativeId
        focusNonce++
        focusRequest = FocusRequest(nodeId = relativeId, nonce = focusNonce)
    }

    fun runPdfExport() {
        val layout = treeLayout ?: return
        val tree = organizedTree ?: return
        if (layout.nodes.isEmpty() || exportProgressMessage != null) return
        val rootName = tree.nodesById[rootPersonId.trim()]?.displayName(currentLanguage)
            ?: layout.nodes.firstOrNull()?.node?.displayName(currentLanguage)
            ?: strings.treeScreenTitle
        val rangeLabel = if (uiState.viewMode == TreeViewMode.FULL) {
            uiState.selectedRange.label(strings)
        } else {
            uiState.viewMode.label(strings)
        }
        coroutineScope.launch {
            exportProgressMessage = strings.treeExportWorkingPdf
            exportErrorMessage = null
            runCatching {
                val pdfFile = exportTreePdfToCache(
                    context = context,
                    layout = layout,
                    rootName = rootName,
                    rangeLabel = rangeLabel,
                    language = currentLanguage,
                    meLabel = strings.treeBadgeMe,
                    myPersonId = myTreePersonId,
                    titleFormat = strings.treeExportPdfTitleFormat,
                    footerText = strings.treeExportPdfFooter,
                    avatarBitmaps = avatarBitmaps,
                )
                shareExportedFile(
                    context = context,
                    file = pdfFile,
                    mimeType = "application/pdf",
                    chooserTitle = strings.treeExportShareChooser,
                )
            }.onFailure { err ->
                exportErrorMessage = err.message?.takeIf { it.isNotBlank() } ?: strings.treeExportFailed
            }
            exportProgressMessage = null
        }
    }

    fun runCsvExport() {
        val tree = organizedTree ?: return
        if (tree.sections.isEmpty() || exportProgressMessage != null) return
        coroutineScope.launch {
            exportProgressMessage = strings.treeExportWorkingCsv
            exportErrorMessage = null
            runCatching {
                val csv = buildTreeCsvString(tree = tree, language = currentLanguage)
                val csvFile = exportCsvToCache(
                    context = context,
                    prefix = "family_tree",
                    csvContent = csv,
                )
                shareExportedFile(
                    context = context,
                    file = csvFile,
                    mimeType = "text/csv",
                    chooserTitle = strings.treeExportShareChooser,
                )
            }.onFailure { err ->
                exportErrorMessage = err.message?.takeIf { it.isNotBlank() } ?: strings.treeExportFailed
            }
            exportProgressMessage = null
        }
    }

    fun runWholeCommunityExport() {
        if (userRole?.isSuperAdmin != true || exportProgressMessage != null) return
        coroutineScope.launch {
            exportProgressMessage = String.format(
                Locale.getDefault(),
                strings.treeExportCommunityProgressFormat,
                0,
            )
            exportErrorMessage = null
            val result = viewModel.exportWholeCommunity { loadedCount ->
                exportProgressMessage = String.format(
                    Locale.getDefault(),
                    strings.treeExportCommunityProgressFormat,
                    loadedCount,
                )
            }
            result.fold(
                onSuccess = { rows ->
                    if (rows.isEmpty()) {
                        exportErrorMessage = strings.treeExportEmptyCommunity
                    } else {
                        runCatching {
                            val csv = buildCommunityCsvString(rows)
                            val csvFile = exportCsvToCache(
                                context = context,
                                prefix = "community_tree",
                                csvContent = csv,
                            )
                            shareExportedFile(
                                context = context,
                                file = csvFile,
                                mimeType = "text/csv",
                                chooserTitle = strings.treeExportShareChooser,
                            )
                        }.onFailure { err ->
                            exportErrorMessage = err.message?.takeIf { it.isNotBlank() } ?: strings.treeExportFailed
                        }
                    }
                },
                onFailure = { error ->
                    exportErrorMessage = formatCleanSupabaseError(error)
                },
            )
            exportProgressMessage = null
        }
    }

    val hasTreeData = organizedTree != null && organizedTree.sections.isNotEmpty()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_family_tree"),
        containerColor = colorScheme.background,
        contentWindowInsets = if (activeFullScreen) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!activeFullScreen) {
                TopAppBar(
                    title = {
                    Text(
                        text = strings.treeScreenTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("family_tree_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            enabled = exportProgressMessage == null,
                            modifier = Modifier.testTag("family_tree_export_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = strings.treeExportMenuCd,
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                            modifier = Modifier.testTag("family_tree_export_menu"),
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.treeExportPdf) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                                },
                                enabled = hasTreeData,
                                onClick = {
                                    showExportMenu = false
                                    runPdfExport()
                                },
                                modifier = Modifier.testTag("tree_export_pdf_item"),
                            )
                            DropdownMenuItem(
                                text = { Text(strings.treeExportCsv) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.TableChart, contentDescription = null)
                                },
                                enabled = hasTreeData,
                                onClick = {
                                    showExportMenu = false
                                    runCsvExport()
                                },
                                modifier = Modifier.testTag("tree_export_csv_item"),
                            )
                            if (userRole?.isSuperAdmin == true) {
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                DropdownMenuItem(
                                    text = { Text(strings.treeExportCommunity) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Download, contentDescription = null)
                                    },
                                    onClick = {
                                        showExportMenu = false
                                        runWholeCommunityExport()
                                    },
                                    modifier = Modifier.testTag("tree_export_community_item"),
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                    actionIconContentColor = colorScheme.primary,
                ),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (activeFullScreen) {
                        Modifier.testTag("family_tree_fullscreen_container")
                    } else {
                        Modifier
                            .padding(innerPadding)
                            .navigationBarsPadding()
                    },
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .then(
                        if (!activeFullScreen && displayType == TreeDisplayType.LIST) {
                            Modifier.widthIn(max = 760.dp)
                        } else {
                            Modifier
                        },
                    )
                    .fillMaxSize(),
            ) {
                if (!activeFullScreen) {
                    // Tree / List toggle + View mode dropdown + Range chips
                    TreeControlsHeader(
                        displayType = displayType,
                        selectedRange = uiState.selectedRange,
                        selectedViewMode = uiState.viewMode,
                        onSelectDisplayType = ::handleSelectDisplayType,
                        onSelectRange = ::handleSelectRange,
                        onSelectViewMode = ::handleSelectViewMode,
                    )

                    // Limit warning banner when 200 nodes reached
                    if (organizedTree?.isLimitReached == true) {
                        TreeLimitWarningBanner(
                            message = strings.treeLimitWarning,
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .testTag("family_tree_limit_warning"),
                        )
                    }
                }

                // Body states
                when {
                    uiState.isLoading || !prefsLoaded -> {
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
                                    text = strings.treeLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null -> {
                        TreeStatusView(
                            icon = Icons.Outlined.ErrorOutline,
                            title = strings.treeErrorTitle,
                            message = uiState.errorMessage.orEmpty(),
                            actionLabel = strings.directoryRetry,
                            onAction = viewModel::retryTree,
                            showCopyError = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    organizedTree == null || organizedTree.sections.isEmpty() -> {
                        TreeStatusView(
                            icon = Icons.Outlined.AccountTree,
                            title = strings.treeEmptyTitle,
                            message = strings.treeEmptyMessage,
                            actionLabel = strings.directoryRetry,
                            onAction = viewModel::retryTree,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    displayType == TreeDisplayType.TREE && treeLayout != null -> {
                        FamilyTreeCanvasView(
                            layout = treeLayout,
                            currentLanguage = currentLanguage,
                            myTreePersonId = myTreePersonId,
                            orientation = orientation,
                            isFullScreen = activeFullScreen,
                            focusedNodeId = focusedNodeId,
                            focusRequest = focusRequest,
                            avatarBitmaps = avatarBitmaps,
                            onToggleOrientation = ::handleToggleOrientation,
                            onToggleFullScreen = { isFullScreen = !isFullScreen },
                            onGoToMe = ::handleGoToMe,
                            onTapNode = { tapped -> selectedNode = tapped },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("family_tree_generation_list"),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            organizedTree.sections.forEach { section ->
                                item(key = "gen_header_${section.normalizedDepth}") {
                                    GenerationSectionHeader(
                                        title = section.title(strings),
                                        count = section.nodes.size,
                                        isCurrentGeneration = section.normalizedDepth == 0,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                    )
                                }

                                itemsIndexed(
                                    items = section.nodes,
                                    key = { index, node ->
                                        "gen_${section.normalizedDepth}_${node.id ?: index}"
                                    },
                                ) { _, node ->
                                    val nodeId = node.id?.trim()?.takeIf { it.isNotEmpty() }
                                    val isRoot = nodeId != null && nodeId == rootPersonId
                                    val isSpouse = nodeId != null && nodeId in organizedTree.spouseNodeIds
                                    val isMe = nodeId != null && nodeId == myTreePersonId

                                    TreePersonCard(
                                        node = node,
                                        currentLanguage = currentLanguage,
                                        isRoot = isRoot,
                                        isSpouse = isSpouse,
                                        isMe = isMe,
                                        onClick = { selectedNode = node },
                                        modifier = Modifier.testTag(
                                            if (isRoot) "tree_node_root" else "tree_node_${nodeId ?: "unknown"}",
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Person details bottom sheet (shared for both normal and in-screen full-screen modes)
    val activeSheetNode = selectedNode
    if (activeSheetNode != null && organizedTree != null) {
        TreePersonDetailSheetHost(
            node = activeSheetNode,
            organizedTree = organizedTree,
            rootPersonId = rootPersonId,
            myTreePersonId = myTreePersonId,
            currentLanguage = currentLanguage,
            onFocusRelative = ::handleFocusRelative,
            onOpenProfile = { id ->
                selectedNode = null
                isFullScreen = false
                onOpenPersonProfile(id)
            },
            onMakeRoot = { id ->
                selectedNode = null
                onMakeRoot(id)
            },
            onDismiss = { selectedNode = null },
        )
    }

    // Export progress dialog
    val progressMsg = exportProgressMessage
    if (progressMsg != null) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.testTag("tree_export_progress_dialog"),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 3.dp,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = progressMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        )
    }

    // Export error dialog (clean message and code only)
    val errMsg = exportErrorMessage
    if (errMsg != null) {
        AlertDialog(
            onDismissRequest = { exportErrorMessage = null },
            title = { Text(strings.treeExportFailed) },
            text = {
                CleanErrorBox(
                    message = errMsg,
                    modifier = Modifier.testTag("tree_export_error_box"),
                )
            },
            confirmButton = {
                TextButton(onClick = { exportErrorMessage = null }) {
                    Text(strings.accountDialogOk)
                }
            },
        )
    }
}

@Composable
private fun TreePersonDetailSheetHost(
    node: FamilyTreeNode,
    organizedTree: OrganizedFamilyTree,
    rootPersonId: String,
    myTreePersonId: String?,
    currentLanguage: AppLanguage,
    onFocusRelative: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onMakeRoot: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val nodeId = node.id?.trim()?.takeIf { it.isNotEmpty() }
    val isRoot = nodeId != null && nodeId == rootPersonId.trim()
    val isSpouse = nodeId != null && nodeId in organizedTree.spouseNodeIds
    val isMe = nodeId != null && nodeId == myTreePersonId?.trim()

    val parents = remember(nodeId, organizedTree) {
        if (nodeId == null) emptyList()
        else organizedTree.parentsOf[nodeId].orEmpty().mapNotNull { organizedTree.nodesById[it] }
    }
    val spouses = remember(nodeId, organizedTree) {
        if (nodeId == null) emptyList()
        else organizedTree.spousesOf[nodeId].orEmpty().mapNotNull { organizedTree.nodesById[it] }
    }
    val children = remember(nodeId, organizedTree) {
        if (nodeId == null) emptyList()
        else organizedTree.childrenOf[nodeId].orEmpty().mapNotNull { organizedTree.nodesById[it] }
    }

    TreePersonDetailSheet(
        node = node,
        currentLanguage = currentLanguage,
        isRoot = isRoot,
        isSpouse = isSpouse,
        isMe = isMe,
        parents = parents,
        spouses = spouses,
        children = children,
        onSelectRelative = onFocusRelative,
        onOpenProfile = {
            if (nodeId != null) onOpenProfile(nodeId)
        },
        onMakeRoot = {
            if (nodeId != null) onMakeRoot(nodeId)
        },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TreeControlsHeader(
    displayType: TreeDisplayType,
    selectedRange: TreeRangeOption,
    selectedViewMode: TreeViewMode,
    onSelectDisplayType: (TreeDisplayType) -> Unit,
    onSelectRange: (TreeRangeOption) -> Unit,
    onSelectViewMode: (TreeViewMode) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top row: Tree / List toggle + View Mode dropdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .weight(1f)
                    .testTag("tree_display_type_toggle"),
            ) {
                TreeDisplayType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = displayType == type,
                        onClick = { onSelectDisplayType(type) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TreeDisplayType.entries.size,
                        ),
                        icon = {
                            Icon(
                                imageVector = if (type == TreeDisplayType.TREE) {
                                    Icons.Outlined.AccountTree
                                } else {
                                    Icons.AutoMirrored.Outlined.FormatListBulleted
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("tree_toggle_${type.prefKey}"),
                    ) {
                        Text(
                            text = type.label(strings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            TreeViewModeDropdown(
                selectedMode = selectedViewMode,
                onSelectMode = onSelectViewMode,
            )
        }

        // Range selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("family_tree_range_chips"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TreeRangeOption.entries.forEach { option ->
                val isSelected = selectedViewMode == TreeViewMode.FULL && selectedRange == option
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectRange(option) },
                    label = {
                        Text(
                            text = option.label(strings),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.primaryContainer,
                        selectedLabelColor = colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("tree_range_chip_${option.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun TreeViewModeDropdown(
    selectedMode: TreeViewMode,
    onSelectMode: (TreeViewMode) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tree_view_mode_button"),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLow,
            contentColor = colorScheme.onSurface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = selectedMode.label(strings),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("tree_view_mode_menu"),
        ) {
            TreeViewMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                DropdownMenuItem(
                    text = {
                        Text(
                            text = mode.label(strings),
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
                        onSelectMode(mode)
                    },
                    modifier = Modifier.testTag("tree_view_mode_${mode.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun TreeLimitWarningBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.tertiaryContainer,
        contentColor = colorScheme.onTertiaryContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun GenerationSectionHeader(
    title: String,
    count: Int,
    isCurrentGeneration: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    if (isCurrentGeneration) colorScheme.primary else colorScheme.outline,
                ),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrentGeneration) colorScheme.primary else colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Surface(
            shape = CircleShape,
            color = if (isCurrentGeneration) {
                colorScheme.primaryContainer
            } else {
                colorScheme.surfaceContainerHigh
            },
            contentColor = if (isCurrentGeneration) {
                colorScheme.onPrimaryContainer
            } else {
                colorScheme.onSurfaceVariant
            },
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = colorScheme.outlineVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TreePersonCard(
    node: FamilyTreeNode,
    currentLanguage: AppLanguage,
    isRoot: Boolean,
    isSpouse: Boolean,
    isMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val displayName = node.displayName(currentLanguage)
    val years = node.yearsLabel

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = com.example.core.ui.AjmeriCardDefaults.colors(
            containerColor = if (isRoot) {
                colorScheme.primaryContainer
            } else {
                colorScheme.surfaceContainerLowest
            },
            contentColor = if (isRoot) {
                colorScheme.onPrimaryContainer
            } else {
                colorScheme.onSurface
            },
        ),
        border = BorderStroke(
            width = if (isRoot) 2.dp else 1.dp,
            color = if (isRoot) {
                colorScheme.primary
            } else {
                colorScheme.outlineVariant
            },
        ),
        elevation = com.example.core.ui.AjmeriCardDefaults.elevation(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TreeAvatar(
                photoUrl = node.safePhotoUrl,
                initial = node.avatarInitial(currentLanguage),
                contentDescription = displayName,
                size = 50.dp,
                isHighlighted = isRoot,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (years != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = years,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                if (isRoot || isSpouse || isMe) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isMe) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.tertiary,
                                contentColor = colorScheme.onTertiary,
                                modifier = Modifier.testTag("tree_badge_me"),
                            ) {
                                Text(
                                    text = strings.treeBadgeMe,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (isRoot) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                modifier = Modifier.testTag("tree_badge_root"),
                            ) {
                                Text(
                                    text = strings.treeBadgeRoot,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (isSpouse) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("tree_badge_spouse"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = strings.treeBadgeSpouse,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TreePersonDetailSheet(
    node: FamilyTreeNode,
    currentLanguage: AppLanguage,
    isRoot: Boolean,
    isSpouse: Boolean,
    isMe: Boolean,
    parents: List<FamilyTreeNode>,
    spouses: List<FamilyTreeNode>,
    children: List<FamilyTreeNode>,
    onSelectRelative: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onMakeRoot: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayName = node.displayName(currentLanguage)
    val years = node.yearsLabel
    val biography = node.cleanBiography
    val hasValidId = !node.id.isNullOrBlank()
    val hasAnyRelatives = parents.isNotEmpty() || spouses.isNotEmpty() || children.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentWindowInsets = { WindowInsets.navigationBars },
        modifier = Modifier.testTag("tree_person_bottom_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Person Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TreeAvatar(
                    photoUrl = node.safePhotoUrl,
                    initial = node.avatarInitial(currentLanguage),
                    contentDescription = displayName,
                    size = 64.dp,
                    isHighlighted = isRoot,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (years != null) {
                        Text(
                            text = years,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isRoot || isSpouse || isMe) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isMe) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.tertiary,
                                    contentColor = colorScheme.onTertiary,
                                ) {
                                    Text(
                                        text = strings.treeBadgeMe,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (isRoot) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary,
                                ) {
                                    Text(
                                        text = strings.treeBadgeRoot,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (isSpouse) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.secondaryContainer,
                                    contentColor = colorScheme.onSecondaryContainer,
                                ) {
                                    Text(
                                        text = strings.treeBadgeSpouse,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Biography (if present)
            if (biography != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.personBiography,
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = biography,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Relatives grouped as Parents, Spouse, Children (tap one to move focus on canvas)
            if (hasAnyRelatives) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.treeSheetTapRelativeHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )

                        if (parents.isNotEmpty()) {
                            RelativeChipGroup(
                                label = strings.personRelativesParents,
                                relatives = parents,
                                currentLanguage = currentLanguage,
                                onSelectRelative = onSelectRelative,
                            )
                        }
                        if (spouses.isNotEmpty()) {
                            RelativeChipGroup(
                                label = strings.personRelativesSpouse,
                                relatives = spouses,
                                currentLanguage = currentLanguage,
                                onSelectRelative = onSelectRelative,
                            )
                        }
                        if (children.isNotEmpty()) {
                            RelativeChipGroup(
                                label = strings.personRelativesChildren,
                                relatives = children,
                                currentLanguage = currentLanguage,
                                onSelectRelative = onSelectRelative,
                            )
                        }
                    }
                }
            }

            // Two required actions: View profile + Focus tree here
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenProfile,
                    enabled = hasValidId,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tree_sheet_open_profile_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.treeSheetViewProfile,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                FilledTonalButton(
                    onClick = onMakeRoot,
                    enabled = hasValidId,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tree_sheet_make_root_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountTree,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.treeSheetFocusHere,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelativeChipGroup(
    label: String,
    relatives: List<FamilyTreeNode>,
    currentLanguage: AppLanguage,
    onSelectRelative: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.primary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            relatives.forEach { rel ->
                val relId = rel.id?.trim()?.takeIf { it.isNotEmpty() }
                AssistChip(
                    onClick = { if (relId != null) onSelectRelative(relId) },
                    enabled = relId != null,
                    label = {
                        Text(
                            text = rel.displayName(currentLanguage),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag("tree_sheet_relative_${relId ?: "unknown"}"),
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
