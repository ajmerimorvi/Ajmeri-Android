package com.example.feature.admin

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.FamilyDetails
import com.example.feature.directory.localizedOrNull
import com.example.feature.more.FlexibleNullableIdSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.Locale

// --- Dashboard ---

data class AdminDashboardStat(
    val key: String,
    val label: String,
    val formattedValue: String,
    val numericValue: Double,
)

data class AdminDashboardSummary(
    val stats: List<AdminDashboardStat> = emptyList(),
    val pendingCorrectionsBadge: Int = 0,
)

fun formatMetricKeyToReadableTitle(key: String): String =
    key.trim()
        .split('_')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }
        .ifBlank { key }

/**
 * Dynamically extracts every numeric field from the JSON object returned by
 * `get_admin_dashboard_summary` without hardcoding field names, and computes
 * the corrections badge count from `pending_corrections` (falling back to
 * `scoped_pending_corrections` if the first is missing).
 */
fun parseAdminDashboardSummary(element: JsonElement): AdminDashboardSummary {
    val obj = when (element) {
        is JsonObject -> element
        is JsonArray -> element.firstOrNull() as? JsonObject
        else -> null
    } ?: return AdminDashboardSummary()

    val stats = mutableListOf<AdminDashboardStat>()
    var pendingCorrections: Int? = null
    var scopedPendingCorrections: Int? = null

    for ((key, value) in obj) {
        val primitive = value as? JsonPrimitive ?: continue
        if (primitive is JsonNull || primitive.isString) {
            // Also accept numeric string representations only if strictly numeric
            val numStr = primitive.contentOrNull?.trim() ?: continue
            val parsedDouble = numStr.toDoubleOrNull() ?: continue
            if (primitive.isString && !Regex("^-?\\d+(\\.\\d+)?$").matches(numStr)) continue
            val formatted = formatDashboardNumber(parsedDouble, numStr.toLongOrNull())
            stats += AdminDashboardStat(
                key = key,
                label = formatMetricKeyToReadableTitle(key),
                formattedValue = formatted,
                numericValue = parsedDouble,
            )
            if (key == "pending_corrections") pendingCorrections = parsedDouble.toInt()
            if (key == "scoped_pending_corrections") scopedPendingCorrections = parsedDouble.toInt()
            continue
        }
        // Skip JSON booleans (true/false are JsonPrimitive with isString == false)
        if (primitive.booleanOrNull != null) continue
        val asLong = primitive.longOrNull
        val asDouble = asLong?.toDouble() ?: primitive.doubleOrNull ?: continue
        val formatted = formatDashboardNumber(asDouble, asLong)
        stats += AdminDashboardStat(
            key = key,
            label = formatMetricKeyToReadableTitle(key),
            formattedValue = formatted,
            numericValue = asDouble,
        )
        if (key == "pending_corrections") pendingCorrections = asLong?.toInt() ?: asDouble.toInt()
        if (key == "scoped_pending_corrections") {
            scopedPendingCorrections = asLong?.toInt() ?: asDouble.toInt()
        }
    }

    val badge = (pendingCorrections ?: scopedPendingCorrections ?: 0).coerceAtLeast(0)
    return AdminDashboardSummary(stats = stats, pendingCorrectionsBadge = badge)
}

const val DASHBOARD_STAT_TOTAL_PERSONS = "total_persons"

fun formatDashboardStatLabel(key: String, strings: AppStrings): String = when (key.trim().lowercase(Locale.US)) {
    DASHBOARD_STAT_TOTAL_PERSONS -> strings.adminStatTotalPersons
    else -> formatMetricKeyToReadableTitle(key)
}

/**
 * Filters dashboard summary stats by role.
 * `total_persons` is Super Admin only; Sub-Admins keep scoped stats only.
 */
fun filterAdminDashboardStats(
    stats: List<AdminDashboardStat>,
    isSuperAdmin: Boolean,
): List<AdminDashboardStat> = if (isSuperAdmin) {
    stats
} else {
    stats.filterNot { it.key.trim().lowercase(Locale.US) == DASHBOARD_STAT_TOTAL_PERSONS }
}

private fun formatDashboardNumber(value: Double, exactLong: Long?): String {
    if (exactLong != null) return exactLong.toString()
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}

// --- Add / Edit Family Form Models ---

