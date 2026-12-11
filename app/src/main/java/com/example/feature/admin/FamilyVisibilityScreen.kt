package com.example.feature.admin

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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

data class FamilyVisibilityUiState(
    val familyId: String = "",
    val recordVisibility: String = "members",
    val fieldVisibility: Map<String, String> = FAMILY_VISIBILITY_FIELD_KEYS.associateWith { "members" },
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val busyRecord: Boolean = false,
    val busyFieldKeys: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class FamilyVisibilityViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyVisibilityUiState())
    val uiState: StateFlow<FamilyVisibilityUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun load(familyId: String, initialRecordVisibility: String?, refresh: Boolean = false) {
        val normalizedRecord = normalizeVisibility(initialRecordVisibility)
        val isNewFamily = _uiState.value.familyId != familyId
        if (!refresh && !isNewFamily && (_uiState.value.hasLoaded || _uiState.value.isLoading)) return
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update { cur ->
                cur.copy(
                    familyId = familyId,
                    recordVisibility = if (isNewFamily) normalizedRecord else cur.recordVisibility,
                    isLoading = !refresh && (isNewFamily || !cur.hasLoaded),
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.listFieldVisibility(familyId)
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { rows ->
                    val byKey = rows.mapNotNull { row ->
                        val k = row.fieldKey?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                        k to normalizeVisibility(row.visibility)
                    }.toMap()
                    val merged = FAMILY_VISIBILITY_FIELD_KEYS.associateWith { key ->
                        byKey[key] ?: "members"
                    }
                    _uiState.update {
                        it.copy(
                            fieldVisibility = merged,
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

    fun updateFieldVisibility(
        fieldKey: String,
        newVisibility: String,
        updatedBanner: String,
        onMutated: () -> Unit,
    ) {
        val state = _uiState.value
        val familyId = state.familyId
        if (familyId.isBlank() || fieldKey in state.busyFieldKeys) return
        val previous = state.fieldVisibility[fieldKey] ?: "members"
        if (previous == newVisibility) return

        viewModelScope.launch {
            _uiState.update { cur ->
                cur.copy(
                    fieldVisibility = cur.fieldVisibility + (fieldKey to newVisibility),
                    busyFieldKeys = cur.busyFieldKeys + fieldKey,
                    errorMessage = null,
                    bannerMessage = null,
                )
            }
            repository.setFieldVisibility(
                familyId = familyId,
                fieldKey = fieldKey,
                visibility = newVisibility,
            ).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            busyFieldKeys = cur.busyFieldKeys - fieldKey,
                            bannerMessage = updatedBanner,
                        )
                    }
                    onMutated()
                },
                onFailure = { error ->
                    _uiState.update { cur ->
                        cur.copy(
                            fieldVisibility = cur.fieldVisibility + (fieldKey to previous),
                            busyFieldKeys = cur.busyFieldKeys - fieldKey,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun updateRecordVisibility(
        newVisibility: String,
        updatedBanner: String,
        onMutated: () -> Unit,
    ) {
        val state = _uiState.value
        val familyId = state.familyId
        if (familyId.isBlank() || state.busyRecord) return
        val previous = state.recordVisibility
        if (previous == newVisibility) return

        viewModelScope.launch {
            _uiState.update { cur ->
                cur.copy(
                    recordVisibility = newVisibility,
                    busyRecord = true,
                    errorMessage = null,
                    bannerMessage = null,
                )
            }
            repository.setRecordVisibility(
                familyId = familyId,
                visibility = newVisibility,
            ).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            busyRecord = false,
                            bannerMessage = updatedBanner,
                        )
                    }
                    onMutated()
                },
                onFailure = { error ->
                    _uiState.update { cur ->
                        cur.copy(
                            recordVisibility = previous,
                            busyRecord = false,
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

    private fun normalizeVisibility(raw: String?): String =
        when (raw?.trim()?.lowercase(Locale.US)) {
            "public" -> "public"
            "private" -> "private"
            else -> "members"
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyVisibilityScreen(
    familyId: String,
    familyTitle: String,
    initialRecordVisibility: String?,
    onBackClick: () -> Unit,
    onVisibilityChanged: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FamilyVisibilityViewModel = viewModel(key = "family_visibility_$familyId"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var confirmPublicRecord by remember { mutableStateOf(false) }

    LaunchedEffect(familyId) {
        viewModel.load(
            familyId = familyId,
            initialRecordVisibility = initialRecordVisibility,
            refresh = false,
        )
    }

    if (confirmPublicRecord) {
        AlertDialog(
            onDismissRequest = { confirmPublicRecord = false },
            title = { Text(strings.familyVisibilityPublicConfirmTitle) },
            text = { Text(strings.familyVisibilityPublicConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmPublicRecord = false
                        viewModel.updateRecordVisibility(
                            newVisibility = "public",
                            updatedBanner = strings.familyVisibilityUpdatedBanner,
                            onMutated = onVisibilityChanged,
                        )
                    },
                    modifier = Modifier.testTag("family_visibility_confirm_public"),
                ) {
                    Text(strings.saVisibilityPublic)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPublicRecord = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_family_visibility"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.familyVisibilityTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (familyTitle.isNotBlank()) {
                            Text(
                                text = familyTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("family_visibility_back"),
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
                            viewModel.load(
                                familyId = familyId,
                                initialRecordVisibility = uiState.recordVisibility,
                                refresh = true,
                            )
                        },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = {
                    viewModel.load(
                        familyId = familyId,
                        initialRecordVisibility = uiState.recordVisibility,
                        refresh = true,
                    )
                },
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                when {
                    uiState.isLoading && !uiState.hasLoaded -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .navigationBarsPadding(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            uiState.bannerMessage?.let { banner ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("family_visibility_banner"),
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

                            uiState.errorMessage?.let { err ->
                                CleanErrorBox(
                                    message = err,
                                    onRetry = {
                                        viewModel.load(
                                            familyId = familyId,
                                            initialRecordVisibility = uiState.recordVisibility,
                                            refresh = true,
                                        )
                                    },
                                    modifier = Modifier.testTag("family_visibility_error"),
                                )
                            }

                            // Record-level visibility card
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("family_visibility_record_card"),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = strings.familyVisibilityRecordTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colorScheme.onSurface,
                                        )
                                        if (uiState.busyRecord) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        }
                                    }
                                    VisibilityOptionRow(
                                        selected = uiState.recordVisibility,
                                        enabled = !uiState.busyRecord,
                                        strings = strings,
                                        testTagPrefix = "family_record_vis",
                                        onSelect = { level ->
                                            if (level == "public" && uiState.recordVisibility != "public") {
                                                confirmPublicRecord = true
                                            } else {
                                                viewModel.updateRecordVisibility(
                                                    newVisibility = level,
                                                    updatedBanner = strings.familyVisibilityUpdatedBanner,
                                                    onMutated = onVisibilityChanged,
                                                )
                                            }
                                        },
                                    )
                                }
                            }

                            // Field-level visibility section
                            Text(
                                text = strings.familyVisibilityFieldsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onBackground,
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    FAMILY_VISIBILITY_FIELD_KEYS.forEachIndexed { idx, key ->
                                        val selected = uiState.fieldVisibility[key] ?: "members"
                                        val isBusy = key in uiState.busyFieldKeys
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = familyVisibilityFieldLabel(key, strings),
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                    color = colorScheme.onSurface,
                                                )
                                                if (isBusy) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                    )
                                                }
                                            }
                                            VisibilityOptionRow(
                                                selected = selected,
                                                enabled = !isBusy,
                                                strings = strings,
                                                testTagPrefix = "family_field_vis_$key",
                                                onSelect = { level ->
                                                    viewModel.updateFieldVisibility(
                                                        fieldKey = key,
                                                        newVisibility = level,
                                                        updatedBanner = strings.familyVisibilityUpdatedBanner,
                                                        onMutated = onVisibilityChanged,
                                                    )
                                                },
                                            )
                                        }
                                        if (idx < FAMILY_VISIBILITY_FIELD_KEYS.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisibilityOptionRow(
    selected: String,
    enabled: Boolean,
    strings: AppStrings,
    testTagPrefix: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VISIBILITY_OPTIONS.forEach { level ->
            FilterChip(
                selected = selected == level,
                onClick = { if (enabled) onSelect(level) },
                enabled = enabled,
                label = {
                    Text(
                        text = visibilityLevelLabel(level, strings),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag("${testTagPrefix}_$level"),
            )
        }
    }
}
