package com.example.feature.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class SuperAdminPrivacyRulesUiState(
    val rules: List<PrivacyRuleRow> = emptyList(),
    val villages: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val busyRuleId: String? = null,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class SuperAdminPrivacyRulesViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminPrivacyRulesUiState())
    val uiState: StateFlow<SuperAdminPrivacyRulesUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadRules(refresh = false)
            loadVillages()
        }
    }

    fun loadVillages() {
        viewModelScope.launch {
            repository.listPrivacyVillages().onSuccess { list ->
                _uiState.update { it.copy(villages = list) }
            }
        }
    }

    fun loadRules(refresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !refresh && it.rules.isEmpty(),
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.listPrivacyRules()
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            rules = list,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = formatSuperAdminError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    suspend fun previewRule(gender: String?, village: String?): Result<PrivacyPreviewResult> =
        repository.previewPrivacyRule(gender = gender, village = village)

    fun saveRule(
        id: String?,
        name: String,
        enabled: Boolean,
        gender: String?,
        village: String?,
        fields: List<String>,
        visibility: String,
        applyNow: Boolean,
        savedBanner: String,
        appliedBannerFormat: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.savePrivacyRule(
                id = id,
                name = name,
                enabled = enabled,
                gender = gender,
                village = village,
                fields = fields,
                visibility = visibility,
                applyNow = applyNow,
            ).fold(
                onSuccess = { res ->
                    val banner = if (applyNow) {
                        String.format(Locale.getDefault(), appliedBannerFormat, res.appliedPeople ?: 0)
                    } else {
                        savedBanner
                    }
                    _uiState.update { it.copy(bannerMessage = banner, errorMessage = null) }
                    onFinished(null)
                    loadRules(refresh = true)
                },
                onFailure = { error ->
                    onFinished(formatSuperAdminError(error))
                },
            )
        }
    }

    fun applyRuleNow(id: String, appliedBannerFormat: String) {
        if (_uiState.value.busyRuleId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyRuleId = id, errorMessage = null, bannerMessage = null) }
            repository.applyPrivacyRule(id).fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            busyRuleId = null,
                            bannerMessage = String.format(Locale.getDefault(), appliedBannerFormat, count),
                        )
                    }
                    loadRules(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            busyRuleId = null,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun deleteRule(id: String) {
        if (_uiState.value.busyRuleId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyRuleId = id, errorMessage = null, bannerMessage = null) }
            repository.deletePrivacyRule(id).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            busyRuleId = null,
                            rules = cur.rules.filterNot { it.id == id },
                        )
                    }
                    loadRules(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            busyRuleId = null,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminPrivacyRulesScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminPrivacyRulesViewModel = viewModel(key = "super_admin_privacy_rules_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingRule by remember { mutableStateOf<PrivacyRuleRow?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingApplyRule by remember { mutableStateOf<PrivacyRuleRow?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<PrivacyRuleRow?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    if (pendingApplyRule != null) {
        val target = pendingApplyRule!!
        AlertDialog(
            onDismissRequest = { pendingApplyRule = null },
            title = { Text(strings.saPrivacyApplyConfirmTitle) },
            text = {
                Text(
                    String.format(
                        Locale.getDefault(),
                        strings.saPrivacyApplyConfirmFormat,
                        target.matchedPeople ?: 0,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingApplyRule = null
                        if (!id.isNullOrBlank()) {
                            viewModel.applyRuleNow(id, strings.saPrivacyAppliedBannerFormat)
                        }
                    },
                    modifier = Modifier.testTag("sa_privacy_apply_confirm"),
                ) {
                    Text(strings.saPrivacyApplyNowButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingApplyRule = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    if (pendingDeleteRule != null) {
        val target = pendingDeleteRule!!
        AlertDialog(
            onDismissRequest = { pendingDeleteRule = null },
            title = { Text(strings.saPrivacyDeleteTitle) },
            text = { Text(strings.saPrivacyDeleteMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingDeleteRule = null
                        if (!id.isNullOrBlank()) viewModel.deleteRule(id)
                    },
                    modifier = Modifier.testTag("sa_privacy_delete_confirm"),
                ) {
                    Text(strings.officerActionDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRule = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    if (showFormDialog) {
        PrivacyRuleFormDialog(
            existing = editingRule,
            villages = uiState.villages,
            viewModel = viewModel,
            strings = strings,
            onDismiss = {
                showFormDialog = false
                editingRule = null
            },
            onSaved = {
                showFormDialog = false
                editingRule = null
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_privacy_rules"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTilePrivacyRules,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_privacy_back"),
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
                            viewModel.loadRules(refresh = true)
                            viewModel.loadVillages()
                        },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                        modifier = Modifier.testTag("sa_privacy_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingRule = null
                    showFormDialog = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(strings.saPrivacyCreateButton) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("sa_privacy_create_fab"),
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                uiState.bannerMessage?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("sa_privacy_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearBanner) {
                                Text(strings.accountDialogOk)
                            }
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.loadRules(refresh = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        uiState.isLoading && uiState.rules.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                            }
                        }

                        uiState.errorMessage != null && uiState.rules.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                CleanErrorBox(
                                    title = strings.adminTilePrivacyRules,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.loadRules(refresh = false) },
                                )
                            }
                        }

                        uiState.rules.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.saPrivacyEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (uiState.errorMessage != null) {
                                    item(key = "inline_error") {
                                        CleanErrorBox(
                                            message = uiState.errorMessage!!,
                                            onRetry = { viewModel.loadRules(refresh = true) },
                                        )
                                    }
                                }

                                items(
                                    items = uiState.rules,
                                    key = { it.id ?: "${it.name}_${it.createdAt}" },
                                ) { rule ->
                                    PrivacyRuleCard(
                                        rule = rule,
                                        isBusy = !rule.id.isNullOrBlank() && uiState.busyRuleId == rule.id,
                                        strings = strings,
                                        onEdit = {
                                            editingRule = rule
                                            showFormDialog = true
                                        },
                                        onApplyNow = { pendingApplyRule = rule },
                                        onDelete = { pendingDeleteRule = rule },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacyRuleCard(
    rule: PrivacyRuleRow,
    isBusy: Boolean,
    strings: AppStrings,
    onEdit: () -> Unit,
    onApplyNow: () -> Unit,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val genderDisplay = rule.gender?.takeIf { it.isNotBlank() }?.let { personGenderDisplay(it, strings) }
        ?: strings.saPrivacyAnyOption
    val villageDisplay = rule.village?.takeIf { it.isNotBlank() } ?: strings.saPrivacyAnyOption

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_privacy_card_${rule.id ?: "unknown"}"),
        shape = RoundedCornerShape(18.dp),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = rule.name?.takeIf { it.isNotBlank() } ?: "—",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (rule.isEnabled) colorScheme.secondaryContainer else colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = if (rule.isEnabled) strings.saPrivacyEnabled else strings.saPrivacyDisabled,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rule.isEnabled) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "${strings.saPrivacyGenderLabel}: $genderDisplay • ${strings.saPrivacyVillageLabel}: $villageDisplay",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = "${strings.saPrivacyVisibilityLabel}: ${visibilityLevelLabel(rule.visibility, strings)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = String.format(
                        Locale.getDefault(),
                        strings.saPrivacyMatchedPeopleFormat,
                        rule.matchedPeople ?: 0,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            val ruleFields = rule.fields.orEmpty()
            if (ruleFields.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ruleFields.forEach { field ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = privacyFieldLabel(field, strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("sa_privacy_edit_${rule.id}"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.officerActionEdit)
                    }
                    TextButton(
                        onClick = onApplyNow,
                        modifier = Modifier.testTag("sa_privacy_apply_${rule.id}"),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.saPrivacyApplyNowButton)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("sa_privacy_delete_${rule.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = strings.officerActionDelete,
                            tint = colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PrivacyRuleFormDialog(
    existing: PrivacyRuleRow?,
    villages: List<String>,
    viewModel: SuperAdminPrivacyRulesViewModel,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var enabled by remember(existing) { mutableStateOf(existing?.isEnabled ?: true) }
    var gender by remember(existing) { mutableStateOf(existing?.gender?.takeIf { it.isNotBlank() }) }
    var village by remember(existing) { mutableStateOf(existing?.village?.takeIf { it.isNotBlank() }) }
    var selectedFields by remember(existing) {
        mutableStateOf(existing?.fields?.filter { it.isNotBlank() }?.toSet() ?: setOf("mobile"))
    }
    var visibility by remember(existing) {
        mutableStateOf(existing?.visibility?.takeIf { it.isNotBlank() } ?: "members")
    }

    var villageExpanded by remember { mutableStateOf(false) }
    var previewLoading by remember { mutableStateOf(true) }
    var previewResult by remember { mutableStateOf<PrivacyPreviewResult?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }

    var showApplyConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gender, village) {
        previewLoading = true
        previewError = null
        viewModel.previewRule(gender = gender, village = village).fold(
            onSuccess = { res ->
                previewResult = res
                previewLoading = false
            },
            onFailure = { err ->
                previewError = formatSuperAdminError(err)
                previewLoading = false
            },
        )
    }

    fun validate(): Boolean {
        val err = when {
            name.trim().isEmpty() -> strings.saPrivacyErrNameRequired
            selectedFields.isEmpty() -> strings.saPrivacyErrFieldsRequired
            else -> null
        }
        formError = err
        return err == null
    }

    fun performSave(applyNow: Boolean) {
        isSubmitting = true
        formError = null
        viewModel.saveRule(
            id = existing?.id,
            name = name,
            enabled = enabled,
            gender = gender,
            village = village,
            fields = PRIVACY_FIELD_OPTIONS.filter { it in selectedFields },
            visibility = visibility,
            applyNow = applyNow,
            savedBanner = strings.saPrivacySavedBanner,
            appliedBannerFormat = strings.saPrivacyAppliedBannerFormat,
        ) { err ->
            isSubmitting = false
            if (err != null) {
                formError = err
            } else {
                onSaved()
            }
        }
    }

    if (showApplyConfirm) {
        AlertDialog(
            onDismissRequest = { showApplyConfirm = false },
            title = { Text(strings.saPrivacyApplyConfirmTitle) },
            text = {
                Text(
                    String.format(
                        Locale.getDefault(),
                        strings.saPrivacyApplyConfirmFormat,
                        previewResult?.people ?: 0,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApplyConfirm = false
                        performSave(applyNow = true)
                    },
                    modifier = Modifier.testTag("sa_privacy_save_apply_confirm"),
                ) {
                    Text(strings.saPrivacySaveApplyButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyConfirm = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 580.dp)
                .testTag("sa_privacy_form_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (existing == null) strings.saPrivacyCreateTitle else strings.saPrivacyEditTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; formError = null },
                    label = { Text(strings.saPrivacyRuleNameLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_privacy_name_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (enabled) strings.saPrivacyEnabled else strings.saPrivacyDisabled,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("sa_privacy_enabled_switch"),
                    )
                }

                // Gender chips
                Text(
                    text = strings.saPrivacyGenderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PRIVACY_GENDER_OPTIONS.forEach { option ->
                        val label = option?.let { personGenderDisplay(it, strings) }
                            ?: strings.saPrivacyAnyOption
                        FilterChip(
                            selected = gender == option,
                            onClick = { if (!isSubmitting) gender = option },
                            label = { Text(label) },
                        )
                    }
                }

                // Village dropdown
                Text(
                    text = strings.saPrivacyVillageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                ExposedDropdownMenuBox(
                    expanded = villageExpanded,
                    onExpandedChange = { if (!isSubmitting) villageExpanded = !villageExpanded },
                ) {
                    OutlinedTextField(
                        value = village ?: strings.saPrivacyAnyOption,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isSubmitting,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = villageExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("sa_privacy_village_dropdown"),
                    )
                    ExposedDropdownMenu(
                        expanded = villageExpanded,
                        onDismissRequest = { villageExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.saPrivacyAnyOption) },
                            onClick = {
                                village = null
                                villageExpanded = false
                            },
                        )
                        villages.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v) },
                                onClick = {
                                    village = v
                                    villageExpanded = false
                                },
                            )
                        }
                    }
                }

                // Live Preview banner
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_privacy_preview_box"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.secondaryContainer.copy(alpha = 0.7f),
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        when {
                            previewLoading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        text = strings.saPrivacyPreviewLoading,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                            previewError != null -> {
                                Text(
                                    text = previewError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.error,
                                )
                            }
                            else -> {
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        strings.saPrivacyPreviewFormat,
                                        previewResult?.people ?: 0,
                                        previewResult?.families ?: 0,
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // Fields multi-select
                Text(
                    text = strings.saPrivacyFieldsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PRIVACY_FIELD_OPTIONS.forEach { field ->
                        val isSelected = field in selectedFields
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (!isSubmitting) {
                                    selectedFields = if (isSelected) {
                                        selectedFields - field
                                    } else {
                                        selectedFields + field
                                    }
                                    formError = null
                                }
                            },
                            label = { Text(privacyFieldLabel(field, strings)) },
                        )
                    }
                }

                // Visibility selector
                Text(
                    text = strings.saPrivacyVisibilityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VISIBILITY_OPTIONS.forEach { level ->
                        FilterChip(
                            selected = visibility == level,
                            onClick = { if (!isSubmitting) visibility = level },
                            label = { Text(visibilityLevelLabel(level, strings)) },
                        )
                    }
                }

                formError?.let { err ->
                    CleanErrorBox(
                        message = err,
                        modifier = Modifier.testTag("sa_privacy_form_error"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (validate()) performSave(applyNow = false) },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sa_privacy_save_button"),
                    ) {
                        Text(strings.saPrivacySaveButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { if (validate()) showApplyConfirm = true },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sa_privacy_save_apply_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                        } else {
                            Text(strings.saPrivacySaveApplyButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                    ) {
                        Text(strings.businessReportCancel)
                    }
                }
            }
        }
    }
}