const val ADMIN_MAX_MOBILES = 10
const val ADMIN_MAX_OCCUPATIONS = 10
const val ADMIN_MAX_MOBILE_LEN = 25
const val ADMIN_MAX_MOBILE_LABEL_LEN = 50
const val CORRECTION_MAX_NOTE_LEN = 500

enum class OccupationTypeOption(val dbValue: String) {
    BUSINESS("business"),
    JOB("job"),
    PROFESSION("profession"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        BUSINESS -> strings.adminOccTypeBusiness
        JOB -> strings.adminOccTypeJob
        PROFESSION -> strings.adminOccTypeProfession
        OTHER -> strings.adminOccTypeOther
    }

    companion object {
        fun fromRaw(raw: String?): OccupationTypeOption = when (raw?.trim()?.lowercase(Locale.US)) {
            "business" -> BUSINESS
            "job" -> JOB
            "profession" -> PROFESSION
            else -> OTHER
        }
    }
}

data class EditableMobileRow(
    val localId: String,
    val mobileNumber: String = "",
    val label: String = "",
)

data class EditableOccupationRow(
    val localId: String,
    val occupationType: OccupationTypeOption = OccupationTypeOption.BUSINESS,
    val titleGu: String = "",
    val titleEn: String = "",
    val organizationGu: String = "",
    val organizationEn: String = "",
)

data class FamilyFormFields(
    val headNameGu: String = "",
    val headNameEn: String = "",
    val fatherNameGu: String = "",
    val fatherNameEn: String = "",
    val subCasteGu: String = "",
    val subCasteEn: String = "",
    val villageCityGu: String = "",
    val villageCityEn: String = "",
    val areaGu: String = "",
    val areaEn: String = "",
    val addressGu: String = "",
    val addressEn: String = "",
    val homeMapUrl: String = "",
    val mobiles: List<EditableMobileRow> = emptyList(),
    val occupations: List<EditableOccupationRow> = emptyList(),
)

fun isValidOptionalHttpsUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.isEmpty() || trimmed.startsWith("https://", ignoreCase = true)
}

/**
 * Builds the `p_data` JSON object for `create_family_record`:
 * includes ONLY filled fields and omits empty strings and empty lists.
 */
fun buildCreateFamilyPayload(fields: FamilyFormFields): JsonObject = buildJsonObject {
    fun putIfNonBlank(key: String, raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty()) put(key, trimmed)
    }

    putIfNonBlank("head_name_gu", fields.headNameGu)
    putIfNonBlank("head_name_en", fields.headNameEn)
    putIfNonBlank("father_name_gu", fields.fatherNameGu)
    putIfNonBlank("father_name_en", fields.fatherNameEn)
    putIfNonBlank("sub_caste_gu", fields.subCasteGu)
    putIfNonBlank("sub_caste_en", fields.subCasteEn)
    putIfNonBlank("village_city_gu", fields.villageCityGu)
    putIfNonBlank("village_city_en", fields.villageCityEn)
    putIfNonBlank("area_gu", fields.areaGu)
    putIfNonBlank("area_en", fields.areaEn)
    putIfNonBlank("address_gu", fields.addressGu)
    putIfNonBlank("address_en", fields.addressEn)
    putIfNonBlank("home_map_url", fields.homeMapUrl)

    val cleanedMobiles = fields.mobiles
        .map { it.copy(mobileNumber = it.mobileNumber.trim(), label = it.label.trim()) }
        .filter { it.mobileNumber.isNotEmpty() }

    if (cleanedMobiles.isNotEmpty()) {
        put(
            "mobile_numbers",
            buildJsonArray {
                cleanedMobiles.forEach { row ->
                    add(
                        buildJsonObject {
                            put("mobile_number", row.mobileNumber)
                            if (row.label.isNotEmpty()) put("label", row.label)
                        },
                    )
                }
            },
        )
    }

    val cleanedOccupations = fields.occupations
        .map {
            it.copy(
                titleGu = it.titleGu.trim(),
                titleEn = it.titleEn.trim(),
                organizationGu = it.organizationGu.trim(),
                organizationEn = it.organizationEn.trim(),
            )
        }
        .filter {
            it.titleGu.isNotEmpty() || it.titleEn.isNotEmpty() ||
                it.organizationGu.isNotEmpty() || it.organizationEn.isNotEmpty()
        }

    if (cleanedOccupations.isNotEmpty()) {
        put(
            "occupations",
            buildJsonArray {
                cleanedOccupations.forEach { row ->
                    add(
                        buildJsonObject {
                            put("occupation_type", row.occupationType.dbValue)
                            if (row.titleGu.isNotEmpty()) put("title_gu", row.titleGu)
                            if (row.titleEn.isNotEmpty()) put("title_en", row.titleEn)
                            if (row.organizationGu.isNotEmpty()) put("organization_gu", row.organizationGu)
                            if (row.organizationEn.isNotEmpty()) put("organization_en", row.organizationEn)
                        },
                    )
                }
            },
        )
    }
}

