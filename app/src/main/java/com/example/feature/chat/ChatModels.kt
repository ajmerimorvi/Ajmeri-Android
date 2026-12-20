package com.example.feature.chat

import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.PhotoUploadErrorKind
import com.example.core.media.PhotoUploadException
import com.example.core.media.isAllowedPhotoMimeType
import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// --- Tables, channels & RPCs (matching migrations 0089, 0089b, 0090 & chatService.ts) ---

const val TABLE_CHAT_CHANNELS = "chat_channels"
const val TABLE_CHAT_MESSAGES = "chat_messages"
const val TABLE_CHAT_REACTIONS = "chat_message_reactions"
const val TABLE_CHAT_READS = "chat_channel_reads"
const val TABLE_CHAT_REPORTS = "chat_reports"
const val TABLE_CHAT_USER_MUTES = "chat_user_mutes"
const val TABLE_CHAT_AUDIT_LOGS = "chat_audit_logs"
const val TABLE_PROFILES = "profiles"

const val RPC_CHAT_WRITE_AUDIT = "chat_write_audit"
const val RPC_CHAT_ENQUEUE_ANNOUNCEMENT_PUSH = "chat_enqueue_announcement_push"
const val RPC_RESOLVE_MY_PERSON_ID = "business_resolve_my_person_id"

const val CHANNEL_ANNOUNCEMENTS = "announcements"
const val CHANNEL_GENERAL = "general"

const val POST_PERM_ADMIN_ONLY = "admin_only"
const val POST_PERM_ALL_MEMBERS = "all_members"

const val MSG_TYPE_TEXT = "text"
const val MSG_TYPE_VOICE = "voice"
const val MSG_TYPE_IMAGE = "image"
const val MSG_TYPE_URGENT_NOTICE = "urgent_notice"

const val NOTICE_STATUS_ACTIVE = "active"
const val NOTICE_STATUS_RESOLVED = "resolved"
const val NOTICE_STATUS_EXPIRED = "expired"

const val REPORT_STATUS_PENDING = "pending"
const val REPORT_STATUS_REVIEWED = "reviewed"
const val REPORT_STATUS_DISMISSED = "dismissed"

const val CHAT_TEXT_MAX_LENGTH = 2000
const val CHAT_EDIT_WINDOW_MS = 15L * 60L * 1000L
const val CHAT_VOICE_MAX_SEC = 60
const val CHAT_VOICE_MAX_BYTES = 1L * 1024L * 1024L
const val CHAT_IMAGE_MAX_BYTES = 5L * 1024L * 1024L
const val CHAT_PAGE_LIMIT = 50L

val CHAT_SLOW_MODE_OPTIONS = listOf(0, 15, 30, 60)
val CHAT_REACTION_EMOJIS = listOf("👍", "🤲", "❤️", "🙏", "🎉", "😢")
val BLOOD_GROUP_OPTIONS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

// --- Domain models (exact mirror of src/modules/chat/types.ts) ---

enum class UrgentNoticeCategory(val dbValue: String) {
    MAYYAT("mayyat"),
    ZIYARAT_CHEHLUM("ziyarat_chehlum"),
    SAMAJ_MEETING("samaj_meeting"),
    BLOOD_URGENT("blood_urgent"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        MAYYAT -> strings.chatNoticeCatMayyat
        ZIYARAT_CHEHLUM -> strings.chatNoticeCatZiyarat
        SAMAJ_MEETING -> strings.chatNoticeCatMeeting
        BLOOD_URGENT -> strings.chatNoticeCatBlood
    }

    companion object {
        fun fromDb(raw: String?): UrgentNoticeCategory =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: MAYYAT
    }
}

