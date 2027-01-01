package com.example.feature.admin

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.util.Locale

// --- Edge Function Error Parsing ---

data class EdgeFunctionErrorInfo(
    val message: String,
    val code: String? = null,
    val statusCode: Int? = null,
) {
    fun toDisplayString(): String = buildString {
        append(message.ifBlank { "Request failed" })
        when {
            !code.isNullOrBlank() -> append(" [$code]")
            statusCode != null -> append(" (HTTP $statusCode)")
        }
    }
}

class EdgeFunctionDetailException(
    val info: EdgeFunctionErrorInfo,
) : Exception(info.toDisplayString())

private val ERROR_MESSAGE_KEYS = listOf("error", "message", "detail", "msg", "error_description")
private val ERROR_CODE_KEYS = listOf("code", "error_code")

fun parseEdgeFunctionError(
    statusCode: Int,
    rawBody: String?,
): EdgeFunctionErrorInfo {
    if (com.example.feature.auth.isOriginNotAllowedError(statusCode, rawBody)) {
        return EdgeFunctionErrorInfo(
            message = SERVER_ORIGIN_CONFIG_ERROR,
            code = "origin_not_allowed",
            statusCode = statusCode,
        )
    }
    val trimmed = rawBody?.trim().orEmpty()
    if (trimmed.isNotEmpty() && trimmed.startsWith("{")) {
        runCatching {
            val element = kotlinx.serialization.json.Json.parseToJsonElement(trimmed)
            val obj = element as? JsonObject
            if (obj != null) {
                val msg = ERROR_MESSAGE_KEYS.firstNotNullOfOrNull { key ->
                    val v = obj[key]
                    when (v) {
                        is JsonPrimitive -> v.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                        is JsonObject -> ERROR_MESSAGE_KEYS.firstNotNullOfOrNull { inner ->
                            (v[inner] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                        }
                        else -> null
                    }
                }
                val code = ERROR_CODE_KEYS.firstNotNullOfOrNull { key ->
                    (obj[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (msg != null || code != null) {
                    return EdgeFunctionErrorInfo(
                        message = msg ?: "Request failed (HTTP $statusCode).",
                        code = code,
                        statusCode = statusCode,
                    )
                }
            }
        }
    }
    val fallback = if (trimmed.isNotEmpty() && trimmed.length <= 240 && !trimmed.startsWith("<")) {
        trimmed
    } else {
        "Request failed (HTTP $statusCode)."
    }
    return EdgeFunctionErrorInfo(message = fallback, code = null, statusCode = statusCode)
}

fun formatAccountLifecycleError(error: Throwable): String = when (error) {
    is EdgeFunctionDetailException -> error.info.toDisplayString()
    else -> formatSuperAdminError(error)
}

fun localizeAdminEdgeError(
    message: String,
    strings: com.example.core.i18n.AppStrings,
): String = if (message.contains(SERVER_ORIGIN_CONFIG_ERROR) ||
    message.contains("origin_not_allowed", ignoreCase = true)
) {
    strings.errorLoginOriginNotAllowed
} else {
    message
}

// --- admin-account-lifecycle Models ---

enum class AccountLifecycleAction(val rpcValue: String) {
    LIST("list"),
    ARCHIVE("archive"),
    RESTORE("restore"),
    PURGE("purge"),
}

enum class AccountArchiveKind {
    MEMBER_ACCOUNT,
    SUB_ADMIN_ROLE,
    ;

    val isSubAdminRole: Boolean get() = this == SUB_ADMIN_ROLE
}

data class ArchivedAccountItem(
    val archiveId: String? = null,
    val profileId: String? = null,
    val displayName: String? = null,
    val loginIdentifier: String? = null,
    val memberCode: String? = null,
    val rawKind: String? = null,
    val kind: AccountArchiveKind = AccountArchiveKind.MEMBER_ACCOUNT,
    val archivedAt: String? = null,
    val savedAssignmentsCount: Int? = null,
    val isArchived: Boolean = true,
) {
    val effectiveTitle: String
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: loginIdentifier?.trim()?.takeIf { it.isNotEmpty() }
            ?: memberCode?.trim()?.takeIf { it.isNotEmpty() }
            ?: "—"

    val effectiveSubtitle: String?
        get() = listOfNotNull(
            loginIdentifier?.trim()?.takeIf { it.isNotEmpty() && it != effectiveTitle },
            memberCode?.trim()?.takeIf { it.isNotEmpty() }?.let { "ID: $it" },
        ).takeIf { it.isNotEmpty() }?.joinToString(" • ")

    val canRestoreOrPurge: Boolean
        get() = isArchived && !archiveId.isNullOrBlank()
}

fun buildAccountLifecycleBody(
    action: AccountLifecycleAction,
    profileId: String? = null,
    archiveId: String? = null,
): JsonObject = buildJsonObject {
    put("action", action.rpcValue)
    when (action) {
        AccountLifecycleAction.LIST -> Unit
        AccountLifecycleAction.ARCHIVE -> {
            profileId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("profile_id", it) }
        }
        AccountLifecycleAction.RESTORE,
        AccountLifecycleAction.PURGE,
        -> {
            archiveId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("archive_id", it) }
        }
    }
}

private fun JsonObject.firstNonBlankString(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key]
        if (elem is JsonPrimitive && elem !is JsonNull) {
            elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }

private fun JsonObject.firstIntOrNull(vararg keys: String): Int? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key]
        when (elem) {
            is JsonPrimitive -> elem.intOrNull ?: elem.contentOrNull?.trim()?.toIntOrNull()
            is JsonArray -> elem.size
            else -> null
        }
    }

