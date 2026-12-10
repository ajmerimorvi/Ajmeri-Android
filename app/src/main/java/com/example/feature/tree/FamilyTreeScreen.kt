package com.example.feature.tree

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage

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
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.treeState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var selectedNode by remember { mutableStateOf<FamilyTreeNode?>(null) }

    LaunchedEffect(rootPersonId) {
        viewModel.loadTree(rootPersonId)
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_family_tree"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.treeScreenTitle,
                        style = MaterialTheme.typography.titleLarge,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
            ) {
                // Range chips + View mode dropdown controls
                TreeControlsHeader(
                    selectedRange = uiState.selectedRange,
                    selectedViewMode = uiState.viewMode,
                    onSelectRange = viewModel::onSelectRange,
                    onSelectViewMode = viewModel::onSelectViewMode,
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

                // Body states
                when {
                    uiState.isLoading -> {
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

                                    TreePersonCard(
                                        node = node,
                                        currentLanguage = currentLanguage,
                                        isRoot = isRoot,
                                        isSpouse = isSpouse,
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

    // Person details bottom sheet
    val activeSheetNode = selectedNode
    if (activeSheetNode != null) {
        val nodeId = activeSheetNode.id?.trim()?.takeIf { it.isNotEmpty() }
        val isRoot = nodeId != null && nodeId == rootPersonId
        val isSpouse = nodeId != null && (organizedTree?.spouseNodeIds?.contains(nodeId) == true)

        TreePersonDetailSheet(
            node = activeSheetNode,
            currentLanguage = currentLanguage,
            isRoot = isRoot,
            isSpouse = isSpouse,
            onOpenProfile = {
                selectedNode = null
                if (nodeId != null) {
                    onOpenPersonProfile(nodeId)
                }
            },
            onMakeRoot = {
                selectedNode = null
                if (nodeId != null) {
                    onMakeRoot(nodeId)
                }
            },
            onDismiss = { selectedNode = null },
        )
    }
}

@Composable
private fun TreeControlsHeader(
    selectedRange: TreeRangeOption,
    selectedViewMode: TreeViewMode,
    onSelectRange: (TreeRangeOption) -> Unit,
    onSelectViewMode: (TreeViewMode) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // View mode dropdown row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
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
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "${strings.treeViewModeLabel}: ${selectedMode.label(strings)}",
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
        border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.35f)),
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
            color = colorScheme.outlineVariant.copy(alpha = 0.55f),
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
        colors = CardDefaults.cardColors(
            containerColor = if (isRoot) {
                colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                colorScheme.surfaceContainerLow
            },
        ),
        border = BorderStroke(
            width = if (isRoot) 2.dp else 1.dp,
            color = if (isRoot) {
                colorScheme.primary
            } else {
                colorScheme.outlineVariant.copy(alpha = 0.45f)
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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

                if (isRoot || isSpouse) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        modifier = Modifier.testTag("tree_person_bottom_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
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

                    if (isRoot || isSpouse) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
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
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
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

            // Two required actions: Open profile + Make this the root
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
                        text = strings.treeActionOpenProfile,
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
                        text = strings.treeActionMakeRoot,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
