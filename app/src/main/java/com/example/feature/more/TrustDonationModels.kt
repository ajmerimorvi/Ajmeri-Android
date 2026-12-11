package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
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
import kotlinx.serialization.json.JsonPrimitive
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Decodes integer counts that PostgREST/Postgres views may return as JSON numbers,
 * integer/decimal strings, blank strings, or `null` into `Int?`.
 */
@OptIn(ExperimentalSerializationApi::class)
object FlexibleNullableIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableInt", PrimitiveKind.STRING).nullable

    override fun deserialize(decoder: Decoder): Int? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString().trim().toDoubleOrNull()?.toInt() }.getOrNull()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val raw = primitive.content.trim()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        return raw.toIntOrNull() ?: raw.toDoubleOrNull()?.toInt()
    }

    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }
}

@Serializable
data class TrustEducationStats(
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
    @SerialName("financial_year")
    val financialYear: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("raised")
    val raised: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("aid_disbursed")
    val aidDisbursed: Double? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("students_supported")
    val studentsSupported: Int? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("donors_count")
    val donorsCount: Int? = null,
) {
    fun displayName(language: AppLanguage): String? =
        localizedOrNull(nameGu, nameEn, language)

    fun displayDescription(language: AppLanguage): String? =
        localizedOrNull(descriptionGu, descriptionEn, language)

    val raisedValue: Double get() = raised ?: 0.0
    val aidDisbursedValue: Double get() = aidDisbursed ?: 0.0
    val annualTargetValue: Double? get() = annualTarget?.takeIf { it > 0.0 }
    val studentsSupportedCount: Int get() = studentsSupported ?: 0
    val donorsCountValue: Int get() = donorsCount ?: 0
}

@Serializable
data class TrustDonationSettings(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("upi_id")
    val upiId: String? = null,
    @SerialName("upi_payee_name")
    val upiPayeeName: String? = null,
    @SerialName("upi_qr_path")
    val upiQrPath: String? = null,
    @SerialName("bank_name")
    val bankName: String? = null,
    @SerialName("account_name")
    val accountName: String? = null,
    @SerialName("account_no")
    val accountNo: String? = null,
    @SerialName("ifsc")
    val ifsc: String? = null,
    @SerialName("instructions_gu")
    val instructionsGu: String? = null,
    @SerialName("instructions_en")
    val instructionsEn: String? = null,
) {
    val cleanUpiId: String? get() = upiId?.trim()?.takeIf { it.isNotEmpty() }
    val cleanUpiPayeeName: String? get() = upiPayeeName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanUpiQrPath: String? get() = upiQrPath?.trim()?.takeIf { it.isNotEmpty() }
    val cleanBankName: String? get() = bankName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanAccountName: String? get() = accountName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanAccountNo: String? get() = accountNo?.trim()?.takeIf { it.isNotEmpty() }
    val cleanIfsc: String? get() = ifsc?.trim()?.takeIf { it.isNotEmpty() }

    fun displayInstructions(language: AppLanguage): String? =
        localizedOrNull(instructionsGu, instructionsEn, language)
}

enum class DonationPledgeStatus {
    SUBMITTED,
    CONFIRMED,
    REJECTED,
    WITHDRAWN,
    UNKNOWN,
    ;

    fun label(strings: AppStrings, rawFallback: String?): String = when (this) {
        SUBMITTED -> strings.trustDonateStatusSubmitted
        CONFIRMED -> strings.trustDonateStatusConfirmed
        REJECTED -> strings.trustDonateStatusRejected
        WITHDRAWN -> strings.trustDonateStatusWithdrawn
        UNKNOWN -> rawFallback?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
    }

    companion object {
        fun fromRaw(raw: String?): DonationPledgeStatus = when (raw?.trim()?.lowercase(Locale.US)) {
            "submitted" -> SUBMITTED
            "confirmed" -> CONFIRMED
            "rejected" -> REJECTED
            "withdrawn" -> WITHDRAWN
            else -> UNKNOWN
        }
    }
}

