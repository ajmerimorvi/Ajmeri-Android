package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.isValidHttpsPhotoUrl
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CompactScrollableTabRow
import com.example.core.ui.CompactTabSpec
import com.example.core.ui.LoadMoreOnScroll
import com.example.core.ui.PaginationFooter
import com.example.feature.more.MoreStatusView
import com.example.feature.more.formatShortDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminArchiveBinScreen(
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onDirectoryMutated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminArchiveBinViewModel = viewModel(),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val tabs = remember(userRole) {
        if (userRole.isSuperAdmin) {
            listOf(
                ArchiveBinTab.ARCHIVED,
                ArchiveBinTab.RECYCLE_BIN,
                ArchiveBinTab.DELETED_PERSONS,
                ArchiveBinTab.ACCOUNTS,
            )
        } else {
            listOf(ArchiveBinTab.ARCHIVED, ArchiveBinTab.RECYCLE_BIN)
        }
    }

    var deleteForeverTarget by remember { mutableStateOf<RecycleBinFamilyItem?>(null) }
    var deleteConfirmInput by remember { mutableStateOf("") }
    var deletePersonTarget by remember { mutableStateOf<DeletedPerson?>(null) }
    var deletePersonConfirmInput by remember { mutableStateOf("") }
    var showArchiveAccountPicker by remember { mutableStateOf(false) }
    var archiveProfileTarget by remember { mutableStateOf<ManagedProfileRow?>(null) }
    var restoreAccountTarget by remember { mutableStateOf<ArchivedAccountItem?>(null) }
    var purgeAccountTarget by remember { mutableStateOf<ArchivedAccountItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    LaunchedEffect(userRole) {
        if (!userRole.isSuperAdmin &&
            (uiState.selectedTab == ArchiveBinTab.DELETED_PERSONS || uiState.selectedTab == ArchiveBinTab.ACCOUNTS)
        ) {
            viewModel.onTabSelected(ArchiveBinTab.ARCHIVED)
        }
    }

    if (deleteForeverTarget != null) {
        val target = deleteForeverTarget!!
        val canConfirm = deleteConfirmInput == "DELETE"
        AlertDialog(
            onDismissRequest = {
                deleteForeverTarget = null
                deleteConfirmInput = ""
            },
            title = { Text(strings.adminDeleteForeverTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.adminDeleteForeverMessage)
                    OutlinedTextField(
                        value = deleteConfirmInput,
                        onValueChange = { deleteConfirmInput = it },
                        placeholder = { Text(strings.adminDeleteForeverPlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_delete_forever_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.familyRecordId
                        deleteForeverTarget = null
                        deleteConfirmInput = ""
                        if (!id.isNullOrBlank()) {
                            viewModel.permanentlyDelete(id, onDirectoryMutated)
                        }
                    },
                    enabled = canConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("admin_delete_forever_confirm"),
                ) {
                    Text(strings.adminDeleteForeverButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteForeverTarget = null
                        deleteConfirmInput = ""
                    },
                    modifier = Modifier.testTag("admin_delete_forever_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (deletePersonTarget != null) {
        val target = deletePersonTarget!!
        val canConfirm = canConfirmPermanentDelete(deletePersonConfirmInput)
        AlertDialog(
            onDismissRequest = {
                deletePersonTarget = null
                deletePersonConfirmInput = ""
            },
            title = { Text(strings.adminDeleteForeverTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.deletedPersonDeleteForeverMessage)
                    OutlinedTextField(
                        value = deletePersonConfirmInput,
                        onValueChange = { deletePersonConfirmInput = it },
                        placeholder = { Text(strings.adminDeleteForeverPlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deleted_person_forever_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        deletePersonTarget = null
                        deletePersonConfirmInput = ""
                        if (!id.isNullOrBlank()) {
                            viewModel.permanentlyDeletePerson(
                                personId = id,
                                deletedBanner = strings.deletedPeoplePermDeletedBanner,
                                onMutated = onDirectoryMutated,
                            )
                        }
                    },
                    enabled = canConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("deleted_person_forever_confirm"),
                ) {
                    Text(strings.adminDeleteForeverButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deletePersonTarget = null
                        deletePersonConfirmInput = ""
                    },
                    modifier = Modifier.testTag("deleted_person_forever_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (showArchiveAccountPicker && userRole.isSuperAdmin) {
        ArchiveAccountPickerDialog(
            state = uiState.accounts,
            onDismiss = { showArchiveAccountPicker = false },
            onRetry = viewModel::loadArchivableProfiles,
            onSelectProfile = { profile ->
                showArchiveAccountPicker = false
                archiveProfileTarget = profile
            },
        )
    }

    archiveProfileTarget?.let { profile ->
        val isSubAdmin = profile.normalizedRole == "sub_admin"
        val label = profile.displayName?.takeIf { it.isNotBlank() } ?: profile.loginIdentifier.orEmpty()
        AccountLifecycleConfirmDialog(
            title = if (isSubAdmin) {
                strings.archiveAccountsConfirmRemoveSubAdminTitle
            } else {
                strings.archiveAccountsConfirmArchiveMemberTitle
            },
            message = buildString {
                if (label.isNotBlank()) {
                    append(label)
                    append("\n\n")
                }
                append(
                    if (isSubAdmin) {
                        strings.archiveAccountsConfirmRemoveSubAdminMessage
                    } else {
                        strings.archiveAccountsConfirmArchiveMemberMessage
                    },
                )
            },
            confirmLabel = if (isSubAdmin) {
                strings.archiveAccountsActionRemoveRole
            } else {
                strings.archiveAccountsActionArchive
            },
            isDestructive = false,
            confirmTestTag = "archive_account_confirm_archive",
            onConfirm = {
                val id = profile.id
                archiveProfileTarget = null
                if (!id.isNullOrBlank()) {
                    viewModel.archiveAccountOrRole(
                        profileId = id,
                        successBanner = strings.archiveAccountsArchivedBanner,
                        onMutated = onDirectoryMutated,
                    )
                }
            },
            onDismiss = { archiveProfileTarget = null },
        )
    }

    restoreAccountTarget?.let { target ->
        val isSubAdmin = target.kind.isSubAdminRole
        AccountLifecycleConfirmDialog(
            title = strings.archiveAccountsConfirmRestoreTitle,
            message = buildString {
                append(target.effectiveTitle)
                append("\n\n")
                append(
                    if (isSubAdmin) {
                        strings.archiveAccountsConfirmRestoreSubAdminMessage
                    } else {
                        strings.archiveAccountsConfirmRestoreMemberMessage
                    },
                )
            },
            confirmLabel = strings.archiveAccountsActionRestore,
            isDestructive = false,
            confirmTestTag = "archive_account_confirm_restore",
            onConfirm = {
                val archiveId = target.archiveId
                restoreAccountTarget = null
                if (!archiveId.isNullOrBlank()) {
                    viewModel.restoreArchivedAccount(
                        archiveId = archiveId,
                        successBanner = strings.archiveAccountsRestoredBanner,
                        onMutated = onDirectoryMutated,
                    )
                }
            },
            onDismiss = { restoreAccountTarget = null },
        )
    }

    purgeAccountTarget?.let { target ->
        val isSubAdmin = target.kind.isSubAdminRole
        AccountLifecycleConfirmDialog(
            title = strings.archiveAccountsConfirmPurgeTitle,
            message = buildString {
                append(target.effectiveTitle)
                append("\n\n")
                append(
                    if (isSubAdmin) {
                        strings.archiveAccountsConfirmPurgeSubAdminMessage
                    } else {
                        strings.archiveAccountsConfirmPurgeMemberMessage
                    },
                )
            },
            confirmLabel = strings.archiveAccountsActionPurge,
            isDestructive = true,
            confirmTestTag = "archive_account_confirm_purge",
            onConfirm = {
                val archiveId = target.archiveId
                purgeAccountTarget = null
                if (!archiveId.isNullOrBlank()) {
                    viewModel.purgeArchivedAccount(
                        archiveId = archiveId,
                        successBanner = strings.archiveAccountsPurgedBanner,
                        onMutated = onDirectoryMutated,
                    )
                }
            },
            onDismiss = { purgeAccountTarget = null },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_archive_bin"),
        containerColor = colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.archiveBinTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("archive_bin_back"),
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
                            title = when (tab) {
                                ArchiveBinTab.ARCHIVED -> strings.archiveTabArchived
                                ArchiveBinTab.RECYCLE_BIN -> strings.archiveTabRecycleBin
                                ArchiveBinTab.DELETED_PERSONS -> strings.archiveTabDeletedPeople
                                ArchiveBinTab.ACCOUNTS -> strings.archiveTabMemberAccounts
                            },
                            testTag = "archive_tab_${tab.name.lowercase()}",
                        )
                    },
                    selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0),
                    onSelectIndex = { index -> tabs.getOrNull(index)?.let(viewModel::onTabSelected) },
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
                ArchiveBinTab.ARCHIVED -> ArchivedListTab(
                    state = uiState.archived,
                    listState = viewModel.archivedListState,
                    currentLanguage = currentLanguage,
                    onRetry = viewModel::loadArchivedFirstPage,
                    onLoadMore = viewModel::loadMoreArchived,
                    onRestore = { id -> viewModel.restoreArchived(id, onDirectoryMutated) },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                ArchiveBinTab.RECYCLE_BIN -> RecycleBinListTab(
                    state = uiState.recycleBin,
                    listState = viewModel.binListState,
                    userRole = userRole,
                    currentLanguage = currentLanguage,
                    onRetry = viewModel::loadBinFirstPage,
                    onLoadMore = viewModel::loadMoreBin,
                    onRestore = { id -> viewModel.restoreFromBin(id, onDirectoryMutated) },
                    onRequestDeleteForever = { item ->
                        deleteConfirmInput = ""
                        deleteForeverTarget = item
                    },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                )

                ArchiveBinTab.DELETED_PERSONS -> {
                    if (userRole.isSuperAdmin) {
                        DeletedPeopleListTab(
                            state = uiState.deletedPersons,
                            listState = viewModel.deletedPersonsListState,
                            currentLanguage = currentLanguage,
                            onSearchChanged = viewModel::onDeletedPersonsSearchChanged,
                            onDismissBanner = viewModel::clearDeletedPersonsBanner,
                            onRetry = { viewModel.loadDeletedPersonsFirstPage() },
                            onLoadMore = viewModel::loadMoreDeletedPersons,
                            onRestore = { id ->
                                viewModel.restoreDeletedPerson(
                                    personId = id,
                                    restoredBanner = strings.deletedPeopleRestoredBanner,
                                    onMutated = onDirectoryMutated,
                                )
                            },
                            onRequestDeleteForever = { item ->
                                deletePersonConfirmInput = ""
                                deletePersonTarget = item
                            },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize(),
                        )
                    }
                }

                ArchiveBinTab.ACCOUNTS -> {
                    if (userRole.isSuperAdmin) {
                        MemberAccountsArchiveTab(
                            state = uiState.accounts,
                            listState = viewModel.accountsListState,
                            currentLanguage = currentLanguage,
                            onRetry = { viewModel.loadArchivedAccounts() },
                            onDismissBanner = viewModel::clearAccountsBanner,
                            onOpenArchivePicker = {
                                showArchiveAccountPicker = true
                                viewModel.loadArchivableProfiles()
                            },
                            onRequestArchive = { row -> archiveProfileTarget = row },
                            onRequestRestore = { item -> restoreAccountTarget = item },
                            onRequestPurge = { item -> purgeAccountTarget = item },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedListTab(
    state: ArchivedTabState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onRestore: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        if (state.actionError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                CleanErrorBox(message = state.actionError, onRetry = null)
            }
        }

        when {
            state.isLoadingInitial && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    CleanErrorBox(message = state.errorMessage, onRetry = onRetry)
                }
            }

            state.items.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.Archive,
                    title = strings.archiveEmptyTitle,
                    message = strings.archiveEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.fillMaxSize(),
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
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .testTag("archived_families_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> item.id ?: "archived_$index" },
                    ) { index, item ->
                        val isBusy = state.busyFamilyId != null && state.busyFamilyId == item.id
                        val updatedText = formatShortDate(item.updatedAt, currentLanguage)
                        val locationText = item.displayLocation(currentLanguage)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("archived_family_card_$index"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.displayHeadName(currentLanguage),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    item.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.primaryContainer,
                                            contentColor = colorScheme.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                if (locationText != null) {
                                    Text(
                                        text = locationText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (updatedText != null) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            strings.archiveUpdatedAtFormat,
                                            updatedText,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { item.id?.let(onRestore) },
                                    enabled = state.busyFamilyId == null && !item.id.isNullOrBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("archived_restore_button_$index"),
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(strings.adminRestoreButton)
                                }
                            }
                        }
                    }

                    if (state.isLoadingMore || state.errorMessage != null) {
                        item(key = "archived_pagination_footer") {
                            PaginationFooter(
                                isLoadingMore = state.isLoadingMore,
                                errorMessage = state.errorMessage,
                                onRetry = onLoadMore,
                                loadingTestTag = "archived_loading_footer",
                                errorTestTag = "archived_error_footer",
                                retryTestTag = "archived_retry_button",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecycleBinListTab(
    state: RecycleBinTabState,
    listState: LazyListState,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onRestore: (String) -> Unit,
    onRequestDeleteForever: (RecycleBinFamilyItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        if (state.actionError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                CleanErrorBox(message = state.actionError, onRetry = null)
            }
        }

        when {
            state.isLoadingInitial && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    CleanErrorBox(message = state.errorMessage, onRetry = onRetry)
                }
            }

            state.items.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.DeleteOutline,
                    title = strings.binEmptyTitle,
                    message = strings.binEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.fillMaxSize(),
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
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .testTag("recycle_bin_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> item.familyRecordId ?: "bin_$index" },
                    ) { index, item ->
                        val isBusy = state.busyFamilyId != null && state.busyFamilyId == item.familyRecordId
                        val deletedText = formatShortDate(item.deletedAt, currentLanguage)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycle_bin_card_$index"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.displayHeadName(currentLanguage),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    item.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.errorContainer,
                                            contentColor = colorScheme.onErrorContainer,
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                if (deletedText != null) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            strings.binDeletedAtFormat,
                                            deletedText,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { item.familyRecordId?.let(onRestore) },
                                        enabled = state.busyFamilyId == null && !item.familyRecordId.isNullOrBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("bin_restore_button_$index"),
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Restore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(strings.adminRestoreButton)
                                    }

                                    if (userRole.isSuperAdmin) {
                                        OutlinedButton(
                                            onClick = { onRequestDeleteForever(item) },
                                            enabled = state.busyFamilyId == null && !item.familyRecordId.isNullOrBlank(),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colorScheme.error),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("bin_delete_forever_button_$index"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteForever,
                                                contentDescription = null,
                                                tint = colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.adminDeleteForeverButton,
                                                color = colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.isLoadingMore || state.errorMessage != null) {
                        item(key = "bin_pagination_footer") {
                            PaginationFooter(
                                isLoadingMore = state.isLoadingMore,
                                errorMessage = state.errorMessage,
                                onRetry = onLoadMore,
                                loadingTestTag = "bin_loading_footer",
                                errorTestTag = "bin_error_footer",
                                retryTestTag = "bin_retry_button",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedPeopleListTab(
    state: DeletedPersonsTabState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    onSearchChanged: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onRestore: (String) -> Unit,
    onRequestDeleteForever: (DeletedPerson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Column(modifier = modifier) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChanged,
            placeholder = {
                Text(
                    text = strings.deletedPeopleSearchPlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChanged("") },
                        modifier = Modifier.testTag("deleted_people_clear_search"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("deleted_people_search"),
        )

        if (!state.bannerMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("deleted_people_banner"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = state.bannerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismissBanner,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.directoryClearSearchCd,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (state.actionError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                CleanErrorBox(message = state.actionError, onRetry = null)
            }
        }

        when {
            state.isLoadingInitial && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    CleanErrorBox(
                        message = state.errorMessage,
                        onRetry = onRetry,
                        modifier = Modifier.testTag("deleted_people_error"),
                    )
                }
            }

            state.items.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.DeleteOutline,
                    title = strings.deletedPeopleEmptyMessage,
                    message = strings.deletedPeopleEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.fillMaxSize(),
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
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .testTag("deleted_people_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> item.id?.takeIf(String::isNotBlank) ?: "deleted_person_$index" },
                    ) { index, item ->
                        val isBusy = state.busyPersonId != null && state.busyPersonId == item.id
                        val deletedText = formatShortDate(item.deletedAt, currentLanguage)
                        val displayName = item.fullNameFor(currentLanguage)
                        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                        val safePhotoUrl = item.photoUrl?.trim()?.takeIf { isValidHttpsPhotoUrl(it) }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deleted_person_card_$index"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                        color = colorScheme.primaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (safePhotoUrl != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(safePhotoUrl)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape),
                                                )
                                            } else {
                                                Text(
                                                    text = initial,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )

                                    item.personCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.errorContainer,
                                            contentColor = colorScheme.onErrorContainer,
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                if (deletedText != null) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            strings.binDeletedAtFormat,
                                            deletedText,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                item.deletionReason?.trim()?.takeIf { it.isNotEmpty() }?.let { reason ->
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            strings.deletedPeopleReasonFormat,
                                            reason,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { item.id?.let(onRestore) },
                                        enabled = state.busyPersonId == null && !item.id.isNullOrBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("deleted_person_restore_button_$index"),
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Restore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(strings.adminRestoreButton)
                                    }

                                    OutlinedButton(
                                        onClick = { onRequestDeleteForever(item) },
                                        enabled = state.busyPersonId == null && !item.id.isNullOrBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colorScheme.error),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("deleted_person_forever_button_$index"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteForever,
                                            contentDescription = null,
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.adminDeleteForeverButton,
                                            color = colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isLoadingMore || state.errorMessage != null) {
                        item(key = "deleted_people_pagination_footer") {
                            PaginationFooter(
                                isLoadingMore = state.isLoadingMore,
                                errorMessage = state.errorMessage,
                                onRetry = onLoadMore,
                                loadingTestTag = "deleted_people_loading_footer",
                                errorTestTag = "deleted_people_error_footer",
                                retryTestTag = "deleted_people_retry_button",
                            )
                        }
                    }
                }
            }
        }
    }
}
