package com.example.feature.communityrules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

private data class StatusChangeTarget(
    val id: String,
    val isSection: Boolean,
    val sectionId: String?,
    val targetStatus: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCommunityRulesScreen(
    userRole: UserRole,
    currentLanguage: AppLanguage,
    initialPermissions: CommunityRulePermissions?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val isSuperAdmin = userRole.isSuperAdmin
    val initialCaps = remember(isSuperAdmin, initialPermissions) {
        computeCommunityRuleCapabilities(isSuperAdmin, initialPermissions)
    }

    // Route guard: redirect back to dashboard if not Super Admin and no 'access' permission.
    if (!initialCaps.canAccess) {
        LaunchedEffect(Unit) { onBackClick() }
        return
    }

    val viewModel: AdminCommunityRulesViewModel = viewModel(
        key = "admin_community_rules_${userRole.dbValue}_${initialPermissions?.hashCode() ?: 0}",
        factory = remember(isSuperAdmin, initialCaps) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AdminCommunityRulesViewModel(
                        isSuperAdmin = isSuperAdmin,
                        initialCapabilities = initialCaps,
                    ) as T
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val caps by viewModel.capabilities.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.initialize()
    }

    var sectionDialogOpen by remember { mutableStateOf(false) }
    var editingSection by remember { mutableStateOf<CommunityRuleSection?>(null) }
    var clauseDialogOpen by remember { mutableStateOf(false) }
    var editingClause by remember { mutableStateOf<CommunityRuleClause?>(null) }
    var statusChangeTarget by remember { mutableStateOf<StatusChangeTarget?>(null) }

    val availableTabs = remember(caps.canManagePermissions, caps.canViewHistory) {
        buildList {
            add(RulesAdminTab.CONTENT)
            if (caps.canManagePermissions) add(RulesAdminTab.PERMISSIONS)
            if (caps.canViewHistory) add(RulesAdminTab.HISTORY)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_community_rules"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.rulesAdminTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("rules_admin_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            when (uiState.activeTab) {
                                RulesAdminTab.CONTENT -> viewModel.loadContent()
                                RulesAdminTab.PERMISSIONS -> viewModel.loadSubAdmins()
                                RulesAdminTab.HISTORY -> viewModel.loadHistory()
                            }
                        },
                        modifier = Modifier.testTag("rules_admin_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                    actionIconContentColor = colorScheme.primary,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                if (availableTabs.size > 1) {
                    val selectedIndex = availableTabs.indexOf(uiState.activeTab).coerceAtLeast(0)
                    TabRow(
                        selectedTabIndex = selectedIndex,
                        containerColor = colorScheme.background,
                    ) {
                        availableTabs.forEach { tab ->
                            val label = when (tab) {
                                RulesAdminTab.CONTENT -> strings.rulesAdminTabContent
                                RulesAdminTab.PERMISSIONS -> strings.rulesAdminTabPermissions
                                RulesAdminTab.HISTORY -> strings.rulesAdminTabHistory
                            }
                            Tab(
                                selected = tab == uiState.activeTab,
                                onClick = { viewModel.selectTab(tab) },
                                text = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("rules_admin_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                uiState.banner?.let { banner ->
                    val isError = banner is RulesBannerMessage.Error
                    val text = when (banner) {
                        is RulesBannerMessage.Success -> banner.text
                        is RulesBannerMessage.Error -> banner.text
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("rules_admin_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isError) colorScheme.errorContainer else colorScheme.primaryContainer,
                        contentColor = if (isError) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearBanner) {
                                Text(strings.commonClose)
                            }
                        }
                    }
                }

                when (uiState.activeTab) {
                    RulesAdminTab.CONTENT -> RulesContentTab(
                        uiState = uiState,
                        caps = caps,
                        currentLanguage = currentLanguage,
                        onChangeVisibility = { vis -> viewModel.updateVisibility(vis, strings) },
                        onSelectSection = viewModel::selectSection,
                        onAddSection = {
                            editingSection = null
                            sectionDialogOpen = true
                        },
                        onEditSection = { section ->
                            editingSection = section
                            sectionDialogOpen = true
                        },
                        onToggleSectionStatus = { section ->
                            statusChangeTarget = StatusChangeTarget(
                                id = section.id,
                                isSection = true,
                                sectionId = null,
                                targetStatus = if (section.isArchived) RULE_STATUS_PUBLISHED else RULE_STATUS_ARCHIVED,
                            )
                        },
                        onAddClause = {
                            editingClause = null
                            clauseDialogOpen = true
                        },
                        onEditClause = { clause ->
                            editingClause = clause
                            clauseDialogOpen = true
                        },
                        onToggleClauseStatus = { clause ->
                            statusChangeTarget = StatusChangeTarget(
                                id = clause.id,
                                isSection = false,
                                sectionId = clause.sectionId,
                                targetStatus = if (clause.isArchived) RULE_STATUS_PUBLISHED else RULE_STATUS_ARCHIVED,
                            )
                        },
                        onRetry = viewModel::loadContent,
                    )

                    RulesAdminTab.PERMISSIONS -> RulesPermissionsTabContent(
                        uiState = uiState,
                        onSelectSubAdmin = viewModel::selectSubAdmin,
                        onUpdateDraft = viewModel::updateDraftPermissions,
                        onSave = { viewModel.saveSelectedPermissions(strings) },
                        onRevoke = { viewModel.revokeSelectedPermissions(strings) },
                        onRetry = viewModel::loadSubAdmins,
                    )

                    RulesAdminTab.HISTORY -> RulesHistoryTabContent(
                        uiState = uiState,
                        canRestoreRevision = caps.canRestoreRevision,
                        onRestoreRevision = { rev -> viewModel.restoreRevision(rev, strings) },
                        onRetry = viewModel::loadHistory,
                    )
                }
            }
        }
    }

    if (sectionDialogOpen) {
        SectionEditorDialog(
            existing = editingSection,
            defaultSortOrder = defaultNextSortOrder(uiState.sections.size),
            isBusy = uiState.isBusy,
            onDismiss = { sectionDialogOpen = false },
            onSave = { titleGu, titleEn, sortOrder ->
                viewModel.saveSection(
                    editingId = editingSection?.id,
                    titleGu = titleGu,
                    titleEn = titleEn,
                    sortOrder = sortOrder,
                    strings = strings,
                    onDone = { sectionDialogOpen = false },
                )
            },
        )
    }

    if (clauseDialogOpen) {
        val activeSectionId = editingClause?.sectionId ?: uiState.selectedSectionId
        if (!activeSectionId.isNullOrBlank()) {
            ClauseEditorDialog(
                existing = editingClause,
                defaultSortOrder = defaultNextSortOrder(uiState.clauses.size),
                isBusy = uiState.isBusy,
                onDismiss = { clauseDialogOpen = false },
                onSave = { titleGu, titleEn, contentGu, contentEn, sortOrder ->
                    viewModel.saveClause(
                        editingId = editingClause?.id,
                        sectionId = activeSectionId,
                        titleGu = titleGu,
                        titleEn = titleEn,
                        contentGu = contentGu,
                        contentEn = contentEn,
                        sortOrder = sortOrder,
                        strings = strings,
                        onDone = { clauseDialogOpen = false },
                    )
                },
            )
        }
    }

    val confirmTarget = statusChangeTarget
    if (confirmTarget != null) {
        val isArchiving = confirmTarget.targetStatus == RULE_STATUS_ARCHIVED
        AlertDialog(
            onDismissRequest = { statusChangeTarget = null },
            title = {
                Text(if (isArchiving) strings.rulesAdminArchiveConfirmTitle else strings.rulesAdminRestoreConfirmTitle)
            },
            text = {
                Text(if (isArchiving) strings.rulesAdminArchiveConfirmMessage else strings.rulesAdminRestoreConfirmMessage)
            },
            confirmButton = {
                Button(
                    onClick = {
                        statusChangeTarget = null
                        if (confirmTarget.isSection) {
                            viewModel.setSectionStatus(confirmTarget.id, confirmTarget.targetStatus, strings)
                        } else if (!confirmTarget.sectionId.isNullOrBlank()) {
                            viewModel.setClauseStatus(
                                id = confirmTarget.id,
                                sectionId = confirmTarget.sectionId,
                                newStatus = confirmTarget.targetStatus,
                                strings = strings,
                            )
                        }
                    },
                    colors = if (isArchiving) {
                        ButtonDefaults.buttonColors(
                            containerColor = colorScheme.error,
                            contentColor = colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier.testTag("rules_status_change_confirm"),
                ) {
                    Text(if (isArchiving) strings.rulesAdminArchiveAction else strings.rulesAdminRestoreAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { statusChangeTarget = null }) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}

@Composable
private fun RulesContentTab(
    uiState: AdminCommunityRulesUiState,
    caps: CommunityRuleCapabilities,
    currentLanguage: AppLanguage,
    onChangeVisibility: (String) -> Unit,
    onSelectSection: (String) -> Unit,
    onAddSection: () -> Unit,
    onEditSection: (CommunityRuleSection) -> Unit,
    onToggleSectionStatus: (CommunityRuleSection) -> Unit,
    onAddClause: () -> Unit,
    onEditClause: (CommunityRuleClause) -> Unit,
    onToggleClauseStatus: (CommunityRuleClause) -> Unit,
    onRetry: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    when {
        uiState.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }

        uiState.contentError != null -> {
            Box(modifier = Modifier.padding(20.dp)) {
                CleanErrorBox(
                    title = strings.rulesAdminTitle,
                    message = uiState.contentError,
                    onRetry = onRetry,
                )
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("rules_content_tab"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (caps.canManageSettings) {
                    item(key = "visibility_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = strings.rulesAdminVisibilityLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = !uiState.visibility.equals(RULE_VISIBILITY_MEMBERS, ignoreCase = true),
                                        onClick = { onChangeVisibility(RULE_VISIBILITY_EVERYONE) },
                                        enabled = !uiState.isBusy,
                                        label = { Text(strings.rulesAdminVisibilityEveryone) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("rules_visibility_everyone"),
                                    )
                                    FilterChip(
                                        selected = uiState.visibility.equals(RULE_VISIBILITY_MEMBERS, ignoreCase = true),
                                        onClick = { onChangeVisibility(RULE_VISIBILITY_MEMBERS) },
                                        enabled = !uiState.isBusy,
                                        label = { Text(strings.rulesAdminVisibilityMembers) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("rules_visibility_members"),
                                    )
                                }
                            }
                        }
                    }
                } else if (!caps.canAddSection && !caps.canEditSection && !caps.canArchiveSection &&
                    !caps.canAddClause && !caps.canEditClause && !caps.canArchiveClause
                ) {
                    item(key = "read_only_note") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSecondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.rulesAdminReadOnlyNote,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                item(key = "sections_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.rulesAdminSectionsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onBackground,
                        )
                        if (caps.canAddSection) {
                            Button(
                                onClick = onAddSection,
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("rules_add_section_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(strings.rulesAdminAddSection)
                            }
                        }
                    }
                }

                if (uiState.sections.isEmpty()) {
                    item(key = "no_sections") {
                        Text(
                            text = strings.rulesAdminNoSections,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(items = uiState.sections, key = { "sec_${it.id}" }) { section ->
                        val selected = section.id == uiState.selectedSectionId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (section.isArchived) 0.62f else 1f)
                                .clickable(role = Role.Button) { onSelectSection(section.id) }
                                .testTag("rules_admin_section_${section.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) colorScheme.primaryContainer.copy(alpha = 0.45f) else colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = section.titleFor(currentLanguage)
                                            .ifBlank { section.titleEn.ifBlank { section.titleGu } },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(
                                            isArchived = section.isArchived,
                                            publishedLabel = strings.rulesAdminStatusPublished,
                                            archivedLabel = strings.rulesAdminStatusArchived,
                                        )
                                        Text(
                                            text = "#${section.sortOrder}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (caps.canEditSection) {
                                    IconButton(
                                        onClick = { onEditSection(section) },
                                        enabled = !uiState.isBusy,
                                        modifier = Modifier.testTag("rules_edit_section_${section.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = strings.rulesAdminEditSection,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (caps.canArchiveSection) {
                                    IconButton(
                                        onClick = { onToggleSectionStatus(section) },
                                        enabled = !uiState.isBusy,
                                        modifier = Modifier.testTag("rules_toggle_section_${section.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (section.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = if (section.isArchived) {
                                                strings.rulesAdminRestoreAction
                                            } else {
                                                strings.rulesAdminArchiveAction
                                            },
                                            tint = if (section.isArchived) colorScheme.primary else colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "clauses_header") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.rulesAdminClausesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onBackground,
                        )
                        if (caps.canAddClause && uiState.selectedSectionId != null) {
                            OutlinedButton(
                                onClick = onAddClause,
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("rules_add_clause_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(strings.rulesAdminAddClause)
                            }
                        }
                    }
                }

                when {
                    uiState.selectedSectionId == null -> {
                        item(key = "select_section_hint") {
                            Text(
                                text = strings.rulesAdminSelectSectionHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    uiState.isLoadingClauses -> {
                        item(key = "clauses_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = colorScheme.primary,
                                )
                            }
                        }
                    }

                    uiState.clauses.isEmpty() -> {
                        item(key = "no_clauses") {
                            Text(
                                text = strings.rulesAdminNoClauses,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        items(items = uiState.clauses, key = { "cl_${it.id}" }) { clause ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (clause.isArchived) 0.62f else 1f)
                                    .testTag("rules_admin_clause_${clause.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = clause.titleFor(currentLanguage)
                                                .ifBlank { clause.titleEn.ifBlank { clause.titleGu } },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (caps.canEditClause) {
                                            IconButton(
                                                onClick = { onEditClause(clause) },
                                                enabled = !uiState.isBusy,
                                                modifier = Modifier.testTag("rules_edit_clause_${clause.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = strings.rulesAdminEditClause,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        if (caps.canArchiveClause) {
                                            IconButton(
                                                onClick = { onToggleClauseStatus(clause) },
                                                enabled = !uiState.isBusy,
                                                modifier = Modifier.testTag("rules_toggle_clause_${clause.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (clause.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                                    contentDescription = if (clause.isArchived) {
                                                        strings.rulesAdminRestoreAction
                                                    } else {
                                                        strings.rulesAdminArchiveAction
                                                    },
                                                    tint = if (clause.isArchived) colorScheme.primary else colorScheme.error,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = clause.contentFor(currentLanguage)
                                            .ifBlank { clause.contentEn.ifBlank { clause.contentGu } },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurface,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusBadge(
                                            isArchived = clause.isArchived,
                                            publishedLabel = strings.rulesAdminStatusPublished,
                                            archivedLabel = strings.rulesAdminStatusArchived,
                                        )
                                        Text(
                                            text = "#${clause.sortOrder}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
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
}

@Composable
private fun StatusBadge(
    isArchived: Boolean,
    publishedLabel: String,
    archivedLabel: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (isArchived) colorScheme.errorContainer else colorScheme.secondaryContainer,
        contentColor = if (isArchived) colorScheme.onErrorContainer else colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = if (isArchived) archivedLabel else publishedLabel,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SectionEditorDialog(
    existing: CommunityRuleSection?,
    defaultSortOrder: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (titleGu: String, titleEn: String, sortOrder: Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    var titleGu by remember(existing) { mutableStateOf(existing?.titleGu.orEmpty()) }
    var titleEn by remember(existing) { mutableStateOf(existing?.titleEn.orEmpty()) }
    var sortOrderText by remember(existing, defaultSortOrder) {
        mutableStateOf((existing?.sortOrder ?: defaultSortOrder).toString())
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.rulesAdminAddSection else strings.rulesAdminEditSection) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = titleGu,
                    onValueChange = {
                        titleGu = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminTitleGuLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_section_title_gu"),
                )
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = {
                        titleEn = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminTitleEnLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_section_title_en"),
                )
                OutlinedTextField(
                    value = sortOrderText,
                    onValueChange = {
                        sortOrderText = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminSortOrderLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_section_sort_order"),
                )
                localError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sortVal = sortOrderText.trim().toIntOrNull()
                    when {
                        titleGu.isBlank() || titleEn.isBlank() -> {
                            localError = strings.rulesAdminValidationTitlesRequired
                        }
                        sortVal == null -> {
                            localError = strings.rulesAdminValidationSortOrderInvalid
                        }
                        else -> onSave(titleGu, titleEn, sortVal)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("rules_section_save_button"),
            ) {
                Text(strings.rulesAdminSaveButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.commonCancel)
            }
        },
    )
}

@Composable
private fun ClauseEditorDialog(
    existing: CommunityRuleClause?,
    defaultSortOrder: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (titleGu: String, titleEn: String, contentGu: String, contentEn: String, sortOrder: Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    var titleGu by remember(existing) { mutableStateOf(existing?.titleGu.orEmpty()) }
    var titleEn by remember(existing) { mutableStateOf(existing?.titleEn.orEmpty()) }
    var contentGu by remember(existing) { mutableStateOf(existing?.contentGu.orEmpty()) }
    var contentEn by remember(existing) { mutableStateOf(existing?.contentEn.orEmpty()) }
    var sortOrderText by remember(existing, defaultSortOrder) {
        mutableStateOf((existing?.sortOrder ?: defaultSortOrder).toString())
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.rulesAdminAddClause else strings.rulesAdminEditClause) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = titleGu,
                    onValueChange = {
                        titleGu = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminTitleGuLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_clause_title_gu"),
                )
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = {
                        titleEn = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminTitleEnLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_clause_title_en"),
                )
                OutlinedTextField(
                    value = contentGu,
                    onValueChange = {
                        contentGu = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminContentGuLabel) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_clause_content_gu"),
                )
                OutlinedTextField(
                    value = contentEn,
                    onValueChange = {
                        contentEn = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminContentEnLabel) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_clause_content_en"),
                )
                OutlinedTextField(
                    value = sortOrderText,
                    onValueChange = {
                        sortOrderText = it
                        localError = null
                    },
                    label = { Text(strings.rulesAdminSortOrderLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rules_clause_sort_order"),
                )
                localError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sortVal = sortOrderText.trim().toIntOrNull()
                    when {
                        titleGu.isBlank() || titleEn.isBlank() || contentGu.isBlank() || contentEn.isBlank() -> {
                            localError = strings.rulesAdminValidationClauseFieldsRequired
                        }
                        sortVal == null -> {
                            localError = strings.rulesAdminValidationSortOrderInvalid
                        }
                        else -> onSave(titleGu, titleEn, contentGu, contentEn, sortVal)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("rules_clause_save_button"),
            ) {
                Text(strings.rulesAdminSaveButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.commonCancel)
            }
        },
    )
}
