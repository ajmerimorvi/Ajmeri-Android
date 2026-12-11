package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import java.util.Locale

// ============================================================
// Section 4: Education Fund Settings
// ============================================================

@Composable
internal fun TrustEducationFundSetupSection(
    uiState: TrustSetupUiState,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    if (uiState.eduLoading && !uiState.eduLoaded) {
        TrustSectionLoadingCard(title = strings.trustSetupSectionEducationFund)
        return
    }
    if (uiState.eduError != null && uiState.eduBundle == null) {
        CleanErrorBox(
            title = strings.trustSetupSectionEducationFund,
            message = uiState.eduError,
            onRetry = viewModel::loadEducationFund,
            modifier = Modifier.testTag("trust_setup_edu_error"),
        )
        return
    }

    val bundle = uiState.eduBundle
    val fund = bundle?.fund
    val fundId = fund?.id?.trim()?.takeIf { it.isNotEmpty() }
    if (fund == null || fundId == null) {
        TrustSectionEmptyCard(
            title = strings.trustSetupSectionEducationFund,
            message = strings.trustSetupEduFundNotSetUp,
            modifier = Modifier.testTag("trust_setup_edu_missing"),
        )
        return
    }

    val fy = bundle.financialYear

    var upiId by remember { mutableStateOf("") }
    var upiPayeeName by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var ifsc by remember { mutableStateOf("") }
    var instructionsGu by remember { mutableStateOf("") }
    var instructionsEn by remember { mutableStateOf("") }
    var upiQrPath by remember { mutableStateOf<String?>(null) }

    var annualTargetText by remember { mutableStateOf("") }
    var descriptionGu by remember { mutableStateOf("") }
    var descriptionEn by remember { mutableStateOf("") }

    var studentsSupportedText by remember { mutableStateOf("0") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bundle) {
        val ds = bundle.donationSettings
        upiId = ds?.upiId.orEmpty()
        upiPayeeName = ds?.upiPayeeName.orEmpty()
        bankName = ds?.bankName.orEmpty()
        accountName = ds?.accountName.orEmpty()
        accountNo = ds?.accountNo.orEmpty()
        ifsc = ds?.ifsc.orEmpty()
        instructionsGu = ds?.instructionsGu.orEmpty()
        instructionsEn = ds?.instructionsEn.orEmpty()
        upiQrPath = ds?.cleanUpiQrPath

        annualTargetText = fund.annualTarget?.let { target ->
            if (target % 1.0 == 0.0) target.toLong().toString() else target.toString()
        }.orEmpty()
        descriptionGu = fund.descriptionGu.orEmpty()
        descriptionEn = fund.descriptionEn.orEmpty()

        studentsSupportedText = (bundle.impact?.studentsSupported ?: 0).toString()
    }

    // (a) Payment details card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_edu_payment_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.trustSetupEduPaymentTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it; validationError = null },
                label = { Text(strings.trustSetupEduUpiId) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_upi_id"),
            )
            OutlinedTextField(
                value = upiPayeeName,
                onValueChange = { upiPayeeName = it },
                label = { Text(strings.trustSetupEduUpiPayee) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_upi_payee"),
            )
            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text(strings.trustSetupEduBankName) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_bank_name"),
            )
            OutlinedTextField(
                value = accountName,
                onValueChange = { accountName = it },
                label = { Text(strings.trustSetupEduAccountName) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_account_name"),
            )
            OutlinedTextField(
                value = accountNo,
                onValueChange = { accountNo = it },
                label = { Text(strings.trustSetupEduAccountNo) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_account_no"),
            )
            OutlinedTextField(
                value = ifsc,
                onValueChange = { raw ->
                    ifsc = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(11)
                    validationError = null
                },
                label = { Text(strings.trustSetupEduIfsc) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_ifsc"),
            )
            OutlinedTextField(
                value = instructionsGu,
                onValueChange = { instructionsGu = it },
                label = { Text(strings.trustSetupEduInstructionsGu) },
                minLines = 2,
                maxLines = 4,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_instr_gu"),
            )
            OutlinedTextField(
                value = instructionsEn,
                onValueChange = { instructionsEn = it },
                label = { Text(strings.trustSetupEduInstructionsEn) },
                minLines = 2,
                maxLines = 4,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_instr_en"),
            )

            TrustSetupFileUploadRow(
                label = strings.trustSetupEduQrLabel,
                uploadedStatusText = strings.trustSetupEduQrUploaded,
                currentPath = upiQrPath,
                folder = "qr",
                isUploading = uiState.isUploadingFile,
                enabled = !uiState.actionBusy,
                viewModel = viewModel,
                onPathChanged = { upiQrPath = it },
                onLocalError = { validationError = it },
                testTagPrefix = "trust_setup_edu_qr",
            )
        }
    }

    // (b) Fund basics card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_edu_basics_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.trustSetupEduBasicsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            OutlinedTextField(
                value = annualTargetText,
                onValueChange = { annualTargetText = it; validationError = null },
                label = { Text(strings.trustSetupEduAnnualTarget) },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_annual_target"),
            )
            OutlinedTextField(
                value = descriptionGu,
                onValueChange = { descriptionGu = it },
                label = { Text(strings.trustSetupEduDescGu) },
                minLines = 2,
                maxLines = 5,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_desc_gu"),
            )
            OutlinedTextField(
                value = descriptionEn,
                onValueChange = { descriptionEn = it },
                label = { Text(strings.trustSetupEduDescEn) },
                minLines = 2,
                maxLines = 5,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_desc_en"),
            )
        }
    }

    // (c) Impact card (current FY)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_edu_impact_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.trustSetupEduImpactTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = String.format(Locale.getDefault(), strings.trustReportsFinancialYearFormat, fy),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                )
            }

            OutlinedTextField(
                value = studentsSupportedText,
                onValueChange = { raw ->
                    studentsSupportedText = raw.filter { it.isDigit() }
                    validationError = null
                },
                label = { Text(strings.trustSetupEduStudentsOutsideLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_edu_students_outside"),
            )
        }
    }

    if (validationError != null) {
        TrustSetupValidationErrorBox(
            message = validationError!!,
            testTag = "trust_setup_edu_validation_error",
        )
    }

    Button(
        onClick = {
            viewModel.saveEducationFund(
                input = EducationFundFormInput(
                    fundId = fundId,
                    financialYear = fy,
                    upiId = upiId,
                    upiPayeeName = upiPayeeName,
                    bankName = bankName,
                    accountName = accountName,
                    accountNo = accountNo,
                    ifsc = ifsc,
                    instructionsGu = instructionsGu,
                    instructionsEn = instructionsEn,
                    upiQrPath = upiQrPath,
                    annualTargetText = annualTargetText,
                    descriptionGu = descriptionGu,
                    descriptionEn = descriptionEn,
                    studentsSupportedText = studentsSupportedText,
                ),
                strings = strings,
                onValidationError = { validationError = it },
            )
        },
        enabled = !uiState.actionBusy && !uiState.isUploadingFile,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("trust_setup_edu_save_button"),
    ) {
        if (uiState.actionBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(strings.trustSetupSaving)
        } else {
            Text(strings.trustSetupSaveButton)
        }
    }
}

