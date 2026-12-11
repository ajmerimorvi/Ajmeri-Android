package com.example.feature.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun EventPublishConfirmDialog(
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.eventPublishConfirmTitle) },
        text = { Text(strings.eventPublishConfirmMessage) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                modifier = Modifier.testTag("event_publish_confirm_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(strings.eventManagePublish)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.businessReportCancel)
            }
        },
    )
}

@Composable
internal fun EventCancelDialog(
    isBusy: Boolean,
    onConfirm: (reason: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.eventCancelDialogTitle) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(strings.eventCancelReasonLabel) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_cancel_reason_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim().takeIf { it.isNotEmpty() }) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError,
                ),
                modifier = Modifier.testTag("event_cancel_confirm_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onError,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(strings.eventCancelConfirmButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.businessReportCancel)
            }
        },
    )
}

@Composable
internal fun EventRevisionsDialog(
    eventId: String,
    currentLanguage: AppLanguage,
    repository: EventsRepository,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var revisions by remember { mutableStateOf<List<EventRevisionItem>>(emptyList()) }
    var reloadNonce by remember { mutableStateOf(0) }

    LaunchedEffect(eventId, reloadNonce) {
        isLoading = true
        errorMessage = null
        repository.listEventRevisions(eventId).fold(
            onSuccess = { list ->
                revisions = list
                isLoading = false
            },
            onFailure = { err ->
                errorMessage = formatCleanSupabaseError(err)
                isLoading = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.eventHistoryTitle) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 380.dp),
            ) {
                when {
                    isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    errorMessage != null -> CleanErrorBox(
                        message = errorMessage.orEmpty(),
                        onRetry = { reloadNonce++ },
                    )
                    revisions.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.eventHistoryEmptyTitle,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = strings.eventHistoryEmptyMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = revisions,
                                key = { it.id ?: it.hashCode().toString() },
                            ) { rev ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        rev.changeType?.takeIf { it.isNotBlank() }?.let { type ->
                                            Text(
                                                text = type.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = rev.displaySummary(currentLanguage),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurface,
                                        )
                                        formatEventDateTime(rev.createdAt, currentLanguage)?.let { ts ->
                                            Text(
                                                text = ts,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.accountDialogOk)
            }
        },
    )
}

@Composable
internal fun EventCoOrganizersDialog(
    eventId: String,
    currentLanguage: AppLanguage,
    repository: EventsRepository,
    onChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var isActionBusy by remember { mutableStateOf(false) }
    var coOrganizers by remember { mutableStateOf<List<EventCoOrganizerItem>>(emptyList()) }
    var reloadNonce by remember { mutableStateOf(0) }

    var showAddCandidateDialog by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<EventCoOrganizerItem?>(null) }

    LaunchedEffect(eventId, reloadNonce) {
        isLoading = true
        errorMessage = null
        repository.listCoOrganizers(eventId).fold(
            onSuccess = { list ->
                coOrganizers = list
                isLoading = false
            },
            onFailure = { err ->
                errorMessage = formatCleanSupabaseError(err)
                isLoading = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.eventCoOrganizersTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showAddCandidateDialog = true },
                    enabled = !isActionBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("event_coorg_add_button"),
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.eventCoOrganizersAddButton)
                }

                actionError?.let { err ->
                    CleanErrorBox(message = err)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 300.dp),
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        errorMessage != null -> CleanErrorBox(
                            message = errorMessage.orEmpty(),
                            onRetry = { reloadNonce++ },
                        )
                        coOrganizers.isEmpty() -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(strings.eventCoOrganizersEmptyTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = strings.eventCoOrganizersEmptyMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(
                                    items = coOrganizers,
                                    key = { it.profileId ?: it.hashCode().toString() },
                                ) { coOrg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = coOrg.displayName?.takeIf { it.isNotBlank() } ?: "—",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val sub = listOfNotNull(
                                                    coOrg.memberCode?.takeIf { it.isNotBlank() },
                                                    formatEventDateTime(coOrg.addedAt, currentLanguage),
                                                ).joinToString(" • ")
                                                if (sub.isNotBlank()) {
                                                    Text(
                                                        text = sub,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { pendingRemove = coOrg },
                                                enabled = !isActionBusy,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = strings.eventCoOrganizersRemoveButton,
                                                    tint = colorScheme.error,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.accountDialogOk)
            }
        },
    )

    if (showAddCandidateDialog) {
        AddCoOrganizerCandidateDialog(
            eventId = eventId,
            repository = repository,
            onAddCandidate = { candidate ->
                val profileId = candidate.resolvedProfileId
                if (profileId.isBlank()) return@AddCoOrganizerCandidateDialog
                showAddCandidateDialog = false
                scope.launch {
                    isActionBusy = true
                    actionError = null
                    repository.addCoOrganizer(eventId, profileId).fold(
                        onSuccess = {
                            isActionBusy = false
                            reloadNonce++
                            onChanged()
                        },
                        onFailure = { err ->
                            isActionBusy = false
                            actionError = formatCleanSupabaseError(err)
                        },
                    )
                }
            },
            onDismiss = { showAddCandidateDialog = false },
        )
    }

    pendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(strings.eventCoOrganizersRemoveTitle) },
            text = { Text(strings.eventCoOrganizersRemoveMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        val profileId = target.profileId?.trim().orEmpty()
                        pendingRemove = null
                        if (profileId.isEmpty()) return@Button
                        scope.launch {
                            isActionBusy = true
                            actionError = null
                            repository.removeCoOrganizer(eventId, profileId).fold(
                                onSuccess = {
                                    isActionBusy = false
                                    reloadNonce++
                                    onChanged()
                                },
                                onFailure = { err ->
                                    isActionBusy = false
                                    actionError = formatCleanSupabaseError(err)
                                },
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                ) {
                    Text(strings.eventCoOrganizersRemoveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }
}

@Composable
private fun AddCoOrganizerCandidateDialog(
    eventId: String,
    repository: EventsRepository,
    onAddCandidate: (EventCoOrganizerCandidate) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var candidates by remember { mutableStateOf<List<EventCoOrganizerCandidate>>(emptyList()) }
    var reloadNonce by remember { mutableStateOf(0) }

    LaunchedEffect(eventId, query, reloadNonce) {
        delay(250L)
        isLoading = true
        errorMessage = null
        repository.searchCoOrganizerCandidates(eventId = eventId, query = query, limit = 20).fold(
            onSuccess = { list ->
                candidates = list
                isLoading = false
            },
            onFailure = { err ->
                candidates = emptyList()
                errorMessage = formatCleanSupabaseError(err)
                isLoading = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.eventCoOrganizersAddButton) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.eventCoOrganizersSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 280.dp),
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        errorMessage != null -> CleanErrorBox(
                            message = errorMessage.orEmpty(),
                            onRetry = { reloadNonce++ },
                        )
                        candidates.isEmpty() -> Text(
                            text = strings.personAccountPickerEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(
                                items = candidates,
                                key = { it.resolvedProfileId.ifBlank { it.hashCode().toString() } },
                            ) { candidate ->
                                Surface(
                                    onClick = { onAddCandidate(candidate) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = candidate.displayName?.takeIf { it.isNotBlank() } ?: "—",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        candidate.memberCode?.takeIf { it.isNotBlank() }?.let { code ->
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.businessReportCancel)
            }
        },
    )
}
