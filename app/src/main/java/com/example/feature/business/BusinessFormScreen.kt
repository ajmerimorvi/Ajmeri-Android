package com.example.feature.business

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

private const val SUB_CATEGORY_OTHER_ID = "__other__"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BusinessFormScreen(
    formViewModel: BusinessFormViewModel,
    onBackClick: () -> Unit,
    onSaved: (businessId: String, isCreated: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
) {
    BackHandler(onBack = onBackClick)

    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val form = uiState.form

    val serviceModes = remember { BusinessServiceModeOption.entries.filter { it != BusinessServiceModeOption.ALL } }

    // Ensure taxonomy is loaded if not already present
    LaunchedEffect(uiState.taxonomy, uiState.isLoadingTaxonomy, uiState.taxonomyError) {
        if (uiState.taxonomy == null && !uiState.isLoadingTaxonomy && uiState.taxonomyError == null) {
            formViewModel.loadTaxonomy(forceRefresh = false)
        }
    }

    // Zero-permission Android Photo Pickers
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            formViewModel.uploadLogo(context = context, uri = uri, strings = strings)
        }
    }

    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            formViewModel.uploadPhotos(context = context, uris = listOf(uri), strings = strings)
        }
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_BUSINESS_PHOTOS),
    ) { uris ->
        if (uris.isNotEmpty()) {
            formViewModel.uploadPhotos(context = context, uris = uris, strings = strings)
        }
    }

    var categoryExpanded by remember { mutableStateOf(false) }
    var subCategoryExpanded by remember { mutableStateOf(false) }
    var workLocationExpanded by remember { mutableStateOf(false) }
    var isOtherSubCategory by remember { mutableStateOf(false) }

    val taxonomy = uiState.taxonomy
    val selectedCategory = remember(taxonomy, form.categoryId) {
        taxonomy?.categories?.firstOrNull { it.id == form.categoryId }
    }
    val subCategoryOptions = selectedCategory?.subcategories.orEmpty()

    // Sync "Other" subcategory toggle when existing form loads with a custom sub_category
    LaunchedEffect(selectedCategory?.id, form.subCategory, subCategoryOptions) {
        val trimmedSub = form.subCategory.trim()
        if (trimmedSub.isNotEmpty()) {
            val matchesKnown = subCategoryOptions.any { it.id == trimmedSub }
            if (!matchesKnown) {
                isOtherSubCategory = true
            }
        }
    }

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

                // Taxonomy-driven sections: Activities, Category, Sub-category, Work location
                when {
                    uiState.isLoadingTaxonomy && taxonomy == null -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary,
                                )
                                Text(
                                    text = strings.businessLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.taxonomyError != null && taxonomy == null -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CleanErrorBox(message = uiState.taxonomyError.orEmpty())
                                OutlinedButton(
                                    onClick = { formViewModel.loadTaxonomy(forceRefresh = true) },
                                    modifier = Modifier.testTag("business_form_taxonomy_retry"),
                                ) {
                                    Text(strings.directoryRetry)
                                }
                            }
                        }
                    }

                    taxonomy != null -> {
                        // Business Activities (select all that apply)
                        Text(
                            text = strings.businessFormActivitiesLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("business_form_activities_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val selectedActivities = form.cleanActivities
                            taxonomy.activities.forEach { activity ->
                                val isSelected = activity.id in selectedActivities
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(
                                            role = Role.Checkbox,
                                            onClick = { formViewModel.toggleActivity(activity.id) },
                                        )
                                        .testTag("business_activity_${activity.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        colorScheme.primaryContainer
                                    } else {
                                        colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Text(
                                            text = activity.displayLabel(currentLanguage),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (isSelected) {
                                                colorScheme.onPrimaryContainer
                                            } else {
                                                colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.validationError == BusinessFormValidationError.ACTIVITIES_REQUIRED) {
                            Text(
                                text = strings.businessErrActivitiesRequired,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                            )
                        }

                        // Category Dropdown (includes "<value> (existing)" if existing category not in taxonomy)
                        val existingCustomCategory = form.categoryId.trim().takeIf { id ->
                            id.isNotEmpty() && taxonomy.categories.none { it.id == id }
                        }
                        val selectedCategoryLabel = when {
                            selectedCategory != null -> selectedCategory.displayLabel(currentLanguage)
                            existingCustomCategory != null -> "$existingCustomCategory (${strings.businessFormExistingSuffix})"
                            else -> ""
                        }

                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = { categoryExpanded = !categoryExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = selectedCategoryLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.businessFilterCategoryLabel) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("business_form_category_dropdown"),
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false },
                            ) {
                                if (existingCustomCategory != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text("$existingCustomCategory (${strings.businessFormExistingSuffix})")
                                        },
                                        onClick = {
                                            formViewModel.selectCategory(existingCustomCategory)
                                            categoryExpanded = false
                                        },
                                    )
                                }
                                taxonomy.categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.displayLabel(currentLanguage)) },
                                        onClick = {
                                            isOtherSubCategory = false
                                            formViewModel.selectCategory(cat.id)
                                            categoryExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        // Sub-category Dropdown + "Other" option with custom text field
                        val matchedSub = subCategoryOptions.firstOrNull { it.id == form.subCategory.trim() }
                        val selectedSubLabel = when {
                            isOtherSubCategory -> strings.businessFormSubCategoryOther
                            matchedSub != null -> matchedSub.displayLabel(currentLanguage)
                            form.subCategory.isNotBlank() -> form.subCategory
                            else -> ""
                        }

                        ExposedDropdownMenuBox(
                            expanded = subCategoryExpanded,
                            onExpandedChange = { subCategoryExpanded = !subCategoryExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = selectedSubLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.businessFieldSubCategory) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = subCategoryExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("business_form_subcategory_dropdown"),
                            )
                            ExposedDropdownMenu(
                                expanded = subCategoryExpanded,
                                onDismissRequest = { subCategoryExpanded = false },
                            ) {
                                subCategoryOptions.forEach { sub ->
                                    DropdownMenuItem(
                                        text = { Text(sub.displayLabel(currentLanguage)) },
                                        onClick = {
                                            isOtherSubCategory = false
                                            formViewModel.updateForm { it.copy(subCategory = sub.id) }
                                            subCategoryExpanded = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.businessFormSubCategoryOther) },
                                    onClick = {
                                        isOtherSubCategory = true
                                        if (matchedSub != null || form.subCategory == SUB_CATEGORY_OTHER_ID) {
                                            formViewModel.updateForm { it.copy(subCategory = "") }
                                        }
                                        subCategoryExpanded = false
                                    },
                                )
                            }
                        }

                        if (isOtherSubCategory) {
                            OutlinedTextField(
                                value = form.subCategory,
                                onValueChange = { v -> formViewModel.updateForm { it.copy(subCategory = v) } },
                                label = { Text(strings.businessFormSubCategoryOtherHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("business_form_subcategory_other_input"),
                            )
                        }

                        // Work Location Dropdown (default "shop")
                        val selectedWorkLoc = taxonomy.workLocations.firstOrNull {
                            it.id == form.workLocation.trim()
                        }
                        val existingCustomWorkLoc = form.workLocation.trim().takeIf { id ->
                            id.isNotEmpty() && selectedWorkLoc == null
                        }
                        val workLocLabel = when {
                            selectedWorkLoc != null -> selectedWorkLoc.displayLabel(currentLanguage)
                            existingCustomWorkLoc != null -> "$existingCustomWorkLoc (${strings.businessFormExistingSuffix})"
                            else -> form.workLocation
                        }

                        ExposedDropdownMenuBox(
                            expanded = workLocationExpanded,
                            onExpandedChange = { workLocationExpanded = !workLocationExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = workLocLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.businessFormWorkLocationLabel) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = workLocationExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("business_form_work_location_dropdown"),
                            )
                            ExposedDropdownMenu(
                                expanded = workLocationExpanded,
                                onDismissRequest = { workLocationExpanded = false },
                            ) {
                                if (existingCustomWorkLoc != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text("$existingCustomWorkLoc (${strings.businessFormExistingSuffix})")
                                        },
                                        onClick = {
                                            formViewModel.selectWorkLocation(existingCustomWorkLoc)
                                            workLocationExpanded = false
                                        },
                                    )
                                }
                                taxonomy.workLocations.forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text(loc.displayLabel(currentLanguage)) },
                                        onClick = {
                                            formViewModel.selectWorkLocation(loc.id)
                                            workLocationExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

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
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                                color = colorScheme.secondaryContainer,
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

                // Logo upload block (ImageKit via zero-permission photo picker)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.businessFormLogoLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (form.logoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = form.logoUrl,
                                        contentDescription = strings.businessFormLogoLabel,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (uiState.isUploadingLogo) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Text(
                                            text = strings.photoUploading,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            logoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        enabled = !uiState.isUploadingAnyMedia && !uiState.isSubmitting,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("business_form_choose_logo"),
                                    ) {
                                        Text(strings.businessFormChooseLogo)
                                    }
                                    if (form.logoUrl.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = formViewModel::removeLogo,
                                            enabled = !uiState.isUploadingAnyMedia && !uiState.isSubmitting,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("business_form_remove_logo"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.businessFormRemoveMedia)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Photos upload block (max 5 photos via zero-permission photo picker)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.businessFormPhotosLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = "${form.photoUrls.size}/$MAX_BUSINESS_PHOTOS",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }

                        if (form.photoUrls.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                form.photoUrls.forEachIndexed { index, url ->
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .testTag("business_form_photo_thumb_$index"),
                                    ) {
                                        AsyncImage(
                                            model = url,
                                            contentDescription = "${strings.businessFormPhotosLabel} ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colorScheme.surfaceContainerHigh),
                                        )
                                        Surface(
                                            onClick = { formViewModel.removePhotoUrl(index) },
                                            enabled = !uiState.isUploadingAnyMedia && !uiState.isSubmitting,
                                            shape = CircleShape,
                                            color = colorScheme.errorContainer,
                                            contentColor = colorScheme.onErrorContainer,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(26.dp)
                                                .testTag("business_form_remove_photo_$index"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = strings.businessFormRemoveMedia,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.isUploadingPhotos) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Text(
                                    text = strings.photoUploading,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val remainingSlots = (MAX_BUSINESS_PHOTOS - form.photoUrls.size).coerceAtLeast(0)
                        OutlinedButton(
                            onClick = {
                                if (remainingSlots <= 0) {
                                    formViewModel.uploadPhotos(context, emptyList(), strings)
                                } else if (remainingSlots == 1) {
                                    singlePhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                } else {
                                    multiPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                            },
                            enabled = !uiState.isUploadingAnyMedia && !uiState.isSubmitting && remainingSlots > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("business_form_add_photos"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.businessFormAddPhotos)
                        }
                    }
                }

                uiState.mediaError?.let { mediaErr ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = mediaErr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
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
                    enabled = !uiState.isSubmitting && !uiState.isUploadingAnyMedia && taxonomy != null,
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
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
