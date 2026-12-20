package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.events.EventAudienceScope
import com.example.feature.events.EventCategory
import com.example.feature.events.EventDetail
import com.example.feature.events.EventFormData
import com.example.feature.events.EventTargetDto
import com.example.feature.events.EventTargetSelection
import com.example.feature.events.MAX_RSVP_NOTE_LENGTH
import com.example.feature.events.buildCreateEventPayload
import com.example.feature.events.buildTargetsJsonArray
import com.example.feature.events.filterFamilyEventTargets
import com.example.feature.events.invitation.INVITATION_FOOTER_TEXT
import com.example.feature.events.invitation.INVITATION_LOGICAL_HEIGHT
import com.example.feature.events.invitation.INVITATION_LOGICAL_WIDTH
import com.example.feature.events.invitation.INVITATION_OUTPUT_HEIGHT_PX
import com.example.feature.events.invitation.INVITATION_OUTPUT_WIDTH_PX
import com.example.feature.events.invitation.INVITATION_RENDER_SCALE
import com.example.feature.events.invitation.InvitationTemplate
import com.example.feature.events.invitation.approximateHijriDate
import com.example.feature.events.invitation.buildInvitationCardData
import com.example.feature.events.invitation.buildInvitationShareCaption
import com.example.feature.events.invitation.defaultInvitationGreeting
import com.example.feature.events.invitation.gregorianToApproximateHijri
import com.example.feature.events.invitation.suggestedInvitationTemplate
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class Step4EventsInvitationTest {

    @Test
    fun besanuCategoryLabelsMatchFatehaMajlisWhileKeyStaysBesanu() {
        assertEquals("besanu", EventCategory.BESANU.rpcValue)
        assertEquals("ફાતેહા / મજલિસ", EventCategory.BESANU.label(GujaratiStrings))
        assertEquals("Fateha / Majlis", EventCategory.BESANU.label(EnglishStrings))
    }

    @Test
    fun selectedAudienceLabelsAndValidationAreFamiliesOnly() {
        assertEquals("પસંદગીના પરિવારો", EventAudienceScope.SELECTED.label(GujaratiStrings))
        assertEquals("Selected families", EventAudienceScope.SELECTED.label(EnglishStrings))
        assertEquals("Select at least one family.", EnglishStrings.eventErrTargetsRequired)
        assertTrue(GujaratiStrings.eventErrTargetsRequired.contains("પરિવાર"))
    }

    @Test
    fun filterAndBuildTargetsEnforceFamilyOnlyTargets() {
        val mixed = listOf(
            EventTargetSelection("person", "p-1", "Person One"),
            EventTargetSelection("family", " f-1 ", "Family One"),
            EventTargetSelection("FAMILY", "f-1", "Duplicate Family One"),
            EventTargetSelection("family", "f-2", "Family Two"),
        )
        val filtered = filterFamilyEventTargets(mixed)
        assertEquals(2, filtered.size)
        assertEquals(listOf("f-1", "f-2"), filtered.map { it.targetId })
        assertTrue(filtered.all { it.targetType == "family" })

        val jsonArr = buildTargetsJsonArray(mixed)
        assertEquals(2, jsonArr.size)
        jsonArr.forEach { el ->
            assertEquals("family", el.jsonObject["target_type"]?.jsonPrimitive?.content)
        }

        val form = EventFormData(
            titleGu = "પ્રસંગ",
            startDate = "2027-01-15",
            audienceScope = EventAudienceScope.SELECTED,
            targets = mixed,
        )
        val payload = buildCreateEventPayload(form, publish = false)
        val payloadTargets = payload["targets"]!!.jsonArray
        assertEquals(2, payloadTargets.size)
        assertTrue(payloadTargets.all { it.jsonObject["target_type"]?.jsonPrimitive?.content == "family" })
    }

    @Test
    fun fromDetailDropsLegacyPersonTargets() {
        val detail = EventDetail(
            id = "e-1",
            audienceScope = "selected",
            targets = listOf(
                EventTargetDto(targetType = "person", targetId = "p-1", label = "Legacy Person"),
                EventTargetDto(targetType = "family", targetId = "f-1", label = "Target Family"),
            ),
        )
        val mapped = EventFormData.fromDetail(detail, AppLanguage.ENGLISH)
        assertEquals(1, mapped.targets.size)
        assertEquals("family", mapped.targets.first().targetType)
        assertEquals("f-1", mapped.targets.first().targetId)
    }

    @Test
    fun rsvpNoteMaxLengthAndEndedEventCheck() {
        assertEquals(200, MAX_RSVP_NOTE_LENGTH)

        val pastDetail = EventDetail(
            id = "e-past",
            status = "published",
            rsvpEnabled = true,
            startAt = "2020-01-01T10:00:00Z",
            endAt = "2020-01-01T12:00:00Z",
        )
        assertTrue(pastDetail.isEnded(nowMillis = 1_767_225_600_000L))
        assertFalse(pastDetail.canRsvp)

        val futureDetail = EventDetail(
            id = "e-future",
            status = "published",
            rsvpEnabled = true,
            startAt = "2099-05-01T10:00:00Z",
            endAt = "2099-05-01T12:00:00Z",
        )
        assertFalse(futureDetail.isEnded(nowMillis = 1_767_225_600_000L))
        assertTrue(futureDetail.canRsvp)

        val disabledFuture = futureDetail.copy(rsvpEnabled = false)
        assertFalse(disabledFuture.canRsvp)

        val draftFuture = futureDetail.copy(status = "draft")
        assertFalse(draftFuture.canRsvp)

        val cancelledFuture = futureDetail.copy(status = "cancelled")
        assertFalse(cancelledFuture.canRsvp)
    }

    @Test
    fun allFourInvitationTemplatesAndSuggestedMapping() {
        assertEquals(4, InvitationTemplate.entries.size)
        assertEquals(
            listOf(
                "Islamic Green & Gold",
                "Madina Maroon & Cream",
                "Arabesque Navy & Gold",
                "Masjid Ivory & Teal",
            ),
            InvitationTemplate.entries.map { it.displayName },
        )
        assertEquals(InvitationTemplate.MASJID_IVORY_TEAL, suggestedInvitationTemplate(EventCategory.BESANU))
        assertEquals(InvitationTemplate.MASJID_IVORY_TEAL, suggestedInvitationTemplate(EventCategory.DEATH_ANNOUNCEMENT))
        assertEquals(InvitationTemplate.MADINA_MAROON_CREAM, suggestedInvitationTemplate(EventCategory.WEDDING))
        assertEquals(InvitationTemplate.ARABESQUE_NAVY_GOLD, suggestedInvitationTemplate(EventCategory.ENGAGEMENT))
        assertEquals(InvitationTemplate.ISLAMIC_GREEN_GOLD, suggestedInvitationTemplate(EventCategory.RELIGIOUS))
    }

    @Test
    fun invitationDimensionsGreetingsCaptionAndFooter() {
        assertEquals(540, INVITATION_LOGICAL_WIDTH)
        assertEquals(675, INVITATION_LOGICAL_HEIGHT)
        assertEquals(2, INVITATION_RENDER_SCALE)
        assertEquals(1080, INVITATION_OUTPUT_WIDTH_PX)
        assertEquals(1350, INVITATION_OUTPUT_HEIGHT_PX)
        assertEquals("Shared via Ajmeri Community App", INVITATION_FOOTER_TEXT)

        assertTrue(defaultInvitationGreeting(AppLanguage.ENGLISH, EventCategory.WEDDING).contains("Assalamu Alaikum"))
        assertTrue(defaultInvitationGreeting(AppLanguage.GUJARATI, EventCategory.WEDDING).contains("Assalamu Alaikum"))
        assertTrue(defaultInvitationGreeting(AppLanguage.ENGLISH, EventCategory.BESANU).contains("Assalamu Alaikum"))
        assertTrue(defaultInvitationGreeting(AppLanguage.GUJARATI, EventCategory.BESANU).contains("Assalamu Alaikum"))

        val detail = EventDetail(
            id = "ev-1",
            titleGu = "ફાતેહા કાર્યક્રમ",
            titleEn = "Fateha Gathering",
            category = "besanu",
            startAt = "2026-12-25T10:00:00+05:30",
            venueEn = "Morbi Jamat Khana",
        )
        val cardData = buildInvitationCardData(
            detail = detail,
            template = InvitationTemplate.MASJID_IVORY_TEAL,
            cardLanguage = AppLanguage.ENGLISH,
            hostName = "Ajmeri Family",
            greeting = "Custom greeting without prefix",
            showHijriDate = true,
            timeZone = TimeZone.getTimeZone("Asia/Kolkata"),
        )
        assertEquals("Fateha / Majlis", cardData.categoryLabel)
        assertEquals("Shared via Ajmeri Community App", cardData.footer)
        assertNotNull(cardData.hijriDateLine)

        val caption = buildInvitationShareCaption(cardData)
        assertTrue(caption.startsWith("Assalamu Alaikum"))
        assertTrue(caption.contains("Shared via Ajmeri Community App"))
    }

    @Test
    fun approximateHijriConversionProducesValidDate() {
        val hijri = gregorianToApproximateHijri(year = 2026, month = 12, day = 25)
        assertTrue(hijri.year in 1447..1449)
        assertTrue(hijri.month in 1..12)
        assertTrue(hijri.day in 1..30)

        val formattedEn = approximateHijriDate("2026-12-25T10:00:00Z", AppLanguage.ENGLISH, TimeZone.getTimeZone("UTC"))
        val formattedGu = approximateHijriDate("2026-12-25T10:00:00Z", AppLanguage.GUJARATI, TimeZone.getTimeZone("UTC"))
        assertTrue(formattedEn!!.contains("AH"))
        assertTrue(formattedGu!!.contains("હિજરી"))
    }
}
