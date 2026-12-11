package com.example.feature.more

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

@Composable
internal fun TrustAidFormSection(
    form: AidApplyFormState,
    maxAmountLimit: Double?,
    onRelationSelected: (AidRelationOption) -> Unit,
    onStudentNameChanged: (String) -> Unit,
    onCourseChanged: (String) -> Unit,
    onAcademicYearChanged: (String) -> Unit,
    onInstitutionChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onPurposeSelected: (AidPurposeOption) -> Unit,
    onNeedStatementChanged: (String) -> Unit,
    onFamilyIncomeSelected: (AidIncomeOption) -> Unit,
    onContactPhoneChanged: (String) -> Unit,
    onPayeeDetailsChanged: (String) -> Unit,
    onAddDocumentRow: () -> Unit,
    onRemoveDocumentRow: (String) -> Unit,
    onUpdateDocumentType: (String, AidDocumentTypeOption) -> Unit,
    onAttachDocumentFile: (localId: String, fileName: String, mimeType: String?, bytes: ByteArray) -> Unit,
    onDocumentPickError: (String) -> Unit,
    onDeclarationChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickingForDocId by remember { mutableStateOf<String?>(null) }
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val targetDocId = pickingForDocId
        pickingForDocId = null
        if (uri == null || targetDocId == null) return@rememberLauncherForActivityResult

        scope.launch {
            val readResult = withContext(Dispatchers.IO) {
                readBoundedDocumentFromUri(context, uri, AID_MAX_DOCUMENT_BYTES)
            }
            when (readResult) {
                is DocumentReadResult.Success -> {
                    onAttachDocumentFile(
                        targetDocId,
                        readResult.fileName,
                        readResult.mimeType,
                        readResult.bytes,
                    )
                }

                DocumentReadResult.TooLarge -> onDocumentPickError(strings.trustAidErrFileTooLarge)
                DocumentReadResult.Unreadable -> onDocumentPickError(strings.trustAidErrFileUnreadable)
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_aid_form_card"),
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
                text = strings.trustAidFormTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            AidEnumDropdownField(
                label = strings.trustAidRelationLabel,
                selectedLabel = form.relation.label(strings),
                options = AidRelationOption.entries,
                optionLabel = { it.label(strings) },
                isSelected = { it == form.relation },
                onSelected = onRelationSelected,
                enabled = !form.isSubmitting,
                testTag = "trust_aid_relation_dropdown",
            )

            OutlinedTextField(
                value = form.studentName,
                onValueChange = onStudentNameChanged,
                label = { Text(strings.trustAidStudentNameLabel) },
                singleLine = true,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_student_name_input"),
            )

            OutlinedTextField(
                value = form.course,
                onValueChange = onCourseChanged,
                label = { Text(strings.trustAidCourseLabel) },
                singleLine = true,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_course_input"),
            )

            OutlinedTextField(
                value = form.academicYear,
                onValueChange = onAcademicYearChanged,
                label = { Text(strings.trustAidAcademicYearLabel) },
                singleLine = true,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_year_input"),
            )

            OutlinedTextField(
                value = form.institution,
                onValueChange = onInstitutionChanged,
                label = { Text(strings.trustAidInstitutionLabel) },
                singleLine = true,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_institution_input"),
            )

            OutlinedTextField(
                value = form.amountInput,
                onValueChange = onAmountChanged,
                label = { Text(strings.trustAidAmountNeededLabel) },
                prefix = { Text("₹ ") },
                supportingText = maxAmountLimit?.let { max ->
                    {
                        Text(
                            String.format(
                                Locale.getDefault(),
                                strings.trustAidMaxAmountHintFormat,
                                formatIndianRupees(max),
                            ),
                        )
                    }
                },
                singleLine = true,
                enabled = !form.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_amount_input"),
            )

            AidEnumDropdownField(
                label = strings.trustAidPurposeLabel,
                selectedLabel = form.purpose.label(strings),
                options = AidPurposeOption.entries,
                optionLabel = { it.label(strings) },
                isSelected = { it == form.purpose },
                onSelected = onPurposeSelected,
                enabled = !form.isSubmitting,
                testTag = "trust_aid_purpose_dropdown",
            )

            OutlinedTextField(
                value = form.needStatement,
                onValueChange = onNeedStatementChanged,
                label = { Text(strings.trustAidNeedStatementLabel) },
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.trustAidNeedStatementHint)
                        Text("${form.needStatement.trim().length} / 2000")
                    }
                },
                minLines = 4,
                maxLines = 8,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_need_statement_input"),
            )

            AidEnumDropdownField(
                label = strings.trustAidFamilyIncomeLabel,
                selectedLabel = form.familyIncome.label(strings),
                options = AidIncomeOption.entries,
                optionLabel = { it.label(strings) },
                isSelected = { it == form.familyIncome },
                onSelected = onFamilyIncomeSelected,
                enabled = !form.isSubmitting,
                testTag = "trust_aid_income_dropdown",
            )

            OutlinedTextField(
                value = form.contactPhone,
                onValueChange = onContactPhoneChanged,
                label = { Text(strings.trustAidContactPhoneLabel) },
                singleLine = true,
                enabled = !form.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_phone_input"),
            )

            OutlinedTextField(
                value = form.payeeDetails,
                onValueChange = onPayeeDetailsChanged,
                label = { Text(strings.trustAidPayeeDetailsLabel) },
                minLines = 2,
                maxLines = 5,
                enabled = !form.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_aid_payee_input"),
            )

            // Supporting documents (up to 5 rows, PDF or image, max 5 MB each)
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.trustAidDocumentsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = strings.trustAidDocumentsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )

                form.documents.forEachIndexed { index, doc ->
                    AidDocumentRowCard(
                        doc = doc,
                        enabled = !form.isSubmitting,
                        onTypeSelected = { onUpdateDocumentType(doc.localId, it) },
                        onChooseFile = {
                            pickingForDocId = doc.localId
                            documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                        },
                        onRemove = { onRemoveDocumentRow(doc.localId) },
                        testTagPrefix = "trust_aid_doc_$index",
                    )
                }

                if (form.documentError != null) {
                    Text(
                        text = form.documentError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                        modifier = Modifier.testTag("trust_aid_doc_error"),
                    )
                }

                if (form.documents.size < AID_MAX_DOCUMENT_ROWS) {
                    OutlinedButton(
                        onClick = onAddDocumentRow,
                        enabled = !form.isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("trust_aid_add_doc_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.trustAidAddDocumentButton)
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Required truthfulness declaration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !form.isSubmitting) {
                        onDeclarationChanged(!form.declarationAccepted)
                    }
                    .testTag("trust_aid_declaration_row"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = form.declarationAccepted,
                    onCheckedChange = onDeclarationChanged,
                    enabled = !form.isSubmitting,
                    modifier = Modifier.testTag("trust_aid_declaration_checkbox"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.trustAidDeclarationText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                )
            }

            if (form.validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.errorContainer,
                ) {
                    Text(
                        text = form.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("trust_aid_validation_error"),
                    )
                }
            }

            if (form.submitError != null) {
                CleanErrorBox(
                    message = form.submitError,
                    onRetry = onSubmit,
                    modifier = Modifier.testTag("trust_aid_submit_error"),
                )
            }

            Button(
                onClick = onSubmit,
                enabled = !form.isSubmitting && form.declarationAccepted,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trust_aid_submit_button"),
            ) {
                if (form.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.trustAidSubmitting)
                } else {
                    Text(strings.trustAidSubmitButton)
                }
            }
        }
    }
}

