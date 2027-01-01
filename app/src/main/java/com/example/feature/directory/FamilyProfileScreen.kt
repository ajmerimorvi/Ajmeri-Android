package com.example.feature.directory

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CopyErrorButton
import com.example.core.ui.FullScreenImageViewer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyProfileScreen(
    profileState: FamilyProfileState,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    userRole: UserRole? = null,
    isGuest: Boolean = userRole == null,
    onOpenLogin: (() -> Unit)? = null,
    statusBannerMessage: String? = null,
    adminActionBusy: Boolean = false,
    adminBusyMessage: String? = null,
    adminActionError: String? = null,
    onEditFamily: ((String) -> Unit)? = null,
    onChangePhoto: ((String) -> Unit)? = null,
    onRemovePhoto: ((String) -> Unit)? = null,
    onManageVisibility: ((String, FamilyDetails) -> Unit)? = null,
    onArchiveFamily: ((String) -> Unit)? = null,
    onSoftDeleteFamily: ((String) -> Unit)? = null,
    onSuggestCorrection: ((String, FamilyDetails) -> Unit)? = null,
    onViewFamilyTree: ((String) -> Unit)? = null,
    isFromSharedLink: Boolean = false,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val loadedState = profileState as? FamilyProfileState.Loaded
    val loadedDetails = loadedState?.details
    val loadedFamilyId = loadedState?.familyId ?: loadedDetails?.id

    var showAdminMenu by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showRecycleBinConfirm by remember { mutableStateOf(false) }
    var showRemovePhotoConfirm by remember { mutableStateOf(false) }

    if (showRemovePhotoConfirm && !loadedFamilyId.isNullOrBlank() && onRemovePhoto != null) {
        AlertDialog(
            onDismissRequest = { showRemovePhotoConfirm = false },
            title = { Text(strings.photoRemoveConfirmTitle) },
            text = { Text(strings.photoRemoveConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showRemovePhotoConfirm = false
                        onRemovePhoto(loadedFamilyId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("profile_remove_photo_confirm_button"),
                ) {
                    Text(strings.photoRemoveAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemovePhotoConfirm = false },
                    modifier = Modifier.testTag("profile_remove_photo_cancel_button"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (showArchiveConfirm && !loadedFamilyId.isNullOrBlank() && onArchiveFamily != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(strings.profileArchiveConfirmTitle) },
            text = { Text(strings.profileArchiveConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirm = false
                        onArchiveFamily(loadedFamilyId)
                    },
                    modifier = Modifier.testTag("profile_archive_confirm_button"),
                ) {
                    Text(strings.profileActionArchive)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showArchiveConfirm = false },
                    modifier = Modifier.testTag("profile_archive_cancel_button"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (showRecycleBinConfirm && !loadedFamilyId.isNullOrBlank() && onSoftDeleteFamily != null) {
        AlertDialog(
            onDismissRequest = { showRecycleBinConfirm = false },
            title = { Text(strings.profileBinConfirmTitle) },
            text = { Text(strings.profileBinConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showRecycleBinConfirm = false
                        onSoftDeleteFamily(loadedFamilyId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("profile_bin_confirm_button"),
                ) {
                    Text(strings.profileActionMoveToBin)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRecycleBinConfirm = false },
                    modifier = Modifier.testTag("profile_bin_cancel_button"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_family_profile"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.profileScreenTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("profile_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    if (loadedDetails != null) {
                        if (!isGuest && userRole?.isAdmin == true && !loadedFamilyId.isNullOrBlank() && onEditFamily != null) {
                            IconButton(
                                onClick = { onEditFamily(loadedFamilyId) },
                                enabled = !adminActionBusy,
                                modifier = Modifier.testTag("profile_edit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = strings.profileEditAction,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                shareFamilyText(
                                    context = context,
                                    text = loadedDetails.shareText(
                                        language = currentLanguage,
                                        strings = strings,
                                        isGuest = isGuest,
                                    ),
                                    chooserTitle = strings.profileShareLabel,
                                )
                            },
                            modifier = Modifier.testTag("profile_top_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.profileShareCd,
                            )
                        }

                        if (!isGuest && userRole?.isAdmin == true && !loadedFamilyId.isNullOrBlank() &&
                            (onChangePhoto != null || onRemovePhoto != null || onManageVisibility != null || onArchiveFamily != null || onSoftDeleteFamily != null)
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showAdminMenu = true },
                                    enabled = !adminActionBusy,
                                    modifier = Modifier.testTag("profile_admin_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = strings.profileAdminActionsCd,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAdminMenu,
                                    onDismissRequest = { showAdminMenu = false },
                                ) {
                                    if (onChangePhoto != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.photoChangeAction) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.AddAPhoto,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                onChangePhoto(loadedFamilyId)
                                            },
                                            modifier = Modifier.testTag("profile_menu_change_photo"),
                                        )
                                    }
                                    if (onRemovePhoto != null && !loadedDetails.photoUrl.isNullOrBlank()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = strings.photoRemoveAction,
                                                    color = colorScheme.error,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.HideImage,
                                                    contentDescription = null,
                                                    tint = colorScheme.error,
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                showRemovePhotoConfirm = true
                                            },
                                            modifier = Modifier.testTag("profile_menu_remove_photo"),
                                        )
                                    }
                                    if (onManageVisibility != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.profileMenuVisibility) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Visibility,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                onManageVisibility(loadedFamilyId, loadedDetails)
                                            },
                                            modifier = Modifier.testTag("profile_menu_visibility"),
                                        )
                                    }
                                    if (onArchiveFamily != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.profileActionArchive) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Archive,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                showArchiveConfirm = true
                                            },
                                            modifier = Modifier.testTag("profile_menu_archive"),
                                        )
                                    }
                                    if (onSoftDeleteFamily != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = strings.profileActionMoveToBin,
                                                    color = colorScheme.error,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = colorScheme.error,
                                                )
                                            },
                                            onClick = {
                                                showAdminMenu = false
                                                showRecycleBinConfirm = true
                                            },
                                            modifier = Modifier.testTag("profile_menu_recycle_bin"),
                                        )
                                    }
                                }
                            }
                        }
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
            when (profileState) {
                FamilyProfileState.Closed -> Unit

                is FamilyProfileState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                            Text(
                                text = strings.profileLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is FamilyProfileState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 360.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(colorScheme.errorContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = colorScheme.onErrorContainer,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Text(
                                text = if (isFromSharedLink) strings.sharedLinkUnavailable else strings.profileErrorTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isFromSharedLink) strings.sharedLinkUnavailable else profileState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("profile_error_message"),
                            )
                            if (!isFromSharedLink) {
                                CopyErrorButton(errorText = profileState.message)
                            }
                            Button(
                                onClick = onRetryClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("profile_retry_button"),
                            ) {
                                Text(strings.directoryRetry)
                            }
                        }
                    }
                }

                is FamilyProfileState.Loaded -> {
                    FamilyProfileContent(
                        familyId = profileState.familyId,
                        details = profileState.details,
                        currentLanguage = currentLanguage,
                        isGuest = isGuest,
                        statusBannerMessage = statusBannerMessage,
                        adminActionBusy = adminActionBusy,
                        adminBusyMessage = adminBusyMessage,
                        adminActionError = adminActionError,
                        onSuggestCorrection = if (isGuest) null else onSuggestCorrection,
                        onViewFamilyTree = onViewFamilyTree,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyProfileContent(
    familyId: String,
    details: FamilyDetails,
    currentLanguage: AppLanguage,
    isGuest: Boolean,
    statusBannerMessage: String?,
    adminActionBusy: Boolean,
    adminBusyMessage: String?,
    adminActionError: String?,
    onSuggestCorrection: ((String, FamilyDetails) -> Unit)?,
    onViewFamilyTree: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val headName = details.displayHeadName(currentLanguage)
    val familyCode = details.familyCode?.trim()?.takeIf { it.isNotEmpty() }
    val fatherName = details.displayFatherName(currentLanguage)
    val subCaste = details.displaySubCaste(currentLanguage)
    val villageCity = details.displayVillageCity(currentLanguage)
    val area = details.displayArea(currentLanguage)
    val address = details.displayAddress(currentLanguage)
    val mapUrl = details.safeHttpsMapUrl
    val mobiles = details.cleanMobileNumbers
    var viewerPhotoUrl by remember(details.safePhotoUrl) { mutableStateOf<String?>(null) }

    viewerPhotoUrl?.let { url ->
        FullScreenImageViewer(
            imageUrl = url,
            title = headName,
            onDismiss = { viewerPhotoUrl = null },
        )
    }

    val infoItems = buildList {
        if (fatherName != null) add(Triple(Icons.Outlined.Person, strings.profileFatherName, fatherName))
        if (subCaste != null) add(Triple(Icons.Outlined.Groups, strings.profileSubCaste, subCaste))
        if (villageCity != null) add(Triple(Icons.Outlined.LocationCity, strings.profileVillageCity, villageCity))
        if (area != null) add(Triple(Icons.Outlined.LocationOn, strings.profileArea, area))
        if (address != null) add(Triple(Icons.Outlined.Home, strings.profileAddress, address))
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!statusBannerMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_status_banner"),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = statusBannerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (adminActionBusy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_admin_busy_indicator"),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.primary,
                )
                if (!adminBusyMessage.isNullOrBlank()) {
                    Text(
                        text = adminBusyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!adminActionError.isNullOrBlank()) {
            CleanErrorBox(
                message = adminActionError,
                onRetry = null,
                modifier = Modifier.testTag("profile_admin_action_error"),
            )
        }
        // Profile Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProfileAvatarLarge(
                    photoUrl = details.safePhotoUrl,
                    initial = details.avatarInitial(currentLanguage),
                    contentDescription = headName,
                    onPhotoClick = details.safePhotoUrl?.let { url -> { viewerPhotoUrl = url } },
                )

                Text(
                    text = headName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("profile_head_name"),
                )

                if (familyCode != null) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("profile_family_code_chip"),
                    ) {
                        Text(
                            text = familyCode,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                }

                // Quick actions: Open in Maps (only if https) + Share
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    if (mapUrl != null) {
                        FilledTonalButton(
                            onClick = { openHttpsUrl(context, mapUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_open_maps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.profileOpenInMaps)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            shareFamilyText(
                                context = context,
                                text = details.shareText(
                                    language = currentLanguage,
                                    strings = strings,
                                    isGuest = isGuest,
                                ),
                                chooserTitle = strings.profileShareLabel,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .then(if (mapUrl != null) Modifier.weight(1f) else Modifier.fillMaxWidth())
                            .height(48.dp)
                            .testTag("profile_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileShareLabel)
                    }
                }

                if (onViewFamilyTree != null) {
                    FilledTonalButton(
                        onClick = { onViewFamilyTree(familyId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_family_tree_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.viewFamilyTreeButton)
                    }
                }
            }
        }

        // Non-empty Family Information Fields
        if (infoItems.isNotEmpty()) {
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
                    infoItems.forEachIndexed { index, (icon, label, value) ->
                        ProfileInfoRow(
                            icon = icon,
                            label = label,
                            value = value,
                        )
                        if (index < infoItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        // Mobile Numbers with Call and WhatsApp buttons
        if (mobiles.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.profileMobileNumbers,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    mobiles.forEachIndexed { index, entry ->
                        val rawNumber = entry.mobileNumber.orEmpty().trim()
                        val sanitized = sanitizeIndianMobile(rawNumber)
                        val displayNumber = if (sanitized != null) {
                            "+91 ${sanitized.substring(0, 5)} ${sanitized.substring(5)}"
                        } else {
                            rawNumber
                        }
                        val label = entry.label?.trim()?.takeIf { it.isNotEmpty() }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = displayNumber,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.testTag("profile_mobile_number_$index"),
                                )
                                if (label != null) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (sanitized != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { dialIndianMobile(context, sanitized) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("profile_call_button_$index"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Call,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.profileCall)
                                    }

                                    Button(
                                        onClick = { openWhatsAppIndianMobile(context, sanitized) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("profile_whatsapp_button_$index"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Chat,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.profileWhatsApp)
                                    }
                                }
                            }
                        }

                        if (index < mobiles.lastIndex) {
                            HorizontalDivider(
                                color = colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        // Suggest a correction button (signed-in users only)
        if (!isGuest && onSuggestCorrection != null) {
            OutlinedButton(
                onClick = { onSuggestCorrection(familyId, details) },
                enabled = !adminActionBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_suggest_correction_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.profileSuggestCorrectionButton)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ProfileAvatarLarge(
    photoUrl: String?,
    initial: String,
    contentDescription: String,
    onPhotoClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    var imageFailed by remember(photoUrl) { mutableStateOf(false) }
    val canOpenViewer = photoUrl != null && !imageFailed && onPhotoClick != null

    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer)
            .then(
                if (canOpenViewer) {
                    Modifier.clickable(role = Role.Image) { onPhotoClick?.invoke() }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onPrimaryContainer,
        )

        if (photoUrl != null && !imageFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
            )
        }
    }
}

private const val WHATSAPP_PREFILLED_MESSAGE =
    "Assalamu Alaikum / Namaste, I found your listing on the Ajmeri Community App."

internal fun sanitizeIndianMobile(raw: String): String? {
    var digits = raw.filter { it.isDigit() }
    if (digits.length >= 12 && digits.startsWith("91")) {
        digits = digits.drop(2)
    }
    if (digits.length == 11 && digits.startsWith("0")) {
        digits = digits.drop(1)
    }
    return digits.takeIf { it.length == 10 }
}

internal fun dialIndianMobile(context: Context, tenDigits: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91$tenDigits"))
    runCatching { context.startActivity(intent) }
}

internal fun openWhatsAppIndianMobile(context: Context, tenDigits: String) {
    val encodedText = Uri.encode(WHATSAPP_PREFILLED_MESSAGE)
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://wa.me/91$tenDigits?text=$encodedText"),
    )
    runCatching { context.startActivity(intent) }
}

internal fun openHttpsUrl(context: Context, url: String) {
    if (!url.startsWith("https://", ignoreCase = true)) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

internal fun shareFamilyText(context: Context, text: String, chooserTitle: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}
