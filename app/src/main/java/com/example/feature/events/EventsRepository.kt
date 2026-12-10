package com.example.feature.events

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class EventsRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Calls RPC `list_v3_events_for_viewer`.
     */
    suspend fun listEvents(
        filter: EventFeedFilter,
        category: EventCategory,
        fromIso: String?,
        toIso: String?,
        query: String?,
        limit: Int,
        offset: Int,
    ): Result<List<EventListItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_filter", filter.rpcValue)
            putNullable("p_category", category.rpcValue)
            putNullable("p_from", fromIso?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_to", toIso?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_query", query?.trim()?.takeIf { it.isNotEmpty() })
            put("p_limit", limit)
            put("p_offset", offset)
        }

        clientProvider().postgrest
            .rpc(function = RPC_LIST_EVENTS, parameters = rpcParams)
            .decodeList<EventListItem>()
    }

    /**
     * Calls RPC `get_v3_event_detail` with `p_event_id`.
     */
    suspend fun getEventDetail(eventId: String): Result<EventDetail?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_EVENT_DETAIL, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonObject -> json.decodeFromJsonElement<EventDetail>(element)
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                json.decodeFromJsonElement<EventDetail>(first)
            }
            is JsonNull -> null
            else -> throw IllegalStateException("Unexpected response format from $RPC_EVENT_DETAIL.")
        }
    }

    /**
     * Calls RPC `mark_v3_event_read` with `p_event_id`, ignoring any errors.
     */
    suspend fun markEventRead(eventId: String) {
        if (!SupabaseConfig.isConfigured) return
        try {
            val rpcParams = buildJsonObject {
                put("p_event_id", eventId.trim())
            }
            clientProvider().postgrest.rpc(function = RPC_MARK_READ, parameters = rpcParams)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Explicitly ignored per specification
        }
    }

    /**
     * Calls RPC `get_v3_my_rsvp` with `p_event_id`.
     */
    suspend fun getMyRsvp(eventId: String): Result<MyEventRsvp?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_MY_RSVP, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> {
                if (element.isEmpty()) null else json.decodeFromJsonElement<MyEventRsvp>(element)
            }
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                if (first is JsonNull) null else json.decodeFromJsonElement<MyEventRsvp>(first)
            }
            else -> null
        }
    }

    /**
     * Calls RPC `set_v3_event_rsvp` with `p_event_id`, `p_response`, `p_guests`, `p_note`.
     */
    suspend fun setEventRsvp(
        eventId: String,
        response: RsvpResponseOption,
        guests: Int,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            put("p_response", response.rpcValue)
            put("p_guests", guests.coerceIn(0, 10))
            putNullable("p_note", note?.trim()?.takeIf { it.isNotEmpty() })
        }

        clientProvider().postgrest.rpc(function = RPC_SET_RSVP, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `clear_v3_event_rsvp` with `p_event_id`.
     */
    suspend fun clearEventRsvp(eventId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_CLEAR_RSVP, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `get_v3_event_rsvp_summary` with `p_event_id`.
     */
    suspend fun getEventRsvpSummary(eventId: String): Result<EventRsvpSummary?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_RSVP_SUMMARY, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> json.decodeFromJsonElement<EventRsvpSummary>(element)
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                if (first is JsonNull) null else json.decodeFromJsonElement<EventRsvpSummary>(first)
            }
            else -> throw IllegalStateException("Unexpected response format from $RPC_RSVP_SUMMARY.")
        }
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

    private fun JsonObjectBuilder.putNullable(
        key: String,
        value: String?,
    ) {
        if (value == null) {
            put(key, JsonNull)
        } else {
            put(key, JsonPrimitive(value))
        }
    }

    companion object {
        const val FEED_PAGE_SIZE = 20
        const val CALENDAR_MONTH_LIMIT = 200

        private const val RPC_LIST_EVENTS = "list_v3_events_for_viewer"
        private const val RPC_EVENT_DETAIL = "get_v3_event_detail"
        private const val RPC_MARK_READ = "mark_v3_event_read"
        private const val RPC_GET_MY_RSVP = "get_v3_my_rsvp"
        private const val RPC_SET_RSVP = "set_v3_event_rsvp"
        private const val RPC_CLEAR_RSVP = "clear_v3_event_rsvp"
        private const val RPC_RSVP_SUMMARY = "get_v3_event_rsvp_summary"
    }
}
