package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import com.example.core.ui.LoadMoreOnScroll
import com.example.core.ui.PaginationFooter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAdminAccountsUiState(
    val selectedRole: AccountRoleFilter = AccountRoleFilter.ALL,
    val profiles: List<ManagedProfileRow> = emptyList(),
    val currentUserId: String? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val busyProfileId: String? = null,
    val errorMessage: String? = null,
    val loadMoreError: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
    val scrollResetToken: Int = 0,
)

class SuperAdminAccountsViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SuperAdminAccountsUiState(currentUserId = repository.currentUserId()),
    )
    val uiState: StateFlow<SuperAdminAccountsUiState> = _uiState.asStateFlow()

    val listState: LazyListState = LazyListState()

    private var requestSeq = 0L
    private var currentOffset = 0
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadAccounts(refresh = false, resetScroll = false)
        }
    }

    fun selectRoleFilter(filter: AccountRoleFilter) {
        if (_uiState.value.selectedRole == filter && _uiState.value.hasLoaded) return
        _uiState.update { it.copy(selectedRole = filter, errorMessage = null, loadMoreError = null) }
        loadAccounts(refresh = false, resetScroll = true)
    }

    fun loadAccounts(refresh: Boolean = false, resetScroll: Boolean = false) {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        val seq = ++requestSeq
        val roleFilter = _uiState.value.selectedRole
        currentOffset = 0
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentUserId = repository.currentUserId() ?: it.currentUserId,
                    isLoading = !refresh && it.profiles.isEmpty(),
                    isRefreshing = refresh,
                    isLoadingMore = false,
                    errorMessage = null,
                    loadMoreError = null,
                    scrollResetToken = if (resetScroll) it.scrollResetToken + 1 else it.scrollResetToken,
                )
            }
            val result = repository.listProfiles(
                role = roleFilter.rpcValue,
                limit = SuperAdminRepository.ACCOUNTS_PAGE_SIZE,
                offset = 0,
            )
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    currentOffset = list.size
                    _uiState.update {
                        it.copy(
                            profiles = list,
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            hasMore = list.size >= SuperAdminRepository.ACCOUNTS_PAGE_SIZE,
                            errorMessage = null,
                            loadMoreError = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = formatSuperAdminError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return
        val offset = currentOffset
        val seq = requestSeq
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            val result = repository.listProfiles(
                role = state.selectedRole.rpcValue,
                limit = SuperAdminRepository.ACCOUNTS_PAGE_SIZE,
                offset = offset,
            )
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { nextPage ->
                    currentOffset = offset + nextPage.size
                    _uiState.update { cur ->
                        val existingIds = cur.profiles.mapNotNull { it.id }.toSet()
                        val merged = cur.profiles + nextPage.filter { it.id == null || it.id !in existingIds }
                        cur.copy(
                            profiles = merged,
                            isLoadingMore = false,
                            hasMore = nextPage.size >= SuperAdminRepository.ACCOUNTS_PAGE_SIZE,
                            loadMoreError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            loadMoreError = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun setProfileActive(profileId: String, active: Boolean) {
        if (_uiState.value.busyProfileId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyProfileId = profileId, errorMessage = null, bannerMessage = null) }
            repository.setProfileActive(profileId = profileId, active = active).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            busyProfileId = null,
                            profiles = cur.profiles.map { row ->
                                if (row.id == profileId) row.copy(isActive = active) else row
                            },
                        )
                    }
                    loadAccounts(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            busyProfileId = null,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun provisionAccount(
        displayName: String,
        role: String,
        password: String,
        loginIdentifier: String,
        email: String,
        memberCode: String,
        successBanner: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.provisionAccount(
                displayName = displayName,
                role = role,
                password = password,
                loginIdentifier = loginIdentifier,
                email = email,
                memberCode = memberCode,
            )
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(bannerMessage = successBanner, errorMessage = null) }
                    onFinished(null)
                    loadAccounts(refresh = true)
                },
                onFailure = { error ->
                    onFinished(formatSuperAdminError(error))
                },
            )
        }
    }

    fun resetPassword(
        profileId: String,
        password: String,
        successBanner: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.resetAccountPassword(profileId = profileId, password = password)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(bannerMessage = successBanner, errorMessage = null) }
                    onFinished(null)
                },
                onFailure = { error ->
                    onFinished(formatSuperAdminError(error))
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
fun SuperAdminAccountsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminAccountsViewModel = viewModel(key = "super_admin_accounts_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = viewModel.listState
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeactivateRow by remember { mutableStateOf<ManagedProfileRow?>(null) }
    var pendingResetRow by remember { mutableStateOf<ManagedProfileRow?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    LaunchedEffect(uiState.scrollResetToken) {
        if (uiState.scrollResetToken > 0) {
            listState.scrollToItem(0)
        }
    }

    if (pendingDeactivateRow != null) {
        val target = pendingDeactivateRow!!
        AlertDialog(
            onDismissRequest = { pendingDeactivateRow = null },
            title = { Text(strings.saDeactivateConfirmTitle) },
            text = {
                Text(
                    text = buildString {
                        append(target.displayName?.takeIf { it.isNotBlank() } ?: target.loginIdentifier.orEmpty())
                        append("\n\n")
                        append(strings.saDeactivateConfirmMessage)
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingDeactivateRow = null
                        if (!id.isNullOrBlank()) {
                            viewModel.setProfileActive(profileId = id, active = false)
                        }
                    },
                    modifier = Modifier.testTag("sa_deactivate_confirm_button"),
                ) {
                    Text(strings.saDeactivateAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeactivateRow = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    if (showCreateDialog) {
        CreateAccountDialog(
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onSubmit = { displayName, role, password, loginIdentifier, email, memberCode, onResult ->
                viewModel.provisionAccount(
                    displayName = displayName,
                    role = role,
                    password = password,
                    loginIdentifier = loginIdentifier,
                    email = email,
                    memberCode = memberCode,
                    successBanner = strings.saAccountCreatedBanner,
                    onFinished = { err ->
                        onResult(err?.let { localizeAdminEdgeError(it, strings) })
                        if (err == null) showCreateDialog = false
                    },
                )
            },
        )
    }

    if (pendingResetRow != null) {
        val target = pendingResetRow!!
        val targetId = target.id
        if (!targetId.isNullOrBlank()) {
            ResetPasswordDialog(
                accountLabel = target.displayName?.takeIf { it.isNotBlank() }
                    ?: target.loginIdentifier
                    ?: targetId,
                strings = strings,
                onDismiss = { pendingResetRow = null },
                onSubmit = { password, onResult ->
                    viewModel.resetPassword(
                        profileId = targetId,
                        password = password,
                        successBanner = strings.saResetPasswordSuccess,
                        onFinished = { err ->
                            onResult(err?.let { localizeAdminEdgeError(it, strings) })
                            if (err == null) pendingResetRow = null
                        },
                    )
                },
            )
        } else {
            pendingResetRow = null
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_accounts"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTileAccounts,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_accounts_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadAccounts(refresh = true) },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                        modifier = Modifier.testTag("sa_accounts_refresh"),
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
                icon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                text = { Text(strings.saCreateAccountButton) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("sa_create_account_fab"),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccountRoleFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.selectedRole == filter,
                            onClick = { viewModel.selectRoleFilter(filter) },
                            label = { Text(filter.label(strings)) },
                            modifier = Modifier.testTag("sa_accounts_filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                uiState.bannerMessage?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("sa_accounts_banner"),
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
                    onRefresh = { viewModel.loadAccounts(refresh = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        uiState.isLoading && uiState.profiles.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                            }
                        }

                        uiState.errorMessage != null && uiState.profiles.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                CleanErrorBox(
                                    title = strings.adminTileAccounts,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.loadAccounts(refresh = false) },
                                    modifier = Modifier.testTag("sa_accounts_error"),
                                )
                            }
                        }

                        uiState.profiles.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.saAccountsEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            LoadMoreOnScroll(
                                listState = listState,
                                enabled = uiState.hasMore && !uiState.isLoading && !uiState.isRefreshing && !uiState.isLoadingMore,
                                hasError = uiState.loadMoreError != null,
                                onLoadMore = viewModel::loadMore,
                            )

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (uiState.errorMessage != null) {
                                    item(key = "inline_error") {
                                        CleanErrorBox(
                                            message = uiState.errorMessage!!,
                                            onRetry = { viewModel.loadAccounts(refresh = true) },
                                        )
                                    }
                                }

                                items(
                                    items = uiState.profiles,
                                    key = { row -> row.id ?: "${row.loginIdentifier}_${row.createdAt}" },
                                ) { row ->
                                    val isOwnAccount = !row.id.isNullOrBlank() && row.id == uiState.currentUserId
                                    val isBusy = !row.id.isNullOrBlank() && uiState.busyProfileId == row.id
                                    AccountProfileCard(
                                        row = row,
                                        isOwnAccount = isOwnAccount,
                                        isBusy = isBusy,
                                        strings = strings,
                                        onToggleActive = { targetActive ->
                                            val id = row.id ?: return@AccountProfileCard
                                            if (!targetActive) {
                                                pendingDeactivateRow = row
                                            } else {
                                                viewModel.setProfileActive(profileId = id, active = true)
                                            }
                                        },
                                        onResetPassword = { pendingResetRow = row },
                                    )
                                }

                                if (uiState.isLoadingMore || uiState.loadMoreError != null) {
                                    item(key = "sa_accounts_pagination_footer") {
                                        PaginationFooter(
                                            isLoadingMore = uiState.isLoadingMore,
                                            errorMessage = uiState.loadMoreError,
                                            onRetry = viewModel::loadMore,
                                            loadingTestTag = "sa_accounts_loading_footer",
                                            errorTestTag = "sa_accounts_error_footer",
                                            retryTestTag = "sa_accounts_retry_button",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountProfileCard(
    row: ManagedProfileRow,
    isOwnAccount: Boolean,
    isBusy: Boolean,
    strings: AppStrings,
    onToggleActive: (Boolean) -> Unit,
    onResetPassword: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val roleText = when (row.normalizedRole) {
        "super_admin" -> strings.roleSuperAdmin
        "sub_admin" -> strings.roleSubAdmin
        else -> strings.roleMember
    }
    val active = row.effectiveIsActive
    val canResetPassword = !isOwnAccount && !row.isSuperAdmin && !row.id.isNullOrBlank()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_account_card_${row.id ?: "unknown"}"),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = row.displayName?.takeIf { it.isNotBlank() }
                            ?: row.loginIdentifier?.takeIf { it.isNotBlank() }
                            ?: "—",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        row.loginIdentifier?.takeIf { it.isNotBlank() },
                        row.memberCode?.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!isOwnAccount && !row.id.isNullOrBlank()) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Switch(
                            checked = active,
                            onCheckedChange = onToggleActive,
                            modifier = Modifier.testTag("sa_account_switch_${row.id}"),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colorScheme.secondaryContainer else colorScheme.errorContainer,
                ) {
                    Text(
                        text = if (active) strings.saStatusActive else strings.saStatusInactive,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) colorScheme.onSecondaryContainer else colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.primaryContainer,
                ) {
                    Text(
                        text = roleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (canResetPassword) {
                HorizontalDivider(color = colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onResetPassword,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("sa_account_reset_pwd_${row.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockReset,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.saResetPasswordButton)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateAccountDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (
        displayName: String,
        role: String,
        password: String,
        loginIdentifier: String,
        email: String,
        memberCode: String,
        onResult: (errorMessage: String?) -> Unit,
    ) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var displayName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("member") }
    var loginIdentifier by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var memberCode by remember { mutableStateOf("") }
    // Ephemeral password state only — never saved, never logged, cleared after every use.
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun clearPasswords() {
        password = ""
        confirmPassword = ""
    }

    DisposableEffect(Unit) {
        onDispose { clearPasswords() }
    }

    Dialog(
        onDismissRequest = {
            if (!isSubmitting) {
                clearPasswords()
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("sa_create_account_dialog"),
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
                    text = strings.saCreateAccountTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; formError = null },
                    label = { Text(strings.saDisplayNameLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_create_display_name"),
                )

                Text(
                    text = strings.saRoleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = role == "member",
                        onClick = {
                            if (!isSubmitting) {
                                role = "member"
                                email = ""
                                formError = null
                            }
                        },
                        label = { Text(strings.roleMember) },
                        modifier = Modifier.testTag("sa_create_role_member"),
                    )
                    FilterChip(
                        selected = role == "sub_admin",
                        onClick = {
                            if (!isSubmitting) {
                                role = "sub_admin"
                                formError = null
                            }
                        },
                        label = { Text(strings.roleSubAdmin) },
                        modifier = Modifier.testTag("sa_create_role_sub_admin"),
                    )
                }

                if (role == "sub_admin") {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; formError = null },
                        label = { Text(strings.saEmailRequiredLabel) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_create_email"),
                    )
                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = { loginIdentifier = it; formError = null },
                        label = { Text(strings.saLoginIdOptionalLabel) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_create_login_id"),
                    )
                } else {
                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = { loginIdentifier = it; formError = null },
                        label = { Text(strings.saLoginIdLabel) },
                        supportingText = { Text(strings.saLoginIdMemberHint) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_create_login_id"),
                    )
                }

                OutlinedTextField(
                    value = memberCode,
                    onValueChange = { memberCode = it; formError = null },
                    label = { Text(strings.saMemberCodeOptionalLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_create_member_code"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; formError = null },
                    label = { Text(strings.saPasswordLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) strings.saHidePasswordCd else strings.saShowPasswordCd,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_create_password"),
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; formError = null },
                    label = { Text(strings.saConfirmPasswordLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                            Icon(
                                imageVector = if (showConfirmPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showConfirmPassword) strings.saHidePasswordCd else strings.saShowPasswordCd,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_create_confirm_password"),
                )

                formError?.let { err ->
                    CleanErrorBox(
                        message = err,
                        modifier = Modifier.testTag("sa_create_account_error"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            clearPasswords()
                            onDismiss()
                        },
                        enabled = !isSubmitting,
                    ) {
                        Text(strings.businessReportCancel)
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val validationError = when {
                                !isValidAccountDisplayName(displayName) -> strings.saErrDisplayName
                                role == "member" && loginIdentifier.trim().isEmpty() -> strings.saErrLoginIdRequired
                                role == "sub_admin" && !isValidSubAdminEmail(email) -> strings.saErrEmailRequired
                                !isValidOptionalMemberCode(memberCode) -> strings.saErrMemberCode
                                !isValidAccountPassword(password) -> strings.saErrPasswordLength
                                password != confirmPassword -> strings.saErrPasswordMismatch
                                else -> null
                            }
                            if (validationError != null) {
                                formError = validationError
                                return@Button
                            }
                            val pwdToSend = password
                            clearPasswords()
                            isSubmitting = true
                            formError = null
                            onSubmit(
                                displayName,
                                role,
                                pwdToSend,
                                loginIdentifier,
                                if (role == "sub_admin") email else "",
                                memberCode,
                            ) { err ->
                                isSubmitting = false
                                clearPasswords()
                                if (err != null) {
                                    formError = err
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("sa_create_account_submit"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                        } else {
                            Text(strings.saCreateAccountButton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetPasswordDialog(
    accountLabel: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (password: String, onResult: (errorMessage: String?) -> Unit) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Ephemeral password state only — cleared after every use and on dispose.
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun clearPasswords() {
        password = ""
        confirmPassword = ""
    }

    DisposableEffect(Unit) {
        onDispose { clearPasswords() }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) {
                clearPasswords()
                onDismiss()
            }
        },
        title = { Text(strings.saResetPasswordTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = accountLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; formError = null },
                    label = { Text(strings.saPasswordLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) strings.saHidePasswordCd else strings.saShowPasswordCd,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_reset_password_input"),
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; formError = null },
                    label = { Text(strings.saConfirmPasswordLabel) },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                            Icon(
                                imageVector = if (showConfirmPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showConfirmPassword) strings.saHidePasswordCd else strings.saShowPasswordCd,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_reset_password_confirm"),
                )

                formError?.let { err ->
                    CleanErrorBox(
                        message = err,
                        modifier = Modifier.testTag("sa_reset_password_error"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validationError = when {
                        !isValidAccountPassword(password) -> strings.saErrPasswordLength
                        password != confirmPassword -> strings.saErrPasswordMismatch
                        else -> null
                    }
                    if (validationError != null) {
                        formError = validationError
                        return@Button
                    }
                    val pwdToSend = password
                    clearPasswords()
                    isSubmitting = true
                    formError = null
                    onSubmit(pwdToSend) { err ->
                        isSubmitting = false
                        clearPasswords()
                        if (err != null) formError = err
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("sa_reset_password_submit"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                } else {
                    Text(strings.saResetPasswordButton)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    clearPasswords()
                    onDismiss()
                },
                enabled = !isSubmitting,
            ) {
                Text(strings.businessReportCancel)
            }
        },
    )
}
