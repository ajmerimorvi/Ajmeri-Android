package com.example.feature.admin

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

internal val adminPhase10Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

internal inline fun <reified T> decodeLenientList(element: JsonElement): List<T> {
    if (element is JsonNull) return emptyList()
    if (element is JsonArray) {
        return element.mapNotNull { item ->
            runCatching { adminPhase10Json.decodeFromJsonElement<T>(item) }.getOrNull()
        }
    }
    return emptyList()
}

class AdminPersonRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    suspend fun listPersons(
        search: String? = null,
        limit: Int = PERSON_LIST_LIMIT,
    ): Result<List<ManagedPerson>> = runSuspendCatching {
        ensureConfigured()
        val trimmed = search?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            if (trimmed == null) put("p_search", JsonNull) else put("p_search", trimmed)
            put("p_limit", limit)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_PERSONS, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<ManagedPerson>(element)
    }

    suspend fun listFamiliesForPicker(
        search: String? = null,
        limit: Int = FAMILY_PICKER_LIMIT,
    ): Result<List<FamilyPickerItem>> = runSuspendCatching {
        ensureConfigured()
        val trimmed = search?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            if (trimmed == null) put("p_search", JsonNull) else put("p_search", trimmed)
            put("p_limit", limit)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_FAMILIES_FOR_PERSON, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<FamilyPickerItem>(element)
    }

    suspend fun createPerson(data: JsonObject): Result<String> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_data", data)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_CREATE_PERSON, parameters = params)
            .decodeAs<JsonElement>()
        parseCreatedPersonId(element)
            ?: throw IllegalStateException("Person created, but no person ID was returned.")
    }

    suspend fun createPersonFamilyLink(
        personId: String,
        familyRecordId: String,
        isPrimary: Boolean,
        linkType: String = "household",
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val data = buildJsonObject {
            put("person_id", personId)
            put("family_record_id", familyRecordId)
            put("link_type", linkType)
            put("is_primary", isPrimary)
        }
        val params = buildJsonObject {
            put("p_data", data)
        }
        clientProvider().postgrest.rpc(function = RPC_CREATE_PERSON_FAMILY_LINK, parameters = params)
    }

    suspend fun updatePerson(
        personId: String,
        data: JsonObject,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
            put("p_data", data)
        }
        clientProvider().postgrest.rpc(function = RPC_UPDATE_PERSON, parameters = params)
    }

    suspend fun listPersonMobiles(personId: String): Result<List<PersonMobileItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_PERSON_MOBILES, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<PersonMobileItem>(element)
    }

    suspend fun managePersonMobile(
        action: String,
        personId: String,
        mobileId: String?,
        number: String?,
        label: String?,
        visibility: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_action", action)
            put("p_person_id", personId)
            if (mobileId.isNullOrBlank()) put("p_mobile_id", JsonNull) else put("p_mobile_id", mobileId)
            val num = number?.trim()?.takeIf { it.isNotEmpty() }
            if (num == null) put("p_number", JsonNull) else put("p_number", num)
            val lbl = label?.trim()?.takeIf { it.isNotEmpty() }
            if (lbl == null) put("p_label", JsonNull) else put("p_label", lbl)
            val vis = visibility?.trim()?.takeIf { it.isNotEmpty() }
            if (vis == null) put("p_visibility", JsonNull) else put("p_visibility", vis)
        }
        clientProvider().postgrest.rpc(function = RPC_MANAGE_PERSON_MOBILE, parameters = params)
    }

    suspend fun listPersonFieldVisibility(personId: String): Result<List<PersonFieldVisibilityItem>> =
        runSuspendCatching {
            ensureConfigured()
            val params = buildJsonObject {
                put("p_person_id", personId)
            }
            val element = clientProvider().postgrest
                .rpc(function = RPC_LIST_FIELD_VISIBILITY, parameters = params)
                .decodeAs<JsonElement>()
            decodeLenientList<PersonFieldVisibilityItem>(element)
        }

    suspend fun setPersonFieldVisibility(
        personId: String,
        fieldKey: String,
        visibility: String,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
            put("p_field_key", fieldKey)
            put("p_visibility", visibility)
        }
        clientProvider().postgrest.rpc(function = RPC_SET_FIELD_VISIBILITY, parameters = params)
    }

    suspend fun listPersonFamilyLinks(personId: String): Result<List<PersonFamilyLinkItem>> =
        runSuspendCatching {
            ensureConfigured()
            val params = buildJsonObject {
                put("p_person_id", personId)
            }
            val element = clientProvider().postgrest
                .rpc(function = RPC_LIST_PERSON_FAMILY_LINKS, parameters = params)
                .decodeAs<JsonElement>()
            decodeLenientList<PersonFamilyLinkItem>(element)
        }

    suspend fun managePersonFamilyLink(
        action: String,
        linkId: String,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_action", action)
            put("p_link_id", linkId)
            put("p_primary", action == "set_primary")
        }
        clientProvider().postgrest.rpc(function = RPC_MANAGE_PERSON_FAMILY_LINK, parameters = params)
    }

    suspend fun listPersonAccountLinks(personId: String): Result<List<PersonAccountLinkItem>> =
        runSuspendCatching {
            ensureConfigured()
            val params = buildJsonObject {
                put("p_person_id", personId)
            }
            val element = clientProvider().postgrest
                .rpc(function = RPC_LIST_PERSON_ACCOUNT_LINKS, parameters = params)
                .decodeAs<JsonElement>()
            decodeLenientList<PersonAccountLinkItem>(element)
        }

    suspend fun listActiveProfilesForLink(
        search: String? = null,
        limit: Int = PROFILE_PICKER_LIMIT,
    ): Result<List<ActiveProfilePickerItem>> = runSuspendCatching {
        ensureConfigured()
        val trimmed = search?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            if (trimmed == null) put("p_search", JsonNull) else put("p_search", trimmed)
            put("p_limit", limit)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_ACTIVE_PROFILES, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<ActiveProfilePickerItem>(element)
    }

    suspend fun managePersonAccountLink(
        action: String,
        personId: String,
        profileId: String?,
        linkId: String?,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_action", action)
            put("p_person_id", personId)
            val resolvedProfileId = if (action == "create") profileId?.trim()?.takeIf { it.isNotEmpty() } else null
            if (resolvedProfileId == null) put("p_profile_id", JsonNull) else put("p_profile_id", resolvedProfileId)
            val resolvedLinkId = if (action == "create") null else linkId?.trim()?.takeIf { it.isNotEmpty() }
            if (resolvedLinkId == null) put("p_link_id", JsonNull) else put("p_link_id", resolvedLinkId)
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedNote == null) put("p_note", JsonNull) else put("p_note", trimmedNote)
        }
        clientProvider().postgrest.rpc(function = RPC_MANAGE_PERSON_ACCOUNT_LINK, parameters = params)
    }

    suspend fun getPersonDeleteImpact(personId: String): Result<PersonDeleteImpact> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_PERSON_DELETE_IMPACT, parameters = params)
            .decodeAs<JsonElement>()
        parsePersonDeleteImpact(element)
    }

    suspend fun deletePerson(personId: String, reason: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
            put("p_reason", reason.trim())
        }
        clientProvider().postgrest.rpc(function = RPC_DELETE_PERSON, parameters = params)
    }

    suspend fun listDeletedPersons(
        search: String? = null,
        offset: Int = 0,
        limit: Int = DELETED_PERSONS_PAGE_SIZE,
    ): Result<List<DeletedPerson>> = runSuspendCatching {
        ensureConfigured()
        val trimmed = search?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            if (trimmed == null) put("p_search", JsonNull) else put("p_search", trimmed)
            put("p_limit", limit)
            put("p_offset", offset)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_LIST_DELETED_PERSONS, parameters = params)
            .decodeAs<JsonElement>()
        decodeLenientList<DeletedPerson>(element)
    }

    suspend fun restoreDeletedPerson(personId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
        }
        clientProvider().postgrest.rpc(function = RPC_RESTORE_DELETED_PERSON, parameters = params)
    }

    suspend fun permanentlyDeletePerson(
        personId: String,
        confirm: String = "DELETE",
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_person_id", personId)
            put("p_confirm", confirm)
        }
        clientProvider().postgrest.rpc(function = RPC_PERMANENTLY_DELETE_PERSON, parameters = params)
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
        const val PERSON_LIST_LIMIT = 150
        const val FAMILY_PICKER_LIMIT = 200
        const val PROFILE_PICKER_LIMIT = 150
        const val DELETED_PERSONS_PAGE_SIZE = 30

        private const val RPC_LIST_PERSONS = "list_persons_for_management"
        private const val RPC_LIST_FAMILIES_FOR_PERSON = "list_family_records_for_person_management"
        private const val RPC_CREATE_PERSON = "create_person"
        private const val RPC_CREATE_PERSON_FAMILY_LINK = "create_person_family_link"
        private const val RPC_UPDATE_PERSON = "update_person"
        private const val RPC_LIST_PERSON_MOBILES = "list_person_mobile_numbers"
        private const val RPC_MANAGE_PERSON_MOBILE = "manage_person_mobile"
        private const val RPC_LIST_FIELD_VISIBILITY = "list_person_field_visibility"
        private const val RPC_SET_FIELD_VISIBILITY = "set_person_field_visibility"
        private const val RPC_LIST_PERSON_FAMILY_LINKS = "list_person_family_links_for_management"
        private const val RPC_MANAGE_PERSON_FAMILY_LINK = "manage_person_family_link"
        private const val RPC_LIST_PERSON_ACCOUNT_LINKS = "list_person_account_links_for_management"
        private const val RPC_LIST_ACTIVE_PROFILES = "list_active_profiles_for_person_link"
        private const val RPC_MANAGE_PERSON_ACCOUNT_LINK = "manage_person_account_link"
        private const val RPC_PERSON_DELETE_IMPACT = "person_delete_impact"
        private const val RPC_DELETE_PERSON = "delete_person"
        private const val RPC_LIST_DELETED_PERSONS = "list_deleted_persons"
        private const val RPC_RESTORE_DELETED_PERSON = "restore_deleted_person"
        private const val RPC_PERMANENTLY_DELETE_PERSON = "permanently_delete_person"
    }
}
