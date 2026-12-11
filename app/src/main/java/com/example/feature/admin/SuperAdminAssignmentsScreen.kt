package com.example.feature.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.AddModerator
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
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
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.directory.DirectoryRepository
import com.example.feature.directory.Family
import com.example.feature.directory.SearchFamiliesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAdminAssignmentsUiState(
    val assignments: List<SubAdminAssignmentRow> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val deletingId: String? = null,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class SuperAdminAssignmentsViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
    private val directoryRepository: DirectoryRepository = DirectoryRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminAssignmentsUiState())
    val uiState: StateFlow<SuperAdminAssignmentsUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadAssignments(refresh = false)
        }
    }

    fun loadAssignments(refresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !refresh && it.assignments.isEmpty(),
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.listSubAdminAssignments()
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            assignments = list,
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

    suspend fun loadSubAdminsForPicker(search: String): Result<List<ManagedProfileRow>> {
        val result = repository.listProfiles(
            role = "sub_admin",
            limit = SuperAdminRepository.ACCOUNTS_PAGE_SIZE,
            offset = 0,
        )
        val q = search.trim().lowercase()
        return result.map { list ->
            if (q.isEmpty()) {
                list
            } else {
                list.filter { row ->
                    row.displayName.orEmpty().lowercase().contains(q) ||
                        row.loginIdentifier.orEmpty().lowercase().contains(q) ||
                        row.memberCode.orEmpty().lowercase().contains(q)
                }
            }
        }
    }

    suspend fun searchFamiliesForPicker(query: String): Result<List<Family>> =
        directoryRepository.searchFamilies(
            SearchFamiliesParams(
                query = query.trim().takeIf { it.isNotEmpty() },
                limit = 30,
                offset = 0,
            ),
        )

    fun createAssignment(
        subAdminId: String,
        familyRecordId: String?,
        villageCityKey: String?,
        areaKey: String?,
        permissions: SubAdminPermissionSet,
        successBanner: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.createSubAdminAssignment(
                subAdminId = subAdminId,
                familyRecordId = familyRecordId,
                villageCityKey = villageCityKey,
                areaKey = areaKey,
                permissions = permissions,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(bannerMessage = successBanner, errorMessage = null) }
                    onFinished(null)
                    loadAssignments(refresh = true)
                },
                onFailure = { error ->
                    onFinished(formatSuperAdminError(error))
                },
            )
        }
    }

    fun deleteAssignment(id: String) {
        if (_uiState.value.deletingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingId = id, errorMessage = null, bannerMessage = null) }
            repository.deleteSubAdminAssignment(id).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            deletingId = null,
                            assignments = cur.assignments.filterNot { it.id == id },
                        )
                    }
                    loadAssignments(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            deletingId = null,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperAdminAssignmentsScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminAssignmentsViewModel = viewModel(key = "super_admin_assignments_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteRow by remember { mutableStateOf<SubAdminAssignmentRow?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    if (pendingDeleteRow != null) {
        val target = pendingDeleteRow!!
        AlertDialog(
            onDismissRequest = { pendingDeleteRow = null },
            title = { Text(strings.saAssignmentDeleteTitle) },
            text = { Text(strings.saAssignmentDeleteMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingDeleteRow = null
                        if (!id.isNullOrBlank()) viewModel.deleteAssignment(id)
                    },
                    modifier = Modifier.testTag("sa_assignment_delete_confirm"),
                ) {
                    Text(strings.officerActionDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRow = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    if (showCreateDialog) {
        CreateAssignmentDialog(
            viewModel = viewModel,
            currentLanguage = currentLanguage,
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onCreated = { showCreateDialog = false },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_assignments"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTileAssignments,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_assignments_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadAssignments(refresh = true) },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                        modifier = Modifier.testTag("sa_assignments_refresh"),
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
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Outlined.AddModerator, contentDescription = null) },
                text = { Text(strings.saAssignmentCreateButton) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("sa_assignment_create_fab"),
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
                            .padding(horizontal = 16.dp, vertical = 6.dp),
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
                    onRefresh = { viewModel.loadAssignments(refresh = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        uiState.isLoading && uiState.assignments.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                            }
                        }

                        uiState.errorMessage != null && uiState.assignments.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                CleanErrorBox(
                                    title = strings.adminTileAssignments,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.loadAssignments(refresh = false) },
                                )
                            }
                        }

                        uiState.assignments.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.saAssignmentsEmpty,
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
                                            onRetry = { viewModel.loadAssignments(refresh = true) },
                                        )
                                    }
                                }

                                items(
                                    items = uiState.assignments,
                                    key = { it.id ?: "${it.subAdminId}_${it.createdAt}" },
                                ) { row ->
                                    AssignmentRowCard(
                                        row = row,
                                        isDeleting = !row.id.isNullOrBlank() && uiState.deletingId == row.id,
                                        strings = strings,
                                        onDelete = { pendingDeleteRow = row },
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
private fun AssignmentRowCard(
    row: SubAdminAssignmentRow,
    isDeleting: Boolean,
    strings: AppStrings,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val scopeParts = buildList {
        val familyLabel = listOfNotNull(
            row.headNameGu?.takeIf { it.isNotBlank() },
            row.familyCode?.takeIf { it.isNotBlank() }?.let { "($it)" },
        ).joinToString(" ")
        if (familyLabel.isNotBlank()) add(familyLabel)
        row.villageCityKey?.takeIf { it.isNotBlank() }?.let { add("${strings.fieldVillage}: $it") }
        row.areaKey?.takeIf { it.isNotBlank() }?.let { add("${strings.fieldArea}: $it") }
    }
    val enabledPerms = row.enabledPermissionKeys()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_assignment_card_${row.id ?: "unknown"}"),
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = row.subAdminName?.takeIf { it.isNotBlank() } ?: row.subAdminId ?: "—",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (scopeParts.isNotEmpty()) {
                        Text(
                            text = scopeParts.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!row.id.isNullOrBlank()) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("sa_assignment_delete_${row.id}"),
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

            if (enabledPerms.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    enabledPerms.forEach { key ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = subAdminPermissionLabel(key, strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateAssignmentDialog(
    viewModel: SuperAdminAssignmentsViewModel,
    currentLanguage: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    var selectedSubAdmin by remember { mutableStateOf<ManagedProfileRow?>(null) }
    var selectedFamily by remember { mutableStateOf<Family?>(null) }
    var villageKey by remember { mutableStateOf("") }
    var areaKey by remember { mutableStateOf("") }
    var permissions by remember { mutableStateOf(SubAdminPermissionSet()) }

    var showSubAdminPicker by remember { mutableStateOf(false) }
    var showFamilyPicker by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    if (showSubAdminPicker) {
        SearchablePickerDialog(
            title = strings.saAssignmentPickSubAdminTitle,
            searchHint = strings.personAccountPickerSearchHint,
            emptyMessage = strings.saAccountsEmpty,
            onSearch = { q -> viewModel.loadSubAdminsForPicker(q) },
            itemKey = { it.id ?: "${it.displayName}_${it.loginIdentifier}" },
            onSelect = { profile ->
                selectedSubAdmin = profile
                formError = null
                showSubAdminPicker = false
            },
            onDismiss = { showSubAdminPicker = false },
            testTagPrefix = "sa_picker_sub_admin",
        ) { profile ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = profile.displayName?.takeIf { it.isNotBlank() }
                        ?: profile.loginIdentifier
                        ?: profile.id.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                )
                profile.loginIdentifier?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showFamilyPicker) {
        SearchablePickerDialog(
            title = strings.personPickerFamilyTitle,
            searchHint = strings.directorySearchPlaceholder,
            emptyMessage = strings.personPickerFamilyEmpty,
            onSearch = { q -> viewModel.searchFamiliesForPicker(q) },
            itemKey = { it.id },
            onSelect = { family ->
                selectedFamily = family
                formError = null
                showFamilyPicker = false
            },
            onDismiss = { showFamilyPicker = false },
            testTagPrefix = "sa_picker_family",
        ) { family ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = family.displayHeadName(currentLanguage),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(
                    family.familyCode?.takeIf { it.isNotBlank() },
                    family.displayLocationLine(currentLanguage),
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("sa_create_assignment_dialog"),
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
                    text = strings.saAssignmentCreateTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                // Sub-admin picker trigger
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSubmitting, role = Role.Button) {
                            showSubAdminPicker = true
                        }
                        .testTag("sa_assignment_sub_admin_selector"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = selectedSubAdmin?.displayName?.takeIf { it.isNotBlank() }
                                ?: selectedSubAdmin?.loginIdentifier
                                ?: strings.saAssignmentPickSubAdmin,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedSubAdmin == null) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = strings.saAssignmentScopeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = strings.saAssignmentScopeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )

                // Family picker trigger
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSubmitting, role = Role.Button) {
                            showFamilyPicker = true
                        }
                        .testTag("sa_assignment_family_selector"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        val famLabel = selectedFamily?.let { fam ->
                            listOfNotNull(
                                fam.displayHeadName(currentLanguage),
                                fam.familyCode?.takeIf { it.isNotBlank() }?.let { "($it)" },
                            ).joinToString(" ")
                        }
                        Text(
                            text = famLabel ?: strings.saAssignmentPickFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedFamily == null) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selectedFamily != null && !isSubmitting) {
                            IconButton(
                                onClick = { selectedFamily = null },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.saAssignmentClearFamily,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = villageKey,
                    onValueChange = { villageKey = it; formError = null },
                    label = { Text(strings.saAssignmentVillageKeyLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_assignment_village_key"),
                )

                OutlinedTextField(
                    value = areaKey,
                    onValueChange = { areaKey = it; formError = null },
                    label = { Text(strings.saAssignmentAreaKeyLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_assignment_area_key"),
                )

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = strings.saAssignmentPermissionsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )

                PermissionSwitchRow(
                    label = strings.saPermView,
                    checked = permissions.view,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(view = it) },
                )
                PermissionSwitchRow(
                    label = strings.saPermEdit,
                    checked = permissions.edit,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(edit = it) },
                )
                PermissionSwitchRow(
                    label = strings.saPermUploadPhoto,
                    checked = permissions.uploadPhoto,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(uploadPhoto = it) },
                )
                PermissionSwitchRow(
                    label = strings.saPermManageMobile,
                    checked = permissions.manageMobile,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(manageMobile = it) },
                )
                PermissionSwitchRow(
                    label = strings.saPermReviewCorrections,
                    checked = permissions.reviewCorrections,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(reviewCorrections = it) },
                )
                PermissionSwitchRow(
                    label = strings.saPermRestore,
                    checked = permissions.restore,
                    enabled = !isSubmitting,
                    onCheckedChange = { permissions = permissions.copy(restore = it) },
                )

                formError?.let { err ->
                    CleanErrorBox(
                        message = err,
                        modifier = Modifier.testTag("sa_create_assignment_error"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                    ) {
                        Text(strings.businessReportCancel)
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val subAdminId = selectedSubAdmin?.id?.trim()
                            val cleanVillage = villageKey.trim().takeIf { it.isNotEmpty() }
                            val cleanArea = areaKey.trim().takeIf { it.isNotEmpty() }
                            val famId = selectedFamily?.id?.trim()?.takeIf { it.isNotEmpty() }
                            when {
                                subAdminId.isNullOrEmpty() -> {
                                    formError = strings.saAssignmentErrSubAdminRequired
                                    return@Button
                                }
                                famId == null && cleanVillage == null && cleanArea == null -> {
                                    formError = strings.saAssignmentErrScopeRequired
                                    return@Button
                                }
                            }
                            isSubmitting = true
                            formError = null
                            viewModel.createAssignment(
                                subAdminId = subAdminId,
                                familyRecordId = famId,
                                villageCityKey = cleanVillage,
                                areaKey = cleanArea,
                                permissions = permissions,
                                successBanner = strings.saAssignmentCreatedBanner,
                            ) { err ->
                                isSubmitting = false
                                if (err != null) {
                                    formError = err
                                } else {
                                    onCreated()
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("sa_assignment_submit"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                        } else {
                            Text(strings.saAssignmentCreateButton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}
