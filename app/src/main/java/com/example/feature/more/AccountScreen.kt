package com.example.feature.more

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushNotificationTypes
import com.example.core.ui.CleanErrorBox
import io.github.jan.supabase.auth.auth

private data class AccountDetailRow(
    val icon: ImageVector,
    val label: String,
    val value: String,
)

private data class MemberProfileField(
    val label: String,
    val value: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    userProfile: UserProfile,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onProfilePhotoChanged: () -> Unit = {},
    accountViewModel: AccountProfileViewModel = viewModel(key = "account_profile_${userProfile.id}"),
    pushPreferencesViewModel: PushPreferencesViewModel = viewModel(key = "account_push_prefs_${userProfile.id}"),
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val profileUiState by accountViewModel.uiState.collectAsStateWithLifecycle()
    val pushUiState by pushPreferencesViewModel.uiState.collectAsStateWithLifecycle()

    var showDeleteInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showRemovePhotoDialog by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pushPreferencesViewModel.onToggleMaster(true)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            accountViewModel.uploadProfilePhoto(
                context = context,
                uri = uri,
                strings = strings,
                onPhotoChanged = onProfilePhotoChanged,
            )
        }
    }

    val authUser = remember {
        if (SupabaseConfig.isConfigured) {
            runCatching { SupabaseClientProvider.client.auth.currentUserOrNull() }.getOrNull()
        } else {
            null
        }
    }

    val email = authUser?.email?.trim()?.takeIf { it.isNotEmpty() }
    val phone = authUser?.phone?.trim()?.takeIf { it.isNotEmpty() }
    val memberId = userProfile.memberId?.trim()?.takeIf { it.isNotEmpty() }
    val fullName = userProfile.fullName?.trim()?.takeIf { it.isNotEmpty() }
    val roleDisplay = "${strings.roleLabel(userProfile.role)} (${userProfile.role.dbValue})"
    val appVersion = "V${BuildConfig.VERSION_NAME} · Native Synnera Hub"
    val loginIdDisplay = memberId ?: email ?: phone

    val rows = buildList {
        if (fullName != null) {
            add(AccountDetailRow(Icons.Outlined.Person, strings.accountFullName, fullName))
        }
        if (email != null) {
            add(AccountDetailRow(Icons.Outlined.Email, strings.accountEmail, email))
        }
        if (phone != null) {
            add(AccountDetailRow(Icons.Outlined.Phone, strings.accountMobile, phone))
        }
        if (memberId != null) {
            add(AccountDetailRow(Icons.Outlined.Badge, strings.accountMemberId, memberId))
        }
        add(AccountDetailRow(Icons.Outlined.AdminPanelSettings, strings.accountRole, roleDisplay))
        add(AccountDetailRow(Icons.Outlined.Info, strings.accountAppVersion, appVersion))
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_account"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.accountTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("account_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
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
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Member Own Profile Photo & Verified Person Profile Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_member_profile_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val memberProfile = profileUiState.profile
                        val currentPhotoUrl = memberProfile?.safePhotoUrl

                        // Large round 96 dp avatar
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer)
                                .testTag("account_profile_avatar"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (currentPhotoUrl != null) {
                                AsyncImage(
                                    model = currentPhotoUrl,
                                    contentDescription = strings.accountProfilePhotoButton,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = strings.accountProfilePhotoButton,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                            if (profileUiState.isPhotoBusy) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colorScheme.scrim.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp,
                                        color = colorScheme.onPrimary,
                                    )
                                }
                            }
                        }

                        when {
                            profileUiState.isLoadingProfile -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary,
                                )
                            }

                            profileUiState.profileLoadError != null -> {
                                CleanErrorBox(
                                    message = profileUiState.profileLoadError.orEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedButton(
                                    onClick = accountViewModel::loadProfile,
                                    modifier = Modifier.testTag("account_profile_retry"),
                                ) {
                                    Text(strings.directoryRetry)
                                }
                            }

                            memberProfile == null -> {
                                Text(
                                    text = strings.accountNoLinkedPerson,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("account_no_linked_person"),
                                )
                            }

                            else -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        enabled = !profileUiState.isPhotoBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("account_profile_photo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CameraAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.accountProfilePhotoButton)
                                    }

                                    if (currentPhotoUrl != null) {
                                        TextButton(
                                            onClick = { showRemovePhotoDialog = true },
                                            enabled = !profileUiState.isPhotoBusy,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("account_profile_photo_remove_button"),
                                        ) {
                                            Text(
                                                text = strings.businessFormRemoveMedia,
                                                color = colorScheme.error,
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = strings.accountProfilePhotoHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )

                                profileUiState.photoError?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.error,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("account_profile_photo_error"),
                                    )
                                }

                                // Read-only 2-column grid of linked Person profile fields
                                val fields = buildList {
                                    memberProfile.personCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                        add(MemberProfileField(strings.accountFieldPersonId, it))
                                    }
                                    memberProfile.displayFullName(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldName, it))
                                    }
                                    memberProfile.displayFatherName(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldFatherName, it))
                                    }
                                    memberProfile.displaySubCaste(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldSubCaste, it))
                                    }
                                    memberProfile.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                        add(MemberProfileField(strings.accountFieldFamilyId, it))
                                    }
                                    memberProfile.formattedMobiles?.let {
                                        add(MemberProfileField(strings.accountFieldMobiles, it))
                                    }
                                    memberProfile.displayAddress(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldAddress, it))
                                    }
                                    memberProfile.displayArea(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldArea, it))
                                    }
                                    memberProfile.displayVillageCity(currentLanguage)?.let {
                                        add(MemberProfileField(strings.accountFieldCityVillage, it))
                                    }
                                    loginIdDisplay?.let {
                                        add(MemberProfileField(strings.accountFieldLoginId, it))
                                    }
                                }

                                if (fields.isNotEmpty()) {
                                    HorizontalDivider(color = colorScheme.outlineVariant)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("account_member_profile_grid"),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        fields.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                pair.forEach { field ->
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        Text(
                                                            text = field.label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = colorScheme.onSurfaceVariant,
                                                        )
                                                        Text(
                                                            text = field.value,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = strings.accountCorrectionRequestNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Existing account metadata card (unchanged)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        rows.forEachIndexed { index, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = row.icon,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = row.value,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }
                            if (index < rows.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }

                // Push Notifications preferences card
                AccountPushNotificationsCard(
                    uiState = pushUiState,
                    onRetry = pushPreferencesViewModel::loadStatus,
                    onToggleMaster = { enabled ->
                        if (enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !PushNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        pushPreferencesViewModel.onToggleMaster(enabled)
                    },
                    onToggleType = pushPreferencesViewModel::onToggleType,
                )

                // Informational "Delete my account" row (no deletion logic)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { showDeleteInfoDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("account_delete_info_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.errorContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.accountDeleteTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = strings.accountDeleteSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // App Links / Open by default system settings row
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                )
                                runCatching { context.startActivity(intent) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("account_open_by_default_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.accountOpenByDefaultTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = strings.accountOpenByDefaultSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showRemovePhotoDialog) {
        AlertDialog(
            onDismissRequest = { showRemovePhotoDialog = false },
            title = { Text(strings.accountRemovePhotoTitle) },
            text = { Text(strings.accountRemovePhotoMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showRemovePhotoDialog = false
                        accountViewModel.removeProfilePhoto(onPhotoChanged = onProfilePhotoChanged)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("account_remove_photo_confirm"),
                ) {
                    Text(strings.businessFormRemoveMedia)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemovePhotoDialog = false },
                    modifier = Modifier.testTag("account_remove_photo_cancel"),
                ) {
                    Text(strings.commonCancel)
                }
            },
        )
    }

    if (showDeleteInfoDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteInfoDialog = false },
            modifier = Modifier.testTag("account_delete_info_dialog"),
            title = { Text(strings.accountDeleteDialogTitle) },
            text = { Text(strings.accountDeleteDialogMessage) },
            confirmButton = {
                Button(
                    onClick = { showDeleteInfoDialog = false },
                    modifier = Modifier.testTag("account_delete_info_ok_button"),
                ) {
                    Text(strings.accountDialogOk)
                }
            },
        )
    }
}