/**
 * Builds the FULL `p_data` JSON object for `update_family_record`, including
 * all scalar fields and full `mobile_numbers` and `occupations` lists (even when empty)
 * so the database replaces mobiles and occupations completely.
 */
fun buildUpdateFamilyPayload(fields: FamilyFormFields): JsonObject = buildJsonObject {
    fun putNullableText(key: String, raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) put(key, JsonNull) else put(key, trimmed)
    }

    putNullableText("head_name_gu", fields.headNameGu)
    putNullableText("head_name_en", fields.headNameEn)
    putNullableText("father_name_gu", fields.fatherNameGu)
    putNullableText("father_name_en", fields.fatherNameEn)
    putNullableText("sub_caste_gu", fields.subCasteGu)
    putNullableText("sub_caste_en", fields.subCasteEn)
    putNullableText("village_city_gu", fields.villageCityGu)
    putNullableText("village_city_en", fields.villageCityEn)
    putNullableText("area_gu", fields.areaGu)
    putNullableText("area_en", fields.areaEn)
    putNullableText("address_gu", fields.addressGu)
    putNullableText("address_en", fields.addressEn)
    putNullableText("home_map_url", fields.homeMapUrl)

    val cleanedMobiles = fields.mobiles
        .map { it.copy(mobileNumber = it.mobileNumber.trim(), label = it.label.trim()) }
        .filter { it.mobileNumber.isNotEmpty() }

    put(
        "mobile_numbers",
        buildJsonArray {
            cleanedMobiles.forEach { row ->
                add(
                    buildJsonObject {
                        put("mobile_number", row.mobileNumber)
                        if (row.label.isEmpty()) put("label", JsonNull) else put("label", row.label)
                    },
                )
            }
        },
    )

    val cleanedOccupations = fields.occupations
        .map {
            it.copy(
                titleGu = it.titleGu.trim(),
                titleEn = it.titleEn.trim(),
                organizationGu = it.organizationGu.trim(),
                organizationEn = it.organizationEn.trim(),
            )
        }
        .filter {
            it.titleGu.isNotEmpty() || it.titleEn.isNotEmpty() ||
                it.organizationGu.isNotEmpty() || it.organizationEn.isNotEmpty()
        }

    put(
        "occupations",
        buildJsonArray {
            cleanedOccupations.forEach { row ->
                add(
                    buildJsonObject {
                        put("occupation_type", row.occupationType.dbValue)
                        if (row.titleGu.isEmpty()) put("title_gu", JsonNull) else put("title_gu", row.titleGu)
                        if (row.titleEn.isEmpty()) put("title_en", JsonNull) else put("title_en", row.titleEn)
                        if (row.organizationGu.isEmpty()) {
                            put("organization_gu", JsonNull)
                        } else {
                            put("organization_gu", row.organizationGu)
                        }
                        if (row.organizationEn.isEmpty()) {
                            put("organization_en", JsonNull)
                        } else {
                            put("organization_en", row.organizationEn)
                        }
                    },
                )
            }
        },
    )
}

@Serializable
data class FamilyDuplicateCandidate(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("matched")
    val matched: List<String>? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(headNameGu, headNameEn, language) ?: "—"

    val cleanMatched: List<String>
        get() = matched.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
}

data class CreateFamilyRpcResult(
    val created: Boolean,
    val familyId: String? = null,
    val familyCode: String? = null,
    val duplicates: List<FamilyDuplicateCandidate> = emptyList(),
)

// --- Archive & Recycle Bin ---

@Serializable
data class ArchivedFamilyItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("village_city_gu")
    val villageCityGu: String? = null,
    @SerialName("village_city_en")
    val villageCityEn: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(headNameGu, headNameEn, language) ?: "—"

    fun displayLocation(language: AppLanguage): String? {
        val area = localizedOrNull(areaGu, areaEn, language)
        val village = localizedOrNull(villageCityGu, villageCityEn, language)
        return listOfNotNull(area, village).takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}

