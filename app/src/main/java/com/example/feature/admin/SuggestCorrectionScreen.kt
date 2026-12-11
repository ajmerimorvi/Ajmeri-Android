package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import com.example.feature.directory.FamilyDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuggestCorrectionUiState(
    val fields: CorrectionFormFields = CorrectionFormFields(),
    val memberNote: String = "",
    val validationError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccess: Boolean = false,
)

class SuggestCorrectionViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuggestCorrectionUiState())
    val uiState: StateFlow<SuggestCorrectionUiState> = _uiState.asStateFlow()

    private var initializedFamilyId: String? = null

    fun initialize(familyId: String, details: FamilyDetails) {
        if (initializedFamilyId == familyId) return
        initializedFamilyId = familyId
        _uiState.value = SuggestCorrectionUiState(
            fields = CorrectionFormFields.fromFamilyDetails(details),
        )
    }

    fun updateFields(transform: CorrectionFormFields.() -> CorrectionFormFields) {
        _uiState.update {
            it.copy(
                fields = it.fields.transform(),
                validationError = null,
                submitError = null,
                submitSuccess = false,
            )
        }
    }

    fun onNoteChanged(value: String) {
        _uiState.update {
            it.copy(
                memberNote = value.take(CORRECTION_MAX_NOTE_LEN),
                validationError = null,
                submitError = null,
                submitSuccess = false,
            )
        }
    }

    fun submit(
        familyId: String,
        originalDetails: FamilyDetails,
        strings: AppStrings,
    ) {
        val current = _uiState.value
        if (current.isSubmitting) return

        if (!isValidOptionalHttpsUrl(current.fields.homeMapUrl)) {
            _uiState.update { it.copy(validationError = strings.adminErrHomeMapHttps) }
            return
        }

        val diff = buildCorrectionDiff(originalDetails, current.fields)
        if (diff.isEmpty()) {
            _uiState.update { it.copy(validationError = strings.suggestCorrectionNoChangesError) }
            return
        }

        val cleanNote = current.memberNote.trim().takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                )
            }
            repository.submitFamilyCorrection(
                familyId = familyId,
                requestedChanges = diff,
                memberNote = cleanNote,
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitSuccess = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestCorrectionScreen(
    familyId: String,
    details: FamilyDetails,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuggestCorrectionViewModel = viewModel(key = "suggest_correction_$familyId"),
) {
    BackHandler(onBack = onBackClick)

    LaunchedEffect(familyId, details) {
        viewModel.initialize(familyId, details)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val enabled = !uiState.isSubmitting && !uiState.submitSuccess

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_suggest_correction"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.suggestCorrectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("suggest_correction_back"),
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
            val fields = uiState.fields
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (uiState.submitSuccess) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggest_correction_success_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = strings.suggestCorrectionSuccessMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                AdminFormSectionCard(title = strings.adminFamilySectionBasic) {
                    OutlinedTextField(
                        value = fields.headNameGu,
                        onValueChange = { v -> viewModel.updateFields { copy(headNameGu = v) } },
                        label = { Text(strings.adminFieldHeadNameGu) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggest_head_name_gu"),
                    )
                    OutlinedTextField(
                        value = fields.headNameEn,
                        onValueChange = { v -> viewModel.updateFields { copy(headNameEn = v) } },
                        label = { Text(strings.adminFieldHeadNameEn) },
                        singleLine = true,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggest_head_name_en"),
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AdminFormSectionCard(title = strings.suggestCorrectionNoteLabel) {
                    OutlinedTextField(
                        value = uiState.memberNote,
                        onValueChange = viewModel::onNoteChanged,
                        label = { Text(strings.suggestCorrectionNoteLabel) },
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(strings.suggestCorrectionNoteHint)
                                Text("${uiState.memberNote.length} / $CORRECTION_MAX_NOTE_LEN")
                            }
                        },
                        minLines = 3,
                        maxLines = 6,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggest_correction_note_input"),
                    )
                }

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
                                .testTag("suggest_correction_validation_error"),
                        )
                    }
                }

                if (uiState.submitError != null) {
                    CleanErrorBox(
                        message = uiState.submitError!!,
                        onRetry = null,
                        modifier = Modifier.testTag("suggest_correction_submit_error"),
                    )
                }

                if (!uiState.submitSuccess) {
                    Button(
                        onClick = { viewModel.submit(familyId, details, strings) },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("suggest_correction_submit_button"),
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
                            Text(strings.suggestCorrectionSubmitButton)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
