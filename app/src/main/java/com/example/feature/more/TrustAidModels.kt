package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale
import java.util.UUID

@Serializable
data class TrustAidSettings(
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
) {
    val isApplicationsOpen: Boolean get() = applicationsOpen == true
    val maxAmountLimit: Double? get() = maxAmount?.takeIf { it >= 1.0 }

    fun displayGuidelines(language: AppLanguage): String? =
        localizedOrNull(guidelinesGu, guidelinesEn, language)
}

@Serializable
data class TrustAidSummary(
    @SerialName("financial_year")
    val financialYear: String? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("applications_received")
    val applicationsReceived: Int? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("students_helped")
    val studentsHelped: Int? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("total_disbursed")
    val totalDisbursed: Double? = null,
) {
    val cleanFinancialYear: String? get() = financialYear?.trim()?.takeIf { it.isNotEmpty() }
    val applicationsReceivedCount: Int get() = applicationsReceived ?: 0
    val studentsHelpedCount: Int get() = studentsHelped ?: 0
    val totalDisbursedValue: Double get() = totalDisbursed ?: 0.0
}

enum class AidApplicationStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    WITHDRAWN,
    DISBURSED,
    UNKNOWN,
    ;

    fun label(strings: AppStrings, rawFallback: String?): String = when (this) {
        SUBMITTED -> strings.trustAidStatusSubmitted
        UNDER_REVIEW -> strings.trustAidStatusUnderReview
        APPROVED -> strings.trustAidStatusApproved
        REJECTED -> strings.trustAidStatusRejected
        WITHDRAWN -> strings.trustAidStatusWithdrawn
        DISBURSED -> strings.trustAidStatusDisbursed
        UNKNOWN -> rawFallback?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    }

    companion object {
        fun fromRaw(raw: String?): AidApplicationStatus = when (raw?.trim()?.lowercase(Locale.US)) {
            "submitted" -> SUBMITTED
            "under_review" -> UNDER_REVIEW
            "approved" -> APPROVED
            "rejected" -> REJECTED
            "withdrawn" -> WITHDRAWN
            "disbursed" -> DISBURSED
            else -> UNKNOWN
        }
    }
}

@Serializable
data class TrustAidApplication(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("applicant_id")
    val applicantId: String? = null,
    @SerialName("student_name")
    val studentName: String? = null,
    @SerialName("course")
    val course: String? = null,
    @SerialName("institution")
    val institution: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("amount_requested")
    val amountRequested: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("amount_approved")
    val amountApproved: Double? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("decision_note")
    val decisionNote: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val parsedStatus: AidApplicationStatus get() = AidApplicationStatus.fromRaw(status)
    val canWithdraw: Boolean
        get() = (parsedStatus == AidApplicationStatus.SUBMITTED ||
            parsedStatus == AidApplicationStatus.UNDER_REVIEW) &&
            !id.isNullOrBlank()

    val cleanStudentName: String get() = studentName?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    val cleanCourse: String? get() = course?.trim()?.takeIf { it.isNotEmpty() }
    val cleanInstitution: String? get() = institution?.trim()?.takeIf { it.isNotEmpty() }
    val cleanDecisionNote: String? get() = decisionNote?.trim()?.takeIf { it.isNotEmpty() }
}

enum class AidRelationOption(val dbValue: String) {
    SELF("self"),
    PARENT("parent"),
    GUARDIAN("guardian"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        SELF -> strings.trustAidRelSelf
        PARENT -> strings.trustAidRelParent
        GUARDIAN -> strings.trustAidRelGuardian
        OTHER -> strings.trustAidRelOther
    }
}

enum class AidPurposeOption(val dbValue: String) {
    TUITION("tuition"),
    HOSTEL("hostel"),
    BOOKS("books"),
    EXAM_FEE("exam_fee"),
    TRANSPORT("transport"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        TUITION -> strings.trustAidPurposeTuition
        HOSTEL -> strings.trustAidPurposeHostel
        BOOKS -> strings.trustAidPurposeBooks
        EXAM_FEE -> strings.trustAidPurposeExamFee
        TRANSPORT -> strings.trustAidPurposeTransport
        OTHER -> strings.trustAidPurposeOther
    }
}

