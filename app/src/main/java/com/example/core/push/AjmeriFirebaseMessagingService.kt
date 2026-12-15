package com.example.core.push

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AjmeriFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pushRepository = PushNotificationsRepository()

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) return

        serviceScope.launch {
            if (!SupabaseConfig.isConfigured) return@launch
            val hasSession = runCatching {
                SupabaseClientProvider.client.auth.currentSessionOrNull() != null
            }.getOrDefault(false)
            if (hasSession) {
                pushRepository.registerDevice(cleanToken)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (message.data.isEmpty()) return
        PushNotificationHelper.showDataNotification(
            context = applicationContext,
            data = message.data,
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
