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
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.core.preferences.AppThemeMode
import com.example.core.preferences.LanguageViewModel
import com.example.feature.auth.AuthSessionState
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.LoginScreen
import com.example.feature.business.BusinessScreen
import com.example.feature.business.BusinessViewModel
import com.example.feature.business.MyBusinessesScreen
import com.example.feature.directory.DirectoryScreen
import com.example.feature.events.EventsScreen
import com.example.feature.more.MoreScreen
import com.example.feature.more.NotificationsViewModel
import com.example.feature.synnera.SynneraBrandHubScreen
import com.example.feature.synnera.SynneraPlacementViewModel

@Composable
fun AjmeriApp(
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    isDarkTheme: Boolean = false,
    isThemeReady: Boolean = true,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    languageViewModel: LanguageViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
) {
    val currentLanguage by languageViewModel.language.collectAsStateWithLifecycle()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val appStrings = stringsFor(currentLanguage)

    var showLoginScreen by rememberSaveable { mutableStateOf(false) }

    // Whenever login succeeds, close the login overlay so the user lands on Directory as signed-in.
    LaunchedEffect(sessionState) {
        if (sessionState is AuthSessionState.Authenticated) {
            showLoginScreen = false
        }
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        if (!isThemeReady) {
            SessionCheckingScreen(modifier = modifier)
            return@CompositionLocalProvider
        }
        when (val session = sessionState) {
            AuthSessionState.Checking -> {
                SessionCheckingScreen(modifier = modifier)
            }

            AuthSessionState.Unauthenticated,
            is AuthSessionState.Authenticated,
            -> {
                val userProfile = (session as? AuthSessionState.Authenticated)?.profile
                val sessionKey = userProfile?.id ?: "guest"

                Box(modifier = modifier.fillMaxSize()) {
                    // Keying the shell by session ensures clean state reset on login & logout
                    // and guarantees landing on Directory for both signed-in and guest sessions.
                    key(sessionKey) {
                        MainAppShell(
                            userProfile = userProfile,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = languageViewModel::setLanguage,
                            currentThemeMode = themeMode,
                            onSelectThemeMode = onSelectThemeMode,
                            onOpenLogin = { showLoginScreen = true },
                            onSignOut = {
                                showLoginScreen = false
                                authViewModel.signOut()
                            },
                            synneraPlacementViewModel = synneraPlacementViewModel,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (showLoginScreen && userProfile == null) {
                        LoginScreen(
                            viewModel = authViewModel,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = languageViewModel::setLanguage,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = {
                                onSelectThemeMode(if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK)
                            },
                            onBackClick = { showLoginScreen = false },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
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
private fun MainAppShell(
    userProfile: UserProfile?,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    currentThemeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onOpenLogin: () -> Unit,
    onSignOut: () -> Unit,
    synneraPlacementViewModel: SynneraPlacementViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val isGuest = userProfile == null
    val sessionKey = userProfile?.id ?: "guest"
    val visibleTabs = remember(isGuest) {
        if (isGuest) {
            listOf(AjmeriTab.DIRECTORY, AjmeriTab.BUSINESS, AjmeriTab.MORE)
        } else {
            AjmeriTab.entries
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DIRECTORY

    // NEVER instantiate NotificationsViewModel or call notifications RPCs for guests
    val notificationsViewModel: NotificationsViewModel? = if (userProfile != null) {
        viewModel(key = "notifications_${userProfile.id}")
    } else {
        null
    }
    val moreUnreadCount = if (notificationsViewModel != null) {
        val notificationsState by notificationsViewModel.uiState.collectAsStateWithLifecycle()
        notificationsState.unreadCount
    } else {
        0
    }

    var directoryRefreshSignal by remember { mutableIntStateOf(0) }
    var showBrandHub by rememberSaveable { mutableStateOf(false) }
    var pendingMyBusinessesEditBanner by rememberSaveable { mutableStateOf(false) }

    val openMyBusinesses: (Boolean) -> Unit = { showEditBanner ->
        if (!isGuest) {
            if (showEditBanner) {
                pendingMyBusinessesEditBanner = true
            }
            navController.navigate(ROUTE_MY_BUSINESSES) {
                launchSingleTop = true
            }
        }
    }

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

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useNavigationRail) {
                        AjmeriBottomBar(
                            tabs = visibleTabs,
                            currentRoute = currentRoute,
                            moreUnreadCount = moreUnreadCount,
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
                            tabs = visibleTabs,
                            currentRoute = currentRoute,
                            moreUnreadCount = moreUnreadCount,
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
                                onOpenLogin = onOpenLogin,
                                onSignOut = onSignOut,
                                onOpenBrandHub = { showBrandHub = true },
                                synneraPlacementViewModel = synneraPlacementViewModel,
                                directoryRefreshSignal = directoryRefreshSignal,
                                viewModel = viewModel(key = "directory_$sessionKey"),
                                familyTreeViewModel = viewModel(key = "family_tree_$sessionKey"),
                            )
                        }
                        if (userProfile != null) {
                            composable(route = ROUTE_EVENTS) {
                                EventsScreen(
                                    currentLanguage = currentLanguage,
                                    onSelectLanguage = onSelectLanguage,
                                    onSignOut = onSignOut,
                                    userRole = userProfile.role,
                                )
                            }
                        }
                        composable(route = ROUTE_BUSINESS) {
                            BusinessScreen(
                                isGuest = isGuest,
                                currentLanguage = currentLanguage,
                                onSelectLanguage = onSelectLanguage,
                                onOpenLogin = onOpenLogin,
                                onSignOut = onSignOut,
                                onOpenBrandHub = { showBrandHub = true },
                                onOpenMyBusinesses = openMyBusinesses,
                                synneraPlacementViewModel = synneraPlacementViewModel,
                                viewModel = viewModel(key = "business_$sessionKey"),
                            )
                        }
                        if (userProfile != null) {
                            composable(route = ROUTE_MY_BUSINESSES) {
                                val sharedBusinessVm: BusinessViewModel = viewModel(key = "business_$sessionKey")
                                MyBusinessesScreen(
                                    currentLanguage = currentLanguage,
                                    onBackClick = { navController.popBackStack() },
                                    onBusinessMutated = { sharedBusinessVm.refreshList() },
                                    initialShowEditBanner = pendingMyBusinessesEditBanner,
                                    onConsumeInitialEditBanner = { pendingMyBusinessesEditBanner = false },
                                    viewModel = viewModel(key = "my_businesses_$sessionKey"),
                                    formViewModel = viewModel(key = "my_businesses_form_$sessionKey"),
                                )
                            }
                        }
                        composable(route = ROUTE_MORE) {
                            MoreScreen(
                                userProfile = userProfile,
                                currentLanguage = currentLanguage,
                                onSelectLanguage = onSelectLanguage,
                                currentThemeMode = currentThemeMode,
                                onSelectThemeMode = onSelectThemeMode,
                                onOpenLogin = onOpenLogin,
                                onSignOut = onSignOut,
                                onOpenBrandHub = { showBrandHub = true },
                                onOpenMyBusinesses = { openMyBusinesses(false) },
                                notificationsViewModel = notificationsViewModel,
                                onDirectoryDataChanged = { directoryRefreshSignal++ },
                            )
                        }
                    }
                }
            }
        }

        if (showBrandHub) {
            SynneraBrandHubScreen(
                currentLanguage = currentLanguage,
                onBackClick = { showBrandHub = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AjmeriBottomBar(
    tabs: List<AjmeriTab>,
    currentRoute: String,
    moreUnreadCount: Int,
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
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val label = tab.label(strings)
            val showBadge = tab == AjmeriTab.MORE && moreUnreadCount > 0

            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    TabIconWithOptionalBadge(
                        tab = tab,
                        selected = selected,
                        label = label,
                        badgeCount = if (showBadge) moreUnreadCount else 0,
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
    tabs: List<AjmeriTab>,
    currentRoute: String,
    moreUnreadCount: Int,
    onSelectTab: (AjmeriTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    NavigationRail(
        modifier = Modifier.testTag("navigation_rail"),
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val label = tab.label(strings)
            val showBadge = tab == AjmeriTab.MORE && moreUnreadCount > 0

            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    TabIconWithOptionalBadge(
                        tab = tab,
                        selected = selected,
                        label = label,
                        badgeCount = if (showBadge) moreUnreadCount else 0,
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

@Composable
private fun TabIconWithOptionalBadge(
    tab: AjmeriTab,
    selected: Boolean,
    label: String,
    badgeCount: Int,
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.testTag("nav_more_unread_badge"),
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = label,
        )
    }
}
