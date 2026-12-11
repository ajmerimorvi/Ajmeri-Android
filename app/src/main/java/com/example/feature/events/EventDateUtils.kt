package com.example.feature.events

import com.example.core.preferences.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

data class CalendarYearMonth(
    val year: Int,
    val month: Int, // 1..12
) {
    fun previousMonth(): CalendarYearMonth = if (month == 1) {
        CalendarYearMonth(year - 1, 12)
    } else {
        CalendarYearMonth(year, month - 1)
    }

    fun nextMonth(): CalendarYearMonth = if (month == 12) {
        CalendarYearMonth(year + 1, 1)
    } else {
        CalendarYearMonth(year, month + 1)
    }

    val daysInMonth: Int
        get() {
            val cal = GregorianCalendar(year, month - 1, 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

    /** 0 = Sunday .. 6 = Saturday */
    val firstDayOfWeekOffset: Int
        get() {
            val cal = GregorianCalendar(year, month - 1, 1)
            return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        }

    fun firstDayIso(timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return formatIsoOffsetTimestamp(cal)
    }

    fun lastDayIso(timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, daysInMonth)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return formatIsoOffsetTimestamp(cal)
    }

    fun displayTitle(language: AppLanguage): String {
        val locale = localeFor(language)
        val cal = GregorianCalendar(year, month - 1, 1)
        val formatter = SimpleDateFormat("MMMM yyyy", locale)
        return formatter.format(cal.time)
    }

    companion object {
        fun current(timeZone: TimeZone = TimeZone.getDefault()): CalendarYearMonth {
            val cal = Calendar.getInstance(timeZone)
            return CalendarYearMonth(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
            )
        }
    }
}

data class CalendarDayKey(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,
) {
    fun displayTitle(language: AppLanguage): String {
        val locale = localeFor(language)
        val cal = GregorianCalendar(year, month - 1, day)
        val formatter = SimpleDateFormat("EEE, d MMM yyyy", locale)
        return formatter.format(cal.time)
    }

    companion object {
        fun today(timeZone: TimeZone = TimeZone.getDefault()): CalendarDayKey {
            val cal = Calendar.getInstance(timeZone)
            return CalendarDayKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun fromMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): CalendarDayKey {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
            return CalendarDayKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }
    }
}

fun weekdayShortLabels(language: AppLanguage): List<String> = when (language) {
    AppLanguage.GUJARATI -> listOf("ર", "સો", "મં", "બુ", "ગુ", "શુ", "શ")
    AppLanguage.ENGLISH -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
}

private val ISO_TIMESTAMP_REGEX = Regex(
    """^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?)?(Z|[+-]\d{2}(?::?\d{2})?)?$""",
)

/**
 * Parses ISO-8601 / Postgres timestamps (e.g. "2026-12-20T18:30:00+00:00",
 * "2026-12-20T18:30:00.123456Z", "2026-12-20 18:30:00+05:30", or "2026-12-20")
 * into UTC epoch milliseconds safely across API 24+.
 */
fun parseIsoTimestampMillis(raw: String?): Long? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val match = ISO_TIMESTAMP_REGEX.matchEntire(trimmed) ?: return null

    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val hour = match.groupValues[4].toIntOrNull() ?: 0
    val minute = match.groupValues[5].toIntOrNull() ?: 0
    val second = match.groupValues[6].toIntOrNull() ?: 0
    val fraction = match.groupValues[7]
    val millis = when {
        fraction.isEmpty() -> 0
        fraction.length >= 3 -> fraction.substring(0, 3).toIntOrNull() ?: 0
        else -> fraction.padEnd(3, '0').toIntOrNull() ?: 0
    }
    val zonePart = match.groupValues[8]

    val tz = when {
        zonePart.isEmpty() -> TimeZone.getDefault()
        zonePart.equals("Z", ignoreCase = true) -> TimeZone.getTimeZone("UTC")
        else -> {
            val normalizedOffset = if (zonePart.length == 3) {
                "$zonePart:00"
            } else if (!zonePart.contains(':') && zonePart.length == 5) {
                "${zonePart.substring(0, 3)}:${zonePart.substring(3)}"
            } else {
                zonePart
            }
            TimeZone.getTimeZone("GMT$normalizedOffset")
        }
    }

    val cal = Calendar.getInstance(tz).apply {
        isLenient = false
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, second)
        set(Calendar.MILLISECOND, millis)
    }

    return runCatching { cal.timeInMillis }.getOrNull()
}

