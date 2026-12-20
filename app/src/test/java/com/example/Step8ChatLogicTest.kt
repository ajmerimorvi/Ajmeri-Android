package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.feature.chat.CHANNEL_ANNOUNCEMENTS
import com.example.feature.chat.CHANNEL_GENERAL
import com.example.feature.chat.CHAT_EDIT_WINDOW_MS
import com.example.feature.chat.CHAT_IMAGE_MAX_BYTES
import com.example.feature.chat.CHAT_VOICE_MAX_BYTES
import com.example.feature.chat.CHAT_VOICE_MAX_SEC
import com.example.feature.chat.ChatChannel
import com.example.feature.chat.ChatChannelUnread
import com.example.feature.chat.ChatImageValidationError
import com.example.feature.chat.ChatMessageWithSender
import com.example.feature.chat.ChatVoiceValidationError
import com.example.feature.chat.MSG_TYPE_IMAGE
import com.example.feature.chat.MSG_TYPE_TEXT
import com.example.feature.chat.NOTICE_STATUS_ACTIVE
import com.example.feature.chat.NOTICE_STATUS_EXPIRED
import com.example.feature.chat.NOTICE_STATUS_RESOLVED
import com.example.feature.chat.UrgentNoticePayload
import com.example.feature.chat.buildSenderDisplayName
import com.example.feature.chat.canEditOwnMessage
import com.example.feature.chat.clampVoiceDurationSec
import com.example.feature.chat.formatChatError
import com.example.feature.chat.isWithinEditWindow
import com.example.feature.chat.shouldShowUrgentNoticePhone
import com.example.feature.chat.totalUnreadBadgeCount
import com.example.feature.chat.validateChatImage
import com.example.feature.chat.validateChatVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class Step8ChatLogicTest {

    private fun isoFromEpoch(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }

    @Test
    fun `edit window enforces 15 minutes for own text messages only`() {
        val now = 1_760_000_000_000L
        val within = isoFromEpoch(now - 14 * 60 * 1000L)
        val exactBoundary = isoFromEpoch(now - CHAT_EDIT_WINDOW_MS)
        val expired = isoFromEpoch(now - (15 * 60 * 1000L + 1000L))

        assertTrue(isWithinEditWindow(within, now))
        assertTrue(isWithinEditWindow(exactBoundary, now))
        assertFalse(isWithinEditWindow(expired, now))
        assertFalse(isWithinEditWindow(null, now))
        assertFalse(isWithinEditWindow("not-a-date", now))

        val myTextMsg = ChatMessageWithSender(
            id = "m1",
            channelId = CHANNEL_GENERAL,
            senderAuthId = "user-1",
            messageType = MSG_TYPE_TEXT,
            content = "Hello",
            createdAt = within,
        )
        assertTrue(canEditOwnMessage(myTextMsg, "user-1", now))
        assertFalse(canEditOwnMessage(myTextMsg, "user-2", now))
        assertFalse(canEditOwnMessage(myTextMsg.copy(messageType = MSG_TYPE_IMAGE), "user-1", now))
        assertFalse(canEditOwnMessage(myTextMsg.copy(isDeleted = true), "user-1", now))
        assertFalse(canEditOwnMessage(myTextMsg.copy(createdAt = expired), "user-1", now))
    }

    @Test
    fun `voice duration caps at 60 seconds and validates max size`() {
        assertEquals(0, clampVoiceDurationSec(-5))
        assertEquals(45, clampVoiceDurationSec(45))
        assertEquals(CHAT_VOICE_MAX_SEC, clampVoiceDurationSec(120))

        assertNull(validateChatVoice(sizeBytes = 250_000L, durationSec = 45))
        assertNull(validateChatVoice(sizeBytes = CHAT_VOICE_MAX_BYTES, durationSec = 60))
        assertEquals(
            ChatVoiceValidationError.INVALID_DURATION,
            validateChatVoice(sizeBytes = 100_000L, durationSec = 0),
        )
        assertEquals(
            ChatVoiceValidationError.INVALID_DURATION,
            validateChatVoice(sizeBytes = 100_000L, durationSec = 61),
        )
        assertEquals(
            ChatVoiceValidationError.TOO_LARGE,
            validateChatVoice(sizeBytes = CHAT_VOICE_MAX_BYTES + 1L, durationSec = 30),
        )
    }

    @Test
    fun `image validation checks JPEG PNG WebP and 5 MB limit`() {
        assertNull(validateChatImage("image/jpeg", 1_000_000L))
        assertNull(validateChatImage("image/png", CHAT_IMAGE_MAX_BYTES))
        assertNull(validateChatImage("image/webp", 512_000L))

        assertEquals(
            ChatImageValidationError.INVALID_TYPE,
            validateChatImage("image/gif", 10_000L),
        )
        assertEquals(
            ChatImageValidationError.INVALID_TYPE,
            validateChatImage("application/pdf", 10_000L),
        )
        assertEquals(
            ChatImageValidationError.INVALID_TYPE,
            validateChatImage(null, 10_000L),
        )
        assertEquals(
            ChatImageValidationError.TOO_LARGE,
            validateChatImage("image/jpeg", CHAT_IMAGE_MAX_BYTES + 1L),
        )
    }

    @Test
    fun `urgent notice phone requires consent AND active non-expired status`() {
        val now = 1_760_000_000_000L
        val futureIso = isoFromEpoch(now + 3_600_000L)
        val pastIso = isoFromEpoch(now - 3_600_000L)

        val consented = UrgentNoticePayload(
            category = "blood_urgent",
            showContactPhone = true,
            contactPhone = "9876543210",
        )
        val notConsented = consented.copy(showContactPhone = false)
        val blankPhone = consented.copy(contactPhone = "  ")

        assertTrue(shouldShowUrgentNoticePhone(consented, NOTICE_STATUS_ACTIVE, futureIso, now))
        assertTrue(shouldShowUrgentNoticePhone(consented, NOTICE_STATUS_ACTIVE, null, now))
        assertFalse(shouldShowUrgentNoticePhone(notConsented, NOTICE_STATUS_ACTIVE, futureIso, now))
        assertFalse(shouldShowUrgentNoticePhone(blankPhone, NOTICE_STATUS_ACTIVE, futureIso, now))
        assertFalse(shouldShowUrgentNoticePhone(consented, NOTICE_STATUS_RESOLVED, futureIso, now))
        assertFalse(shouldShowUrgentNoticePhone(consented, NOTICE_STATUS_EXPIRED, futureIso, now))
        assertFalse(shouldShowUrgentNoticePhone(consented, NOTICE_STATUS_ACTIVE, pastIso, now))
        assertFalse(shouldShowUrgentNoticePhone(null, NOTICE_STATUS_ACTIVE, futureIso, now))
    }

    @Test
    fun `unread badge sum aggregates positive counts across channels`() {
        val channels = listOf(
            ChatChannelUnread(ChatChannel(id = CHANNEL_ANNOUNCEMENTS), unreadCount = 2),
            ChatChannelUnread(ChatChannel(id = CHANNEL_GENERAL), unreadCount = 5),
        )
        assertEquals(7, totalUnreadBadgeCount(channels))

        val withNegative = listOf(
            ChatChannelUnread(ChatChannel(id = CHANNEL_ANNOUNCEMENTS), unreadCount = -1),
            ChatChannelUnread(ChatChannel(id = CHANNEL_GENERAL), unreadCount = 3),
        )
        assertEquals(3, totalUnreadBadgeCount(withNegative))
        assertEquals(0, totalUnreadBadgeCount(emptyList()))
    }

    @Test
    fun `sender display name prefers Gujarati then English then profile fallback`() {
        assertEquals(
            "રમેશ પટેલ",
            buildSenderDisplayName(firstNameGu = "રમેશ", lastNameGu = "પટેલ", firstNameEn = "Ramesh"),
        )
        assertEquals(
            "Ramesh Patel",
            buildSenderDisplayName(firstNameEn = "Ramesh", lastNameEn = "Patel", profileDisplayName = "RP"),
        )
        assertEquals(
            "Profile User",
            buildSenderDisplayName(profileDisplayName = "Profile User"),
        )
        assertEquals("Member", buildSenderDisplayName())
    }

    @Test
    fun `server errors translate cleanly in both languages`() {
        assertEquals(
            EnglishStrings.chatErrMuted,
            formatChatError(IllegalStateException("You are muted and cannot post"), EnglishStrings),
        )
        assertEquals(
            GujaratiStrings.chatErrMuted,
            formatChatError(IllegalStateException("You are muted and cannot post"), GujaratiStrings),
        )
        assertEquals(
            EnglishStrings.chatErrEditWindowExpired,
            formatChatError(IllegalStateException("Edit window of 15 minutes has expired"), EnglishStrings),
        )
        assertEquals(
            GujaratiStrings.chatErrActiveMemberRequired,
            formatChatError(IllegalStateException("Active membership required"), GujaratiStrings),
        )
        assertEquals(
            EnglishStrings.chatErrAdminOnly,
            formatChatError(IllegalStateException("Only admins can post in this channel"), EnglishStrings),
        )
    }
}
