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
            putNullable("p_note", note?.trim()?.take(MAX_RSVP_NOTE_LENGTH)?.takeIf { it.isNotEmpty() })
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

    /**
     * Calls RPC `preview_v3_event_audience` with `p_scope`, `p_family_id`, `p_targets`.
     */
    suspend fun previewAudience(
        scope: EventAudienceScope,
        familyId: String?,
        targets: List<EventTargetSelection>,
    ): Result<EventAudiencePreview?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_scope", scope.rpcValue)
            putNullable(
                "p_family_id",
                if (scope == EventAudienceScope.FAMILY) familyId?.trim()?.takeIf { it.isNotEmpty() } else null,
            )
            if (scope == EventAudienceScope.SELECTED && targets.isNotEmpty()) {
                put("p_targets", buildTargetsJsonArray(targets))
            } else {
                put("p_targets", JsonNull)
            }
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_PREVIEW_AUDIENCE, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> json.decodeFromJsonElement<EventAudiencePreview>(element)
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                if (first is JsonNull) null else json.decodeFromJsonElement<EventAudiencePreview>(first)
            }
            else -> null
        }
    }

    /**
     * Calls RPC `find_v3_similar_events` before saving.
     */
    suspend fun findSimilarEvents(
        titleGu: String,
        startAt: String,
        category: EventCategory,
        familyId: String?,
        excludeEventId: String?,
    ): Result<List<SimilarEventItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_title_gu", titleGu.trim())
            put("p_start_at", startAt)
            put("p_category", category.rpcValue ?: EventCategory.OTHER.rpcValue!!)
            putNullable("p_family_id", familyId?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_exclude_event_id", excludeEventId?.trim()?.takeIf { it.isNotEmpty() })
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_FIND_SIMILAR, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonObject) json.decodeFromJsonElement<SimilarEventItem>(item) else null
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `create_v3_event` with `p_data` and returns the created event id.
     */
    suspend fun createEvent(data: JsonObject): Result<String> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_data", data)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_CREATE_EVENT, parameters = rpcParams)
            .decodeAs<JsonElement>()

        parseCreatedEventId(element)
            ?: throw IllegalStateException("Created event ID was missing from $RPC_CREATE_EVENT response.")
    }

    /**
     * Calls RPC `get_v3_event_permissions` with `p_event_id`.
     */
    suspend fun getEventPermissions(eventId: String): Result<EventPermissions> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_EVENT_PERMISSIONS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonObject -> json.decodeFromJsonElement<EventPermissions>(element)
            is JsonArray -> {
                val first = element.firstOrNull()
                if (first is JsonObject) json.decodeFromJsonElement<EventPermissions>(first) else EventPermissions()
            }
            else -> EventPermissions()
        }
    }

    /**
     * Calls RPC `update_v3_event` with `p_event_id` and `p_data` containing only changed allowed fields.
     */
    suspend fun updateEvent(eventId: String, data: JsonObject): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            put("p_data", data)
        }

        clientProvider().postgrest.rpc(function = RPC_UPDATE_EVENT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `publish_v3_event` with `p_event_id`.
     */
    suspend fun publishEvent(eventId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_PUBLISH_EVENT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `cancel_v3_event` with `p_event_id` and optional `p_reason`.
     */
    suspend fun cancelEvent(eventId: String, reason: String?): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            putNullable("p_reason", reason?.trim()?.takeIf { it.isNotEmpty() })
        }

        clientProvider().postgrest.rpc(function = RPC_CANCEL_EVENT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `list_v3_event_revisions` with `p_event_id`.
     */
    suspend fun listEventRevisions(eventId: String): Result<List<EventRevisionItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_REVISIONS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonObject) json.decodeFromJsonElement<EventRevisionItem>(item) else null
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `list_v3_event_co_organizers` with `p_event_id`.
     */
    suspend fun listCoOrganizers(eventId: String): Result<List<EventCoOrganizerItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_CO_ORGANIZERS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonObject) json.decodeFromJsonElement<EventCoOrganizerItem>(item) else null
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `search_v3_co_organizer_candidates` with `p_event_id`, `p_query`, `p_limit`.
     */
    suspend fun searchCoOrganizerCandidates(
        eventId: String,
        query: String,
        limit: Int = CO_ORGANIZER_SEARCH_LIMIT,
    ): Result<List<EventCoOrganizerCandidate>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            putNullable("p_query", query.trim().takeIf { it.isNotEmpty() })
            put("p_limit", limit)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_SEARCH_CO_ORGANIZER_CANDIDATES, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonObject) json.decodeFromJsonElement<EventCoOrganizerCandidate>(item) else null
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `add_v3_event_co_organizer` with `p_event_id`, `p_profile_id`.
     */
    suspend fun addCoOrganizer(eventId: String, profileId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            put("p_profile_id", profileId.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_ADD_CO_ORGANIZER, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `remove_v3_event_co_organizer` with `p_event_id`, `p_profile_id`.
     */
    suspend fun removeCoOrganizer(eventId: String, profileId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_event_id", eventId.trim())
            put("p_profile_id", profileId.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_REMOVE_CO_ORGANIZER, parameters = rpcParams)
        Unit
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
        const val CO_ORGANIZER_SEARCH_LIMIT = 20

        private const val RPC_LIST_EVENTS = "list_v3_events_for_viewer"
        private const val RPC_EVENT_DETAIL = "get_v3_event_detail"
        private const val RPC_MARK_READ = "mark_v3_event_read"
        private const val RPC_GET_MY_RSVP = "get_v3_my_rsvp"
        private const val RPC_SET_RSVP = "set_v3_event_rsvp"
        private const val RPC_CLEAR_RSVP = "clear_v3_event_rsvp"
        private const val RPC_RSVP_SUMMARY = "get_v3_event_rsvp_summary"
        private const val RPC_PREVIEW_AUDIENCE = "preview_v3_event_audience"
        private const val RPC_FIND_SIMILAR = "find_v3_similar_events"
        private const val RPC_CREATE_EVENT = "create_v3_event"
        private const val RPC_EVENT_PERMISSIONS = "get_v3_event_permissions"
        private const val RPC_UPDATE_EVENT = "update_v3_event"
        private const val RPC_PUBLISH_EVENT = "publish_v3_event"
        private const val RPC_CANCEL_EVENT = "cancel_v3_event"
        private const val RPC_LIST_REVISIONS = "list_v3_event_revisions"
        private const val RPC_LIST_CO_ORGANIZERS = "list_v3_event_co_organizers"
        private const val RPC_SEARCH_CO_ORGANIZER_CANDIDATES = "search_v3_co_organizer_candidates"
        private const val RPC_ADD_CO_ORGANIZER = "add_v3_event_co_organizer"
        private const val RPC_REMOVE_CO_ORGANIZER = "remove_v3_event_co_organizer"
    }
}
