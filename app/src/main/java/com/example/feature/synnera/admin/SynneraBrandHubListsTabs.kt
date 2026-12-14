package com.example.feature.synnera.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

@Composable
internal fun BrandHubAdminInfoHeader(
    showVisibilityNote: Boolean,
    onPreviewBrandHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showVisibilityNote) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.synneraBrandHubVisibilityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        FilledTonalButton(
            onClick = onPreviewBrandHub,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("synnera_preview_brand_hub_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Visibility,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.synneraPreviewBrandHubButton)
        }
    }
}

// =========================================================================
// 1. DESIGNS TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraDesignsTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onRefresh: () -> Unit,
    onPreviewBrandHub: () -> Unit,
    onSaveDesign: (DesignFormInput, (String?, Boolean) -> Unit) -> Unit,
    onToggleEnabled: (SynneraAdminDesign, Boolean) -> Unit,
    onHideDesign: (SynneraAdminDesign) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showForm by remember { mutableStateOf(false) }
    var editingDesign by remember { mutableStateOf<SynneraAdminDesign?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.designsLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.designsLoading && !uiState.designsLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }
                uiState.designsError != null && uiState.designs.isEmpty() -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        CleanErrorBox(message = uiState.designsError, onRetry = onRefresh)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("synnera_designs_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "designs_header") {
                            BrandHubAdminInfoHeader(
                                showVisibilityNote = true,
                                onPreviewBrandHub = onPreviewBrandHub,
                            )
                        }
                        if (uiState.designsError != null) {
                            item(key = "designs_err") {
                                CleanErrorBox(message = uiState.designsError, onRetry = onRefresh)
                            }
                        }
                        if (uiState.designs.isEmpty()) {
                            item(key = "designs_empty") {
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
                                            imageVector = Icons.Outlined.Palette,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = strings.synneraDesignEmpty,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.designs, key = { it.id.ifBlank { it.hashCode().toString() } }) { design ->
                                DesignItemCard(
                                    design = design,
                                    currentLanguage = currentLanguage,
                                    busy = uiState.actionBusy,
                                    onToggleEnabled = { enabled -> onToggleEnabled(design, enabled) },
                                    onEdit = {
                                        editingDesign = design
                                        showForm = true
                                    },
                                    onHide = { onHideDesign(design) },
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingDesign = null
                showForm = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraDesignAddButton) },
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("synnera_design_add_fab"),
        )
    }

    if (showForm) {
        DesignFormDialog(
            initial = editingDesign,
            busy = uiState.actionBusy,
            onDismiss = { showForm = false },
            onSubmit = { input, cb ->
                onSaveDesign(input) { err, ok ->
                    cb(err)
                    if (ok) showForm = false
                }
            },
        )
    }
}

