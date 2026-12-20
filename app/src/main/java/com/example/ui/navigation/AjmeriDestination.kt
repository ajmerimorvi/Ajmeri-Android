package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.i18n.AppStrings
import com.example.core.model.UserRole

const val ROUTE_DIRECTORY = "directory"
const val ROUTE_BUSINESS = "business"
const val ROUTE_CHAT = "chat"
const val ROUTE_SYNNERA = "synnera"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_MY_BUSINESSES = "my_businesses"
const val ROUTE_MORE = "more"

/**
 * Top-level navigation tabs matching PWA V1.10.2.
 */
enum class AjmeriTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DIRECTORY(
        route = ROUTE_DIRECTORY,
        selectedIcon = Icons.Filled.Contacts,
        unselectedIcon = Icons.Outlined.Contacts,
        testTag = "nav_tab_directory",
    ),
    BUSINESS(
        route = ROUTE_BUSINESS,
        selectedIcon = Icons.Filled.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
        testTag = "nav_tab_business",
    ),
    CHAT(
        route = ROUTE_CHAT,
        selectedIcon = Icons.Filled.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_tab_chat",
    ),
    SYNNERA(
        route = ROUTE_SYNNERA,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_synnera",
    ),
    DASHBOARD(
        route = ROUTE_DASHBOARD,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard",
    ),
    MORE(
        route = ROUTE_MORE,
        selectedIcon = Icons.Filled.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz,
        testTag = "nav_tab_more",
    ),
    ;

    fun label(strings: AppStrings): String = when (this) {
        DIRECTORY -> strings.tabDirectory
        BUSINESS -> strings.tabBusiness
        CHAT -> strings.tabChat
        SYNNERA -> strings.tabSynnera
        DASHBOARD -> strings.tabDashboard
        MORE -> strings.tabMore
    }
}

/**
 * Single source of truth for role-based bottom navigation / navigation rail tabs.
 *
 * - Visitor (`role == null`): Directory, Business, Synnera, More
 * - Member (`UserRole.MEMBER`): Directory, Business, Chat, Synnera, More
 * - Sub-Admin (`UserRole.SUB_ADMIN`): Directory, Business, Dashboard, Chat, More
 * - Super Admin (`UserRole.SUPER_ADMIN`): Directory, Business, Dashboard, Chat, More
 */
fun visibleTabsFor(role: UserRole?): List<AjmeriTab> = when (role) {
    UserRole.SUB_ADMIN,
    UserRole.SUPER_ADMIN,
    -> listOf(
        AjmeriTab.DIRECTORY,
        AjmeriTab.BUSINESS,
        AjmeriTab.DASHBOARD,
        AjmeriTab.CHAT,
        AjmeriTab.MORE,
    )

    UserRole.MEMBER -> listOf(
        AjmeriTab.DIRECTORY,
        AjmeriTab.BUSINESS,
        AjmeriTab.CHAT,
        AjmeriTab.SYNNERA,
        AjmeriTab.MORE,
    )

    null -> listOf(
        AjmeriTab.DIRECTORY,
        AjmeriTab.BUSINESS,
        AjmeriTab.SYNNERA,
        AjmeriTab.MORE,
    )
}
