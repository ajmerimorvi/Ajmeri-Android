package com.example.feature.business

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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class BusinessRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    /**
     * Calls RPC `search_business_listings`.
     */
    suspend fun searchBusinesses(params: SearchBusinessParams): Result<List<BusinessListingItem>> =
        runSuspendCatching {
            ensureConfigured()

            val rpcParams = buildJsonObject {
                putNullable("p_query", params.query?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_category", params.category?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_listing_type", params.listingType?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_area", params.area?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_city", params.city?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_pincode", params.pincode?.trim()?.takeIf { it.isNotEmpty() })
                putNullable("p_service_mode", params.serviceMode?.trim()?.takeIf { it.isNotEmpty() })
                put("p_verified_only", params.verifiedOnly)
                put("p_emergency_only", params.emergencyOnly)
                put("p_home_based_only", params.homeBasedOnly)
                put("p_sort", params.sort)
                put("p_offset", params.offset)
                put("p_limit", params.limit)
            }

            clientProvider().postgrest
                .rpc(function = RPC_SEARCH_BUSINESSES, parameters = rpcParams)
                .decodeList<BusinessListingItem>()
        }

    /**
     * Calls RPC `get_business_listing` with `p_id`.
     * Handles both single JSON object and JSON array (using first item); returns null if empty.
     */
    suspend fun getBusinessListing(id: String): Result<BusinessListingDetail?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_BUSINESS_LISTING, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> if (element.isEmpty()) null else json.decodeFromJsonElement<BusinessListingDetail>(element)
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                if (first is JsonNull) null else json.decodeFromJsonElement<BusinessListingDetail>(first)
            }
            else -> throw IllegalStateException("Unexpected response format from $RPC_GET_BUSINESS_LISTING.")
        }
    }

    /**
     * Calls RPC `increment_business_stat` with `p_business_id` and `p_metric` ("view", "call", or "whatsapp").
     * Errors are ignored per specification.
     */
    suspend fun incrementBusinessStat(businessId: String, metric: String) {
        if (!SupabaseConfig.isConfigured) return
        try {
            val rpcParams = buildJsonObject {
                put("p_business_id", businessId.trim())
                put("p_metric", metric)
            }
            clientProvider().postgrest.rpc(function = RPC_INCREMENT_STAT, parameters = rpcParams)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Explicitly ignored per specification
        }
    }

    /**
     * Calls RPC `has_recommended_business` with `p_id`.
     */
    suspend fun hasRecommendedBusiness(id: String): Result<Boolean> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_HAS_RECOMMENDED, parameters = rpcParams)
            .decodeAs<JsonElement>()

        extractBoolean(element)
    }

    /**
     * Calls RPC `recommend_business` with `p_id` and `p_tags = []`.
     */
    suspend fun recommendBusiness(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
            put("p_tags", buildJsonArray { })
        }

        clientProvider().postgrest.rpc(function = RPC_RECOMMEND_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `unrecommend_business` with `p_id`.
     */
    suspend fun unrecommendBusiness(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_UNRECOMMEND_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `report_business` with `p_id` and `p_reason`.
     */
    suspend fun reportBusiness(id: String, reason: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
            put("p_reason", reason.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_REPORT_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `save_business` with `p_id`.
     */
    suspend fun saveBusiness(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_SAVE_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `unsave_business` with `p_id`.
     */
    suspend fun unsaveBusiness(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_UNSAVE_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `create_business_listing` with `p_payload`, returning the created listing ID.
     */
    suspend fun createBusinessListing(payload: JsonObject): Result<String> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_payload", payload)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_CREATE_BUSINESS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        parseCreatedBusinessId(element)
            ?: throw IllegalStateException("Created business listing ID was missing from $RPC_CREATE_BUSINESS response.")
    }

    /**
     * Calls RPC `get_business_owner_stats` with `p_id`.
     * Returns null when the current user is not the owner / admin or when empty.
     */
    suspend fun getBusinessOwnerStats(id: String): Result<BusinessOwnerStats?> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_GET_OWNER_STATS, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> if (element.isEmpty()) null else json.decodeFromJsonElement<BusinessOwnerStats>(element)
            is JsonArray -> {
                val first = element.firstOrNull() ?: return@runSuspendCatching null
                if (first is JsonNull || (first is JsonObject && first.isEmpty())) {
                    null
                } else {
                    json.decodeFromJsonElement<BusinessOwnerStats>(first)
                }
            }
            else -> null
        }
    }

    /**
     * Calls RPC `list_business_listings_admin` with `p_status`, `p_query`, `p_offset`, `p_limit`.
     */
    suspend fun listBusinessListingsAdmin(
        status: String?,
        query: String?,
        offset: Int,
        limit: Int = ADMIN_PAGE_SIZE,
    ): Result<List<AdminBusinessListingItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            putNullable("p_status", status?.trim()?.takeIf { it.isNotEmpty() })
            putNullable("p_query", query?.trim()?.takeIf { it.isNotEmpty() })
            put("p_offset", offset)
            put("p_limit", limit)
        }

        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_BUSINESS_ADMIN, parameters = rpcParams)
            .decodeAs<JsonElement>()

        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonObject) json.decodeFromJsonElement<AdminBusinessListingItem>(item) else null
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `verify_business_listing` with `p_id`.
     */
    suspend fun verifyBusinessListing(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_VERIFY_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `set_business_status` with `p_id`, `p_status`, `p_reason`.
     */
    suspend fun setBusinessStatus(
        id: String,
        status: String,
        reason: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
            put("p_status", status.trim())
            putNullable("p_reason", reason?.trim()?.takeIf { it.isNotEmpty() })
        }

        clientProvider().postgrest.rpc(function = RPC_SET_BUSINESS_STATUS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `submit_my_business_edit` with `p_id` and `p_payload`.
     * Stages owner edits for admin approval (members must never call update_business_listing).
     */
    suspend fun submitMyBusinessEdit(
        id: String,
        payload: JsonObject,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
            put("p_payload", payload)
        }

        clientProvider().postgrest.rpc(function = RPC_SUBMIT_MY_BUSINESS_EDIT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `approve_my_business_edit` with `p_id`.
     * Applies staged `pending_business_changes` to the public listing (admin / assigned city moderator).
     */
    suspend fun approveMyBusinessEdit(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_APPROVE_MY_BUSINESS_EDIT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `reject_my_business_edit` with `p_id` and `p_reason`.
     * Rejects staged `pending_business_changes` while leaving the live listing intact and public.
     */
    suspend fun rejectMyBusinessEdit(id: String, reason: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildRejectOwnerEditParams(id = id, reason = reason)
        clientProvider().postgrest.rpc(function = RPC_REJECT_MY_BUSINESS_EDIT, parameters = rpcParams)
        Unit
    }

    /**
     * Resolves the signed-in owner's person ID via RPC `business_resolve_my_person_id` first,
     * falling back to `get_my_member_profile` (`id`) if the RPC fails.
     */
    suspend fun resolveMyPersonId(): Result<String?> = runSuspendCatching {
        ensureConfigured()
        try {
            val element = clientProvider().postgrest
                .rpc(function = RPC_RESOLVE_MY_PERSON_ID)
                .decodeAs<JsonElement>()
            return@runSuspendCatching extractBusinessPersonId(element)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            val fallback = clientProvider().postgrest
                .rpc(function = RPC_GET_MY_MEMBER_PROFILE)
                .decodeAs<JsonElement>()
            extractBusinessPersonId(fallback)
        }
    }

    /**
     * Calls RPC `list_business_city_assignments` (no params, Super Admin only).
     */
    suspend fun listBusinessCityAssignments(): Result<List<BusinessCityAssignment>> = runSuspendCatching {
        ensureConfigured()

        val response = clientProvider().postgrest.rpc(function = RPC_LIST_CITY_ASSIGNMENTS)
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") return@runSuspendCatching emptyList()

        val element = json.parseToJsonElement(raw)
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                runCatching { json.decodeFromJsonElement<BusinessCityAssignment>(item) }.getOrNull()
            }
            is JsonObject -> {
                val arrayCandidate = element["items"] ?: element["data"] ?: element["rows"]
                if (arrayCandidate is JsonArray) {
                    arrayCandidate.mapNotNull { item ->
                        runCatching { json.decodeFromJsonElement<BusinessCityAssignment>(item) }.getOrNull()
                    }
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `save_business_city_assignment` with `p_sub_admin_id` and `p_city_key`.
     */
    suspend fun saveBusinessCityAssignment(
        subAdminId: String,
        cityKey: String,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_sub_admin_id", subAdminId.trim())
            put("p_city_key", cityKey.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_SAVE_CITY_ASSIGNMENT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `delete_business_city_assignment` with `p_id`.
     */
    suspend fun deleteBusinessCityAssignment(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val cleanId = id.trim()
        val rpcParams = buildJsonObject {
            val asLong = cleanId.toLongOrNull()
            if (asLong != null) put("p_id", asLong) else put("p_id", cleanId)
        }

        clientProvider().postgrest.rpc(function = RPC_DELETE_CITY_ASSIGNMENT, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `list_my_business_listings` (no params).
     * Returns all listings owned by the signed-in user including pending_business_changes & rejection_reason.
     */
    suspend fun listMyBusinessListings(): Result<List<MyBusinessListingItem>> = runSuspendCatching {
        ensureConfigured()

        val response = clientProvider().postgrest.rpc(function = RPC_LIST_MY_BUSINESSES)
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") return@runSuspendCatching emptyList()

        val element = json.parseToJsonElement(raw)
        when (element) {
            is JsonArray -> element.mapNotNull { item ->
                runCatching { json.decodeFromJsonElement<MyBusinessListingItem>(item) }.getOrNull()
            }
            is JsonObject -> {
                val arrayCandidate = element["items"] ?: element["data"] ?: element["rows"]
                if (arrayCandidate is JsonArray) {
                    arrayCandidate.mapNotNull { item ->
                        runCatching { json.decodeFromJsonElement<MyBusinessListingItem>(item) }.getOrNull()
                    }
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
    }

    /**
     * Calls RPC `delete_my_business_listing` with `p_id` (archives the owner's listing).
     */
    suspend fun deleteMyBusinessListing(id: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_id", id.trim())
        }

        clientProvider().postgrest.rpc(function = RPC_DELETE_MY_BUSINESS, parameters = rpcParams)
        Unit
    }

    /**
     * Calls RPC `list_business_listing_audit` with `p_business_id`.
     * Returns audit trail rows ordered newest first.
     */
    suspend fun listBusinessAudit(id: String): Result<List<BusinessAuditItem>> = runSuspendCatching {
        ensureConfigured()

        val rpcParams = buildJsonObject {
            put("p_business_id", id.trim())
        }

        val response = clientProvider().postgrest.rpc(
            function = RPC_LIST_BUSINESS_AUDIT,
            parameters = rpcParams,
        )
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") return@runSuspendCatching emptyList()

        val element = json.parseToJsonElement(raw)
        val parsed = when (element) {
            is JsonArray -> element.mapNotNull { item ->
                runCatching { json.decodeFromJsonElement<BusinessAuditItem>(item) }.getOrNull()
            }
            is JsonObject -> {
                val arrayCandidate = element["items"] ?: element["data"] ?: element["rows"]
                if (arrayCandidate is JsonArray) {
                    arrayCandidate.mapNotNull { item ->
                        runCatching { json.decodeFromJsonElement<BusinessAuditItem>(item) }.getOrNull()
                    }
                } else {
                    emptyList()
                }
            }
            else -> emptyList()
        }
        parsed.sortedByDescending { it.createdAt.orEmpty() }
    }

    /**
     * Calls RPC `get_business_taxonomy` (no params) and caches the result in memory.
     * Does not fabricate fallback categories on failure.
     */
    suspend fun getBusinessTaxonomy(forceRefresh: Boolean = false): Result<BusinessTaxonomy> = runSuspendCatching {
        if (!forceRefresh) {
            cachedTaxonomy?.let { return@runSuspendCatching it }
        }
        ensureConfigured()

        val response = clientProvider().postgrest.rpc(function = RPC_GET_BUSINESS_TAXONOMY)
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") {
            throw IllegalStateException("Empty taxonomy response")
        }

        val element = json.parseToJsonElement(raw)
        val unwrapped = when (element) {
            is JsonArray -> element.firstOrNull() ?: throw IllegalStateException("Empty taxonomy response")
            else -> element
        }
        val taxonomy = json.decodeFromJsonElement<BusinessTaxonomy>(unwrapped)
        cachedTaxonomy = taxonomy
        taxonomy
    }

    private fun extractBoolean(element: JsonElement): Boolean = when (element) {
        is JsonNull -> false
        is JsonPrimitive -> element.booleanOrNull
            ?: element.content.trim().equals("true", ignoreCase = true)
        is JsonObject -> {
            val keys = listOf("has_recommended_business", "recommended", "has_recommended", "value", "result")
            keys.firstNotNullOfOrNull { key ->
                (element[key] as? JsonPrimitive)?.booleanOrNull
            } ?: false
        }
        is JsonArray -> element.firstOrNull()?.let(::extractBoolean) ?: false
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
        const val PAGE_SIZE = 20
        const val ADMIN_PAGE_SIZE = 50

        const val METRIC_VIEW = "view"
        const val METRIC_CALL = "call"
        const val METRIC_WHATSAPP = "whatsapp"
        const val METRIC_SAVE = "save"

        @Volatile
        private var cachedTaxonomy: BusinessTaxonomy? = null

        private const val RPC_SEARCH_BUSINESSES = "search_business_listings"
        private const val RPC_GET_BUSINESS_LISTING = "get_business_listing"
        private const val RPC_INCREMENT_STAT = "increment_business_stat"
        private const val RPC_HAS_RECOMMENDED = "has_recommended_business"
        private const val RPC_RECOMMEND_BUSINESS = "recommend_business"
        private const val RPC_UNRECOMMEND_BUSINESS = "unrecommend_business"
        private const val RPC_REPORT_BUSINESS = "report_business"
        private const val RPC_CREATE_BUSINESS = "create_business_listing"
        private const val RPC_GET_OWNER_STATS = "get_business_owner_stats"
        private const val RPC_LIST_BUSINESS_ADMIN = "list_business_listings_admin"
        private const val RPC_VERIFY_BUSINESS = "verify_business_listing"
        private const val RPC_SET_BUSINESS_STATUS = "set_business_status"
        private const val RPC_SUBMIT_MY_BUSINESS_EDIT = "submit_my_business_edit"
        private const val RPC_APPROVE_MY_BUSINESS_EDIT = "approve_my_business_edit"
        private const val RPC_REJECT_MY_BUSINESS_EDIT = "reject_my_business_edit"
        private const val RPC_RESOLVE_MY_PERSON_ID = "business_resolve_my_person_id"
        private const val RPC_GET_MY_MEMBER_PROFILE = "get_my_member_profile"
        private const val RPC_LIST_MY_BUSINESSES = "list_my_business_listings"
        private const val RPC_DELETE_MY_BUSINESS = "delete_my_business_listing"
        private const val RPC_LIST_BUSINESS_AUDIT = "list_business_listing_audit"
        private const val RPC_GET_BUSINESS_TAXONOMY = "get_business_taxonomy"
        private const val RPC_SAVE_BUSINESS = "save_business"
        private const val RPC_UNSAVE_BUSINESS = "unsave_business"
        private const val RPC_LIST_CITY_ASSIGNMENTS = "list_business_city_assignments"
        private const val RPC_SAVE_CITY_ASSIGNMENT = "save_business_city_assignment"
        private const val RPC_DELETE_CITY_ASSIGNMENT = "delete_business_city_assignment"
    }
}
