package com.example.feature.admin

import com.example.core.i18n.AppStrings
import com.example.feature.more.FlexibleNullableIdSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.util.Locale

// --- 1. Accounts ---

@Serializable
data class ManagedProfileRow(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("login_identifier")
    val loginIdentifier: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
    @SerialName("role")
    val role: String? = null,
    @SerialName("is_active")
    val isActive: Boolean? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val normalizedRole: String
        get() = role?.trim()?.lowercase(Locale.US).orEmpty()

    val isSuperAdmin: Boolean
        get() = normalizedRole == "super_admin"

    val effectiveIsActive: Boolean
        get() = isActive != false
}

@Serializable
data class ProvisionAccountResponse(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("login_identifier")
    val loginIdentifier: String? = null,
    @SerialName("email")
    val email: String? = null,
    @SerialName("role")
    val role: String? = null,
)

enum class AccountRoleFilter(val rpcValue: String?) {
    ALL(null),
    MEMBER("member"),
    SUB_ADMIN("sub_admin"),
    SUPER_ADMIN("super_admin"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.saFilterAll
        MEMBER -> strings.roleMember
        SUB_ADMIN -> strings.roleSubAdmin
        SUPER_ADMIN -> strings.roleSuperAdmin
    }
}

private val MEMBER_CODE_REGEX = Regex("^[A-Za-z0-9+_-]{5,32}$")
private val SIMPLE_EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

fun isValidAccountDisplayName(value: String): Boolean {
    val len = value.trim().length
    return len in 2..120
}

fun isValidAccountPassword(value: String): Boolean = value.length in 10..128

fun isValidOptionalMemberCode(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.isEmpty() || MEMBER_CODE_REGEX.matches(trimmed)
}

fun isValidSubAdminEmail(value: String): Boolean = SIMPLE_EMAIL_REGEX.matches(value.trim())

/**
 * Builds the JSON body for Edge Function `admin-provision-account`, leaving out empty fields.
 */
fun buildProvisionAccountBody(
    displayName: String,
    role: String,
    password: String,
    loginIdentifier: String,
    email: String,
    memberCode: String,
): JsonObject = buildJsonObject {
    put("display_name", displayName.trim())
    put("role", role.trim().lowercase(Locale.US))
    put("password", password)
    loginIdentifier.trim().takeIf { it.isNotEmpty() }?.let { put("login_identifier", it) }
    email.trim().takeIf { it.isNotEmpty() }?.let { put("email", it) }
    memberCode.trim().takeIf { it.isNotEmpty() }?.let { put("member_code", it) }
}

const val SERVER_ORIGIN_CONFIG_ERROR =
    "Server configuration problem. Please contact the system admin."

fun mapProvisionAccountHttpError(statusCode: Int, rawBody: String? = null): String? = when {
    com.example.feature.auth.isOriginNotAllowedError(statusCode, rawBody) -> SERVER_ORIGIN_CONFIG_ERROR
    statusCode == 409 -> "An account with this login ID or email already exists."
    statusCode == 403 -> "Super Admin access required."
    statusCode == 401 -> "Session expired. Sign in again."
    statusCode == 400 -> "Invalid details. Check the email / login ID and password."
    else -> null
}

fun mapResetPasswordHttpError(statusCode: Int, rawBody: String? = null): String? = when {
    com.example.feature.auth.isOriginNotAllowedError(statusCode, rawBody) -> SERVER_ORIGIN_CONFIG_ERROR
    statusCode == 403 -> "Super Admin access required."
    statusCode == 404 -> "Account not found."
    statusCode == 400 -> "Invalid password or target account."
    else -> null
}

// --- 2. Sub-admin Assignments ---

