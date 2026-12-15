package com.example.core.push

import com.example.BuildConfig
import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

object PushNotificationTypes {
    const val EVENT_PUBLISHED = "event_published"
    const val EVENT_UPDATED_CRITICAL = "event_updated_critical"
    const val EVENT_REMINDER = "event_reminder"
    const val EVENT_INVITATION = "event_invitation"
    const val EVENT_CO_ORGANIZER = "event_co_organizer"

    /**
     * Event cancellations can never be muted; never expose a toggle or send this key in p_muted_types.
     */
    const val EVENT_CANCELLED = "event_cancelled"

    val ALLOWED_MUTABLE_TYPES: Set<String> = linkedSetOf(
        EVENT_PUBLISHED,
        EVENT_UPDATED_CRITICAL,
        EVENT_REMINDER,
        EVENT_INVITATION,
        EVENT_CO_ORGANIZER,
    )

    fun sanitizeMutedTypes(types: Collection<String>): List<String> =
        types.map { it.trim() }
            .filter { it.isNotEmpty() && it in ALLOWED_MUTABLE_TYPES && it != EVENT_CANCELLED }
            .distinct()
}

@Serializable
data class PushNotificationStatus(
    @SerialName("device_count")
    val deviceCount: Int? = null,
    @SerialName("this_device_registered")
    val thisDeviceRegistered: Boolean? = null,
    @SerialName("push_enabled")
    val pushEnabled: Boolean? = null,
    @SerialName("muted_types")
    val mutedTypes: List<String>? = null,
) {
    val effectivePushEnabled: Boolean
        get() = pushEnabled ?: true

    val effectiveMutedTypes: Set<String>
        get() = PushNotificationTypes.sanitizeMutedTypes(mutedTypes.orEmpty()).toSet()
}

class PushNotificationsRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    suspend fun registerDevice(fcmToken: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val cleanToken = fcmToken.trim()
        if (cleanToken.isEmpty()) return@runIoCatching
        val params = buildJsonObject {
            put("p_token", cleanToken)
            put("p_platform", PLATFORM_ANDROID)
            put("p_user_agent", "Ajmeri Android ${BuildConfig.VERSION_NAME}")
        }
        clientProvider().postgrest.rpc(
            function = RPC_REGISTER_PUSH_DEVICE,
            parameters = params,
        )
    }.map { }

    suspend fun unregisterDevice(fcmToken: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val cleanToken = fcmToken.trim()
        if (cleanToken.isEmpty()) return@runIoCatching
        val params = buildJsonObject {
            put("p_token", cleanToken)
        }
        clientProvider().postgrest.rpc(
            function = RPC_UNREGISTER_PUSH_DEVICE,
            parameters = params,
        )
    }.map { }

    suspend fun getPushStatus(fcmToken: String): Result<PushNotificationStatus> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_token", fcmToken.trim())
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_PUSH_STATUS, parameters = params)
            .decodeAs<JsonElement>()
        decodeStatus(element)
    }

    suspend fun setPushPreferences(
        pushEnabled: Boolean,
        mutedTypes: Collection<String>,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val sanitized = PushNotificationTypes.sanitizeMutedTypes(mutedTypes)
        val params = buildJsonObject {
            put("p_push_enabled", pushEnabled)
            put(
                "p_muted_types",
                buildJsonArray {
                    sanitized.forEach { add(JsonPrimitive(it)) }
                },
            )
        }
        clientProvider().postgrest.rpc(
            function = RPC_SET_PUSH_PREFERENCES,
            parameters = params,
        )
    }.map { }

    private fun decodeStatus(element: JsonElement): PushNotificationStatus = when (element) {
        is JsonObject -> json.decodeFromJsonElement<PushNotificationStatus>(element)
        is JsonArray -> element.firstOrNull()?.let { first ->
            if (first is JsonObject) {
                json.decodeFromJsonElement<PushNotificationStatus>(first)
            } else {
                PushNotificationStatus()
            }
        } ?: PushNotificationStatus()
        else -> PushNotificationStatus()
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    private suspend inline fun <T> runIoCatching(crossinline block: suspend () -> T): Result<T> =
        try {
            withContext(Dispatchers.IO) {
                Result.success(block())
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }

    companion object {
        private const val PLATFORM_ANDROID = "android"
        private const val RPC_REGISTER_PUSH_DEVICE = "register_v3_push_device"
        private const val RPC_UNREGISTER_PUSH_DEVICE = "unregister_v3_push_device"
        private const val RPC_GET_PUSH_STATUS = "get_v3_push_status"
        private const val RPC_SET_PUSH_PREFERENCES = "set_v3_push_preferences"
    }
}
