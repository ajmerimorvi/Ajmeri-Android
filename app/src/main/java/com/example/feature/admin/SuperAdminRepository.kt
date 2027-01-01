package com.example.feature.admin

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class MappedEdgeFunctionException(message: String) : Exception(message)

class SuperAdminRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    fun currentUserId(): String? = runCatching {
        clientProvider().auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    // --- 1. Accounts ---

    suspend fun listProfiles(
        role: String?,
        limit: Int = ACCOUNTS_PAGE_SIZE,
        offset: Int = 0,
    ): Result<List<ManagedProfileRow>> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_role", role)
            put("p_limit", limit)
            put("p_offset", offset)
        }
        clientProvider().postgrest
            .rpc("list_profiles", params)
            .decodeList<ManagedProfileRow>()
    }

    suspend fun setProfileActive(profileId: String, active: Boolean): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_profile_id", profileId)
            put("p_active", active)
        }
        clientProvider().postgrest.rpc("set_profile_active", params)
    }.map { }

    suspend fun provisionAccount(
        displayName: String,
        role: String,
        password: String,
        loginIdentifier: String,
        email: String,
        memberCode: String,
    ): Result<ProvisionAccountResponse> = runIoCatching {
        ensureConfigured()
        val body = buildProvisionAccountBody(
            displayName = displayName,
            role = role,
            password = password,
            loginIdentifier = loginIdentifier,
            email = email,
            memberCode = memberCode,
        )
        try {
            val response = clientProvider().functions.invoke(
                function = "admin-provision-account",
                body = body,
            )
            val status = response.status.value
            val raw = response.bodyAsText().trim()
            if (status !in 200..299) {
                val mapped = mapProvisionAccountHttpError(status, raw)
                throw MappedEdgeFunctionException(mapped ?: "Request failed (HTTP $status).")
            }
            if (raw.isEmpty()) {
                ProvisionAccountResponse(role = role)
            } else {
                json.decodeFromString<ProvisionAccountResponse>(raw)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (mapped: MappedEdgeFunctionException) {
            throw mapped
        } catch (rest: RestException) {
            val detail = listOfNotNull(rest.description, rest.error, rest.message).joinToString(" ")
            val mapped = mapProvisionAccountHttpError(rest.statusCode, detail)
            if (mapped != null) throw MappedEdgeFunctionException(mapped)
            throw rest
        }
    }

    suspend fun resetAccountPassword(profileId: String, password: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val body = buildJsonObject {
            put("profile_id", profileId.trim())
            put("password", password)
        }
        try {
            val response = clientProvider().functions.invoke(
                function = "admin-reset-password",
                body = body,
            )
            val status = response.status.value
            val raw = response.bodyAsText().trim()
            if (status !in 200..299) {
                val mapped = mapResetPasswordHttpError(status, raw)
                throw MappedEdgeFunctionException(mapped ?: "Request failed (HTTP $status).")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (mapped: MappedEdgeFunctionException) {
            throw mapped
        } catch (rest: RestException) {
            val detail = listOfNotNull(rest.description, rest.error, rest.message).joinToString(" ")
            val mapped = mapResetPasswordHttpError(rest.statusCode, detail)
            if (mapped != null) throw MappedEdgeFunctionException(mapped)
            throw rest
        }
    }

    // --- 1b. Account Lifecycle (Super Admin only: list, archive, restore, purge) ---

    suspend fun listArchivedAccounts(): Result<List<ArchivedAccountItem>> = runIoCatching {
        val element = invokeAccountLifecycleRaw(AccountLifecycleAction.LIST)
        parseArchivedAccountList(element)
    }

    suspend fun archiveAccountOrRole(profileId: String): Result<Unit> = runIoCatching {
        invokeAccountLifecycleRaw(
            action = AccountLifecycleAction.ARCHIVE,
            profileId = profileId,
        )
    }.map { }

    suspend fun restoreArchivedAccount(archiveId: String): Result<Unit> = runIoCatching {
        invokeAccountLifecycleRaw(
            action = AccountLifecycleAction.RESTORE,
            archiveId = archiveId,
        )
    }.map { }

    suspend fun purgeArchivedAccount(archiveId: String): Result<Unit> = runIoCatching {
        invokeAccountLifecycleRaw(
            action = AccountLifecycleAction.PURGE,
            archiveId = archiveId,
        )
    }.map { }

    private suspend fun invokeAccountLifecycleRaw(
        action: AccountLifecycleAction,
        profileId: String? = null,
        archiveId: String? = null,
    ): JsonElement {
        ensureConfigured()
        val body = buildAccountLifecycleBody(
            action = action,
            profileId = profileId,
            archiveId = archiveId,
        )
        try {
            val response = clientProvider().functions.invoke(
                function = EDGE_ACCOUNT_LIFECYCLE,
                body = body,
            )
            val status = response.status.value
            val raw = response.bodyAsText().trim()
            if (status !in 200..299) {
                throw EdgeFunctionDetailException(parseEdgeFunctionError(status, raw))
            }
            if (raw.isEmpty()) return JsonObject(emptyMap())
            return json.parseToJsonElement(raw)
        } catch (ce: CancellationException) {
            throw ce
        } catch (detail: EdgeFunctionDetailException) {
            throw detail
        } catch (rest: RestException) {
            val detail = listOfNotNull(rest.description, rest.error, rest.message).joinToString(" ")
            throw EdgeFunctionDetailException(
                parseEdgeFunctionError(rest.statusCode, detail),
            )
        }
    }

    // --- 1c. Sub-Admin Member Password Management ---

    suspend fun listPasswordResetMembers(): Result<List<PasswordResetMemberRow>> = runIoCatching {
        ensureConfigured()
        val element = clientProvider().postgrest
            .rpc(RPC_LIST_PASSWORD_RESET_MEMBERS)
            .decodeAs<JsonElement>()
        parsePasswordResetMembers(element)
    }

    /**
     * Calls `admin-reset-password` for a Sub-Admin scoped member.
     * Never logs or persists the password. Returns the server-returned password once if generated.
     */
    suspend fun resetMemberPasswordForSubAdmin(
        profileId: String,
        manualPassword: String?,
        generateByServer: Boolean,
    ): Result<String?> = runIoCatching {
        ensureConfigured()
        val body = buildAdminResetPasswordBody(
            profileId = profileId,
            manualPassword = manualPassword,
            generateByServer = generateByServer,
        )
        try {
            val response = clientProvider().functions.invoke(
                function = EDGE_ADMIN_RESET_PASSWORD,
                body = body,
            )
            val status = response.status.value
            val raw = response.bodyAsText().trim()
            if (status !in 200..299) {
                throw EdgeFunctionDetailException(parseEdgeFunctionError(status, raw))
            }
            parseGeneratedPasswordResponse(raw)
        } catch (ce: CancellationException) {
            throw ce
        } catch (detail: EdgeFunctionDetailException) {
            throw detail
        } catch (rest: RestException) {
            val detail = listOfNotNull(rest.description, rest.error, rest.message).joinToString(" ")
            throw EdgeFunctionDetailException(
                parseEdgeFunctionError(rest.statusCode, detail),
            )
        }
    }

    // --- 2. Sub-admin Assignments ---

    suspend fun listSubAdminAssignments(): Result<List<SubAdminAssignmentRow>> = runIoCatching {
        ensureConfigured()
        clientProvider().postgrest
            .rpc("list_sub_admin_assignments")
            .decodeList<SubAdminAssignmentRow>()
    }

    suspend fun createSubAdminAssignment(
        subAdminId: String,
        familyRecordId: String?,
        villageCityKey: String?,
        areaKey: String?,
        permissions: SubAdminPermissionSet,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_sub_admin_id", subAdminId)
            putNullableIdValue("p_family_record_id", familyRecordId)
            putNullableText("p_village_city_key", villageCityKey)
            putNullableText("p_area_key", areaKey)
            put("p_permissions", permissions.toJsonObject())
        }
        clientProvider().postgrest.rpc("create_sub_admin_assignment", params)
    }.map { }

    suspend fun deleteSubAdminAssignment(id: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_id", id)
        }
        clientProvider().postgrest.rpc("delete_sub_admin_assignment", params)
    }.map { }

    // --- 3. Privacy Rules ---

    suspend fun listPrivacyRules(): Result<List<PrivacyRuleRow>> = runIoCatching {
        ensureConfigured()
        clientProvider().postgrest
            .rpc("list_privacy_rules")
            .decodeList<PrivacyRuleRow>()
    }

    suspend fun listPrivacyVillages(): Result<List<String>> = runIoCatching {
        ensureConfigured()
        clientProvider().postgrest
            .rpc("list_privacy_villages")
            .decodeList<PrivacyVillageRow>()
            .mapNotNull { it.village?.trim()?.takeIf { v -> v.isNotEmpty() } }
            .distinct()
    }

    suspend fun previewPrivacyRule(
        gender: String?,
        village: String?,
    ): Result<PrivacyPreviewResult> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_gender", gender)
            putNullableText("p_village", village)
        }
        val elem = clientProvider().postgrest
            .rpc("preview_privacy_rule", params)
            .decodeAs<JsonElement>()
        when (elem) {
            is JsonObject -> json.decodeFromJsonElement<PrivacyPreviewResult>(elem)
            is JsonArray -> elem.firstOrNull()?.let { json.decodeFromJsonElement<PrivacyPreviewResult>(it) }
                ?: PrivacyPreviewResult(0, 0)
            else -> PrivacyPreviewResult(0, 0)
        }
    }

    suspend fun savePrivacyRule(
        id: String?,
        name: String,
        enabled: Boolean,
        gender: String?,
        village: String?,
        fields: List<String>,
        visibility: String,
        applyNow: Boolean,
    ): Result<SavePrivacyRuleResult> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableIdValue("p_id", id)
            put("p_name", name.trim())
            put("p_enabled", enabled)
            putNullableText("p_gender", gender)
            putNullableText("p_village", village)
            put("p_fields", buildJsonArray { fields.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
            put("p_visibility", visibility)
            put("p_apply_now", applyNow)
        }
        val elem = clientProvider().postgrest
            .rpc("save_privacy_rule", params)
            .decodeAs<JsonElement>()
        when (elem) {
            is JsonObject -> json.decodeFromJsonElement<SavePrivacyRuleResult>(elem)
            is JsonArray -> elem.firstOrNull()?.let { json.decodeFromJsonElement<SavePrivacyRuleResult>(it) }
                ?: SavePrivacyRuleResult()
            else -> SavePrivacyRuleResult()
        }
    }

    suspend fun applyPrivacyRule(id: String): Result<Int> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject { putIdValue("p_id", id) }
        val elem = clientProvider().postgrest
            .rpc("apply_privacy_rule", params)
            .decodeAs<JsonElement>()
        extractRpcIntCount(elem)
    }

    suspend fun deletePrivacyRule(id: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject { putIdValue("p_id", id) }
        clientProvider().postgrest.rpc("delete_privacy_rule", params)
    }.map { }

    // --- 4. Sub-caste Names ---

    suspend fun listSubCasteValues(): Result<List<SubCasteValueRow>> = runIoCatching {
        ensureConfigured()
        clientProvider().postgrest
            .rpc("list_sub_caste_values")
            .decodeList<SubCasteValueRow>()
    }

    suspend fun renameSubCaste(
        fromGu: String,
        fromEn: String,
        toGu: String,
        toEn: String,
    ): Result<Int> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_from_gu", fromGu)
            put("p_from_en", fromEn)
            put("p_to_gu", toGu.trim())
            put("p_to_en", toEn.trim())
        }
        val elem = clientProvider().postgrest
            .rpc("rename_sub_caste", params)
            .decodeAs<JsonElement>()
        extractRpcIntCount(elem)
    }

    // --- 5. Search Words (Synonyms) ---

    suspend fun listSearchSynonyms(): Result<List<SearchSynonymRow>> = runIoCatching {
        ensureConfigured()
        clientProvider().postgrest
            .rpc("list_search_synonyms")
            .decodeList<SearchSynonymRow>()
    }

    suspend fun addSearchSynonym(termA: String, termB: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_term_a", termA.trim())
            put("p_term_b", termB.trim())
        }
        clientProvider().postgrest.rpc("add_search_synonym", params)
    }.map { }

    suspend fun deleteSearchSynonym(id: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject { putIdValue("p_id", id) }
        clientProvider().postgrest.rpc("delete_search_synonym", params)
    }.map { }

    // --- 6. Global Settings ---

    suspend fun getGlobalSettings(): Result<GlobalSettingsModel> = runIoCatching {
        ensureConfigured()
        val elem = clientProvider().postgrest
            .rpc("get_ajmeri_global_settings")
            .decodeAs<JsonElement>()
        val obj = when (elem) {
            is JsonObject -> elem
            is JsonArray -> elem.firstOrNull() as? JsonObject ?: JsonObject(emptyMap())
            else -> JsonObject(emptyMap())
        }
        GlobalSettingsModel.fromJsonObject(obj)
    }

    suspend fun saveGlobalSettings(settings: GlobalSettingsModel): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_settings", settings.toMergedJsonObject())
        }
        clientProvider().postgrest.rpc("save_ajmeri_global_settings", params)
    }.map { }

    // --- 7. Family Field & Record Visibility ---

    suspend fun listFieldVisibility(familyId: String): Result<List<FamilyFieldVisibilityRow>> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_family_id", familyId)
        }
        clientProvider().postgrest
            .rpc("list_field_visibility", params)
            .decodeList<FamilyFieldVisibilityRow>()
    }

    suspend fun setFieldVisibility(
        familyId: String,
        fieldKey: String,
        visibility: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_family_id", familyId)
            put("p_field_key", fieldKey)
            put("p_visibility", visibility)
        }
        clientProvider().postgrest.rpc("set_field_visibility", params)
    }.map { }

    suspend fun setRecordVisibility(
        familyId: String,
        visibility: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putIdValue("p_family_id", familyId)
            put("p_visibility", visibility)
            put("p_approve_public", true)
        }
        clientProvider().postgrest.rpc("set_record_visibility", params)
    }.map { }

    // --- Helpers ---

    private suspend inline fun <T> runIoCatching(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    private fun JsonObjectBuilder.putIdValue(key: String, rawId: String) {
        val trimmed = rawId.trim()
        val asLong = trimmed.toLongOrNull()
        if (asLong != null) put(key, asLong) else put(key, trimmed)
    }

    private fun JsonObjectBuilder.putNullableIdValue(key: String, rawId: String?) {
        val clean = rawId?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) put(key, JsonNull) else putIdValue(key, clean)
    }

    private fun JsonObjectBuilder.putNullableText(key: String, value: String?) {
        val clean = value?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) put(key, JsonNull) else put(key, clean)
    }

    companion object {
        const val ACCOUNTS_PAGE_SIZE = 50
        private const val EDGE_ACCOUNT_LIFECYCLE = "admin-account-lifecycle"
        private const val EDGE_ADMIN_RESET_PASSWORD = "admin-reset-password"
        private const val RPC_LIST_PASSWORD_RESET_MEMBERS = "list_password_reset_members"
    }
}

internal fun formatSuperAdminError(error: Throwable): String =
    if (error is MappedEdgeFunctionException) {
        error.message ?: "Request failed."
    } else {
        formatCleanSupabaseError(error)
    }
