package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import com.example.feature.more.MoreStatusView
import com.example.feature.more.formatShortDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRelationshipsScreen(
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onDataMutated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminRelationshipsViewModel = viewModel(key = "admin_relationships_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    val tabs = RelationshipsTab.entries
    val selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_relationships"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.relationshipsTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("relationships_back"),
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = colorScheme.background,
                    modifier = Modifier.testTag("relationships_tabs"),
                ) {
                    tabs.forEach { tab ->
                        val title = when (tab) {
                            RelationshipsTab.REQUESTS -> strings.relationshipsTabRequests
                            RelationshipsTab.LIST -> strings.relationshipsTabList
                            RelationshipsTab.ADD_PROPOSE -> strings.relationshipsTabAddPropose
                        }
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("rel_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                when (uiState.selectedTab) {
                    RelationshipsTab.REQUESTS -> RelationshipRequestsTabContent(
                        uiState = uiState,
                        userRole = userRole,
                        currentLanguage = currentLanguage,
                        onScopeSelected = viewModel::onScopeSelected,
                        onRetry = viewModel::loadRequests,
                        onSubAdminReview = { id, recommend, note ->
                            viewModel.submitSubAdminRecommendation(id, recommend, note, onDataMutated)
                        },
                        onSuperAdminDecide = { id, approve, note ->
                            viewModel.submitSuperAdminDecision(id, approve, note, onDataMutated)
                        },
                    )

                    RelationshipsTab.LIST -> RelationshipsListTabContent(
                        uiState = uiState,
                        userRole = userRole,
                        currentLanguage = currentLanguage,
                        onSearchChanged = viewModel::onListSearchChanged,
                        onStatusSelected = viewModel::onListStatusFilterSelected,
                        onRetry = viewModel::loadRelationshipsFirstPage,
                        onLoadMore = viewModel::loadRelationshipsNextPage,
                        onOpenProposal = viewModel::openProposalFromExisting,
                        onResolvePending = { id, approve, note ->
                            viewModel.resolvePendingRelationship(id, approve, note, onDataMutated)
                        },
                    )

                    RelationshipsTab.ADD_PROPOSE -> AdminRelationshipProposalTab(
                        proposal = uiState.proposal,
                        userRole = userRole,
                        currentLanguage = currentLanguage,
                        personRepository = viewModel.personRepository,
                        relationshipRepository = viewModel.repository,
                        onUpdate = viewModel::updateProposal,
                        onSelectExisting = viewModel::onSelectExistingRelationship,
                        onValidate = { viewModel.validateProposal(strings) },
                        onSubmit = { viewModel.submitProposalOrCreate(userRole, strings, onDataMutated) },
                        onUseDuplicateForAction = viewModel::openProposalFromExisting,
                    )
                }
            }
        }
    }
}

