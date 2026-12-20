package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.business.BusinessListingDetail
import com.example.feature.business.BusinessRepository
import com.example.feature.business.buildRejectOwnerEditParams
import com.example.feature.business.extractBusinessPersonId
import com.example.feature.more.AID_MAX_DOCUMENT_BYTES
import com.example.feature.more.LedgerDirectionFilter
import com.example.feature.more.LedgerMonthOption
import com.example.feature.more.NotificationItem
import com.example.feature.more.NotificationTapTarget
import com.example.feature.more.TrustOfficerRepository
import com.example.feature.more.TrustRepository
import com.example.feature.more.buildTrustLedgerRpcParams
import com.example.feature.more.isFutureIsoDate
import com.example.feature.more.isValidOptionalPan
import com.example.feature.more.isValidUtr
import com.example.feature.more.normalizePan
import com.example.feature.more.normalizeUtr
import com.example.feature.more.resolveNotificationTapTarget
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step5BusinessTrustTest {

    @Test
    fun homeBasedBusiness_hidesStreetAddressAndMapUrl() {
        val homeBased = BusinessListingDetail(
            id = "biz-home-1",
            nameEn = "Home Bakery",
            addressEn = "12 Secret Lane",
            addressGu = "૧૨ ખાનગી ગલી",
            mapUrl = "https://maps.google.com/?q=23.0,72.5",
            isHomeBased = true,
        )
        assertNull(homeBased.publicDisplayAddress(AppLanguage.ENGLISH))
        assertNull(homeBased.publicDisplayAddress(AppLanguage.GUJARATI))
        assertNull(homeBased.publicSafeHttpsMapUrl)

        val shopBased = homeBased.copy(isHomeBased = false)
        assertEquals("12 Secret Lane", shopBased.publicDisplayAddress(AppLanguage.ENGLISH))
        assertEquals("૧૨ ખાનગી ગલી", shopBased.publicDisplayAddress(AppLanguage.GUJARATI))
        assertEquals("https://maps.google.com/?q=23.0,72.5", shopBased.publicSafeHttpsMapUrl)
    }

    @Test
    fun businessOwnerEditBanner_matchesExactRequiredEnglishText() {
        assertEquals(
            "Your changes were submitted for admin approval. The new logo, photos and details go live once approved.",
            EnglishStrings.myBusinessesEditSubmittedBanner,
        )
        assertTrue(GujaratiStrings.myBusinessesEditSubmittedBanner.isNotBlank())
    }

    @Test
    fun businessStats_includesSaveMetric() {
        assertEquals("view", BusinessRepository.METRIC_VIEW)
        assertEquals("call", BusinessRepository.METRIC_CALL)
        assertEquals("whatsapp", BusinessRepository.METRIC_WHATSAPP)
        assertEquals("save", BusinessRepository.METRIC_SAVE)
    }

    @Test
    fun businessWhatsAppSanitization_acceptsValidIndianMobileAndRejectsBadNumbers() {
        val valid = BusinessListingDetail(whatsapp = "+91 98765 43210")
        assertEquals("9876543210", valid.sanitizedWhatsAppDigits)

        val fallbackToPhone = BusinessListingDetail(whatsapp = "123", phone = "09876543210")
        assertEquals("9876543210", fallbackToPhone.sanitizedWhatsAppDigits)

        val invalid = BusinessListingDetail(whatsapp = "12345", phone = "987")
        assertNull(invalid.sanitizedWhatsAppDigits)
    }

    @Test
    fun rejectOwnerEditParams_buildsExpectedRpcPayload() {
        val params = buildRejectOwnerEditParams(
            id = "  biz-123  ",
            reason = "  Blurry logo uploaded  ",
        )
        assertEquals("biz-123", params["p_id"]?.jsonPrimitive?.content)
        assertEquals("Blurry logo uploaded", params["p_reason"]?.jsonPrimitive?.content)
    }

    @Test
    fun extractBusinessPersonId_handlesStringObjectArrayAndNull() {
        assertEquals("person-uuid-1", extractBusinessPersonId(JsonPrimitive("  person-uuid-1  ")))
        assertEquals(
            "person-uuid-2",
            extractBusinessPersonId(buildJsonObject { put("person_id", JsonPrimitive("person-uuid-2")) }),
        )
        assertEquals(
            "person-uuid-3",
            extractBusinessPersonId(buildJsonObject { put("id", JsonPrimitive("person-uuid-3")) }),
        )
        assertEquals(
            "person-uuid-4",
            extractBusinessPersonId(buildJsonArray { add(JsonPrimitive("person-uuid-4")) }),
        )
        assertNull(extractBusinessPersonId(JsonNull))
        assertNull(extractBusinessPersonId(JsonPrimitive("null")))
        assertNull(extractBusinessPersonId(JsonPrimitive("   ")))
    }

    @Test
    fun trustLedgerRpcParams_includesAllSevenParametersAndDefaultLimit50() {
        assertEquals(50, TrustRepository.LEDGER_PAGE_SIZE)
        val params = buildTrustLedgerRpcParams(
            fundId = "12",
            direction = LedgerDirectionFilter.CREDIT,
            categoryId = "7",
            fyLabel = "2025-26",
            month = 11,
            offset = 50,
        )
        assertEquals(12, params["p_fund_id"]?.jsonPrimitive?.int)
        assertEquals("credit", params["p_direction"]?.jsonPrimitive?.content)
        assertEquals(7, params["p_category_id"]?.jsonPrimitive?.int)
        assertEquals("2025-26", params["p_fy"]?.jsonPrimitive?.content)
        assertEquals(11, params["p_month"]?.jsonPrimitive?.int)
        assertEquals(50, params["p_offset"]?.jsonPrimitive?.int)
        assertEquals(50, params["p_limit"]?.jsonPrimitive?.int)

        val emptyFilters = buildTrustLedgerRpcParams(
            fundId = null,
            direction = LedgerDirectionFilter.ALL,
            categoryId = null,
            fyLabel = null,
            month = 99,
            offset = 0,
        )
        assertEquals(JsonNull, emptyFilters["p_fund_id"])
        assertEquals(JsonNull, emptyFilters["p_direction"])
        assertEquals(JsonNull, emptyFilters["p_category_id"])
        assertEquals(JsonNull, emptyFilters["p_fy"])
        assertEquals(JsonNull, emptyFilters["p_month"])
        assertEquals(0, emptyFilters["p_offset"]?.jsonPrimitive?.int)
        assertEquals(50, emptyFilters["p_limit"]?.jsonPrimitive?.int)
    }

    @Test
    fun ledgerMonthOption_mapsAllTwelveMonthsBilingually() {
        assertEquals(12, LedgerMonthOption.entries.size)
        assertEquals(LedgerMonthOption.APR, LedgerMonthOption.fromMonthNumber(4))
        assertEquals("Apr", LedgerMonthOption.APR.label(AppLanguage.ENGLISH))
        assertEquals("એપ્રિલ", LedgerMonthOption.APR.label(AppLanguage.GUJARATI))
        assertNull(LedgerMonthOption.fromMonthNumber(13))
    }

    @Test
    fun pledgeValidation_utrPanAndDateMatchPwaRules() {
        assertEquals("ABCD1234EFGH", normalizeUtr("  abcd 1234 efgh  "))
        assertTrue(isValidUtr("abcd 1234"))
        assertTrue(isValidUtr("123456789012345678901234"))
        assertFalse(isValidUtr("SHORT7"))
        assertFalse(isValidUtr("1234567890123456789012345"))
        assertFalse(isValidUtr("BAD-UTR!123"))

        assertEquals("ABCDE1234F", normalizePan(" abcde 1234 f "))
        assertTrue(isValidOptionalPan(""))
        assertTrue(isValidOptionalPan("abcde1234f"))
        assertFalse(isValidOptionalPan("ABC1234F"))
        assertFalse(isValidOptionalPan("ABCDE12345"))

        assertTrue(isFutureIsoDate("2999-12-31"))
        assertFalse(isFutureIsoDate("2020-01-01"))
        assertTrue(isFutureIsoDate("not-a-date"))
    }

    @Test
    fun aidDocumentLimitAndSignedUrlTtl_matchPwaRules() {
        assertEquals(5L * 1024L * 1024L, AID_MAX_DOCUMENT_BYTES)
        assertEquals(300L, TrustOfficerRepository.SIGNED_URL_EXPIRY_SECONDS)
    }

    @Test
    fun notificationTapRouting_mapsTrustEventAndOtherLinkTypes() {
        assertEquals(
            NotificationTapTarget.TRUST,
            resolveNotificationTapTarget(NotificationItem.LINK_TYPE_TRUST_PLEDGE, "42"),
        )
        assertEquals(
            NotificationTapTarget.TRUST,
            resolveNotificationTapTarget(NotificationItem.LINK_TYPE_TRUST_AID, null),
        )
        assertEquals(
            NotificationTapTarget.EVENT,
            resolveNotificationTapTarget(NotificationItem.LINK_TYPE_V3_EVENT, "event-uuid"),
        )
        assertEquals(
            NotificationTapTarget.NONE,
            resolveNotificationTapTarget(NotificationItem.LINK_TYPE_V3_EVENT, "   "),
        )
        assertEquals(
            NotificationTapTarget.NONE,
            resolveNotificationTapTarget("system_announcement", "123"),
        )
        assertEquals(
            NotificationTapTarget.NONE,
            resolveNotificationTapTarget(null, null),
        )
    }

    @Test
    fun step5BilingualStrings_arePopulated() {
        assertNotNull(EnglishStrings.adminBusinessRejectOwnerChanges)
        assertTrue(GujaratiStrings.adminBusinessRejectOwnerChanges.isNotBlank())
        assertTrue(EnglishStrings.adminBusinessOwnerChangesRejected.isNotBlank())
        assertTrue(GujaratiStrings.adminBusinessOwnerChangesRejected.isNotBlank())
        assertTrue(EnglishStrings.trustLedgerCategoryLabel.isNotBlank())
        assertTrue(GujaratiStrings.trustLedgerCategoryLabel.isNotBlank())
        assertTrue(EnglishStrings.trustLedgerMonthLabel.isNotBlank())
        assertTrue(GujaratiStrings.trustLedgerMonthLabel.isNotBlank())
        assertTrue(EnglishStrings.notificationsOpenTrustHint.isNotBlank())
        assertTrue(GujaratiStrings.notificationsOpenTrustHint.isNotBlank())
    }
}
