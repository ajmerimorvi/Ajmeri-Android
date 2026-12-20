package com.example.feature.communityrules

import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.Locale

const val TABLE_RULE_SETTINGS = "community_rule_settings"
const val TABLE_RULE_SECTIONS = "community_rule_sections"
const val TABLE_RULE_CLAUSES = "community_rule_clauses"
const val TABLE_RULE_PERMISSIONS = "community_rule_permissions"
const val TABLE_RULE_REVISIONS = "community_rule_revisions"
const val TABLE_RULE_AUDIT_LOGS = "community_rule_audit_logs"

const val RULE_VISIBILITY_EVERYONE = "everyone"
const val RULE_VISIBILITY_MEMBERS = "members"

const val RULE_STATUS_PUBLISHED = "published"
const val RULE_STATUS_ARCHIVED = "archived"

const val RULE_ENTITY_SECTION = "section"
const val RULE_ENTITY_CLAUSE = "clause"

const val NO_PREVIOUS_CONTENT_MESSAGE = "This revision has no previous content to restore."

@Serializable
data class CommunityRuleSettings(
    val id: Int = 1,
    val visibility: String = RULE_VISIBILITY_EVERYONE,
    @SerialName("updated_by") val updatedBy: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    val isMembersOnly: Boolean
        get() = visibility.trim().equals(RULE_VISIBILITY_MEMBERS, ignoreCase = true)
}

@Serializable
data class CommunityRuleSection(
    val id: String = "",
    @SerialName("title_gu") val titleGu: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("sort_order") val sortOrder: Int = 10,
    val status: String = RULE_STATUS_PUBLISHED,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
) {
    val isPublished: Boolean
        get() = status.trim().equals(RULE_STATUS_PUBLISHED, ignoreCase = true)

    val isArchived: Boolean
        get() = status.trim().equals(RULE_STATUS_ARCHIVED, ignoreCase = true)

    fun titleFor(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> titleGu.trim()
        AppLanguage.ENGLISH -> titleEn.trim()
    }
}

@Serializable
data class CommunityRuleClause(
    val id: String = "",
    @SerialName("section_id") val sectionId: String = "",
    @SerialName("title_gu") val titleGu: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("content_gu") val contentGu: String = "",
    @SerialName("content_en") val contentEn: String = "",
    @SerialName("sort_order") val sortOrder: Int = 10,
    val status: String = RULE_STATUS_PUBLISHED,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
) {
    val isPublished: Boolean
        get() = status.trim().equals(RULE_STATUS_PUBLISHED, ignoreCase = true)

    val isArchived: Boolean
        get() = status.trim().equals(RULE_STATUS_ARCHIVED, ignoreCase = true)

    fun titleFor(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> titleGu.trim()
        AppLanguage.ENGLISH -> titleEn.trim()
    }

    fun contentFor(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> contentGu.trim()
        AppLanguage.ENGLISH -> contentEn.trim()
    }

    fun copyTextFor(language: AppLanguage): String =
        "${titleFor(language)}\n${contentFor(language)}".trim()
}

data class CommunityRulePermissions(
    val access: Boolean = false,
    val addSections: Boolean = false,
    val editSections: Boolean = false,
    val deleteSections: Boolean = false,
    val addClauses: Boolean = false,
    val editClauses: Boolean = false,
    val deleteClauses: Boolean = false,
    val reorder: Boolean = false,
    val publish: Boolean = false,
    val viewHistory: Boolean = false,
) {
    val hasAnyNonAccessPermission: Boolean
        get() = addSections || editSections || deleteSections ||
            addClauses || editClauses || deleteClauses ||
            reorder || publish || viewHistory

    fun toJsonObject(): JsonObject = buildJsonObject {
        put("access", access)
        put("add_sections", addSections)
        put("edit_sections", editSections)
        put("delete_sections", deleteSections)
        put("add_clauses", addClauses)
        put("edit_clauses", editClauses)
        put("delete_clauses", deleteClauses)
        put("reorder", reorder)
        put("publish", publish)
        put("view_history", viewHistory)
    }

    companion object {
        fun allGranted(): CommunityRulePermissions = CommunityRulePermissions(
            access = true,
            addSections = true,
            editSections = true,
            deleteSections = true,
            addClauses = true,
            editClauses = true,
            deleteClauses = true,
            reorder = true,
            publish = true,
            viewHistory = true,
        )

        fun fromJsonObject(obj: JsonObject?): CommunityRulePermissions {
            if (obj == null) return CommunityRulePermissions()
            fun flag(key: String): Boolean {
                val prim = obj[key] as? JsonPrimitive ?: return false
                return prim.booleanOrNull ?: when (prim.contentOrNull?.trim()?.lowercase(Locale.US)) {
                    "true", "1", "yes" -> true
                    else -> false
                }
            }
            return CommunityRulePermissions(
                access = flag("access"),
                addSections = flag("add_sections"),
                editSections = flag("edit_sections"),
                deleteSections = flag("delete_sections"),
                addClauses = flag("add_clauses"),
                editClauses = flag("edit_clauses"),
                deleteClauses = flag("delete_clauses"),
                reorder = flag("reorder"),
                publish = flag("publish"),
                viewHistory = flag("view_history"),
            )
        }
    }
}