@Serializable
data class RecycleBinFamilyItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("family_record_id")
    val familyRecordId: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("deleted_at")
    val deletedAt: String? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(headNameGu, headNameEn, language) ?: "—"
}

// --- Corrections ---

enum class CorrectionStatusFilter(val rpcValue: String?) {
    ALL(null),
    SUBMITTED("submitted"),
    SUB_ADMIN_RECOMMENDED("sub_admin_recommended"),
    SUB_ADMIN_REJECTED("sub_admin_rejected"),
    APPROVED("approved"),
    REJECTED("rejected"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.correctionsFilterAll
        SUBMITTED -> strings.correctionsStatusSubmitted
        SUB_ADMIN_RECOMMENDED -> strings.correctionsStatusSubAdminRecommended
        SUB_ADMIN_REJECTED -> strings.correctionsStatusSubAdminRejected
        APPROVED -> strings.correctionsStatusApproved
        REJECTED -> strings.correctionsStatusRejected
    }
}

enum class CorrectionStatus {
    SUBMITTED,
    SUB_ADMIN_RECOMMENDED,
    SUB_ADMIN_REJECTED,
    APPROVED,
    REJECTED,
    UNKNOWN,
    ;

    fun label(strings: AppStrings, rawFallback: String?): String = when (this) {
        SUBMITTED -> strings.correctionsStatusSubmitted
        SUB_ADMIN_RECOMMENDED -> strings.correctionsStatusSubAdminRecommended
        SUB_ADMIN_REJECTED -> strings.correctionsStatusSubAdminRejected
        APPROVED -> strings.correctionsStatusApproved
        REJECTED -> strings.correctionsStatusRejected
        UNKNOWN -> rawFallback?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    }

    companion object {
        fun fromRaw(raw: String?): CorrectionStatus = when (raw?.trim()?.lowercase(Locale.US)) {
            "submitted" -> SUBMITTED
            "sub_admin_recommended" -> SUB_ADMIN_RECOMMENDED
            "sub_admin_rejected" -> SUB_ADMIN_REJECTED
            "approved" -> APPROVED
            "rejected" -> REJECTED
            else -> UNKNOWN
        }
    }
}

@Serializable
data class CorrectionRequestItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("family_record_id")
    val familyRecordId: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("requested_changes")
    val requestedChanges: JsonObject? = null,
    @SerialName("member_note")
    val memberNote: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("sub_admin_note")
    val subAdminNote: String? = null,
    @SerialName("decision_note")
    val decisionNote: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val parsedStatus: CorrectionStatus get() = CorrectionStatus.fromRaw(status)

    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(headNameGu, headNameEn, language) ?: "—"

    val cleanMemberNote: String? get() = memberNote?.trim()?.takeIf { it.isNotEmpty() }
    val cleanSubAdminNote: String? get() = subAdminNote?.trim()?.takeIf { it.isNotEmpty() }
    val cleanDecisionNote: String? get() = decisionNote?.trim()?.takeIf { it.isNotEmpty() }
}

data class CorrectionFormFields(
    val headNameGu: String = "",
    val headNameEn: String = "",
    val fatherNameGu: String = "",
    val fatherNameEn: String = "",
    val subCasteGu: String = "",
    val subCasteEn: String = "",
    val villageCityGu: String = "",
    val villageCityEn: String = "",
    val areaGu: String = "",
    val areaEn: String = "",
    val addressGu: String = "",
    val addressEn: String = "",
    val homeMapUrl: String = "",
) {
    companion object {
        fun fromFamilyDetails(details: FamilyDetails): CorrectionFormFields = CorrectionFormFields(
            headNameGu = details.headNameGu.orEmpty(),
            headNameEn = details.headNameEn.orEmpty(),
            fatherNameGu = details.fatherNameGu.orEmpty(),
            fatherNameEn = details.fatherNameEn.orEmpty(),
            subCasteGu = details.subCasteGu.orEmpty(),
            subCasteEn = details.subCasteEn.orEmpty(),
            villageCityGu = details.villageCityGu.orEmpty(),
            villageCityEn = details.villageCityEn.orEmpty(),
            areaGu = details.areaGu.orEmpty(),
            areaEn = details.areaEn.orEmpty(),
            addressGu = details.addressGu.orEmpty(),
            addressEn = details.addressEn.orEmpty(),
            homeMapUrl = details.homeMapUrl.orEmpty(),
        )
    }
}