@Serializable
data class UrgentNoticePayload(
    val category: String = UrgentNoticeCategory.MAYYAT.dbValue,
    @SerialName("show_contact_phone") val showContactPhone: Boolean = false,
    @SerialName("contact_phone") val contactPhone: String? = null,
    @SerialName("contact_label") val contactLabel: String? = null,
    @SerialName("map_url") val mapUrl: String? = null,
    @SerialName("note_gu") val noteGu: String? = null,
    @SerialName("note_en") val noteEn: String? = null,

    // mayyat
    @SerialName("deceased_name") val deceasedName: String? = null,
    @SerialName("deceased_person_id") val deceasedPersonId: String? = null,
    val age: Int? = null,
    @SerialName("father_or_husband_name") val fatherOrHusbandName: String? = null,
    @SerialName("area_or_village") val areaOrVillage: String? = null,
    @SerialName("janaza_time") val janazaTime: String? = null,
    @SerialName("janaza_namaz_preset") val janazaNamazPreset: String? = null,
    val kabrastan: String? = null,
    @SerialName("home_address") val homeAddress: String? = null,

    // ziyarat_chehlum
    @SerialName("marhum_name") val marhumName: String? = null,
    @SerialName("event_subtype") val eventSubtype: String? = null,
    @SerialName("event_date") val eventDate: String? = null,
    @SerialName("time_window") val timeWindow: String? = null,
    val venue: String? = null,

    // samaj_meeting
    @SerialName("meeting_title") val meetingTitle: String? = null,
    val agenda: String? = null,
    @SerialName("target_audience") val targetAudience: String? = null,
    @SerialName("meeting_date") val meetingDate: String? = null,
    @SerialName("meeting_time") val meetingTime: String? = null,

    // blood_urgent
    @SerialName("patient_name") val patientName: String? = null,
    @SerialName("blood_group") val bloodGroup: String? = null,
    @SerialName("hospital_name") val hospitalName: String? = null,
    @SerialName("hospital_city") val hospitalCity: String? = null,
    @SerialName("units_required") val unitsRequired: Int? = null,
) {
    val categoryEnum: UrgentNoticeCategory
        get() = UrgentNoticeCategory.fromDb(category)

    fun toJsonObject(): JsonObject = buildJsonObject {
        put("category", category)
        put("show_contact_phone", showContactPhone)
        contactPhone?.trim()?.takeIf { it.isNotEmpty() && showContactPhone }?.let { put("contact_phone", it) }
        contactLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { put("contact_label", it) }
        mapUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { put("map_url", it) }
        noteGu?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note_gu", it) }
        noteEn?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note_en", it) }

        when (categoryEnum) {
            UrgentNoticeCategory.MAYYAT -> {
                deceasedName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("deceased_name", it) }
                deceasedPersonId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("deceased_person_id", it) }
                age?.let { put("age", it) }
                fatherOrHusbandName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("father_or_husband_name", it) }
                areaOrVillage?.trim()?.takeIf { it.isNotEmpty() }?.let { put("area_or_village", it) }
                janazaTime?.trim()?.takeIf { it.isNotEmpty() }?.let { put("janaza_time", it) }
                janazaNamazPreset?.trim()?.takeIf { it.isNotEmpty() }?.let { put("janaza_namaz_preset", it) }
                kabrastan?.trim()?.takeIf { it.isNotEmpty() }?.let { put("kabrastan", it) }
                homeAddress?.trim()?.takeIf { it.isNotEmpty() }?.let { put("home_address", it) }
            }
            UrgentNoticeCategory.ZIYARAT_CHEHLUM -> {
                marhumName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("marhum_name", it) }
                eventSubtype?.trim()?.takeIf { it.isNotEmpty() }?.let { put("event_subtype", it) }
                eventDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("event_date", it) }
                timeWindow?.trim()?.takeIf { it.isNotEmpty() }?.let { put("time_window", it) }
                venue?.trim()?.takeIf { it.isNotEmpty() }?.let { put("venue", it) }
            }
            UrgentNoticeCategory.SAMAJ_MEETING -> {
                meetingTitle?.trim()?.takeIf { it.isNotEmpty() }?.let { put("meeting_title", it) }
                agenda?.trim()?.takeIf { it.isNotEmpty() }?.let { put("agenda", it) }
                targetAudience?.trim()?.takeIf { it.isNotEmpty() }?.let { put("target_audience", it) }
                meetingDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("meeting_date", it) }
                meetingTime?.trim()?.takeIf { it.isNotEmpty() }?.let { put("meeting_time", it) }
            }
            UrgentNoticeCategory.BLOOD_URGENT -> {
                patientName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("patient_name", it) }
                bloodGroup?.trim()?.takeIf { it.isNotEmpty() }?.let { put("blood_group", it) }
                hospitalName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("hospital_name", it) }
                hospitalCity?.trim()?.takeIf { it.isNotEmpty() }?.let { put("hospital_city", it) }
                unitsRequired?.let { put("units_required", it) }
            }
        }
    }
}

