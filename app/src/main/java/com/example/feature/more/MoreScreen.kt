package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LanguageTogglePill
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.feature.admin.AdminFlowScreen
import com.example.feature.admin.SuperAdminRepository
import com.example.feature.events.EventDetailScreen
import com.example.feature.events.EventDetailUiState
import com.example.feature.events.EventsViewModel

private enum class MoreDestination {
    MENU,
    ADMIN,
    SUGGEST_RELATIONSHIP,
    NOTIFICATIONS,
    TRUST,
    ACCOUNT,
    CHANGE_PASSWORD,
}

@Composable
fun MoreScreen(
    userProfile: UserProfile?,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit,
    onSignOut: () -> Unit,
    onOpenBrandHub: () -> Unit,
    onOpenMyBusinesses: () -> Unit = {},
    notificationsViewModel: NotificationsViewModel?,
    openNotificationsSignal: Int = 0,
    currentThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onDirectoryDataChanged: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (userProfile == null) {
        GuestMoreScreen(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            currentThemeMode = currentThemeMode,
            onSelectThemeMode = onSelectThemeMode,
            onOpenLogin = onOpenLogin,
            onOpenBrandHub = onOpenBrandHub,
            modifier = modifier,
        )
        return
    }

    var activeDestination by rememberSaveable { mutableStateOf(MoreDestination.MENU) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var canSuggestRelationship by remember(userProfile.id, userProfile.role) { mutableStateOf(false) }
    var suggestFormInstance by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(openNotificationsSignal) {
        if (openNotificationsSignal > 0) {
            notificationsViewModel?.refresh()
            activeDestination = MoreDestination.NOTIFICATIONS
        }
    }

    val superAdminRepository = remember { SuperAdminRepository() }
    LaunchedEffect(userProfile.id, userProfile.role) {
        if (userProfile.role == UserRole.MEMBER) {
            canSuggestRelationship = superAdminRepository.getGlobalSettings()
                .getOrNull()
                ?.memberRelationshipProposals == true
        } else {
            canSuggestRelationship = false
        }
    }

    val notificationsState = notificationsViewModel?.uiState?.collectAsStateWithLifecycle()?.value

    // Dedicated EventsViewModel for opening v3_event links from Notifications without altering the Events tab
    val linkedEventViewModel: EventsViewModel = viewModel(key = "more_notification_linked_event_${userProfile.id}")
    val linkedEventDetailState by linkedEventViewModel.detailState.collectAsStateWithLifecycle()

    if (linkedEventDetailState !is EventDetailUiState.Closed) {
        EventDetailScreen(
            detailState = linkedEventDetailState,
            currentLanguage = currentLanguage,
            onBackClick = linkedEventViewModel::closeEventDetail,
            onRetryClick = linkedEventViewModel::retryEventDetail,
            onRsvpResponseSelected = linkedEventViewModel::onRsvpResponseSelected,
            onRsvpGuestsDelta = linkedEventViewModel::onRsvpGuestsDelta,
            onRsvpNoteChanged = linkedEventViewModel::onRsvpNoteChanged,
            onSaveRsvp = linkedEventViewModel::saveRsvp,
            onClearRsvp = linkedEventViewModel::clearRsvp,
            modifier = modifier,
        )
        return
    }

    when (activeDestination) {
        MoreDestination.ADMIN -> {
            if (userProfile.role.isAdmin) {
                AdminFlowScreen(
                    userRole = userProfile.role,
                    currentLanguage = currentLanguage,
                    onBackToMore = { activeDestination = MoreDestination.MENU },
                    onDirectoryDataChanged = onDirectoryDataChanged,
                    modifier = modifier,
                )
                return
            } else {
                activeDestination = MoreDestination.MENU
            }
        }

        MoreDestination.SUGGEST_RELATIONSHIP -> {
            if (userProfile.role == UserRole.MEMBER && canSuggestRelationship) {
                MemberRelationshipProposalScreen(
                    onBackClick = { activeDestination = MoreDestination.MENU },
                    viewModelKey = "member_rel_proposal_${userProfile.id}_$suggestFormInstance",
                    modifier = modifier,
                )
                return
            } else {
                activeDestination = MoreDestination.MENU
            }
        }

        MoreDestination.NOTIFICATIONS -> {
            if (notificationsViewModel != null && notificationsState != null) {
                NotificationsScreen(
                    uiState = notificationsState,
                    currentLanguage = currentLanguage,
                    onBackClick = { activeDestination = MoreDestination.MENU },
                    onRefresh = notificationsViewModel::refresh,
                    onRetry = { notificationsViewModel.loadNotifications(isRefresh = false) },
                    onMarkAllRead = notificationsViewModel::markAllAsRead,
                    onItemClick = { item ->
                        notificationsViewModel.markItemAsRead(item)
                        item.linkedEventId?.let(linkedEventViewModel::openEventDetail)
                    },
                    modifier = modifier,
                )
                return
            } else {
                activeDestination = MoreDestination.MENU
            }
        }

        MoreDestination.TRUST -> {
            TrustScreen(
                currentLanguage = currentLanguage,
                onBackClick = { activeDestination = MoreDestination.MENU },
                userRole = userProfile.role,
                userDisplayName = userProfile.fullName,
                modifier = modifier,
            )
            return
        }

        MoreDestination.ACCOUNT -> {
            AccountScreen(
                userProfile = userProfile,
                currentLanguage = currentLanguage,
                onProfilePhotoChanged = onDirectoryDataChanged,
                onBackClick = { activeDestination = MoreDestination.MENU },
                modifier = modifier,
            )
            return
        }

        MoreDestination.CHANGE_PASSWORD -> {
            ChangePasswordScreen(
                userProfile = userProfile,
                onBackClick = { activeDestination = MoreDestination.MENU },
                modifier = modifier,
            )
            return
        }

        MoreDestination.MENU -> Unit
    }

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val unreadCount = notificationsState?.unreadCount ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_more")
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.11f),
                            colorScheme.primary.copy(alpha = 0.0f),
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                )
                Text(
                    text = strings.moreTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onBackground,
                    modifier = Modifier.testTag("more_title"),
                )
            }

            // Role header card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_role_card"),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val heading = userProfile.fullName?.trim()?.takeIf { it.isNotEmpty() }
                            ?: userProfile.memberId?.trim()?.takeIf { it.isNotEmpty() }
                            ?: strings.appName
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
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
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                modifier = Modifier.testTag("more_role_badge"),
                            ) {
                                Text(
                                    text = "${strings.roleLabel(userProfile.role)} (${userProfile.role.dbValue})",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Primary navigation rows: Admin (if admin), Notifications, Trust, Account, Synnera
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (userProfile.role.isAdmin) {
                        MoreMenuRow(
                            icon = Icons.Outlined.AdminPanelSettings,
                            title = strings.moreMenuAdmin,
                            subtitle = strings.moreMenuAdminSubtitle,
                            onClick = { activeDestination = MoreDestination.ADMIN },
                            testTag = "more_row_admin",
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant,
                        )
                    }

                    if (userProfile.role == UserRole.MEMBER && canSuggestRelationship) {
                        MoreMenuRow(
                            icon = Icons.Outlined.AccountTree,
                            title = strings.moreMenuSuggestRelationship,
                            subtitle = strings.moreMenuSuggestRelationshipSubtitle,
                            onClick = {
                                suggestFormInstance++
                                activeDestination = MoreDestination.SUGGEST_RELATIONSHIP
                            },
                            testTag = "more_row_suggest_relationship",
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant,
                        )
                    }

                    MoreMenuRow(
                        icon = Icons.Outlined.Notifications,
                        title = strings.moreMenuNotifications,
                        subtitle = strings.moreMenuNotificationsSubtitle,
                        badgeCount = unreadCount,
                        onClick = {
                            notificationsViewModel?.refresh()
                            activeDestination = MoreDestination.NOTIFICATIONS
                        },
                        testTag = "more_row_notifications",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.AccountBalance,
                        title = strings.moreMenuTrust,
                        subtitle = strings.moreMenuTrustSubtitle,
                        onClick = { activeDestination = MoreDestination.TRUST },
                        testTag = "more_row_trust",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.Storefront,
                        title = strings.myBusinessesTitle,
                        subtitle = strings.myBusinessesSubtitle,
                        onClick = onOpenMyBusinesses,
                        testTag = "more_row_my_businesses",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.Person,
                        title = strings.moreMenuAccount,
                        subtitle = strings.moreMenuAccountSubtitle,
                        onClick = { activeDestination = MoreDestination.ACCOUNT },
                        testTag = "more_row_account",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = strings.moreMenuSynnera,
                        subtitle = strings.moreMenuSynneraSubtitle,
                        onClick = onOpenBrandHub,
                        testTag = "more_row_synnera",
                    )
                }
            }

            // Preferences & Logout card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LanguageSwitchMoreRow(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    ThemeSwitchMoreRow(
                        currentThemeMode = currentThemeMode,
                        onClick = { showThemeDialog = true },
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.LockReset,
                        title = strings.moreMenuChangePassword,
                        subtitle = strings.moreMenuChangePasswordSubtitle,
                        onClick = { activeDestination = MoreDestination.CHANGE_PASSWORD },
                        testTag = "more_row_change_password",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    // Logout row
                    MoreMenuRow(
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        title = strings.moreMenuLogout,
                        subtitle = strings.moreMenuLogoutSubtitle,
                        iconContainerColor = colorScheme.errorContainer,
                        iconTint = colorScheme.error,
                        titleColor = colorScheme.error,
                        onClick = { showLogoutDialog = true },
                        testTag = "more_row_logout",
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            modifier = Modifier.testTag("more_logout_confirm_dialog"),
            title = { Text(strings.logoutConfirmTitle) },
            text = { Text(strings.logoutConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("more_logout_confirm_button"),
                ) {
                    Text(strings.logoutConfirmAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("more_logout_cancel_button"),
                ) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }
    if (showThemeDialog) {
        ThemePickerDialog(
            currentThemeMode = currentThemeMode,
            onSelectThemeMode = { selected ->
                onSelectThemeMode(selected)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
}

/**
 * Guest More tab: shows ONLY Language switch, Theme switch, Login, and Synnera.
 * Hides Notifications, Trust, Account, Admin, and Logout.
 */
@Composable
private fun GuestMoreScreen(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    currentThemeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenBrandHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_more")
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.11f),
                            colorScheme.primary.copy(alpha = 0.0f),
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                )
                Text(
                    text = strings.moreTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onBackground,
                    modifier = Modifier.testTag("more_title"),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LanguageSwitchMoreRow(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    ThemeSwitchMoreRow(
                        currentThemeMode = currentThemeMode,
                        onClick = { showThemeDialog = true },
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.AutoMirrored.Outlined.Login,
                        title = strings.guestLoginButton,
                        subtitle = strings.guestLoginSubtitle,
                        onClick = onOpenLogin,
                        testTag = "more_row_login",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colorScheme.outlineVariant,
                    )

                    MoreMenuRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = strings.moreMenuSynnera,
                        subtitle = strings.moreMenuSynneraSubtitle,
                        onClick = onOpenBrandHub,
                        testTag = "more_row_synnera",
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            currentThemeMode = currentThemeMode,
            onSelectThemeMode = { selected ->
                onSelectThemeMode(selected)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
}

@Composable
private fun ThemeSwitchMoreRow(
    currentThemeMode: AppThemeMode,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val icon = when (currentThemeMode) {
        AppThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
        AppThemeMode.DARK -> Icons.Outlined.DarkMode
    }
    val subtitle = when (currentThemeMode) {
        AppThemeMode.SYSTEM -> strings.themeSystemDefault
        AppThemeMode.LIGHT -> strings.themeLight
        AppThemeMode.DARK -> strings.themeDark
    }

    MoreMenuRow(
        icon = icon,
        title = strings.moreMenuTheme,
        subtitle = subtitle,
        onClick = onClick,
        testTag = "more_row_theme",
    )
}

@Composable
private fun ThemePickerDialog(
    currentThemeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val options = listOf(
        Triple(AppThemeMode.SYSTEM, strings.themeSystemDefault, "theme_option_system"),
        Triple(AppThemeMode.LIGHT, strings.themeLight, "theme_option_light"),
        Triple(AppThemeMode.DARK, strings.themeDark, "theme_option_dark"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("more_theme_dialog"),
        title = {
            Text(
                text = strings.themeDialogTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEach { (mode, label, tag) ->
                    val selected = mode == currentThemeMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = selected,
                                onClick = { onSelectThemeMode(mode) },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag(tag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("more_theme_dialog_close"),
            ) {
                Text(strings.businessReportCancel)
            }
        },
    )
}

@Composable
private fun LanguageSwitchMoreRow(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("more_row_language"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Translate,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = strings.moreMenuLanguage,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            Text(
                text = strings.moreMenuLanguageSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        LanguageTogglePill(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
        )
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int = 0,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = colorScheme.error,
                contentColor = colorScheme.onError,
                modifier = Modifier.testTag("${testTag}_badge"),
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
        )
    }
}