private data class NoteActionDialogConfig(
    val title: String,
    val message: String?,
    val confirmLabel: String,
    val onConfirm: (note: String?) -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipRequestsTabContent(
    uiState: AdminRelationshipsUiState,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onScopeSelected: (RelationshipScope) -> Unit,
    onRetry: () -> Unit,
    onSubAdminReview: (requestId: String, recommend: Boolean, note: String?) -> Unit,
    onSuperAdminDecide: (requestId: String, approve: Boolean, note: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var dialogConfig by remember { mutableStateOf<NoteActionDialogConfig?>(null) }

    val pendingDialog = dialogConfig
    if (pendingDialog != null) {
        var noteText by remember(pendingDialog) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dialogConfig = null },
            title = { Text(pendingDialog.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!pendingDialog.message.isNullOrBlank()) {
                        Text(text = pendingDialog.message, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = {
                            Text(
                                if (userRole == UserRole.SUPER_ADMIN) {
                                    strings.correctionDecisionNoteLabel
                                } else {
                                    strings.correctionReviewNoteLabel
                                },
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rel_request_dialog_note"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val confirm = pendingDialog.onConfirm
                        dialogConfig = null
                        confirm(noteText)
                    },
                    modifier = Modifier.testTag("rel_request_dialog_confirm"),
                ) {
                    Text(pendingDialog.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogConfig = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("rel_requests_scope_toggle"),
        ) {
            val scopes = RelationshipScope.entries
            scopes.forEachIndexed { index, scope ->
                SegmentedButton(
                    selected = uiState.requestsScope == scope,
                    onClick = { onScopeSelected(scope) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = scopes.size),
                    modifier = Modifier.testTag("rel_scope_${scope.value}"),
                ) {
                    Text(scope.label(strings))
                }
            }
        }

        if (uiState.requestsError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                CleanErrorBox(
                    message = uiState.requestsError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("rel_requests_error"),
                )
            }
        }

        when {
            uiState.requestsLoading && uiState.requests.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.requests.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.Hub,
                    title = strings.relRequestsEmptyTitle,
                    message = strings.relRequestsEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.requests, key = { it.id }) { req ->
                        val relType = RelationshipTypeOption.fromRaw(req.relationshipType)
                        val action = RelationshipAction.fromRaw(req.action)
                        val isPendingScope = uiState.requestsScope == RelationshipScope.PENDING
                        val isFinalized = req.status.equals("approved", ignoreCase = true) ||
                            req.status.equals("rejected", ignoreCase = true)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rel_request_card_${req.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = action.shortLabel(strings),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = relType.label(strings),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    req.status?.takeIf { it.isNotBlank() }?.let { status ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                text = status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = req.pairDisplay(currentLanguage),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                )

                                val codes = listOfNotNull(req.personACode, req.personBCode)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ${relType.connectorSymbol} ")
                                if (codes.isNotBlank()) {
                                    Text(
                                        text = codes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                    )
                                }

                                val validDates = listOfNotNull(
                                    req.proposedValidFrom?.takeIf { it.isNotBlank() }?.take(10),
                                    req.proposedValidTo?.takeIf { it.isNotBlank() }?.take(10),
                                ).joinToString(" – ")
                                if (validDates.isNotBlank()) {
                                    Text(
                                        text = "${strings.relValidPeriodLabel}: $validDates",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                val requester = listOfNotNull(
                                    req.requesterName?.takeIf { it.isNotBlank() },
                                    req.requesterRole?.takeIf { it.isNotBlank() }?.let { "($it)" },
                                ).joinToString(" ")
                                if (requester.isNotBlank()) {
                                    Text(
                                        text = String.format(Locale.getDefault(), strings.relRequesterFormat, requester),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                formatShortDate(req.createdAt, currentLanguage)?.takeIf { it.isNotBlank() }?.let { ts ->
                                    Text(
                                        text = ts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                req.requesterNote?.takeIf { it.isNotBlank() }?.let { note ->
                                    NoteQuoteLine(label = strings.relRequesterNoteTitle, text = note)
                                }
                                req.subAdminNote?.takeIf { it.isNotBlank() }?.let { note ->
                                    NoteQuoteLine(label = strings.correctionSubAdminNoteTitle, text = note)
                                }
                                req.decisionNote?.takeIf { it.isNotBlank() }?.let { note ->
                                    NoteQuoteLine(label = strings.correctionDecisionNoteTitle, text = note)
                                }

                                if (isPendingScope && !isFinalized) {
                                    if (userRole == UserRole.SUB_ADMIN) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    dialogConfig = NoteActionDialogConfig(
                                                        title = strings.relReviewRecommendTitle,
                                                        message = req.pairDisplay(currentLanguage),
                                                        confirmLabel = strings.correctionActionRecommend,
                                                        onConfirm = { note -> onSubAdminReview(req.id, true, note) },
                                                    )
                                                },
                                                enabled = !uiState.requestActionBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("rel_req_recommend_${req.id}"),
                                            ) {
                                                Text(strings.correctionActionRecommend, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    dialogConfig = NoteActionDialogConfig(
                                                        title = strings.relReviewDoNotRecommendTitle,
                                                        message = req.pairDisplay(currentLanguage),
                                                        confirmLabel = strings.correctionActionDoNotRecommend,
                                                        onConfirm = { note -> onSubAdminReview(req.id, false, note) },
                                                    )
                                                },
                                                enabled = !uiState.requestActionBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("rel_req_not_recommend_${req.id}"),
                                            ) {
                                                Text(strings.correctionActionDoNotRecommend, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    } else if (userRole == UserRole.SUPER_ADMIN) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Button(
                                                onClick = {
                                                    dialogConfig = NoteActionDialogConfig(
                                                        title = strings.relDecideApproveTitle,
                                                        message = "${strings.relDecideApproveMessage}\n${req.pairDisplay(currentLanguage)}",
                                                        confirmLabel = strings.correctionActionApprove,
                                                        onConfirm = { note -> onSuperAdminDecide(req.id, true, note) },
                                                    )
                                                },
                                                enabled = !uiState.requestActionBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("rel_req_approve_${req.id}"),
                                            ) {
                                                Text(strings.correctionActionApprove, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    dialogConfig = NoteActionDialogConfig(
                                                        title = strings.relDecideRejectTitle,
                                                        message = "${strings.relDecideRejectMessage}\n${req.pairDisplay(currentLanguage)}",
                                                        confirmLabel = strings.correctionActionReject,
                                                        onConfirm = { note -> onSuperAdminDecide(req.id, false, note) },
                                                    )
                                                },
                                                enabled = !uiState.requestActionBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("rel_req_reject_${req.id}"),
                                            ) {
                                                Text(strings.correctionActionReject, maxLines = 1)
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
    }
}

@Composable
private fun NoteQuoteLine(label: String, text: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipsListTabContent(
    uiState: AdminRelationshipsUiState,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onSearchChanged: (String) -> Unit,
    onStatusSelected: (RelationshipStatusFilter) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenProposal: (RelationshipListItem, RelationshipAction) -> Unit,
    onResolvePending: (relationshipId: String, approve: Boolean, note: String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var resolveDialog by remember { mutableStateOf<NoteActionDialogConfig?>(null) }

    val pendingResolve = resolveDialog
    if (pendingResolve != null) {
        var noteText by remember(pendingResolve) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resolveDialog = null },
            title = { Text(pendingResolve.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!pendingResolve.message.isNullOrBlank()) {
                        Text(text = pendingResolve.message, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(strings.correctionDecisionNoteLabel) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rel_list_resolve_note"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cb = pendingResolve.onConfirm
                        resolveDialog = null
                        cb(noteText)
                    },
                    modifier = Modifier.testTag("rel_list_resolve_confirm"),
                ) {
                    Text(pendingResolve.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { resolveDialog = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        OutlinedTextField(
            value = uiState.listSearch,
            onValueChange = onSearchChanged,
            placeholder = {
                Text(
                    text = strings.relListSearchPlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.listSearch.isNotEmpty()) {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("rel_list_search"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RelationshipStatusFilter.entries.forEach { filter ->
                FilterChip(
                    selected = uiState.listStatusFilter == filter,
                    onClick = { onStatusSelected(filter) },
                    label = { Text(filter.label(strings)) },
                    modifier = Modifier.testTag("rel_list_status_${filter.name.lowercase()}"),
                )
            }
        }

        val total = uiState.listTotalCount
        if (uiState.listItems.isNotEmpty() && total != null) {
            Text(
                text = String.format(
                    Locale.getDefault(),
                    strings.relListShowingFormat,
                    uiState.listItems.size,
                    total,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("rel_list_showing_count"),
            )
        }

        if (uiState.listError != null && uiState.listItems.isEmpty()) {
            Box(modifier = Modifier.padding(20.dp)) {
                CleanErrorBox(
                    message = uiState.listError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("rel_list_error"),
                )
            }
            return
        }

        when {
            uiState.listLoadingInitial && uiState.listItems.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.listItems.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.Hub,
                    title = strings.relListEmptyTitle,
                    message = strings.relListEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (uiState.listError != null) {
                        item(key = "rel_list_inline_error") {
                            CleanErrorBox(message = uiState.listError, onRetry = onRetry)
                        }
                    }

                    items(uiState.listItems, key = { it.id }) { item ->
                        val relType = RelationshipTypeOption.fromRaw(item.relationshipType)
                        val isApproved = item.status.equals("approved", ignoreCase = true)
                        val isPending = item.status.equals("pending", ignoreCase = true)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rel_list_card_${item.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = relType.label(strings),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                    item.status?.takeIf { it.isNotBlank() }?.let { status ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isApproved) {
                                                colorScheme.primaryContainer
                                            } else {
                                                colorScheme.surfaceVariant
                                            },
                                        ) {
                                            Text(
                                                text = status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isApproved) {
                                                    colorScheme.onPrimaryContainer
                                                } else {
                                                    colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = item.pairDisplay(currentLanguage),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                )

                                val codes = listOfNotNull(item.personACode, item.personBCode)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ${relType.connectorSymbol} ")
                                if (codes.isNotBlank()) {
                                    Text(
                                        text = codes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                    )
                                }

                                val validDates = listOfNotNull(
                                    item.validFrom?.takeIf { it.isNotBlank() }?.take(10),
                                    item.validTo?.takeIf { it.isNotBlank() }?.take(10),
                                ).joinToString(" – ")
                                if (validDates.isNotBlank()) {
                                    Text(
                                        text = "${strings.relValidPeriodLabel}: $validDates",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (isApproved) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenProposal(item, RelationshipAction.CHANGE) },
                                            modifier = Modifier.testTag("rel_list_change_${item.id}"),
                                        ) {
                                            Text(strings.relListActionChange)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenProposal(item, RelationshipAction.END) },
                                            modifier = Modifier.testTag("rel_list_end_${item.id}"),
                                        ) {
                                            Text(strings.relListActionEnd)
                                        }
                                        TextButton(
                                            onClick = { onOpenProposal(item, RelationshipAction.REMOVE) },
                                            modifier = Modifier.testTag("rel_list_remove_${item.id}"),
                                        ) {
                                            Text(strings.relListActionRemove, color = colorScheme.error)
                                        }
                                    }
                                } else if (isPending && userRole == UserRole.SUPER_ADMIN) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                resolveDialog = NoteActionDialogConfig(
                                                    title = strings.relDecideApproveTitle,
                                                    message = item.pairDisplay(currentLanguage),
                                                    confirmLabel = strings.correctionActionApprove,
                                                    onConfirm = { note -> onResolvePending(item.id, true, note) },
                                                )
                                            },
                                            enabled = !uiState.listActionBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("rel_list_approve_${item.id}"),
                                        ) {
                                            Text(strings.correctionActionApprove)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                resolveDialog = NoteActionDialogConfig(
                                                    title = strings.relDecideRejectTitle,
                                                    message = item.pairDisplay(currentLanguage),
                                                    confirmLabel = strings.correctionActionReject,
                                                    onConfirm = { note -> onResolvePending(item.id, false, note) },
                                                )
                                            },
                                            enabled = !uiState.listActionBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("rel_list_reject_${item.id}"),
                                        ) {
                                            Text(strings.correctionActionReject)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.listHasMore) {
                        item(key = "rel_list_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (uiState.listLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = colorScheme.primary,
                                    )
                                } else {
                                    FilledTonalButton(
                                        onClick = onLoadMore,
                                        modifier = Modifier.testTag("rel_list_load_more"),
                                    ) {
                                        Text(strings.directoryLoadMore)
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
