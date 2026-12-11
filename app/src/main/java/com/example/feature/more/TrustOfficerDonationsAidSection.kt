package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.ui.theme.LocalAjmeriExtendedColors
import java.util.Locale

@Composable
internal fun TrustOfficerDonationsSection(
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    fundMap: Map<String, TrustFundOption>,
    onRetry: () -> Unit,
    onConfirm: (id: String) -> Unit,
    onReject: (id: String, reason: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var confirmPledgeId by remember { mutableStateOf<String?>(null) }
    var rejectPledgeId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("officer_donations_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.isLoadingPledges && state.submittedPledges.isEmpty()) {
            item(key = "pledges_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.pledgesError != null && state.submittedPledges.isEmpty()) {
            item(key = "pledges_error") {
                CleanErrorBox(
                    message = state.pledgesError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("officer_pledges_error"),
                )
            }
        } else if (state.submittedPledges.isEmpty()) {
            item(key = "pledges_empty") {
                Text(
                    text = strings.officerPledgesEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(
                items = state.submittedPledges,
                key = { "pledge_${it.id ?: it.hashCode()}" },
            ) { pledge ->
                val id = pledge.id.orEmpty()
                val fundLabel = pledge.fundId?.let { fundMap[it]?.displayName(currentLanguage) }
                val maskedPan = maskPanLast4(pledge.donorPan)
                val isBusy = state.busyItemKey == "pledge_confirm:$id" ||
                    state.busyItemKey == "pledge_reject:$id"

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_pledge_card_$id"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pledge.donorName?.trim()?.takeIf { it.isNotEmpty() } ?: "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                )
                                fundLabel?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = pledge.amount?.let { formatIndianRupees(it) } ?: "—",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = LocalAjmeriExtendedColors.current.credit,
                            )
                        }

                        pledge.paidOn?.trim()?.takeIf { it.isNotEmpty() }?.let { paidOn ->
                            OfficerKeyValueRow(
                                label = strings.officerPledgePaidOnLabel,
                                value = formatShortDate(paidOn, currentLanguage) ?: paidOn,
                            )
                        }
                        pledge.utr?.trim()?.takeIf { it.isNotEmpty() }?.let { utr ->
                            OfficerKeyValueRow(label = strings.officerPledgeUtrLabel, value = utr)
                        }
                        maskedPan?.let { pan ->
                            OfficerKeyValueRow(label = strings.officerPledgePanLabel, value = pan)
                        }
                        OfficerKeyValueRow(
                            label = strings.officerPledgeShowNameLabel,
                            value = if (pledge.showName == true) strings.officerPledgeYes else strings.officerPledgeNo,
                        )
                        OfficerKeyValueRow(
                            label = strings.officerPledgeShowAmountLabel,
                            value = if (pledge.showAmount == true) strings.officerPledgeYes else strings.officerPledgeNo,
                        )
                        pledge.createdAt?.let { created ->
                            Text(
                                text = formatShortDate(created, currentLanguage) ?: created.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { confirmPledgeId = id },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("officer_pledge_confirm_$id"),
                            ) {
                                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.officerActionConfirm)
                            }
                            OutlinedButton(
                                onClick = { rejectPledgeId = id },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
                                modifier = Modifier.testTag("officer_pledge_reject_$id"),
                            ) {
                                Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.officerActionReject)
                            }
                        }
                    }
                }
            }
        }
    }

    confirmPledgeId?.let { id ->
        OfficerConfirmDialog(
            title = strings.officerPledgeConfirmTitle,
            message = strings.officerPledgeConfirmMessage,
            confirmLabel = strings.officerActionConfirm,
            onConfirm = {
                confirmPledgeId = null
                onConfirm(id)
            },
            onDismiss = { confirmPledgeId = null },
        )
    }

    rejectPledgeId?.let { id ->
        OfficerReasonDialog(
            title = strings.officerPledgeRejectTitle,
            label = strings.officerPledgeRejectReasonLabel,
            confirmLabel = strings.officerActionReject,
            minChars = 1,
            validationErrorText = strings.officerRejectReasonRequired,
            onConfirm = { reason ->
                rejectPledgeId = null
                onReject(id, reason)
            },
            onDismiss = { rejectPledgeId = null },
        )
    }
}

