package com.example.feature.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryFilterSheet(
    initialSubCaste: String?,
    initialVillage: String?,
    initialArea: String?,
    initialOccupation: String?,
    subCasteOptions: List<String>,
    villageCityOptions: List<String>,
    isLoadingOptions: Boolean,
    optionsError: String?,
    onRetryOptions: () -> Unit,
    onApply: (subCaste: String?, village: String?, area: String?, occupation: String?) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedSubCaste by remember(initialSubCaste) { mutableStateOf(initialSubCaste) }
    var selectedVillage by remember(initialVillage) { mutableStateOf(initialVillage) }
    var areaInput by remember(initialArea) { mutableStateOf(initialArea.orEmpty()) }
    var occupationInput by remember(initialOccupation) { mutableStateOf(initialOccupation.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        modifier = Modifier.testTag("directory_filter_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.filterSheetTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("filter_sheet_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = strings.directoryClearSearchCd,
                    )
                }
            }

            if (isLoadingOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.primary,
                    )
                    Text(
                        text = strings.filterOptionsLoading,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (optionsError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = optionsError,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRetryOptions) {
                            Text(strings.directoryRetry)
                        }
                    }
                }
            }

            // Sub-caste dropdown
            FilterDropdownField(
                label = strings.filterSubCasteLabel,
                allLabel = strings.filterAllOption,
                selectedValue = selectedSubCaste,
                options = subCasteOptions,
                onOptionSelected = { selectedSubCaste = it },
                testTag = "filter_sub_caste_dropdown",
            )

            // Village/City dropdown
            FilterDropdownField(
                label = strings.filterVillageCityLabel,
                allLabel = strings.filterAllOption,
                selectedValue = selectedVillage,
                options = villageCityOptions,
                onOptionSelected = { selectedVillage = it },
                testTag = "filter_village_dropdown",
            )

            // Area text field
            OutlinedTextField(
                value = areaInput,
                onValueChange = { areaInput = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("filter_area_input"),
                label = { Text(strings.filterAreaLabel) },
                placeholder = { Text(strings.filterAreaPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            // Occupation text field
            OutlinedTextField(
                value = occupationInput,
                onValueChange = { occupationInput = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("filter_occupation_input"),
                label = { Text(strings.filterOccupationLabel) },
                placeholder = { Text(strings.filterOccupationPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        selectedSubCaste = null
                        selectedVillage = null
                        areaInput = ""
                        occupationInput = ""
                        onClear()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("filter_clear_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(strings.filterClear)
                }

                Button(
                    onClick = {
                        onApply(
                            selectedSubCaste,
                            selectedVillage,
                            areaInput.trim().takeIf { it.isNotEmpty() },
                            occupationInput.trim().takeIf { it.isNotEmpty() },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("filter_apply_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(strings.filterApply)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdownField(
    label: String,
    allLabel: String,
    selectedValue: String?,
    options: List<String>,
    onOptionSelected: (String?) -> Unit,
    testTag: String,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        OutlinedTextField(
            value = selectedValue ?: allLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(allLabel) },
                onClick = {
                    onOptionSelected(null)
                    expanded = false
                },
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