data class CommunityRuleCapabilities(
    val canAccess: Boolean = false,
    val canAddSection: Boolean = false,
    val canEditSection: Boolean = false,
    val canArchiveSection: Boolean = false,
    val canAddClause: Boolean = false,
    val canEditClause: Boolean = false,
    val canArchiveClause: Boolean = false,
    val canReorder: Boolean = false,
    val canViewHistory: Boolean = false,
    val canManageSettings: Boolean = false,
    val canManagePermissions: Boolean = false,
    val canRestoreRevision: Boolean = false,
)

/**
 * Pure capability computation matching PWA rulesService.ts & migration 0088.
 * Note: RLS and database triggers enforce every permission server-side;
 * these flags control UX visibility only.
 */
fun computeCommunityRuleCapabilities(
    isSuperAdmin: Boolean,
    permissions: CommunityRulePermissions?,
): CommunityRuleCapabilities {
    if (isSuperAdmin) {
        return CommunityRuleCapabilities(
            canAccess = true,
            canAddSection = true,
            canEditSection = true,
            canArchiveSection = true,
            canAddClause = true,
            canEditClause = true,
            canArchiveClause = true,
            canReorder = true,
            canViewHistory = true,
            canManageSettings = true,
            canManagePermissions = true,
            canRestoreRevision = true,
        )
    }
    val p = permissions ?: return CommunityRuleCapabilities()
    return CommunityRuleCapabilities(
        canAccess = p.access,
        canAddSection = p.addSections && p.publish,
        canEditSection = p.editSections && p.publish,
        canArchiveSection = p.deleteSections && p.publish,
        canAddClause = p.addClauses && p.publish,
        canEditClause = p.editClauses && p.publish,
        canArchiveClause = p.deleteClauses && p.publish,
        canReorder = p.reorder,
        canViewHistory = p.viewHistory,
        canManageSettings = false,
        canManagePermissions = false,
        canRestoreRevision = false,
    )
}

const val RULES_PERMISSION_VALIDATION_ERROR_EN =
    "Access to Rules Management must be enabled when other permissions are granted."

sealed interface PermissionValidationResult {
    data object Valid : PermissionValidationResult
    data object AccessRequiredWithOtherPermissions : PermissionValidationResult
}

fun validateCommunityRulePermissions(
    permissions: CommunityRulePermissions,
): PermissionValidationResult =
    if (!permissions.access && permissions.hasAnyNonAccessPermission) {
        PermissionValidationResult.AccessRequiredWithOtherPermissions
    } else {
        PermissionValidationResult.Valid
    }

data class CommunityRulePermissionRecord(
    val subAdminId: String = "",
    val permissions: CommunityRulePermissions = CommunityRulePermissions(),
    val scope: String = "all",
    val grantedBy: String? = null,
    val updatedAt: String? = null,
)

data class CommunityRuleRevision(
    val id: Long = 0L,
    val entityType: String = "",
    val entityId: String = "",
    val action: String = "",
    val oldData: JsonObject? = null,
    val newData: JsonObject? = null,
    val changedBy: String? = null,
    val changedAt: String? = null,
) {
    val canBeRestored: Boolean
        get() = id > 0L && oldData != null && oldData.isNotEmpty() && entityId.isNotBlank() &&
            normalizeRuleEntityType(entityType) != null
}

