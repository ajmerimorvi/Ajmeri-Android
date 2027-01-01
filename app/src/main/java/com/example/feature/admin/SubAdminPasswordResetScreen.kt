package com.example.feature.admin

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.MoreStatusView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubAdminPasswordResetUiState(
    val members: List<PasswordResetMemberRow> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
) {
    val filteredMembers: List<PasswordResetMemberRow>
        get() = if (searchQuery.isBlank()) {
            members
        } else {
            members.filter { it.matchesQuery(searchQuery) }
        }
}

class SubAdminPasswordResetViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubAdminPasswordResetUiState())
    val uiState: StateFlow<SubAdminPasswordResetUiState> = _uiState.asStateFlow()

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadMembers()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun loadMembers(clearBanner: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    bannerMessage = if (clearBanner) null else it.bannerMessage,
                )
            }
            repository.listPasswordResetMembers().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            members = list,
                            isLoading = false,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatAccountLifecycleError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    /**
     * Resets a member's password via `admin-reset-password`.
     * Never stores or logs the password in ViewModel state.
     */
    fun resetPassword(
        profileId: String,
        manualPassword: String?,
        generateByServer: Boolean,
        successBanner: String,
        onResult: (revealedPassword: String?, errorMessage: String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.resetMemberPasswordForSubAdmin(
                profileId = profileId,
                manualPassword = manualPassword,
                generateByServer = generateByServer,
            ).fold(
                onSuccess = { serverPassword ->
                    _uiState.update { it.copy(bannerMessage = successBanner, errorMessage = null) }
                    val oneTimePassword = if (generateByServer) serverPassword else manualPassword
                    onResult(oneTimePassword, null)
                },
                onFailure = { error ->
                    onResult(null, formatAccountLifecycleError(error))
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubAdminPasswordResetScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubAdminPasswordResetViewModel = viewModel(key = "sub_admin_pwd_reset_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var targetMember by remember { mutableStateOf<PasswordResetMemberRow?>(null) }
    // Ephemeral one-time reveal state — never rememberSaveable, never logged, cleared immediately on close.
    var revealedMemberLabel by remember { mutableStateOf<String?>(null) }
    var revealedPassword by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    DisposableEffect(Unit) {
        onDispose {
            revealedPassword = null
            revealedMemberLabel = null
        }
    }

    targetMember?.let { member ->
        SubAdminResetPasswordDialog(
            member = member,
            strings = strings,
            onDismiss = { targetMember = null },
            onSubmit = { manualPassword, generateByServer, onFinished ->
                viewModel.resetPassword(
                    profileId = member.profileId,
                    manualPassword = manualPassword,
                    generateByServer = generateByServer,
                    successBanner = strings.subAdminPwdResetSuccessBanner,
                    onResult = { oneTimePwd, err ->
                        onFinished(err?.let { localizeAdminEdgeError(it, strings) })
                        if (err == null) {
                            targetMember = null
                            if (!oneTimePwd.isNullOrEmpty()) {
                                revealedMemberLabel = member.effectiveName
                                revealedPassword = oneTimePwd
                            }
                        }
                    },
                )
            },
        )
    }

    val activeReveal = revealedPassword
    if (!activeReveal.isNullOrEmpty()) {
        OneTimePasswordRevealDialog(
            memberLabel = revealedMemberLabel.orEmpty(),
            password = activeReveal,
            strings = strings,
            onClose = {
                revealedPassword = null
                revealedMemberLabel = null
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_sub_admin_password_reset"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.subAdminPwdScreenTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sub_admin_pwd_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadMembers() },
                        enabled = !uiState.isLoading,
                        modifier = Modifier.testTag("sub_admin_pwd_refresh"),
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
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text(strings.subAdminPwdSearchHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("sub_admin_pwd_search"),
                )

                uiState.bannerMessage?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("sub_admin_pwd_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = viewModel::clearBanner) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.accountDialogOk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                val filtered = uiState.filteredMembers
                when {
                    uiState.isLoading && uiState.members.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.errorMessage != null && uiState.members.isEmpty() -> {
                        Box(modifier = Modifier.padding(20.dp)) {
                            CleanErrorBox(
                                message = uiState.errorMessage!!,
                                onRetry = { viewModel.loadMembers() },
                                modifier = Modifier.testTag("sub_admin_pwd_error"),
                            )
                        }
                    }

                    filtered.isEmpty() -> {
                        MoreStatusView(
                            icon = Icons.Outlined.LockReset,
                            title = strings.subAdminPwdEmptyTitle,
                            message = strings.subAdminPwdEmptyMessage,
                            actionLabel = null,
                            onAction = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .testTag("sub_admin_pwd_list"),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = filtered,
                                key = { _, item -> item.profileId },
                            ) { index, item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sub_admin_pwd_row_$index"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = item.effectiveName,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            item.effectiveMeta?.let { meta ->
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        FilledTonalButton(
                                            onClick = { targetMember = item },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("sub_admin_pwd_reset_btn_$index"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LockReset,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.subAdminPwdSubmitButton)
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

@Composable
private fun SubAdminResetPasswordDialog(
    member: PasswordResetMemberRow,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (
        manualPassword: String?,
        generateByServer: Boolean,
        onFinished: (errorMessage: String?) -> Unit,
    ) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var generateByServer by remember { mutableStateOf(true) }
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
        title = { Text(strings.subAdminPwdDialogTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = member.effectiveName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = generateByServer,
                        onClick = {
                            if (!isSubmitting) {
                                generateByServer = true
                                clearPasswords()
                                formError = null
                            }
                        },
                        label = { Text(strings.subAdminPwdModeGenerate) },
                        modifier = Modifier.testTag("sub_admin_pwd_mode_generate"),
                    )
                    FilterChip(
                        selected = !generateByServer,
                        onClick = {
                            if (!isSubmitting) {
                                generateByServer = false
                                formError = null
                            }
                        },
                        label = { Text(strings.subAdminPwdModeManual) },
                        modifier = Modifier.testTag("sub_admin_pwd_mode_manual"),
                    )
                }

                if (generateByServer) {
                    Text(
                        text = strings.subAdminPwdGenerateHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = strings.subAdminPwdMinLengthHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; formError = null },
                        label = { Text(strings.saPasswordLabel) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (showPassword) {
                                        strings.saHidePasswordCd
                                    } else {
                                        strings.saShowPasswordCd
                                    },
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sub_admin_pwd_manual_input"),
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; formError = null },
                        label = { Text(strings.saConfirmPasswordLabel) },
                        singleLine = true,
                        enabled = !isSubmitting,
                        visualTransformation = if (showConfirmPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                Icon(
                                    imageVector = if (showConfirmPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (showConfirmPassword) {
                                        strings.saHidePasswordCd
                                    } else {
                                        strings.saShowPasswordCd
                                    },
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sub_admin_pwd_confirm_input"),
                    )
                }

                formError?.let { err ->
                    CleanErrorBox(
                        message = err,
                        modifier = Modifier.testTag("sub_admin_pwd_dialog_error"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!generateByServer) {
                        val validationError = when {
                            !isValidAccountPassword(password) -> strings.saErrPasswordLength
                            password != confirmPassword -> strings.saErrPasswordMismatch
                            else -> null
                        }
                        if (validationError != null) {
                            formError = validationError
                            return@Button
                        }
                    }
                    val manualToSend = if (generateByServer) null else password
                    clearPasswords()
                    isSubmitting = true
                    formError = null
                    onSubmit(manualToSend, generateByServer) { err ->
                        isSubmitting = false
                        clearPasswords()
                        if (err != null) formError = err
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("sub_admin_pwd_submit"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                } else {
                    Text(strings.subAdminPwdSubmitButton)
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

/**
 * Displays the newly reset password ONCE with `FLAG_SECURE` applied to both
 * the Dialog window and the host Activity window to block screenshots and screen capture.
 */
@Composable
private fun OneTimePasswordRevealDialog(
    memberLabel: String,
    password: String,
    strings: AppStrings,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }

    // Protect host Activity window against screenshots while this dialog is open.
    DisposableEffect(context) {
        val activityWindow = context.findActivity()?.window
        val hadSecureFlag = activityWindow != null &&
            (activityWindow.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadSecureFlag) {
                activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        // Protect the Dialog window itself with FLAG_SECURE.
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .testTag("sub_admin_pwd_reveal_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = strings.subAdminPwdRevealTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                    )
                }

                if (memberLabel.isNotBlank()) {
                    Text(
                        text = memberLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = strings.subAdminPwdRevealWarning,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    SelectionContainer {
                        Text(
                            text = password,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colorScheme.onSurface,
                            modifier = Modifier
                                .padding(16.dp)
                                .testTag("sub_admin_pwd_reveal_value"),
                        )
                    }
                }

                Text(
                    text = strings.subAdminPwdRevealSecureNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = {
                            copySensitiveText(context, password)
                            copied = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sub_admin_pwd_copy_button"),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Outlined.CheckCircle else Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copied) strings.subAdminPwdCopiedMessage else strings.subAdminPwdCopyButton)
                    }

                    Button(
                        onClick = onClose,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sub_admin_pwd_reveal_close"),
                    ) {
                        Text(strings.subAdminPwdDoneButton)
                    }
                }
            }
        }
    }
}

private fun copySensitiveText(context: Context, secret: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText("Temporary password", secret)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
