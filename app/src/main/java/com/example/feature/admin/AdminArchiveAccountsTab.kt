package com.example.feature.admin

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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.MoreStatusView
import com.example.feature.more.formatShortDate
import java.util.Locale

@Composable
internal fun MemberAccountsArchiveTab(
    state: AccountsArchiveTabState,
    listState: LazyListState,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenArchivePicker: () -> Unit,
    onRequestArchive: (ManagedProfileRow) -> Unit,
    onRequestRestore: (ArchivedAccountItem) -> Unit,
    onRequestPurge: (ArchivedAccountItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onOpenArchivePicker,
                enabled = state.busyId == null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("archive_accounts_open_picker_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Archive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.archiveAccountsArchiveButton,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onRetry,
                enabled = !state.isLoading && state.busyId == null,
                modifier = Modifier.testTag("archive_accounts_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = strings.adminDashboardRefreshCd,
                    tint = colorScheme.primary,
                )
            }
        }

        if (state.bannerMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("archive_accounts_banner"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = state.bannerMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissBanner) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.accountDialogOk,
                            tint = colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (state.actionError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                CleanErrorBox(
                    message = localizeAdminEdgeError(state.actionError, strings),
                    onRetry = null,
                    modifier = Modifier.testTag("archive_accounts_action_error"),
                )
            }
        }

        when {
            state.isLoading && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    CleanErrorBox(
                        message = localizeAdminEdgeError(state.errorMessage, strings),
                        onRetry = onRetry,
                        modifier = Modifier.testTag("archive_accounts_load_error"),
                    )
                }
            }

            state.items.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.ManageAccounts,
                    title = strings.archiveAccountsEmptyTitle,
                    message = strings.archiveAccountsEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .testTag("archive_accounts_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item ->
                            item.archiveId ?: item.profileId ?: "archive_account_$index"
                        },
                    ) { index, item ->
                        val isBusy = state.busyId != null &&
                            (state.busyId == item.archiveId || state.busyId == item.profileId)
                        val archivedText = formatShortDate(item.archivedAt, currentLanguage)
                        val kindLabel = if (item.kind.isSubAdminRole) {
                            strings.archiveAccountsKindSubAdmin
                        } else {
                            strings.archiveAccountsKindMember
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("archive_account_card_$index"),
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = item.effectiveTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        item.effectiveSubtitle?.let { subtitle ->
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = if (item.kind.isSubAdminRole) {
                                            colorScheme.tertiaryContainer
                                        } else {
                                            colorScheme.primaryContainer
                                        },
                                    ) {
                                        Text(
                                            text = kindLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.kind.isSubAdminRole) {
                                                colorScheme.onTertiaryContainer
                                            } else {
                                                colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                val metaParts = buildList {
                                    if (archivedText != null) {
                                        add(
                                            String.format(
                                                Locale.getDefault(),
                                                strings.binDeletedAtFormat,
                                                archivedText,
                                            ),
                                        )
                                    }
                                    item.savedAssignmentsCount?.takeIf { it > 0 }?.let { count ->
                                        add(
                                            String.format(
                                                Locale.getDefault(),
                                                strings.archiveAccountsSavedAssignmentsFormat,
                                                count,
                                            ),
                                        )
                                    }
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = metaParts.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (item.canRestoreOrPurge) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onRequestRestore(item) },
                                            enabled = state.busyId == null,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("archive_account_restore_button_$index"),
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
                                            Text(strings.archiveAccountsActionRestore)
                                        }

                                        OutlinedButton(
                                            onClick = { onRequestPurge(item) },
                                            enabled = state.busyId == null,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colorScheme.error),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("archive_account_purge_button_$index"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteForever,
                                                contentDescription = null,
                                                tint = colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.archiveAccountsActionPurge,
                                                color = colorScheme.error,
                                            )
                                        }
                                    }
                                } else if (!item.profileId.isNullOrBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onRequestArchive(
                                                    ManagedProfileRow(
                                                        id = item.profileId,
                                                        displayName = item.displayName,
                                                        loginIdentifier = item.loginIdentifier,
                                                        memberCode = item.memberCode,
                                                        role = if (item.kind.isSubAdminRole) "sub_admin" else "member",
                                                        isActive = true,
                                                    ),
                                                )
                                            },
                                            enabled = state.busyId == null,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("archive_account_archive_button_$index"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Archive,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (item.kind.isSubAdminRole) {
                                                    strings.archiveAccountsActionRemoveRole
                                                } else {
                                                    strings.archiveAccountsActionArchive
                                                },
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
}

@Composable
internal fun ArchiveAccountPickerDialog(
    state: AccountsArchiveTabState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onSelectProfile: (ManagedProfileRow) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("archive_accounts_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.archiveAccountsPickerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = strings.archiveAccountsPickerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )

                when {
                    state.isLoadingArchivable -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    state.archivableError != null -> {
                        CleanErrorBox(
                            message = state.archivableError,
                            onRetry = onRetry,
                        )
                    }

                    state.archivableProfiles.isEmpty() -> {
                        Text(
                            text = strings.archiveAccountsPickerEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                items = state.archivableProfiles,
                                key = { index, row -> row.id ?: "pick_$index" },
                            ) { index, row ->
                                val isSubAdmin = row.normalizedRole == "sub_admin"
                                val isSelf = !row.id.isNullOrBlank() && row.id == state.currentUserId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("archive_picker_row_$index"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.displayName?.takeIf { it.isNotBlank() }
                                                    ?: row.loginIdentifier.orEmpty(),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (isSelf) {
                                                    strings.archiveAccountsSelfHint
                                                } else {
                                                    listOfNotNull(
                                                        if (isSubAdmin) strings.roleSubAdmin else strings.roleMember,
                                                        row.loginIdentifier?.takeIf { it.isNotBlank() },
                                                    ).joinToString(" • ")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        TextButton(
                                            onClick = { onSelectProfile(row) },
                                            enabled = !isSelf,
                                            modifier = Modifier.testTag("archive_picker_select_$index"),
                                        ) {
                                            Text(
                                                if (isSubAdmin) {
                                                    strings.archiveAccountsActionRemoveRole
                                                } else {
                                                    strings.archiveAccountsActionArchive
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.trustAidConfirmDialogCancel)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AccountLifecycleConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    confirmTestTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag(confirmTestTag),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.trustAidConfirmDialogCancel)
            }
        },
    )
}