@Serializable
data class TrustDonationPledge(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("profile_id")
    val profileId: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("amount")
    val amount: Double? = null,
    @SerialName("paid_on")
    val paidOn: String? = null,
    @SerialName("utr")
    val utr: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("receipt_no")
    val receiptNo: String? = null,
    @SerialName("reject_reason")
    val rejectReason: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("donor_name")
    val donorName: String? = null,
    @SerialName("donor_pan")
    val donorPan: String? = null,
    @SerialName("pan")
    val pan: String? = null,
) {
    val parsedStatus: DonationPledgeStatus get() = DonationPledgeStatus.fromRaw(status)
    val canWithdraw: Boolean get() = parsedStatus == DonationPledgeStatus.SUBMITTED && !id.isNullOrBlank()
    val cleanReceiptNo: String? get() = receiptNo?.trim()?.takeIf { it.isNotEmpty() }
    val cleanRejectReason: String? get() = rejectReason?.trim()?.takeIf { it.isNotEmpty() }
    val cleanUtr: String? get() = utr?.trim()?.takeIf { it.isNotEmpty() }
    val cleanDonorName: String? get() = donorName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanDonorPan: String?
        get() = donorPan?.trim()?.takeIf { it.isNotEmpty() }
            ?: pan?.trim()?.takeIf { it.isNotEmpty() }
    val hasReceipt: Boolean get() = parsedStatus == DonationPledgeStatus.CONFIRMED && cleanReceiptNo != null
}

@Serializable
data class TrustDonorWallEntry(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("fund_id")
    val fundId: String? = null,
    @SerialName("donor_name")
    val donorName: String? = null,
    @SerialName("paid_on")
    val paidOn: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("amount")
    val amount: Double? = null,
) {
    val cleanDonorName: String get() = donorName?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
}

private val UTR_REGEX = Regex("^[A-Z0-9]{8,24}$")
private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")

fun normalizeUtr(input: String): String =
    input.replace(Regex("\\s+"), "").uppercase(Locale.US)

fun isValidUtr(input: String): Boolean =
    UTR_REGEX.matches(normalizeUtr(input))

fun normalizePan(input: String): String =
    input.replace(Regex("\\s+"), "").uppercase(Locale.US)

fun isValidOptionalPan(input: String): Boolean {
    val normalized = normalizePan(input)
    return normalized.isEmpty() || PAN_REGEX.matches(normalized)
}

/**
 * Builds the UPI deep-link URI:
 * `upi://pay?pa=<upi_id>&pn=<payee name>&cu=INR&tn=Education Fund donation`
 * Appends `&am=<amount>` only when [amountInput] parses to a positive number (>= 1).
 */
fun buildUpiPayUri(
    upiId: String,
    payeeName: String?,
    amountInput: String?,
): String {
    val encodedPa = urlEncodeQueryValue(upiId.trim())
    val encodedPn = urlEncodeQueryValue(payeeName?.trim()?.takeIf { it.isNotEmpty() } ?: "Trust")
    val encodedTn = urlEncodeQueryValue("Education Fund donation")
    val base = "upi://pay?pa=$encodedPa&pn=$encodedPn&cu=INR&tn=$encodedTn"

    val parsedAmount = amountInput?.trim()?.replace(",", "")?.toDoubleOrNull()
    if (parsedAmount == null || parsedAmount < 1.0) {
        return base
    }
    val formattedAmount = if (parsedAmount % 1.0 == 0.0) {
        parsedAmount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", parsedAmount)
    }
    return "$base&am=${urlEncodeQueryValue(formattedAmount)}"
}

private fun urlEncodeQueryValue(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

fun todayLocalIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun utcDatePickerMillisToIsoDate(utcMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(utcMillis))
}

fun todayEndUtcMillis(): Long {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return utc.timeInMillis
}

fun isFutureIsoDate(isoDate: String): Boolean {
    val trimmed = isoDate.trim()
    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return true
    return trimmed > todayLocalIsoDate()
}
