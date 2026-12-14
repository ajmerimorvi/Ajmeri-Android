package com.example.feature.synnera.admin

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.config.SupabaseClientProvider
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.admin.OptionalIsoDateField
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private val prettyJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}

fun parsePlacementSettingsJsonObject(raw: String): JsonObject? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val parsed = runCatching {
        SupabaseClientProvider.appJson.parseToJsonElement(trimmed)
    }.getOrNull() ?: return null
    return parsed as? JsonObject
}

// =========================================================================
// 1. PRODUCTS TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraProductsTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onRefresh: () -> Unit,
    onSaveProduct: (ProductFormInput, (String?, Boolean) -> Unit) -> Unit,
    onToggleEnabled: (SynneraAdminProduct, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    var editingProduct by remember { mutableStateOf<SynneraAdminProduct?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }

    if (showFormDialog) {
        ProductFormDialog(
            editingProduct = editingProduct,
            isBusy = uiState.actionBusy,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, onResult ->
                onSaveProduct(input) { err, ok ->
                    if (ok) showFormDialog = false
                    onResult(err)
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.productsLoading && uiState.productsLoaded,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.productsLoading && !uiState.productsLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }

                uiState.productsError != null && uiState.products.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        CleanErrorBox(
                            message = uiState.productsError,
                            onRetry = onRefresh,
                            modifier = Modifier.testTag("products_error"),
                        )
                    }
                }

                uiState.products.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = strings.synneraProductEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("products_empty"),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("products_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.productsError != null) {
                            item(key = "prod_err") {
                                CleanErrorBox(message = uiState.productsError, onRetry = onRefresh)
                            }
                        }
                        items(uiState.products, key = { it.id }) { product ->
                            val statusEnum = SynneraProductStatus.fromRaw(product.status)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("product_card_${product.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colorScheme.surfaceContainerHighest),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            val img = product.safeImageUrl
                                            if (img != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(img)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = product.displayName(currentLanguage),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Inventory2,
                                                    contentDescription = null,
                                                    tint = colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = product.displayName(currentLanguage),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                product.category?.takeIf { it.isNotBlank() }?.let { cat ->
                                                    Text(
                                                        text = cat,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                SynneraStatusBadge(
                                                    label = statusEnum.label(strings),
                                                    containerColor = if (statusEnum == SynneraProductStatus.PUBLISHED) {
                                                        colorScheme.primaryContainer
                                                    } else {
                                                        colorScheme.surfaceVariant
                                                    },
                                                    contentColor = if (statusEnum == SynneraProductStatus.PUBLISHED) {
                                                        colorScheme.onPrimaryContainer
                                                    } else {
                                                        colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = product.isEnabled == true,
                                            onCheckedChange = { checked -> onToggleEnabled(product, checked) },
                                            enabled = !uiState.actionBusy,
                                            modifier = Modifier.testTag("product_switch_${product.id}"),
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${product.slug.orEmpty()} • #${product.sortOrder ?: 100}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                editingProduct = product
                                                showFormDialog = true
                                            },
                                            enabled = !uiState.actionBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("product_edit_${product.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.synneraActionEdit)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingProduct = null
                showFormDialog = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraProductAddButton) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("products_fab"),
        )
    }
}

@Composable
private fun ProductFormDialog(
    editingProduct: SynneraAdminProduct?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ProductFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var slug by remember(editingProduct) { mutableStateOf(editingProduct?.slug.orEmpty()) }
    var nameEn by remember(editingProduct) { mutableStateOf(editingProduct?.nameEn.orEmpty()) }
    var nameGu by remember(editingProduct) { mutableStateOf(editingProduct?.nameGu.orEmpty()) }
    var category by remember(editingProduct) { mutableStateOf(editingProduct?.category.orEmpty()) }
    var descGu by remember(editingProduct) { mutableStateOf(editingProduct?.descriptionGu.orEmpty()) }
    var descEn by remember(editingProduct) { mutableStateOf(editingProduct?.descriptionEn.orEmpty()) }
    var primaryImageUrl by remember(editingProduct) { mutableStateOf(editingProduct?.primaryImageUrl.orEmpty()) }
    var productUrl by remember(editingProduct) { mutableStateOf(editingProduct?.productUrl.orEmpty()) }
    var status by remember(editingProduct) { mutableStateOf(SynneraProductStatus.fromRaw(editingProduct?.status)) }
    var sortOrderText by remember(editingProduct) { mutableStateOf((editingProduct?.sortOrder ?: 100).toString()) }
    var isEnabled by remember(editingProduct) { mutableStateOf(editingProduct?.isEnabled ?: true) }
    var specRows by remember(editingProduct) {
        mutableStateOf(editingProduct?.specRows()?.takeIf { it.isNotEmpty() } ?: listOf("" to ""))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isUploadingImage by remember { mutableStateOf(false) }
    val effectiveBusy = isBusy || isUploadingImage

    Dialog(
        onDismissRequest = { if (!effectiveBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("product_form_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (editingProduct == null) strings.synneraProductCreateTitle else strings.synneraProductEditTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (!effectiveBusy) onDismiss() }) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.businessReportCancel)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it.lowercase(); errorMessage = null },
                        label = { Text("${strings.synneraCampaignSlugLabel} *") },
                        placeholder = { Text(strings.synneraCampaignSlugHint) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("product_slug_input"),
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it; errorMessage = null },
                        label = { Text(strings.synneraProductNameEnLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("product_name_en_input"),
                    )
                    OutlinedTextField(
                        value = nameGu,
                        onValueChange = { nameGu = it },
                        label = { Text(strings.synneraProductNameGuLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it; errorMessage = null },
                        label = { Text(strings.synneraProductCategoryLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("product_category_input"),
                    )
                    OutlinedTextField(
                        value = descGu,
                        onValueChange = { descGu = it },
                        label = { Text(strings.synneraProductDescGuLabel) },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = descEn,
                        onValueChange = { descEn = it },
                        label = { Text(strings.synneraProductDescEnLabel) },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SynneraImageUploadField(
                        label = strings.synneraProductImageUrlLabel,
                        imageUrl = primaryImageUrl,
                        onImageUrlChange = { primaryImageUrl = it; errorMessage = null },
                        isFormBusy = isBusy,
                        isUploading = isUploadingImage,
                        onUploadingChange = { isUploadingImage = it },
                        urlInputTestTag = "product_primary_image_url",
                        uploadTestTagPrefix = "product_image",
                    )
                    OutlinedTextField(
                        value = productUrl,
                        onValueChange = { productUrl = it; errorMessage = null },
                        label = { Text(strings.synneraProductUrlLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SynneraDropdownField(
                        label = strings.synneraCampaignStatusLabel,
                        selectedLabel = status.label(strings),
                        options = SynneraProductStatus.entries.map { it to it.label(strings) },
                        onSelect = { status = it },
                        enabled = !isBusy,
                        testTag = "product_status_dropdown",
                    )

                    OutlinedTextField(
                        value = sortOrderText,
                        onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text(strings.synneraAdSortOrderLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = strings.synneraCampaignEnabledLabel, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = isEnabled, onCheckedChange = { isEnabled = it }, enabled = !isBusy)
                    }

                    // Key/Value Specifications editor
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.synneraProductSpecsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurface,
                            )
                            TextButton(
                                onClick = { specRows = specRows + ("" to "") },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("product_add_spec_row"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.synneraActionAddSpecRow)
                            }
                        }

                        specRows.forEachIndexed { idx, (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = k,
                                    onValueChange = { newK ->
                                        specRows = specRows.toMutableList().also { it[idx] = newK to v }
                                    },
                                    placeholder = { Text(strings.synneraProductSpecKeyLabel, maxLines = 1) },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = v,
                                    onValueChange = { newV ->
                                        specRows = specRows.toMutableList().also { it[idx] = k to newV }
                                    },
                                    placeholder = { Text(strings.synneraProductSpecValueLabel, maxLines = 1) },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        specRows = specRows.toMutableList().also { it.removeAt(idx) }
                                    },
                                    enabled = !isBusy,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.personDateClearCd,
                                        tint = colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("product_form_error"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !effectiveBusy) {
                        Text(strings.businessReportCancel)
                    }
                    Button(
                        onClick = {
                            onSubmit(
                                ProductFormInput(
                                    existingId = editingProduct?.id,
                                    slug = slug,
                                    nameEn = nameEn,
                                    nameGu = nameGu,
                                    category = category,
                                    descriptionGu = descGu,
                                    descriptionEn = descEn,
                                    primaryImageUrl = primaryImageUrl,
                                    productUrl = productUrl,
                                    status = status,
                                    sortOrder = sortOrderText.toIntOrNull() ?: 100,
                                    isEnabled = isEnabled,
                                    specRows = specRows,
                                ),
                            ) { err -> errorMessage = err }
                        },
                        enabled = !effectiveBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("product_save_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colorScheme.onPrimary)
                        } else {
                            Text(strings.synneraActionSave)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. PLACEMENTS TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraPlacementsTab(
    uiState: SynneraAdminUiState,
    onRefresh: () -> Unit,
    onSavePlacement: (
        placementKey: String,
        isEnabled: Boolean,
        sortOrder: Int,
        settings: JsonObject?,
        onComplete: ((String?, Boolean) -> Unit)?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var pendingDisable by remember { mutableStateOf<Triple<String, Int, JsonObject?>?>(null) }
    var editingJsonTarget by remember { mutableStateOf<SynneraPlacementSetting?>(null) }

    val disableConfirm = pendingDisable
    if (disableConfirm != null) {
        AlertDialog(
            onDismissRequest = { pendingDisable = null },
            title = { Text(strings.synneraPlacementDisableTitle) },
            text = { Text(strings.synneraPlacementDisableMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDisable = null
                        onSavePlacement(disableConfirm.first, false, disableConfirm.second, disableConfirm.third, null)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("placement_disable_confirm"),
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisable = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    val jsonTarget = editingJsonTarget
    if (jsonTarget != null) {
        val initialText = remember(jsonTarget.placementKey, jsonTarget.settings) {
            jsonTarget.settings?.let { prettyJson.encodeToString(JsonObject.serializer(), it) } ?: "{}"
        }
        var jsonText by remember(jsonTarget.placementKey, jsonTarget.settings) { mutableStateOf(initialText) }
        var jsonError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!uiState.actionBusy) editingJsonTarget = null },
            title = {
                Text(
                    "${SynneraPlacementOption.labelForKey(jsonTarget.placementKey, strings)} — ${strings.synneraPlacementSettingsJsonLabel}",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = { jsonText = it; jsonError = null },
                        minLines = 5,
                        maxLines = 12,
                        enabled = !uiState.actionBusy,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("placement_json_input"),
                    )
                    if (jsonError != null) {
                        Text(
                            text = jsonError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = jsonText.trim()
                        val changed = trimmed != initialText.trim()
                        val parsedObj = if (!changed) {
                            null
                        } else {
                            parsePlacementSettingsJsonObject(trimmed) ?: run {
                                jsonError = strings.synneraErrInvalidJson
                                return@Button
                            }
                        }
                        onSavePlacement(
                            jsonTarget.placementKey,
                            jsonTarget.isEnabled == true,
                            jsonTarget.sortOrder ?: 100,
                            parsedObj,
                        ) { err, ok ->
                            if (ok) editingJsonTarget = null else jsonError = err
                        }
                    },
                    enabled = !uiState.actionBusy,
                    modifier = Modifier.testTag("placement_json_save"),
                ) {
                    Text(strings.synneraActionSave)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingJsonTarget = null },
                    enabled = !uiState.actionBusy,
                ) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState.placementsLoading && uiState.placementsLoaded,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            uiState.placementsLoading && !uiState.placementsLoaded -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.placementsError != null && uiState.placements.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    CleanErrorBox(
                        message = uiState.placementsError,
                        onRetry = onRefresh,
                        modifier = Modifier.testTag("placements_error"),
                    )
                }
            }

            uiState.placements.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.synneraPlacementEmpty,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("placements_empty"),
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("placements_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.placementsError != null) {
                        item(key = "place_err") {
                            CleanErrorBox(message = uiState.placementsError, onRetry = onRefresh)
                        }
                    }
                    items(uiState.placements, key = { it.placementKey }) { setting ->
                        var sortOrderText by remember(setting.placementKey, setting.sortOrder) {
                            mutableStateOf((setting.sortOrder ?: 100).toString())
                        }
                        val readOnlyJson = remember(setting.settings) {
                            setting.settings?.toString() ?: "{}"
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("placement_card_${setting.placementKey}"),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = SynneraPlacementOption.labelForKey(setting.placementKey, strings),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colorScheme.onSurface,
                                        )
                                        Text(
                                            text = setting.placementKey,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.primary,
                                        )
                                    }
                                    Switch(
                                        checked = setting.isEnabled == true,
                                        onCheckedChange = { checked ->
                                            val currentSort = sortOrderText.toIntOrNull() ?: (setting.sortOrder ?: 100)
                                            if (!checked) {
                                                pendingDisable = Triple(setting.placementKey, currentSort, null)
                                            } else {
                                                onSavePlacement(setting.placementKey, true, currentSort, null, null)
                                            }
                                        },
                                        enabled = !uiState.actionBusy,
                                        modifier = Modifier.testTag("placement_switch_${setting.placementKey}"),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = sortOrderText,
                                        onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                        label = { Text(strings.synneraAdSortOrderLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        enabled = !uiState.actionBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val newSort = sortOrderText.toIntOrNull() ?: (setting.sortOrder ?: 100)
                                            onSavePlacement(
                                                setting.placementKey,
                                                setting.isEnabled == true,
                                                newSort,
                                                null,
                                                null,
                                            )
                                        },
                                        enabled = !uiState.actionBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(50.dp).testTag("placement_save_sort_${setting.placementKey}"),
                                    ) {
                                        Text(strings.synneraActionSave)
                                    }
                                }

                                // Read-only JSON preview + Edit JSON button
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surface,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = strings.synneraPlacementSettingsJsonLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                            TextButton(
                                                onClick = { editingJsonTarget = setting },
                                                enabled = !uiState.actionBusy,
                                                modifier = Modifier.testTag("placement_edit_json_${setting.placementKey}"),
                                            ) {
                                                Text(strings.synneraPlacementEditJsonAction)
                                            }
                                        }
                                        Text(
                                            text = readOnlyJson,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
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
}

// =========================================================================
// 3. ANALYTICS TAB
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraAnalyticsTab(
    uiState: SynneraAdminUiState,
    onSelectCampaign: (String?) -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val selectedCampaignLabel = uiState.analyticsCampaignId?.let { id ->
        uiState.allCampaigns.firstOrNull { it.id == id }?.let { c ->
            "${c.name.orEmpty()} (${c.slug.orEmpty()})"
        }
    } ?: strings.synneraAnalyticsAllCampaigns

    val campaignOptions: List<Pair<String?, String>> = buildList {
        add(null to strings.synneraAnalyticsAllCampaigns)
        uiState.allCampaigns.forEach { c ->
            add(c.id to "${c.name.orEmpty()} (${c.slug.orEmpty()})")
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.analyticsLoading && uiState.analyticsLoaded,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("analytics_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "analytics_filters") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SynneraDropdownField(
                            label = strings.synneraAnalyticsCampaignLabel,
                            selectedLabel = selectedCampaignLabel,
                            options = campaignOptions,
                            onSelect = onSelectCampaign,
                            testTag = "analytics_campaign_dropdown",
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OptionalIsoDateField(
                                label = strings.synneraAnalyticsFromDate,
                                value = uiState.analyticsFromDate,
                                onValueSelected = onFromDateChange,
                                modifier = Modifier.weight(1f),
                                testTag = "analytics_from_date",
                            )
                            OptionalIsoDateField(
                                label = strings.synneraAnalyticsToDate,
                                value = uiState.analyticsToDate,
                                onValueSelected = onToDateChange,
                                modifier = Modifier.weight(1f),
                                testTag = "analytics_to_date",
                            )
                        }

                        FilledTonalButton(
                            onClick = onRefresh,
                            enabled = !uiState.analyticsLoading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("analytics_refresh_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.synneraActionRefresh)
                        }
                    }
                }
            }

            when {
                uiState.analyticsLoading && !uiState.analyticsLoaded -> {
                    item(key = "analytics_loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }
                }

                uiState.analyticsError != null -> {
                    item(key = "analytics_error") {
                        CleanErrorBox(
                            message = uiState.analyticsError,
                            onRetry = onRefresh,
                            modifier = Modifier.testTag("analytics_error"),
                        )
                    }
                }

                else -> when (val view = uiState.analyticsView) {
                    SynneraAnalyticsView.Empty -> {
                        item(key = "analytics_empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Analytics,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = strings.synneraAnalyticsEmpty,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("analytics_empty"),
                                    )
                                }
                            }
                        }
                    }

                    is SynneraAnalyticsView.KeyValueCards -> {
                        val pairs = view.items.chunked(2)
                        items(pairs.size, key = { "kv_row_$it" }) { rowIdx ->
                            val rowItems = pairs[rowIdx]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { (label, value) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(16.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colorScheme.primary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    is SynneraAnalyticsView.RowCards -> {
                        items(view.rows.size, key = { "row_card_$it" }) { idx ->
                            val fields = view.rows[idx]
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    fields.forEachIndexed { fieldIdx, (label, value) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colorScheme.onSurface,
                                            )
                                        }
                                        if (fieldIdx < fields.lastIndex) {
                                            HorizontalDivider(
                                                color = colorScheme.outlineVariant,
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
    }
}