data class ChatChannel(
    val id: String,
    val slug: String = id,
    val titleGu: String = "",
    val titleEn: String = "",
    val descriptionGu: String = "",
    val descriptionEn: String = "",
    val postPermission: String = POST_PERM_ALL_MEMBERS,
    val slowModeSeconds: Int = 0,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: String = "",
) {
    val isAdminOnly: Boolean
        get() = postPermission.equals(POST_PERM_ADMIN_ONLY, ignoreCase = true)

    fun titleFor(language: AppLanguage, strings: AppStrings): String = when (language) {
        AppLanguage.GUJARATI -> titleGu.ifBlank {
            if (id == CHANNEL_ANNOUNCEMENTS) strings.chatChannelAnnouncements else strings.chatChannelGeneral
        }
        AppLanguage.ENGLISH -> titleEn.ifBlank {
            if (id == CHANNEL_ANNOUNCEMENTS) strings.chatChannelAnnouncements else strings.chatChannelGeneral
        }
    }
}

data class ChatChannelUnread(
    val channel: ChatChannel,
    val unreadCount: Int = 0,
    val lastReadAt: String? = null,
)

data class ChatReactionSummary(
    val emoji: String,
    val count: Int,
    val reactedByMe: Boolean,
)

data class ChatReplyPreview(
    val id: String,
    val content: String,
    val senderDisplayName: String,
    val messageType: String,
)

data class ChatMessageWithSender(
    val id: String,
    val channelId: String,
    val senderAuthId: String,
    val senderPersonId: String? = null,
    val messageType: String = MSG_TYPE_TEXT,
    val content: String = "",
    val mediaUrl: String? = null,
    val mediaDurationSec: Int? = null,
    val noticePayload: UrgentNoticePayload? = null,
    val noticeStatus: String = NOTICE_STATUS_ACTIVE,
    val expiresAt: String? = null,
    val replyToId: String? = null,
    val isPinned: Boolean = false,
    val isDeleted: Boolean = false,
    val editedAt: String? = null,
    val createdAt: String = "",
    val senderDisplayName: String = "Member",
    val senderPersonCode: String? = null,
    val senderArea: String? = null,
    val senderIsAdmin: Boolean = false,
    val replyPreview: ChatReplyPreview? = null,
    val reactionSummary: List<ChatReactionSummary> = emptyList(),
)

data class ChatReport(
    val id: String,
    val messageId: String,
    val reportedBy: String,
    val reason: String,
    val status: String,
    val reviewedBy: String? = null,
    val createdAt: String = "",
)

data class ChatUserMute(
    val userId: String,
    val mutedUntil: String,
    val reason: String = "",
    val mutedBy: String = "",
    val createdAt: String = "",
) {
    fun isCurrentlyActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val untilMs = parseIsoTimestampMillis(mutedUntil) ?: return false
        return untilMs > nowEpochMs
    }
}

data class SendMessagePayload(
    val channelId: String,
    val messageType: String = MSG_TYPE_TEXT,
    val content: String,
    val mediaUrl: String? = null,
    val mediaDurationSec: Int? = null,
    val noticePayload: UrgentNoticePayload? = null,
    val noticeStatus: String = NOTICE_STATUS_ACTIVE,
    val expiresAt: String? = null,
    val replyToId: String? = null,
    val senderPersonId: String? = null,
)

data class AdminUrgentNoticeUpdate(
    val noticePayload: UrgentNoticePayload? = null,
    val noticeStatus: String? = null,
    val content: String? = null,
    val expiresAt: String? = null,
)

// --- Validation errors & pure rules (tested by Step8ChatLogicTest) ---

enum class ChatImageValidationError {
    INVALID_TYPE,
    TOO_LARGE,
}

enum class ChatVoiceValidationError {
    INVALID_DURATION,
    TOO_LARGE,
}

fun validateChatImage(
    mimeType: String?,
    sizeBytes: Long,
    maxBytes: Long = CHAT_IMAGE_MAX_BYTES,
): ChatImageValidationError? {
    if (!isAllowedPhotoMimeType(mimeType)) {
        return ChatImageValidationError.INVALID_TYPE
    }
    if (sizeBytes < 0L || sizeBytes > maxBytes) {
        return ChatImageValidationError.TOO_LARGE
    }
    return null
}

