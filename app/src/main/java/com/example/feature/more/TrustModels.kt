package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Decodes numeric columns that Postgres/PostgREST may return as JSON numbers,
 * decimal strings (e.g. `"125000.00"`), blank strings, or `null` into `Double?`.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleNullableDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableDouble", PrimitiveKind.STRING).nullable

    override fun deserialize(decoder: Decoder): Double? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString().trim().toDoubleOrNull() }.getOrNull()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val raw = primitive.content.trim()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        return raw.toDoubleOrNull()
    }

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) {
            encoder.encodeNull()
        } else {
            encoder.encodeDouble(value)
        }
    }
}

/**
 * Decodes IDs that may come back as integers, UUID strings, or null into a clean `String?`.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleNullableIdSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableId", PrimitiveKind.STRING).nullable

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString().trim().takeIf { it.isNotEmpty() } }.getOrNull()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val raw = primitive.content.trim()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        return raw
    }

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) {
            encoder.encodeNull()
        } else {
            encoder.encodeString(value)
        }
    }
}

enum class TrustSubTab {
    OVERVIEW,
    LEDGER,
    TRUSTEES,
    REPORTS,
    DONATE,
    STUDENT_AID,
    OFFICER_TOOLS,
    SETUP,
    ;

    fun label(strings: AppStrings): String = when (this) {
        OVERVIEW -> strings.trustTabOverview
        LEDGER -> strings.trustTabLedger
        TRUSTEES -> strings.trustTabTrustees
        REPORTS -> strings.trustTabReports
        DONATE -> strings.trustTabDonate
        STUDENT_AID -> strings.trustTabStudentAid
        OFFICER_TOOLS -> strings.trustTabOfficerTools
        SETUP -> strings.trustTabSetup
    }
}

enum class LedgerDirectionFilter(val dbValue: String?) {
    ALL(null),
    CREDIT("credit"),
    DEBIT("debit"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.trustLedgerDirectionAll
        CREDIT -> strings.trustLedgerDirectionCredit
        DEBIT -> strings.trustLedgerDirectionDebit
    }
}

enum class LedgerMonthOption(
    val monthNumber: Int,
    private val labelEn: String,
    private val labelGu: String,
) {
    JAN(1, "Jan", "જાન્યુ"),
    FEB(2, "Feb", "ફેબ્રુ"),
    MAR(3, "Mar", "માર્ચ"),
    APR(4, "Apr", "એપ્રિલ"),
    MAY(5, "May", "મે"),
    JUN(6, "Jun", "જૂન"),
    JUL(7, "Jul", "જુલાઈ"),
    AUG(8, "Aug", "ઓગસ્ટ"),
    SEP(9, "Sep", "સપ્ટે"),
    OCT(10, "Oct", "ઓક્ટો"),
    NOV(11, "Nov", "નવે"),
    DEC(12, "Dec", "ડિસે"),
    ;

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) labelGu else labelEn

    companion object {
        fun fromMonthNumber(month: Int?): LedgerMonthOption? =
            entries.firstOrNull { it.monthNumber == month }
    }
}

@Serializable
data class TrustMonthlyTotal(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("financial_year")
    val financialYear: String? = null,
    @SerialName("month")
    val month: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("credits")
    val credits: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("debits")
    val debits: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("net")
    val net: Double? = null,
)

/**
 * Builds the exact parameter object expected by RPC `trust_list_ledger`:
 * `p_fund_id`, `p_direction`, `p_category_id`, `p_fy`, `p_month`, `p_offset`, `p_limit`.
 */
fun buildTrustLedgerRpcParams(
    fundId: String?,
    direction: LedgerDirectionFilter,
    categoryId: String?,
    fyLabel: String?,
    month: Int?,
    offset: Int,
    limit: Int = TrustRepository.LEDGER_PAGE_SIZE,
): JsonObject = buildJsonObject {
    val cleanFundId = fundId?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanFundId != null) {
        cleanFundId.toLongOrNull()?.let { put("p_fund_id", it) } ?: put("p_fund_id", cleanFundId)
    } else {
        put("p_fund_id", JsonNull)
    }
    val dir = direction.dbValue
    if (dir != null) put("p_direction", dir) else put("p_direction", JsonNull)
    val cleanCategoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanCategoryId != null) {
        cleanCategoryId.toLongOrNull()?.let { put("p_category_id", it) } ?: put("p_category_id", cleanCategoryId)
    } else {
        put("p_category_id", JsonNull)
    }
    val cleanFy = fyLabel?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanFy != null) put("p_fy", cleanFy) else put("p_fy", JsonNull)
    if (month != null && month in 1..12) put("p_month", month) else put("p_month", JsonNull)
    put("p_offset", offset.coerceAtLeast(0))
    put("p_limit", limit.coerceAtLeast(1))
}

/**
 * Selects only the 9 allowed public columns from `trust_profile`
 * (never `address`, `pan_last4`, or `certificate_path`).
 */
@Serializable
data class TrustProfile(
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("registration_no")
    val registrationNo: String? = null,
    @SerialName("registration_date")
    val registrationDate: String? = null,
    @SerialName("address_gu")
    val addressGu: String? = null,
    @SerialName("address_en")
    val addressEn: String? = null,
    @SerialName("reg_12a_no")
    val reg12aNo: String? = null,
    @SerialName("reg_80g_no")
    val reg80gNo: String? = null,
    @SerialName("reg_80g_valid_until")
    val reg80gValidUntil: String? = null,
) {
    fun displayName(language: AppLanguage): String? =
        localizedOrNull(nameGu, nameEn, language)

    fun displayAddress(language: AppLanguage): String? =
        localizedOrNull(addressGu, addressEn, language)

    val hasVisibleContent: Boolean
        get() = listOf(
            nameGu,
            nameEn,
            registrationNo,
            registrationDate,
            addressGu,
            addressEn,
            reg12aNo,
            reg80gNo,
            reg80gValidUntil,
        ).any { !it.isNullOrBlank() }
}

