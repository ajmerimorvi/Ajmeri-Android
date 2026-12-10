package com.example.feature.business

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BusinessFilterSheet(
    initialCategory: BusinessCategoryOption,
    initialListingType: BusinessListingTypeOption,
    initialServiceMode: BusinessServiceModeOption,
    initialArea: String?,
    initialCity: String?,
    initialPincode: String?,
    onApply: (
        category: BusinessCategoryOption,
        listingType: BusinessListingTypeOption,
        serviceMode: BusinessServiceModeOption,
        area: String?,
        city: String?,
        pincode: String?,
    ) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedListingType by remember(initialListingType) { mutableStateOf(initialListingType) }
    var selectedServiceMode by remember(initialServiceMode) { mutableStateOf(initialServiceMode) }
    var areaInput by remember(initialArea) { mutableStateOf(initialArea.orEmpty()) }
    var cityInput by remember(initialCity) { mutableStateOf(initialCity.orEmpty()) }
    var pincodeInput by remember(initialPincode) { mutableStateOf(initialPincode.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        modifier = Modifier.testTag("business_filter_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = strings.filterSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
            )

            // Category dropdown
            BusinessEnumDropdown(
                label = strings.businessFilterCategoryLabel,
                selectedLabel = selectedCategory.label(strings),
                options = BusinessCategoryOption.entries,
                optionLabel = { it.label(strings) },
                onOptionSelected = { selectedCategory = it },
                testTag = "business_filter_category_dropdown",
            )

            // Listing type dropdown
            BusinessEnumDropdown(
                label = strings.businessFilterListingTypeLabel,
                selectedLabel = selectedListingType.label(strings),
                options = BusinessListingTypeOption.entries,
                optionLabel = { it.label(strings) },
                onOptionSelected = { selectedListingType = it },
                testTag = "business_filter_type_dropdown",
            )

            // Service mode dropdown
            BusinessEnumDropdown(
                label = strings.businessFilterServiceModeLabel,
                selectedLabel = selectedServiceMode.label(strings),
                options = BusinessServiceModeOption.entries,
                optionLabel = { it.label(strings) },
                onOptionSelected = { selectedServiceMode = it },
                testTag = "business_filter_mode_dropdown",
            )

            // Area text field
            OutlinedTextField(
                value = areaInput,
                onValueChange = { areaInput = it },
                label = { Text(strings.filterAreaLabel) },
                placeholder = { Text(strings.filterAreaPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = colorScheme.surfaceContainerLow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_filter_area_input"),
            )

            // City text field
            OutlinedTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                label = { Text(strings.businessFilterCityLabel) },
                placeholder = { Text(strings.businessFilterCityPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = colorScheme.surfaceContainerLow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_filter_city_input"),
            )

            // Pincode text field
            OutlinedTextField(
                value = pincodeInput,
                onValueChange = { next ->
                    if (next.length <= 10) {
                        pincodeInput = next.filter { it.isDigit() }
                    }
                },
                label = { Text(strings.businessFilterPincodeLabel) },
                placeholder = { Text(strings.businessFilterPincodePlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = colorScheme.surfaceContainerLow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_filter_pincode_input"),
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Clear + Apply buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("business_filter_clear_button"),
                ) {
                    Text(strings.filterClear)
                }

                Button(
                    onClick = {
                        onApply(
                            selectedCategory,
                            selectedListingType,
                            selectedServiceMode,
                            areaInput.trim().takeIf { it.isNotEmpty() },
                            cityInput.trim().takeIf { it.isNotEmpty() },
                            pincodeInput.trim().takeIf { it.isNotEmpty() },
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("business_filter_apply_button"),
                ) {
                    Text(strings.filterApply)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> BusinessEnumDropdown(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colorScheme.surfaceContainerLow,
                unfocusedContainerColor = colorScheme.surfaceContainerLow,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
