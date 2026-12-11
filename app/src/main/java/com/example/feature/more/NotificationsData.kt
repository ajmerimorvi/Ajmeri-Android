package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.preferences.AppLanguage
import com.example.feature.auth.SupabaseNotConfiguredException
import com.example.feature.directory.localizedOrNull
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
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

    companion object {
        const val LINK_TYPE_V3_EVENT = "v3_event"
    }
}

class NotificationsRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Reads notifications from the last 30 days ordered by `created_at` descending.
     */
    suspend fun fetchRecentNotifications(): Result<List<NotificationItem>> = runSuspendCatching {
        ensureConfigured()
        val thirtyDaysAgoIso = daysAgoUtcIsoTimestamp(LOOKBACK_DAYS)

        clientProvider().from(TABLE_NOTIFICATIONS)
            .select(Columns.raw(SELECT_COLUMNS)) {
                filter {
                    gte("created_at", thirtyDaysAgoIso)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<NotificationItem>()
    }

    /**
     * Marks a single notification as read by setting `read_at` to the current UTC timestamp.
     */
    suspend fun markAsRead(notificationId: String): Result<String> = runSuspendCatching {
        ensureConfigured()
        val nowIso = currentUtcIsoTimestamp()
        clientProvider().from(TABLE_NOTIFICATIONS)
            .update(buildJsonObject { put("read_at", nowIso) }) {
                filter {
                    eq("id", notificationId.trim())
                }
            }
        nowIso
    }

    /**
     * Marks all given unread notification IDs as read in one update call.
     */
    suspend fun markAllAsRead(unreadIds: List<String>): Result<String> = runSuspendCatching {
        ensureConfigured()
        val cleanIds = unreadIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val nowIso = currentUtcIsoTimestamp()
        if (cleanIds.isEmpty()) return@runSuspendCatching nowIso

        clientProvider().from(TABLE_NOTIFICATIONS)
            .update(buildJsonObject { put("read_at", nowIso) }) {
                filter {
                    isIn("id", cleanIds)
                }
            }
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
        private const val TABLE_NOTIFICATIONS = "notifications"
        private const val LOOKBACK_DAYS = 30
        private const val SELECT_COLUMNS =
            "id, title_gu, title_en, body_gu, body_en, created_at, read_at, link_type, link_id"
    }
}
