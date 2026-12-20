package com.example.feature.events.invitation

import com.example.core.i18n.stringsFor
import com.example.core.preferences.AppLanguage
import com.example.feature.events.EventCategory
import com.example.feature.events.EventDetail
import com.example.feature.events.formatEventDateTimeRange
import com.example.feature.events.parseIsoTimestampMillis
import java.util.Calendar
import java.util.TimeZone

const val INVITATION_FOOTER_TEXT = "Shared via Ajmeri Community App"
const val INVITATION_LOGICAL_WIDTH = 540
const val INVITATION_LOGICAL_HEIGHT = 675
const val INVITATION_RENDER_SCALE = 2
const val INVITATION_OUTPUT_WIDTH_PX = INVITATION_LOGICAL_WIDTH * INVITATION_RENDER_SCALE // 1080
const val INVITATION_OUTPUT_HEIGHT_PX = INVITATION_LOGICAL_HEIGHT * INVITATION_RENDER_SCALE // 1350

enum class InvitationTemplate(
    val id: String,
    val displayName: String,
    val bgTopArgb: Int,
    val bgBottomArgb: Int,
    val innerSurfaceArgb: Int,
    val accentArgb: Int,
    val accentSoftArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int,
    val isLightInner: Boolean,
) {
    ISLAMIC_GREEN_GOLD(
        id = "islamic_green_gold",
        displayName = "Islamic Green & Gold",
        bgTopArgb = 0xFF0A3A2B.toInt(),
        bgBottomArgb = 0xFF135440.toInt(),
        innerSurfaceArgb = 0xFF0E4735.toInt(),
        accentArgb = 0xFFD9B45A.toInt(),
        accentSoftArgb = 0x55D9B45A,
        primaryTextArgb = 0xFFFFF8E8.toInt(),
        secondaryTextArgb = 0xFFE3D5AE.toInt(),
        isLightInner = false,
    ),
    MADINA_MAROON_CREAM(
        id = "madina_maroon_cream",
        displayName = "Madina Maroon & Cream",
        bgTopArgb = 0xFF5D1628.toInt(),
        bgBottomArgb = 0xFF3E0D1B.toInt(),
        innerSurfaceArgb = 0xFFFBF4E6.toInt(),
        accentArgb = 0xFFB88A3B.toInt(),
        accentSoftArgb = 0x44B88A3B,
        primaryTextArgb = 0xFF471120.toInt(),
        secondaryTextArgb = 0xFF6E4B3E.toInt(),
        isLightInner = true,
    ),
    ARABESQUE_NAVY_GOLD(
        id = "arabesque_navy_gold",
        displayName = "Arabesque Navy & Gold",
        bgTopArgb = 0xFF0D1E3A.toInt(),
        bgBottomArgb = 0xFF193560.toInt(),
        innerSurfaceArgb = 0xFF112649.toInt(),
        accentArgb = 0xFFE5C168.toInt(),
        accentSoftArgb = 0x50E5C168,
        primaryTextArgb = 0xFFFDF8EB.toInt(),
        secondaryTextArgb = 0xFFD2DCEB.toInt(),
        isLightInner = false,
    ),
    MASJID_IVORY_TEAL(
        id = "masjid_ivory_teal",
        displayName = "Masjid Ivory & Teal",
        bgTopArgb = 0xFFF8F4EC.toInt(),
        bgBottomArgb = 0xFFEDE6D6.toInt(),
        innerSurfaceArgb = 0xFFFCF9F3.toInt(),
        accentArgb = 0xFF0E5363.toInt(),
        accentSoftArgb = 0x380E5363,
        primaryTextArgb = 0xFF0E3D48.toInt(),
        secondaryTextArgb = 0xFF466066.toInt(),
        isLightInner = true,
    ),
}