@Serializable
data class TrustFundSummary(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("code")
    val code: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("annual_target")
    val annualTarget: Double? = null,
    @SerialName("accepts_donations")
    val acceptsDonations: Boolean? = null,
    @SerialName("balance_as_of")
    val balanceAsOf: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("balance")
    val balance: Double? = null,
    @SerialName("fy_start")
    val fyStart: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("fy_credits")
    val fyCredits: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("fy_debits")
    val fyDebits: Double? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
) {
    val stableKey: String?
        get() = fundId ?: code?.trim()?.takeIf { it.isNotEmpty() }

    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: code?.trim()?.takeIf { it.isNotEmpty() } ?: "—"

    val balanceValue: Double
        get() = balance ?: 0.0

    val fyCreditsValue: Double
        get() = fyCredits ?: 0.0

    val fyDebitsValue: Double
        get() = fyDebits ?: 0.0

    val annualTargetValue: Double?
        get() = annualTarget?.takeIf { it > 0.0 }
}

@Serializable
data class TrustFundOption(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("code")
    val code: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
) {
    val idString: String?
        get() = id

    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: code?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
}

@Serializable
data class TrustLedgerItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("txn_date")
    val txnDate: String? = null,
    @SerialName("approved_at")
    val approvedAt: String? = null,
    @SerialName("direction")
    val direction: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("amount")
    val amount: Double? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("category_name_gu")
    val categoryNameGu: String? = null,
    @SerialName("category_name_en")
    val categoryNameEn: String? = null,
    @SerialName("voucher_no")
    val voucherNo: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("reverses_id")
    val reversesId: String? = null,
) {
    val stableKey: String?
        get() = id

    val isCredit: Boolean
        get() = direction?.trim().equals("credit", ignoreCase = true)

    val isDebit: Boolean
        get() = direction?.trim().equals("debit", ignoreCase = true)

    val amountValue: Double
        get() = amount ?: 0.0

    val isReversal: Boolean
        get() = reversesId != null

    val cleanVoucherNo: String?
        get() = voucherNo?.trim()?.takeIf { it.isNotEmpty() }

    fun displayDescription(language: AppLanguage): String? =
        localizedOrNull(descriptionGu, descriptionEn, language)

    fun displayCategory(language: AppLanguage): String? =
        localizedOrNull(categoryNameGu, categoryNameEn, language)
}

@Serializable
data class TrusteeItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("photo_path")
    val photoPath: String? = null,
    @SerialName("display_name_gu")
    val displayNameGu: String? = null,
    @SerialName("display_name_en")
    val displayNameEn: String? = null,
    @SerialName("role_label_gu")
    val roleLabelGu: String? = null,
    @SerialName("role_label_en")
    val roleLabelEn: String? = null,
    @SerialName("role_key")
    val roleKey: String? = null,
    @SerialName("term_start")
    val termStart: String? = null,
    @SerialName("term_end")
    val termEnd: String? = null,
    @SerialName("phone_public")
    val phonePublic: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_active")
    val isActive: Boolean? = null,
) {
    val stableKey: String?
        get() = id

    val cleanPhotoPath: String?
        get() = photoPath?.trim()?.takeIf { it.isNotEmpty() }

    fun displayName(language: AppLanguage): String =
        localizedOrNull(displayNameGu, displayNameEn, language) ?: "—"

    fun displayRole(language: AppLanguage): String? =
        localizedOrNull(roleLabelGu, roleLabelEn, language)
            ?: roleKey?.trim()?.takeIf { it.isNotEmpty() }
                ?.replace('_', ' ')
                ?.replaceFirstChar { it.uppercase() }

    val sanitizedPhoneDigits: String?
        get() = phonePublic?.let(::sanitizeIndianMobile)

    val formattedPhone: String?
        get() = sanitizedPhoneDigits?.let { "+91 ${it.substring(0, 5)} ${it.substring(5)}" }

    fun displayTerm(language: AppLanguage, presentLabel: String): String? {
        val start = formatShortDate(termStart, language)
        val end = formatShortDate(termEnd, language)
        return when {
            start != null && end != null -> "$start – $end"
            start != null -> "$start – $presentLabel"
            end != null -> "– $end"
            else -> null
        }
    }
}

data class TrusteeDisplayModel(
    val item: TrusteeItem,
    val resolvedPhotoUrl: String? = null,
)

@Serializable
data class TrustReportItem(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("report_type")
    val reportType: String? = null,
    @SerialName("financial_year")
    val financialYear: String? = null,
    @SerialName("file_path")
    val filePath: String? = null,
    @SerialName("uploaded_at")
    val uploadedAt: String? = null,
    @SerialName("published")
    val published: Boolean? = null,
) {
    val stableKey: String?
        get() = id

    fun displayTitle(language: AppLanguage): String =
        localizedOrNull(titleGu, titleEn, language) ?: "—"

    val cleanReportType: String?
        get() = reportType?.trim()?.takeIf { it.isNotEmpty() }
            ?.replace('_', ' ')
            ?.replaceFirstChar { it.uppercase() }

    val cleanFinancialYear: String?
        get() = financialYear?.trim()?.takeIf { it.isNotEmpty() }

    val cleanFilePath: String?
        get() = filePath?.trim()?.takeIf { it.isNotEmpty() }
}
