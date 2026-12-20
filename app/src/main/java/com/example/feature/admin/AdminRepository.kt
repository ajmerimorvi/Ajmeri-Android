package com.example.feature.admin

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import com.example.feature.directory.DirectoryRepository
import com.example.feature.directory.FamilyDetails
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class AdminRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
    private val directoryRepository: DirectoryRepository = DirectoryRepository(clientProvider),
) {

    // 1. Dashboard Summary (no parameters)
    suspend fun getDashboardSummary(): Result<AdminDashboardSummary> = runSuspendCatching {
        ensureConfigured()
        val element = clientProvider().postgrest
            .rpc(function = RPC_DASHBOARD_SUMMARY)
            .decodeAs<JsonElement>()
        parseAdminDashboardSummary(element)
    }

    // 2. Create Family Record
    suspend fun createFamilyRecord(
        data: JsonObject,
        confirmDuplicates: Boolean,
    ): Result<CreateFamilyRpcResult> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_data", data)
            put("p_confirm_duplicates", confirmDuplicates)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_CREATE_FAMILY, parameters = params)
            .decodeAs<JsonElement>()
        parseCreateFamilyResult(element)
    }

    // 2b. Bulk Create Family Records (Super Admin only)
    suspend fun bulkCreateFamilyRecords(
        rows: JsonArray,
        confirmDuplicates: Boolean,
    ): Result<BulkImportResultSummary> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_rows", rows)
            put("p_confirm_duplicates", confirmDuplicates)
        }
        val element = clientProvider().postgrest
            .rpc(function = RPC_BULK_CREATE_FAMILIES, parameters = params)
            .decodeAs<JsonElement>()
        parseBulkCreateResult(element)
    }

    // 3. Get Family Details (delegated for consistent parsing)
    suspend fun getFamilyDetails(familyId: String): Result<FamilyDetails> =
        directoryRepository.getFamilyDetails(familyId)

    // 4. Update Family Record (FULL payload)
    suspend fun updateFamilyRecord(
        familyId: String,
        data: JsonObject,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_family_id", familyId)
            put("p_data", data)
        }
        clientProvider().postgrest.rpc(function = RPC_UPDATE_FAMILY, parameters = params)
    }

    // 5. Archive & Soft Delete
    suspend fun archiveFamilyRecord(familyId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject { put("p_family_id", familyId) }
        clientProvider().postgrest.rpc(function = RPC_ARCHIVE_FAMILY, parameters = params)
    }

    suspend fun softDeleteFamilyRecord(familyId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject { put("p_family_id", familyId) }
        clientProvider().postgrest.rpc(function = RPC_SOFT_DELETE_FAMILY, parameters = params)
    }

    // 6. Archive & Recycle Bin Lists + Restore / Permanent Delete
    suspend fun listArchivedFamilies(
        offset: Int,
        limit: Int = PAGE_SIZE,
    ): Result<List<ArchivedFamilyItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_limit", limit)
            put("p_offset", offset)
        }
        clientProvider().postgrest
            .rpc(function = RPC_LIST_ARCHIVED, parameters = params)
            .decodeList<ArchivedFamilyItem>()
    }

    suspend fun restoreFamilyRecord(familyId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject { put("p_family_id", familyId) }
        clientProvider().postgrest.rpc(function = RPC_RESTORE_FAMILY, parameters = params)
    }

    suspend fun listRecycleBin(
        offset: Int,
        limit: Int = PAGE_SIZE,
    ): Result<List<RecycleBinFamilyItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_limit", limit)
            put("p_offset", offset)
        }
        clientProvider().postgrest
            .rpc(function = RPC_LIST_RECYCLE_BIN, parameters = params)
            .decodeList<RecycleBinFamilyItem>()
    }

    suspend fun restoreFromRecycleBin(familyRecordId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject { put("p_family_id", familyRecordId) }
        clientProvider().postgrest.rpc(function = RPC_RESTORE_RECYCLE_BIN, parameters = params)
    }

    suspend fun permanentlyDeleteFamilyRecord(
        familyRecordId: String,
        confirm: String = "DELETE",
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_family_id", familyRecordId)
            put("p_confirm", confirm)
        }
        clientProvider().postgrest.rpc(function = RPC_PERMANENTLY_DELETE, parameters = params)
    }

    // 7. Member Suggest Correction
    suspend fun submitFamilyCorrection(
        familyId: String,
        requestedChanges: JsonObject,
        memberNote: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val cleanNote = memberNote?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_family_id", familyId)
            put("p_requested_changes", requestedChanges)
            if (cleanNote == null) put("p_member_note", JsonNull) else put("p_member_note", cleanNote)
        }
        clientProvider().postgrest.rpc(function = RPC_SUBMIT_CORRECTION, parameters = params)
    }

    // 8. Corrections Inbox & Review / Decide
    suspend fun listCorrectionRequests(
        status: String?,
        offset: Int,
        limit: Int = PAGE_SIZE,
    ): Result<List<CorrectionRequestItem>> = runSuspendCatching {
        ensureConfigured()
        val params = buildJsonObject {
            if (status.isNullOrBlank()) put("p_status", JsonNull) else put("p_status", status)
            put("p_limit", limit)
            put("p_offset", offset)
        }
        clientProvider().postgrest
            .rpc(function = RPC_LIST_CORRECTIONS, parameters = params)
            .decodeList<CorrectionRequestItem>()
    }

    suspend fun reviewFamilyCorrection(
        correctionId: String,
        recommend: Boolean,
        note: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_correction_id", correctionId)
            put("p_recommend", recommend)
            if (cleanNote == null) put("p_note", JsonNull) else put("p_note", cleanNote)
        }
        clientProvider().postgrest.rpc(function = RPC_REVIEW_CORRECTION, parameters = params)
    }

    suspend fun decideFamilyCorrection(
        correctionId: String,
        approve: Boolean,
        decisionNote: String?,
    ): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val cleanNote = decisionNote?.trim()?.takeIf { it.isNotEmpty() }
        val params = buildJsonObject {
            put("p_correction_id", correctionId)
            put("p_approve", approve)
            if (cleanNote == null) {
                put("p_decision_note", JsonNull)
            } else {
                put("p_decision_note", cleanNote)
            }
        }
        clientProvider().postgrest.rpc(function = RPC_DECIDE_CORRECTION, parameters = params)
    }

    private fun parseCreateFamilyResult(element: JsonElement): CreateFamilyRpcResult {
        val obj = when (element) {
            is JsonObject -> element
            is JsonArray -> element.firstOrNull() as? JsonObject
            else -> null
        } ?: throw IllegalStateException("Unexpected response format from create_family_record.")

        val created = (obj["created"] as? JsonPrimitive)?.booleanOrNull ?: false
        val nestedFamily = obj["family"] as? JsonObject
        val familyId = (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: (obj["family_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: (obj["family_record_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: (nestedFamily?.get("id") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val familyCode = (obj["family_code"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: (nestedFamily?.get("family_code") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

        val duplicatesElement = obj["duplicates"] as? JsonArray
        val duplicates = duplicatesElement?.mapNotNull { item ->
            runCatching {
                SupabaseClientProvider.appJson.decodeFromJsonElement<FamilyDuplicateCandidate>(item)
            }.getOrNull()
        }.orEmpty()

        return CreateFamilyRpcResult(
            created = created,
            familyId = familyId,
            familyCode = familyCode,
            duplicates = duplicates,
        )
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
        const val PAGE_SIZE = 50

        private const val RPC_DASHBOARD_SUMMARY = "get_admin_dashboard_summary"
        private const val RPC_CREATE_FAMILY = "create_family_record"
        private const val RPC_BULK_CREATE_FAMILIES = "bulk_create_family_records"
        private const val RPC_UPDATE_FAMILY = "update_family_record"
        private const val RPC_ARCHIVE_FAMILY = "archive_family_record"
        private const val RPC_SOFT_DELETE_FAMILY = "soft_delete_family_record"
        private const val RPC_LIST_ARCHIVED = "list_archived_families"
        private const val RPC_RESTORE_FAMILY = "restore_family_record"
        private const val RPC_LIST_RECYCLE_BIN = "list_recycle_bin"
        private const val RPC_RESTORE_RECYCLE_BIN = "restore_from_recycle_bin"
        private const val RPC_PERMANENTLY_DELETE = "permanently_delete_family_record"
        private const val RPC_SUBMIT_CORRECTION = "submit_family_correction"
        private const val RPC_LIST_CORRECTIONS = "list_correction_requests"
        private const val RPC_REVIEW_CORRECTION = "review_family_correction"
        private const val RPC_DECIDE_CORRECTION = "decide_family_correction"
    }
}
