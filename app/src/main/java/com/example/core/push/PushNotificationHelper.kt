package com.example.core.push

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

data class PushTapDestination(
    val eventId: String?,
    val notificationType: String?,
    val tapId: Long = System.nanoTime(),
)

object PushNotificationHelper {
    const val CHANNEL_ID = "ajmeri_updates"
    const val CHANNEL_NAME = "Ajmeri updates"

    const val EXTRA_FROM_PUSH = "from_push"
    const val EXTRA_EVENT_ID = "event_id"
    const val EXTRA_NOTIFICATION_TYPE = "notification_type"

    private val notificationIdSeq = AtomicInteger(1000)

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun parsePushTapIntent(intent: Intent?): PushTapDestination? {
        if (intent == null) return null
        val fromPush = intent.getBooleanExtra(EXTRA_FROM_PUSH, false)
        val eventId = intent.getStringExtra(EXTRA_EVENT_ID)?.trim()?.takeIf { it.isNotEmpty() }
        val notificationType = intent.getStringExtra(EXTRA_NOTIFICATION_TYPE)?.trim()?.takeIf { it.isNotEmpty() }
        if (!fromPush && eventId == null && notificationType == null) {
            return null
        }
        return PushTapDestination(
            eventId = eventId,
            notificationType = notificationType,
        )
    }

    fun clearPushTapExtras(intent: Intent?) {
        if (intent == null) return
        intent.removeExtra(EXTRA_FROM_PUSH)
        intent.removeExtra(EXTRA_EVENT_ID)
        intent.removeExtra(EXTRA_NOTIFICATION_TYPE)
    }

    @SuppressLint("MissingPermission")
    fun showDataNotification(
        context: Context,
        data: Map<String, String>,
    ) {
        val title = data["title"]?.trim().orEmpty()
        val body = data["body"]?.trim().orEmpty()
        if (title.isEmpty() && body.isEmpty()) return

        if (!hasNotificationPermission(context)) return

        ensureNotificationChannel(context)

        val eventId = data["event_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val notificationType = data["notification_type"]?.trim()?.takeIf { it.isNotEmpty() }
        val notificationId = notificationIdSeq.incrementAndGet()

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_FROM_PUSH, true)
            if (eventId != null) putExtra(EXTRA_EVENT_ID, eventId)
            if (notificationType != null) putExtra(EXTRA_NOTIFICATION_TYPE, notificationType)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)

        if (title.isNotEmpty()) {
            builder.setContentTitle(title)
        }
        if (body.isNotEmpty()) {
            builder.setContentText(body)
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    /**
     * Fetches the current FCM registration token without ever logging it.
     */
    suspend fun fetchCurrentFcmToken(): String? = runCatching {
        suspendCancellableCoroutine<String?> { continuation ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                val token = if (task.isSuccessful) {
                    task.result?.trim()?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
                continuation.resume(token)
            }
        }
    }.getOrNull()
}