fun validateChatVoice(
    sizeBytes: Long,
    durationSec: Int,
    maxBytes: Long = CHAT_VOICE_MAX_BYTES,
    maxDurationSec: Int = CHAT_VOICE_MAX_SEC,
): ChatVoiceValidationError? {
    if (durationSec <= 0 || durationSec > maxDurationSec) {
        return ChatVoiceValidationError.INVALID_DURATION
    }
    if (sizeBytes <= 0L || sizeBytes > maxBytes) {
        return ChatVoiceValidationError.TOO_LARGE
    }
    return null
}

fun clampVoiceDurationSec(durationSec: Int): Int =
    durationSec.coerceIn(0, CHAT_VOICE_MAX_SEC)

/**
 * Checks whether a message timestamp is still within the 15-minute own-text edit window.
 */
fun isWithinEditWindow(
    createdAtIso: String?,
    nowEpochMs: Long = System.currentTimeMillis(),
): Boolean {
    val createdMs = parseIsoTimestampMillis(createdAtIso) ?: return false
    val elapsed = nowEpochMs - createdMs
    return elapsed in 0L..CHAT_EDIT_WINDOW_MS
}

fun canEditOwnMessage(
    message: ChatMessageWithSender,
    myUserId: String?,
    nowEpochMs: Long = System.currentTimeMillis(),
): Boolean = !myUserId.isNullOrBlank() &&
    message.senderAuthId == myUserId &&
    !message.isDeleted &&
    message.messageType == MSG_TYPE_TEXT &&
    isWithinEditWindow(message.createdAt, nowEpochMs)

fun isUrgentNoticeExpired(
    noticeStatus: String,
    expiresAtIso: String?,
    nowEpochMs: Long = System.currentTimeMillis(),
): Boolean {
    if (noticeStatus.equals(NOTICE_STATUS_EXPIRED, ignoreCase = true)) return true
    val expiresMs = parseIsoTimestampMillis(expiresAtIso) ?: return false
    return expiresMs <= nowEpochMs
}

/**
 * Privacy rule: a phone number and Call button appear ONLY when explicit consent
 * (`show_contact_phone == true`) was given AND the notice is still active (neither resolved nor expired).
 */
fun shouldShowUrgentNoticePhone(
    payload: UrgentNoticePayload?,
    noticeStatus: String,
    expiresAtIso: String?,
    nowEpochMs: Long = System.currentTimeMillis(),
): Boolean {
    if (payload == null) return false
    if (!payload.showContactPhone) return false
    if (payload.contactPhone.isNullOrBlank()) return false
    if (!noticeStatus.equals(NOTICE_STATUS_ACTIVE, ignoreCase = true)) return false
    if (isUrgentNoticeExpired(noticeStatus, expiresAtIso, nowEpochMs)) return false
    return true
}

fun totalUnreadBadgeCount(channels: List<ChatChannelUnread>): Int =
    channels.sumOf { it.unreadCount.coerceAtLeast(0) }

fun buildSenderDisplayName(
    firstNameGu: String? = null,
    lastNameGu: String? = null,
    firstNameEn: String? = null,
    lastNameEn: String? = null,
    profileDisplayName: String? = null,
    fallback: String = "Member",
): String {
    val gu = listOfNotNull(firstNameGu?.trim()?.takeIf { it.isNotEmpty() }, lastNameGu?.trim()?.takeIf { it.isNotEmpty() })
        .joinToString(" ")
    if (gu.isNotEmpty()) return gu
    val en = listOfNotNull(firstNameEn?.trim()?.takeIf { it.isNotEmpty() }, lastNameEn?.trim()?.takeIf { it.isNotEmpty() })
        .joinToString(" ")
    if (en.isNotEmpty()) return en
    return profileDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
}

