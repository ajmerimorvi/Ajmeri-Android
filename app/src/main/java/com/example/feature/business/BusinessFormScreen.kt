package com.example.feature.business

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BusinessFormScreen(
    formViewModel: BusinessFormViewModel,
    onBackClick: () -> Unit,
    onSaved: (businessId: String, isCreated: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val form = uiState.form

    val listingTypes = remember { BusinessListingTypeOption.entries.filter { it != BusinessListingTypeOption.ALL } }
    val categories = remember { BusinessCategoryOption.entries.filter { it != BusinessCategoryOption.ALL } }
    val serviceModes = remember { BusinessServiceModeOption.entries.filter { it != BusinessServiceModeOption.ALL } }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_business_form"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) strings.businessFormEditTitle else strings.businessFormCreateTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("business_form_back_button"),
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
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Name GU & EN (both required)
                OutlinedTextField(
                    value = form.nameGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(nameGu = v) } },
                    label = { Text(strings.businessFieldNameGu) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_form_name_gu"),
                )
                OutlinedTextField(
                    value = form.nameEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(nameEn = v) } },
                    label = { Text(strings.businessFieldNameEn) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_form_name_en"),
                )

                // Listing Type
                Text(
                    text = strings.businessFilterListingTypeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listingTypes.forEach { typeOpt ->
                        FilterChip(
                            selected = form.listingType == typeOpt,
                            onClick = { formViewModel.updateForm { it.copy(listingType = typeOpt) } },
                            label = { Text(typeOpt.label(strings)) },
                        )
                    }
                }

                // Category (same 11 categories)
                Text(
                    text = strings.businessFilterCategoryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { catOpt ->
                        FilterChip(
                            selected = form.category == catOpt,
                            onClick = { formViewModel.updateForm { it.copy(category = catOpt) } },
                            label = { Text(catOpt.label(strings)) },
                        )
                    }
                }

                OutlinedTextField(
                    value = form.subCategory,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(subCategory = v) } },
                    label = { Text(strings.businessFieldSubCategory) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Descriptions
                OutlinedTextField(
                    value = form.descriptionGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(descriptionGu = v) } },
                    label = { Text(strings.businessFieldDescGu) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.descriptionEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(descriptionEn = v) } },
                    label = { Text(strings.businessFieldDescEn) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Contact: Phone, WhatsApp, Email, Website
                OutlinedTextField(
                    value = form.phone,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(phone = v) } },
                    label = { Text(strings.businessFieldPhone) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_form_phone"),
                )
                OutlinedTextField(
                    value = form.whatsapp,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(whatsapp = v) } },
                    label = { Text(strings.businessFieldWhatsapp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_form_whatsapp"),
                )
                OutlinedTextField(
                    value = form.email,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(email = v) } },
                    label = { Text(strings.businessFieldEmail) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.website,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(website = v) } },
                    label = { Text(strings.businessFieldWebsite) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Home-based toggle with privacy explanation
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.businessFieldHomeBased,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurface,
                            )
                            Switch(
                                checked = form.isHomeBased,
                                onCheckedChange = { checked ->
                                    formViewModel.updateForm { it.copy(isHomeBased = checked) }
                                },
                                modifier = Modifier.testTag("business_form_home_based_switch"),
                            )
                        }
                        if (form.isHomeBased) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = strings.businessHomeBasedNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Location: Address, Area, City, Pincode, Map URL
                OutlinedTextField(
                    value = form.addressGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(addressGu = v) } },
                    label = { Text(strings.businessFieldAddressGu) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.addressEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(addressEn = v) } },
                    label = { Text(strings.businessFieldAddressEn) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = form.areaGu,
                        onValueChange = { v -> formViewModel.updateForm { it.copy(areaGu = v) } },
                        label = { Text(strings.businessFieldAreaGu) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = form.areaEn,
                        onValueChange = { v -> formViewModel.updateForm { it.copy(areaEn = v) } },
                        label = { Text(strings.businessFieldAreaEn) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = form.cityGu,
                        onValueChange = { v -> formViewModel.updateForm { it.copy(cityGu = v) } },
                        label = { Text(strings.businessFieldCityGu) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = form.cityEn,
                        onValueChange = { v -> formViewModel.updateForm { it.copy(cityEn = v) } },
                        label = { Text(strings.businessFieldCityEn) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = form.pincode,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(pincode = v) } },
                    label = { Text(strings.businessFieldPincode) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.mapUrl,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(mapUrl = v) } },
                    label = { Text(strings.businessFieldMapUrl) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Working hours & Year established
                OutlinedTextField(
                    value = form.workingHours,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(workingHours = v) } },
                    label = { Text(strings.businessFieldWorkingHours) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.yearEstablished,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(yearEstablished = v) } },
                    label = { Text(strings.businessFieldYearEstablished) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Service Mode
                Text(
                    text = strings.businessFilterServiceModeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    serviceModes.forEach { modeOpt ->
                        FilterChip(
                            selected = form.serviceMode == modeOpt,
                            onClick = { formViewModel.updateForm { it.copy(serviceMode = modeOpt) } },
                            label = { Text(modeOpt.label(strings)) },
                        )
                    }
                }

                // Feature switches
                BusinessToggleRow(
                    label = strings.businessFieldOffersDelivery,
                    checked = form.offersDelivery,
                    onCheckedChange = { c -> formViewModel.updateForm { it.copy(offersDelivery = c) } },
                )
                BusinessToggleRow(
                    label = strings.businessFieldOffersOnline,
                    checked = form.offersOnline,
                    onCheckedChange = { c -> formViewModel.updateForm { it.copy(offersOnline = c) } },
                )
                BusinessToggleRow(
                    label = strings.businessFieldEmergency24x7,
                    checked = form.isEmergency24x7,
                    onCheckedChange = { c -> formViewModel.updateForm { it.copy(isEmergency24x7 = c) } },
                )

                // Logo URL & Photo URLs (text fields only, no upload)
                OutlinedTextField(
                    value = form.logoUrl,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(logoUrl = v) } },
                    label = { Text(strings.businessFieldLogoUrl) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = strings.businessFieldPhotoUrls,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                form.photoUrls.forEachIndexed { index, url ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { v -> formViewModel.updatePhotoUrl(index, v) },
                            label = { Text("${strings.businessFieldPhotoUrls} #${index + 1}") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { formViewModel.removePhotoUrl(index) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.directoryClearSearchCd,
                                tint = colorScheme.error,
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = formViewModel::addPhotoUrlSlot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("business_form_add_photo_url"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.businessAddPhotoUrlButton)
                }

                // Validation & Submit errors
                uiState.validationError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err.message(strings),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                uiState.submitError?.let { err ->
                    CleanErrorBox(message = err)
                }

                Button(
                    onClick = { formViewModel.submit(onSuccess = onSaved) },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("business_form_submit_button"),
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (uiState.isEditMode) {
                            strings.businessFormSaveButton
                        } else {
                            strings.businessFormSubmitButton
                        },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BusinessToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
            )
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
