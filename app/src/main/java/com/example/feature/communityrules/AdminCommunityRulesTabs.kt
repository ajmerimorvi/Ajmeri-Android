package com.example.feature.communityrules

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RulesPermissionsTabContent(
    uiState: AdminCommunityRulesUiState,
    onSelectSubAdmin: (String) -> Unit,
    onUpdateDraft: ((CommunityRulePermissions) -> CommunityRulePermissions) -> Unit,
    onSave: () -> Unit,
    onRevoke: () -> Unit,
    onRetry: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }

    when {
        uiState.isLoadingSubAdmins -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }

        uiState.permissionsError != null && uiState.subAdmins.isEmpty() -> {
            Box(modifier = Modifier.padding(20.dp)) {
                CleanErrorBox(
                    title = strings.rulesAdminTabPermissions,
                    message = uiState.permissionsError,
                    onRetry = onRetry,
                )
            }
        }

        uiState.subAdmins.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.rulesPermNoSubAdmins,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        else -> {
            val selectedProfile = uiState.subAdmins.firstOrNull { it.id == uiState.selectedSubAdminId }
            val draft = uiState.draftPermissions

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("rules_permissions_tab"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "explanation_note") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.rulesPermExplanationNote,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                item(key = "sub_admin_picker") {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: selectedProfile?.loginIdentifier
                                ?: selectedProfile?.id.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.rulesPermSelectSubAdminLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("rules_perm_subadmin_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            uiState.subAdmins.forEach { profile ->
                                val profileId = profile.id?.takeIf { it.isNotBlank() } ?: return@forEach
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = profile.displayName?.takeIf { it.isNotBlank() }
                                                ?: profile.loginIdentifier
                                                ?: profileId,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        dropdownExpanded = false
                                        onSelectSubAdmin(profileId)
                                    },
                                )
                            }
                        }
                    }
                }

                if (uiState.isLoadingSelectedPermission) {
                    item(key = "loading_selected_perm") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = colorScheme.primary,
                            )
                        }
                    }
                } else {
                    item(key = "perm_switches_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                PermissionSwitchRow(
                                    label = strings.rulesPermAccess,
                                    checked = draft.access,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_access",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(access = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermAddSections,
                                    checked = draft.addSections,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_add_sections",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(addSections = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermEditSections,
                                    checked = draft.editSections,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_edit_sections",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(editSections = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermDeleteSections,
                                    checked = draft.deleteSections,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_delete_sections",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(deleteSections = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermAddClauses,
                                    checked = draft.addClauses,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_add_clauses",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(addClauses = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermEditClauses,
                                    checked = draft.editClauses,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_edit_clauses",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(editClauses = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermDeleteClauses,
                                    checked = draft.deleteClauses,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_delete_clauses",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(deleteClauses = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermReorder,
                                    checked = draft.reorder,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_reorder",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(reorder = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermPublish,
                                    checked = draft.publish,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_publish",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(publish = checked) } },
                                )
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                PermissionSwitchRow(
                                    label = strings.rulesPermViewHistory,
                                    checked = draft.viewHistory,
                                    enabled = !uiState.isBusy,
                                    testTag = "rules_perm_switch_view_history",
                                    onCheckedChange = { checked -> onUpdateDraft { it.copy(viewHistory = checked) } },
                                )
                            }
                        }
                    }

                    item(key = "perm_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Button(
                                onClick = onSave,
                                enabled = !uiState.isBusy && uiState.selectedSubAdminId != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("rules_perm_save_button"),
                            ) {
                                Text(strings.rulesPermSaveButton)
                            }
                            if (uiState.hasExistingPermissionRow) {
                                OutlinedButton(
                                    onClick = { showRevokeDialog = true },
                                    enabled = !uiState.isBusy,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("rules_perm_revoke_button"),
                                ) {
                                    Text(strings.rulesPermRevokeButton)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRevokeDialog) {
        AlertDialog(
            onDismissRequest = { showRevokeDialog = false },
            title = { Text(strings.rulesPermRevokeConfirmTitle) },
            text = { Text(strings.rulesPermRevokeConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showRevokeDialog = false
                        onRevoke()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("rules_perm_revoke_confirm"),
                ) {
                    Text(strings.rulesPermRevokeButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeDialog = false }) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun RulesHistoryTabContent(
    uiState: AdminCommunityRulesUiState,
    canRestoreRevision: Boolean,
    onRestoreRevision: (CommunityRuleRevision) -> Unit,
    onRetry: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var pendingRestore by remember { mutableStateOf<CommunityRuleRevision?>(null) }

    when {
        uiState.isLoadingHistory -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }

        uiState.historyError != null -> {
            Box(modifier = Modifier.padding(20.dp)) {
                CleanErrorBox(
                    title = strings.rulesAdminTabHistory,
                    message = uiState.historyError,
                    onRetry = onRetry,
                )
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("rules_history_tab"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "revisions_header") {
                    Text(
                        text = strings.rulesHistoryRevisionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )
                }

                if (uiState.revisions.isEmpty()) {
                    item(key = "revisions_empty") {
                        Text(
                            text = strings.rulesHistoryEmptyRevisions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(
                        items = uiState.revisions,
                        key = { "rev_${it.id}_${it.entityId}_${it.changedAt.orEmpty()}" },
                    ) { revision ->
                        val entityLabel = when (normalizeRuleEntityType(revision.entityType)) {
                            RULE_ENTITY_SECTION -> strings.rulesHistoryEntitySection
                            RULE_ENTITY_CLAUSE -> strings.rulesHistoryEntityClause
                            else -> revision.entityType
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLowest,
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colorScheme.primaryContainer,
                                        contentColor = colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = revision.action.ifBlank { "update" },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = entityLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                    )
                                }
                                revision.changedAt?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                revision.changedBy?.let {
                                    Text(
                                        text = String.format(Locale.getDefault(), strings.rulesHistoryChangedByFormat, it),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (canRestoreRevision && revision.canBeRestored) {
                                    OutlinedButton(
                                        onClick = { pendingRestore = revision },
                                        enabled = !uiState.isBusy,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("rules_restore_revision_${revision.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(strings.rulesHistoryRestoreRevisionAction)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "audit_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.rulesHistoryAuditLogsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )
                }

                if (uiState.auditLogs.isEmpty()) {
                    item(key = "audit_empty") {
                        Text(
                            text = strings.rulesHistoryEmptyAuditLogs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(
                        items = uiState.auditLogs,
                        key = { "audit_${it.id}_${it.action}_${it.createdAt.orEmpty()}" },
                    ) { log ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = log.action.ifBlank { "event" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                    )
                                    log.detailsSummary()?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurface,
                                        )
                                    }
                                    log.createdAt?.let {
                                        Text(
                                            text = it,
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

    val targetRevision = pendingRestore
    if (targetRevision != null) {
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(strings.rulesHistoryRestoreConfirmTitle) },
            text = { Text(strings.rulesHistoryRestoreConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestore = null
                        onRestoreRevision(targetRevision)
                    },
                    modifier = Modifier.testTag("rules_restore_revision_confirm"),
                ) {
                    Text(strings.rulesAdminRestoreAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}
