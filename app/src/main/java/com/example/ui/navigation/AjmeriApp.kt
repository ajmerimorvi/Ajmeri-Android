package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.LanguageViewModel
import com.example.feature.auth.AuthSessionState
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.LoginScreen
import com.example.feature.directory.DirectoryScreen
import com.example.feature.placeholder.ComingSoonTabScreen

@Composable
fun AjmeriApp(
    modifier: Modifier = Modifier,
    languageViewModel: LanguageViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
) {
    val currentLanguage by languageViewModel.language.collectAsStateWithLifecycle()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val appStrings = stringsFor(currentLanguage)

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        when (val session = sessionState) {
            AuthSessionState.Checking -> {
                SessionCheckingScreen(modifier = modifier)
            }

            AuthSessionState.Unauthenticated -> {
                LoginScreen(
                    viewModel = authViewModel,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = languageViewModel::setLanguage,
                    modifier = modifier,
                )
            }

            is AuthSessionState.Authenticated -> {
                AuthenticatedShell(
                    userProfile = session.profile,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = languageViewModel::setLanguage,
                    onSignOut = authViewModel::signOut,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun SessionCheckingScreen(
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("screen_session_checking"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ajmeri_community_icon),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                color = colorScheme.primary,
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.checkingSessionLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    userProfile: UserProfile,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val strings = LocalAppStrings.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DIRECTORY

    val onSelectTab: (AjmeriTab) -> Unit = { tab ->
        if (currentRoute != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(ROUTE_DIRECTORY) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail) {
                    AjmeriBottomBar(
                        currentRoute = currentRoute,
                        onSelectTab = onSelectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    AjmeriNavigationRail(
                        currentRoute = currentRoute,
                        onSelectTab = onSelectTab,
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DIRECTORY,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(160)) },
                ) {
                    composable(route = ROUTE_DIRECTORY) {
                        DirectoryScreen(
                            userProfile = userProfile,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onSignOut = onSignOut,
                        )
                    }
                    composable(route = ROUTE_EVENTS) {
                        ComingSoonTabScreen(
                            title = strings.tabEvents,
                            message = strings.eventsComingSoonMessage,
                            icon = Icons.Outlined.Event,
                            testTag = "screen_events",
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onSignOut = onSignOut,
                        )
                    }
                    composable(route = ROUTE_BUSINESS) {
                        ComingSoonTabScreen(
                            title = strings.tabBusiness,
                            message = strings.businessComingSoonMessage,
                            icon = Icons.Outlined.Storefront,
                            testTag = "screen_business",
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onSignOut = onSignOut,
                        )
                    }
                    composable(route = ROUTE_MORE) {
                        ComingSoonTabScreen(
                            title = strings.tabMore,
                            message = strings.moreComingSoonMessage,
                            icon = Icons.Outlined.MoreHoriz,
                            testTag = "screen_more",
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AjmeriBottomBar(
    currentRoute: String,
    onSelectTab: (AjmeriTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    NavigationBar(
        modifier = Modifier.testTag("bottom_navigation_bar"),
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        AjmeriTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            val label = tab.label(strings)

            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colorScheme.onPrimaryContainer,
                    selectedTextColor = colorScheme.primary,
                    indicatorColor = colorScheme.primaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun AjmeriNavigationRail(
    currentRoute: String,
    onSelectTab: (AjmeriTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    NavigationRail(
        modifier = Modifier.testTag("navigation_rail"),
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
    ) {
        AjmeriTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            val label = tab.label(strings)

            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colorScheme.onPrimaryContainer,
                    selectedTextColor = colorScheme.primary,
                    indicatorColor = colorScheme.primaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
