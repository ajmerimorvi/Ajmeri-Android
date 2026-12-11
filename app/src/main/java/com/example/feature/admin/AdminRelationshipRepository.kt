package com.example.feature.admin

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AdminRelationshipRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    suspend fun listRelationshipRequests(
        scope: RelationshipScope,
        limit: Int = REQUESTS_LIMIT,
    ): Result<List<RelationshipRequestItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_scope", scope.value)
            put("p_limit", limit)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_REQUESTS, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<RelationshipRequestItem>(element)
    }

    suspend fun recommendRelationship(
        requestId: String,
        recommend: Boolean,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_request_id", requestId)
            put("p_recommend", recommend)
            if (trimmedNote == null) put("p_note", JsonNull) else put("p_note", trimmedNote)
        }
        clientProvider().postgrest.rpc(function = RPC_RECOMMEND_RELATIONSHIP, parameters = params)
    }

    suspend fun decideRelationship(
        requestId: String,
        approve: Boolean,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_request_id", requestId)
            put("p_approve", approve)
            if (trimmedNote == null) put("p_note", JsonNull) else put("p_note", trimmedNote)
        }
        clientProvider().postgrest.rpc(function = RPC_DECIDE_RELATIONSHIP, parameters = params)
    }

    suspend fun listRelationshipsDetailed(
        search: String? = null,
        limit: Int = RELATIONSHIPS_PAGE_SIZE,
        offset: Int = 0,
        status: String? = null,
        personAId: String? = null,
        personBId: String? = null,
    ): Result<List<RelationshipListItem>> = runSuspendCatching {
        ensureConfigured()
        val trimmedSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedStatus = status?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedA = personAId?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedB = personBId?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            if (trimmedSearch == null) put("p_search", JsonNull) else put("p_search", trimmedSearch)
            put("p_limit", limit)
            put("p_offset", offset)
            if (trimmedStatus == null) put("p_status", JsonNull) else put("p_status", trimmedStatus)
            if (trimmedA == null) put("p_person_a", JsonNull) else put("p_person_a", trimmedA)
            if (trimmedB == null) put("p_person_b", JsonNull) else put("p_person_b", trimmedB)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_RELATIONSHIPS, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<RelationshipListItem>(element)
    }

    suspend fun resolvePendingRelationship(
        relationshipId: String,
        approve: Boolean,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_relationship_id", relationshipId)
            put("p_approve", approve)
            if (trimmedNote == null) put("p_note", JsonNull) else put("p_note", trimmedNote)
        }
        clientProvider().postgrest.rpc(function = RPC_RESOLVE_PENDING, parameters = params)
    }

    suspend fun adminCreateRelationship(data: JsonObject): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_data", data)
        }
        clientProvider().postgrest.rpc(function = RPC_ADMIN_CREATE, parameters = params)
    }

    suspend fun proposeRelationship(data: JsonObject): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_data", data)
        }
        clientProvider().postgrest.rpc(function = RPC_PROPOSE_PHASE4, parameters = params)
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    private inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    companion object {
        const val REQUESTS_LIMIT = 100
        const val RELATIONSHIPS_PAGE_SIZE = 50

        private const val RPC_LIST_REQUESTS = "list_relationship_requests_detailed"
        private const val RPC_RECOMMEND_RELATIONSHIP = "recommend_relationship"
        private const val RPC_DECIDE_RELATIONSHIP = "decide_relationship"
        private const val RPC_LIST_RELATIONSHIPS = "list_relationships_detailed"
        private const val RPC_RESOLVE_PENDING = "admin_resolve_pending_relationship"
        private const val RPC_ADMIN_CREATE = "admin_create_relationship"
        private const val RPC_PROPOSE_PHASE4 = "propose_relationship_phase4"
    }
}
