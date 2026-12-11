package com.example.feature.more

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.events.parseIsoTimestampMillis
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Formats a numeric value in Indian numbering style with the rupee symbol,
 * e.g. `125000.0 -> "₹1,25,000"`, `1234567.5 -> "₹12,34,567.50"`.
 */
fun formatIndianRupees(
    amount: Double,
    explicitSign: Char? = null,
): String {
    val isNegative = amount < 0.0
    val absAmount = abs(amount)
    val totalPaise = (absAmount * 100.0).roundToLong()
    val wholeRupees = totalPaise / 100L
    val paise = (totalPaise % 100L).toInt()

    val formattedWhole = formatIndianInteger(wholeRupees)
    val decimalSuffix = if (paise == 0) "" else String.format(Locale.US, ".%02d", paise)
    val signPrefix = when {
        explicitSign != null -> explicitSign.toString()
        isNegative -> "-"
        else -> ""
    }
    return "$signPrefix₹$formattedWhole$decimalSuffix"
}

private fun formatIndianInteger(value: Long): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val remaining = digits.dropLast(3)
    val groupedPrefix = buildString {
        var idx = remaining.length
        val chunks = ArrayDeque<String>()
        while (idx > 2) {
            chunks.addFirst(remaining.substring(idx - 2, idx))
            idx -= 2
        }
        if (idx > 0) {
            chunks.addFirst(remaining.substring(0, idx))
        }
        append(chunks.joinToString(","))
    }
    return "$groupedPrefix,$lastThree"
}

fun JsonPrimitive?.toDoubleOrNullSafe(): Double? {
    if (this == null || this is JsonNull) return null
    val raw = content.trim()
    if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
    return raw.toDoubleOrNull()
}

fun JsonPrimitive?.toCleanStringOrNull(): String? {
    if (this == null || this is JsonNull) return null
    val raw = content.trim()
    if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
    return raw
}

fun currentUtcIsoTimestamp(): String = formatUtcIso(System.currentTimeMillis())

fun daysAgoUtcIsoTimestamp(days: Int): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        add(Calendar.DAY_OF_YEAR, -days)
    }
    return formatUtcIso(cal.timeInMillis)
}

private fun formatUtcIso(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}

fun formatRelativeTime(
    isoTimestamp: String?,
    strings: AppStrings,
    language: AppLanguage,
    nowMillis: Long = System.currentTimeMillis(),
): String {
    val millis = parseIsoTimestampMillis(isoTimestamp) ?: return isoTimestamp?.trim().orEmpty()
    val diffMs = (nowMillis - millis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    val locale = moreLocaleFor(language)

    return when {
        minutes < 1L -> strings.notificationsJustNow
        minutes < 60L -> String.format(locale, strings.notificationsMinutesAgoFormat, minutes)
        hours < 24L -> String.format(locale, strings.notificationsHoursAgoFormat, hours)
        days <= 30L -> String.format(locale, strings.notificationsDaysAgoFormat, days)
        else -> {
            val fmt = SimpleDateFormat("d MMM yyyy", locale).apply {
                timeZone = TimeZone.getDefault()
            }
            fmt.format(Date(millis))
        }
    }
}

fun formatShortDate(
    rawDate: String?,
    language: AppLanguage,
): String? {
    val trimmed = rawDate?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val millis = parseIsoTimestampMillis(trimmed) ?: return trimmed
    val fmt = SimpleDateFormat("d MMM yyyy", moreLocaleFor(language)).apply {
        timeZone = TimeZone.getDefault()
    }
    return fmt.format(Date(millis))
}

data class FinancialYearOption(
    val startYear: Int,
) {
    /** Display label such as "2025-26". */
    val label: String
        get() {
            val endTwoDigits = (startYear + 1) % 100
            return String.format(Locale.US, "%04d-%02d", startYear, endTwoDigits)
        }

    /** April 1 of startYear in YYYY-MM-DD. */
    val startDateIso: String
        get() = String.format(Locale.US, "%04d-04-01", startYear)

    /** March 31 of startYear + 1 in YYYY-MM-DD. */
    val endDateIso: String
        get() = String.format(Locale.US, "%04d-03-31", startYear + 1)

    companion object {
        fun recentOptions(count: Int = 6): List<FinancialYearOption> {
            val cal = Calendar.getInstance()
            val year = cal.get(Calendar.YEAR)
            val monthOneBased = cal.get(Calendar.MONTH) + 1
            val currentFyStart = if (monthOneBased >= 4) year else year - 1
            return (0 until count).map { offset -> FinancialYearOption(currentFyStart - offset) }
        }
    }
}

fun safeProgressFraction(current: Double, target: Double): Float {
    if (target <= 0.0 || current <= 0.0) return 0f
    return (current / target).coerceIn(0.0, 1.0).toFloat()
}

fun progressPercentText(current: Double, target: Double): String {
    if (target <= 0.0 || current <= 0.0) return "0%"
    val pct = floor((current / target) * 100.0).toInt().coerceIn(0, 999)
    return "$pct%"
}

private fun moreLocaleFor(language: AppLanguage): Locale = when (language) {
    AppLanguage.GUJARATI -> Locale("gu", "IN")
    AppLanguage.ENGLISH -> Locale.ENGLISH
}