@Composable
private fun AidDocumentRowCard(
    doc: PendingAidDocument,
    enabled: Boolean,
    onTypeSelected: (AidDocumentTypeOption) -> Unit,
    onChooseFile: () -> Unit,
    onRemove: () -> Unit,
    testTagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AidEnumDropdownField(
                        label = strings.trustAidDocumentsTitle,
                        selectedLabel = doc.docType.label(strings),
                        options = AidDocumentTypeOption.entries,
                        optionLabel = { it.label(strings) },
                        isSelected = { it == doc.docType },
                        onSelected = onTypeSelected,
                        enabled = enabled,
                        testTag = "${testTagPrefix}_type",
                    )
                }
                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier.testTag("${testTagPrefix}_remove"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = colorScheme.error,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (doc.hasFile) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = doc.fileName ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = doc.formattedSize(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                OutlinedButton(
                    onClick = onChooseFile,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("${testTagPrefix}_pick_file"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.trustAidChooseFileButton,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> AidEnumDropdownField(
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
                .clickable(enabled = enabled) { expanded = true }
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

private sealed interface DocumentReadResult {
    data class Success(
        val fileName: String,
        val mimeType: String?,
        val bytes: ByteArray,
    ) : DocumentReadResult

    data object TooLarge : DocumentReadResult
    data object Unreadable : DocumentReadResult
}

/**
 * Reads a user-picked SAF document with a hard byte cap ([maxBytes]) so oversized files
 * are rejected safely without loading unbounded bytes into memory.
 */
private fun readBoundedDocumentFromUri(
    context: Context,
    uri: Uri,
    maxBytes: Long,
): DocumentReadResult {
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
        return DocumentReadResult.TooLarge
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
                if (total > maxBytes) {
                    return DocumentReadResult.TooLarge
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: return DocumentReadResult.Unreadable
    } catch (_: Exception) {
        return DocumentReadResult.Unreadable
    }

    if (bytes.isEmpty()) return DocumentReadResult.Unreadable
    val safeName = displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: if (mimeType?.contains("pdf", ignoreCase = true) == true) "document.pdf" else "document.jpg"
    return DocumentReadResult.Success(
        fileName = safeName,
        mimeType = mimeType,
        bytes = bytes,
    )
}