@Serializable
data class SubAdminAssignmentRow(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("sub_admin_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val subAdminId: String? = null,
    @SerialName("sub_admin_name")
    val subAdminName: String? = null,
    @SerialName("family_record_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val familyRecordId: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("village_city_key")
    val villageCityKey: String? = null,
    @SerialName("area_key")
    val areaKey: String? = null,
    @SerialName("permissions")
    val permissions: Map<String, Boolean>? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    fun enabledPermissionKeys(): List<String> =
        permissions.orEmpty().entries.filter { it.value }.map { it.key }
}

data class SubAdminPermissionSet(
    val view: Boolean = true,
    val edit: Boolean = false,
    val uploadPhoto: Boolean = false,
    val manageMobile: Boolean = false,
    val reviewCorrections: Boolean = true,
    val restore: Boolean = false,
) {
    fun toJsonObject(): JsonObject = buildJsonObject {
        put("view", view)
        put("edit", edit)
        put("upload_photo", uploadPhoto)
        put("manage_mobile", manageMobile)
        put("review_corrections", reviewCorrections)
        put("restore", restore)
    }
}

fun subAdminPermissionLabel(key: String, strings: AppStrings): String = when (key.trim().lowercase(Locale.US)) {
    "view" -> strings.saPermView
    "edit" -> strings.saPermEdit
    "upload_photo" -> strings.saPermUploadPhoto
    "manage_mobile" -> strings.saPermManageMobile
    "review_corrections" -> strings.saPermReviewCorrections
    "restore" -> strings.saPermRestore
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
}

// --- 3. Privacy Rules ---

@Serializable
data class PrivacyRuleRow(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("enabled")
    val enabled: Boolean? = null,
    @SerialName("gender")
    val gender: String? = null,
    @SerialName("village")
    val village: String? = null,
    @SerialName("fields")
    val fields: List<String>? = null,
    @SerialName("visibility")
    val visibility: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("matched_people")
    val matchedPeople: Int? = null,
) {
    val isEnabled: Boolean get() = enabled != false
}

@Serializable
data class PrivacyVillageRow(
    @SerialName("village")
    val village: String? = null,
)

@Serializable
data class PrivacyPreviewResult(
    @SerialName("people")
    val people: Int? = null,
    @SerialName("families")
    val families: Int? = null,
)

@Serializable
data class SavePrivacyRuleResult(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("applied_people")
    val appliedPeople: Int? = null,
)

val PRIVACY_GENDER_OPTIONS: List<String?> = listOf(null, "male", "female", "other", "unknown")
val PRIVACY_FIELD_OPTIONS: List<String> = listOf(
    "mobile",
    "photo",
    "name",
    "gender",
    "date_of_birth",
    "date_of_death",
    "biography",
)
val VISIBILITY_OPTIONS: List<String> = listOf("public", "members", "private")

fun privacyFieldLabel(field: String, strings: AppStrings): String = when (field.trim().lowercase(Locale.US)) {
    "mobile" -> strings.saFieldMobile
    "photo" -> strings.saFieldPhoto
    "name" -> strings.saFieldName
    "gender" -> strings.saFieldGender
    "date_of_birth" -> strings.saFieldDob
    "date_of_death" -> strings.saFieldDod
    "biography" -> strings.saFieldBiography
    else -> field.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
}

fun visibilityLevelLabel(level: String?, strings: AppStrings): String =
    when (level?.trim()?.lowercase(Locale.US)) {
        "public" -> strings.saVisibilityPublic
        "members" -> strings.saVisibilityMembers
        "private" -> strings.saVisibilityPrivate
        else -> level?.trim()?.replaceFirstChar { it.uppercaseChar() } ?: strings.saVisibilityMembers
    }

// --- 4. Sub-caste Names ---

@Serializable
data class SubCasteValueRow(
    @SerialName("sub_caste_gu")
    val subCasteGu: String? = null,
    @SerialName("sub_caste_en")
    val subCasteEn: String? = null,
    @SerialName("families")
    val families: Int? = null,
)

// --- 5. Search Words (Synonyms) ---

@Serializable
data class SearchSynonymRow(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("term_a")
    val termA: String? = null,
    @SerialName("term_b")
    val termB: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

// --- 6. Global Settings ---

val GLOBAL_SETTINGS_FIELD_KEYS: List<String> = listOf(
    "head_name",
    "father_name",
    "sub_caste",
    "village_city",
    "area",
    "address",
    "home_map_url",
    "photo",
    "mobile",
    "occupation",
    "person_profile",
)

fun globalSettingsFieldLabel(key: String, strings: AppStrings): String = when (key) {
    "head_name" -> strings.saFieldHeadName
    "father_name" -> strings.saFieldFatherName
    "sub_caste" -> strings.saFieldSubCaste
    "village_city" -> strings.saFieldVillageCity
    "area" -> strings.saFieldArea
    "address" -> strings.saFieldAddress
    "home_map_url" -> strings.saFieldHomeMapUrl
    "photo" -> strings.saFieldPhoto
    "mobile" -> strings.saFieldMobileNumbers
    "occupation" -> strings.saFieldOccupation
    "person_profile" -> strings.saFieldPersonProfile
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
}

data class GlobalSettingsModel(
    val rawObject: JsonObject = JsonObject(emptyMap()),
    val fieldVisibility: Map<String, String> = GLOBAL_SETTINGS_FIELD_KEYS.associateWith { "public" },
    val memberRelationshipProposals: Boolean = true,
) {
    /**
     * Merges updated `field_visibility` and `member_relationship_proposals` back into [rawObject]
     * while preserving every other existing key unchanged.
     */
    fun toMergedJsonObject(): JsonObject {
        val mergedFields = buildJsonObject {
            val existingFields = rawObject["field_visibility"] as? JsonObject
            existingFields?.forEach { (k, v) -> put(k, v) }
            fieldVisibility.forEach { (k, v) -> put(k, v) }
        }
        return buildJsonObject {
            rawObject.forEach { (k, v) ->
                if (k != "field_visibility" && k != "member_relationship_proposals") {
                    put(k, v)
                }
            }
            put("field_visibility", mergedFields)
            put("member_relationship_proposals", memberRelationshipProposals)
        }
    }

    companion object {
        fun fromJsonObject(obj: JsonObject): GlobalSettingsModel {
            val rawFields = obj["field_visibility"] as? JsonObject
            val mappedFields = GLOBAL_SETTINGS_FIELD_KEYS.associateWith { key ->
                val rawVal = (rawFields?.get(key) as? JsonPrimitive)?.content?.trim()?.lowercase(Locale.US)
                if (rawVal == "members") "members" else "public"
            }
            val proposals = (obj["member_relationship_proposals"] as? JsonPrimitive)?.booleanOrNull ?: true
            return GlobalSettingsModel(
                rawObject = obj,
                fieldVisibility = mappedFields,
                memberRelationshipProposals = proposals,
            )
        }
    }
}

// --- 7. Family Field Visibility ---

@Serializable
data class FamilyFieldVisibilityRow(
    @SerialName("field_key")
    val fieldKey: String? = null,
    @SerialName("visibility")
    val visibility: String? = null,
)

val FAMILY_VISIBILITY_FIELD_KEYS: List<String> = listOf(
    "head_name",
    "father_name",
    "sub_caste",
    "village_city",
    "area",
    "address",
    "home_map_url",
    "photo",
    "mobile_numbers",
    "occupations",
)

fun familyVisibilityFieldLabel(key: String, strings: AppStrings): String = when (key) {
    "head_name" -> strings.saFieldHeadName
    "father_name" -> strings.saFieldFatherName
    "sub_caste" -> strings.saFieldSubCaste
    "village_city" -> strings.saFieldVillageCity
    "area" -> strings.saFieldArea
    "address" -> strings.saFieldAddress
    "home_map_url" -> strings.saFieldHomeMapUrl
    "photo" -> strings.saFieldPhoto
    "mobile_numbers" -> strings.saFieldMobileNumbers
    "occupations" -> strings.saFieldOccupations
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
}

// --- Shared RPC integer extractor ---

fun extractRpcIntCount(element: JsonElement?): Int {
    if (element == null || element is JsonNull) return 0
    return when (element) {
        is JsonPrimitive -> element.intOrNull ?: element.content.trim().toIntOrNull() ?: 0
        is JsonObject -> {
            val keys = listOf("applied_people", "updated_families", "updated", "count", "result")
            keys.firstNotNullOfOrNull { k ->
                (element[k] as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toIntOrNull() }
            } ?: element.values.firstNotNullOfOrNull { v ->
                (v as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toIntOrNull() }
            } ?: 0
        }
        is JsonArray -> element.firstOrNull()?.let { extractRpcIntCount(it) } ?: 0
    }
}