@Composable
internal fun TrustOfficerStudentAidSection(
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    onFilterSelected: (OfficerAidFilter) -> Unit,
    onRetry: () -> Unit,
    onExpandDocuments: (applicationId: String) -> Unit,
    onRetryDocuments: (applicationId: String) -> Unit,
    onOpenDocument: (path: String, key: String) -> Unit,
    onStartReview: (id: String) -> Unit,
    onDecide: (id: String, approve: Boolean, amount: Double?, note: String?) -> Unit,
    onDisburse: (id: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var disburseTargetId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("officer_aid_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "aid_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("officer_aid_filter_chips"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OfficerAidFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.aidFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = { Text(filter.label(strings)) },
                        modifier = Modifier.testTag("officer_aid_filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        if (state.isLoadingAid && state.aidApplications.isEmpty()) {
            item(key = "aid_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.aidError != null && state.aidApplications.isEmpty()) {
            item(key = "aid_error") {
                CleanErrorBox(
                    message = state.aidError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("officer_aid_error"),
                )
            }
        } else if (state.aidApplications.isEmpty()) {
            item(key = "aid_empty") {
                Text(
                    text = strings.officerAidEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(
                items = state.aidApplications,
                key = { "aid_app_${it.id ?: it.hashCode()}" },
            ) { app ->
                val id = app.id.orEmpty()
                OfficerAidApplicationCard(
                    app = app,
                    state = state,
                    currentLanguage = currentLanguage,
                    docsState = state.aidDocumentsByAppId[id],
                    onExpandDocuments = { onExpandDocuments(id) },
                    onRetryDocuments = { onRetryDocuments(id) },
                    onOpenDocument = onOpenDocument,
                    onStartReview = { onStartReview(id) },
                    onDecide = { approve, amount, note -> onDecide(id, approve, amount, note) },
                    onRequestDisburse = { disburseTargetId = id },
                )
            }
        }
    }

    disburseTargetId?.let { id ->
        OfficerConfirmDialog(
            title = strings.officerAidDisburseTitle,
            message = strings.officerAidDisburseMessage,
            confirmLabel = strings.officerActionRecordPayment,
            onConfirm = {
                disburseTargetId = null
                onDisburse(id)
            },
            onDismiss = { disburseTargetId = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficerAidApplicationCard(
    app: TrustOfficerAidApplication,
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    docsState: AidDocumentsState?,
    onExpandDocuments: () -> Unit,
    onRetryDocuments: () -> Unit,
    onOpenDocument: (path: String, key: String) -> Unit,
    onStartReview: () -> Unit,
    onDecide: (approve: Boolean, amount: Double?, note: String?) -> Unit,
    onRequestDisburse: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val id = app.id.orEmpty()
    val isSelfApplication = !state.currentUserId.isNullOrBlank() &&
        app.applicantId?.equals(state.currentUserId, ignoreCase = true) == true
    val isBusy = state.busyItemKey == "aid_review:$id" ||
        state.busyItemKey == "aid_decide:$id" ||
        state.busyItemKey == "aid_disburse:$id"

    var docsExpanded by remember(id) { mutableStateOf(false) }

    val requestedAmount = app.amountRequested ?: 0.0
    var approvedAmountInput by remember(id, app.amountRequested) {
        mutableStateOf(
            app.amountRequested?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            }.orEmpty(),
        )
    }
    var decisionNoteInput by remember(id) { mutableStateOf("") }
    var decisionValidationError by remember(id) { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("officer_aid_card_$id"),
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
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.studentName?.trim()?.takeIf { it.isNotEmpty() } ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                    val subtitle = listOfNotNull(
                        app.course?.trim()?.takeIf { it.isNotEmpty() },
                        app.academicYear?.trim()?.takeIf { it.isNotEmpty() },
                        app.institution?.trim()?.takeIf { it.isNotEmpty() },
                    ).joinToString(" • ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OfficerStatusBadge(status = app.status, strings = strings)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                app.amountRequested?.let { req ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.officerAidRequestedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatIndianRupees(req),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                        )
                    }
                }
                app.amountApproved?.let { appr ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.officerAidApprovedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatIndianRupees(appr),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = LocalAjmeriExtendedColors.current.credit,
                        )
                    }
                }
            }

            val applicantSummary = listOfNotNull(
                app.applicantName?.trim()?.takeIf { it.isNotEmpty() },
                app.relation?.trim()?.takeIf { it.isNotEmpty() }?.let { rel ->
                    AidRelationOption.entries.firstOrNull { it.dbValue.equals(rel, true) }?.label(strings) ?: rel
                },
            ).joinToString(" • ")
            if (applicantSummary.isNotEmpty()) {
                OfficerKeyValueRow(label = strings.officerAidApplicantLabel, value = applicantSummary)
            }
            app.contactPhone?.trim()?.takeIf { it.isNotEmpty() }?.let {
                OfficerKeyValueRow(label = strings.officerAidPhoneLabel, value = it)
            }
            app.purpose?.trim()?.takeIf { it.isNotEmpty() }?.let { p ->
                val label = AidPurposeOption.entries.firstOrNull { it.dbValue.equals(p, true) }?.label(strings) ?: p
                OfficerKeyValueRow(label = strings.officerAidPurposeLabel, value = label)
            }
            app.effectiveIncomeBand?.let { inc ->
                val label = AidIncomeOption.entries.firstOrNull { it.dbValue.equals(inc, true) }?.label(strings) ?: inc
                OfficerKeyValueRow(label = strings.officerAidIncomeLabel, value = label)
            }
            app.payeeDetails?.trim()?.takeIf { it.isNotEmpty() }?.let {
                OfficerKeyValueRow(label = strings.officerAidPayeeLabel, value = it)
            }
            app.needStatement?.trim()?.takeIf { it.isNotEmpty() }?.let { need ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.officerAidNeedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = need,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurface,
                    )
                }
            }
            app.decisionNote?.trim()?.takeIf { it.isNotEmpty() }?.let { note ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.officerAidDecisionNoteLabel,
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
            app.createdAt?.let { created ->
                Text(
                    text = formatShortDate(created, currentLanguage) ?: created.take(10),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            // Expandable Documents section (lazily loaded from trust_aid_documents)
            TextButton(
                onClick = {
                    val next = !docsExpanded
                    docsExpanded = next
                    if (next && id.isNotEmpty()) {
                        onExpandDocuments()
                    }
                },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier.testTag("officer_aid_docs_toggle_$id"),
            ) {
                Icon(
                    imageVector = if (docsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.officerAidDocumentsToggle, style = MaterialTheme.typography.labelLarge)
            }

            if (docsExpanded) {
                when {
                    docsState == null || docsState.isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(strings.trustLoading, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    docsState.errorMessage != null -> {
                        CleanErrorBox(
                            message = docsState.errorMessage,
                            onRetry = onRetryDocuments,
                        )
                    }

                    docsState.items.isEmpty() -> {
                        Text(
                            text = strings.officerAidDocumentsEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    else -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            docsState.items.forEach { doc ->
                                val path = doc.cleanFilePath ?: return@forEach
                                val docKey = "aid_doc_${id}_${doc.id ?: path}"
                                OutlinedButton(
                                    onClick = { onOpenDocument(path, docKey) },
                                    enabled = state.openingAttachmentKey == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.openingAttachmentKey == docKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(doc.displayLabel(strings), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Action area — strictly hidden if applicant is the signed-in user
            if (isSelfApplication) {
                Text(
                    text = strings.officerAidSelfNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("officer_aid_self_guard_$id"),
                )
            } else {
                when (app.normalizedStatus) {
                    "submitted" -> {
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                        FilledTonalButton(
                            onClick = onStartReview,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("officer_aid_start_review_$id"),
                        ) {
                            Icon(Icons.Outlined.RateReview, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.officerActionStartReview)
                        }
                    }

                    "under_review" -> {
                        if (state.permissions.canAccessApprovals) {
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                            OutlinedTextField(
                                value = approvedAmountInput,
                                onValueChange = {
                                    approvedAmountInput = it
                                    decisionValidationError = null
                                },
                                label = { Text(strings.officerAidApprovedAmountLabel) },
                                prefix = { Text("₹ ") },
                                singleLine = true,
                                enabled = !isBusy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("officer_aid_approve_amount_$id"),
                            )
                            OutlinedTextField(
                                value = decisionNoteInput,
                                onValueChange = {
                                    decisionNoteInput = it
                                    decisionValidationError = null
                                },
                                label = { Text(strings.officerAidNoteLabel) },
                                minLines = 2,
                                maxLines = 4,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("officer_aid_decision_note_$id"),
                            )
                            if (decisionValidationError != null) {
                                Text(
                                    text = decisionValidationError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.error,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val parsed = parseOfficerPositiveAmount(approvedAmountInput)
                                        val maxAllowed = if (requestedAmount > 0.0) requestedAmount else Double.MAX_VALUE
                                        if (parsed == null || parsed < 1.0 || parsed > maxAllowed) {
                                            decisionValidationError = String.format(
                                                Locale.getDefault(),
                                                strings.officerAidApprovedAmountRangeFormat,
                                                formatIndianRupees(maxAllowed),
                                            )
                                        } else {
                                            decisionValidationError = null
                                            onDecide(
                                                true,
                                                parsed,
                                                decisionNoteInput.trim().takeIf { it.isNotEmpty() },
                                            )
                                        }
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("officer_aid_approve_$id"),
                                ) {
                                    Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.officerActionApprove)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val note = decisionNoteInput.trim()
                                        if (note.isEmpty()) {
                                            decisionValidationError = strings.officerAidNoteRequiredToReject
                                        } else {
                                            decisionValidationError = null
                                            onDecide(false, null, note)
                                        }
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
                                    modifier = Modifier.testTag("officer_aid_reject_$id"),
                                ) {
                                    Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.officerActionReject)
                                }
                            }
                        }
                    }

                    "approved" -> {
                        if (state.permissions.canAccessEntries) {
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Button(
                                onClick = onRequestDisburse,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("officer_aid_disburse_$id"),
                            ) {
                                Icon(Icons.Outlined.Payments, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.officerActionRecordPayment)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficerKeyValueRow(
    label: String,
    value: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
