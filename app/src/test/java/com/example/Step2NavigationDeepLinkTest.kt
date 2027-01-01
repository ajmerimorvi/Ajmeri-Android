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
    fun shareText_isTextOnlyWithNoUrlsOrPrivateFields() {
        val phonePattern = Regex("""\d{10}|\+91\s?\d{5}\s?\d{5}""")

        // Family (member view)
        val family = FamilyDetails(
            id = validUuid,
            headNameEn = "Test Family",
            headNameGu = "ટેસ્ટ કુટુંબ",
            familyCode = "FAM-1",
            subCasteEn = "Ajmeri",
            subCasteGu = "અજમેરી",
            villageCityEn = "Ahmedabad",
            villageCityGu = "અમદાવાદ",
            areaEn = "Navrangpura",
            areaGu = "નવરંગપુરા",
            addressEn = "123 Secret Street",
            photoUrl = "https://cdn.example.com/photo.jpg",
            recordVisibility = "members",
            mobileNumbers = listOf(
                com.example.feature.directory.FamilyMobileNumber(mobileNumber = "9876543210"),
            ),
        )
        val familyShareEn = family.shareText(AppLanguage.ENGLISH, EnglishStrings, isGuest = false)
        assertEquals(
            "Test Family (FAM-1)\nAjmeri\nAhmedabad\nNavrangpura\nShared from Ajmeri Community app",
            familyShareEn,
        )
        assertFalse(familyShareEn.contains("http", ignoreCase = true))
        assertFalse(phonePattern.containsMatchIn(familyShareEn))
        assertFalse(familyShareEn.contains("Secret Street"))
        assertFalse(familyShareEn.contains("photo.jpg"))

        // Family (visitor view on members-only record must not leak non-public details)
        val familyShareGuest = family.shareText(AppLanguage.ENGLISH, EnglishStrings, isGuest = true)
        assertEquals("Test Family (FAM-1)\nShared from Ajmeri Community app", familyShareGuest)
        assertFalse(familyShareGuest.contains("Ajmeri\n"))
        assertFalse(familyShareGuest.contains("Navrangpura"))
        assertFalse(familyShareGuest.contains("http", ignoreCase = true))

        // Family (Gujarati)
        val familyShareGu = family.shareText(AppLanguage.GUJARATI, GujaratiStrings, isGuest = false)
        assertTrue(familyShareGu.startsWith("ટેસ્ટ કુટુંબ (FAM-1)"))
        assertTrue(familyShareGu.endsWith("\n${GujaratiStrings.shareFromAppFooter}"))
        assertFalse(familyShareGu.contains("http", ignoreCase = true))

        // Person
        val person = PersonProfileDetails(
            id = "person-id",
            firstNameEn = "Amina",
            personCode = "AJM-P-1",
            villageCityEn = "Surat",
            areaEn = "Adajan",
            addressEn = "456 Private Lane",
            dateOfBirth = "1995-04-10",
            photoUrl = "https://cdn.example.com/person.jpg",
            mobileNumbers = listOf(
                com.example.feature.directory.FamilyMobileNumber(mobileNumber = "9988776655"),
            ),
        )
        val personShare = person.shareText(AppLanguage.ENGLISH, EnglishStrings)
        assertEquals(
            "Amina (AJM-P-1)\nSurat\nAdajan\nShared from Ajmeri Community app",
            personShare,
        )
        assertFalse(personShare.contains("http", ignoreCase = true))
        assertFalse(phonePattern.containsMatchIn(personShare))
        assertFalse(personShare.contains("Private Lane"))
        assertFalse(personShare.contains("1995"))
        assertFalse(personShare.contains("person.jpg"))

        // Business (non-home-based shows phone and distinct WhatsApp, no address/URL)
        val publicBusiness = BusinessListingDetail(
            id = validUuid,
            nameEn = "Ajmeri Store",
            category = "retail",
            cityEn = "Ahmedabad",
            areaEn = "SG Highway",
            addressEn = "Shop 12 Full Address",
            phone = "9876543210",
            whatsapp = "9123456789",
            website = "https://store.example.com",
            logoUrl = "https://cdn.example.com/logo.png",
            isHomeBased = false,
        )
        val businessShare = publicBusiness.shareText(AppLanguage.ENGLISH, EnglishStrings)
        assertFalse(businessShare.contains("http", ignoreCase = true))
        assertFalse(businessShare.contains("Shop 12"))
        assertFalse(businessShare.contains("logo.png"))
        assertTrue(businessShare.contains("Ajmeri Store"))
        assertTrue(businessShare.contains("Ahmedabad"))
        assertTrue(businessShare.contains("SG Highway"))
        assertTrue(businessShare.contains("+91 98765 43210"))
        assertTrue(businessShare.contains("WhatsApp: +91 91234 56789"))
        assertTrue(businessShare.endsWith("\nShared from Ajmeri Community app"))

        // Business (home-based hides phone, WhatsApp, and address)
        val homeBusiness = publicBusiness.copy(isHomeBased = true)
        val homeShare = homeBusiness.shareText(AppLanguage.ENGLISH, EnglishStrings)
        assertFalse(homeShare.contains("http", ignoreCase = true))
        assertFalse(phonePattern.containsMatchIn(homeShare))
        assertFalse(homeShare.contains("Shop 12"))
        assertTrue(homeShare.endsWith("\nShared from Ajmeri Community app"))

        // Business (duplicate WhatsApp equal to phone is omitted)
        val dupWaBusiness = publicBusiness.copy(whatsapp = "+91 9876543210")
        assertFalse(dupWaBusiness.shareText(AppLanguage.ENGLISH, EnglishStrings).contains("WhatsApp:"))

        // Event (title, category, date/time, venue, footer — no audience, no address, no URL)
        val event = EventDetail(
            id = validUuid,
            titleEn = "Community Gathering",
            category = "besanu",
            startAt = "2026-05-10T10:00:00Z",
            venueEn = "Main Hall",
            addressEn = "789 Hall Road",
            audienceScope = "families",
            imageUrl = "https://cdn.example.com/event.jpg",
        )
        val eventShare = event.shareText(AppLanguage.ENGLISH, EnglishStrings)
        assertFalse(eventShare.contains("http", ignoreCase = true))
        assertFalse(eventShare.contains("families", ignoreCase = true))
        assertFalse(eventShare.contains("Hall Road"))
        assertFalse(eventShare.contains("event.jpg"))
        assertTrue(eventShare.startsWith("Community Gathering\n"))
        assertTrue(eventShare.contains("Main Hall"))
        assertTrue(eventShare.contains(EnglishStrings.eventsCategoryBesanu))
        assertTrue(eventShare.endsWith("\nShared from Ajmeri Community app"))
    }

    @Test
    fun step2Strings_presentInBothGujaratiAndEnglish() {
        assertEquals("Business", EnglishStrings.tabBusiness)
        assertEquals("વ્યવસાય", GujaratiStrings.tabBusiness)
        assertEquals("This shared link is unavailable", EnglishStrings.sharedLinkUnavailable)
        assertTrue(GujaratiStrings.sharedLinkUnavailable.isNotBlank())
        assertEquals("Shared from Ajmeri Community app", EnglishStrings.shareFromAppFooter)
        assertTrue(GujaratiStrings.shareFromAppFooter.isNotBlank())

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
