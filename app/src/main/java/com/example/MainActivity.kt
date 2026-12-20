package com.example

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.SupabaseConfig
import com.example.core.navigation.AppDeepLink
import com.example.core.navigation.DeepLinkRouter
import com.example.core.preferences.AppThemeMode
import com.example.core.preferences.ThemePreferences
import com.example.core.preferences.ThemeViewModel
import com.example.core.push.PushNotificationHelper
import com.example.core.push.PushTapDestination
import com.example.ui.navigation.AjmeriApp
import com.example.ui.theme.AjmeriCommunityTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private val DefaultNavLightScrim = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DefaultNavDarkScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)

data class PendingDeepLinkEvent(
    val id: Long,
    val link: AppDeepLink,
)

class MainActivity : ComponentActivity() {

    private val pendingPushTap = MutableStateFlow<PushTapDestination?>(null)
    private val pendingDeepLink = MutableStateFlow<PendingDeepLinkEvent?>(null)
    private var nextDeepLinkId = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        PushNotificationHelper.ensureNotificationChannel(applicationContext)
        handleIncomingIntent(intent)

        // Read saved theme mode once before rendering the first frame to avoid a wrong-theme flash.
        val initialThemeMode = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(250L) {
                ThemePreferences(applicationContext).readInitialThemeMode()
            }
        }
        val systemIsDarkAtLaunch =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val initialDarkTheme =
            (initialThemeMode ?: AppThemeMode.SYSTEM).resolveDarkTheme(systemIsDarkAtLaunch)

        applyEdgeToEdgeBars(darkTheme = initialDarkTheme)

        setContent {
            val themeViewModel: ThemeViewModel = viewModel()
            val savedThemeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val activePushTap by pendingPushTap.collectAsStateWithLifecycle()
            val activeDeepLink by pendingDeepLink.collectAsStateWithLifecycle()
            val resolvedThemeMode = savedThemeMode ?: initialThemeMode
            val isThemeReady = resolvedThemeMode != null
            val effectiveThemeMode = resolvedThemeMode ?: AppThemeMode.SYSTEM
            val darkTheme = effectiveThemeMode.resolveDarkTheme(isSystemInDarkTheme())

            DisposableEffect(darkTheme) {
                applyEdgeToEdgeBars(darkTheme = darkTheme)
                onDispose {}
            }

            AjmeriCommunityTheme(
                darkTheme = darkTheme,
                dynamicColor = false,
            ) {
                AjmeriApp(
                    themeMode = effectiveThemeMode,
                    isDarkTheme = darkTheme,
                    isThemeReady = isThemeReady,
                    onSelectThemeMode = themeViewModel::setThemeMode,
                    pendingPushTap = activePushTap,
                    onConsumePushTap = { pendingPushTap.value = null },
                    pendingDeepLink = activeDeepLink,
                    onConsumeDeepLink = { pendingDeepLink.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val dataUrl = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString
        if (!dataUrl.isNullOrBlank()) {
            val parsed = DeepLinkRouter.parse(dataUrl, expectedHost = SupabaseConfig.PWA_HOST)
            if (parsed != null) {
                pendingDeepLink.value = PendingDeepLinkEvent(
                    id = nextDeepLinkId++,
                    link = parsed,
                )
            }
            intent.data = null
            return
        }
        val destination = PushNotificationHelper.parsePushTapIntent(intent) ?: return
        PushNotificationHelper.clearPushTapExtras(intent)
        pendingPushTap.value = destination
    }

    private fun applyEdgeToEdgeBars(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = DefaultNavLightScrim,
                darkScrim = DefaultNavDarkScrim,
            ) { darkTheme },
        )
    }
}
