package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

const val TRUST_SETUP_MAX_FILE_BYTES: Long = 10L * 1024L * 1024L

enum class TrustSetupSection {
    PROFILE,
    TRUSTEES,
    REPORTS,
    EDUCATION_FUND,
    AID_SETTINGS,
    OFFICERS,
    ;

    fun label(strings: AppStrings): String = when (this) {
        PROFILE -> strings.trustSetupSectionProfile
        TRUSTEES -> strings.trustSetupSectionTrustees
        REPORTS -> strings.trustSetupSectionReports
        EDUCATION_FUND -> strings.trustSetupSectionEducationFund
        AID_SETTINGS -> strings.trustSetupSectionAidSettings
        OFFICERS -> strings.trustSetupSectionOfficers
    }
}

enum class TrusteeRoleKey(val dbValue: String) {
    PRESIDENT("president"),
    VICE_PRESIDENT("vice_president"),
    SECRETARY("secretary"),
    JOINT_SECRETARY("joint_secretary"),
    TREASURER("treasurer"),
    TRUSTEE("trustee"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        PRESIDENT -> strings.trustSetupRolePresident
        VICE_PRESIDENT -> strings.trustSetupRoleVicePresident
        SECRETARY -> strings.trustSetupRoleSecretary
        JOINT_SECRETARY -> strings.trustSetupRoleJointSecretary
        TREASURER -> strings.trustSetupRoleTreasurer
        TRUSTEE -> strings.trustSetupRoleTrustee
        OTHER -> strings.trustSetupRoleOther
    }

    companion object {
        fun fromRaw(raw: String?): TrusteeRoleKey =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: TRUSTEE
    }
}

enum class TrustReportTypeOption(val dbValue: String) {
    AUDIT("audit"),
    AGM_MINUTES("agm_minutes"),
    CERTIFICATE("certificate"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        AUDIT -> strings.trustSetupReportTypeAudit
        AGM_MINUTES -> strings.trustSetupReportTypeAgm
        CERTIFICATE -> strings.trustSetupReportTypeCert
        OTHER -> strings.trustSetupReportTypeOther
    }

    companion object {
        fun fromRaw(raw: String?): TrustReportTypeOption =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: AUDIT
    }
}

// ---- Full Table / RPC Models (ignoreUnknownKeys = true, nullable defaults) ----

@Serializable
data class TrustProfileFull(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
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
    @SerialName("pan_last4")
    val panLast4: String? = null,
    @SerialName("reg_12a_no")
    val reg12aNo: String? = null,
    @SerialName("reg_80g_no")
    val reg80gNo: String? = null,
    @SerialName("reg_80g_valid_until")
    val reg80gValidUntil: String? = null,
    @SerialName("certificate_path")
    val certificatePath: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
) {
    fun displayName(language: AppLanguage): String? = localizedOrNull(nameGu, nameEn, language)
    fun displayAddress(language: AppLanguage): String? = localizedOrNull(addressGu, addressEn, language)
    val cleanRegistrationNo: String? get() = registrationNo?.trim()?.takeIf { it.isNotEmpty() }
    val cleanReg80gNo: String? get() = reg80gNo?.trim()?.takeIf { it.isNotEmpty() }
    val cleanReg80gValidUntil: String? get() = reg80gValidUntil?.trim()?.takeIf { it.isNotEmpty() }
    val cleanCertificatePath: String? get() = certificatePath?.trim()?.takeIf { it.isNotEmpty() }
}

@Serializable
data class TrustFundFull(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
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
) {
    fun displayName(language: AppLanguage): String? = localizedOrNull(nameGu, nameEn, language)
}

