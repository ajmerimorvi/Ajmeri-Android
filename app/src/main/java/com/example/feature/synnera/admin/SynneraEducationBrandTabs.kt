package com.example.feature.synnera.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.feature.synnera.parseSynneraHexColor

// =========================================================================
// 3. EDUCATION TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraEducationTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onRefresh: () -> Unit,
    onPreviewBrandHub: () -> Unit,
    onSaveEducation: (EducationFormInput, (String?, Boolean) -> Unit) -> Unit,
    onToggleEnabled: (SynneraAdminEducation, Boolean) -> Unit,
    onHideEducation: (SynneraAdminEducation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showForm by remember { mutableStateOf(false) }
    var editingArticle by remember { mutableStateOf<SynneraAdminEducation?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.educationLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.educationLoading && !uiState.educationLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }
                uiState.educationError != null && uiState.educationArticles.isEmpty() -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        CleanErrorBox(message = uiState.educationError, onRetry = onRefresh)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("synnera_education_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "education_header") {
                            BrandHubAdminInfoHeader(
                                showVisibilityNote = true,
                                onPreviewBrandHub = onPreviewBrandHub,
                            )
                        }
                        if (uiState.educationError != null) {
                            item(key = "education_err") {
                                CleanErrorBox(message = uiState.educationError, onRetry = onRefresh)
                            }
                        }
                        if (uiState.educationArticles.isEmpty()) {
                            item(key = "education_empty") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colorScheme.surfaceContainerLow,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.School,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = strings.synneraEducationEmpty,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.educationArticles, key = { it.id.ifBlank { it.hashCode().toString() } }) { article ->
                                EducationItemCard(
                                    article = article,
                                    currentLanguage = currentLanguage,
                                    busy = uiState.actionBusy,
                                    onToggleEnabled = { enabled -> onToggleEnabled(article, enabled) },
                                    onEdit = {
                                        editingArticle = article
                                        showForm = true
                                    },
                                    onHide = { onHideEducation(article) },
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingArticle = null
                showForm = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraEducationAddButton) },
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("synnera_education_add_fab"),
        )
    }

    if (showForm) {
        EducationFormDialog(
            initial = editingArticle,
            busy = uiState.actionBusy,
            onDismiss = { showForm = false },
            onSubmit = { input, cb ->
                onSaveEducation(input) { err, ok ->
                    cb(err)
                    if (ok) showForm = false
                }
            },
        )
    }
}