// ============================================================
// Section 5: Student Aid Settings
// ============================================================

@Composable
internal fun TrustAidSettingsSetupSection(
    uiState: TrustSetupUiState,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    if (uiState.aidLoading && !uiState.aidLoaded) {
        TrustSectionLoadingCard(title = strings.trustSetupSectionAidSettings)
        return
    }
    if (uiState.aidError != null && uiState.aidSettings == null) {
        CleanErrorBox(
            title = strings.trustSetupSectionAidSettings,
            message = uiState.aidError,
            onRetry = viewModel::loadAidSettings,
            modifier = Modifier.testTag("trust_setup_aid_error"),
        )
        return
    }

    val loaded = uiState.aidSettings
    var applicationsOpen by remember { mutableStateOf(false) }
    var maxAmountText by remember { mutableStateOf("") }
    var guidelinesGu by remember { mutableStateOf("") }
    var guidelinesEn by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(loaded) {
        applicationsOpen = loaded?.applicationsOpen ?: false
        maxAmountText = loaded?.maxAmount?.let { v ->
            if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        }.orEmpty()
        guidelinesGu = loaded?.guidelinesGu.orEmpty()
        guidelinesEn = loaded?.guidelinesEn.orEmpty()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_aid_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.trustSetupSectionAidSettings,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.trustSetupAidOpenSwitch,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = applicationsOpen,
                    onCheckedChange = { applicationsOpen = it },
                    enabled = !uiState.actionBusy,
                    modifier = Modifier.testTag("trust_setup_aid_open_switch"),
                )
            }

            OutlinedTextField(
                value = maxAmountText,
                onValueChange = { maxAmountText = it; validationError = null },
                label = { Text(strings.trustSetupAidMaxAmountLabel) },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_aid_max_amount"),
            )

            OutlinedTextField(
                value = guidelinesGu,
                onValueChange = { guidelinesGu = it },
                label = { Text(strings.trustSetupAidGuidelinesGu) },
                minLines = 3,
                maxLines = 8,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_aid_guidelines_gu"),
            )

            OutlinedTextField(
                value = guidelinesEn,
                onValueChange = { guidelinesEn = it },
                label = { Text(strings.trustSetupAidGuidelinesEn) },
                minLines = 3,
                maxLines = 8,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_aid_guidelines_en"),
            )

            if (validationError != null) {
                TrustSetupValidationErrorBox(
                    message = validationError!!,
                    testTag = "trust_setup_aid_validation_error",
                )
            }

            Button(
                onClick = {
                    viewModel.saveAidSettings(
                        input = AidSettingsFormInput(
                            applicationsOpen = applicationsOpen,
                            maxAmountText = maxAmountText,
                            guidelinesGu = guidelinesGu,
                            guidelinesEn = guidelinesEn,
                        ),
                        strings = strings,
                        onValidationError = { validationError = it },
                    )
                },
                enabled = !uiState.actionBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trust_setup_aid_save_button"),
            ) {
                if (uiState.actionBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.trustSetupSaving)
                } else {
                    Text(strings.trustSetupSaveButton)
                }
            }
        }
    }
}

