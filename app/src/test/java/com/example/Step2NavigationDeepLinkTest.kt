package com.example

import com.example.core.config.SupabaseConfig
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.model.UserRole
import com.example.core.navigation.AppDeepLink
import com.example.core.navigation.DeepLinkRouter
import com.example.core.preferences.AppLanguage
import com.example.feature.business.BusinessListingDetail
import com.example.feature.directory.FamilyDetails
import com.example.feature.directory.PersonProfileDetails
import com.example.feature.events.EventDetail
import com.example.ui.navigation.AjmeriTab
import com.example.ui.navigation.visibleTabsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step2NavigationDeepLinkTest {

    private val testHost = "resplendent-pony-50f294.netlify.app"
    private val validUuid = "11111111-2222-3333-4444-555555555555"
    private val validUuidUpper = "ABCDEF01-2345-6789-ABCD-EF0123456789"

    @Test
    fun visibleTabs_matchRoleMatrixInExactOrder() {
        assertEquals(
            listOf(AjmeriTab.DIRECTORY, AjmeriTab.BUSINESS, AjmeriTab.SYNNERA, AjmeriTab.MORE),
            visibleTabsFor(null),
        )
        assertEquals(
            listOf(AjmeriTab.DIRECTORY, AjmeriTab.BUSINESS, AjmeriTab.CHAT, AjmeriTab.SYNNERA, AjmeriTab.MORE),
            visibleTabsFor(UserRole.MEMBER),
        )
        assertEquals(
            listOf(AjmeriTab.DIRECTORY, AjmeriTab.BUSINESS, AjmeriTab.DASHBOARD, AjmeriTab.CHAT, AjmeriTab.MORE),
            visibleTabsFor(UserRole.SUB_ADMIN),
        )
        assertEquals(
            listOf(AjmeriTab.DIRECTORY, AjmeriTab.BUSINESS, AjmeriTab.DASHBOARD, AjmeriTab.CHAT, AjmeriTab.MORE),
            visibleTabsFor(UserRole.SUPER_ADMIN),
        )
    }

    @Test
    fun uuidValidation_acceptsOnly36CharHexAndHyphen() {
        assertTrue(DeepLinkRouter.isValidUuid(validUuid))
        assertTrue(DeepLinkRouter.isValidUuid(validUuidUpper))
        assertFalse(DeepLinkRouter.isValidUuid(null))
        assertFalse(DeepLinkRouter.isValidUuid(""))
        assertFalse(DeepLinkRouter.isValidUuid("12345"))
        assertFalse(DeepLinkRouter.isValidUuid("11111111-2222-3333-4444-55555555555g"))
        assertFalse(DeepLinkRouter.isValidUuid("$validUuid;drop"))
        assertFalse(DeepLinkRouter.isValidUuid("$validUuid-"))
        assertFalse(DeepLinkRouter.isValidUuid(validUuid.dropLast(1)))
    }

    @Test
    fun deepLinkRouter_parsesSupportedHttpsLinks() {
        assertEquals(
            AppDeepLink.Family(validUuid),
            DeepLinkRouter.parse("https://$testHost/?family=$validUuid", testHost),
        )
        assertEquals(
            AppDeepLink.Business(validUuidUpper),
            DeepLinkRouter.parse("https://$testHost/?business=$validUuidUpper", testHost),
        )
        assertEquals(
            AppDeepLink.V3Event(validUuid),
            DeepLinkRouter.parse("https://$testHost/?v3event=$validUuid", testHost),
        )
        assertEquals(
            AppDeepLink.ChatReserved("announcements", validUuid),
            DeepLinkRouter.parse("https://$testHost/?chat=announcements&message=$validUuid", testHost),
        )
        assertEquals(
            AppDeepLink.ChatReserved("general", null),
            DeepLinkRouter.parse("https://$testHost/?chat=general&message=invalid", testHost),
        )
    }

    @Test
    fun deepLinkRouter_parsesRecoveryCallbacks() {
        val custom = "ajmericommunity://auth-callback#access_token=abc&type=recovery"
        assertEquals(
            AppDeepLink.Recovery(custom),
            DeepLinkRouter.parse(custom, testHost),
        )
        val httpsRecovery = "https://$testHost/?type=recovery&code=xyz"
        assertEquals(
            AppDeepLink.Recovery(httpsRecovery),
            DeepLinkRouter.parse(httpsRecovery, testHost),
        )
    }

    @Test
    fun deepLinkRouter_rejectsInvalidHostsSchemesAndIds() {
        assertNull(DeepLinkRouter.parse("http://$testHost/?family=$validUuid", testHost))
        assertNull(DeepLinkRouter.parse("https://evil.example.com/?family=$validUuid", testHost))
        assertNull(DeepLinkRouter.parse("https://$testHost/?family=not-a-uuid", testHost))
        assertNull(DeepLinkRouter.parse("https://$testHost/?business=123", testHost))
        assertNull(DeepLinkRouter.parse("https://$testHost/?v3event=bad", testHost))
        assertNull(DeepLinkRouter.parse("https://$testHost/?chat=private", testHost))
        assertNull(DeepLinkRouter.parse("javascript:alert(1)", testHost))
    }

    @Test
    fun shareText_appendsConfiguredPwaUrls() {
        val family = FamilyDetails(id = validUuid, headNameEn = "Test Family", familyCode = "FAM-1")
        val familyShare = family.shareText(AppLanguage.ENGLISH)
        assertTrue(familyShare.contains("${SupabaseConfig.PWA_ORIGIN}/?family=$validUuid"))

        val person = PersonProfileDetails(id = "person-id", firstNameEn = "Amina", personCode = "P-1")
        val personShareWithFamily = person.shareText(AppLanguage.ENGLISH, familyId = validUuid)
        assertTrue(personShareWithFamily.contains("${SupabaseConfig.PWA_ORIGIN}/?family=$validUuid"))

        val personShareNoFamily = person.shareText(AppLanguage.ENGLISH, familyId = null)
        assertFalse(personShareNoFamily.contains("https://"))

        val business = BusinessListingDetail(id = validUuid, nameEn = "Ajmeri Store")
        val businessShare = business.shareText(AppLanguage.ENGLISH, EnglishStrings)
        assertTrue(businessShare.contains("${SupabaseConfig.PWA_ORIGIN}/?business=$validUuid"))

        val event = EventDetail(id = validUuid, titleEn = "Community Gathering", venueEn = "Main Hall")
        val eventShare = event.shareText(AppLanguage.ENGLISH)
        assertTrue(eventShare.endsWith("\n${SupabaseConfig.PWA_ORIGIN}/?v3event=$validUuid"))

        val eventInvalidId = EventDetail(id = "not-a-uuid", titleEn = "Community Gathering")
        assertFalse(eventInvalidId.shareText(AppLanguage.ENGLISH).contains("?v3event="))

        val eventNullId = EventDetail(id = null, titleEn = "Community Gathering")
        assertFalse(eventNullId.shareText(AppLanguage.ENGLISH).contains("https://"))
    }

    @Test
    fun step2Strings_presentInBothGujaratiAndEnglish() {
        assertEquals("Business", EnglishStrings.tabBusiness)
        assertEquals("વ્યવસાય", GujaratiStrings.tabBusiness)
        assertEquals("This shared link is unavailable", EnglishStrings.sharedLinkUnavailable)
        assertTrue(GujaratiStrings.sharedLinkUnavailable.isNotBlank())

        listOf(GujaratiStrings, EnglishStrings).forEach { s ->
            assertTrue(s.tabSynnera.isNotBlank())
            assertTrue(s.tabDashboard.isNotBlank())
            assertTrue(s.moreGroupCommunity.isNotBlank())
            assertTrue(s.moreGroupMyTools.isNotBlank())
            assertTrue(s.moreGroupPreferences.isNotBlank())
            assertTrue(s.moreMenuEvents.isNotBlank())
            assertTrue(s.moreMenuFamilyTree.isNotBlank())
            assertTrue(s.moreMenuCorrections.isNotBlank())
            assertTrue(s.moreMenuSynneraAdmin.isNotBlank())
            assertTrue(s.moreMenuSettings.isNotBlank())
            assertTrue(s.imageViewerCloseCd.isNotBlank())
            assertTrue(s.imageViewerTitle.isNotBlank())
        }
    }
}
