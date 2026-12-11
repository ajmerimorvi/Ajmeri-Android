package com.example.feature.more

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.ui.theme.LocalAjmeriExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrustOfficerApprovalsSection(
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    fundMap: Map<String, TrustFundOption>,
    categoryMap: Map<String, TrustCategoryOption>,
    onRetry: () -> Unit,
    onApprove: (kind: String, id: String) -> Unit,
    onReject: (kind: String, id: String, reason: String) -> Unit,
    onOpenAttachment: (path: String, key: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var approveTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var rejectTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val hasAny = state.pendingTxns.isNotEmpty() || state.pendingStatements.isNotEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("officer_approvals_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.isLoadingApprovals && !hasAny) {
            item(key = "approvals_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.approvalsError != null && !hasAny) {
            item(key = "approvals_error") {
                CleanErrorBox(
                    message = state.approvalsError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("officer_approvals_error"),
                )
            }
        } else if (!hasAny) {
            item(key = "approvals_empty") {
                Text(
                    text = strings.officerApprovalsEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            if (state.pendingTxns.isNotEmpty()) {
                item(key = "approvals_txns_header") {
                    Text(
                        text = strings.officerApprovalsPendingTxns,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                }
                items(
                    items = state.pendingTxns,
                    key = { "appr_txn_${it.id ?: it.hashCode()}" },
                ) { txn ->
                    val id = txn.id.orEmpty()
                    val isOwnEntry = !state.currentUserId.isNullOrBlank() &&
                        txn.createdBy?.equals(state.currentUserId, ignoreCase = true) == true
                    val fundLabel = txn.fundId?.let { fundMap[it]?.displayName(currentLanguage) }
                    val catLabel = txn.categoryId?.let { categoryMap[it]?.displayName(currentLanguage) }
                    val extendedColors = LocalAjmeriExtendedColors.current
                    val amountColor = if (txn.isCredit) extendedColors.credit else extendedColors.debit
                    val sign = if (txn.isCredit) '+' else if (txn.isDebit) '-' else null
                    val attKey = "appr_txn_att_$id"
                    val isBusy = state.busyItemKey?.contains(":$id:") == true

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("officer_approval_txn_$id"),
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
                                        text = fundLabel ?: strings.trustTabLedger,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            formatShortDate(txn.txnDate, currentLanguage),
                                            catLabel,
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = txn.amount?.let { formatIndianRupees(it, sign) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = amountColor,
                                )
                            }

                            txn.displayDescription(currentLanguage)?.let { desc ->
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                )
                            }

                            txn.voucherNo?.trim()?.takeIf { it.isNotEmpty() }?.let { voucher ->
                                Text(
                                    text = "${strings.officerFormVoucherLabel}: $voucher",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }

                            txn.cleanAttachmentPath?.let { path ->
                                OutlinedButton(
                                    onClick = { onOpenAttachment(path, attKey) },
                                    enabled = state.openingAttachmentKey == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.openingAttachmentKey == attKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.officerActionViewAttachment, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (isOwnEntry) {
                                MakerCheckerWaitingNotice()
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { approveTarget = "transaction" to id },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.officerActionApprove)
                                    }
                                    OutlinedButton(
                                        onClick = { rejectTarget = "transaction" to id },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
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

            if (state.pendingStatements.isNotEmpty()) {
                item(key = "approvals_stmts_header") {
                    Text(
                        text = strings.officerApprovalsPendingStatements,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(
                    items = state.pendingStatements,
                    key = { "appr_stmt_${it.id ?: it.hashCode()}" },
                ) { stmt ->
                    val id = stmt.id.orEmpty()
                    val isOwnEntry = !state.currentUserId.isNullOrBlank() &&
                        stmt.createdBy?.equals(state.currentUserId, ignoreCase = true) == true
                    val fundLabel = stmt.fundId?.let { fundMap[it]?.displayName(currentLanguage) }
                    val attKey = "appr_stmt_att_$id"
                    val isBusy = state.busyItemKey?.contains(":$id:") == true

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("officer_approval_stmt_$id"),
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
                                        text = fundLabel ?: strings.officerChipBalances,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${strings.officerApprovalsAsOfLabel}: ${formatShortDate(stmt.asOfDate, currentLanguage)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = stmt.closingBalance?.let { formatIndianRupees(it) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary,
                                )
                            }

                            stmt.cleanStatementPath?.let { path ->
                                OutlinedButton(
                                    onClick = { onOpenAttachment(path, attKey) },
                                    enabled = state.openingAttachmentKey == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.openingAttachmentKey == attKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.officerActionViewAttachment, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            if (isOwnEntry) {
                                MakerCheckerWaitingNotice()
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { approveTarget = "statement" to id },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.officerActionApprove)
                                    }
                                    OutlinedButton(
                                        onClick = { rejectTarget = "statement" to id },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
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
        }
    }

    approveTarget?.let { (kind, id) ->
        OfficerConfirmDialog(
            title = strings.officerApproveConfirmTitle,
            message = strings.officerApproveConfirmMessage,
            confirmLabel = strings.officerActionApprove,
            onConfirm = {
                approveTarget = null
                onApprove(kind, id)
            },
            onDismiss = { approveTarget = null },
        )
    }

    rejectTarget?.let { (kind, id) ->
        OfficerReasonDialog(
            title = strings.officerRejectDialogTitle,
            label = strings.officerRejectReasonLabel,
            confirmLabel = strings.officerActionReject,
            minChars = 1,
            validationErrorText = strings.officerRejectReasonRequired,
            onConfirm = { reason ->
                rejectTarget = null
                onReject(kind, id, reason)
            },
            onDismiss = { rejectTarget = null },
        )
    }
}

@Composable
private fun MakerCheckerWaitingNotice() {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.secondaryContainer,
        modifier = Modifier.testTag("officer_waiting_another_approver"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassTop,
                contentDescription = null,
                tint = colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = strings.officerWaitingAnotherApprover,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSecondaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrustOfficerBalancesSection(
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    fundMap: Map<String, TrustFundOption>,
    onRetry: () -> Unit,
    onClearSaveError: () -> Unit,
    onSaveAndSubmit: (
        fundId: String,
        asOfDate: String,
        closingBalance: Double,
        file: OfficerPickedFile,
        onSaved: () -> Unit,
    ) -> Unit,
    onWorkflow: (id: String, action: String) -> Unit,
    onOpenAttachment: (path: String, key: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFundId by remember(state.activeFunds) {
        mutableStateOf(state.activeFunds.firstOrNull()?.idString.orEmpty())
    }
    var asOfDate by remember { mutableStateOf(todayIsoDate()) }
    var closingBalanceText by remember { mutableStateOf("") }
    var pickedFile by remember { mutableStateOf<OfficerPickedFile?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var deletingStatementId by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                readOfficerDocumentFromUri(context, uri, OFFICER_MAX_ATTACHMENT_BYTES)
            }
            when (res) {
                is OfficerFileReadResult.Success -> {
                    pickedFile = res.file
                    validationError = null
                }
                OfficerFileReadResult.TooLarge -> validationError = strings.officerFormErrFileTooLarge
                OfficerFileReadResult.Unreadable -> validationError = strings.officerFormErrFileUnreadable
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("officer_balances_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "balances_add_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("officer_statement_form_card"),
                shape = RoundedCornerShape(18.dp),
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
                        text = strings.officerBalancesAddTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    val selectedFund = state.activeFunds.firstOrNull { it.idString == selectedFundId }
                    OfficerDropdownField(
                        label = strings.officerFormFundLabel,
                        selectedLabel = selectedFund?.displayName(currentLanguage).orEmpty(),
                        options = state.activeFunds,
                        optionLabel = { it.displayName(currentLanguage) },
                        isSelected = { it.idString == selectedFundId },
                        onSelected = {
                            selectedFundId = it.idString.orEmpty()
                            validationError = null
                        },
                        enabled = !state.isSavingStatement,
                        testTag = "officer_stmt_fund_dropdown",
                    )

                    OfficerDatePickerField(
                        label = strings.officerBalancesAsOfDateLabel,
                        isoDate = asOfDate,
                        onDateSelected = {
                            asOfDate = it
                            validationError = null
                        },
                        disallowFuture = false,
                        enabled = !state.isSavingStatement,
                        testTag = "officer_stmt_date_picker",
                    )

                    OutlinedTextField(
                        value = closingBalanceText,
                        onValueChange = {
                            closingBalanceText = it
                            validationError = null
                        },
                        label = { Text(strings.officerBalancesClosingBalanceLabel) },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        enabled = !state.isSavingStatement,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("officer_stmt_balance_input"),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.officerBalancesStatementFileLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = pickedFile?.fileName ?: strings.officerFormAttachmentHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                            onClick = {
                                onClearSaveError()
                                filePicker.launch(arrayOf("image/*", "application/pdf"))
                            },
                            enabled = !state.isSavingStatement,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("officer_stmt_pick_file"),
                        ) {
                            Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (pickedFile != null) strings.officerFormChangeFile else strings.officerFormChooseFile,
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                        )
                    }

                    if (state.statementSaveError != null) {
                        CleanErrorBox(message = state.statementSaveError, onRetry = null)
                    }

                    Button(
                        onClick = {
                            val parsedBal = parseOfficerBalanceAmount(closingBalanceText)
                            val file = pickedFile
                            when {
                                selectedFundId.isBlank() -> validationError = strings.officerFormErrFundRequired
                                !isValidIsoDate(asOfDate) -> validationError = strings.officerFormErrDateRequired
                                parsedBal == null -> validationError = strings.officerFormErrBalanceInvalid
                                file == null -> validationError = strings.officerFormErrStatementFileRequired
                                else -> {
                                    validationError = null
                                    onSaveAndSubmit(selectedFundId, asOfDate, parsedBal, file) {
                                        closingBalanceText = ""
                                        pickedFile = null
                                        asOfDate = todayIsoDate()
                                    }
                                }
                            }
                        },
                        enabled = !state.isSavingStatement,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("officer_stmt_save_button"),
                    ) {
                        if (state.isSavingStatement) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.officerFormSaving)
                        } else {
                            Text(strings.officerBalancesSaveSubmitButton)
                        }
                    }
                }
            }
        }

        item(key = "balances_my_header") {
            Text(
                text = strings.officerBalancesMyStatements,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (state.isLoadingStatements && state.myStatements.isEmpty()) {
            item(key = "balances_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.statementsError != null && state.myStatements.isEmpty()) {
            item(key = "balances_error") {
                CleanErrorBox(message = state.statementsError, onRetry = onRetry)
            }
        } else if (state.myStatements.isEmpty()) {
            item(key = "balances_empty") {
                Text(
                    text = strings.officerBalancesEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.myStatements,
                key = { "my_stmt_${it.id ?: it.hashCode()}" },
            ) { stmt ->
                val id = stmt.id.orEmpty()
                val fundLabel = stmt.fundId?.let { fundMap[it]?.displayName(currentLanguage) }
                val attKey = "my_stmt_att_$id"
                val isBusy = state.busyItemKey?.contains(":$id:") == true

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_my_stmt_$id"),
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
                                    text = fundLabel ?: strings.officerChipBalances,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                )
                                Text(
                                    text = "${strings.officerApprovalsAsOfLabel}: ${formatShortDate(stmt.asOfDate, currentLanguage)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stmt.closingBalance?.let { formatIndianRupees(it) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary,
                                )
                                OfficerStatusBadge(status = stmt.status, strings = strings)
                            }
                        }

                        if (stmt.normalizedStatus == "rejected" && !stmt.rejectionReason.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.errorContainer.copy(alpha = 0.65f),
                            ) {
                                Text(
                                    text = "${strings.officerRejectionReasonPrefix}${stmt.rejectionReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            stmt.cleanStatementPath?.let { path ->
                                OutlinedButton(
                                    onClick = { onOpenAttachment(path, attKey) },
                                    enabled = state.openingAttachmentKey == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.openingAttachmentKey == attKey) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.officerActionViewAttachment, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            when (stmt.normalizedStatus) {
                                "pending_approval" -> {
                                    OutlinedButton(
                                        onClick = { onWorkflow(id, "withdraw") },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.Undo, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.officerActionWithdraw, style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                "draft", "rejected" -> {
                                    FilledTonalButton(
                                        onClick = { onWorkflow(id, "submit") },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.Send, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.officerActionSubmit, style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = { deletingStatementId = id },
                                        enabled = !isBusy,
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            null,
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            strings.officerActionDelete,
                                            color = colorScheme.error,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deletingStatementId?.let { id ->
        OfficerConfirmDialog(
            title = strings.officerDeleteConfirmTitle,
            message = strings.officerDeleteConfirmMessage,
            confirmLabel = strings.officerActionDelete,
            onConfirm = {
                deletingStatementId = null
                onWorkflow(id, "delete")
            },
            onDismiss = { deletingStatementId = null },
        )
    }
}
