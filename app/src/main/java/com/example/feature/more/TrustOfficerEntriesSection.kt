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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.ui.theme.LocalAjmeriExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrustOfficerEntriesSection(
    state: TrustOfficerUiState,
    currentLanguage: AppLanguage,
    fundMap: Map<String, TrustFundOption>,
    categoryMap: Map<String, TrustCategoryOption>,
    onSelectTab: (OfficerEntriesTab) -> Unit,
    onRetry: () -> Unit,
    onSaveEntry: (
        existingId: String?,
        fundId: String,
        txnDate: String,
        direction: String,
        amount: Double,
        categoryId: String,
        descriptionGu: String?,
        descriptionEn: String?,
        voucherNo: String?,
        existingAttachmentPath: String?,
        newFileName: String?,
        newMimeType: String?,
        newFileBytes: ByteArray?,
        internalRef: String?,
        onSaved: () -> Unit,
    ) -> Unit,
    onClearSaveError: () -> Unit,
    onWorkflow: (id: String, action: String) -> Unit,
    onCreateReversal: (id: String, reason: String) -> Unit,
    onOpenAttachment: (path: String, key: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingEntry by remember { mutableStateOf<TrustTransactionRecord?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deletingEntryId by remember { mutableStateOf<String?>(null) }
    var reversingEntryId by remember { mutableStateOf<String?>(null) }

    val items = when (state.entriesTab) {
        OfficerEntriesTab.IN_PROGRESS -> state.inProgressTxns
        OfficerEntriesTab.APPROVED -> state.approvedTxns
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("officer_entries_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "entries_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.entriesTab == OfficerEntriesTab.IN_PROGRESS,
                        onClick = { onSelectTab(OfficerEntriesTab.IN_PROGRESS) },
                        label = { Text(strings.officerEntriesInProgress) },
                        modifier = Modifier.testTag("officer_entries_tab_in_progress"),
                    )
                    FilterChip(
                        selected = state.entriesTab == OfficerEntriesTab.APPROVED,
                        onClick = { onSelectTab(OfficerEntriesTab.APPROVED) },
                        label = { Text(strings.officerEntriesApproved) },
                        modifier = Modifier.testTag("officer_entries_tab_approved"),
                    )
                }

                Button(
                    onClick = {
                        editingEntry = null
                        onClearSaveError()
                        showFormDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("officer_add_entry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.officerEntriesAddButton, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (state.isLoadingEntries && items.isEmpty()) {
            item(key = "entries_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.entriesError != null && items.isEmpty()) {
            item(key = "entries_error") {
                CleanErrorBox(
                    message = state.entriesError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("officer_entries_error"),
                )
            }
        } else if (items.isEmpty()) {
            item(key = "entries_empty") {
                Text(
                    text = if (state.entriesTab == OfficerEntriesTab.IN_PROGRESS) {
                        strings.officerEntriesEmptyInProgress
                    } else {
                        strings.officerEntriesEmptyApproved
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(
                items = items,
                key = { it.id ?: it.hashCode().toString() },
            ) { txn ->
                val id = txn.id.orEmpty()
                val fundLabel = txn.fundId?.let { fundMap[it]?.displayName(currentLanguage) }
                val catLabel = txn.categoryId?.let { categoryMap[it]?.displayName(currentLanguage) }
                val extendedColors = LocalAjmeriExtendedColors.current
                val amountColor = if (txn.isCredit) extendedColors.credit else extendedColors.debit
                val sign = if (txn.isCredit) '+' else if (txn.isDebit) '-' else null
                val attachmentKey = "txn_att_$id"
                val isBusy = state.busyItemKey?.contains(":$id:") == true ||
                    state.busyItemKey == "reversal:$id"

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_entry_card_$id"),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fundLabel ?: strings.trustTabLedger,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = txn.amount?.let { formatIndianRupees(it, sign) } ?: "—",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = amountColor,
                                )
                                OfficerStatusBadge(status = txn.status, strings = strings)
                            }
                        }

                        txn.displayDescription(currentLanguage)?.let { desc ->
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        val metaParts = buildList {
                            txn.voucherNo?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                add("${strings.officerFormVoucherLabel}: $it")
                            }
                            txn.internalRef?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                add("${strings.officerFormInternalRefHelper}: $it")
                            }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }

                        if (txn.normalizedStatus == "rejected" && !txn.rejectionReason.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.errorContainer.copy(alpha = 0.65f),
                            ) {
                                Text(
                                    text = "${strings.officerRejectionReasonPrefix}${txn.rejectionReason}",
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
                            txn.cleanAttachmentPath?.let { path ->
                                OutlinedButton(
                                    onClick = { onOpenAttachment(path, attachmentKey) },
                                    enabled = state.openingAttachmentKey == null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.openingAttachmentKey == attachmentKey) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AttachFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.officerActionViewAttachment, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            when (txn.normalizedStatus) {
                                "draft", "rejected" -> {
                                    OutlinedButton(
                                        onClick = {
                                            editingEntry = txn
                                            onClearSaveError()
                                            showFormDialog = true
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.officerActionEdit, style = MaterialTheme.typography.labelMedium)
                                    }
                                    FilledTonalButton(
                                        onClick = { onWorkflow(id, "submit") },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.Send, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            strings.officerActionSubmitForApproval,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                    TextButton(
                                        onClick = { deletingEntryId = id },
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

                                "approved" -> {
                                    OutlinedButton(
                                        onClick = { reversingEntryId = id },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Outlined.History, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            strings.officerActionCreateReversal,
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

    if (showFormDialog) {
        OfficerTransactionFormDialog(
            initialEntry = editingEntry,
            funds = state.activeFunds,
            categories = state.activeCategories,
            currentLanguage = currentLanguage,
            isSaving = state.isSavingEntry,
            saveError = state.entrySaveError,
            onDismiss = {
                if (!state.isSavingEntry) showFormDialog = false
            },
            onSave = { fundId, date, direction, amount, catId, descGu, descEn, voucher, existingPath, pickedFile, internalRef ->
                onSaveEntry(
                    editingEntry?.id,
                    fundId,
                    date,
                    direction,
                    amount,
                    catId,
                    descGu,
                    descEn,
                    voucher,
                    existingPath,
                    pickedFile?.fileName,
                    pickedFile?.mimeType,
                    pickedFile?.bytes,
                    internalRef,
                ) {
                    showFormDialog = false
                }
            },
        )
    }

    deletingEntryId?.let { id ->
        OfficerConfirmDialog(
            title = strings.officerDeleteConfirmTitle,
            message = strings.officerDeleteConfirmMessage,
            confirmLabel = strings.officerActionDelete,
            onConfirm = {
                deletingEntryId = null
                onWorkflow(id, "delete")
            },
            onDismiss = { deletingEntryId = null },
        )
    }

    reversingEntryId?.let { id ->
        OfficerReasonDialog(
            title = strings.officerReversalDialogTitle,
            label = strings.officerReversalReasonLabel,
            confirmLabel = strings.officerActionCreateReversal,
            minChars = 5,
            validationErrorText = strings.officerReversalReasonMinChars,
            onConfirm = { reason ->
                reversingEntryId = null
                onCreateReversal(id, reason)
            },
            onDismiss = { reversingEntryId = null },
        )
    }
}

@Composable
private fun OfficerTransactionFormDialog(
    initialEntry: TrustTransactionRecord?,
    funds: List<TrustFundOption>,
    categories: List<TrustCategoryOption>,
    currentLanguage: AppLanguage,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (
        fundId: String,
        txnDate: String,
        direction: String,
        amount: Double,
        categoryId: String,
        descGu: String?,
        descEn: String?,
        voucherNo: String?,
        existingAttachmentPath: String?,
        pickedFile: OfficerPickedFile?,
        internalRef: String?,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFundId by remember(initialEntry) {
        mutableStateOf(initialEntry?.fundId ?: funds.firstOrNull()?.idString.orEmpty())
    }
    var txnDate by remember(initialEntry) {
        mutableStateOf(initialEntry?.txnDate?.take(10)?.takeIf { it.isNotBlank() } ?: todayIsoDate())
    }
    var direction by remember(initialEntry) {
        mutableStateOf(
            if (initialEntry?.isDebit == true) "debit" else "credit",
        )
    }
    var amountText by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.amount?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            }.orEmpty(),
        )
    }
    var selectedCategoryId by remember(initialEntry) {
        mutableStateOf(initialEntry?.categoryId.orEmpty())
    }
    var descGu by remember(initialEntry) { mutableStateOf(initialEntry?.descriptionGu.orEmpty()) }
    var descEn by remember(initialEntry) { mutableStateOf(initialEntry?.descriptionEn.orEmpty()) }
    var voucherNo by remember(initialEntry) { mutableStateOf(initialEntry?.voucherNo.orEmpty()) }
    var internalRef by remember(initialEntry) { mutableStateOf(initialEntry?.internalRef.orEmpty()) }
    var existingAttachmentPath by remember(initialEntry) {
        mutableStateOf(initialEntry?.cleanAttachmentPath)
    }
    var pickedFile by remember { mutableStateOf<OfficerPickedFile?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filteredCategories = remember(categories, direction) {
        categories.filter { it.matchesDirection(direction) }
    }
    val effectiveSelectedCat = filteredCategories.firstOrNull { it.id == selectedCategoryId }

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("officer_entry_form_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (initialEntry == null) strings.officerFormAddTitle else strings.officerFormEditTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                val selectedFund = funds.firstOrNull { it.idString == selectedFundId }
                OfficerDropdownField(
                    label = strings.officerFormFundLabel,
                    selectedLabel = selectedFund?.displayName(currentLanguage).orEmpty(),
                    options = funds,
                    optionLabel = { it.displayName(currentLanguage) },
                    isSelected = { it.idString == selectedFundId },
                    onSelected = {
                        selectedFundId = it.idString.orEmpty()
                        validationError = null
                    },
                    enabled = !isSaving,
                    testTag = "officer_form_fund_dropdown",
                )

                OfficerDatePickerField(
                    label = strings.officerFormDateLabel,
                    isoDate = txnDate,
                    onDateSelected = {
                        txnDate = it
                        validationError = null
                    },
                    disallowFuture = true,
                    enabled = !isSaving,
                    testTag = "officer_form_date_picker",
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.officerFormDirectionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = direction == "credit",
                            onClick = {
                                if (!isSaving) {
                                    direction = "credit"
                                    if (effectiveSelectedCat?.matchesDirection("credit") == false) {
                                        selectedCategoryId = ""
                                    }
                                }
                            },
                            label = { Text(strings.trustLedgerDirectionCredit) },
                            modifier = Modifier.testTag("officer_form_dir_credit"),
                        )
                        FilterChip(
                            selected = direction == "debit",
                            onClick = {
                                if (!isSaving) {
                                    direction = "debit"
                                    if (effectiveSelectedCat?.matchesDirection("debit") == false) {
                                        selectedCategoryId = ""
                                    }
                                }
                            },
                            label = { Text(strings.trustLedgerDirectionDebit) },
                            modifier = Modifier.testTag("officer_form_dir_debit"),
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        validationError = null
                    },
                    label = { Text(strings.officerFormAmountLabel) },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_form_amount_input"),
                )

                OfficerDropdownField(
                    label = strings.officerFormCategoryLabel,
                    selectedLabel = effectiveSelectedCat?.displayName(currentLanguage).orEmpty(),
                    options = filteredCategories,
                    optionLabel = { it.displayName(currentLanguage) },
                    isSelected = { it.id == selectedCategoryId },
                    onSelected = {
                        selectedCategoryId = it.id.orEmpty()
                        validationError = null
                    },
                    enabled = !isSaving,
                    testTag = "officer_form_category_dropdown",
                )

                OutlinedTextField(
                    value = descGu,
                    onValueChange = { descGu = it },
                    label = { Text(strings.officerFormDescGuLabel) },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = descEn,
                    onValueChange = { descEn = it },
                    label = { Text(strings.officerFormDescEnLabel) },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = voucherNo,
                    onValueChange = { voucherNo = it },
                    label = { Text(strings.officerFormVoucherLabel) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = internalRef,
                    onValueChange = { internalRef = it },
                    label = { Text(strings.officerFormInternalRefLabel) },
                    supportingText = { Text(strings.officerFormInternalRefHelper) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Attachment picker (optional, image or PDF, max 10 MB)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.officerFormAttachmentLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = pickedFile?.fileName
                                ?: existingAttachmentPath?.substringAfterLast('/')
                                ?: strings.officerFormAttachmentHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    filePicker.launch(arrayOf("image/*", "application/pdf"))
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (pickedFile != null || existingAttachmentPath != null) {
                                        strings.officerFormChangeFile
                                    } else {
                                        strings.officerFormChooseFile
                                    },
                                )
                            }
                            if (pickedFile != null || existingAttachmentPath != null) {
                                TextButton(
                                    onClick = {
                                        pickedFile = null
                                        existingAttachmentPath = null
                                    },
                                    enabled = !isSaving,
                                ) {
                                    Text(strings.officerFormRemoveFile, color = colorScheme.error)
                                }
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                    )
                }

                if (saveError != null) {
                    CleanErrorBox(message = saveError, onRetry = null)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSaving) {
                        Text(strings.trustAidConfirmDialogCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedAmount = parseOfficerPositiveAmount(amountText)
                            when {
                                selectedFundId.isBlank() -> validationError = strings.officerFormErrFundRequired
                                !isValidIsoDate(txnDate) -> validationError = strings.officerFormErrDateRequired
                                isFutureIsoDate(txnDate) -> validationError = strings.officerFormErrDateFuture
                                parsedAmount == null -> validationError = strings.officerFormErrAmountInvalid
                                effectiveSelectedCat?.id.isNullOrBlank() ->
                                    validationError = strings.officerFormErrCategoryRequired
                                else -> {
                                    validationError = null
                                    onSave(
                                        selectedFundId,
                                        txnDate,
                                        direction,
                                        parsedAmount,
                                        effectiveSelectedCat.id.orEmpty(),
                                        descGu.trim().takeIf { it.isNotEmpty() },
                                        descEn.trim().takeIf { it.isNotEmpty() },
                                        voucherNo.trim().takeIf { it.isNotEmpty() },
                                        existingAttachmentPath,
                                        pickedFile,
                                        internalRef.trim().takeIf { it.isNotEmpty() },
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("officer_form_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.officerFormSaving)
                        } else {
                            Text(strings.officerFormSaveButton)
                        }
                    }
                }
            }
        }
    }
}