enum class AidIncomeOption(val dbValue: String) {
    BELOW_1L("below_1l"),
    ONE_TO_THREE_L("1l_3l"),
    THREE_TO_FIVE_L("3l_5l"),
    ABOVE_5L("above_5l"),
    PREFER_NOT("prefer_not"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        BELOW_1L -> strings.trustAidIncomeBelow1L
        ONE_TO_THREE_L -> strings.trustAidIncome1L3L
        THREE_TO_FIVE_L -> strings.trustAidIncome3L5L
        ABOVE_5L -> strings.trustAidIncomeAbove5L
        PREFER_NOT -> strings.trustAidIncomePreferNot
    }
}

enum class AidDocumentTypeOption(val dbValue: String) {
    MARKSHEET("marksheet"),
    FEE_RECEIPT("fee_receipt"),
    INCOME_PROOF("income_proof"),
    ID_PROOF("id_proof"),
    OTHER("other"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        MARKSHEET -> strings.trustAidDocTypeMarksheet
        FEE_RECEIPT -> strings.trustAidDocTypeFeeReceipt
        INCOME_PROOF -> strings.trustAidDocTypeIncomeProof
        ID_PROOF -> strings.trustAidDocTypeIdProof
        OTHER -> strings.trustAidDocTypeOther
    }
}

data class PendingAidDocument(
    val localId: String,
    val docType: AidDocumentTypeOption = AidDocumentTypeOption.MARKSHEET,
    val fileName: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val bytes: ByteArray? = null,
) {
    val hasFile: Boolean get() = bytes != null && !fileName.isNullOrBlank()

    fun formattedSize(): String {
        if (sizeBytes <= 0L) return ""
        val kb = sizeBytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingAidDocument) return false
        return localId == other.localId &&
            docType == other.docType &&
            fileName == other.fileName &&
            mimeType == other.mimeType &&
            sizeBytes == other.sizeBytes
    }

    override fun hashCode(): Int {
        var result = localId.hashCode()
        result = 31 * result + docType.hashCode()
        result = 31 * result + (fileName?.hashCode() ?: 0)
        result = 31 * result + sizeBytes.hashCode()
        return result
    }
}

const val AID_MAX_DOCUMENT_BYTES: Long = 5L * 1024L * 1024L
const val AID_MAX_DOCUMENT_ROWS: Int = 5

data class FailedAidDocumentUpload(
    val fileName: String,
    val errorMessage: String,
)

data class AidSubmitOutcome(
    val applicationId: String,
    val failedDocuments: List<FailedAidDocumentUpload> = emptyList(),
)

private val AID_PHONE_REGEX = Regex("^[0-9+ -]{8,15}$")

fun isValidOptionalAidPhone(input: String): Boolean {
    val trimmed = input.trim()
    return trimmed.isEmpty() || AID_PHONE_REGEX.matches(trimmed)
}

/**
 * Builds storage object path `"<userId>/<random uuid>.<extension>"` for bucket `"trust-aid"`.
 */
fun buildAidDocumentStoragePath(
    userId: String,
    fileName: String?,
    mimeType: String?,
    uuid: String = UUID.randomUUID().toString(),
): String {
    val cleanUserId = userId.trim().trim('/')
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
    return "$cleanUserId/$uuid.$ext"
}

/**
 * Builds the exact 12-parameter payload expected by RPC `trust_submit_aid`.
 */
fun buildSubmitAidRpcParams(
    relation: String,
    studentName: String,
    course: String,
    institution: String,
    academicYear: String,
    amount: Double,
    purpose: String,
    need: String,
    incomeBand: String,
    phone: String,
    payee: String,
    consent: Boolean,
): JsonObject = buildJsonObject {
    put("p_relation", relation)
    put("p_student_name", studentName.trim())
    put("p_course", course.trim())
    put("p_institution", institution.trim())
    put("p_academic_year", academicYear.trim())
    put("p_amount", amount)
    put("p_purpose", purpose)
    put("p_need", need.trim())
    put("p_income_band", incomeBand)
    val cleanPhone = phone.trim()
    if (cleanPhone.isEmpty()) put("p_phone", JsonNull) else put("p_phone", cleanPhone)
    val cleanPayee = payee.trim()
    if (cleanPayee.isEmpty()) put("p_payee", JsonNull) else put("p_payee", cleanPayee)
    put("p_consent", consent)
}