fun suggestedInvitationTemplate(category: EventCategory?): InvitationTemplate = when (category) {
    EventCategory.BESANU, EventCategory.DEATH_ANNOUNCEMENT -> InvitationTemplate.MASJID_IVORY_TEAL
    EventCategory.WEDDING -> InvitationTemplate.MADINA_MAROON_CREAM
    EventCategory.ENGAGEMENT -> InvitationTemplate.ARABESQUE_NAVY_GOLD
    EventCategory.RELIGIOUS, EventCategory.BIRTH, EventCategory.OTHER, EventCategory.ALL, null ->
        InvitationTemplate.ISLAMIC_GREEN_GOLD
}

fun defaultInvitationGreeting(
    language: AppLanguage,
    category: EventCategory?,
): String {
    val isSolemn = category == EventCategory.BESANU || category == EventCategory.DEATH_ANNOUNCEMENT
    return when (language) {
        AppLanguage.GUJARATI -> if (isSolemn) {
            "Assalamu Alaikum · અસ્સલામુ અલૈકુમ"
        } else {
            "Assalamu Alaikum · અસ્સલામુ અલૈકુમ વ રહમતુલ્લાહિ વ બરકાતુહ"
        }
        AppLanguage.ENGLISH -> if (isSolemn) {
            "Assalamu Alaikum"
        } else {
            "Assalamu Alaikum wa Rahmatullahi wa Barakatuh"
        }
    }
}

fun invitationCategoryLabel(
    category: EventCategory?,
    language: AppLanguage,
): String? {
    val resolved = category?.takeUnless { it == EventCategory.ALL } ?: return null
    return resolved.label(stringsFor(language))
}

data class InvitationCardData(
    val template: InvitationTemplate,
    val cardLanguage: AppLanguage,
    val title: String,
    val categoryLabel: String?,
    val dateTimeLine: String?,
    val hijriDateLine: String?,
    val venue: String?,
    val address: String?,
    val hostName: String?,
    val greeting: String,
    val footer: String = INVITATION_FOOTER_TEXT,
    val isSolemn: Boolean = false,
)

fun buildInvitationCardData(
    detail: EventDetail,
    template: InvitationTemplate,
    cardLanguage: AppLanguage,
    hostName: String,
    greeting: String,
    showHijriDate: Boolean,
    hijriDateOverride: String? = null,
    timeZone: TimeZone = TimeZone.getDefault(),
): InvitationCardData {
    val category = EventCategory.fromRpcValue(detail.category)
    val isSolemn = category == EventCategory.BESANU || category == EventCategory.DEATH_ANNOUNCEMENT
    val cleanGreeting = greeting.trim().ifEmpty { defaultInvitationGreeting(cardLanguage, category) }
    val resolvedHijri = if (showHijriDate) {
        hijriDateOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: approximateHijriDate(detail.startAt, cardLanguage, timeZone)
    } else {
        null
    }
    return InvitationCardData(
        template = template,
        cardLanguage = cardLanguage,
        title = detail.displayTitle(cardLanguage),
        categoryLabel = invitationCategoryLabel(category, cardLanguage),
        dateTimeLine = formatEventDateTimeRange(detail.startAt, detail.endAt, cardLanguage, timeZone),
        hijriDateLine = resolvedHijri,
        venue = detail.displayVenue(cardLanguage),
        address = detail.displayAddress(cardLanguage),
        hostName = hostName.trim().takeIf { it.isNotEmpty() },
        greeting = cleanGreeting,
        footer = INVITATION_FOOTER_TEXT,
        isSolemn = isSolemn,
    )
}

/**
 * Builds the share-sheet caption for an invitation PNG.
 * Always begins with "Assalamu Alaikum" as required.
 */
