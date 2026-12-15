package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import com.example.feature.business.BusinessCityAssignment
import com.example.feature.business.BusinessRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAdminCityModeratorsUiState(
    val isLoading: Boolean = false,
    val assignments: List<BusinessCityAssignment> = emptyList(),
    val errorMessage: String? = null,
    val subAdmins: List<ManagedProfileRow> = emptyList(),
    val isLoadingSubAdmins: Boolean = false,
    val subAdminsError: String? = null,
    val isSaving: Boolean = false,
    val deletingId: String? = null,
    val actionError: String? = null,
    val successBanner: String? = null,
    val hasLoaded: Boolean = false,
)

class SuperAdminCityModeratorsViewModel(
    private val businessRepository: BusinessRepository = BusinessRepository(),
    private val superAdminRepository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminCityModeratorsUiState())
    val uiState: StateFlow<SuperAdminCityModeratorsUiState> = _uiState.asStateFlow()

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadAssignments()
        }
    }

    fun loadAssignments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, actionError = null) }
            businessRepository.listBusinessCityAssignments().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            assignments = list,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatCleanSupabaseError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun loadSubAdmins() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSubAdmins = true, subAdminsError = null) }
            superAdminRepository.listProfiles(role = "sub_admin", limit = 100, offset = 0).fold(
                onSuccess = { rows ->
                    _uiState.update {
                        it.copy(
                            isLoadingSubAdmins = false,
                            subAdmins = rows,
                            subAdminsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSubAdmins = false,
                            subAdminsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveAssignment(
        subAdminId: String,
        cityKey: String,
        successMessage: String,
        onSaved: () -> Unit,
    ) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, actionError = null, successBanner = null) }
            businessRepository.saveBusinessCityAssignment(
                subAdminId = subAdminId,
                cityKey = cityKey,
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            actionError = null,
                            successBanner = successMessage,
                        )
                    }
                    onSaved()
                    loadAssignments()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            actionError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun deleteAssignment(assignmentId: String, successMessage: String) {
        if (_uiState.value.deletingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingId = assignmentId, actionError = null, successBanner = null) }
            businessRepository.deleteBusinessCityAssignment(assignmentId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            deletingId = null,
                            actionError = null,
                            successBanner = successMessage,
                            assignments = state.assignments.filterNot { it.cleanId == assignmentId },
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            deletingId = null,
                            actionError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun clearSuccessBanner() {
        _uiState.update { it.copy(successBanner = null) }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminCityModeratorsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminCityModeratorsViewModel = viewModel(),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BusinessCityAssignment?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_city_moderators"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.cityModeratorsTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("city_moderators_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::loadAssignments,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.testTag("city_moderators_refresh"),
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
                    viewModel.clearActionError()
                    viewModel.loadSubAdmins()
                    showAddDialog = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(strings.cityModeratorsAddButton) },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("city_moderators_add_fab"),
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
                uiState.successBanner?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("city_moderators_success_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = viewModel::clearSuccessBanner,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.accountDialogOk,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                uiState.actionError?.let { err ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        CleanErrorBox(message = err)
                    }
                }

                PullToRefreshBox(
                    isRefreshing = uiState.isLoading && uiState.assignments.isNotEmpty(),
                    onRefresh = viewModel::loadAssignments,
                    modifier = Modifier.weight(1f),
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
                                contentAlignment = Alignment.Center,
                            ) {
                                CleanErrorBox(
                                    message = uiState.errorMessage.orEmpty(),
                                    onRetry = viewModel::loadAssignments,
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
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationCity,
                                        contentDescription = null,
                                        tint = colorScheme.outline,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Text(
                                        text = strings.cityModeratorsEmpty,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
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
                                items(
                                    items = uiState.assignments,
                                    key = { it.cleanId.ifEmpty { "${it.subAdminId}_${it.cityKey}" } },
                                ) { row ->
                                    val isDeleting = uiState.deletingId == row.cleanId
                                    CityModeratorRowCard(
                                        assignment = row,
                                        isDeleting = isDeleting,
                                        enabled = uiState.deletingId == null,
                                        onDeleteClick = { deleteTarget = row },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCityModeratorDialog(
            subAdmins = uiState.subAdmins,
            isLoadingSubAdmins = uiState.isLoadingSubAdmins,
            subAdminsError = uiState.subAdminsError,
            isSaving = uiState.isSaving,
            actionError = uiState.actionError,
            onRetrySubAdmins = viewModel::loadSubAdmins,
            onConfirm = { subAdminId, cityKey ->
                viewModel.saveAssignment(
                    subAdminId = subAdminId,
                    cityKey = cityKey,
                    successMessage = strings.cityModeratorsSavedBanner,
                    onSaved = { showAddDialog = false },
                )
            },
            onDismiss = {
                if (!uiState.isSaving) {
                    viewModel.clearActionError()
                    showAddDialog = false
                }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.cityModeratorsDeleteTitle) },
            text = {
                Text(
                    strings.cityModeratorsDeleteMessage(
                        target.subAdminName?.trim()?.takeIf { it.isNotEmpty() } ?: target.subAdminId.orEmpty(),
                        target.cityKey.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.cleanId
                        deleteTarget = null
                        if (id.isNotEmpty()) {
                            viewModel.deleteAssignment(
                                assignmentId = id,
                                successMessage = strings.cityModeratorsDeletedBanner,
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("city_moderators_delete_confirm"),
                ) {
                    Text(strings.cityModeratorsDeleteButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}

@Composable
private fun CityModeratorRowCard(
    assignment: BusinessCityAssignment,
    isDeleting: Boolean,
    enabled: Boolean,
    onDeleteClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val displayName = assignment.subAdminName?.trim()?.takeIf { it.isNotEmpty() }
        ?: assignment.subAdminId?.trim()?.takeIf { it.isNotEmpty() }
        ?: "—"
    val cityLabel = assignment.cityKey?.trim()?.takeIf { it.isNotEmpty() } ?: "—"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("city_moderator_card_${assignment.cleanId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = cityLabel,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    assignment.createdAt?.trim()?.take(10)?.takeIf { it.isNotEmpty() }?.let { date ->
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (isDeleting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.error,
                )
            } else {
                IconButton(
                    onClick = onDeleteClick,
                    enabled = enabled,
                    modifier = Modifier.testTag("city_moderator_delete_${assignment.cleanId}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.cityModeratorsDeleteButton,
                        tint = colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCityModeratorDialog(
    subAdmins: List<ManagedProfileRow>,
    isLoadingSubAdmins: Boolean,
    subAdminsError: String?,
    isSaving: Boolean,
    actionError: String?,
    onRetrySubAdmins: () -> Unit,
    onConfirm: (subAdminId: String, cityKey: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var searchQuery by remember { mutableStateOf("") }
    var selectedSubAdminId by remember { mutableStateOf<String?>(null) }
    var cityKey by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }

    val filteredSubAdmins = remember(subAdmins, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            subAdmins
        } else {
            subAdmins.filter { row ->
                (row.displayName?.lowercase()?.contains(q) == true) ||
                    (row.loginIdentifier?.lowercase()?.contains(q) == true) ||
                    (row.memberCode?.lowercase()?.contains(q) == true)
            }
        }
    }

    val trimmedCity = cityKey.trim()
    val valid = !selectedSubAdminId.isNullOrBlank() && trimmedCity.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.cityModeratorsAddTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.cityModeratorsPickSubAdminLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.cityModeratorsSearchSubAdminHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_moderator_subadmin_search"),
                )

                when {
                    isLoadingSubAdmins -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.primary,
                            )
                        }
                    }

                    subAdminsError != null -> {
                        CleanErrorBox(
                            message = subAdminsError,
                            onRetry = onRetrySubAdmins,
                        )
                    }

                    filteredSubAdmins.isEmpty() -> {
                        Text(
                            text = strings.cityModeratorsNoSubAdmins,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    else -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp),
                        ) {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(
                                    items = filteredSubAdmins,
                                    key = { it.id ?: it.loginIdentifier ?: it.hashCode().toString() },
                                ) { row ->
                                    val rowId = row.id?.trim().orEmpty()
                                    val selected = rowId.isNotEmpty() && selectedSubAdminId == rowId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.RadioButton) {
                                                if (rowId.isNotEmpty()) selectedSubAdminId = rowId
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("city_moderator_subadmin_option_$rowId"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = {
                                                if (rowId.isNotEmpty()) selectedSubAdminId = rowId
                                            },
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.displayName?.trim()?.takeIf { it.isNotEmpty() }
                                                    ?: row.loginIdentifier
                                                    ?: rowId,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            row.loginIdentifier?.trim()?.takeIf { it.isNotEmpty() }?.let { login ->
                                                Text(
                                                    text = login,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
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

                if (attempted && selectedSubAdminId.isNullOrBlank()) {
                    Text(
                        text = strings.cityModeratorsErrSubAdminRequired,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = cityKey,
                    onValueChange = { cityKey = it },
                    label = { Text(strings.cityModeratorsCityLabel) },
                    placeholder = { Text(strings.cityModeratorsCityHint) },
                    isError = attempted && trimmedCity.isEmpty(),
                    supportingText = if (attempted && trimmedCity.isEmpty()) {
                        { Text(strings.cityModeratorsErrCityRequired) }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_moderator_city_input"),
                )

                actionError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    val chosenId = selectedSubAdminId
                    if (valid && !chosenId.isNullOrBlank()) {
                        onConfirm(chosenId, trimmedCity)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("city_moderator_save_confirm"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                } else {
                    Text(strings.saPrivacySaveButton)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(strings.commonCancel)
            }
        },
    )
}
