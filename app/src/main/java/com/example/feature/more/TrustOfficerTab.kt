package com.example.feature.more

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class OfficerPickedFile(
    val fileName: String,
    val mimeType: String?,
    val bytes: ByteArray,
)

internal sealed interface OfficerFileReadResult {
    data class Success(val file: OfficerPickedFile) : OfficerFileReadResult
    data object TooLarge : OfficerFileReadResult
    data object Unreadable : OfficerFileReadResult
}

internal val OfficerCreditColor = Color(0xFF1B7A43)
internal val OfficerDebitColor = Color(0xFFC62828)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrustOfficerTab(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    viewModel: TrustOfficerViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val fundMap = remember(state.activeFunds) {
        state.activeFunds.mapNotNull { fund ->
            val key = fund.idString ?: return@mapNotNull null
            key to fund
        }.toMap()
    }
    val categoryMap = remember(state.activeCategories) {
        state.activeCategories.mapNotNull { cat ->
            val key = cat.id ?: return@mapNotNull null
            key to cat
        }.toMap()
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = viewModel::refreshCurrentSection,
        modifier = modifier
            .fillMaxSize()
            .testTag("trust_officer_tab"),
    ) {
        when {
            state.isLoadingPermissions -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.testTag("officer_loading"))
                }
            }

            state.permissionsError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CleanErrorBox(
                        message = state.permissionsError.orEmpty(),
                        onRetry = { viewModel.loadPermissionsAndInitialData() },
                        modifier = Modifier.testTag("officer_permissions_error"),
                    )
                }
            }

            !state.permissions.hasAnyOfficerAccess -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = strings.officerNoAccessMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            else -> {
                val visibleSections = remember(state.permissions) {
                    state.permissions.visibleSections()
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("officer_section_chips"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        visibleSections.forEach { section ->
                            val badgeCount = when (section) {
                                TrustOfficerSection.DONATIONS -> state.pendingPledgesCount
                                TrustOfficerSection.STUDENT_AID -> state.openAidCount
                                else -> 0
                            }
                            FilterChip(
                                selected = state.selectedSection == section,
                                onClick = { viewModel.onSectionSelected(section) },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = section.label(strings),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (badgeCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colorScheme.primary,
                                            ) {
                                                Text(
                                                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("officer_chip_${section.name.lowercase()}"),
                            )
                        }
                    }

                    if (state.bannerMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("officer_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = state.bannerMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = viewModel::clearBanner,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = strings.trustAidConfirmDialogCancel,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (state.actionErrorMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            CleanErrorBox(
                                message = state.actionErrorMessage.orEmpty(),
                                onRetry = viewModel::clearActionError,
                                modifier = Modifier.testTag("officer_action_error"),
                            )
                        }
                    }

                    val openAttachment: (String, String, String) -> Unit = { bucket, path, key ->
                        viewModel.openSignedAttachment(
                            bucket = bucket,
                            rawPath = path,
                            itemKey = key,
                            onUrlReady = { url -> openOfficerExternalUrl(context, url) },
                        )
                    }

                    when (state.selectedSection) {
                        TrustOfficerSection.ENTRIES -> TrustOfficerEntriesSection(
                            state = state,
                            currentLanguage = currentLanguage,
                            fundMap = fundMap,
                            categoryMap = categoryMap,
                            onSelectTab = viewModel::onEntriesTabSelected,
                            onRetry = viewModel::retryEntries,
                            onSaveEntry = viewModel::saveTransaction,
                            onClearSaveError = viewModel::clearEntrySaveError,
                            onWorkflow = { id, action ->
                                viewModel.runWorkflowAction(
                                    kind = "transaction",
                                    id = id,
                                    action = action,
                                )
                            },
                            onCreateReversal = { id, reason ->
                                viewModel.createReversal(
                                    id = id,
                                    reason = reason,
                                    successBanner = strings.officerReversalSentBanner,
                                )
                            },
                            onOpenAttachment = { path, key ->
                                openAttachment(TrustOfficerRepository.BUCKET_TRUST_PRIVATE, path, key)
                            },
                        )

                        TrustOfficerSection.APPROVALS -> TrustOfficerApprovalsSection(
                            state = state,
                            currentLanguage = currentLanguage,
                            fundMap = fundMap,
                            categoryMap = categoryMap,
                            onRetry = viewModel::retryApprovals,
                            onApprove = { kind, id ->
                                viewModel.runWorkflowAction(kind = kind, id = id, action = "approve")
                            },
                            onReject = { kind, id, reason ->
                                viewModel.runWorkflowAction(
                                    kind = kind,
                                    id = id,
                                    action = "reject",
                                    reason = reason,
                                )
                            },
                            onOpenAttachment = { path, key ->
                                openAttachment(TrustOfficerRepository.BUCKET_TRUST_PRIVATE, path, key)
                            },
                        )

                        TrustOfficerSection.DONATIONS -> TrustOfficerDonationsSection(
                            state = state,
                            currentLanguage = currentLanguage,
                            fundMap = fundMap,
                            onRetry = viewModel::retryPledges,
                            onConfirm = { id ->
                                viewModel.confirmPledge(
                                    id = id,
                                    bannerFormat = strings.officerPledgeConfirmedBannerFormat,
                                )
                            },
                            onReject = viewModel::rejectPledge,
                        )

                        TrustOfficerSection.STUDENT_AID -> TrustOfficerStudentAidSection(
                            state = state,
                            currentLanguage = currentLanguage,
                            onFilterSelected = viewModel::onAidFilterSelected,
                            onRetry = viewModel::retryAid,
                            onExpandDocuments = { appId -> viewModel.loadAidDocumentsIfNeeded(appId) },
                            onRetryDocuments = { appId ->
                                viewModel.loadAidDocumentsIfNeeded(appId, force = true)
                            },
                            onOpenDocument = { path, key ->
                                openAttachment(TrustOfficerRepository.BUCKET_TRUST_AID, path, key)
                            },
                            onStartReview = viewModel::startAidReview,
                            onDecide = viewModel::decideAid,
                            onDisburse = { id ->
                                viewModel.disburseAid(
                                    id = id,
                                    bannerFormat = strings.officerAidDisbursedBannerFormat,
                                )
                            },
                        )

                        TrustOfficerSection.BALANCES -> TrustOfficerBalancesSection(
                            state = state,
                            currentLanguage = currentLanguage,
                            fundMap = fundMap,
                            onRetry = viewModel::retryStatements,
                            onClearSaveError = viewModel::clearStatementSaveError,
                            onSaveAndSubmit = { fundId, date, balance, file, onDone ->
                                viewModel.saveAndSubmitStatement(
                                    fundId = fundId,
                                    asOfDate = date,
                                    closingBalance = balance,
                                    fileName = file.fileName,
                                    mimeType = file.mimeType,
                                    fileBytes = file.bytes,
                                    successBanner = strings.officerBalancesSubmittedBanner,
                                    onSaved = onDone,
                                )
                            },
                            onWorkflow = { id, action ->
                                viewModel.runWorkflowAction(
                                    kind = "statement",
                                    id = id,
                                    action = action,
                                )
                            },
                            onOpenAttachment = { path, key ->
                                openAttachment(TrustOfficerRepository.BUCKET_TRUST_PRIVATE, path, key)
                            },
                        )

                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
internal fun OfficerStatusBadge(
    status: String?,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val normalized = status?.trim()?.lowercase(Locale.US).orEmpty()
    val (bg, fg) = when (normalized) {
        "approved", "disbursed" -> OfficerCreditColor.copy(alpha = 0.14f) to OfficerCreditColor
        "rejected" -> colorScheme.errorContainer to colorScheme.onErrorContainer
        "pending_approval", "under_review", "submitted" ->
            colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        else -> colorScheme.surfaceVariant to colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Text(
            text = officerStatusLabel(status, strings),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun <T> OfficerDropdownField(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelected: (T) -> Unit,
    enabled: Boolean,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled && options.isNotEmpty()) { expanded = true }
                .testTag(testTag),
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text(label) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = colorScheme.onSurface,
                    disabledBorderColor = colorScheme.outline,
                    disabledLabelColor = colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                val selected = isSelected(option)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            color = if (selected) colorScheme.primary else colorScheme.onSurface,
                        )
                    },
                    trailingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfficerDatePickerField(
    label: String,
    isoDate: String,
    onDateSelected: (String) -> Unit,
    disallowFuture: Boolean,
    enabled: Boolean,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { showDialog = true }
            .testTag(testTag),
    ) {
        OutlinedTextField(
            value = isoDate,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = colorScheme.onSurface,
                disabledBorderColor = colorScheme.outline,
                disabledLabelColor = colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDialog) {
        val initialMillis = remember(isoDate) {
            runCatching {
                LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrElse {
                LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }
        }
        val todayEndUtcMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return if (disallowFuture) utcTimeMillis <= todayEndUtcMillis else true
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val chosen = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .format(DateTimeFormatter.ISO_LOCAL_DATE)
                            onDateSelected(chosen)
                        }
                        showDialog = false
                    },
                ) {
                    Text(strings.officerFormSaveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
internal fun OfficerConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.trustAidConfirmDialogCancel)
            }
        },
    )
}

@Composable
internal fun OfficerReasonDialog(
    title: String,
    label: String,
    confirmLabel: String,
    minChars: Int,
    validationErrorText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var reason by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        showError = false
                    },
                    label = { Text(label) },
                    minLines = 3,
                    maxLines = 5,
                    isError = showError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_reason_input"),
                )
                if (showError) {
                    Text(
                        text = validationErrorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = reason.trim()
                    if (trimmed.length < minChars) {
                        showError = true
                    } else {
                        onConfirm(trimmed)
                    }
                },
                modifier = Modifier.testTag("officer_reason_confirm"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.trustAidConfirmDialogCancel)
            }
        },
    )
}

internal fun readOfficerDocumentFromUri(
    context: Context,
    uri: Uri,
    maxBytes: Long = OFFICER_MAX_ATTACHMENT_BYTES,
): OfficerFileReadResult {
    val resolver = context.contentResolver
    var displayName: String? = null
    var reportedSize: Long? = null

    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                }
            }
    }

    val knownSize = reportedSize
    if (knownSize != null && knownSize > maxBytes) {
        return OfficerFileReadResult.TooLarge
    }

    val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
    val bytes = try {
        resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return OfficerFileReadResult.TooLarge
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: return OfficerFileReadResult.Unreadable
    } catch (_: Exception) {
        return OfficerFileReadResult.Unreadable
    }

    if (bytes.isEmpty()) return OfficerFileReadResult.Unreadable
    val safeName = displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: if (mimeType?.contains("pdf", ignoreCase = true) == true) "file.pdf" else "file.jpg"

    return OfficerFileReadResult.Success(
        OfficerPickedFile(
            fileName = safeName,
            mimeType = mimeType,
            bytes = bytes,
        ),
    )
}

internal fun openOfficerExternalUrl(context: Context, url: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