fun buildInvitationShareCaption(data: InvitationCardData): String = buildString {
    val greetingLine = if (data.greeting.startsWith("Assalamu Alaikum", ignoreCase = true)) {
        data.greeting.trim()
    } else {
        "Assalamu Alaikum" + if (data.greeting.isNotBlank()) " — ${data.greeting.trim()}" else ""
    }
    append(greetingLine)
    append("\n\n")
    append(data.title)
    data.categoryLabel?.takeIf { it.isNotBlank() }?.let {
        append("\n")
        append(it)
    }
    data.dateTimeLine?.takeIf { it.isNotBlank() }?.let {
        append("\n")
        append(it)
    }
    data.hijriDateLine?.takeIf { it.isNotBlank() }?.let {
        append("\n")
        append(it)
    }
    data.venue?.takeIf { it.isNotBlank() }?.let {
        append("\n")
        append(it)
    }
    data.hostName?.takeIf { it.isNotBlank() }?.let { host ->
        append("\n")
        append(
            when (data.cardLanguage) {
                AppLanguage.GUJARATI -> "આમંત્રક: $host"
                AppLanguage.ENGLISH -> "Hosted by: $host"
            },
        )
    }
    append("\n\n")
    append(INVITATION_FOOTER_TEXT)
}

data class HijriDateParts(
    val day: Int,
    val month: Int, // 1..12
    val year: Int,
)

private val HIJRI_MONTHS_EN = listOf(
    "Muharram",
    "Safar",
    "Rabi' al-Awwal",
    "Rabi' al-Thani",
    "Jumada al-Awwal",
    "Jumada al-Thani",
    "Rajab",
    "Sha'ban",
    "Ramadan",
    "Shawwal",
    "Dhu al-Qi'dah",
    "Dhu al-Hijjah",
)

private val HIJRI_MONTHS_GU = listOf(
    "મોહરમ",
    "સફર",
    "રબીઉલ અવ્વલ",
    "રબીઉલ આખર",
    "જમાદિઉલ અવ્વલ",
    "જમાદિઉલ આખર",
    "રજબ",
    "શાબાન",
    "રમઝાન",
    "શવ્વાલ",
    "ઝીકાદ",
    "ઝિલ્હજ્જ",
)

/**
 * Pure-Kotlin Kuwaiti / tabular Gregorian-to-Hijri approximation (API 24+ safe, zero dependencies).
 * Moon-sighting can differ by +/- 1 day, so formatted output explicitly marks it approximate.
 */
fun gregorianToApproximateHijri(year: Int, month: Int, day: Int): HijriDateParts {
    var m = month
    var y = year
    if (m < 3) {
        y -= 1
        m += 12
    }
    val a = y / 100
    val b = 2 - a + (a / 4)
    val jd = (365.25 * (y + 4716)).toLong() + (30.6001 * (m + 1)).toLong() + day + b - 1524

    val l0 = jd - 1948440L + 10632L
    val n = (l0 - 1L) / 10631L
    var l = l0 - 10631L * n + 354L
    val j = ((10985L - l) / 5316L) * ((50L * l) / 17719L) +
        (l / 5670L) * ((43L * l) / 15238L)
    l = l - ((30L - j) / 15L) * ((17719L * j) / 50L) -
        (j / 16L) * ((15238L * j) / 43L) + 29L
    val hMonth = ((24L * l) / 709L).toInt().coerceIn(1, 12)
    val hDay = (l - (709L * hMonth) / 24L).toInt().coerceAtLeast(1)
    val hYear = (30L * n + j - 30L).toInt()
    return HijriDateParts(day = hDay, month = hMonth, year = hYear)
}

fun approximateHijriDate(
    rawIso: String?,
    language: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? {
    val millis = parseIsoTimestampMillis(rawIso) ?: return null
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
    val parts = gregorianToApproximateHijri(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
    )
    return when (language) {
        AppLanguage.GUJARATI -> "આશરે ${parts.day} ${HIJRI_MONTHS_GU[parts.month - 1]} ${parts.year} હિજરી"
        AppLanguage.ENGLISH -> "Approx. ${parts.day} ${HIJRI_MONTHS_EN[parts.month - 1]} ${parts.year} AH"
    }
}
