package com.example.feature.tree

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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class FamilyTreeRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Calls RPC `search_tree_people_phase5` with `p_search` and `p_limit = 30`.
     */
    suspend fun searchTreePeople(
        search: String,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): Result<List<TreeSearchHit>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_search", search.trim())
            put("p_limit", limit)
        }

        clientProvider().postgrest
            .rpc(function = RPC_SEARCH_TREE_PEOPLE, parameters = rpcParams)
            .decodeList<TreeSearchHit>()
    }

    /**
     * Calls RPC `get_my_tree_person_phase5` (no parameters).
     * Returns the linked person ID if present, otherwise null.
     */
    suspend fun getMyTreePerson(): Result<String?> = runSuspendCatching {
        ensureConfigured()

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_MY_TREE_PERSON)
            .decodeAs<JsonElement>()

        extractPersonId(element)
    }

    /**
     * Calls RPC `get_family_people_phase5` with `p_family_id`.
     */
    suspend fun getFamilyPeoplePhase5(
        familyId: String,
    ): Result<List<FamilyPersonOption>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_family_id", familyId.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_FAMILY_PEOPLE, parameters = rpcParams)
            .decodeAs<JsonElement>()

        parseFamilyPeoplePhase5(element)
    }

    /**
     * Calls RPC `get_family_tree_generations_phase5` with `p_root`, `p_up`, `p_down`,
     * `p_side`, and `p_node_limit = 200`.
     */
    suspend fun getFamilyTreeGenerations(
        rootPersonId: String,
        up: Int,
        down: Int,
        side: Int,
        nodeLimit: Int = DEFAULT_NODE_LIMIT,
    ): Result<FamilyTreeResponse> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_root", rootPersonId.trim())
            put("p_up", up)
            put("p_down", down)
            put("p_side", side)
            put("p_node_limit", nodeLimit)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_TREE_GENERATIONS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonObject -> json.decodeFromJsonElement<FamilyTreeResponse>(element)
            is JsonArray -> {
                val first = element.firstOrNull()
                    ?: return@runSuspendCatching FamilyTreeResponse(nodes = emptyList(), edges = emptyList())
                json.decodeFromJsonElement<FamilyTreeResponse>(first)
            }
            is JsonNull -> FamilyTreeResponse(nodes = emptyList(), edges = emptyList())
            else -> throw IllegalStateException(
                "Unexpected response format from $RPC_GET_TREE_GENERATIONS.",
            )
        }
    }

    /**
     * Calls RPC `export_community_tree_phase5` with `p_offset` and `p_limit` (super_admin only).
     */
    suspend fun exportCommunityTreePage(
        offset: Int,
        limit: Int = COMMUNITY_EXPORT_PAGE_SIZE,
    ): Result<List<JsonObject>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_offset", offset)
            put("p_limit", limit)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_EXPORT_COMMUNITY_TREE, parameters = rpcParams)
            .decodeAs<JsonElement>()

        when (element) {
            is JsonArray -> element.mapNotNull { it as? JsonObject }
            is JsonNull -> emptyList()
            is JsonObject -> listOf(element)
            else -> emptyList()
        }
    }

    private fun extractPersonId(element: JsonElement): String? = when (element) {
        is JsonNull -> null
        is JsonPrimitive -> element.content.trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        is JsonObject -> {
            val candidateKeys = listOf("person_id", "id", "get_my_tree_person_phase5")
            candidateKeys.firstNotNullOfOrNull { key ->
                (element[key] as? JsonPrimitive)
                    ?.takeUnless { it is JsonNull }
                    ?.content
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            }
        }
        is JsonArray -> element.firstOrNull()?.let(::extractPersonId)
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
        const val DEFAULT_SEARCH_LIMIT = 30
        const val DEFAULT_NODE_LIMIT = 200
        const val COMMUNITY_EXPORT_PAGE_SIZE = 1000

        private const val RPC_SEARCH_TREE_PEOPLE = "search_tree_people_phase5"
        private const val RPC_GET_MY_TREE_PERSON = "get_my_tree_person_phase5"
        private const val RPC_GET_FAMILY_PEOPLE = "get_family_people_phase5"
        private const val RPC_GET_TREE_GENERATIONS = "get_family_tree_generations_phase5"
        private const val RPC_EXPORT_COMMUNITY_TREE = "export_community_tree_phase5"
    }
}