fun formatEventDateTime(
    startAt: String?,
    language: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? {
    val millis = parseIsoTimestampMillis(startAt) ?: return startAt?.trim()?.takeIf { it.isNotEmpty() }
    val locale = localeFor(language)
    val dateFmt = SimpleDateFormat("EEE, d MMM yyyy", locale).apply { this.timeZone = timeZone }
    val timeFmt = SimpleDateFormat("h:mm a", locale).apply { this.timeZone = timeZone }
    val date = Date(millis)
    return "${dateFmt.format(date)} • ${timeFmt.format(date)}"
}

fun formatEventDateTimeRange(
    startAt: String?,
    endAt: String?,
    language: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? {
    val startMillis = parseIsoTimestampMillis(startAt)
        ?: return startAt?.trim()?.takeIf { it.isNotEmpty() }
    val endMillis = parseIsoTimestampMillis(endAt)
    val locale = localeFor(language)
    val dateFmt = SimpleDateFormat("EEE, d MMM yyyy", locale).apply { this.timeZone = timeZone }
    val timeFmt = SimpleDateFormat("h:mm a", locale).apply { this.timeZone = timeZone }

    val startDate = Date(startMillis)
    if (endMillis == null || endMillis <= startMillis) {
        return "${dateFmt.format(startDate)} • ${timeFmt.format(startDate)}"
    }

    val startDay = CalendarDayKey.fromMillis(startMillis, timeZone)
    val endDay = CalendarDayKey.fromMillis(endMillis, timeZone)
    val endDate = Date(endMillis)

    return if (startDay == endDay) {
        "${dateFmt.format(startDate)} • ${timeFmt.format(startDate)} – ${timeFmt.format(endDate)}"
    } else {
        "${dateFmt.format(startDate)}, ${timeFmt.format(startDate)} – ${dateFmt.format(endDate)}, ${timeFmt.format(endDate)}"
    }
}

/**
 * Returns all local calendar days touched by an event inside the target month.
 */
fun eventDaysInMonth(
    startAt: String?,
    endAt: String?,
    targetMonth: CalendarYearMonth,
    timeZone: TimeZone = TimeZone.getDefault(),
): List<CalendarDayKey> {
    val startMillis = parseIsoTimestampMillis(startAt) ?: return emptyList()
    val endMillis = parseIsoTimestampMillis(endAt)?.takeIf { it >= startMillis } ?: startMillis

    val monthStartCal = Calendar.getInstance(timeZone).apply {
        set(targetMonth.year, targetMonth.month - 1, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val monthEndCal = Calendar.getInstance(timeZone).apply {
        set(targetMonth.year, targetMonth.month - 1, targetMonth.daysInMonth, 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
    }

    val clampedStart = maxOf(startMillis, monthStartCal.timeInMillis)
    val clampedEnd = minOf(endMillis, monthEndCal.timeInMillis)
    if (clampedStart > clampedEnd) return emptyList()

    val cursor = Calendar.getInstance(timeZone).apply {
        timeInMillis = clampedStart
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val endDayKey = CalendarDayKey.fromMillis(clampedEnd, timeZone)

    val days = mutableListOf<CalendarDayKey>()
    var guard = 0
    while (guard < 32) {
        val currentKey = CalendarDayKey(
            year = cursor.get(Calendar.YEAR),
            month = cursor.get(Calendar.MONTH) + 1,
            day = cursor.get(Calendar.DAY_OF_MONTH),
        )
        if (currentKey.year == targetMonth.year && currentKey.month == targetMonth.month) {
            days.add(currentKey)
        }
        if (currentKey == endDayKey) break
        cursor.add(Calendar.DAY_OF_MONTH, 1)
        guard++
    }
    return days
}

internal fun formatIsoOffsetTimestamp(cal: Calendar): String {
    val offsetMillis = cal.timeZone.getOffset(cal.timeInMillis)
    val sign = if (offsetMillis >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(offsetMillis) / 60_000
    val offsetHours = absMinutes / 60
    val offsetMins = absMinutes % 60
    return String.format(
        Locale.US,
        "%04d-%02d-%02dT%02d:%02d:%02d%s%02d:%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        cal.get(Calendar.SECOND),
        sign,
        offsetHours,
        offsetMins,
    )
}

data class LocalDateTimeParts(
    val isoDate: String, // yyyy-MM-dd
    val hour: Int,       // 0..23
    val minute: Int,     // 0..59
) {
    fun formattedTime(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

fun localDateTimeToIsoOffset(
    isoDate: String,
    hour: Int,
    minute: Int,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? {
    val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(isoDate.trim()) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val cal = Calendar.getInstance(timeZone).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return formatIsoOffsetTimestamp(cal)
}

fun isoTimestampToLocalParts(
    raw: String?,
    timeZone: TimeZone = TimeZone.getDefault(),
): LocalDateTimeParts? {
    val millis = parseIsoTimestampMillis(raw) ?: return null
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
    val isoDate = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
    return LocalDateTimeParts(
        isoDate = isoDate,
        hour = cal.get(Calendar.HOUR_OF_DAY),
        minute = cal.get(Calendar.MINUTE),
    )
}

private fun localeFor(language: AppLanguage): Locale = when (language) {
    AppLanguage.GUJARATI -> Locale("gu", "IN")
    AppLanguage.ENGLISH -> Locale.ENGLISH
}