data class CommunityRuleAuditLog(
    val id: Long = 0L,
    val action: String = "",
    val entityType: String? = null,
    val entityId: String? = null,
    val details: JsonObject? = null,
    val actorId: String? = null,
    val createdAt: String? = null,
) {
    fun detailsSummary(): String? {
        val obj = details?.takeIf { it.isNotEmpty() } ?: return null
        val entity = listOfNotNull(
            entityType?.takeIf { it.isNotBlank() },
            entityId?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        val keys = obj.keys.joinToString(", ")
        return listOfNotNull(
            entity.takeIf { it.isNotEmpty() },
            keys.takeIf { it.isNotEmpty() },
        ).joinToString(" — ").takeIf { it.isNotEmpty() }
    }
}

data class FilteredRuleSection(
    val section: CommunityRuleSection,
    val clauses: List<CommunityRuleClause>,
    val totalPublishedClauseCount: Int,
)

/**
 * Determines whether the reader screen may fetch/display rules or must show the login notice.
 */
fun shouldGateRulebookForSignIn(
    visibility: String,
    isSignedIn: Boolean,
): Boolean = visibility.trim().equals(RULE_VISIBILITY_MEMBERS, ignoreCase = true) && !isSignedIn

/**
 * Language-scoped reader search matching ONLY the selected display language
 * (section title, clause title, and clause content).
 * When a query is active: only matching clauses are included and sections with no match are hidden.
 * When query is blank: all sections are returned with their published clauses intact.
 */
fun filterRuleSectionsByLanguage(
    sections: List<CommunityRuleSection>,
    clausesBySection: Map<String, List<CommunityRuleClause>>,
    query: String,
    language: AppLanguage,
): List<FilteredRuleSection> {
    val normalizedQuery = query.trim().lowercase(Locale.getDefault())
    val orderedSections = sections.sortedWith(
        compareBy<CommunityRuleSection> { it.sortOrder }
            .thenBy { it.createdAt.orEmpty() },
    )

    return orderedSections.mapNotNull { section ->
        val allClauses = clausesBySection[section.id].orEmpty()
            .sortedWith(compareBy<CommunityRuleClause> { it.sortOrder }.thenBy { it.createdAt.orEmpty() })

        if (normalizedQuery.isEmpty()) {
            FilteredRuleSection(
                section = section,
                clauses = allClauses,
                totalPublishedClauseCount = allClauses.size,
            )
        } else {
            val sectionMatches = section.titleFor(language).lowercase(Locale.getDefault()).contains(normalizedQuery)
            val matchingClauses = if (sectionMatches) {
                allClauses
            } else {
                allClauses.filter { clause ->
                    clause.titleFor(language).lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                        clause.contentFor(language).lowercase(Locale.getDefault()).contains(normalizedQuery)
                }
            }
            if (sectionMatches || matchingClauses.isNotEmpty()) {
                FilteredRuleSection(
                    section = section,
                    clauses = matchingClauses,
                    totalPublishedClauseCount = allClauses.size,
                )
            } else {
                null
            }
        }
    }
}

/**
 * Normalizes revision entity types from `community_rule_revisions` to `section` or `clause`.
 */
fun normalizeRuleEntityType(raw: String): String? = when (raw.trim().lowercase(Locale.US)) {
    "section", "sections", TABLE_RULE_SECTIONS -> RULE_ENTITY_SECTION
    "clause", "clauses", TABLE_RULE_CLAUSES -> RULE_ENTITY_CLAUSE
    else -> null
}

/**
 * Mirrors PWA `rulesService.ts#restoreRuleRevision`:
 * Copies `old_data`, removes `id`, `created_at`, `created_by`, `updated_at`, and `sort_order`,
 * sets `updated_by` to the current Super Admin user ID and `status` to `'published'`.
 */
fun buildRestoreRevisionPayload(
    oldData: JsonObject,
    updatedByUserId: String,
): JsonObject {
    val excludedKeys = setOf("id", "created_at", "created_by", "updated_at", "sort_order")
    return buildJsonObject {
        oldData.forEach { (key, value) ->
            if (key !in excludedKeys) {
                put(key, value)
            }
        }
        put("updated_by", updatedByUserId.trim())
        put("status", RULE_STATUS_PUBLISHED)
    }
}

fun defaultNextSortOrder(existingCount: Int): Int = (existingCount.coerceAtLeast(0) + 1) * 10

// --- Flexible JSON Parsers ---

private fun JsonObject.firstString(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key]
        if (elem is JsonPrimitive && elem !is JsonNull) {
            elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        } else {
            null
        }
    }

