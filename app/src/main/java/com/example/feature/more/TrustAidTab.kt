package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import java.util.Locale

@Composable
internal fun TrustAidTab(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    viewModel: TrustAidViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var pendingWithdrawId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    if (pendingWithdrawId != null) {
        AlertDialog(
            onDismissRequest = { pendingWithdrawId = null },
            title = { Text(strings.trustAidWithdrawConfirmTitle) },
            text = { Text(strings.trustAidWithdrawConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = pendingWithdrawId
                        pendingWithdrawId = null
                        if (id != null) viewModel.withdrawApplication(id)
                    },
                    modifier = Modifier.testTag("trust_aid_withdraw_confirm"),
                ) {
                    Text(
                        text = strings.trustDonateWithdrawButton,
                        color = colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingWithdrawId = null },
                    modifier = Modifier.testTag("trust_aid_withdraw_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding()
            .testTag("trust_aid_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Guidelines & Applications Open/Closed Status (independent)
        when {
            uiState.isSettingsLoading -> {
                TrustSectionLoadingCard(
                    title = strings.trustAidGuidelinesTitle,
                    modifier = Modifier.testTag("trust_aid_settings_loading"),
                )
            }

            uiState.settingsError != null -> {
                CleanErrorBox(
                    title = strings.trustAidGuidelinesTitle,
                    message = uiState.settingsError!!,
                    onRetry = viewModel::loadSettings,
                    modifier = Modifier.testTag("trust_aid_settings_error"),
                )
            }

            uiState.settings == null -> {
                TrustSectionEmptyCard(
                    title = strings.trustAidGuidelinesTitle,
                    message = strings.trustAidNotConfigured,
                    modifier = Modifier.testTag("trust_aid_settings_empty"),
                )
            }

            else -> {
                AidGuidelinesCard(
                    settings = uiState.settings!!,
                    currentLanguage = currentLanguage,
                )
            }
        }

        // 2. Summary Card (independent)
        when {
            uiState.isSummaryLoading -> {
                TrustSectionLoadingCard(
                    title = strings.trustAidSummaryTitle,
                    modifier = Modifier.testTag("trust_aid_summary_loading"),
                )
            }

            uiState.summaryError != null -> {
                CleanErrorBox(
                    title = strings.trustAidSummaryTitle,
                    message = uiState.summaryError!!,
                    onRetry = viewModel::loadSummary,
                    modifier = Modifier.testTag("trust_aid_summary_error"),
                )
            }

            uiState.summary == null -> {
                TrustSectionEmptyCard(
                    title = strings.trustAidSummaryTitle,
                    message = strings.trustAidSummaryEmpty,
                    modifier = Modifier.testTag("trust_aid_summary_empty"),
                )
            }

            else -> {
                AidSummaryCard(summary = uiState.summary!!)
            }
        }

        // 3. Apply Button + Form (ONLY when applications_open == true)
        if (uiState.form.submitSuccess) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_success_banner"),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = strings.trustAidSuccessMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (uiState.form.failedDocuments.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trust_aid_failed_docs_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.errorContainer,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.trustAidPartialDocsWarning,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onErrorContainer,
                        )
                        uiState.form.failedDocuments.forEach { failed ->
                            Text(
                                text = "• ${failed.fileName}: ${failed.errorMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.settings?.isApplicationsOpen == true) {
            if (uiState.form.isExpanded) {
                FilledTonalButton(
                    onClick = viewModel::toggleFormExpanded,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("trust_aid_toggle_form_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ExpandLess,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.trustAidHideFormButton)
                }

                TrustAidFormSection(
                    form = uiState.form,
                    maxAmountLimit = uiState.settings?.maxAmountLimit,
                    onRelationSelected = viewModel::onRelationSelected,
                    onStudentNameChanged = viewModel::onStudentNameChanged,
                    onCourseChanged = viewModel::onCourseChanged,
                    onAcademicYearChanged = viewModel::onAcademicYearChanged,
                    onInstitutionChanged = viewModel::onInstitutionChanged,
                    onAmountChanged = viewModel::onAmountChanged,
                    onPurposeSelected = viewModel::onPurposeSelected,
                    onNeedStatementChanged = viewModel::onNeedStatementChanged,
                    onFamilyIncomeSelected = viewModel::onFamilyIncomeSelected,
                    onContactPhoneChanged = viewModel::onContactPhoneChanged,
                    onPayeeDetailsChanged = viewModel::onPayeeDetailsChanged,
                    onAddDocumentRow = viewModel::addDocumentRow,
                    onRemoveDocumentRow = viewModel::removeDocumentRow,
                    onUpdateDocumentType = viewModel::updateDocumentType,
                    onAttachDocumentFile = { localId, fileName, mimeType, bytes ->
                        viewModel.attachDocumentFile(localId, fileName, mimeType, bytes, strings)
                    },
                    onDocumentPickError = viewModel::setDocumentPickError,
                    onDeclarationChanged = viewModel::onDeclarationChanged,
                    onSubmit = { viewModel.submitApplication(strings) },
                )
            } else {
                Button(
                    onClick = viewModel::toggleFormExpanded,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("trust_aid_apply_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.trustAidApplyButton)
                }
            }
        }

        // 4. My Applications (always shown, even when applications are closed)
        Text(
            text = strings.trustAidMyAppsTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
        )

        if (uiState.withdrawError != null) {
            CleanErrorBox(
                message = uiState.withdrawError!!,
                onRetry = null,
                modifier = Modifier.testTag("trust_aid_withdraw_error"),
            )
        }

        when {
            uiState.isMyAppsLoading -> {
                TrustSectionLoadingCard(
                    title = null,
                    modifier = Modifier.testTag("trust_aid_my_apps_loading"),
                )
            }

            uiState.myAppsError != null -> {
                CleanErrorBox(
                    title = strings.trustAidMyAppsTitle,
                    message = uiState.myAppsError!!,
                    onRetry = viewModel::loadMyApplications,
                    modifier = Modifier.testTag("trust_aid_my_apps_error"),
                )
            }

            uiState.myApplications.isEmpty() -> {
                TrustSectionEmptyCard(
                    title = null,
                    message = strings.trustAidMyAppsEmpty,
                    modifier = Modifier.testTag("trust_aid_my_apps_empty"),
                )
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.myApplications.forEachIndexed { index, application ->
                        AidApplicationRowCard(
                            application = application,
                            isWithdrawing = uiState.withdrawingAppId != null &&
                                uiState.withdrawingAppId == application.id,
                            onWithdrawClick = {
                                application.id?.let { pendingWithdrawId = it }
                            },
                            modifier = Modifier.testTag("trust_aid_app_card_$index"),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AidGuidelinesCard(
    settings: TrustAidSettings,
    currentLanguage: AppLanguage,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val guidelines = settings.displayGuidelines(currentLanguage)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_aid_guidelines_card"),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = strings.trustAidGuidelinesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
            }

            if (settings.applicationsOpen == false) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trust_aid_closed_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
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
                            text = strings.trustAidClosedBanner,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            if (guidelines != null) {
                Text(
                    text = guidelines,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AidSummaryCard(summary: TrustAidSummary) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_aid_summary_card"),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.trustAidSummaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                summary.cleanFinancialYear?.let { fy ->
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                strings.trustReportsFinancialYearFormat,
                                fy,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AidStatTile(
                    label = strings.trustAidAppsReceivedLabel,
                    value = summary.applicationsReceivedCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                AidStatTile(
                    label = strings.trustAidStudentsHelpedLabel,
                    value = summary.studentsHelpedCount.toString(),
                    modifier = Modifier.weight(1f),
                )
            }

            AidStatTile(
                label = strings.trustAidTotalDisbursedLabel,
                value = formatIndianRupees(summary.totalDisbursedValue),
                highlighted = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AidStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            colorScheme.surfaceContainerHigh
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlighted) colorScheme.primary else colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AidApplicationRowCard(
    application: TrustAidApplication,
    isWithdrawing: Boolean,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val status = application.parsedStatus

    val (chipBg, chipFg) = when (status) {
        AidApplicationStatus.SUBMITTED -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        AidApplicationStatus.UNDER_REVIEW -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        AidApplicationStatus.APPROVED, AidApplicationStatus.DISBURSED ->
            colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        AidApplicationStatus.REJECTED -> colorScheme.errorContainer to colorScheme.onErrorContainer
        AidApplicationStatus.WITHDRAWN, AidApplicationStatus.UNKNOWN ->
            colorScheme.surfaceContainerHighest to colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = application.cleanStudentName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    application.cleanCourse?.let { course ->
                        Text(
                            text = course,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    application.cleanInstitution?.let { inst ->
                        Text(
                            text = inst,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = chipBg,
                    contentColor = chipFg,
                ) {
                    Text(
                        text = status.label(strings, application.status),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column {
                    Text(
                        text = strings.trustAidRequestedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatIndianRupees(application.amountRequested ?: 0.0),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface,
                    )
                }

                if (application.amountApproved != null) {
                    Column {
                        Text(
                            text = strings.trustAidApprovedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatIndianRupees(application.amountApproved),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            application.cleanDecisionNote?.let { note ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.trustAidDecisionNoteLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }

            if (application.canWithdraw) {
                OutlinedButton(
                    onClick = onWithdrawClick,
                    enabled = !isWithdrawing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("trust_aid_withdraw_button_${application.id}"),
                ) {
                    if (isWithdrawing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.error,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = strings.trustDonateWithdrawButton,
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
