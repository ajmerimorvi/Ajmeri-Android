package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.MoreStatusView
import com.example.feature.more.formatShortDate

@Composable
internal fun PersonPrivacyTabContent(
    uiState: AdminPersonDetailUiState,
    onRetry: () -> Unit,
    onVisibilityChange: (fieldKey: String, visibility: VisibilityOption) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    when {
        uiState.privacyLoading && uiState.privacyMap.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .testTag("person_privacy_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "privacy_header") {
                    Text(
                        text = strings.personPrivacyHeader,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )
                }

                if (uiState.privacyError != null) {
                    item(key = "privacy_error") {
                        CleanErrorBox(
                            message = uiState.privacyError,
                            onRetry = onRetry,
                            modifier = Modifier.testTag("person_privacy_error"),
                        )
                    }
                }

                items(PersonPrivacyField.entries, key = { it.fieldKey }) { field ->
                    val current = uiState.privacyMap[field.fieldKey] ?: VisibilityOption.MEMBERS
                    val isBusy = field.fieldKey in uiState.privacyUpdatingKeys
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("person_privacy_row_${field.fieldKey}"),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = field.label(strings),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                )
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colorScheme.primary,
                                    )
                                }
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val options = VisibilityOption.entries
                                options.forEachIndexed { index, opt ->
                                    SegmentedButton(
                                        selected = current == opt,
                                        onClick = { onVisibilityChange(field.fieldKey, opt) },
                                        enabled = !isBusy,
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                        modifier = Modifier.testTag("privacy_${field.fieldKey}_${opt.value}"),
                                    ) {
                                        Text(
                                            text = opt.label(strings),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonFamiliesTabContent(
    uiState: AdminPersonDetailUiState,
    repository: AdminPersonRepository,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onAddFamilyLink: (familyRecordId: String) -> Unit,
    onManageLink: (action: String, linkId: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showFamilyPicker by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<PersonFamilyLinkItem?>(null) }

    if (showFamilyPicker) {
        FamilyPickerDialog(
            repository = repository,
            currentLanguage = currentLanguage,
            onSelect = { family ->
                showFamilyPicker = false
                onAddFamilyLink(family.id)
            },
            onDismiss = { showFamilyPicker = false },
        )
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.personFamiliesDeleteTitle) },
            text = {
                Text(
                    "${strings.personFamiliesDeleteMessage}\n${pendingDelete.headNameFor(currentLanguage)}",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        onManageLink("delete", pendingDelete.id)
                    },
                    modifier = Modifier.testTag("family_link_delete_confirm"),
                ) {
                    Text(strings.personMobilesDeleteButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                onClick = { showFamilyPicker = true },
                enabled = !uiState.familiesActionBusy,
                modifier = Modifier.testTag("person_families_add_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(strings.personFamiliesAddButton)
            }
        }

        if (uiState.familiesError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                CleanErrorBox(
                    message = uiState.familiesError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("person_families_error"),
                )
            }
        }

        when {
            uiState.familiesLoading && uiState.familyLinks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.familyLinks.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.FamilyRestroom,
                    title = strings.personFamiliesEmptyTitle,
                    message = strings.personFamiliesEmptyMessage,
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
                    items(uiState.familyLinks, key = { it.id }) { link ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_family_link_${link.id}"),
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
                                    Text(
                                        text = link.headNameFor(currentLanguage),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (link.isPrimary == true) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = strings.personFamiliesPrimaryBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                val meta = listOfNotNull(
                                    link.familyCode?.takeIf { it.isNotBlank() },
                                    link.linkType?.takeIf { it.isNotBlank() },
                                    link.status?.takeIf { it.isNotBlank() },
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (!link.status.equals("approved", ignoreCase = true)) {
                                        FilledTonalButton(
                                            onClick = { onManageLink("approve", link.id) },
                                            enabled = !uiState.familiesActionBusy,
                                            modifier = Modifier.testTag("family_link_approve_${link.id}"),
                                        ) {
                                            Text(strings.correctionActionApprove)
                                        }
                                    }
                                    if (!link.status.equals("rejected", ignoreCase = true)) {
                                        OutlinedButton(
                                            onClick = { onManageLink("reject", link.id) },
                                            enabled = !uiState.familiesActionBusy,
                                            modifier = Modifier.testTag("family_link_reject_${link.id}"),
                                        ) {
                                            Text(strings.correctionActionReject)
                                        }
                                    }
                                    if (link.isPrimary != true) {
                                        OutlinedButton(
                                            onClick = { onManageLink("set_primary", link.id) },
                                            enabled = !uiState.familiesActionBusy,
                                            modifier = Modifier.testTag("family_link_primary_${link.id}"),
                                        ) {
                                            Text(strings.personFamiliesSetPrimary)
                                        }
                                    }
                                    TextButton(
                                        onClick = { deleteCandidate = link },
                                        enabled = !uiState.familiesActionBusy,
                                        modifier = Modifier.testTag("family_link_delete_${link.id}"),
                                    ) {
                                        Text(
                                            text = strings.personMobilesDeleteButton,
                                            color = colorScheme.error,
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

private data class AccountLinkActionDialogState(
    val action: String,
    val title: String,
    val message: String?,
    val profileId: String? = null,
    val linkId: String? = null,
    val confirmLabel: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonAccountTabContent(
    uiState: AdminPersonDetailUiState,
    repository: AdminPersonRepository,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onManageAccountLink: (
        action: String,
        profileId: String?,
        linkId: String?,
        note: String?,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showProfilePicker by remember { mutableStateOf(false) }
    var dialogState by remember { mutableStateOf<AccountLinkActionDialogState?>(null) }

    if (showProfilePicker) {
        ActiveProfilePickerDialog(
            repository = repository,
            onSelect = { profile ->
                showProfilePicker = false
                val display = profile.displayName?.takeIf { it.isNotBlank() }
                    ?: profile.loginIdentifier.orEmpty()
                dialogState = AccountLinkActionDialogState(
                    action = "create",
                    title = strings.personAccountLinkButton,
                    message = display,
                    profileId = profile.id,
                    linkId = null,
                    confirmLabel = strings.personAccountLinkButton,
                )
            },
            onDismiss = { showProfilePicker = false },
        )
    }

    val pendingDialog = dialogState
    if (pendingDialog != null) {
        var noteText by remember(pendingDialog) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dialogState = null },
            title = { Text(pendingDialog.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!pendingDialog.message.isNullOrBlank()) {
                        Text(
                            text = pendingDialog.message,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(strings.personAccountNoteLabel) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_link_dialog_note"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dialogState = null
                        onManageAccountLink(
                            pendingDialog.action,
                            pendingDialog.profileId,
                            pendingDialog.linkId,
                            noteText,
                        )
                    },
                    modifier = Modifier.testTag("account_link_dialog_confirm"),
                ) {
                    Text(pendingDialog.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogState = null }) {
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                onClick = { showProfilePicker = true },
                enabled = !uiState.accountsActionBusy,
                modifier = Modifier.testTag("person_account_link_button"),
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(strings.personAccountLinkButton)
            }
        }

        if (uiState.accountsError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                CleanErrorBox(
                    message = uiState.accountsError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("person_account_error"),
                )
            }
        }

        when {
            uiState.accountsLoading && uiState.accountLinks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.accountLinks.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.Link,
                    title = strings.personAccountEmptyTitle,
                    message = strings.personAccountEmptyMessage,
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
                    items(uiState.accountLinks, key = { it.id }) { link ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_account_card_${link.id}"),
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
                                    Text(
                                        text = link.displayName?.takeIf { it.isNotBlank() }
                                            ?: link.loginIdentifier?.takeIf { it.isNotBlank() }
                                            ?: link.profileId.orEmpty(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    link.status?.takeIf { it.isNotBlank() }?.let { status ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when (status.lowercase()) {
                                                "verified" -> colorScheme.primaryContainer
                                                "rejected" -> colorScheme.errorContainer
                                                else -> colorScheme.secondaryContainer
                                            },
                                        ) {
                                            Text(
                                                text = status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (status.lowercase()) {
                                                    "verified" -> colorScheme.onPrimaryContainer
                                                    "rejected" -> colorScheme.onErrorContainer
                                                    else -> colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                val meta = listOfNotNull(
                                    link.loginIdentifier?.takeIf { it.isNotBlank() },
                                    formatShortDate(link.createdAt, currentLanguage)?.takeIf { it.isNotBlank() },
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                link.note?.takeIf { it.isNotBlank() }?.let { note ->
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (!link.status.equals("verified", ignoreCase = true)) {
                                        FilledTonalButton(
                                            onClick = {
                                                dialogState = AccountLinkActionDialogState(
                                                    action = "verify",
                                                    title = strings.personAccountVerifyTitle,
                                                    message = strings.personAccountVerifyMessage,
                                                    linkId = link.id,
                                                    confirmLabel = strings.personAccountVerifyButton,
                                                )
                                            },
                                            enabled = !uiState.accountsActionBusy,
                                            modifier = Modifier.testTag("account_link_verify_${link.id}"),
                                        ) {
                                            Text(strings.personAccountVerifyButton)
                                        }
                                    }
                                    if (!link.status.equals("rejected", ignoreCase = true)) {
                                        OutlinedButton(
                                            onClick = {
                                                dialogState = AccountLinkActionDialogState(
                                                    action = "reject",
                                                    title = strings.personAccountRejectTitle,
                                                    message = null,
                                                    linkId = link.id,
                                                    confirmLabel = strings.correctionActionReject,
                                                )
                                            },
                                            enabled = !uiState.accountsActionBusy,
                                            modifier = Modifier.testTag("account_link_reject_${link.id}"),
                                        ) {
                                            Text(strings.correctionActionReject)
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            dialogState = AccountLinkActionDialogState(
                                                action = "delete",
                                                title = strings.personAccountDeleteTitle,
                                                message = strings.personAccountDeleteMessage,
                                                linkId = link.id,
                                                confirmLabel = strings.personMobilesDeleteButton,
                                            )
                                        },
                                        enabled = !uiState.accountsActionBusy,
                                        modifier = Modifier.testTag("account_link_delete_${link.id}"),
                                    ) {
                                        Text(
                                            text = strings.personMobilesDeleteButton,
                                            color = colorScheme.error,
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
