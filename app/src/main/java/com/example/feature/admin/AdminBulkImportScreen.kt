package com.example.feature.admin

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class BulkImportUiState(
    val selectedFileName: String? = null,
    val rows: List<BulkImportRowPreview> = emptyList(),
    val confirmDuplicates: Boolean = false,
    val isParsing: Boolean = false,
    val isImporting: Boolean = false,
    val errorMessage: String? = null,
    val resultSummary: BulkImportResultSummary? = null,
) {
    val validRows: List<BulkImportRowPreview> get() = rows.filter { it.isValid }
    val invalidCount: Int get() = rows.count { !it.isValid }
    val duplicateWarningCount: Int get() = rows.count { it.duplicateWarning }
}

class AdminBulkImportViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(BulkImportUiState())
    val uiState: StateFlow<BulkImportUiState> = _uiState.asStateFlow()

    fun setConfirmDuplicates(confirmed: Boolean) {
        _uiState.update { it.copy(confirmDuplicates = confirmed) }
    }

    fun reset() {
        _uiState.value = BulkImportUiState()
    }

    fun loadCsvUri(context: Context, uri: Uri, strings: AppStrings) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isParsing = true,
                    errorMessage = null,
                    resultSummary = null,
                    rows = emptyList(),
                )
            }
            val parsedResult = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveFileName(context, uri)
                    val content = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException(strings.bulkImportReadError)
                    fileName to parseAndValidateBulkImportCsv(content)
                }
            }
            parsedResult.fold(
                onSuccess = { (fileName, rows) ->
                    _uiState.update {
                        it.copy(
                            selectedFileName = fileName,
                            rows = rows,
                            isParsing = false,
                            errorMessage = if (rows.isEmpty()) strings.bulkImportEmptyFileError else null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isParsing = false,
                            errorMessage = error.message ?: strings.bulkImportReadError,
                        )
                    }
                },
            )
        }
    }

    fun submitImport(
        strings: AppStrings,
        onImported: () -> Unit,
    ) {
        val state = _uiState.value
        val valid = state.validRows
        if (valid.isEmpty()) {
            _uiState.update { it.copy(errorMessage = strings.bulkImportNoValidRowsError) }
            return
        }
        val payload = buildBulkCreateRowsPayload(valid)
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            repository.bulkCreateFamilyRecords(
                rows = payload,
                confirmDuplicates = state.confirmDuplicates,
            ).fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            resultSummary = summary,
                            errorMessage = null,
                        )
                    }
                    onImported()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull() ?: uri.lastPathSegment
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminBulkImportScreen(
    onBackClick: () -> Unit,
    onImportCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminBulkImportViewModel = viewModel(key = "admin_bulk_import_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var showConfirmDialog by remember { mutableStateOf(false) }

    // Zero-permission Storage Access Framework CSV picker
    val csvPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadCsvUri(context.applicationContext, uri, strings)
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(strings.bulkImportConfirmTitle) },
            text = {
                Text(
                    String.format(
                        Locale.getDefault(),
                        strings.bulkImportConfirmMessageFormat,
                        uiState.validRows.size,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        viewModel.submitImport(strings, onImportCompleted)
                    },
                    modifier = Modifier.testTag("bulk_import_confirm_button"),
                ) {
                    Text(strings.bulkImportConfirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_bulk_import"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.bulkImportScreenTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("bulk_import_back"),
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header_info") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.secondaryContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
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
                                    text = strings.bulkImportFormatNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = strings.bulkImportColumnsHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                item(key = "picker_controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                csvPicker.launch(
                                    arrayOf("text/*", "text/csv", "application/csv", "text/comma-separated-values"),
                                )
                            },
                            enabled = !uiState.isParsing && !uiState.isImporting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bulk_import_pick_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.rows.isEmpty()) {
                                    strings.bulkImportPickCsvButton
                                } else {
                                    strings.bulkImportResetButton
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (uiState.rows.isNotEmpty() || uiState.resultSummary != null) {
                            OutlinedButton(
                                onClick = viewModel::reset,
                                enabled = !uiState.isImporting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(strings.directoryClearSearchCd)
                            }
                        }
                    }

                    uiState.selectedFileName?.let { fileName ->
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }

                if (uiState.isParsing) {
                    item(key = "parsing") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }
                }

                uiState.errorMessage?.let { err ->
                    item(key = "error") {
                        CleanErrorBox(
                            message = err,
                            onRetry = null,
                            modifier = Modifier.testTag("bulk_import_error"),
                        )
                    }
                }

                uiState.resultSummary?.let { summary ->
                    item(key = "result_summary") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_import_result_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.primaryContainer,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = strings.bulkImportResultTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        String.format(Locale.getDefault(), strings.bulkImportResultCreatedFormat, summary.createdCount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        String.format(Locale.getDefault(), strings.bulkImportResultSkippedFormat, summary.skippedCount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        String.format(Locale.getDefault(), strings.bulkImportResultDuplicatesFormat, summary.duplicateCount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                    if (summary.failedCount > 0) {
                                        Text(
                                            String.format(Locale.getDefault(), strings.bulkImportResultFailedFormat, summary.failedCount),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.error,
                                        )
                                    }
                                }
                                summary.messages.take(10).forEach { msg ->
                                    Text(
                                        text = "• $msg",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.rows.isNotEmpty()) {
                    item(key = "preview_stats_and_submit") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                PreviewStatChip(
                                    text = String.format(Locale.getDefault(), strings.bulkImportSummaryFormat, uiState.rows.size),
                                    containerColor = colorScheme.surfaceContainerHighest,
                                    contentColor = colorScheme.onSurface,
                                )
                                PreviewStatChip(
                                    text = String.format(Locale.getDefault(), strings.bulkImportValidChipFormat, uiState.validRows.size),
                                    containerColor = colorScheme.secondaryContainer,
                                    contentColor = colorScheme.onSecondaryContainer,
                                )
                                if (uiState.invalidCount > 0) {
                                    PreviewStatChip(
                                        text = String.format(Locale.getDefault(), strings.bulkImportInvalidChipFormat, uiState.invalidCount),
                                        containerColor = colorScheme.errorContainer,
                                        contentColor = colorScheme.onErrorContainer,
                                    )
                                }
                                if (uiState.duplicateWarningCount > 0) {
                                    PreviewStatChip(
                                        text = String.format(Locale.getDefault(), strings.bulkImportDuplicateWarningFormat, uiState.duplicateWarningCount),
                                        containerColor = colorScheme.tertiaryContainer,
                                        contentColor = colorScheme.onTertiaryContainer,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = uiState.confirmDuplicates,
                                    onCheckedChange = viewModel::setConfirmDuplicates,
                                    enabled = !uiState.isImporting,
                                    modifier = Modifier.testTag("bulk_import_confirm_duplicates_checkbox"),
                                )
                                Text(
                                    text = strings.bulkImportConfirmDuplicatesLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Button(
                                onClick = { showConfirmDialog = true },
                                enabled = uiState.validRows.isNotEmpty() && !uiState.isImporting,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("bulk_import_submit_button"),
                            ) {
                                if (uiState.isImporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colorScheme.onPrimary,
                                    )
                                } else {
                                    Text(
                                        String.format(
                                            Locale.getDefault(),
                                            strings.bulkImportSubmitButtonFormat,
                                            uiState.validRows.size,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = uiState.rows,
                        key = { it.rowNumber },
                    ) { row ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_import_row_${row.rowNumber}"),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (row.isValid) colorScheme.outlineVariant else colorScheme.error,
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${String.format(Locale.getDefault(), strings.bulkImportRowNumberFormat, row.rowNumber)} • ${row.displayHeadName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = when {
                                            !row.isValid -> Icons.Outlined.ErrorOutline
                                            row.duplicateWarning -> Icons.Outlined.WarningAmber
                                            else -> Icons.Outlined.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            !row.isValid -> colorScheme.error
                                            row.duplicateWarning -> colorScheme.tertiary
                                            else -> colorScheme.primary
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                val meta = listOfNotNull(
                                    row.displayLocation,
                                    row.mobileNumbers.takeIf { it.isNotEmpty() }?.joinToString(", "),
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                if (row.duplicateWarning) {
                                    Text(
                                        text = strings.bulkImportWarnPossibleDuplicate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.tertiary,
                                    )
                                }

                                row.errors.forEach { code ->
                                    val msg = when (code) {
                                        BulkImportErrorCode.MISSING_HEAD_NAME -> strings.bulkImportErrMissingHeadName
                                        BulkImportErrorCode.INVALID_MAP_URL -> strings.bulkImportErrInvalidMapUrl
                                        BulkImportErrorCode.INVALID_MOBILE -> strings.bulkImportErrInvalidMobile
                                    }
                                    Text(
                                        text = "• $msg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.error,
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

@Composable
private fun PreviewStatChip(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
