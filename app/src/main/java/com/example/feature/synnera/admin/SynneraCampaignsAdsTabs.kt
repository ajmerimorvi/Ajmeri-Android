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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SynneraCampaignsTab(
    uiState: SynneraAdminUiState,
    onSelectStatusFilter: (SynneraCampaignStatus?) -> Unit,
    onRefresh: () -> Unit,
    onSaveCampaign: (CampaignFormInput, (String?, Boolean) -> Unit) -> Unit,
    onTransition: (String, SynneraCampaignAction, String?) -> Unit,
    onOpenAds: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingCampaign by remember { mutableStateOf<SynneraAdminCampaign?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingTransition by remember { mutableStateOf<Pair<SynneraAdminCampaign, SynneraCampaignAction>?>(null) }

    if (showFormDialog) {
        CampaignFormDialog(
            editingCampaign = editingCampaign,
            isBusy = uiState.actionBusy,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, onResult ->
                onSaveCampaign(input) { err, ok ->
                    if (ok) showFormDialog = false
                    onResult(err)
                }
            },
        )
    }

    val transitionPair = pendingTransition
    if (transitionPair != null) {
        val (camp, action) = transitionPair
        var rejectReason by remember(camp.id, action) { mutableStateOf("") }
        var reasonError by remember(camp.id, action) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { pendingTransition = null },
            title = { Text("${action.label(strings)} — ${camp.name.orEmpty()}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.synneraCampaignTransitionConfirmMessage)
                    if (action == SynneraCampaignAction.REJECT) {
                        OutlinedTextField(
                            value = rejectReason,
                            onValueChange = { rejectReason = it; reasonError = null },
                            label = { Text(strings.synneraCampaignRejectReasonLabel) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("campaign_reject_reason_input"),
                        )
                        if (reasonError != null) {
                            Text(
                                text = reasonError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (action == SynneraCampaignAction.REJECT && rejectReason.trim().length < 5) {
                            reasonError = strings.synneraCampaignRejectReasonError
                            return@Button
                        }
                        pendingTransition = null
                        onTransition(camp.id, action, rejectReason.trim().ifEmpty { null })
                    },
                    colors = if (action == SynneraCampaignAction.REJECT || action == SynneraCampaignAction.ARCHIVE) {
                        ButtonDefaults.buttonColors(
                            containerColor = colorScheme.error,
                            contentColor = colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier.testTag("campaign_transition_confirm"),
                ) {
                    Text(action.label(strings))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTransition = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Status filter chips: All + 8 statuses
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campaigns_status_filter_row"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = uiState.campaignStatusFilter == null,
                        onClick = { onSelectStatusFilter(null) },
                        label = { Text(strings.synneraStatusAll) },
                        modifier = Modifier.testTag("campaign_filter_all"),
                    )
                }
                items(SynneraCampaignStatus.entries, key = { it.dbValue }) { status ->
                    FilterChip(
                        selected = uiState.campaignStatusFilter == status,
                        onClick = { onSelectStatusFilter(status) },
                        label = { Text(status.label(strings)) },
                        modifier = Modifier.testTag("campaign_filter_${status.dbValue}"),
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.campaignsLoading && uiState.campaignsLoaded,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    uiState.campaignsLoading && !uiState.campaignsLoaded -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.campaignsError != null && uiState.filteredCampaigns.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            CleanErrorBox(
                                message = uiState.campaignsError,
                                onRetry = onRefresh,
                                modifier = Modifier.testTag("campaigns_error"),
                            )
                        }
                    }

                    uiState.filteredCampaigns.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.synneraCampaignEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("campaigns_empty"),
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("campaigns_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (uiState.campaignsError != null) {
                                item(key = "camp_err") {
                                    CleanErrorBox(message = uiState.campaignsError, onRetry = onRefresh)
                                }
                            }
                            items(uiState.filteredCampaigns, key = { it.id }) { camp ->
                                val statusEnum = camp.statusEnum
                                val (bg, fg) = when (statusEnum) {
                                    SynneraCampaignStatus.PUBLISHED -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
                                    SynneraCampaignStatus.APPROVED,
                                    SynneraCampaignStatus.SCHEDULED,
                                    -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
                                    SynneraCampaignStatus.REJECTED,
                                    SynneraCampaignStatus.ARCHIVED,
                                    -> colorScheme.errorContainer to colorScheme.onErrorContainer
                                    else -> colorScheme.surfaceVariant to colorScheme.onSurfaceVariant
                                }
                                val actions = allowedCampaignTransitions(camp)

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("campaign_card_${camp.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = camp.name?.takeIf { it.isNotBlank() } ?: camp.slug.orEmpty(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = camp.slug.orEmpty(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colorScheme.primary,
                                                )
                                            }
                                            SynneraStatusBadge(
                                                label = statusEnum?.label(strings) ?: camp.status.orEmpty(),
                                                containerColor = bg,
                                                contentColor = fg,
                                            )
                                        }

                                        val placementsText = camp.cleanPlacements.joinToString(" • ") {
                                            SynneraPlacementOption.labelForKey(it, strings)
                                        }
                                        if (placementsText.isNotBlank()) {
                                            Text(
                                                text = placementsText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        val metaLines = buildList {
                                            camp.startsAt?.takeIf { it.isNotBlank() }?.let {
                                                add("${strings.synneraCampaignStartsAtLabel}: ${formatSynneraTimestamp(it)}")
                                            }
                                            camp.endsAt?.takeIf { it.isNotBlank() }?.let {
                                                add("${strings.synneraCampaignEndsAtLabel}: ${formatSynneraTimestamp(it)}")
                                            }
                                            val enabledLabel = if (camp.isEnabled == true) {
                                                strings.synneraQuickStatusActive
                                            } else {
                                                strings.synneraQuickStatusOff
                                            }
                                            add("${strings.synneraCampaignPriorityLabel}: ${camp.priority ?: 100} • $enabledLabel")
                                            camp.rejectionReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                                add("${strings.synneraActionReject}: $reason")
                                            }
                                        }
                                        metaLines.forEach { line ->
                                            Text(
                                                text = line,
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
                                                    editingCampaign = camp
                                                    showFormDialog = true
                                                },
                                                enabled = !uiState.actionBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("campaign_edit_${camp.id}"),
                                            ) {
                                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.synneraActionEdit)
                                            }

                                            FilledTonalButton(
                                                onClick = { onOpenAds(camp.id) },
                                                enabled = !uiState.actionBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("campaign_ads_${camp.id}"),
                                            ) {
                                                Icon(Icons.Outlined.ViewCarousel, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.synneraActionAds)
                                            }

                                            actions.forEach { action ->
                                                val isDestructive = action == SynneraCampaignAction.REJECT ||
                                                    action == SynneraCampaignAction.ARCHIVE
                                                OutlinedButton(
                                                    onClick = { pendingTransition = camp to action },
                                                    enabled = !uiState.actionBusy,
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = if (isDestructive) {
                                                        ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error)
                                                    } else {
                                                        ButtonDefaults.outlinedButtonColors()
                                                    },
                                                    border = if (isDestructive) {
                                                        BorderStroke(1.dp, colorScheme.error)
                                                    } else {
                                                        BorderStroke(1.dp, colorScheme.outline)
                                                    },
                                                    modifier = Modifier.testTag("campaign_${action.rpcValue}_${camp.id}"),
                                                ) {
                                                    Text(action.label(strings))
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

        ExtendedFloatingActionButton(
            onClick = {
                editingCampaign = null
                showFormDialog = true
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text(strings.synneraCampaignAddButton) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("campaigns_fab"),
        )
    }
}

@Composable
private fun CampaignFormDialog(
    editingCampaign: SynneraAdminCampaign?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (CampaignFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val initialStart = remember(editingCampaign) { isoTimestampToLocalDateAndTime(editingCampaign?.startsAt) }
    val initialEnd = remember(editingCampaign) { isoTimestampToLocalDateAndTime(editingCampaign?.endsAt) }

    var slug by remember(editingCampaign) { mutableStateOf(editingCampaign?.slug.orEmpty()) }
    var name by remember(editingCampaign) { mutableStateOf(editingCampaign?.name.orEmpty()) }
    var status by remember(editingCampaign) {
        mutableStateOf(editingCampaign?.statusEnum ?: SynneraCampaignStatus.DRAFT)
    }
    var startDate by remember(editingCampaign) { mutableStateOf(initialStart?.first.orEmpty()) }
    var startHour by remember(editingCampaign) { mutableIntStateOf(initialStart?.second ?: 9) }
    var startMinute by remember(editingCampaign) { mutableIntStateOf(initialStart?.third ?: 0) }
    var endDate by remember(editingCampaign) { mutableStateOf(initialEnd?.first.orEmpty()) }
    var endHour by remember(editingCampaign) { mutableIntStateOf(initialEnd?.second ?: 23) }
    var endMinute by remember(editingCampaign) { mutableIntStateOf(initialEnd?.third ?: 59) }
    var priorityText by remember(editingCampaign) { mutableStateOf((editingCampaign?.priority ?: 100).toString()) }
    var selectedPlacements by remember(editingCampaign) {
        val initial = editingCampaign?.cleanPlacements
            ?.mapNotNull { key -> SynneraPlacementOption.entries.firstOrNull { it.dbValue == key } }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(SynneraPlacementOption.DIRECTORY_BANNER)
        mutableStateOf(initial)
    }
    var isEnabled by remember(editingCampaign) { mutableStateOf(editingCampaign?.isEnabled ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("campaign_form_dialog"),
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
                ) {
                    Text(
                        text = if (editingCampaign == null) strings.synneraCampaignCreateTitle else strings.synneraCampaignEditTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (!isBusy) onDismiss() }) {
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
                        value = name,
                        onValueChange = { name = it; errorMessage = null },
                        label = { Text(strings.synneraCampaignNameLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("campaign_name_input"),
                    )
                    OutlinedTextField(
                        value = slug,
                        onValueChange = { slug = it.lowercase(); errorMessage = null },
                        label = { Text(strings.synneraCampaignSlugLabel) },
                        placeholder = { Text(strings.synneraCampaignSlugHint) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("campaign_slug_input"),
                    )

                    SynneraDropdownField(
                        label = strings.synneraCampaignStatusLabel,
                        selectedLabel = status.label(strings),
                        options = SynneraCampaignStatus.entries.map { it to it.label(strings) },
                        onSelect = { status = it },
                        enabled = !isBusy,
                        testTag = "campaign_status_dropdown",
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.synneraCampaignPlacementsLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        SynneraPlacementOption.entries.forEach { option ->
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
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null, enabled = !isBusy)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = option.label(strings), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    SynneraDateTimePickerField(
                        label = strings.synneraCampaignStartsAtLabel,
                        isoDate = startDate,
                        hour = startHour,
                        minute = startMinute,
                        onDatePicked = { startDate = it; errorMessage = null },
                        onTimePicked = { h, m -> startHour = h; startMinute = m; errorMessage = null },
                        onClear = { startDate = ""; errorMessage = null },
                        enabled = !isBusy,
                        tagPrefix = "campaign_starts",
                    )

                    SynneraDateTimePickerField(
                        label = strings.synneraCampaignEndsAtLabel,
                        isoDate = endDate,
                        hour = endHour,
                        minute = endMinute,
                        onDatePicked = { endDate = it; errorMessage = null },
                        onTimePicked = { h, m -> endHour = h; endMinute = m; errorMessage = null },
                        onClear = { endDate = ""; errorMessage = null },
                        enabled = !isBusy,
                        tagPrefix = "campaign_ends",
                    )

                    OutlinedTextField(
                        value = priorityText,
                        onValueChange = { priorityText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text(strings.synneraCampaignPriorityLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("campaign_priority_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = strings.synneraCampaignEnabledLabel, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { isEnabled = it },
                            enabled = !isBusy,
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("campaign_form_error"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text(strings.businessReportCancel)
                    }
                    Button(
                        onClick = {
                            val startsAtIso = startDate.takeIf { it.isNotBlank() }?.let {
                                localDateTimeToIsoOffset(it, startHour, startMinute, 0)
                            }
                            val endsAtIso = endDate.takeIf { it.isNotBlank() }?.let {
                                localDateTimeToIsoOffset(it, endHour, endMinute, 0)
                            }
                            onSubmit(
                                CampaignFormInput(
                                    existingId = editingCampaign?.id,
                                    slug = slug,
                                    name = name,
                                    status = status,
                                    startsAtIso = startsAtIso,
                                    endsAtIso = endsAtIso,
                                    priority = priorityText.toIntOrNull() ?: 100,
                                    placements = selectedPlacements.map { it.dbValue },
                                    isEnabled = isEnabled,
                                ),
                            ) { err -> errorMessage = err }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("campaign_save_button"),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraAdsTab(
    uiState: SynneraAdminUiState,
    currentLanguage: AppLanguage,
    onSelectCampaign: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveAd: (AdFormInput, (String?, Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingAd by remember { mutableStateOf<SynneraAdminAd?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }

    val selectedCampaignId = uiState.selectedAdsCampaignId
    val selectedCampaign = uiState.allCampaigns.firstOrNull { it.id == selectedCampaignId }

    if (showFormDialog && !selectedCampaignId.isNullOrBlank()) {
        AdFormDialog(
            campaignId = selectedCampaignId,
            editingAd = editingAd,
            isBusy = uiState.actionBusy,
            onDismiss = { showFormDialog = false },
            onSubmit = { input, onResult ->
                onSaveAd(input) { err, ok ->
                    if (ok) showFormDialog = false
                    onResult(err)
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                if (uiState.allCampaigns.isEmpty()) {
                    Text(
                        text = strings.synneraAdNoCampaignsHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                } else {
                    SynneraDropdownField(
                        label = strings.synneraAdSelectCampaignLabel,
                        selectedLabel = selectedCampaign?.let { c ->
                            "${c.name.orEmpty()} (${c.slug.orEmpty()})"
                        }.orEmpty(),
                        options = uiState.allCampaigns.map { c ->
                            c.id to "${c.name.orEmpty()} (${c.slug.orEmpty()})"
                        },
                        onSelect = onSelectCampaign,
                        testTag = "ads_campaign_dropdown",
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.adsLoading && uiState.adsLoadedForCampaignId != null,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    uiState.adsLoading && uiState.adsLoadedForCampaignId != selectedCampaignId -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.adsError != null && uiState.ads.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            CleanErrorBox(
                                message = uiState.adsError,
                                onRetry = onRefresh,
                                modifier = Modifier.testTag("ads_error"),
                            )
                        }
                    }

                    uiState.ads.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.synneraAdEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("ads_empty"),
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("ads_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (uiState.adsError != null) {
                                item(key = "ads_err") {
                                    CleanErrorBox(message = uiState.adsError, onRetry = onRefresh)
                                }
                            }
                            items(uiState.ads, key = { it.id }) { ad ->
                                val formatEnum = SynneraAdFormat.fromRaw(ad.format)
                                val destEnum = SynneraDestinationType.fromRaw(ad.destinationType)

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ad_card_${ad.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = ad.displayTitle(currentLanguage),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            SynneraStatusBadge(
                                                label = if (ad.isEnabled == true) strings.synneraQuickStatusActive else strings.synneraQuickStatusOff,
                                                containerColor = if (ad.isEnabled == true) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                                contentColor = if (ad.isEnabled == true) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Text(
                                            text = "${formatEnum.label(strings)} • ${destEnum.label(strings)}${ad.destinationValue?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${strings.synneraAdSortOrderLabel}: ${ad.sortOrder ?: 100}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    editingAd = ad
                                                    showFormDialog = true
                                                },
                                                enabled = !uiState.actionBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("ad_edit_${ad.id}"),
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
        }

        if (!selectedCampaignId.isNullOrBlank()) {
            ExtendedFloatingActionButton(
                onClick = {
                    editingAd = null
                    showFormDialog = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(strings.synneraAdAddButton) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("ads_fab"),
            )
        }
    }
}

@Composable
private fun AdFormDialog(
    campaignId: String,
    editingAd: SynneraAdminAd?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AdFormInput, (String?) -> Unit) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var format by remember(editingAd) { mutableStateOf(SynneraAdFormat.fromRaw(editingAd?.format)) }
    var titleGu by remember(editingAd) { mutableStateOf(editingAd?.titleGu.orEmpty()) }
    var titleEn by remember(editingAd) { mutableStateOf(editingAd?.titleEn.orEmpty()) }
    var bodyGu by remember(editingAd) { mutableStateOf(editingAd?.bodyGu.orEmpty()) }
    var bodyEn by remember(editingAd) { mutableStateOf(editingAd?.bodyEn.orEmpty()) }
    var ctaGu by remember(editingAd) { mutableStateOf(editingAd?.ctaLabelGu.orEmpty()) }
    var ctaEn by remember(editingAd) { mutableStateOf(editingAd?.ctaLabelEn.orEmpty()) }
    var imageUrl by remember(editingAd) { mutableStateOf(editingAd?.imageUrl.orEmpty()) }
    var imageAltGu by remember(editingAd) { mutableStateOf(editingAd?.imageAltGu.orEmpty()) }
    var imageAltEn by remember(editingAd) { mutableStateOf(editingAd?.imageAltEn.orEmpty()) }
    var destType by remember(editingAd) { mutableStateOf(SynneraDestinationType.fromRaw(editingAd?.destinationType)) }
    var destValue by remember(editingAd) { mutableStateOf(editingAd?.destinationValue.orEmpty()) }
    var sortOrderText by remember(editingAd) { mutableStateOf((editingAd?.sortOrder ?: 100).toString()) }
    var isEnabled by remember(editingAd) { mutableStateOf(editingAd?.isEnabled ?: true) }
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
                .testTag("ad_form_dialog"),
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
                        text = if (editingAd == null) strings.synneraAdCreateTitle else strings.synneraAdEditTitle,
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
                    SynneraDropdownField(
                        label = strings.synneraAdFormatLabel,
                        selectedLabel = format.label(strings),
                        options = SynneraAdFormat.entries.map { it to it.label(strings) },
                        onSelect = { format = it },
                        enabled = !isBusy,
                        testTag = "ad_format_dropdown",
                    )
                    OutlinedTextField(
                        value = titleGu,
                        onValueChange = { titleGu = it; errorMessage = null },
                        label = { Text(strings.synneraAdTitleGuLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; errorMessage = null },
                        label = { Text(strings.synneraAdTitleEnLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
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
                        urlInputTestTag = "ad_image_url_input",
                        uploadTestTagPrefix = "ad_image",
                    )
                    OutlinedTextField(
                        value = imageAltGu,
                        onValueChange = { imageAltGu = it },
                        label = { Text(strings.synneraAdImageAltGuLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = imageAltEn,
                        onValueChange = { imageAltEn = it },
                        label = { Text(strings.synneraAdImageAltEnLabel) },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SynneraDropdownField(
                        label = strings.synneraAdDestTypeLabel,
                        selectedLabel = destType.label(strings),
                        options = SynneraDestinationType.entries.map { it to it.label(strings) },
                        onSelect = { destType = it; errorMessage = null },
                        enabled = !isBusy,
                        testTag = "ad_dest_type_dropdown",
                    )

                    if (destType != SynneraDestinationType.BRAND_HUB) {
                        OutlinedTextField(
                            value = destValue,
                            onValueChange = { destValue = it; errorMessage = null },
                            label = { Text(strings.synneraAdDestValueLabel) },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ad_dest_value_input"),
                        )
                    }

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

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("ad_form_error"),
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
                                AdFormInput(
                                    existingId = editingAd?.id,
                                    campaignId = campaignId,
                                    format = format,
                                    titleGu = titleGu,
                                    titleEn = titleEn,
                                    bodyGu = bodyGu,
                                    bodyEn = bodyEn,
                                    ctaLabelGu = ctaGu,
                                    ctaLabelEn = ctaEn,
                                    imageUrl = imageUrl,
                                    imageAltGu = imageAltGu,
                                    imageAltEn = imageAltEn,
                                    destinationType = destType,
                                    destinationValue = destValue,
                                    sortOrder = sortOrderText.toIntOrNull() ?: 100,
                                    isEnabled = isEnabled,
                                ),
                            ) { err -> errorMessage = err }
                        },
                        enabled = !effectiveBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("ad_save_button"),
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
