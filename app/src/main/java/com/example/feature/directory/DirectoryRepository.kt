package com.example.feature.directory

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.preferences.AppLanguage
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

class DirectoryRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Calls the Postgres RPC `search_families` with all expected filter, pagination,
     * and sort parameters.
     */
    suspend fun searchFamilies(params: SearchFamiliesParams): Result<List<Family>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            putNullable("p_query", params.query?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_sub_caste", params.subCaste?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_village", params.village?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_area", params.area?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_occupation", params.occupation?.trim()?.takeIf { it.isNotEmpty() })
            put("p_offset", params.offset)
            put("p_limit", params.limit)
            putNullable("p_sort", params.sort?.trim()?.takeIf { it.isNotEmpty() })
        }

        clientProvider().postgrest
            .rpc(function = RPC_SEARCH_FAMILIES, parameters = rpcParams)
            .decodeList<Family>()
    }

    /**
     * Calls the Postgres RPC `get_directory_filter_options` with `p_field` ("sub_caste" or "village_city")
     * and `p_language` ("gu" or "en"), returning distinct non-blank `value` strings.
     */
    suspend fun getFilterOptions(
        field: String,
        language: AppLanguage,
    ): Result<List<String>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_field", field)
            put("p_language", language.code)
        }

        clientProvider().postgrest
            .rpc(function = RPC_FILTER_OPTIONS, parameters = rpcParams)
            .decodeList<FilterOption>()
            .mapNotNull { it.value?.trim()?.takeIf { v -> v.isNotEmpty() } }
            .distinct()
    }

    /**
     * Calls the Postgres RPC `get_family_details` with `p_family_id`.
     * Handles both single JSON object responses and 1-element JSON array responses cleanly.
     */
    suspend fun getFamilyDetails(familyId: String): Result<FamilyDetails> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_family_id", familyId)
        }

        val jsonElement = clientProvider().postgrest
            .rpc(function = RPC_FAMILY_DETAILS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (jsonElement) {
            is JsonObject -> json.decodeFromJsonElement<FamilyDetails>(jsonElement)
            is JsonArray -> {
                val first = jsonElement.firstOrNull()
                    ?: throw NoSuchElementException("Family details not found.")
                json.decodeFromJsonElement<FamilyDetails>(first)
            }
            else -> throw IllegalStateException("Unexpected response format from get_family_details.")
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
        const val FIELD_SUB_CASTE = "sub_caste"
        const val FIELD_VILLAGE_CITY = "village_city"

        private const val RPC_SEARCH_FAMILIES = "search_families"
        private const val RPC_FILTER_OPTIONS = "get_directory_filter_options"
        private const val RPC_FAMILY_DETAILS = "get_family_details"
    }
}
