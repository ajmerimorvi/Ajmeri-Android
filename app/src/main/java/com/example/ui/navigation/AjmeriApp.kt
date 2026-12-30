package com.example.ui.navigation

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.PendingDeepLinkEvent
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.core.model.UserProfile
import com.example.core.navigation.AppDeepLink
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.core.preferences.LanguageViewModel
import com.example.core.preferences.PushPreferences
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushNotificationsRepository
import com.example.core.push.PushTapDestination
import com.example.feature.admin.AdminFlowScreen
import com.example.feature.auth.AuthSessionState
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.SESSION_REVERIFY_INTERVAL_MS
import com.example.feature.auth.SessionEndReason
import com.example.feature.auth.SetNewPasswordScreen
import com.example.feature.business.BusinessScreen
import com.example.feature.business.BusinessViewModel
import com.example.feature.business.MyBusinessesScreen
import com.example.feature.chat.ChatScreen
import com.example.feature.chat.ChatViewModel
import com.example.feature.directory.DirectoryScreen
import com.example.feature.directory.DirectoryViewModel
import com.example.feature.events.EventDetailScreen
import com.example.feature.events.EventDetailUiState
import com.example.feature.events.EventsViewModel
import com.example.feature.more.AccountScreen
import com.example.feature.more.MoreScreen
import com.example.feature.more.NotificationsViewModel
import com.example.feature.synnera.SynneraBrandHubScreen
import com.example.feature.synnera.SynneraPlacementViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun AjmeriApp(
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    isDarkTheme: Boolean = false,
    isThemeReady: Boolean = true,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    pendingPushTap: PushTapDestination? = null,
    onConsumePushTap: () -> Unit = {},
    pendingDeepLink: PendingDeepLinkEvent? = null,
    onConsumeDeepLink: () -> Unit = {},
    languageViewModel: LanguageViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    synneraPlacementViewModel: SynneraPlacementViewModel = viewModel(),
) {
    val currentLanguage by languageViewModel.language.collectAsStateWithLifecycle()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val sessionEndedBanner by authViewModel.sessionEndedBanner.collectAsStateWithLifecycle()
    val sessionEndReason by authViewModel.sessionEndReason.collectAsStateWithLifecycle()
    val recoveryState by authViewModel.recoveryState.collectAsStateWithLifecycle()
    val appStrings = stringsFor(currentLanguage)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val pushRepository = remember { PushNotificationsRepository() }
    val pushPreferences = remember(context) { PushPreferences(context.applicationContext) }

    var showLoginScreen by rememberSaveable { mutableStateOf(false) }
    var showPushPermissionRationale by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            coroutineScope.launch {
                val token = PushNotificationHelper.fetchCurrentFcmToken()
                if (!token.isNullOrBlank()) {
                    pushRepository.registerDevice(token)
                }
            }
        }
    }

    // Whenever login succeeds, close the login overlay, register FCM token, and on Android 13+
    // ask for POST_NOTIFICATIONS once with a short explanation (never at first launch / guest).
    val authenticatedProfileId = (sessionState as? AuthSessionState.Authenticated)?.profile?.id
    LaunchedEffect(authenticatedProfileId) {
        if (authenticatedProfileId != null) {
            showLoginScreen = false
            val token = PushNotificationHelper.fetchCurrentFcmToken()
            if (!token.isNullOrBlank()) {
                pushRepository.registerDevice(token)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !PushNotificationHelper.hasNotificationPermission(context) &&
                !pushPreferences.hasPromptedNotificationPermission()
            ) {
                showPushPermissionRationale = true
            }
        } else {
            showPushPermissionRationale = false
        }
    }

    // Keep AuthViewModel aware of connectivity and retry Reconnecting automatically when online
    DisposableEffect(context, authViewModel) {
        authViewModel.setNetworkAvailabilityProvider { isDeviceOnline(context) }
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                authViewModel.onNetworkAvailable()
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { cm?.unregisterNetworkCallback(callback) }
        }
    }

    // Re-verify active session every 5 minutes while signed in
    LaunchedEffect(authenticatedProfileId) {
        if (authenticatedProfileId == null) return@LaunchedEffect
        while (isActive) {
            delay(SESSION_REVERIFY_INTERVAL_MS)
            authViewModel.reverifyCurrentSession()
        }
    }

    // Re-verify active session / retry reconnecting every time the app returns to foreground (ON_RESUME)
    val shouldObserveResume = sessionState is AuthSessionState.Authenticated ||
        sessionState is AuthSessionState.Reconnecting
    DisposableEffect(lifecycleOwner, shouldObserveResume) {
        if (!shouldObserveResume) {
            onDispose {}
        } else {
            var isFirstResume = true
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    if (isFirstResume) {
                        isFirstResume = false
                    } else {
                        authViewModel.onAppResumed()
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    // Handle incoming recovery deep link immediately; shell deep links are forwarded below
    var pendingShellDeepLink by remember { mutableStateOf<PendingDeepLinkEvent?>(null) }
    var pendingEventDeepLinkId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingDeepLink?.id) {
        val event = pendingDeepLink ?: return@LaunchedEffect
        when (val link = event.link) {
            is AppDeepLink.Recovery -> authViewModel.handleRecoveryLink(link.rawUrl)
            is AppDeepLink.V3Event -> {
                pendingEventDeepLinkId = link.eventId
                pendingShellDeepLink = event
            }
            is AppDeepLink.Family,
            is AppDeepLink.Business,
            is AppDeepLink.ChatReserved,
            -> pendingShellDeepLink = event
        }
        onConsumeDeepLink()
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

            AuthSessionState.Reconnecting -> {
                SessionReconnectingScreen(
                    onRetryClick = authViewModel::retryRestoreSession,
                    onSignInAgainClick = authViewModel::onSignInAgainFromReconnecting,
                    modifier = modifier,
                )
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
                            pendingPushTap = pendingPushTap,
                            onConsumePushTap = onConsumePushTap,
                            pendingShellDeepLink = pendingShellDeepLink,
                            onConsumeShellDeepLink = { pendingShellDeepLink = null },
                            pendingEventDeepLinkId = pendingEventDeepLinkId,
                            onConsumeEventDeepLinkId = { pendingEventDeepLinkId = null },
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

                    if (sessionEndedBanner && userProfile == null && !recoveryState.isActive) {
                        val bannerColors = MaterialTheme.colorScheme
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("session_ended_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = bannerColors.errorContainer,
                            contentColor = bannerColors.onErrorContainer,
                            shadowElevation = 3.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (sessionEndReason == SessionEndReason.SIGNED_OUT_ELSEWHERE) {
                                            appStrings.sessionEndedSignedOutElsewhereMessage
                                        } else {
                                            appStrings.sessionEndedBannerMessage
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    val reasonCode = sessionEndReason?.name
                                    if (!reasonCode.isNullOrBlank()) {
                                        Text(
                                            text = reasonCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bannerColors.onErrorContainer.copy(alpha = 0.68f),
                                            modifier = Modifier.testTag("session_ended_reason_code"),
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        authViewModel.dismissSessionEndedBanner()
                                        showLoginScreen = true
                                    },
                                    modifier = Modifier.testTag("session_ended_sign_in_button"),
                                ) {
                                    Text(appStrings.sessionEndedSignInAction)
                                }
                                IconButton(
                                    onClick = authViewModel::dismissSessionEndedBanner,
                                    modifier = Modifier.testTag("session_ended_dismiss_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = appStrings.dismissCd,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (recoveryState.isActive) {
                        SetNewPasswordScreen(
                            viewModel = authViewModel,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (showPushPermissionRationale && userProfile != null) {
                        AlertDialog(
                            onDismissRequest = {
                                showPushPermissionRationale = false
                                coroutineScope.launch {
                                    pushPreferences.markNotificationPermissionPrompted()
                                }
                            },
                            modifier = Modifier.testTag("push_permission_rationale_dialog"),
                            title = { Text(appStrings.pushPermissionRationaleTitle) },
                            text = { Text(appStrings.pushPermissionRationaleMessage) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showPushPermissionRationale = false
                                        coroutineScope.launch {
                                            pushPreferences.markNotificationPermissionPrompted()
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("push_permission_allow_button"),
                                ) {
                                    Text(appStrings.pushPermissionAllowButton)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        showPushPermissionRationale = false
                                        coroutineScope.launch {
                                            pushPreferences.markNotificationPermissionPrompted()
                                        }
                                    },
                                    modifier = Modifier.testTag("push_permission_not_now_button"),
                                ) {
                                    Text(appStrings.pushPermissionNotNowButton)
                                }
                            },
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
private fun SessionReconnectingScreen(
    onRetryClick: () -> Unit,
    onSignInAgainClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("screen_session_reconnecting"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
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
                text = strings.sessionReconnectingLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reconnecting_retry_button"),
            ) {
                Text(strings.sessionReconnectingRetryButton)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignInAgainClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reconnecting_sign_in_again_button"),
            ) {
                Text(strings.sessionReconnectingSignInAgainButton)
            }
        }
    }
}

private fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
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
    pendingPushTap: PushTapDestination?,
    onConsumePushTap: () -> Unit,
    pendingShellDeepLink: PendingDeepLinkEvent?,
    onConsumeShellDeepLink: () -> Unit,
    pendingEventDeepLinkId: String?,
    onConsumeEventDeepLinkId: () -> Unit,
    synneraPlacementViewModel: SynneraPlacementViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val isGuest = userProfile == null
    val sessionKey = userProfile?.id ?: "guest"
    val visibleTabs = remember(userProfile?.role) {
        visibleTabsFor(userProfile?.role)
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

    // NEVER instantiate ChatViewModel or subscribe to Realtime for guests
    val chatViewModel: ChatViewModel? = if (userProfile != null) {
        viewModel(
            key = "chat_${userProfile.id}",
            factory = remember(userProfile.id) {
                object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                        ChatViewModel(userProfile = userProfile) as T
                }
            },
        )
    } else {
        null
    }
    val chatUnreadCount = if (chatViewModel != null) {
        val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
        chatState.totalUnreadCount
    } else {
        0
    }
    val shellStrings = LocalAppStrings.current

    var directoryRefreshSignal by remember { mutableIntStateOf(0) }
    var showBrandHub by rememberSaveable { mutableStateOf(false) }
    var showMyProfileScreen by rememberSaveable { mutableStateOf(false) }
    var pendingMyBusinessesEditBanner by rememberSaveable { mutableStateOf(false) }
    var openNotificationsSignal by remember { mutableIntStateOf(0) }
    var isTreeFullScreen by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        if (currentRoute != ROUTE_DIRECTORY && currentRoute != ROUTE_MORE) {
            isTreeFullScreen = false
        }
    }

    val pushEventViewModel: EventsViewModel? = if (userProfile != null) {
        viewModel(key = "push_event_detail_${userProfile.id}")
    } else {
        null
    }
    val pushEventDetailState = pushEventViewModel?.detailState?.collectAsStateWithLifecycle()?.value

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

    val sharedDirectoryVm: DirectoryViewModel = viewModel(key = "directory_$sessionKey")
    val sharedBusinessVm: BusinessViewModel = viewModel(key = "business_$sessionKey")

    // Handle push notification taps (cold start & onNewIntent)
    LaunchedEffect(pendingPushTap?.tapId, userProfile?.id) {
        val tap = pendingPushTap ?: return@LaunchedEffect
        if (userProfile == null) return@LaunchedEffect
        val targetEventId = tap.eventId?.trim()?.takeIf { it.isNotEmpty() }
        if (targetEventId != null) {
            pushEventViewModel?.openEventDetail(targetEventId)
        } else {
            notificationsViewModel?.refresh()
            openNotificationsSignal++
            onSelectTab(AjmeriTab.MORE)
        }
        onConsumePushTap()
    }

    // Handle incoming HTTPS deep links (family & business)
    LaunchedEffect(pendingShellDeepLink?.id) {
        val event = pendingShellDeepLink ?: return@LaunchedEffect
        when (val link = event.link) {
            is AppDeepLink.Family -> {
                onSelectTab(AjmeriTab.DIRECTORY)
                sharedDirectoryVm.openFamilyProfileFromSharedLink(link.familyId)
                onConsumeShellDeepLink()
            }
            is AppDeepLink.Business -> {
                onSelectTab(AjmeriTab.BUSINESS)
                sharedBusinessVm.openListingDetail(
                    businessId = link.businessId,
                    isGuest = isGuest,
                )
                onConsumeShellDeepLink()
            }
            is AppDeepLink.V3Event -> {
                // Handled once signed in by the effect below
                onConsumeShellDeepLink()
            }
            is AppDeepLink.ChatReserved -> {
                if (chatViewModel != null && AjmeriTab.CHAT in visibleTabs) {
                    chatViewModel.openFromDeepLink(
                        channelId = link.channel,
                        messageId = link.messageId,
                        strings = shellStrings,
                    )
                    onSelectTab(AjmeriTab.CHAT)
                }
                onConsumeShellDeepLink()
            }
            is AppDeepLink.Recovery,
            -> onConsumeShellDeepLink()
        }
    }

    // Open event deep link once after sign-in
    LaunchedEffect(pendingEventDeepLinkId, userProfile?.id) {
        val targetEventId = pendingEventDeepLinkId?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        if (userProfile == null) return@LaunchedEffect
        pushEventViewModel?.openEventDetail(targetEventId)
        onConsumeEventDeepLinkId()
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useNavigationRail && !isTreeFullScreen) {
                        AjmeriBottomBar(
                            tabs = visibleTabs,
                            currentRoute = currentRoute,
                            moreUnreadCount = moreUnreadCount,
                            chatUnreadCount = chatUnreadCount,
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
                    if (useNavigationRail && !isTreeFullScreen) {
                        AjmeriNavigationRail(
                            tabs = visibleTabs,
                            currentRoute = currentRoute,
                            moreUnreadCount = moreUnreadCount,
                            chatUnreadCount = chatUnreadCount,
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
                                onOpenMyProfile = { showMyProfileScreen = true },
                                onSignOut = onSignOut,
                                onOpenBrandHub = {
                                    if (AjmeriTab.SYNNERA in visibleTabs) {
                                        onSelectTab(AjmeriTab.SYNNERA)
                                    } else {
                                        showBrandHub = true
                                    }
                                },
                                synneraPlacementViewModel = synneraPlacementViewModel,
                                directoryRefreshSignal = directoryRefreshSignal,
                                viewModel = sharedDirectoryVm,
                                familyTreeViewModel = viewModel(key = "family_tree_$sessionKey"),
                                onTreeFullScreenChanged = { isTreeFullScreen = it },
                            )
                        }
                        composable(route = ROUTE_BUSINESS) {
                            BusinessScreen(
                                isGuest = isGuest,
                                currentLanguage = currentLanguage,
                                onSelectLanguage = onSelectLanguage,
                                onOpenLogin = onOpenLogin,
                                onOpenMyProfile = { showMyProfileScreen = true },
                                onSignOut = onSignOut,
                                onOpenBrandHub = {
                                    if (AjmeriTab.SYNNERA in visibleTabs) {
                                        onSelectTab(AjmeriTab.SYNNERA)
                                    } else {
                                        showBrandHub = true
                                    }
                                },
                                onOpenMyBusinesses = openMyBusinesses,
                                synneraPlacementViewModel = synneraPlacementViewModel,
                                viewModel = sharedBusinessVm,
                            )
                        }
                        if (userProfile != null && chatViewModel != null && AjmeriTab.CHAT in visibleTabs) {
                            composable(route = ROUTE_CHAT) {
                                ChatScreen(
                                    userProfile = userProfile,
                                    currentLanguage = currentLanguage,
                                    onSelectLanguage = onSelectLanguage,
                                    viewModel = chatViewModel,
                                    onLeaveChat = { onSelectTab(AjmeriTab.DIRECTORY) },
                                    onOpenMyProfile = { showMyProfileScreen = true },
                                    onSignOut = onSignOut,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        if (AjmeriTab.SYNNERA in visibleTabs) {
                            composable(route = ROUTE_SYNNERA) {
                                SynneraBrandHubScreen(
                                    currentLanguage = currentLanguage,
                                    onBackClick = { onSelectTab(AjmeriTab.DIRECTORY) },
                                    showBackButton = false,
                                    isSignedIn = !isGuest,
                                    onSelectLanguage = onSelectLanguage,
                                    onOpenLogin = onOpenLogin,
                                    onOpenMyProfile = { showMyProfileScreen = true },
                                    onSignOut = onSignOut,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        if (userProfile != null && userProfile.role.isAdmin) {
                            composable(route = ROUTE_DASHBOARD) {
                                AdminFlowScreen(
                                    userRole = userProfile.role,
                                    currentLanguage = currentLanguage,
                                    onBackToMore = { onSelectTab(AjmeriTab.DIRECTORY) },
                                    onDirectoryDataChanged = { directoryRefreshSignal++ },
                                    showDashboardBackButton = false,
                                    onSelectLanguage = onSelectLanguage,
                                    onOpenMyProfile = { showMyProfileScreen = true },
                                    onSignOut = onSignOut,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        if (userProfile != null) {
                            composable(route = ROUTE_MY_BUSINESSES) {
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
                                onOpenMyProfile = { showMyProfileScreen = true },
                                onSignOut = onSignOut,
                                onOpenMyBusinesses = { openMyBusinesses(false) },
                                notificationsViewModel = notificationsViewModel,
                                openNotificationsSignal = openNotificationsSignal,
                                onDirectoryDataChanged = { directoryRefreshSignal++ },
                                onOpenPersonProfile = { personId ->
                                    onSelectTab(AjmeriTab.DIRECTORY)
                                    sharedDirectoryVm.openPersonProfile(personId)
                                },
                                onTreeFullScreenChanged = { isTreeFullScreen = it },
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

        if (showMyProfileScreen && userProfile != null) {
            AccountScreen(
                userProfile = userProfile,
                currentLanguage = currentLanguage,
                onProfilePhotoChanged = { directoryRefreshSignal++ },
                onBackClick = { showMyProfileScreen = false },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (pushEventViewModel != null &&
            pushEventDetailState != null &&
            pushEventDetailState !is EventDetailUiState.Closed
        ) {
            EventDetailScreen(
                detailState = pushEventDetailState,
                currentLanguage = currentLanguage,
                onBackClick = pushEventViewModel::closeEventDetail,
                onRetryClick = pushEventViewModel::retryEventDetail,
                onRsvpResponseSelected = pushEventViewModel::onRsvpResponseSelected,
                onRsvpGuestsDelta = pushEventViewModel::onRsvpGuestsDelta,
                onRsvpNoteChanged = pushEventViewModel::onRsvpNoteChanged,
                onSaveRsvp = pushEventViewModel::saveRsvp,
                onClearRsvp = pushEventViewModel::clearRsvp,
                userDisplayName = userProfile?.fullName,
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
    chatUnreadCount: Int,
    onSelectTab: (AjmeriTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val navLabelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.1.sp,
    )

    Surface(
        modifier = Modifier.testTag("bottom_navigation_bar"),
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .heightIn(min = 64.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val label = tab.label(strings)
                val badgeCount = when (tab) {
                    AjmeriTab.MORE -> moreUnreadCount
                    AjmeriTab.CHAT -> chatUnreadCount
                    else -> 0
                }
                val iconTint = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                val textTint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { this.selected = selected }
                        .clickable(role = Role.Tab) { onSelectTab(tab) }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalContentColor provides iconTint,
                        ) {
                            TabIconWithOptionalBadge(
                                tab = tab,
                                selected = selected,
                                label = label,
                                badgeCount = badgeCount,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = navLabelStyle,
                        color = textTint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AjmeriNavigationRail(
    tabs: List<AjmeriTab>,
    currentRoute: String,
    moreUnreadCount: Int,
    chatUnreadCount: Int,
    onSelectTab: (AjmeriTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val navLabelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.1.sp,
    )

    NavigationRail(
        modifier = Modifier.testTag("navigation_rail"),
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val label = tab.label(strings)
            val badgeCount = when (tab) {
                AjmeriTab.MORE -> moreUnreadCount
                AjmeriTab.CHAT -> chatUnreadCount
                else -> 0
            }

            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    TabIconWithOptionalBadge(
                        tab = tab,
                        selected = selected,
                        label = label,
                        badgeCount = badgeCount,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = navLabelStyle,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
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
    val badgeTag = if (tab == AjmeriTab.CHAT) "nav_chat_unread_badge" else "nav_more_unread_badge"
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.testTag(badgeTag),
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(22.dp),
        )
    }
}
