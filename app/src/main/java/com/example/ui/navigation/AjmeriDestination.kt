package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.i18n.AppStrings

const val ROUTE_DIRECTORY = "directory"
const val ROUTE_EVENTS = "events"
const val ROUTE_BUSINESS = "business"
const val ROUTE_MY_BUSINESSES = "my_businesses"
const val ROUTE_MORE = "more"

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
    EVENTS(
        route = ROUTE_EVENTS,
        selectedIcon = Icons.Filled.Event,
        unselectedIcon = Icons.Outlined.Event,
        testTag = "nav_tab_events",
    ),
    BUSINESS(
        route = ROUTE_BUSINESS,
        selectedIcon = Icons.Filled.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
        testTag = "nav_tab_business",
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
        EVENTS -> strings.tabEvents
        BUSINESS -> strings.tabBusiness
        MORE -> strings.tabMore
    }
}
