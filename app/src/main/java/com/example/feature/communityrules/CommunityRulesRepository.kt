package com.example.feature.communityrules

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.admin.ManagedProfileRow
import com.example.feature.admin.SuperAdminRepository
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Direct-table repository matching PWA `rulesService.ts` and migration 0088.
 * Memory-only: NEVER writes rulebook data to disk or offline caches so members-only
 * content cannot persist on a shared phone.
 */
class CommunityRulesRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
    private val superAdminRepository: SuperAdminRepository = SuperAdminRepository(clientProvider),
) {
    fun currentUserId(): String? = runCatching {
        clientProvider().auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun isSignedIn(): Boolean = currentUserId() != null

    // --- Settings ---

    suspend fun getSettings(): Result<CommunityRuleSettings> = runIoCatching {
        ensureConfigured()
        val row = clientProvider()
            .from(TABLE_RULE_SETTINGS)
            .select {
                filter { eq("id", 1) }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()
        parseCommunityRuleSettings(row)
    }

    suspend fun updateVisibility(visibility: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val normalized = if (visibility.trim().equals(RULE_VISIBILITY_MEMBERS, ignoreCase = true)) {
            RULE_VISIBILITY_MEMBERS
        } else {
            RULE_VISIBILITY_EVERYONE
        }
        val payload = buildJsonObject {
            put("visibility", normalized)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_RULE_SETTINGS)
            .update(payload) {
                filter { eq("id", 1) }
            }
    }.map { }

    // --- Sections ---

    suspend fun listPublishedSections(): Result<List<CommunityRuleSection>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_SECTIONS)
            .select {
                filter { eq("status", RULE_STATUS_PUBLISHED) }
                order(column = "sort_order", order = Order.ASCENDING)
                order(column = "created_at", order = Order.ASCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleSection)
    }

    suspend fun listAllSections(): Result<List<CommunityRuleSection>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_SECTIONS)
            .select {
                order(column = "sort_order", order = Order.ASCENDING)
                order(column = "created_at", order = Order.ASCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleSection)
    }

    suspend fun createSection(
        titleGu: String,
        titleEn: String,
        sortOrder: Int,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("title_gu", titleGu.trim())
            put("title_en", titleEn.trim())
            put("sort_order", sortOrder)
            put("status", RULE_STATUS_PUBLISHED)
            put("created_by", uid)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_RULE_SECTIONS)
            .insert(payload)
    }.map { }

    suspend fun updateSection(
        id: String,
        titleGu: String,
        titleEn: String,
        sortOrder: Int,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("title_gu", titleGu.trim())
            put("title_en", titleEn.trim())
            put("sort_order", sortOrder)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_RULE_SECTIONS)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    suspend fun setSectionStatus(id: String, status: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("status", status)
        }
        clientProvider()
            .from(TABLE_RULE_SECTIONS)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    // --- Clauses ---

    suspend fun listPublishedClauses(sectionIds: List<String>): Result<List<CommunityRuleClause>> = runIoCatching {
        val cleanIds = sectionIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return@runIoCatching emptyList()
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_CLAUSES)
            .select {
                filter {
                    isIn("section_id", cleanIds)
                    eq("status", RULE_STATUS_PUBLISHED)
                }
                order(column = "sort_order", order = Order.ASCENDING)
                order(column = "created_at", order = Order.ASCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleClause)
    }

    suspend fun listClausesForSection(sectionId: String): Result<List<CommunityRuleClause>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_CLAUSES)
            .select {
                filter { eq("section_id", sectionId.trim()) }
                order(column = "sort_order", order = Order.ASCENDING)
                order(column = "created_at", order = Order.ASCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleClause)
    }

    suspend fun createClause(
        sectionId: String,
        titleGu: String,
        titleEn: String,
        contentGu: String,
        contentEn: String,
        sortOrder: Int,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("section_id", sectionId.trim())
            put("title_gu", titleGu.trim())
            put("title_en", titleEn.trim())
            put("content_gu", contentGu.trim())
            put("content_en", contentEn.trim())
            put("sort_order", sortOrder)
            put("status", RULE_STATUS_PUBLISHED)
            put("created_by", uid)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_RULE_CLAUSES)
            .insert(payload)
    }.map { }

    suspend fun updateClause(
        id: String,
        titleGu: String,
        titleEn: String,
        contentGu: String,
        contentEn: String,
        sortOrder: Int,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("title_gu", titleGu.trim())
            put("title_en", titleEn.trim())
            put("content_gu", contentGu.trim())
            put("content_en", contentEn.trim())
            put("sort_order", sortOrder)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_RULE_CLAUSES)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    suspend fun setClauseStatus(id: String, status: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("status", status)
        }
        clientProvider()
            .from(TABLE_RULE_CLAUSES)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    // --- Sub-Admin Permissions ---

    /**
     * Fetches the current signed-in Sub-Admin's row in `community_rule_permissions`.
     * Treats missing row or any error as "no access" (returns empty permissions).
     */
    suspend fun getMyPermissions(): CommunityRulePermissions {
        val uid = currentUserId() ?: return CommunityRulePermissions()
        return getPermissionsForSubAdmin(uid).getOrNull()?.permissions ?: CommunityRulePermissions()
    }

    suspend fun getPermissionsForSubAdmin(subAdminId: String): Result<CommunityRulePermissionRecord?> = runIoCatching {
        ensureConfigured()
        val row = clientProvider()
            .from(TABLE_RULE_PERMISSIONS)
            .select(Columns.raw("permissions")) {
                filter { eq("sub_admin_id", subAdminId.trim()) }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()
        row?.let {
            val permsObj = it["permissions"] as? JsonObject
            CommunityRulePermissionRecord(
                subAdminId = subAdminId.trim(),
                permissions = CommunityRulePermissions.fromJsonObject(permsObj),
            )
        }
    }

    suspend fun listActiveSubAdmins(): Result<List<ManagedProfileRow>> =
        superAdminRepository.listProfiles(role = "sub_admin", limit = 100, offset = 0)
            .map { rows -> rows.filter { it.isActive == true && !it.id.isNullOrBlank() } }

    suspend fun savePermissions(
        subAdminId: String,
        permissions: CommunityRulePermissions,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("sub_admin_id", subAdminId.trim())
            put("permissions", permissions.toJsonObject())
            put("scope", "all")
            put("granted_by", uid)
            put("updated_at", currentUtcIsoTimestamp())
        }
        clientProvider()
            .from(TABLE_RULE_PERMISSIONS)
            .upsert(payload) {
                onConflict = "sub_admin_id"
            }
    }.map { }

    suspend fun revokePermissions(subAdminId: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_PERMISSIONS)
            .delete {
                filter { eq("sub_admin_id", subAdminId.trim()) }
            }
    }.map { }

    // --- History (Revisions & Audit Logs) ---

    suspend fun listRevisions(limitCount: Long = 100): Result<List<CommunityRuleRevision>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_REVISIONS)
            .select {
                order(column = "changed_at", order = Order.DESCENDING)
                limit(limitCount)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleRevision)
    }

    suspend fun listAuditLogs(limitCount: Long = 100): Result<List<CommunityRuleAuditLog>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_RULE_AUDIT_LOGS)
            .select {
                order(column = "created_at", order = Order.DESCENDING)
                limit(limitCount)
            }
            .decodeList<JsonObject>()
            .map(::parseCommunityRuleAuditLog)
    }

    /**
     * Mirrors PWA `rulesService.ts#restoreRuleRevision` exactly:
     * Reads the revision by bigint `id`, rejects missing/empty `old_data` with the exact message,
     * copies `old_data`, removes `id`, `created_at`, `created_by`, `updated_at`, `sort_order`,
     * sets `updated_by` to current Super Admin and `status = 'published'`, and updates the target row.
     */
    suspend fun restoreRevision(revisionId: Long): Result<Unit> = runIoCatching {
        ensureConfigured()
        val revRow = clientProvider()
            .from(TABLE_RULE_REVISIONS)
            .select {
                filter { eq("id", revisionId) }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()
            ?: throw IllegalStateException("Revision not found.")

        val revision = parseCommunityRuleRevision(revRow)
        val oldData = revision.oldData?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException(NO_PREVIOUS_CONTENT_MESSAGE)
        val uid = requireCurrentUserId()
        val normalizedType = normalizeRuleEntityType(revision.entityType)
            ?: throw IllegalStateException("Unsupported revision entity type.")
        val table = when (normalizedType) {
            RULE_ENTITY_SECTION -> TABLE_RULE_SECTIONS
            RULE_ENTITY_CLAUSE -> TABLE_RULE_CLAUSES
            else -> throw IllegalStateException("Unsupported revision entity type.")
        }
        val payload = buildRestoreRevisionPayload(
            oldData = oldData,
            updatedByUserId = uid,
        )
        clientProvider()
            .from(table)
            .update(payload) {
                filter { eq("id", revision.entityId.trim()) }
            }
    }.map { }

    // --- Helpers ---

    private fun currentUtcIsoTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }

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

    private fun requireCurrentUserId(): String =
        currentUserId() ?: throw IllegalStateException("Please sign in to perform this action.")
}