@Serializable
data class TrustFundImpactRow(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("financial_year")
    val financialYear: String? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("students_supported")
    val studentsSupported: Int? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class TrustAidSettingsFull(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("applications_open")
    val applicationsOpen: Boolean? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("max_amount")
    val maxAmount: Double? = null,
    @SerialName("guidelines_gu")
    val guidelinesGu: String? = null,
    @SerialName("guidelines_en")
    val guidelinesEn: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class TrustOfficerSummary(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("profile_id")
    val profileId: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
    @SerialName("can_record")
    val canRecord: Boolean? = null,
    @SerialName("can_approve")
    val canApprove: Boolean? = null,
    @SerialName("can_view_private")
    val canViewPrivate: Boolean? = null,
) {
    val cleanProfileId: String get() = profileId?.trim().orEmpty()
    val cleanDisplayName: String get() = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    val cleanMemberCode: String? get() = memberCode?.trim()?.takeIf { it.isNotEmpty() }
}

@Serializable
data class TrustAccountSearchResult(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("profile_id")
    val profileId: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
) {
    val cleanProfileId: String get() = profileId?.trim().orEmpty()
    val cleanDisplayName: String get() = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    val cleanMemberCode: String? get() = memberCode?.trim()?.takeIf { it.isNotEmpty() }
}

// ---- Validators & Pure Helpers ----

private val PAN_LAST4_REGEX = Regex("^[A-Z0-9]{4}$")
private val FINANCIAL_YEAR_REGEX = Regex("^\\d{4}-\\d{2}$")
private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
private val UPI_ID_REGEX = Regex("^[A-Za-z0-9._-]+@[A-Za-z]{2,}$")
private val ISO_DATE_PREFIX_REGEX = Regex("^(\\d{4}-\\d{2}-\\d{2})")

fun normalizePanLast4(raw: String): String =
    raw.trim().uppercase(Locale.US)

fun isValidOptionalPanLast4(raw: String?): Boolean {
    val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
    return clean.isEmpty() || PAN_LAST4_REGEX.matches(clean)
}

fun isValidFinancialYear(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    return FINANCIAL_YEAR_REGEX.matches(clean)
}

fun currentFinancialYearString(calendar: Calendar = Calendar.getInstance()): String {
    val year = calendar.get(Calendar.YEAR)
    val monthZeroBased = calendar.get(Calendar.MONTH) // Jan = 0, Apr = 3
    val startYear = if (monthZeroBased >= Calendar.APRIL) year else year - 1
    val endYearTwoDigits = (startYear + 1) % 100
    return String.format(Locale.US, "%04d-%02d", startYear, endYearTwoDigits)
}

fun normalizeIfsc(raw: String): String =
    raw.trim().uppercase(Locale.US)

fun isValidOptionalIfsc(raw: String?): Boolean {
    val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
    return clean.isEmpty() || IFSC_REGEX.matches(clean)
}

fun isValidOptionalUpiId(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    return clean.isEmpty() || UPI_ID_REGEX.matches(clean)
}

fun nowIsoUtcTimestamp(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date())
}

/**
 * Builds storage path `<folder>/<random uuid>.<lowercase extension without symbols>`
 * for bucket `trust-public`.
 */
fun buildTrustPublicStoragePath(
    folder: String,
    fileName: String?,
    mimeType: String?,
    uuid: String = UUID.randomUUID().toString(),
): String {
    val cleanFolder = folder.trim().trim('/').lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_-]"), "")
        .ifEmpty { "files" }
    val rawExt = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.US)
        ?.replace(Regex("[^a-z0-9]"), "")
        ?.takeIf { it.isNotEmpty() && it.length <= 8 }
    val mimeExt = when {
        mimeType?.contains("pdf", ignoreCase = true) == true -> "pdf"
        mimeType?.contains("png", ignoreCase = true) == true -> "png"
        mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
        mimeType?.contains("jpeg", ignoreCase = true) == true ||
            mimeType?.contains("jpg", ignoreCase = true) == true -> "jpg"
        else -> null
    }
    val ext = rawExt ?: mimeExt ?: "bin"
    return "$cleanFolder/$uuid.$ext"
}

/**
 * 80G eligibility check for Donation Receipt:
 * Show 80G line ONLY when `reg80gNo` is filled AND (`reg80gValidUntil` is empty
 * OR `reg80gValidUntil` is on or after the pledge's `paidOn` date).
 */
fun shouldShow80gOnReceipt(
    reg80gNo: String?,
    reg80gValidUntil: String?,
    paidOn: String?,
): Boolean {
    val cleanNo = reg80gNo?.trim().orEmpty()
    if (cleanNo.isEmpty()) return false
    val validUntilDate = extractIsoDatePrefix(reg80gValidUntil) ?: return true
    val paidOnDate = extractIsoDatePrefix(paidOn) ?: return false
    return validUntilDate >= paidOnDate
}

private fun extractIsoDatePrefix(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return ISO_DATE_PREFIX_REGEX.find(trimmed)?.groupValues?.get(1)
}

/**
 * Sanitizes receipt filename to `receipt-<receipt_no>.pdf` with all symbols removed.
 */
fun sanitizeReceiptPdfFileName(receiptNo: String?): String {
    val cleaned = receiptNo?.trim().orEmpty()
        .replace(Regex("[^A-Za-z0-9]"), "")
        .ifEmpty { "donation" }
    return "receipt-$cleaned.pdf"
}