/**
 * Builds a JSON object containing ONLY the fields whose trimmed value differs
 * from [original]. Returns an empty [JsonObject] when nothing changed.
 */
fun buildCorrectionDiff(
    original: FamilyDetails,
    edited: CorrectionFormFields,
): JsonObject {
    val pairs = listOf(
        Triple("head_name_gu", original.headNameGu.orEmpty().trim(), edited.headNameGu.trim()),
        Triple("head_name_en", original.headNameEn.orEmpty().trim(), edited.headNameEn.trim()),
        Triple("father_name_gu", original.fatherNameGu.orEmpty().trim(), edited.fatherNameGu.trim()),
        Triple("father_name_en", original.fatherNameEn.orEmpty().trim(), edited.fatherNameEn.trim()),
        Triple("sub_caste_gu", original.subCasteGu.orEmpty().trim(), edited.subCasteGu.trim()),
        Triple("sub_caste_en", original.subCasteEn.orEmpty().trim(), edited.subCasteEn.trim()),
        Triple("village_city_gu", original.villageCityGu.orEmpty().trim(), edited.villageCityGu.trim()),
        Triple("village_city_en", original.villageCityEn.orEmpty().trim(), edited.villageCityEn.trim()),
        Triple("area_gu", original.areaGu.orEmpty().trim(), edited.areaGu.trim()),
        Triple("area_en", original.areaEn.orEmpty().trim(), edited.areaEn.trim()),
        Triple("address_gu", original.addressGu.orEmpty().trim(), edited.addressGu.trim()),
        Triple("address_en", original.addressEn.orEmpty().trim(), edited.addressEn.trim()),
        Triple("home_map_url", original.homeMapUrl.orEmpty().trim(), edited.homeMapUrl.trim()),
    )
    return buildJsonObject {
        pairs.forEach { (key, before, after) ->
            if (before != after) {
                put(key, after)
            }
        }
    }
}

fun correctionFieldLabel(key: String, strings: AppStrings): String = when (key) {
    "head_name_gu" -> strings.adminFieldHeadNameGu
    "head_name_en" -> strings.adminFieldHeadNameEn
    "father_name_gu" -> strings.adminFieldFatherNameGu
    "father_name_en" -> strings.adminFieldFatherNameEn
    "sub_caste_gu" -> strings.adminFieldSubCasteGu
    "sub_caste_en" -> strings.adminFieldSubCasteEn
    "village_city_gu" -> strings.adminFieldVillageCityGu
    "village_city_en" -> strings.adminFieldVillageCityEn
    "area_gu" -> strings.adminFieldAreaGu
    "area_en" -> strings.adminFieldAreaEn
    "address_gu" -> strings.adminFieldAddressGu
    "address_en" -> strings.adminFieldAddressEn
    "home_map_url" -> strings.adminFieldHomeMapUrl
    else -> formatMetricKeyToReadableTitle(key)
}

fun familyDetailFieldValue(details: FamilyDetails?, key: String): String {
    if (details == null) return ""
    return when (key) {
        "head_name_gu" -> details.headNameGu.orEmpty()
        "head_name_en" -> details.headNameEn.orEmpty()
        "father_name_gu" -> details.fatherNameGu.orEmpty()
        "father_name_en" -> details.fatherNameEn.orEmpty()
        "sub_caste_gu" -> details.subCasteGu.orEmpty()
        "sub_caste_en" -> details.subCasteEn.orEmpty()
        "village_city_gu" -> details.villageCityGu.orEmpty()
        "village_city_en" -> details.villageCityEn.orEmpty()
        "area_gu" -> details.areaGu.orEmpty()
        "area_en" -> details.areaEn.orEmpty()
        "address_gu" -> details.addressGu.orEmpty()
        "address_en" -> details.addressEn.orEmpty()
        "home_map_url" -> details.homeMapUrl.orEmpty()
        else -> ""
    }.trim()
}

fun jsonElementToDisplayText(element: JsonElement?): String {
    if (element == null || element is JsonNull) return ""
    return when (element) {
        is JsonPrimitive -> element.contentOrNull.orEmpty().trim()
        else -> element.toString()
    }
}
