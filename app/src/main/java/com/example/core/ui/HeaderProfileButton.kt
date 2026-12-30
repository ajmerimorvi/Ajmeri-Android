package com.example.core.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings

/**
 * Action resolved when tapping the shared header profile icon.
 */
enum class HeaderProfileAction {
    OPEN_LOGIN,
    OPEN_MENU
}

/**
 * Pure helper for visitor vs. signed-in header profile taps.
 */
fun headerProfileTapAction(isSignedIn: Boolean): HeaderProfileAction =
    if (isSignedIn) HeaderProfileAction.OPEN_MENU else HeaderProfileAction.OPEN_LOGIN

/**
 * Pure helper determining whether family tree entry points should be visible.
 * Hidden for visitors because live anon RPC access could not be verified from this build environment.
 */
fun shouldShowFamilyTreeEntryPoints(isGuest: Boolean): Boolean = !isGuest

/**
 * Shared top-left header profile button used on every main tab.
 * - Visitor: tapping opens Login directly.
 * - Signed in: tapping opens a dropdown menu with "My Profile" and "Logout" (with confirmation dialog).
 */
@Composable
fun HeaderProfileButton(
    isSignedIn: Boolean,
    onOpenLogin: () -> Unit,
    onOpenMyProfile: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "header_profile_button"
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Box(modifier = modifier) {
        IconButton(
            onClick = {
                when (headerProfileTapAction(isSignedIn)) {
                    HeaderProfileAction.OPEN_LOGIN -> onOpenLogin()
                    HeaderProfileAction.OPEN_MENU -> menuExpanded = true
                }
            },
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = if (isSignedIn) strings.headerProfileCd else strings.headerProfileLoginCd,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
            )
        }

        if (isSignedIn) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.testTag("header_profile_menu")
            ) {
                DropdownMenuItem(
                    text = { Text(strings.headerProfileMyProfile) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onOpenMyProfile()
                    },
                    modifier = Modifier.testTag("header_profile_menu_my_profile")
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = strings.moreMenuLogout,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        showLogoutConfirm = true
                    },
                    modifier = Modifier.testTag("header_profile_menu_logout")
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logoutConfirmTitle) },
            text = { Text(strings.logoutConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("header_logout_confirm_button")
                ) {
                    Text(
                        text = strings.logoutConfirmAction,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirm = false },
                    modifier = Modifier.testTag("header_logout_cancel_button")
                ) {
                    Text(strings.businessReportCancel)
                }
            },
            modifier = Modifier.testTag("header_logout_confirm_dialog")
        )
    }
}
