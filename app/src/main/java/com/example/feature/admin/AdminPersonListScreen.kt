package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.MoreStatusView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPersonListScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onAddPersonClick: () -> Unit,
    onPersonClick: (ManagedPerson) -> Unit,
    modifier: Modifier = Modifier,
    bannerMessage: String? = null,
    onDismissBanner: () -> Unit = {},
    viewModel: AdminPersonListViewModel = viewModel(key = "admin_person_list_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_person_list"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.personMgmtTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("person_list_back"),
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
                    navigationIconContentColor = colorScheme.onBackground,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddPersonClick,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                    )
                },
                text = { Text(strings.personMgmtAddButton) },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("person_list_add_fab"),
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = {
                        Text(
                            text = strings.personMgmtSearchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.onSearchQueryChanged("") },
                                modifier = Modifier.testTag("person_list_clear_search"),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("person_list_search"),
                )

                if (!bannerMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("person_list_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.primary,
                            )
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("person_list_banner_dismiss"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.directoryClearSearchCd,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                when {
                    uiState.isLoading && uiState.items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.errorMessage != null && uiState.items.isEmpty() -> {
                        Box(modifier = Modifier.padding(20.dp)) {
                            CleanErrorBox(
                                message = uiState.errorMessage!!,
                                onRetry = viewModel::loadPersons,
                                modifier = Modifier.testTag("person_list_error"),
                            )
                        }
                    }

                    uiState.items.isEmpty() -> {
                        MoreStatusView(
                            icon = Icons.Outlined.PeopleOutline,
                            title = strings.personMgmtEmptyTitle,
                            message = strings.personMgmtEmptyMessage,
                            actionLabel = null,
                            onAction = null,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("person_list_lazy"),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (uiState.errorMessage != null) {
                                item(key = "person_list_inline_error") {
                                    CleanErrorBox(
                                        message = uiState.errorMessage!!,
                                        onRetry = viewModel::loadPersons,
                                    )
                                }
                            }
                            items(uiState.items, key = { it.id }) { person ->
                                ManagedPersonCard(
                                    person = person,
                                    currentLanguage = currentLanguage,
                                    onClick = { onPersonClick(person) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagedPersonCard(
    person: ManagedPerson,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val displayName = person.fullNameFor(currentLanguage)
    val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("person_card_${person.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onPrimaryContainer,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    person.personCode?.takeIf { it.isNotBlank() }?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                    }
                    Text(
                        text = personGenderDisplay(person.gender, strings),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when (person.status?.lowercase()) {
                            "archived" -> colorScheme.surfaceVariant
                            "deceased" -> colorScheme.errorContainer
                            else -> colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = personStatusDisplay(person.status, strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = when (person.status?.lowercase()) {
                                "archived" -> colorScheme.onSurfaceVariant
                                "deceased" -> colorScheme.onErrorContainer
                                else -> colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddPersonScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onPersonCreated: (ManagedPerson) -> Unit,
    viewModelKey: String,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val viewModel: AdminAddPersonViewModel = viewModel(key = viewModelKey)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showFamilyPicker by remember { mutableStateOf(false) }

    if (showFamilyPicker) {
        FamilyPickerDialog(
            repository = viewModel.repository,
            currentLanguage = currentLanguage,
            onSelect = { family ->
                viewModel.onFamilySelected(family)
                showFamilyPicker = false
            },
            onDismiss = { showFamilyPicker = false },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_add_person"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.personMgmtAddTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("add_person_back"),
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
                    navigationIconContentColor = colorScheme.onBackground,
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Assigned family selector (required for Create)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.personAssignedFamilyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                        val selected = uiState.assignedFamily
                        if (selected != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FamilyRestroom,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selected.headNameFor(currentLanguage),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colorScheme.onSurface,
                                    )
                                    selected.familyCode?.takeIf { it.isNotBlank() }?.let { code ->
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
                            onClick = { showFamilyPicker = true },
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_person_pick_family"),
                        ) {
                            Text(strings.personSelectFamilyButton)
                        }
                    }
                }

                PersonFormFieldsSection(
                    form = uiState.form,
                    enabled = !uiState.isSubmitting,
                    onUpdate = viewModel::updateForm,
                )

                if (uiState.validationError != null) {
                    Text(
                        text = uiState.validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.error,
                        modifier = Modifier.testTag("add_person_validation_error"),
                    )
                }

                if (uiState.submitError != null) {
                    CleanErrorBox(
                        message = uiState.submitError!!,
                        onRetry = null,
                        modifier = Modifier.testTag("add_person_submit_error"),
                    )
                }

                Button(
                    onClick = { viewModel.submit(strings = strings, onCreated = onPersonCreated) },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_person_submit"),
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                    } else {
                        Text(strings.personCreateButton)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonFormFieldsSection(
    form: PersonFormData,
    enabled: Boolean,
    onUpdate: ((PersonFormData) -> PersonFormData) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = form.firstNameGu,
            onValueChange = { v -> onUpdate { it.copy(firstNameGu = v) } },
            label = { Text(strings.personFieldFirstNameGu) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("person_field_first_name_gu"),
        )
        OutlinedTextField(
            value = form.firstNameEn,
            onValueChange = { v -> onUpdate { it.copy(firstNameEn = v) } },
            label = { Text(strings.personFieldFirstNameEn) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("person_field_first_name_en"),
        )
        OutlinedTextField(
            value = form.middleNameGu,
            onValueChange = { v -> onUpdate { it.copy(middleNameGu = v) } },
            label = { Text(strings.personFieldMiddleNameGu) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.middleNameEn,
            onValueChange = { v -> onUpdate { it.copy(middleNameEn = v) } },
            label = { Text(strings.personFieldMiddleNameEn) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.lastNameGu,
            onValueChange = { v -> onUpdate { it.copy(lastNameGu = v) } },
            label = { Text(strings.personFieldLastNameGu) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.lastNameEn,
            onValueChange = { v -> onUpdate { it.copy(lastNameEn = v) } },
            label = { Text(strings.personFieldLastNameEn) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        // Gender selector + mandatory guidance note
        Text(
            text = strings.personFieldGender,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = strings.personGenderNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSecondaryContainer,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PersonGenderOption.entries.forEach { option ->
                FilterChip(
                    selected = form.gender == option,
                    onClick = { if (enabled) onUpdate { it.copy(gender = option) } },
                    enabled = enabled,
                    label = { Text(option.label(strings)) },
                    modifier = Modifier.testTag("person_gender_${option.value}"),
                )
            }
        }

        // Dates & Deceased switch
        OptionalIsoDateField(
            label = strings.personFieldDob,
            value = form.dateOfBirth,
            onValueSelected = { d -> onUpdate { it.copy(dateOfBirth = d) } },
            enabled = enabled,
            testTag = "person_field_dob",
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.personFieldIsDeceased,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                )
                Switch(
                    checked = form.isDeceased,
                    onCheckedChange = { checked ->
                        onUpdate {
                            it.copy(
                                isDeceased = checked,
                                status = if (checked && it.status == PersonStatusOption.ACTIVE) {
                                    PersonStatusOption.DECEASED
                                } else {
                                    it.status
                                },
                            )
                        }
                    },
                    enabled = enabled,
                    modifier = Modifier.testTag("person_switch_deceased"),
                )
            }
        }

        OptionalIsoDateField(
            label = strings.personFieldDod,
            value = form.dateOfDeath,
            onValueSelected = { d -> onUpdate { it.copy(dateOfDeath = d) } },
            enabled = enabled,
            testTag = "person_field_dod",
        )

        // Biography
        OutlinedTextField(
            value = form.biographyGu,
            onValueChange = { v -> onUpdate { it.copy(biographyGu = v) } },
            label = { Text(strings.personFieldBioGu) },
            enabled = enabled,
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.biographyEn,
            onValueChange = { v -> onUpdate { it.copy(biographyEn = v) } },
            label = { Text(strings.personFieldBioEn) },
            enabled = enabled,
            minLines = 2,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        // Status selector
        Text(
            text = strings.personFieldStatus,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PersonStatusOption.entries.forEach { option ->
                FilterChip(
                    selected = form.status == option,
                    onClick = { if (enabled) onUpdate { it.copy(status = option) } },
                    enabled = enabled,
                    label = { Text(option.label(strings)) },
                    modifier = Modifier.testTag("person_status_${option.value}"),
                )
            }
        }
    }
}
