package com.example.feature.synnera.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.admin.isoDateToUtcMillis
import com.example.feature.more.utcDatePickerMillisToIsoDate
import com.example.feature.synnera.SynneraBrandHubScreen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynneraAdminScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SynneraAdminViewModel = viewModel(key = "synnera_admin_vm"),
) {
    var showBrandHubPreview by rememberSaveable { mutableStateOf(false) }
    var brandHubPreviewNonce by rememberSaveable { mutableIntStateOf(0) }

    if (showBrandHubPreview) {
        SynneraBrandHubScreen(
            currentLanguage = currentLanguage,
            onBackClick = { showBrandHubPreview = false },
            viewModel = viewModel(key = "synnera_brand_hub_preview_$brandHubPreviewNonce"),
            modifier = modifier,
        )
        return
    }

    val openBrandHubPreview: () -> Unit = {
        brandHubPreviewNonce += 1
        showBrandHubPreview = true
    }

    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val tabs = SynneraAdminTab.entries
    val selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_synnera_admin"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.synneraAdminTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("synnera_admin_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            when (uiState.selectedTab) {
                                SynneraAdminTab.QUICK_AD -> viewModel.loadQuickAds()
                                SynneraAdminTab.CAMPAIGNS -> viewModel.loadCampaigns()
                                SynneraAdminTab.ADS -> viewModel.loadAdsForCampaign()
                                SynneraAdminTab.PRODUCTS -> viewModel.loadProducts()
                                SynneraAdminTab.PLACEMENTS -> viewModel.loadPlacements()
                                SynneraAdminTab.ANALYTICS -> viewModel.loadAnalytics()
                                SynneraAdminTab.DESIGNS -> viewModel.loadDesigns()
                                SynneraAdminTab.BROCHURES -> viewModel.loadBrochures()
                                SynneraAdminTab.EDUCATION -> viewModel.loadEducation()
                                SynneraAdminTab.BRAND -> viewModel.loadBrandSettings()
                            }
                        },
                        enabled = !uiState.actionBusy,
                        modifier = Modifier.testTag("synnera_admin_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.synneraActionRefresh,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                    actionIconContentColor = colorScheme.primary,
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
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
            ) {
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = colorScheme.background,
                    edgePadding = 16.dp,
                    modifier = Modifier.testTag("synnera_admin_tabs"),
                ) {
                    tabs.forEach { tab ->
                        val title = when (tab) {
                            SynneraAdminTab.QUICK_AD -> strings.synneraTabQuickAd
                            SynneraAdminTab.CAMPAIGNS -> strings.synneraTabCampaigns
                            SynneraAdminTab.ADS -> strings.synneraTabAds
                            SynneraAdminTab.PRODUCTS -> strings.synneraTabProducts
                            SynneraAdminTab.PLACEMENTS -> strings.synneraTabPlacements
                            SynneraAdminTab.ANALYTICS -> strings.synneraTabAnalytics
                            SynneraAdminTab.DESIGNS -> strings.synneraTabDesigns
                            SynneraAdminTab.BROCHURES -> strings.synneraTabBrochures
                            SynneraAdminTab.EDUCATION -> strings.synneraTabEducation
                            SynneraAdminTab.BRAND -> strings.synneraTabBrand
                        }
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(title, maxLines = 1) },
                            modifier = Modifier.testTag("synnera_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                if (!uiState.bannerMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("synnera_admin_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = uiState.bannerMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = viewModel::clearBanner,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.businessReportCancel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (!uiState.actionError.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        CleanErrorBox(
                            message = uiState.actionError!!,
                            onRetry = null,
                            modifier = Modifier.testTag("synnera_admin_action_error"),
                        )
                    }
                }

                if (uiState.actionBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                    }
                }

                when (uiState.selectedTab) {
                    SynneraAdminTab.QUICK_AD -> SynneraQuickAdTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onRefresh = viewModel::loadQuickAds,
                        onSaveQuickAd = { input, cb ->
                            viewModel.saveQuickAd(input, currentLanguage, strings, cb)
                        },
                        onToggleEnabled = { item, enabled ->
                            viewModel.toggleQuickAdEnabled(item, enabled, strings)
                        },
                        onArchive = { campaignId ->
                            viewModel.archiveQuickAd(campaignId, strings)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.CAMPAIGNS -> SynneraCampaignsTab(
                        uiState = uiState,
                        onSelectStatusFilter = viewModel::selectCampaignStatusFilter,
                        onRefresh = { viewModel.loadCampaigns() },
                        onSaveCampaign = { input, cb ->
                            viewModel.saveCampaign(input, strings, cb)
                        },
                        onTransition = { id, action, reason ->
                            viewModel.transitionCampaign(id, action, reason, strings)
                        },
                        onOpenAds = viewModel::openAdsForCampaign,
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.ADS -> SynneraAdsTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onSelectCampaign = viewModel::selectAdsCampaign,
                        onRefresh = { viewModel.loadAdsForCampaign() },
                        onSaveAd = { input, cb ->
                            viewModel.saveAd(input, strings, cb)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.PRODUCTS -> SynneraProductsTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onRefresh = viewModel::loadProducts,
                        onSaveProduct = { input, cb ->
                            viewModel.saveProduct(input, strings, cb)
                        },
                        onToggleEnabled = { product, enabled ->
                            viewModel.toggleProductEnabled(product, enabled, strings)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.PLACEMENTS -> SynneraPlacementsTab(
                        uiState = uiState,
                        onRefresh = viewModel::loadPlacements,
                        onSavePlacement = { key, enabled, sortOrder, settings, cb ->
                            viewModel.savePlacementSetting(key, enabled, sortOrder, settings, strings, cb)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.ANALYTICS -> SynneraAnalyticsTab(
                        uiState = uiState,
                        onSelectCampaign = viewModel::setAnalyticsCampaignFilter,
                        onFromDateChange = viewModel::setAnalyticsFromDate,
                        onToDateChange = viewModel::setAnalyticsToDate,
                        onRefresh = viewModel::loadAnalytics,
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.DESIGNS -> SynneraDesignsTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onRefresh = viewModel::loadDesigns,
                        onPreviewBrandHub = openBrandHubPreview,
                        onSaveDesign = { input, cb ->
                            viewModel.saveDesign(input, strings, cb)
                        },
                        onToggleEnabled = { design, enabled ->
                            viewModel.toggleDesignEnabled(design, enabled, strings)
                        },
                        onHideDesign = { design ->
                            viewModel.hideDesign(design, strings)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.BROCHURES -> SynneraBrochuresTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onRefresh = viewModel::loadBrochures,
                        onPreviewBrandHub = openBrandHubPreview,
                        onSaveBrochure = { input, cb ->
                            viewModel.saveBrochure(input, strings, cb)
                        },
                        onToggleEnabled = { brochure, enabled ->
                            viewModel.toggleBrochureEnabled(brochure, enabled, strings)
                        },
                        onHideBrochure = { brochure ->
                            viewModel.hideBrochure(brochure, strings)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.EDUCATION -> SynneraEducationTab(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        onRefresh = viewModel::loadEducation,
                        onPreviewBrandHub = openBrandHubPreview,
                        onSaveEducation = { input, cb ->
                            viewModel.saveEducation(input, strings, cb)
                        },
                        onToggleEnabled = { article, enabled ->
                            viewModel.toggleEducationEnabled(article, enabled, strings)
                        },
                        onHideEducation = { article ->
                            viewModel.hideEducation(article, strings)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    SynneraAdminTab.BRAND -> SynneraBrandTab(
                        uiState = uiState,
                        onRefresh = viewModel::loadBrandSettings,
                        onPreviewBrandHub = openBrandHubPreview,
                        onSaveSetting = { key, valEn, valGu ->
                            viewModel.saveBrandSetting(key, valEn, valGu, strings)
                        },
                        onClearCardFeedback = viewModel::clearBrandCardFeedback,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SynneraStatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SynneraDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    testTag: String = "synnera_dropdown",
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, optionLabel) ->
                DropdownMenuItem(
                    text = { Text(optionLabel, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SynneraDateTimePickerField(
    label: String,
    isoDate: String,
    hour: Int,
    minute: Int,
    onDatePicked: (String) -> Unit,
    onTimePicked: (Int, Int) -> Unit,
    onClear: () -> Unit,
    enabled: Boolean = true,
    tagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val timeLabel = String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                if (isoDate.isNotBlank() && enabled) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("${tagPrefix}_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.personDateClearCd,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_date"),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = isoDate.ifBlank { strings.eventFieldPickDate },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    enabled = enabled && isoDate.isNotBlank(),
                    modifier = Modifier
                        .weight(0.75f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_time"),
                ) {
                    Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isoDate.isNotBlank()) timeLabel else strings.eventFieldPickTime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = isoDateToUtcMillis(isoDate),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDatePicked(utcDatePickerMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour.coerceIn(0, 23),
            initialMinute = minute.coerceIn(0, 59),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.eventFieldPickTime) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimePicked(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }
}