@Composable
private fun DesignItemCard(
    design: SynneraAdminDesign,
    currentLanguage: AppLanguage,
    busy: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onHide: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val status = SynneraProductStatus.fromRaw(design.status)
    val isPublished = status == SynneraProductStatus.PUBLISHED
    val isVisibleInHub = isPublished && design.isEnabled == true
    val context = LocalContext.current

    var imageLoadFailed by remember(design.imageUrl) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synnera_design_card_${design.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                val safeUrl = design.safeImageUrl
                if (safeUrl != null && !imageLoadFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(safeUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = design.displayTitle(currentLanguage),
                        contentScale = ContentScale.Crop,
                        onError = { imageLoadFailed = true },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.surfaceContainerHigh),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = design.displayTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!design.category.isNullOrBlank()) {
                        Text(
                            text = design.category.trim(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                            maxLines = 1,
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
                            text = "${strings.synneraAdSortOrderLabel}: ${design.sortOrder ?: 100}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Switch(
                    checked = design.isEnabled == true,
                    onCheckedChange = onToggleEnabled,
                    enabled = !busy,
                    modifier = Modifier.testTag("synnera_design_switch_${design.id}"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isVisibleInHub || isPublished || design.isEnabled == true) {
                    OutlinedButton(
                        onClick = onHide,
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_design_hide_${design.id}"),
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
                        .testTag("synnera_design_edit_${design.id}"),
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
private fun DesignFormDialog(
    initial: SynneraAdminDesign?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (DesignFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var imageUrl by remember(initial) { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var titleGu by remember(initial) { mutableStateOf(initial?.titleGu.orEmpty()) }
    var titleEn by remember(initial) { mutableStateOf(initial?.titleEn.orEmpty()) }
    var captionGu by remember(initial) { mutableStateOf(initial?.captionGu.orEmpty()) }
    var captionEn by remember(initial) { mutableStateOf(initial?.captionEn.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category.orEmpty()) }
    var imageAltGu by remember(initial) { mutableStateOf(initial?.imageAltGu.orEmpty()) }
    var imageAltEn by remember(initial) { mutableStateOf(initial?.imageAltEn.orEmpty()) }
    var status by remember(initial) { mutableStateOf(SynneraProductStatus.fromRaw(initial?.status)) }
    var sortOrderText by remember(initial) { mutableStateOf((initial?.sortOrder ?: 100).toString()) }
    var isEnabled by remember(initial) { mutableStateOf(initial?.isEnabled ?: true) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isUploadingImage by remember { mutableStateOf(false) }
    val effectiveBusy = busy || isUploadingImage

    Dialog(
        onDismissRequest = { if (!effectiveBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("synnera_design_form_dialog"),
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
                        text = if (initial == null) strings.synneraDesignCreateTitle else strings.synneraDesignEditTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss, enabled = !effectiveBusy) {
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
                    SynneraImageUploadField(
                        label = strings.synneraDesignImageUrlLabel,
                        imageUrl = imageUrl,
                        onImageUrlChange = { imageUrl = it; formError = null },
                        isFormBusy = busy,
                        isUploading = isUploadingImage,
                        onUploadingChange = { isUploadingImage = it },
                        urlInputTestTag = "synnera_design_image_url",
                        uploadTestTagPrefix = "synnera_design_image",
                    )
                    OutlinedTextField(
                        value = titleGu,
                        onValueChange = { titleGu = it; formError = null },
                        label = { Text(strings.synneraAdTitleGuLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; formError = null },
                        label = { Text(strings.synneraAdTitleEnLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = captionGu,
                        onValueChange = { captionGu = it },
                        label = { Text(strings.synneraDesignCaptionGuLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = captionEn,
                        onValueChange = { captionEn = it },
                        label = { Text(strings.synneraDesignCaptionEnLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.synneraDesignCategoryLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = imageAltGu,
                        onValueChange = { imageAltGu = it },
                        label = { Text(strings.synneraAdImageAltGuLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = imageAltEn,
                        onValueChange = { imageAltEn = it },
                        label = { Text(strings.synneraAdImageAltEnLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SynneraDropdownField(
                        label = strings.synneraCampaignStatusLabel,
                        selectedLabel = status.label(strings),
                        options = SynneraProductStatus.entries.map { it to it.label(strings) },
                        onSelect = { status = it },
                        testTag = "synnera_design_status_dropdown",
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
                    TextButton(onClick = onDismiss, enabled = !effectiveBusy) {
                        Text(strings.businessReportCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val sortVal = sortOrderText.trim().toIntOrNull() ?: 100
                            onSubmit(
                                DesignFormInput(
                                    existingId = initial?.id?.takeIf { it.isNotBlank() },
                                    imageUrl = imageUrl,
                                    titleGu = titleGu,
                                    titleEn = titleEn,
                                    captionGu = captionGu,
                                    captionEn = captionEn,
                                    category = category,
                                    imageAltGu = imageAltGu,
                                    imageAltEn = imageAltEn,
                                    status = status,
                                    sortOrder = sortVal,
                                    isEnabled = isEnabled,
                                ),
                            ) { err -> formError = err }
                        },
                        enabled = !effectiveBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_design_save_button"),
                    ) {
                        Text(strings.synneraActionSave)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. BROCHURES TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraBrochuresTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onRefresh: () -> Unit,
    onPreviewBrandHub: () -> Unit,
    onSaveBrochure: (BrochureFormInput, (String?, Boolean) -> Unit) -> Unit,
    onToggleEnabled: (SynneraAdminBrochure, Boolean) -> Unit,
    onHideBrochure: (SynneraAdminBrochure) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showForm by remember { mutableStateOf(false) }
    var editingBrochure by remember { mutableStateOf<SynneraAdminBrochure?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.brochuresLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.brochuresLoading && !uiState.brochuresLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }
                uiState.brochuresError != null && uiState.brochures.isEmpty() -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        CleanErrorBox(message = uiState.brochuresError, onRetry = onRefresh)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("synnera_brochures_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "brochures_header") {
                            BrandHubAdminInfoHeader(
                                showVisibilityNote = true,
                                onPreviewBrandHub = onPreviewBrandHub,
                            )
                        }
                        if (uiState.brochuresError != null) {
                            item(key = "brochures_err") {
                                CleanErrorBox(message = uiState.brochuresError, onRetry = onRefresh)
                            }
                        }
                        if (uiState.brochures.isEmpty()) {
                            item(key = "brochures_empty") {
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
                                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = strings.synneraBrochureEmpty,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.brochures, key = { it.id.ifBlank { it.hashCode().toString() } }) { brochure ->
                                BrochureItemCard(
                                    brochure = brochure,
                                    currentLanguage = currentLanguage,
                                    busy = uiState.actionBusy,
                                    onToggleEnabled = { enabled -> onToggleEnabled(brochure, enabled) },
                                    onEdit = {
                                        editingBrochure = brochure
                                        showForm = true
                                    },
                                    onHide = { onHideBrochure(brochure) },
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingBrochure = null
                showForm = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraBrochureAddButton) },
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("synnera_brochure_add_fab"),
        )
    }

    if (showForm) {
        BrochureFormDialog(
            initial = editingBrochure,
            busy = uiState.actionBusy,
            onDismiss = { showForm = false },
            onSubmit = { input, cb ->
                onSaveBrochure(input) { err, ok ->
                    cb(err)
                    if (ok) showForm = false
                }
            },
        )
    }
}

@Composable
private fun BrochureItemCard(
    brochure: SynneraAdminBrochure,
    currentLanguage: AppLanguage,
    busy: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onHide: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val status = SynneraProductStatus.fromRaw(brochure.status)
    val isPublished = status == SynneraProductStatus.PUBLISHED
    val langOption = SynneraBrochureLanguage.fromRaw(brochure.language)
    val safeUrl = brochure.safeFileUrl

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synnera_brochure_card_${brochure.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                        text = brochure.displayTitle(currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    brochure.displayDescription(currentLanguage)?.let { desc ->
                        Text(
                            text = desc,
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
                        SynneraStatusBadge(
                            label = langOption.label(strings),
                            containerColor = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        text = "${strings.synneraAdSortOrderLabel}: ${brochure.sortOrder ?: 100}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Switch(
                    checked = brochure.isEnabled == true,
                    onCheckedChange = onToggleEnabled,
                    enabled = !busy,
                    modifier = Modifier.testTag("synnera_brochure_switch_${brochure.id}"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (safeUrl != null) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_brochure_open_${brochure.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.synneraBrochureOpenFileButton)
                    }
                }
                if (isPublished || brochure.isEnabled == true) {
                    OutlinedButton(
                        onClick = onHide,
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_brochure_hide_${brochure.id}"),
                    ) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.synneraActionHide)
                    }
                }
                FilledTonalButton(
                    onClick = onEdit,
                    enabled = !busy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("synnera_brochure_edit_${brochure.id}"),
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
private fun BrochureFormDialog(
    initial: SynneraAdminBrochure?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (BrochureFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var titleEn by remember(initial) { mutableStateOf(initial?.titleEn.orEmpty()) }
    var titleGu by remember(initial) { mutableStateOf(initial?.titleGu.orEmpty()) }
    var descriptionGu by remember(initial) { mutableStateOf(initial?.descriptionGu.orEmpty()) }
    var descriptionEn by remember(initial) { mutableStateOf(initial?.descriptionEn.orEmpty()) }
    var language by remember(initial) { mutableStateOf(SynneraBrochureLanguage.fromRaw(initial?.language)) }
    var fileUrl by remember(initial) { mutableStateOf(initial?.fileUrl.orEmpty()) }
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
                .testTag("synnera_brochure_form_dialog"),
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
                        text = if (initial == null) strings.synneraBrochureCreateTitle else strings.synneraBrochureEditTitle,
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
                        value = titleEn,
                        onValueChange = { titleEn = it; formError = null },
                        label = { Text(strings.synneraBrochureTitleEnLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synnera_brochure_title_en"),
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
                        value = descriptionGu,
                        onValueChange = { descriptionGu = it },
                        label = { Text(strings.synneraProductDescGuLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = descriptionEn,
                        onValueChange = { descriptionEn = it },
                        label = { Text(strings.synneraProductDescEnLabel) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SynneraDropdownField(
                        label = strings.synneraBrochureLanguageLabel,
                        selectedLabel = language.label(strings),
                        options = SynneraBrochureLanguage.entries.map { it to it.label(strings) },
                        onSelect = { language = it },
                        testTag = "synnera_brochure_language_dropdown",
                    )
                    OutlinedTextField(
                        value = fileUrl,
                        onValueChange = { fileUrl = it; formError = null },
                        label = { Text(strings.synneraBrochureFileUrlLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synnera_brochure_file_url"),
                    )
                    SynneraDropdownField(
                        label = strings.synneraCampaignStatusLabel,
                        selectedLabel = status.label(strings),
                        options = SynneraProductStatus.entries.map { it to it.label(strings) },
                        onSelect = { status = it },
                        testTag = "synnera_brochure_status_dropdown",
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
                                BrochureFormInput(
                                    existingId = initial?.id?.takeIf { it.isNotBlank() },
                                    titleEn = titleEn,
                                    titleGu = titleGu,
                                    descriptionGu = descriptionGu,
                                    descriptionEn = descriptionEn,
                                    language = language,
                                    fileUrl = fileUrl,
                                    status = status,
                                    sortOrder = sortVal,
                                    isEnabled = isEnabled,
                                ),
                            ) { err -> formError = err }
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synnera_brochure_save_button"),
                    ) {
                        Text(strings.synneraActionSave)
                    }
                }
            }
        }
    }
}
