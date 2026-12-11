package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import java.util.Locale

@Composable
internal fun AdminMobilesEditorSection(
    mobiles: List<EditableMobileRow>,
    enabled: Boolean,
    onAddMobile: () -> Unit,
    onRemoveMobile: (String) -> Unit,
    onMobileNumberChanged: (String, String) -> Unit,
    onMobileLabelChanged: (String, String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    AdminFormSectionCard(title = strings.adminFamilySectionMobiles) {
        mobiles.forEachIndexed { index, row ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                        IconButton(
                            onClick = { onRemoveMobile(row.localId) },
                            enabled = enabled,
                            modifier = Modifier.testTag("admin_mobile_remove_$index"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = row.mobileNumber,
                        onValueChange = { onMobileNumberChanged(row.localId, it) },
                        label = { Text(strings.adminFieldMobileNumber) },
                        singleLine = true,
                        enabled = enabled,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_mobile_number_$index"),
                    )

                    OutlinedTextField(
                        value = row.label,
                        onValueChange = { onMobileLabelChanged(row.localId, it) },
                        label = { Text(strings.adminFieldMobileLabel) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_mobile_label_$index"),
                    )
                }
            }
        }

        if (mobiles.size < ADMIN_MAX_MOBILES) {
            OutlinedButton(
                onClick = onAddMobile,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("admin_add_mobile_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.adminAddMobileButton)
            }
        }
    }
}

@Composable
internal fun AdminOccupationsEditorSection(
    occupations: List<EditableOccupationRow>,
    enabled: Boolean,
    onAddOccupation: () -> Unit,
    onRemoveOccupation: (String) -> Unit,
    onUpdateOccupation: (String, EditableOccupationRow.() -> EditableOccupationRow) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    AdminFormSectionCard(title = strings.adminFamilySectionOccupations) {
        occupations.forEachIndexed { index, row ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                        IconButton(
                            onClick = { onRemoveOccupation(row.localId) },
                            enabled = enabled,
                            modifier = Modifier.testTag("admin_occ_remove_$index"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                            )
                        }
                    }

                    OccupationTypeDropdown(
                        selected = row.occupationType,
                        enabled = enabled,
                        onSelected = { type ->
                            onUpdateOccupation(row.localId) { copy(occupationType = type) }
                        },
                        testTag = "admin_occ_type_$index",
                    )

                    OutlinedTextField(
                        value = row.titleGu,
                        onValueChange = { v -> onUpdateOccupation(row.localId) { copy(titleGu = v) } },
                        label = { Text(strings.adminFieldOccTitleGu) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = row.titleEn,
                        onValueChange = { v -> onUpdateOccupation(row.localId) { copy(titleEn = v) } },
                        label = { Text(strings.adminFieldOccTitleEn) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = row.organizationGu,
                        onValueChange = { v -> onUpdateOccupation(row.localId) { copy(organizationGu = v) } },
                        label = { Text(strings.adminFieldOccOrgGu) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = row.organizationEn,
                        onValueChange = { v -> onUpdateOccupation(row.localId) { copy(organizationEn = v) } },
                        label = { Text(strings.adminFieldOccOrgEn) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (occupations.size < ADMIN_MAX_OCCUPATIONS) {
            OutlinedButton(
                onClick = onAddOccupation,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("admin_add_occupation_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.adminAddOccupationButton)
            }
        }
    }
}

@Composable
private fun OccupationTypeDropdown(
    selected: OccupationTypeOption,
    enabled: Boolean,
    onSelected: (OccupationTypeOption) -> Unit,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = true }
                .testTag(testTag),
        ) {
            OutlinedTextField(
                value = selected.label(strings),
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text(strings.adminFieldOccupationType) },
                trailingIcon = {
                    Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = null)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = colorScheme.onSurface,
                    disabledBorderColor = colorScheme.outline,
                    disabledLabelColor = colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            OccupationTypeOption.entries.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label(strings),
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
                        onSelected(option)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminDuplicatesDialog(
    duplicates: List<FamilyDuplicateCandidate>,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onCreateAnyway: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("admin_duplicates_dialog"),
        title = { Text(strings.adminDuplicateTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.adminDuplicateSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )

                duplicates.forEachIndexed { index, candidate ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_duplicate_row_$index"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = candidate.displayHeadName(currentLanguage),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                candidate.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                                    Surface(
                                        shape = CircleShape,
                                        color = colorScheme.primaryContainer,
                                        contentColor = colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            if (candidate.cleanMatched.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = strings.adminDuplicateMatchedPrefix,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    )
                                    candidate.cleanMatched.forEach { token ->
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.secondaryContainer,
                                            contentColor = colorScheme.onSecondaryContainer,
                                        ) {
                                            Text(
                                                text = matchedFieldLabel(token, strings),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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
            Button(
                onClick = onCreateAnyway,
                modifier = Modifier.testTag("admin_duplicate_create_anyway"),
            ) {
                Text(strings.adminDuplicateCreateAnyway)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("admin_duplicate_cancel"),
            ) {
                Text(strings.trustAidConfirmDialogCancel)
            }
        },
    )
}

private fun matchedFieldLabel(raw: String, strings: AppStrings): String =
    when (raw.trim().lowercase(Locale.US)) {
        "name" -> strings.adminDuplicateMatchedName
        "mobile" -> strings.adminDuplicateMatchedMobile
        "village" -> strings.adminDuplicateMatchedVillage
        "area" -> strings.adminDuplicateMatchedArea
        else -> formatMetricKeyToReadableTitle(raw)
    }