fun buildUrgentNoticeSummaryText(
    payload: UrgentNoticePayload,
    language: AppLanguage,
): String {
    val headline = when (payload.categoryEnum) {
        UrgentNoticeCategory.MAYYAT -> listOfNotNull(
            if (language == AppLanguage.GUJARATI) "મૈયત / જનાઝા" else "Mayyat / Janaza",
            payload.deceasedName?.takeIf { it.isNotBlank() },
            payload.areaOrVillage?.takeIf { it.isNotBlank() },
        ).joinToString(" — ")
        UrgentNoticeCategory.ZIYARAT_CHEHLUM -> listOfNotNull(
            if (payload.eventSubtype.equals("chehlum", ignoreCase = true)) {
                if (language == AppLanguage.GUJARATI) "ચહેલુમ" else "Chehlum"
            } else {
                if (language == AppLanguage.GUJARATI) "ઝિયારત" else "Ziyarat"
            },
            payload.marhumName?.takeIf { it.isNotBlank() },
            payload.eventDate?.takeIf { it.isNotBlank() },
        ).joinToString(" — ")
        UrgentNoticeCategory.SAMAJ_MEETING -> listOfNotNull(
            if (language == AppLanguage.GUJARATI) "સમાજ મીટિંગ" else "Samaj Meeting",
            payload.meetingTitle?.takeIf { it.isNotBlank() },
            payload.meetingDate?.takeIf { it.isNotBlank() },
        ).joinToString(" — ")
        UrgentNoticeCategory.BLOOD_URGENT -> listOfNotNull(
            if (language == AppLanguage.GUJARATI) "તાત્કાલિક રક્તદાન" else "Urgent Blood",
            payload.bloodGroup?.takeIf { it.isNotBlank() },
            payload.hospitalName?.takeIf { it.isNotBlank() },
            payload.hospitalCity?.takeIf { it.isNotBlank() },
        ).joinToString(" — ")
    }
    return headline.take(240)
}

fun formatDurationLabel(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun sanitizeDialablePhone(raw: String?): String? {
    val digits = raw?.filter { it.isDigit() || it == '+' }.orEmpty()
    return digits.takeIf { it.count { c -> c.isDigit() } >= 7 }
}

fun isValidHttpsMapUrl(raw: String?): Boolean {
    val trimmed = raw?.trim() ?: return false
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    return runCatching {
        val uri = java.net.URI(trimmed)
        !uri.host.isNullOrBlank() && uri.host.contains('.')
    }.getOrDefault(false)
}

/**
 * MinSDK-24-compatible ISO-8601 UTC timestamp parser.
 * Handles Postgres formats with microseconds, milliseconds, `+00:00`, `+00`, or trailing `Z`.
 */
fun parseIsoTimestampMillis(raw: String?): Long? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val normalized = trimmed
        .replace(Regex("""(\.\d{3})\d+"""), "$1")
        .replace(Regex("""\+(\d{2}):(\d{2})$"""), "+$1$2")
        .replace(Regex("""-(\d{2}):(\d{2})$"""), "-$1$2")
        .replace(Regex("""([+-]\d{2})$"""), "$100")
        .replace("Z", "+0000")
        .replace(" ", "T")

    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
    )
    for (pattern in patterns) {
        val sdf = SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val parsed = runCatching { sdf.parse(normalized)?.time }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

fun currentUtcIsoTimestamp(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date())
}

fun formatShortTime(iso: String?): String {
    val ms = parseIsoTimestampMillis(iso) ?: return ""
    val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return formatter.format(Date(ms))
}

fun formatShortDateTime(iso: String?): String {
    val ms = parseIsoTimestampMillis(iso) ?: return iso.orEmpty()
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return formatter.format(Date(ms))
}

/**
 * Translates Supabase / RLS / trigger / ImageKit errors into clean bilingual text.
 * Never exposes raw SQL dumps or secrets.
 */
