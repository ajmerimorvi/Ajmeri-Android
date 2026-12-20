package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.preferences.AppLanguage
import com.example.feature.auth.SupabaseNotConfiguredException
import com.example.feature.directory.localizedOrNull
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Serializable
data class NotificationItem(
    @SerialName("id")
    val id: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("body_gu")
    val bodyGu: String? = null,
    @SerialName("body_en")
    val bodyEn: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("read_at")
    val readAt: String? = null,
    @SerialName("link_type")
    val linkType: String? = null,
    @SerialName("link_id")
    val linkId: String? = null,
) {
    val isUnread: Boolean
        get() = readAt.isNullOrBlank()

    fun displayTitle(language: AppLanguage): String =
        localizedOrNull(titleGu, titleEn, language) ?: "—"

    fun displayBody(language: AppLanguage): String? =
        localizedOrNull(bodyGu, bodyEn, language)

    val linkedEventId: String?
        get() = if (linkType?.trim().equals(LINK_TYPE_V3_EVENT, ignoreCase = true)) {
            linkId?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

    val tapTarget: NotificationTapTarget
        get() = resolveNotificationTapTarget(linkType = linkType, linkId = linkId)

    companion object {
        const val LINK_TYPE_V3_EVENT = "v3_event"
        const val LINK_TYPE_TRUST_PLEDGE = "trust_pledge"
        const val LINK_TYPE_TRUST_AID = "trust_aid"
    }
}

enum class NotificationTapTarget {
    EVENT,
    TRUST,
    NONE,
}

fun resolveNotificationTapTarget(
    linkType: String?,
    linkId: String?,
): NotificationTapTarget = when (linkType?.trim()?.lowercase()) {
    NotificationItem.LINK_TYPE_V3_EVENT ->
        if (!linkId.isNullOrBlank()) NotificationTapTarget.EVENT else NotificationTapTarget.NONE
    NotificationItem.LINK_TYPE_TRUST_PLEDGE,
    NotificationItem.LINK_TYPE_TRUST_AID,
    -> NotificationTapTarget.TRUST
    else -> NotificationTapTarget.NONE
}

class NotificationsRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    /**
     * Reads notifications from the last 30 days via RPC `list_my_notifications`.
     */
    suspend fun fetchRecentNotifications(): Result<List<NotificationItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_days", LOOKBACK_DAYS)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_MY_NOTIFICATIONS, parameters = params)
            .decodeAs<JsonElement>()
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                runCatching { json.decodeFromJsonElement<NotificationItem>(item) }.getOrNull()
            }
            else -> emptyList()
        }
    }

    /**
     * Marks a single notification as read via RPC `mark_notification_read`.
     */
    suspend fun markAsRead(notificationId: String): Result<String> = runSuspendCatching {
        ensureConfigured()
        val nowIso = currentUtcIsoTimestamp()
        val params = buildJsonObject {
            put("p_id", notificationId.trim())
        }
        clientProvider().postgrest.rpc(
            function = RPC_MARK_NOTIFICATION_READ,
            parameters = params,
        )
        nowIso
    }

    /**
     * Marks all given unread notification IDs as read via RPC `mark_notifications_read`.
     */
    suspend fun markAllAsRead(unreadIds: List<String>): Result<String> = runSuspendCatching {
        ensureConfigured()
        val cleanIds = unreadIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val nowIso = currentUtcIsoTimestamp()
        if (cleanIds.isEmpty()) return@runSuspendCatching nowIso

        val params = buildJsonObject {
            put(
                "p_ids",
                buildJsonArray {
                    cleanIds.forEach { add(JsonPrimitive(it)) }
                },
            )
        }
        clientProvider().postgrest.rpc(
            function = RPC_MARK_NOTIFICATIONS_READ,
            parameters = params,
        )
        nowIso
    }

    private suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val LOOKBACK_DAYS = 30
        private const val RPC_LIST_MY_NOTIFICATIONS = "list_my_notifications"
        private const val RPC_MARK_NOTIFICATION_READ = "mark_notification_read"
        private const val RPC_MARK_NOTIFICATIONS_READ = "mark_notifications_read"
    }
}
