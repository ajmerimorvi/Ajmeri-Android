package com.example.feature.synnera.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.admin.OptionalIsoDateField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SynneraQuickAdTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onRefresh: () -> Unit,
    onSaveQuickAd: (QuickAdFormInput, (error: String?, success: Boolean) -> Unit) -> Unit,
    onToggleEnabled: (QuickAdItem, Boolean) -> Unit,
    onArchive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingItem by remember { mutableStateOf<QuickAdItem?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var archiveTarget by remember { mutableStateOf<QuickAdItem?>(null) }

    if (showFormDialog) {
        QuickAdFormDialog(
            editingItem = editingItem,
            isBusy = uiState.actionBusy,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, onResult ->
                onSaveQuickAd(input) { err, ok ->
                    if (ok) showFormDialog = false
                    onResult(err)
                }
            },
        )
    }

    val pendingArchive = archiveTarget
    if (pendingArchive != null) {
        AlertDialog(
            onDismissRequest = { archiveTarget = null },
            title = { Text(strings.synneraQuickAdArchiveTitle) },
            text = { Text(strings.synneraQuickAdArchiveMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        archiveTarget = null
                        onArchive(pendingArchive.campaign.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("quick_ad_archive_confirm"),
                ) {
                    Text(strings.synneraActionArchive)
                }
            },
            dismissButton = {
                TextButton(onClick = { archiveTarget = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.quickAdsLoading && uiState.quickAdsLoaded,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.quickAdsLoading && !uiState.quickAdsLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }

                uiState.quickAdsError != null && uiState.quickAds.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        CleanErrorBox(
                            message = uiState.quickAdsError,
                            onRetry = onRefresh,
                            modifier = Modifier.testTag("quick_ad_error"),
                        )
                    }
                }

                uiState.quickAds.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = strings.synneraQuickAdEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("quick_ad_empty"),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("quick_ad_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.quickAdsError != null) {
                            item(key = "quick_ad_inline_err") {
                                CleanErrorBox(message = uiState.quickAdsError, onRetry = onRefresh)
                            }
                        }
                        items(uiState.quickAds, key = { it.campaign.id }) { item ->
                            val badge = computeQuickAdStatus(item.campaign)
                            val (badgeBg, badgeFg) = when (badge) {
                                QuickAdBadgeStatus.ACTIVE -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
                                QuickAdBadgeStatus.ENDED -> colorScheme.errorContainer to colorScheme.onErrorContainer
                                QuickAdBadgeStatus.STARTS_LATER -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
                                QuickAdBadgeStatus.OFF -> colorScheme.surfaceVariant to colorScheme.onSurfaceVariant
                            }
                            val isArchived = item.campaign.statusEnum == SynneraCampaignStatus.ARCHIVED

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_ad_card_${item.campaign.id}"),
                                shape = RoundedCornerShape(18.dp),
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
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = item.displayTitle(currentLanguage),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            SynneraStatusBadge(
                                                label = badge.label(strings),
                                                containerColor = badgeBg,
                                                contentColor = badgeFg,
                                            )
                                        }
                                        Switch(
                                            checked = item.campaign.isEnabled == true && !isArchived,
                                            onCheckedChange = { checked -> onToggleEnabled(item, checked) },
                                            enabled = !uiState.actionBusy && !isArchived,
                                            modifier = Modifier.testTag("quick_ad_switch_${item.campaign.id}"),
                                        )
                                    }

                                    val placementsText = item.campaign.cleanPlacements.joinToString(" • ") {
                                        SynneraPlacementOption.labelForKey(it, strings)
                                    }
                                    if (placementsText.isNotBlank()) {
                                        Text(
                                            text = placementsText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    item.campaign.endsAt?.takeIf { it.isNotBlank() }?.let { ends ->
                                        Text(
                                            text = "${strings.synneraQuickAdEndDateOptional}: ${formatSynneraDateOnly(ends)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                editingItem = item
                                                showFormDialog = true
                                            },
                                            enabled = !uiState.actionBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("quick_ad_edit_${item.campaign.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.synneraActionEdit)
                                        }
                                        if (!isArchived) {
                                            OutlinedButton(
                                                onClick = { archiveTarget = item },
                                                enabled = !uiState.actionBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
                                                border = BorderStroke(1.dp, colorScheme.error),
                                                modifier = Modifier.testTag("quick_ad_archive_${item.campaign.id}"),
                                            ) {
                                                Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.synneraActionArchive)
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

        ExtendedFloatingActionButton(
            onClick = {
                editingItem = null
                showFormDialog = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraQuickAdAddButton) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("quick_ad_fab"),
        )
    }
}

@Composable
private fun QuickAdFormDialog(
    editingItem: QuickAdItem?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (QuickAdFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val existingCamp = editingItem?.campaign
    val existingAd = editingItem?.primaryAd

    var titleGu by remember(editingItem) { mutableStateOf(existingAd?.titleGu.orEmpty()) }
    var titleEn by remember(editingItem) { mutableStateOf(existingAd?.titleEn.orEmpty()) }
    var bodyGu by remember(editingItem) { mutableStateOf(existingAd?.bodyGu.orEmpty()) }
    var bodyEn by remember(editingItem) { mutableStateOf(existingAd?.bodyEn.orEmpty()) }
    var ctaGu by remember(editingItem) { mutableStateOf(existingAd?.ctaLabelGu.orEmpty()) }
    var ctaEn by remember(editingItem) { mutableStateOf(existingAd?.ctaLabelEn.orEmpty()) }
    var imageUrl by remember(editingItem) { mutableStateOf(existingAd?.imageUrl.orEmpty()) }
    var destType by remember(editingItem) {
        val raw = SynneraDestinationType.fromRaw(existingAd?.destinationType)
        mutableStateOf(if (raw in SynneraDestinationType.quickAdTypes) raw else SynneraDestinationType.BRAND_HUB)
    }
    var destValue by remember(editingItem) { mutableStateOf(existingAd?.destinationValue.orEmpty()) }
    var selectedPlacements by remember(editingItem) {
        val initial = existingCamp?.cleanPlacements
            ?.mapNotNull { key ->
                when (key) {
                    SynneraPlacementOption.DIRECTORY_BANNER.dbValue -> SynneraPlacementOption.DIRECTORY_BANNER
                    SynneraPlacementOption.BUSINESS_SPONSORED.dbValue -> SynneraPlacementOption.BUSINESS_SPONSORED
                    else -> null
                }
            }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(SynneraPlacementOption.DIRECTORY_BANNER)
        mutableStateOf(initial)
    }
    var endDateIso by remember(editingItem) {
        mutableStateOf(isoTimestampToLocalDateAndTime(existingCamp?.endsAt)?.first.orEmpty())
    }
    var showNow by remember(editingItem) {
        mutableStateOf(existingCamp?.isEnabled ?: true)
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
                .testTag("quick_ad_form_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (existingCamp == null) strings.synneraQuickAdCreateTitle else strings.synneraQuickAdEditTitle,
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
                        value = titleGu,
                        onValueChange = { titleGu = it; errorMessage = null },
                        label = { Text(strings.synneraAdTitleGuLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("quick_ad_title_gu"),
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; errorMessage = null },
                        label = { Text(strings.synneraAdTitleEnLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("quick_ad_title_en"),
                    )
                    OutlinedTextField(
                        value = bodyGu,
                        onValueChange = { bodyGu = it },
                        label = { Text(strings.synneraAdBodyGuLabel) },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bodyEn,
                        onValueChange = { bodyEn = it },
                        label = { Text(strings.synneraAdBodyEnLabel) },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = ctaGu,
                        onValueChange = { ctaGu = it },
                        label = { Text(strings.synneraAdCtaGuLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = ctaEn,
                        onValueChange = { ctaEn = it },
                        label = { Text(strings.synneraAdCtaEnLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SynneraImageUploadField(
                        label = strings.synneraAdImageUrlLabel,
                        imageUrl = imageUrl,
                        onImageUrlChange = { imageUrl = it; errorMessage = null },
                        isFormBusy = isBusy,
                        isUploading = isUploadingImage,
                        onUploadingChange = { isUploadingImage = it },
                        urlInputTestTag = "quick_ad_image_url",
                        uploadTestTagPrefix = "quick_ad_image",
                    )

                    SynneraDropdownField(
                        label = strings.synneraAdDestTypeLabel,
                        selectedLabel = destType.label(strings),
                        options = SynneraDestinationType.quickAdTypes.map { it to it.label(strings) },
                        onSelect = { selected ->
                            destType = selected
                            errorMessage = null
                        },
                        enabled = !isBusy,
                        testTag = "quick_ad_dest_type",
                    )

                    if (destType != SynneraDestinationType.BRAND_HUB) {
                        OutlinedTextField(
                            value = destValue,
                            onValueChange = { destValue = it; errorMessage = null },
                            label = { Text(strings.synneraAdDestValueLabel) },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("quick_ad_dest_value"),
                        )
                    }

                    // Placements checkboxes (Directory banner & Business sponsored card)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.synneraCampaignPlacementsLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurface,
                        )
                        listOf(
                            SynneraPlacementOption.DIRECTORY_BANNER,
                            SynneraPlacementOption.BUSINESS_SPONSORED,
                        ).forEach { option ->
                            val checked = option in selectedPlacements
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isBusy, role = Role.Checkbox) {
                                        selectedPlacements = if (checked) {
                                            selectedPlacements - option
                                        } else {
                                            selectedPlacements + option
                                        }
                                        errorMessage = null
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("quick_ad_placement_${option.dbValue}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    enabled = !isBusy,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = option.label(strings), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    OptionalIsoDateField(
                        label = strings.synneraQuickAdEndDateOptional,
                        value = endDateIso,
                        onValueSelected = { endDateIso = it; errorMessage = null },
                        enabled = !isBusy,
                        testTag = "quick_ad_end_date",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.synneraQuickAdShowNow,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                        )
                        Switch(
                            checked = showNow,
                            onCheckedChange = { showNow = it },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("quick_ad_show_now_switch"),
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("quick_ad_form_error"),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !effectiveBusy,
                    ) {
                        Text(strings.businessReportCancel)
                    }
                    Button(
                        onClick = {
                            onSubmit(
                                QuickAdFormInput(
                                    existingCampaign = existingCamp,
                                    existingAd = existingAd,
                                    titleGu = titleGu,
                                    titleEn = titleEn,
                                    bodyGu = bodyGu,
                                    bodyEn = bodyEn,
                                    ctaLabelGu = ctaGu,
                                    ctaLabelEn = ctaEn,
                                    imageUrl = imageUrl,
                                    destinationType = destType,
                                    destinationValue = destValue,
                                    placements = selectedPlacements,
                                    endDateIso = endDateIso,
                                    showNow = showNow,
                                ),
                            ) { err -> errorMessage = err }
                        },
                        enabled = !effectiveBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("quick_ad_save_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                        } else {
                            Text(strings.synneraActionSave)
                        }
                    }
                }
            }
        }
    }
}