fun inferArchiveKind(rawRoleOrType: String?): AccountArchiveKind {
    val norm = rawRoleOrType?.trim()?.lowercase(Locale.US).orEmpty()
    return if (norm.contains("sub_admin") || norm.contains("sub-admin") || norm.contains("subadmin")) {
        AccountArchiveKind.SUB_ADMIN_ROLE
    } else {
        AccountArchiveKind.MEMBER_ACCOUNT
    }
}

fun parseArchivedAccountList(element: JsonElement): List<ArchivedAccountItem> {
    val array: JsonArray = when (element) {
        is JsonArray -> element
        is JsonObject -> {
            listOf("items", "archives", "accounts", "records", "data")
                .firstNotNullOfOrNull { key -> element[key] as? JsonArray }
                ?: JsonArray(emptyList())
        }
        else -> JsonArray(emptyList())
    }

    return array.mapNotNull { item ->
        val obj = item as? JsonObject ?: return@mapNotNull null
        val archiveId = obj.firstNonBlankString("archive_id", "id")
        val profileId = obj.firstNonBlankString("profile_id", "user_id")
        val displayName = obj.firstNonBlankString("display_name", "full_name", "name")
        val loginId = obj.firstNonBlankString("login_identifier", "email", "username")
        val memberCode = obj.firstNonBlankString("member_code", "person_code")
        val rawKind = obj.firstNonBlankString(
            "archive_type",
            "kind",
            "target_role",
            "original_role",
            "previous_role",
            "role",
            "account_role",
        )
        val archivedAt = obj.firstNonBlankString("archived_at", "removed_at", "deleted_at", "created_at")
        val status = obj.firstNonBlankString("status")?.lowercase(Locale.US)
        val explicitArchived = (obj["is_archived"] as? JsonPrimitive)?.booleanOrNull
        val isArchived = explicitArchived ?: (status != "active")
        val savedAssignments = obj.firstIntOrNull(
            "saved_assignments_count",
            "assignments_count",
            "saved_assignments",
            "assignments",
        )

        ArchivedAccountItem(
            archiveId = archiveId,
            profileId = profileId,
            displayName = displayName,
            loginIdentifier = loginId,
            memberCode = memberCode,
            rawKind = rawKind,
            kind = inferArchiveKind(rawKind),
            archivedAt = archivedAt,
            savedAssignmentsCount = savedAssignments,
            isArchived = isArchived,
        )
    }
}

