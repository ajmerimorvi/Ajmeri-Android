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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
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
    val tabs = ArchiveBinTab.entries

    var deleteForeverTarget by remember { mutableStateOf<RecycleBinFamilyItem?>(null) }
    var deleteConfirmInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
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

                PrimaryTabRow(
                    selectedTabIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0),
                    containerColor = colorScheme.background,
                    contentColor = colorScheme.primary,
                ) {
                    tabs.forEach { tab ->
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.onTabSelected(tab) },
                            text = {
                                Text(
                                    text = when (tab) {
                                        ArchiveBinTab.ARCHIVED -> strings.archiveTabArchived
                                        ArchiveBinTab.RECYCLE_BIN -> strings.archiveTabRecycleBin
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            modifier = Modifier.testTag("archive_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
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
            }
        }
    }
}

@Composable
private fun ArchivedListTab(
    state: ArchivedTabState,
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
                LazyColumn(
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
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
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

                    if (state.errorMessage != null) {
                        item(key = "archived_load_more_error") {
                            CleanErrorBox(message = state.errorMessage, onRetry = onLoadMore)
                        }
                    }

                    if (state.hasMore) {
                        item(key = "archived_load_more") {
                            FilledTonalButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMore,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("archived_load_more_button"),
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(strings.directoryLoadMore)
                            }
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
                LazyColumn(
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
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                                            color = colorScheme.errorContainer.copy(alpha = 0.65f),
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
                                            border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.65f)),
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

                    if (state.errorMessage != null) {
                        item(key = "bin_load_more_error") {
                            CleanErrorBox(message = state.errorMessage, onRetry = onLoadMore)
                        }
                    }

                    if (state.hasMore) {
                        item(key = "bin_load_more") {
                            FilledTonalButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMore,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bin_load_more_button"),
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(strings.directoryLoadMore)
                            }
                        }
                    }
                }
            }
        }
    }
}
