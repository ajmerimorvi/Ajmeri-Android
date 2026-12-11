package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

internal const val OFFICER_MAX_ATTACHMENT_BYTES: Long = 10L * 1024L * 1024L

/**
 * Result of RPC `trust_my_permissions()`.
 */
@Serializable
data class TrustOfficerPermissions(
    @SerialName("can_record")
    val canRecord: Boolean = false,
    @SerialName("can_approve")
    val canApprove: Boolean = false,
    @SerialName("can_view_private")
    val canViewPrivate: Boolean = false,
    @SerialName("is_super_admin")
    val isSuperAdmin: Boolean = false,
    @SerialName("publishing_enabled")
    val publishingEnabled: Boolean = false,
) {
    val hasAnyOfficerAccess: Boolean
        get() = canRecord || canApprove || canViewPrivate || isSuperAdmin

    val canAccessEntries: Boolean
        get() = canRecord || isSuperAdmin

    val canAccessDonations: Boolean
        get() = canRecord || isSuperAdmin

    val canAccessBalances: Boolean
        get() = canRecord || isSuperAdmin

    val canAccessApprovals: Boolean
        get() = canApprove || isSuperAdmin

    val canAccessStudentAid: Boolean
        get() = canViewPrivate || isSuperAdmin

    fun visibleSections(): List<TrustOfficerSection> = buildList {
        if (canAccessEntries) add(TrustOfficerSection.ENTRIES)
        if (canAccessApprovals) add(TrustOfficerSection.APPROVALS)
        if (canAccessDonations) add(TrustOfficerSection.DONATIONS)
        if (canAccessStudentAid) add(TrustOfficerSection.STUDENT_AID)
        if (canAccessBalances) add(TrustOfficerSection.BALANCES)
    }
}

enum class TrustOfficerSection {
    ENTRIES,
    APPROVALS,
    DONATIONS,
    STUDENT_AID,
    BALANCES,
    ;

    fun label(strings: AppStrings): String = when (this) {
        ENTRIES -> strings.officerChipEntries
        APPROVALS -> strings.officerChipApprovals
        DONATIONS -> strings.officerChipDonations
        STUDENT_AID -> strings.officerChipStudentAid
        BALANCES -> strings.officerChipBalances
    }
}

enum class OfficerEntriesTab {
    IN_PROGRESS,
    APPROVED,
}

enum class OfficerAidFilter(val statuses: List<String>?) {
    OPEN(listOf("submitted", "under_review", "approved")),
    REJECTED_WITHDRAWN(listOf("rejected", "withdrawn")),
    DISBURSED(listOf("disbursed")),
    ALL(null),
    ;

    fun label(strings: AppStrings): String = when (this) {
        OPEN -> strings.officerAidFilterOpen
        REJECTED_WITHDRAWN -> strings.officerAidFilterRejectedWithdrawn
        DISBURSED -> strings.officerAidFilterDisbursed
        ALL -> strings.officerAidFilterAll
    }
}

@Serializable
data class TrustCategoryOption(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("code")
    val code: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("direction")
    val direction: String? = null,
    @SerialName("is_active")
    val isActive: Boolean? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
) {
    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language)
            ?: code?.trim()?.takeIf { it.isNotEmpty() }
            ?: id.orEmpty()

    fun matchesDirection(selectedDirection: String): Boolean {
        val raw = direction?.trim()?.lowercase(Locale.US)
        if (raw.isNullOrEmpty() || raw == "both" || raw == "all") return true
        return raw == selectedDirection.trim().lowercase(Locale.US)
    }
}