private fun JsonObject.firstInt(vararg keys: String): Int? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key] as? JsonPrimitive ?: return@firstNotNullOfOrNull null
        elem.intOrNull ?: elem.contentOrNull?.trim()?.toIntOrNull()
    }

private fun JsonObject.firstLong(vararg keys: String): Long? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key] as? JsonPrimitive ?: return@firstNotNullOfOrNull null
        elem.longOrNull ?: elem.contentOrNull?.trim()?.toLongOrNull()
    }

fun parseCommunityRuleSettings(element: JsonElement?): CommunityRuleSettings {
    val obj = element as? JsonObject ?: return CommunityRuleSettings()
    return CommunityRuleSettings(
        id = obj.firstInt("id") ?: 1,
        visibility = obj.firstString("visibility") ?: RULE_VISIBILITY_EVERYONE,
        updatedBy = obj.firstString("updated_by"),
        updatedAt = obj.firstString("updated_at"),
    )
}

fun parseCommunityRuleSection(obj: JsonObject): CommunityRuleSection = CommunityRuleSection(
    id = obj.firstString("id").orEmpty(),
    titleGu = obj.firstString("title_gu").orEmpty(),
    titleEn = obj.firstString("title_en").orEmpty(),
    sortOrder = obj.firstInt("sort_order") ?: 10,
    status = obj.firstString("status") ?: RULE_STATUS_PUBLISHED,
    createdAt = obj.firstString("created_at"),
    createdBy = obj.firstString("created_by"),
    updatedAt = obj.firstString("updated_at"),
    updatedBy = obj.firstString("updated_by"),
)

fun parseCommunityRuleClause(obj: JsonObject): CommunityRuleClause = CommunityRuleClause(
    id = obj.firstString("id").orEmpty(),
    sectionId = obj.firstString("section_id").orEmpty(),
    titleGu = obj.firstString("title_gu").orEmpty(),
    titleEn = obj.firstString("title_en").orEmpty(),
    contentGu = obj.firstString("content_gu").orEmpty(),
    contentEn = obj.firstString("content_en").orEmpty(),
    sortOrder = obj.firstInt("sort_order") ?: 10,
    status = obj.firstString("status") ?: RULE_STATUS_PUBLISHED,
    createdAt = obj.firstString("created_at"),
    createdBy = obj.firstString("created_by"),
    updatedAt = obj.firstString("updated_at"),
    updatedBy = obj.firstString("updated_by"),
)

fun parseCommunityRulePermissionRecord(obj: JsonObject): CommunityRulePermissionRecord {
    val permsObj = obj["permissions"] as? JsonObject
    return CommunityRulePermissionRecord(
        subAdminId = obj.firstString("sub_admin_id").orEmpty(),
        permissions = CommunityRulePermissions.fromJsonObject(permsObj),
        scope = obj.firstString("scope") ?: "all",
        grantedBy = obj.firstString("granted_by"),
        updatedAt = obj.firstString("updated_at"),
    )
}

fun parseCommunityRuleRevision(obj: JsonObject): CommunityRuleRevision = CommunityRuleRevision(
    id = obj.firstLong("id") ?: 0L,
    entityType = obj.firstString("entity_type").orEmpty(),
    entityId = obj.firstString("entity_id").orEmpty(),
    action = obj.firstString("action").orEmpty(),
    oldData = obj["old_data"] as? JsonObject,
    newData = obj["new_data"] as? JsonObject,
    changedBy = obj.firstString("changed_by"),
    changedAt = obj.firstString("changed_at"),
)

fun parseCommunityRuleAuditLog(obj: JsonObject): CommunityRuleAuditLog = CommunityRuleAuditLog(
    id = obj.firstLong("id") ?: 0L,
    action = obj.firstString("action").orEmpty(),
    entityType = obj.firstString("entity_type"),
    entityId = obj.firstString("entity_id"),
    details = obj["details"] as? JsonObject,
    actorId = obj.firstString("actor_id"),
    createdAt = obj.firstString("created_at"),
)