// --- Sub-Admin Password Reset Models ---

data class PasswordResetMemberRow(
    val profileId: String,
    val displayName: String? = null,
    val loginIdentifier: String? = null,
    val memberCode: String? = null,
    val villageCity: String? = null,
    val area: String? = null,
    val isActive: Boolean = true,
) {
    val effectiveName: String
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: loginIdentifier?.trim()?.takeIf { it.isNotEmpty() }
            ?: memberCode?.trim()?.takeIf { it.isNotEmpty() }
            ?: profileId

    val effectiveMeta: String?
        get() = listOfNotNull(
            loginIdentifier?.trim()?.takeIf { it.isNotEmpty() && it != effectiveName },
            memberCode?.trim()?.takeIf { it.isNotEmpty() }?.let { "ID: $it" },
            listOfNotNull(
                area?.trim()?.takeIf { it.isNotEmpty() },
                villageCity?.trim()?.takeIf { it.isNotEmpty() },
            ).takeIf { it.isNotEmpty() }?.joinToString(", "),
        ).takeIf { it.isNotEmpty() }?.joinToString(" • ")

    fun matchesQuery(query: String): Boolean {
        val needle = query.trim().lowercase(Locale.US)
        if (needle.isEmpty()) return true
        return listOfNotNull(displayName, loginIdentifier, memberCode, villageCity, area)
            .any { it.lowercase(Locale.US).contains(needle) }
    }
}

fun parsePasswordResetMembers(element: JsonElement): List<PasswordResetMemberRow> {
    val array: JsonArray = when (element) {
        is JsonArray -> element
        is JsonObject -> {
            listOf("members", "items", "profiles", "data")
                .firstNotNullOfOrNull { key -> element[key] as? JsonArray }
                ?: JsonArray(emptyList())
        }
        else -> JsonArray(emptyList())
    }

    return array.mapNotNull { item ->
        val obj = item as? JsonObject ?: return@mapNotNull null
        val id = obj.firstNonBlankString("profile_id", "id", "user_id") ?: return@mapNotNull null
        val isActive = (obj["is_active"] as? JsonPrimitive)?.booleanOrNull ?: true
        PasswordResetMemberRow(
            profileId = id,
            displayName = obj.firstNonBlankString("display_name", "full_name", "name"),
            loginIdentifier = obj.firstNonBlankString("login_identifier", "email", "username"),
            memberCode = obj.firstNonBlankString("member_code", "person_code"),
            villageCity = obj.firstNonBlankString("village_city", "village_city_gu", "village_city_en", "village"),
            area = obj.firstNonBlankString("area", "area_gu", "area_en"),
            isActive = isActive,
        )
    }
}

const val SUB_ADMIN_MIN_PASSWORD_LENGTH = 10

/**
 * Builds the JSON body for Edge Function `admin-reset-password`.
 * - Manual mode sends `{ profile_id, password }`.
 * - Server-generated mode sends `{ profile_id, generate: true }`.
 */
fun buildAdminResetPasswordBody(
    profileId: String,
    manualPassword: String? = null,
    generateByServer: Boolean = false,
): JsonObject = buildJsonObject {
    put("profile_id", profileId.trim())
    if (generateByServer) {
        put("generate", true)
    } else if (!manualPassword.isNullOrEmpty()) {
        put("password", manualPassword)
    }
}

private val GENERATED_PASSWORD_KEYS = listOf(
    "password",
    "generated_password",
    "temporary_password",
    "temp_password",
    "new_password",
)

fun parseGeneratedPasswordResponse(rawBody: String?): String? {
    val trimmed = rawBody?.trim().orEmpty()
    if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
    return runCatching {
        val obj = kotlinx.serialization.json.Json.parseToJsonElement(trimmed) as? JsonObject
            ?: return@runCatching null
        obj.firstNonBlankString(*GENERATED_PASSWORD_KEYS.toTypedArray())
    }.getOrNull()
}