@Composable
private fun EducationItemCard(
    article: SynneraAdminEducation,
    currentLanguage: AppLanguage,
    busy: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onHide: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val status = SynneraProductStatus.fromRaw(article.status)
    val isPublished = status == SynneraProductStatus.PUBLISHED

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synnera_education_card_${article.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = article.displayTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!article.slug.isNullOrBlank()) {
                        Text(
                            text = article.slug.trim(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    article.displayBody(currentLanguage)?.let { body ->
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SynneraStatusBadge(
                            label = status.label(strings),
                            containerColor = if (isPublished) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                            contentColor = if (isPublished) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${strings.synneraAdSortOrderLabel}: ${article.sortOrder ?: 100}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Switch(
                    checked = article.isEnabled == true,
                    onCheckedChange = onToggleEnabled,
                    enabled = !busy,
                    modifier = Modifier.testTag("synnera_education_switch_${article.id}"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isPublished || article.isEnabled == true) {
                    OutlinedButton(
                        onClick = onHide,
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_education_hide_${article.id}"),
                    ) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.synneraActionHide)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                FilledTonalButton(
                    onClick = onEdit,
                    enabled = !busy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("synnera_education_edit_${article.id}"),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.synneraActionEdit)
                }
            }
        }
    }
}

@Composable
private fun EducationFormDialog(
    initial: SynneraAdminEducation?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (EducationFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var slug by remember(initial) { mutableStateOf(initial?.slug.orEmpty()) }
    var titleEn by remember(initial) { mutableStateOf(initial?.titleEn.orEmpty()) }
    var titleGu by remember(initial) { mutableStateOf(initial?.titleGu.orEmpty()) }
    var bodyGu by remember(initial) { mutableStateOf(initial?.bodyGu.orEmpty()) }
    var bodyEn by remember(initial) { mutableStateOf(initial?.bodyEn.orEmpty()) }
    var status by remember(initial) { mutableStateOf(SynneraProductStatus.fromRaw(initial?.status)) }
    var sortOrderText by remember(initial) { mutableStateOf((initial?.sortOrder ?: 100).toString()) }
    var isEnabled by remember(initial) { mutableStateOf(initial?.isEnabled ?: true) }
    var formError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("synnera_education_form_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initial == null) strings.synneraEducationCreateTitle else strings.synneraEducationEditTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss, enabled = !busy) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.businessReportCancel)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!formError.isNullOrBlank()) {
                        CleanErrorBox(message = formError!!, onRetry = null)
                    }
                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it.lowercase(); formError = null },
                        label = { Text(strings.synneraEducationSlugLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synnera_education_slug"),
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; formError = null },
                        label = { Text(strings.synneraBrochureTitleEnLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synnera_education_title_en"),
                    )
                    OutlinedTextField(
                        value = titleGu,
                        onValueChange = { titleGu = it },
                        label = { Text(strings.synneraBrochureTitleGuLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bodyGu,
                        onValueChange = { bodyGu = it },
                        label = { Text(strings.synneraEducationBodyGuLabel) },
                        minLines = 4,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bodyEn,
                        onValueChange = { bodyEn = it },
                        label = { Text(strings.synneraEducationBodyEnLabel) },
                        minLines = 4,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SynneraDropdownField(
                        label = strings.synneraCampaignStatusLabel,
                        selectedLabel = status.label(strings),
                        options = SynneraProductStatus.entries.map { it to it.label(strings) },
                        onSelect = { status = it },
                        testTag = "synnera_education_status_dropdown",
                    )
                    OutlinedTextField(
                        value = sortOrderText,
                        onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text(strings.synneraAdSortOrderLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.synneraCampaignEnabledLabel, style = MaterialTheme.typography.titleSmall)
                        Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, enabled = !busy) {
                        Text(strings.businessReportCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val sortVal = sortOrderText.trim().toIntOrNull() ?: 100
                            onSubmit(
                                EducationFormInput(
                                    existingId = initial?.id?.takeIf { it.isNotBlank() },
                                    slug = slug,
                                    titleEn = titleEn,
                                    titleGu = titleGu,
                                    bodyGu = bodyGu,
                                    bodyEn = bodyEn,
                                    status = status,
                                    sortOrder = sortVal,
                                    isEnabled = isEnabled,
                                ),
                            ) { err -> formError = err }
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_education_save_button"),
                    ) {
                        Text(strings.synneraActionSave)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. BRAND SETTINGS TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraBrandTab(
    uiState: SynneraAdminUiState,
    onRefresh: () -> Unit,
    onPreviewBrandHub: () -> Unit,
    onSaveSetting: (SynneraBrandSettingKey, String, String) -> Unit,
    onClearCardFeedback: (SynneraBrandSettingKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    PullToRefreshBox(
        isRefreshing = uiState.brandLoading,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            uiState.brandLoading && !uiState.brandLoaded -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }
            uiState.brandError != null && uiState.brandSettings.isEmpty() -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    CleanErrorBox(message = uiState.brandError, onRetry = onRefresh)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("synnera_brand_settings_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "brand_header") {
                        BrandHubAdminInfoHeader(
                            showVisibilityNote = false,
                            onPreviewBrandHub = onPreviewBrandHub,
                        )
                    }
                    if (uiState.brandError != null) {
                        item(key = "brand_err") {
                            CleanErrorBox(message = uiState.brandError, onRetry = onRefresh)
                        }
                    }
                    items(SynneraBrandSettingKey.entries, key = { it.dbKey }) { key ->
                        val row = uiState.brandSettings[key.dbKey]
                        BrandSettingCard(
                            settingKey = key,
                            row = row,
                            isSaving = uiState.brandSavingKey == key.dbKey,
                            anySaving = uiState.brandSavingKey != null,
                            isSaved = uiState.brandSavedKeys.contains(key.dbKey),
                            errorMessage = uiState.brandCardErrors[key.dbKey],
                            onFieldEdited = { onClearCardFeedback(key) },
                            onSave = { valEn, valGu -> onSaveSetting(key, valEn, valGu) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandSettingCard(
    settingKey: SynneraBrandSettingKey,
    row: SynneraBrandSettingRow?,
    isSaving: Boolean,
    anySaving: Boolean,
    isSaved: Boolean,
    errorMessage: String?,
    onFieldEdited: () -> Unit,
    onSave: (valueEn: String, valueGu: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var valueEn by remember(settingKey.dbKey, row?.updatedAt, row?.valueEn, row?.valueGu) {
        val initial = row?.valueEn?.takeIf { it.isNotEmpty() }
            ?: if (!settingKey.isBilingual) row?.valueGu.orEmpty() else ""
        mutableStateOf(initial)
    }
    var valueGu by remember(settingKey.dbKey, row?.updatedAt, row?.valueGu) {
        mutableStateOf(row?.valueGu.orEmpty())
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synnera_brand_card_${settingKey.dbKey}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settingKey.label(strings),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = settingKey.dbKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                if (isSaved) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("synnera_brand_saved_${settingKey.dbKey}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.synneraBrandCardSaved,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            if (settingKey.isBilingual) {
                OutlinedTextField(
                    value = valueEn,
                    onValueChange = {
                        valueEn = it
                        onFieldEdited()
                    },
                    label = { Text(strings.synneraBrandValueEnLabel) },
                    singleLine = !settingKey.isMultiline,
                    minLines = if (settingKey.isMultiline) 3 else 1,
                    maxLines = if (settingKey.isMultiline) 8 else 1,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("synnera_brand_input_en_${settingKey.dbKey}"),
                )
                OutlinedTextField(
                    value = valueGu,
                    onValueChange = {
                        valueGu = it
                        onFieldEdited()
                    },
                    label = { Text(strings.synneraBrandValueGuLabel) },
                    singleLine = !settingKey.isMultiline,
                    minLines = if (settingKey.isMultiline) 3 else 1,
                    maxLines = if (settingKey.isMultiline) 8 else 1,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("synnera_brand_input_gu_${settingKey.dbKey}"),
                )
            } else {
                val keyboardType = when (settingKey) {
                    SynneraBrandSettingKey.WHATSAPP -> KeyboardType.Number
                    SynneraBrandSettingKey.PHONE -> KeyboardType.Phone
                    SynneraBrandSettingKey.WEBSITE -> KeyboardType.Uri
                    else -> KeyboardType.Text
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = valueEn,
                        onValueChange = {
                            valueEn = it
                            onFieldEdited()
                        },
                        label = { Text(settingKey.label(strings)) },
                        placeholder = if (settingKey.isHexColor) {
                            { Text(if (settingKey == SynneraBrandSettingKey.PRIMARY_COLOR) "#330066" else "#FFD700") }
                        } else {
                            null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("synnera_brand_input_${settingKey.dbKey}"),
                    )
                    if (settingKey.isHexColor) {
                        val swatchColor = parseSynneraHexColor(
                            raw = valueEn.trim(),
                            fallback = colorScheme.surfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(swatchColor)
                                .border(1.5.dp, colorScheme.outline, RoundedCornerShape(10.dp))
                                .testTag("synnera_brand_swatch_${settingKey.dbKey}"),
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                CleanErrorBox(
                    message = errorMessage,
                    onRetry = null,
                    modifier = Modifier.testTag("synnera_brand_error_${settingKey.dbKey}"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onSave(valueEn, valueGu) },
                    enabled = !anySaving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("synnera_brand_save_${settingKey.dbKey}"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(strings.synneraActionSave)
                }
            }
        }
    }
}