fun formatChatError(error: Throwable, strings: AppStrings): String {
    if (error is PhotoUploadException) {
        return when (error.kind) {
            PhotoUploadErrorKind.INVALID_TYPE -> strings.chatErrImageType
            PhotoUploadErrorKind.TOO_LARGE -> strings.chatErrImageTooLarge
            PhotoUploadErrorKind.UNAVAILABLE -> strings.chatErrImageKitUnavailable
            PhotoUploadErrorKind.SIGN_IN_REQUIRED -> strings.chatErrActiveMemberRequired
            PhotoUploadErrorKind.ADMIN_ONLY -> strings.chatErrAdminOnly
            PhotoUploadErrorKind.UPLOAD_FAILED -> error.cleanServerMessage ?: strings.chatErrImageKitUnavailable
        }
    }
    val raw = formatCleanSupabaseError(error)
    val lower = raw.lowercase(Locale.US)
    return when {
        lower.contains("suspended") || lower.contains("deactivated") -> strings.chatErrAccountSuspended
        lower.contains("active membership required") -> strings.chatErrActiveMemberRequired
        lower.contains("you are muted") || lower.contains("muted and cannot post") -> strings.chatErrMuted
        lower.contains("slow mode") -> {
            val sec = Regex("""(\d+)\s*second""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (sec != null) String.format(Locale.getDefault(), strings.chatSlowModeCountdownFormat, sec)
            else strings.chatErrSlowMode
        }
        lower.contains("edit window") || lower.contains("15 minutes") -> strings.chatErrEditWindowExpired
        lower.contains("only admins can post") || lower.contains("admin access required") -> strings.chatErrAdminOnly
        lower.contains("only edit your own") -> strings.chatErrOnlyOwnMessages
        lower.contains("only text messages can be edited") -> strings.chatErrTextOnlyEdit
        lower.contains("imagekit") -> strings.chatErrImageKitUnavailable
        lower.contains("voice note must be 60 seconds") -> strings.chatErrVoiceDuration
        lower.isBlank() || lower.contains("sql") || lower.contains("postgres") || lower.contains("syntax error") ->
            strings.chatErrGeneric
        else -> raw
    }
}

// --- JSON parsers ---

private fun JsonObject.str(key: String): String? {
    val elem = this[key]
    return if (elem is JsonPrimitive && elem !is JsonNull) {
        elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    } else null
}

private fun JsonObject.bool(key: String): Boolean {
    val prim = this[key] as? JsonPrimitive ?: return false
    return prim.booleanOrNull ?: prim.contentOrNull.equals("true", ignoreCase = true)
}

private fun JsonObject.intVal(key: String): Int? {
    val prim = this[key] as? JsonPrimitive ?: return null
    return prim.intOrNull ?: prim.contentOrNull?.trim()?.toIntOrNull()
}

fun parseChatChannel(obj: JsonObject): ChatChannel = ChatChannel(
    id = obj.str("id").orEmpty(),
    slug = obj.str("slug") ?: obj.str("id").orEmpty(),
    titleGu = obj.str("title_gu").orEmpty(),
    titleEn = obj.str("title_en").orEmpty(),
    descriptionGu = obj.str("description_gu").orEmpty(),
    descriptionEn = obj.str("description_en").orEmpty(),
    postPermission = obj.str("post_permission") ?: POST_PERM_ALL_MEMBERS,
    slowModeSeconds = obj.intVal("slow_mode_seconds") ?: 0,
    isActive = (obj["is_active"] as? JsonPrimitive)?.booleanOrNull ?: true,
    sortOrder = obj.intVal("sort_order") ?: 0,
    createdAt = obj.str("created_at").orEmpty(),
)

fun parseUrgentNoticePayload(elem: JsonElement?): UrgentNoticePayload? {
    val obj = elem as? JsonObject ?: return null
    val category = obj.str("category") ?: UrgentNoticeCategory.MAYYAT.dbValue
    return UrgentNoticePayload(
        category = category,
        showContactPhone = obj.bool("show_contact_phone"),
        contactPhone = obj.str("contact_phone"),
        contactLabel = obj.str("contact_label"),
        mapUrl = obj.str("map_url"),
        noteGu = obj.str("note_gu"),
        noteEn = obj.str("note_en"),
        deceasedName = obj.str("deceased_name"),
        deceasedPersonId = obj.str("deceased_person_id"),
        age = obj.intVal("age"),
        fatherOrHusbandName = obj.str("father_or_husband_name"),
        areaOrVillage = obj.str("area_or_village"),
        janazaTime = obj.str("janaza_time"),
        janazaNamazPreset = obj.str("janaza_namaz_preset"),
        kabrastan = obj.str("kabrastan"),
        homeAddress = obj.str("home_address"),
        marhumName = obj.str("marhum_name"),
        eventSubtype = obj.str("event_subtype"),
        eventDate = obj.str("event_date"),
        timeWindow = obj.str("time_window"),
        venue = obj.str("venue"),
        meetingTitle = obj.str("meeting_title"),
        agenda = obj.str("agenda"),
        targetAudience = obj.str("target_audience"),
        meetingDate = obj.str("meeting_date"),
        meetingTime = obj.str("meeting_time"),
        patientName = obj.str("patient_name"),
        bloodGroup = obj.str("blood_group"),
        hospitalName = obj.str("hospital_name"),
        hospitalCity = obj.str("hospital_city"),
        unitsRequired = obj.intVal("units_required"),
    )
}

fun parseChatMessageWithSender(
    obj: JsonObject,
    myUserId: String?,
    profileMap: Map<String, Pair<String?, String?>>, // userId -> (displayName, role)
    defaultMemberName: String = "Member",
): ChatMessageWithSender {
    val personObj = obj["persons"] as? JsonObject
    val senderAuthId = obj.str("sender_auth_id").orEmpty()
    val profilePair = profileMap[senderAuthId]
    val profileName = profilePair?.first
    val profileRole = profilePair?.second?.lowercase(Locale.US)

    val reactionsArr = obj["chat_message_reactions"] as? JsonArray ?: JsonArray(emptyList())
    val reactionCounts = LinkedHashMap<String, Pair<Int, Boolean>>()
    for (elem in reactionsArr) {
        val rObj = elem as? JsonObject ?: continue
        val emoji = rObj.str("emoji") ?: continue
        val uid = rObj.str("user_id")
        val cur = reactionCounts[emoji] ?: (0 to false)
        reactionCounts[emoji] = (cur.first + 1) to (cur.second || (!myUserId.isNullOrBlank() && uid == myUserId))
    }
    val reactions = reactionCounts.entries.map { (emoji, pair) ->
        ChatReactionSummary(emoji = emoji, count = pair.first, reactedByMe = pair.second)
    }

    val area = personObj?.str("area_label")
        ?: personObj?.str("area")
        ?: personObj?.str("village")

    return ChatMessageWithSender(
        id = obj.str("id").orEmpty(),
        channelId = obj.str("channel_id").orEmpty(),
        senderAuthId = senderAuthId,
        senderPersonId = obj.str("sender_person_id"),
        messageType = obj.str("message_type") ?: MSG_TYPE_TEXT,
        content = obj.str("content").orEmpty(),
        mediaUrl = obj.str("media_url"),
        mediaDurationSec = obj.intVal("media_duration_sec"),
        noticePayload = parseUrgentNoticePayload(obj["notice_payload"]),
        noticeStatus = obj.str("notice_status") ?: NOTICE_STATUS_ACTIVE,
        expiresAt = obj.str("expires_at"),
        replyToId = obj.str("reply_to_id"),
        isPinned = obj.bool("is_pinned"),
        isDeleted = obj.bool("is_deleted"),
        editedAt = obj.str("edited_at"),
        createdAt = obj.str("created_at").orEmpty(),
        senderDisplayName = buildSenderDisplayName(
            firstNameGu = personObj?.str("first_name_gu"),
            lastNameGu = personObj?.str("last_name_gu"),
            firstNameEn = personObj?.str("first_name_en"),
            lastNameEn = personObj?.str("last_name_en"),
            profileDisplayName = profileName,
            fallback = defaultMemberName,
        ),
        senderPersonCode = personObj?.str("person_code"),
        senderArea = area,
        senderIsAdmin = profileRole == "super_admin" || profileRole == "sub_admin",
        reactionSummary = reactions,
    )
}

fun parseChatReport(obj: JsonObject): ChatReport = ChatReport(
    id = obj.str("id").orEmpty(),
    messageId = obj.str("message_id").orEmpty(),
    reportedBy = obj.str("reported_by").orEmpty(),
    reason = obj.str("reason").orEmpty(),
    status = obj.str("status") ?: REPORT_STATUS_PENDING,
    reviewedBy = obj.str("reviewed_by"),
    createdAt = obj.str("created_at").orEmpty(),
)

fun parseChatUserMute(obj: JsonObject): ChatUserMute = ChatUserMute(
    userId = obj.str("user_id").orEmpty(),
    mutedUntil = obj.str("muted_until").orEmpty(),
    reason = obj.str("reason").orEmpty(),
    mutedBy = obj.str("muted_by").orEmpty(),
    createdAt = obj.str("created_at").orEmpty(),
)