@Composable
private fun AccountPushNotificationsCard(
    uiState: PushPreferencesUiState,
    onRetry: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleType: (String, Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_push_notifications_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = strings.pushSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("push_prefs_saving_indicator"),
                        strokeWidth = 2.dp,
                        color = colorScheme.primary,
                    )
                }
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("push_prefs_loading"),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                    }
                }

                uiState.loadError != null -> {
                    CleanErrorBox(
                        message = uiState.loadError,
                        onRetry = onRetry,
                        modifier = Modifier.testTag("push_prefs_load_error"),
                    )
                }

                else -> {
                    PushToggleRow(
                        title = strings.pushMasterToggleTitle,
                        subtitle = strings.pushMasterToggleSubtitle,
                        checked = uiState.pushEnabled,
                        enabled = !uiState.isSaving,
                        onCheckedChange = onToggleMaster,
                        testTag = "push_toggle_master",
                    )

                    HorizontalDivider(color = colorScheme.outlineVariant)

                    val categoryEnabled = uiState.pushEnabled && !uiState.isSaving
                    val categoryItems = listOf(
                        Triple(
                            PushNotificationTypes.EVENT_REMINDER,
                            strings.pushTypeEventReminder,
                            "push_toggle_event_reminder",
                        ),
                        Triple(
                            PushNotificationTypes.EVENT_PUBLISHED,
                            strings.pushTypeEventPublished,
                            "push_toggle_event_published",
                        ),
                        Triple(
                            PushNotificationTypes.EVENT_UPDATED_CRITICAL,
                            strings.pushTypeEventUpdatedCritical,
                            "push_toggle_event_updated_critical",
                        ),
                        Triple(
                            PushNotificationTypes.EVENT_INVITATION,
                            strings.pushTypeEventInvitation,
                            "push_toggle_event_invitation",
                        ),
                        Triple(
                            PushNotificationTypes.EVENT_CO_ORGANIZER,
                            strings.pushTypeEventCoOrganizer,
                            "push_toggle_event_co_organizer",
                        ),
                    )

                    categoryItems.forEach { (typeKey, label, tag) ->
                        PushToggleRow(
                            title = label,
                            subtitle = null,
                            checked = uiState.isTypeEnabled(typeKey),
                            enabled = categoryEnabled,
                            onCheckedChange = { checked -> onToggleType(typeKey, checked) },
                            testTag = tag,
                        )
                    }

                    Text(
                        text = strings.pushCancelledAlwaysOnNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )

                    uiState.saveError?.let { err ->
                        CleanErrorBox(
                            message = err,
                            modifier = Modifier.testTag("push_prefs_save_error"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PushToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
        )
    }
}