// ============================================================
// Section 6: Officers
// ============================================================

@Composable
internal fun TrustOfficersSetupSection(
    uiState: TrustSetupUiState,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var pendingRemoveOfficer by remember { mutableStateOf<TrustOfficerSummary?>(null) }

    // Maker-checker note
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_officers_note"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.secondaryContainer.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = strings.trustSetupOfficersNote,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSecondaryContainer,
            )
        }
    }

    // Current officers list
    when {
        uiState.officersLoading && !uiState.officersLoaded -> {
            TrustSectionLoadingCard(title = strings.trustSetupSectionOfficers)
        }
        uiState.officersError != null && uiState.officers.isEmpty() -> {
            CleanErrorBox(
                title = strings.trustSetupSectionOfficers,
                message = uiState.officersError,
                onRetry = viewModel::loadOfficers,
                modifier = Modifier.testTag("trust_setup_officers_error"),
            )
        }
        uiState.officers.isEmpty() -> {
            TrustSectionEmptyCard(
                title = strings.trustSetupSectionOfficers,
                message = strings.trustSetupOfficersEmpty,
                modifier = Modifier.testTag("trust_setup_officers_empty"),
            )
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.officers.forEachIndexed { index, officer ->
                    TrustOfficerRowCard(
                        officer = officer,
                        busy = uiState.actionBusy,
                        onPermissionsChanged = { canRecord, canApprove, canViewPrivate ->
                            viewModel.setOfficerPermission(
                                profileId = officer.cleanProfileId,
                                canRecord = canRecord,
                                canApprove = canApprove,
                                canViewPrivate = canViewPrivate,
                                strings = strings,
                            )
                        },
                        onRemoveAllClick = { pendingRemoveOfficer = officer },
                        modifier = Modifier.testTag("trust_setup_officer_card_$index"),
                    )
                }
            }
        }
    }

    // Add an officer card (search >= 2 chars, debounced 300ms)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_officer_add_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.trustSetupOfficerSearchTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
            }

            OutlinedTextField(
                value = uiState.officerSearchQuery,
                onValueChange = viewModel::onOfficerSearchQueryChanged,
                placeholder = { Text(strings.trustSetupOfficerSearchPlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_setup_officer_search_input"),
            )

            val queryTrimmed = uiState.officerSearchQuery.trim()
            when {
                queryTrimmed.length < 2 -> {
                    Text(
                        text = strings.trustSetupOfficerSearchHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                uiState.officerSearchLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = strings.trustLoading,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                uiState.officerSearchError != null -> {
                    CleanErrorBox(
                        message = uiState.officerSearchError,
                        onRetry = { viewModel.onOfficerSearchQueryChanged(uiState.officerSearchQuery) },
                        modifier = Modifier.testTag("trust_setup_officer_search_error"),
                    )
                }
                uiState.officerSearchResults.isEmpty() -> {
                    Text(
                        text = strings.trustSetupOfficerSearchEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.officerSearchResults.forEachIndexed { index, account ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trust_setup_officer_search_row_$index"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = account.cleanDisplayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colorScheme.onSurface,
                                        )
                                        account.cleanMemberCode?.let { code ->
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.setOfficerPermission(
                                                    profileId = account.cleanProfileId,
                                                    canRecord = true,
                                                    canApprove = false,
                                                    canViewPrivate = true,
                                                    strings = strings,
                                                )
                                            },
                                            enabled = !uiState.actionBusy && account.cleanProfileId.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("trust_setup_assign_treasurer_$index"),
                                        ) {
                                            Text(strings.trustSetupOfficerRoleTreasurer, maxLines = 1)
                                        }

                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.setOfficerPermission(
                                                    profileId = account.cleanProfileId,
                                                    canRecord = false,
                                                    canApprove = true,
                                                    canViewPrivate = true,
                                                    strings = strings,
                                                )
                                            },
                                            enabled = !uiState.actionBusy && account.cleanProfileId.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("trust_setup_assign_approver_$index"),
                                        ) {
                                            Text(strings.trustSetupOfficerRoleApprover, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRemoveOfficer?.let { officer ->
        AlertDialog(
            onDismissRequest = { pendingRemoveOfficer = null },
            title = { Text(strings.trustSetupOfficerRemoveTitle) },
            text = { Text(strings.trustSetupOfficerRemoveMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRemoveOfficer = null
                        viewModel.setOfficerPermission(
                            profileId = officer.cleanProfileId,
                            canRecord = false,
                            canApprove = false,
                            canViewPrivate = false,
                            strings = strings,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("trust_setup_officer_remove_confirm"),
                ) {
                    Text(strings.trustSetupOfficerRemoveAll)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveOfficer = null },
                    modifier = Modifier.testTag("trust_setup_officer_remove_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }
}

@Composable
private fun TrustOfficerRowCard(
    officer: TrustOfficerSummary,
    busy: Boolean,
    onPermissionsChanged: (canRecord: Boolean, canApprove: Boolean, canViewPrivate: Boolean) -> Unit,
    onRemoveAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val canRecord = officer.canRecord == true
    val canApprove = officer.canApprove == true
    val canViewPrivate = officer.canViewPrivate == true

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = officer.cleanDisplayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    officer.cleanMemberCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRemoveAllClick,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("trust_setup_officer_remove_${officer.cleanProfileId}"),
                ) {
                    Text(
                        text = strings.trustSetupOfficerRemoveAll,
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))

            OfficerPermissionSwitchRow(
                label = strings.trustSetupOfficerCanRecord,
                checked = canRecord,
                enabled = !busy,
                onCheckedChange = { next -> onPermissionsChanged(next, canApprove, canViewPrivate) },
                testTag = "trust_setup_officer_record_${officer.cleanProfileId}",
            )
            OfficerPermissionSwitchRow(
                label = strings.trustSetupOfficerCanApprove,
                checked = canApprove,
                enabled = !busy,
                onCheckedChange = { next -> onPermissionsChanged(canRecord, next, canViewPrivate) },
                testTag = "trust_setup_officer_approve_${officer.cleanProfileId}",
            )
            OfficerPermissionSwitchRow(
                label = strings.trustSetupOfficerPrivateData,
                checked = canViewPrivate,
                enabled = !busy,
                onCheckedChange = { next -> onPermissionsChanged(canRecord, canApprove, next) },
                testTag = "trust_setup_officer_private_${officer.cleanProfileId}",
            )
        }
    }
}

@Composable
private fun OfficerPermissionSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
        )
    }
}
