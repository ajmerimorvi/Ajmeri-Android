package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

private enum class ActivePersonPickerSlot {
    NONE,
    PERSON_A,
    PERSON_B,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminRelationshipProposalTab(
    proposal: RelationshipProposalFormState,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    personRepository: AdminPersonRepository,
    relationshipRepository: AdminRelationshipRepository,
    onUpdate: ((RelationshipProposalFormState) -> RelationshipProposalFormState) -> Unit,
    onSelectExisting: (RelationshipListItem) -> Unit,
    onValidate: () -> Boolean,
    onSubmit: () -> Unit,
    onUseDuplicateForAction: (RelationshipListItem, RelationshipAction) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var activePersonPicker by remember { mutableStateOf(ActivePersonPickerSlot.NONE) }
    var showExistingPicker by remember { mutableStateOf(false) }
    var showConfirmDirectCreate by remember { mutableStateOf(false) }

    val isImmediateSuperAdminCreate = userRole == UserRole.SUPER_ADMIN && proposal.action == RelationshipAction.ADD

    if (activePersonPicker != ActivePersonPickerSlot.NONE) {
        PersonPickerDialog(
            repository = personRepository,
            currentLanguage = currentLanguage,
            onSelect = { person ->
                val ref = PersonRef.fromManaged(person)
                val slot = activePersonPicker
                activePersonPicker = ActivePersonPickerSlot.NONE
                onUpdate {
                    if (slot == ActivePersonPickerSlot.PERSON_A) {
                        it.copy(personA = ref, duplicateMatches = emptyList())
                    } else {
                        it.copy(personB = ref, duplicateMatches = emptyList())
                    }
                }
            },
            onDismiss = { activePersonPicker = ActivePersonPickerSlot.NONE },
        )
    }

    if (showExistingPicker) {
        ExistingRelationshipPickerDialog(
            repository = relationshipRepository,
            currentLanguage = currentLanguage,
            onSelect = { rel ->
                showExistingPicker = false
                onSelectExisting(rel)
            },
            onDismiss = { showExistingPicker = false },
        )
    }

    if (showConfirmDirectCreate) {
        AlertDialog(
            onDismissRequest = { showConfirmDirectCreate = false },
            title = { Text(strings.relAddConfirmCreateTitle) },
            text = { Text(strings.relAddConfirmCreateMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDirectCreate = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("rel_direct_create_confirm"),
                ) {
                    Text(strings.relAddSubmitCreate)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDirectCreate = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .navigationBarsPadding()
            .testTag("rel_add_propose_tab"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!proposal.successBanner.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rel_proposal_success_banner"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = proposal.successBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Action selector
        Text(
            text = strings.relAddActionLabel,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RelationshipAction.entries.forEach { action ->
                FilterChip(
                    selected = proposal.action == action,
                    onClick = {
                        if (!proposal.isSubmitting) {
                            onUpdate {
                                it.copy(
                                    action = action,
                                    existingRelationship = if (action == RelationshipAction.ADD) null else it.existingRelationship,
                                    duplicateMatches = emptyList(),
                                )
                            }
                        }
                    },
                    enabled = !proposal.isSubmitting,
                    label = { Text(action.longLabel(strings)) },
                    modifier = Modifier.testTag("rel_action_chip_${action.value}"),
                )
            }
        }

        // Existing relationship selector (required for change, end, remove)
        if (proposal.action.requiresExistingRelationship) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.relAddExistingLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                    )
                    val existing = proposal.existingRelationship
                    if (existing != null) {
                        Text(
                            text = existing.pairDisplay(currentLanguage),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = RelationshipTypeOption.fromRaw(existing.relationshipType).label(strings),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                    }
                    OutlinedButton(
                        onClick = { showExistingPicker = true },
                        enabled = !proposal.isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rel_pick_existing_button"),
                    ) {
                        Text(strings.relAddSelectExistingButton)
                    }
                }
            }
        }

        // Relationship type selector
        Text(
            text = strings.relAddTypeLabel,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RelationshipTypeOption.entries.forEach { typeOpt ->
                FilterChip(
                    selected = proposal.relationshipType == typeOpt,
                    onClick = {
                        if (!proposal.isSubmitting) {
                            onUpdate { it.copy(relationshipType = typeOpt) }
                        }
                    },
                    enabled = !proposal.isSubmitting,
                    label = { Text(typeOpt.label(strings)) },
                    modifier = Modifier.testTag("rel_type_chip_${typeOpt.value}"),
                )
            }
        }
        if (proposal.relationshipType == RelationshipTypeOption.PARENT_CHILD) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.secondaryContainer.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.relTypeParentChildHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        // Person A picker
        PersonSelectionCard(
            label = if (proposal.relationshipType == RelationshipTypeOption.PARENT_CHILD) {
                strings.relAddPersonAParentLabel
            } else {
                strings.relAddPersonALabel
            },
            selected = proposal.personA,
            currentLanguage = currentLanguage,
            enabled = !proposal.isSubmitting,
            onPickClick = { activePersonPicker = ActivePersonPickerSlot.PERSON_A },
            testTag = "rel_pick_person_a",
        )

        // Person B picker
        PersonSelectionCard(
            label = if (proposal.relationshipType == RelationshipTypeOption.PARENT_CHILD) {
                strings.relAddPersonBChildLabel
            } else {
                strings.relAddPersonBLabel
            },
            selected = proposal.personB,
            currentLanguage = currentLanguage,
            enabled = !proposal.isSubmitting,
            onPickClick = { activePersonPicker = ActivePersonPickerSlot.PERSON_B },
            testTag = "rel_pick_person_b",
        )

        // Optional dates
        OptionalIsoDateField(
            label = strings.relAddValidFromLabel,
            value = proposal.validFrom,
            onValueSelected = { d -> onUpdate { it.copy(validFrom = d) } },
            enabled = !proposal.isSubmitting,
            testTag = "rel_field_valid_from",
        )
        OptionalIsoDateField(
            label = strings.relAddValidToLabel,
            value = proposal.validTo,
            onValueSelected = { d -> onUpdate { it.copy(validTo = d) } },
            enabled = !proposal.isSubmitting,
            testTag = "rel_field_valid_to",
        )

        // Proposal note (used for propose_relationship_phase4)
        if (!isImmediateSuperAdminCreate) {
            OutlinedTextField(
                value = proposal.note,
                onValueChange = { v -> onUpdate { it.copy(note = v) } },
                label = { Text(strings.relAddNoteLabel) },
                enabled = !proposal.isSubmitting,
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rel_field_note"),
            )
        }

        if (proposal.validationError != null) {
            Text(
                text = proposal.validationError,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.error,
                modifier = Modifier.testTag("rel_validation_error"),
            )
        }

        if (proposal.submitError != null) {
            CleanErrorBox(
                message = proposal.submitError,
                onRetry = null,
                modifier = Modifier.testTag("rel_submit_error"),
            )
        }

        // Duplicate relationship lookup results for the selected pair
        if (proposal.duplicateLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    text = strings.relDuplicateExistingTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        } else if (proposal.duplicateMatches.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rel_duplicate_matches_card"),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.relDuplicateExistingTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    proposal.duplicateMatches.forEach { dup ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surface,
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = dup.pairDisplay(currentLanguage),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSurface,
                                )
                                val meta = listOfNotNull(
                                    RelationshipTypeOption.fromRaw(dup.relationshipType).label(strings),
                                    dup.status?.takeIf { it.isNotBlank() },
                                ).joinToString(" • ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                                if (dup.status.equals("approved", ignoreCase = true)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onUseDuplicateForAction(dup, RelationshipAction.CHANGE) }) {
                                            Text(strings.relListActionChange)
                                        }
                                        TextButton(onClick = { onUseDuplicateForAction(dup, RelationshipAction.END) }) {
                                            Text(strings.relListActionEnd)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (proposal.duplicateLookupError != null) {
            CleanErrorBox(message = proposal.duplicateLookupError, onRetry = null)
        }

        Button(
            onClick = {
                if (onValidate()) {
                    if (isImmediateSuperAdminCreate) {
                        showConfirmDirectCreate = true
                    } else {
                        onSubmit()
                    }
                }
            },
            enabled = !proposal.isSubmitting,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("rel_submit_button"),
        ) {
            if (proposal.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.onPrimary,
                )
            } else {
                Text(
                    if (isImmediateSuperAdminCreate) {
                        strings.relAddSubmitCreate
                    } else {
                        strings.relAddSubmitProposal
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PersonSelectionCard(
    label: String,
    selected: PersonRef?,
    currentLanguage: AppLanguage,
    enabled: Boolean,
    onPickClick: () -> Unit,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            if (selected != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected.displayNameFor(currentLanguage),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface,
                        )
                        selected.personCode?.takeIf { it.isNotBlank() }?.let { code ->
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onPickClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            ) {
                Text(strings.relAddSelectPersonButton)
            }
        }
    }
}