@Serializable
data class TrustTransactionRecord(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("fund_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val fundId: String? = null,
    @SerialName("txn_date")
    val txnDate: String? = null,
    @SerialName("direction")
    val direction: String? = null,
    @SerialName("amount")
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val amount: Double? = null,
    @SerialName("category_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val categoryId: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("voucher_no")
    val voucherNo: String? = null,
    @SerialName("attachment_path")
    val attachmentPath: String? = null,
    @SerialName("internal_ref")
    val internalRef: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("created_by")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val createdBy: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("reverses_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val reversesId: String? = null,
) {
    val normalizedStatus: String
        get() = status?.trim()?.lowercase(Locale.US).orEmpty()

    val isCredit: Boolean
        get() = direction?.trim()?.equals("credit", ignoreCase = true) == true

    val isDebit: Boolean
        get() = direction?.trim()?.equals("debit", ignoreCase = true) == true

    val cleanAttachmentPath: String?
        get() = attachmentPath?.trim()?.takeIf { it.isNotEmpty() }

    fun displayDescription(language: AppLanguage): String? =
        localizedOrNull(descriptionGu, descriptionEn, language)
}

@Serializable
data class TrustStatementRecord(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("fund_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val fundId: String? = null,
    @SerialName("as_of_date")
    val asOfDate: String? = null,
    @SerialName("closing_balance")
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val closingBalance: Double? = null,
    @SerialName("statement_path")
    val statementPath: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("created_by")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val createdBy: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val normalizedStatus: String
        get() = status?.trim()?.lowercase(Locale.US).orEmpty()

    val cleanStatementPath: String?
        get() = statementPath?.trim()?.takeIf { it.isNotEmpty() }
}

@Serializable
data class TrustOfficerPledgeRecord(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("fund_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val fundId: String? = null,
    @SerialName("donor_name")
    val donorName: String? = null,
    @SerialName("amount")
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val amount: Double? = null,
    @SerialName("paid_on")
    val paidOn: String? = null,
    @SerialName("utr")
    val utr: String? = null,
    @SerialName("donor_pan")
    val donorPan: String? = null,
    @SerialName("show_name")
    val showName: Boolean? = null,
    @SerialName("show_amount")
    val showAmount: Boolean? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

@Serializable
data class TrustOfficerAidApplication(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("applicant_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val applicantId: String? = null,
    @SerialName("applicant_name")
    val applicantName: String? = null,
    @SerialName("relation")
    val relation: String? = null,
    @SerialName("student_name")
    val studentName: String? = null,
    @SerialName("course")
    val course: String? = null,
    @SerialName("institution")
    val institution: String? = null,
    @SerialName("academic_year")
    val academicYear: String? = null,
    @SerialName("amount_requested")
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val amountRequested: Double? = null,
    @SerialName("amount_approved")
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val amountApproved: Double? = null,
    @SerialName("purpose")
    val purpose: String? = null,
    @SerialName("income_band")
    val incomeBand: String? = null,
    @SerialName("family_income")
    val familyIncome: String? = null,
    @SerialName("need_statement")
    val needStatement: String? = null,
    @SerialName("contact_phone")
    val contactPhone: String? = null,
    @SerialName("payee_details")
    val payeeDetails: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("decision_note")
    val decisionNote: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val normalizedStatus: String
        get() = status?.trim()?.lowercase(Locale.US).orEmpty()

    val effectiveIncomeBand: String?
        get() = incomeBand?.trim()?.takeIf { it.isNotEmpty() }
            ?: familyIncome?.trim()?.takeIf { it.isNotEmpty() }
}

@Serializable
data class TrustAidDocumentRecord(
    @SerialName("id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val id: String? = null,
    @SerialName("application_id")
    @Serializable(with = FlexibleNullableIdSerializer::class)
    val applicationId: String? = null,
    @SerialName("doc_type")
    val docType: String? = null,
    @SerialName("file_path")
    val filePath: String? = null,
    @SerialName("file_name")
    val fileName: String? = null,
    @SerialName("mime_type")
    val mimeType: String? = null,
    @SerialName("size_bytes")
    val sizeBytes: Long? = null,
) {
    val cleanFilePath: String?
        get() = filePath?.trim()?.takeIf { it.isNotEmpty() }

    fun displayLabel(strings: AppStrings): String {
        val typeText = AidDocumentTypeOption.entries
            .firstOrNull { it.dbValue.equals(docType?.trim(), ignoreCase = true) }
            ?.label(strings)
            ?: docType?.trim()?.replace('_', ' ')?.takeIf { it.isNotEmpty() }
        val cleanName = fileName?.trim()?.takeIf { it.isNotEmpty() }
            ?: cleanFilePath?.substringAfterLast('/')
        return when {
            typeText != null && cleanName != null -> "$typeText • $cleanName"
            typeText != null -> typeText
            cleanName != null -> cleanName
            else -> strings.officerActionViewAttachment
        }
    }
}

/**
 * Masks all characters of a PAN except the last 4 (e.g. `ABCDE1234F` -> `******234F`).
 */
fun maskPanLast4(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (trimmed.length <= 4) return trimmed
    return "*".repeat(trimmed.length - 4) + trimmed.takeLast(4)
}

/**
 * Parses an amount that must be > 0 and have at most 2 decimal places.
 */
fun parseOfficerPositiveAmount(raw: String): Double? {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return null
    if (!Regex("^\\d+(\\.\\d{1,2})?$").matches(cleaned)) return null
    val parsed = cleaned.toDoubleOrNull() ?: return null
    return if (parsed > 0.0 && parsed.isFinite()) parsed else null
}

/**
 * Parses a closing balance number (allows zero or signed values with up to 2 decimals).
 */
fun parseOfficerBalanceAmount(raw: String): Double? {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return null
    if (!Regex("^-?\\d+(\\.\\d{1,2})?$").matches(cleaned)) return null
    val parsed = cleaned.toDoubleOrNull() ?: return null
    return if (parsed.isFinite()) parsed else null
}

/**
 * Returns true if [isoDate] (YYYY-MM-DD) is strictly after [todayIso].
 */
fun isFutureIsoDate(isoDate: String, todayIso: String = todayIsoDate()): Boolean {
    val parsed = runCatching { LocalDate.parse(isoDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        ?: return false
    val today = runCatching { LocalDate.parse(todayIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        ?: LocalDate.now()
    return parsed.isAfter(today)
}

fun isValidIsoDate(isoDate: String): Boolean =
    runCatching { LocalDate.parse(isoDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.isSuccess

fun todayIsoDate(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

/**
 * Builds `"$folder/<random uuid>.<extension>"` for private Trust officer uploads.
 */
fun buildOfficerStoragePath(
    folder: String,
    fileName: String?,
    mimeType: String?,
    uuid: String = UUID.randomUUID().toString(),
): String {
    val cleanFolder = folder.trim().trim('/')
    val extFromName = fileName
        ?.substringAfterLast('.', "")
        ?.lowercase(Locale.US)
        ?.filter { it.isLetterOrDigit() }
        ?.take(6)
        ?.takeIf { it.isNotEmpty() }
    val ext = extFromName ?: when {
        mimeType?.contains("pdf", ignoreCase = true) == true -> "pdf"
        mimeType?.contains("png", ignoreCase = true) == true -> "png"
        mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
        else -> "jpg"
    }
    return "$cleanFolder/$uuid.$ext"
}

/**
 * Extracts a text/id return value from a Supabase RPC JsonElement.
 */
fun extractOfficerRpcText(element: JsonElement?): String? {
    if (element == null || element is JsonNull) return null
    return when (element) {
        is JsonPrimitive -> element.content.trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        is JsonObject -> {
            val priorityKeys = listOf("receipt_no", "receipt_number", "id", "entry_id", "statement_id", "result")
            priorityKeys.firstNotNullOfOrNull { key ->
                (element[key] as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() }
            } ?: element.values.firstNotNullOfOrNull { v ->
                (v as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() }
            }
        }
        is JsonArray -> element.firstOrNull()?.let { extractOfficerRpcText(it) }
    }
}

fun officerStatusLabel(status: String?, strings: AppStrings): String =
    when (status?.trim()?.lowercase(Locale.US)) {
        "draft" -> strings.officerStatusDraft
        "pending_approval" -> strings.officerStatusPendingApproval
        "approved" -> strings.officerStatusApproved
        "rejected" -> strings.officerStatusRejected
        "submitted" -> strings.officerStatusSubmitted
        "under_review" -> strings.officerStatusUnderReview
        "withdrawn" -> strings.officerStatusWithdrawn
        "disbursed" -> strings.officerStatusDisbursed
        else -> status?.trim()?.replace('_', ' ')?.replaceFirstChar { it.uppercaseChar() }.orEmpty()
    }
