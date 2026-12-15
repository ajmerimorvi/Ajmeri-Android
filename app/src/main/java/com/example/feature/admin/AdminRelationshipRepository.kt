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
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_REQUESTS)
            .decodeAs<JsonElement>()
        val all = decodeLenientList<RelationshipRequestItem>(element)
        val filtered = all.filter { item ->
            val normalizedStatus = item.status?.trim()?.lowercase().orEmpty()
            val isFinalized = normalizedStatus in FINALIZED_REQUEST_STATUSES
            when (scope) {
                RelationshipScope.PENDING -> !isFinalized
                RelationshipScope.HISTORY -> isFinalized
            }
        }
        filtered.take(limit.coerceAtLeast(1))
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
        val trimmedSearch = search?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val trimmedStatus = status?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val trimmedA = personAId?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedB = personBId?.trim()?.takeIf { it.isNotEmpty() }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_RELATIONSHIPS)
            .decodeAs<JsonElement>()
        val all = decodeLenientList<RelationshipListItem>(element)
        val filtered = all.filter { item ->
            val matchesStatus = trimmedStatus == null ||
                item.status?.trim()?.lowercase() == trimmedStatus
            val matchesA = trimmedA == null ||
                item.personAId?.trim() == trimmedA ||
                item.personBId?.trim() == trimmedA
            val matchesB = trimmedB == null ||
                item.personBId?.trim() == trimmedB ||
                item.personAId?.trim() == trimmedB
            val matchesSearch = trimmedSearch == null || listOfNotNull(
                item.personANameEn,
                item.personANameGu,
                item.personACode,
                item.personBNameEn,
                item.personBNameGu,
                item.personBCode,
                item.relationshipType,
                item.status,
            ).any { field -> field.lowercase().contains(trimmedSearch) }
            matchesStatus && matchesA && matchesB && matchesSearch
        }
        val total = filtered.size
        filtered
            .drop(offset.coerceAtLeast(0))
            .take(limit.coerceAtLeast(1))
            .map { it.copy(totalCount = total) }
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

        private val FINALIZED_REQUEST_STATUSES = setOf("approved", "rejected", "cancelled", "declined")

        private const val RPC_LIST_REQUESTS = "list_relationship_requests_for_review"
        private const val RPC_RECOMMEND_RELATIONSHIP = "recommend_relationship"
        private const val RPC_DECIDE_RELATIONSHIP = "decide_relationship"
        private const val RPC_LIST_RELATIONSHIPS = "list_relationships_for_management"
        private const val RPC_RESOLVE_PENDING = "admin_resolve_pending_relationship"
        private const val RPC_ADMIN_CREATE = "admin_create_relationship"
        private const val RPC_PROPOSE_PHASE4 = "propose_relationship_phase4"
    }
}
