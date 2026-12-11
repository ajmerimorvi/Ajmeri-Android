package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFamilyFormScreen(
    mode: FamilyFormMode,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onCreated: (familyId: String?, familyCode: String?) -> Unit,
    onUpdated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelKey: String = when (mode) {
        FamilyFormMode.Create -> "admin_family_create"
        is FamilyFormMode.Edit -> "admin_family_edit_${mode.familyId}"
    },
    viewModel: AdminFamilyFormViewModel = viewModel(key = viewModelKey),
) {
    BackHandler(onBack = onBackClick)

    LaunchedEffect(mode) {
        viewModel.initialize(mode)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val title = when (mode) {
        FamilyFormMode.Create -> strings.adminAddFamilyTitle
        is FamilyFormMode.Edit -> strings.adminEditFamilyTitle
    }

    if (uiState.pendingDuplicates != null) {
        AdminDuplicatesDialog(
            duplicates = uiState.pendingDuplicates!!,
            currentLanguage = currentLanguage,
            onDismiss = viewModel::dismissDuplicatesDialog,
            onCreateAnyway = {
                viewModel.submit(
                    strings = strings,
                    confirmDuplicates = true,
                    onCreated = onCreated,
                    onUpdated = onUpdated,
                )
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_family_form"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("admin_family_form_back"),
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
            when {
                uiState.isLoadingInitial -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }

                uiState.initialLoadError != null -> {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .padding(20.dp),
                    ) {
                        CleanErrorBox(
                            message = uiState.initialLoadError!!,
                            onRetry = viewModel::retryInitialLoad,
                            modifier = Modifier.testTag("admin_family_form_load_error"),
                        )
                    }
                }

                else -> {
                    val fields = uiState.fields
                    val enabled = !uiState.isSubmitting

                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Basic details (Gu/En pairs)
                        AdminFormSectionCard(title = strings.adminFamilySectionBasic) {
                            OutlinedTextField(
                                value = fields.headNameGu,
                                onValueChange = { v -> viewModel.updateFields { copy(headNameGu = v) } },
                                label = { Text(strings.adminFieldHeadNameGu) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_input_head_name_gu"),
                            )
                            OutlinedTextField(
                                value = fields.headNameEn,
                                onValueChange = { v -> viewModel.updateFields { copy(headNameEn = v) } },
                                label = { Text(strings.adminFieldHeadNameEn) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_input_head_name_en"),
                            )
                            OutlinedTextField(
                                value = fields.fatherNameGu,
                                onValueChange = { v -> viewModel.updateFields { copy(fatherNameGu = v) } },
                                label = { Text(strings.adminFieldFatherNameGu) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.fatherNameEn,
                                onValueChange = { v -> viewModel.updateFields { copy(fatherNameEn = v) } },
                                label = { Text(strings.adminFieldFatherNameEn) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.subCasteGu,
                                onValueChange = { v -> viewModel.updateFields { copy(subCasteGu = v) } },
                                label = { Text(strings.adminFieldSubCasteGu) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.subCasteEn,
                                onValueChange = { v -> viewModel.updateFields { copy(subCasteEn = v) } },
                                label = { Text(strings.adminFieldSubCasteEn) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // Address & location (Gu/En pairs + home_map_url)
                        AdminFormSectionCard(title = strings.adminFamilySectionLocation) {
                            OutlinedTextField(
                                value = fields.villageCityGu,
                                onValueChange = { v -> viewModel.updateFields { copy(villageCityGu = v) } },
                                label = { Text(strings.adminFieldVillageCityGu) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.villageCityEn,
                                onValueChange = { v -> viewModel.updateFields { copy(villageCityEn = v) } },
                                label = { Text(strings.adminFieldVillageCityEn) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.areaGu,
                                onValueChange = { v -> viewModel.updateFields { copy(areaGu = v) } },
                                label = { Text(strings.adminFieldAreaGu) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.areaEn,
                                onValueChange = { v -> viewModel.updateFields { copy(areaEn = v) } },
                                label = { Text(strings.adminFieldAreaEn) },
                                singleLine = true,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.addressGu,
                                onValueChange = { v -> viewModel.updateFields { copy(addressGu = v) } },
                                label = { Text(strings.adminFieldAddressGu) },
                                minLines = 2,
                                maxLines = 4,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.addressEn,
                                onValueChange = { v -> viewModel.updateFields { copy(addressEn = v) } },
                                label = { Text(strings.adminFieldAddressEn) },
                                minLines = 2,
                                maxLines = 4,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = fields.homeMapUrl,
                                onValueChange = { v -> viewModel.updateFields { copy(homeMapUrl = v) } },
                                label = { Text(strings.adminFieldHomeMapUrl) },
                                singleLine = true,
                                enabled = enabled,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_input_home_map_url"),
                            )
                        }

                        // Dynamic mobile numbers (up to 10)
                        AdminMobilesEditorSection(
                            mobiles = fields.mobiles,
                            enabled = enabled,
                            onAddMobile = viewModel::addMobileRow,
                            onRemoveMobile = viewModel::removeMobileRow,
                            onMobileNumberChanged = viewModel::updateMobileNumber,
                            onMobileLabelChanged = viewModel::updateMobileLabel,
                        )

                        // Dynamic occupations (up to 10)
                        AdminOccupationsEditorSection(
                            occupations = fields.occupations,
                            enabled = enabled,
                            onAddOccupation = viewModel::addOccupationRow,
                            onRemoveOccupation = viewModel::removeOccupationRow,
                            onUpdateOccupation = viewModel::updateOccupationRow,
                        )

                        if (uiState.validationError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = uiState.validationError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                        .testTag("admin_family_validation_error"),
                                )
                            }
                        }

                        if (uiState.submitError != null) {
                            CleanErrorBox(
                                message = uiState.submitError!!,
                                onRetry = null,
                                modifier = Modifier.testTag("admin_family_submit_error"),
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.submit(
                                    strings = strings,
                                    confirmDuplicates = false,
                                    onCreated = onCreated,
                                    onUpdated = onUpdated,
                                )
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_family_submit_button"),
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.adminFamilySaving)
                            } else {
                                Text(
                                    text = when (mode) {
                                        FamilyFormMode.Create -> strings.adminFamilyCreateButton
                                        is FamilyFormMode.Edit -> strings.adminFamilySaveButton
                                    },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminFormSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )
            content()
        }
    }
}
