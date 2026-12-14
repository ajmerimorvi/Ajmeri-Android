package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.media.PhotoUploadErrorKind
import com.example.core.media.PhotoUploadException
import com.example.core.media.formatPhotoUploadError
import com.example.feature.business.BusinessFormData
import com.example.feature.business.MAX_BUSINESS_PHOTOS
import com.example.feature.business.buildCreateBusinessPayload
import com.example.feature.business.buildUpdateBusinessDiffPayload
import com.example.feature.business.capBusinessPhotoList
import com.example.feature.business.deriveListingTypeFromActivities
import com.example.feature.business.enforceBusinessPhotoLimit
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessFormLogicTest {

    @Test
    fun deriveListingType_mapsExpectedActivitiesAndEmptyList() {
        assertEquals("profession", deriveListingTypeFromActivities(listOf("professional")))
        assertEquals("profession", deriveListingTypeFromActivities(listOf("consultant")))
        assertEquals("profession", deriveListingTypeFromActivities(listOf("tax_consultant", "retailer")))

        assertEquals("service", deriveListingTypeFromActivities(listOf("freelancer")))
        assertEquals("service", deriveListingTypeFromActivities(listOf("self-employed")))
        assertEquals("service", deriveListingTypeFromActivities(listOf("home_service")))
        assertEquals("service", deriveListingTypeFromActivities(listOf("repair")))
        assertEquals("service", deriveListingTypeFromActivities(listOf("mobile_repair", "shopkeeper")))

        assertEquals("startup", deriveListingTypeFromActivities(listOf("startup")))
        assertEquals("startup", deriveListingTypeFromActivities(listOf("entrepreneur")))

        assertEquals("shop", deriveListingTypeFromActivities(listOf("retailer")))
        assertEquals("shop", deriveListingTypeFromActivities(listOf("wholesaler")))
        assertEquals("shop", deriveListingTypeFromActivities(emptyList()))
        assertEquals("shop", deriveListingTypeFromActivities(listOf("   ")))
    }

    @Test
    fun photoLimitHelper_capsSixPhotosToFiveAndReportsOverflow() {
        val sixPhotos = listOf(
            "https://ik.imagekit.io/demo/1.jpg",
            "https://ik.imagekit.io/demo/2.jpg",
            "https://ik.imagekit.io/demo/3.jpg",
            "https://ik.imagekit.io/demo/4.jpg",
            "https://ik.imagekit.io/demo/5.jpg",
            "https://ik.imagekit.io/demo/6.jpg",
        )
        assertEquals(5, MAX_BUSINESS_PHOTOS)

        val (cappedFromSix, exceededFromSix) = enforceBusinessPhotoLimit(
            existing = emptyList(),
            added = sixPhotos,
        )
        assertEquals(5, cappedFromSix.size)
        assertTrue(exceededFromSix)
        assertEquals(sixPhotos.take(5), cappedFromSix)
        assertEquals(sixPhotos.take(5), capBusinessPhotoList(sixPhotos))

        // Appending 3 photos onto 3 existing -> keeps 5 and flags exceeded
        val (merged, exceededMerged) = enforceBusinessPhotoLimit(
            existing = sixPhotos.take(3),
            added = sixPhotos.drop(3),
        )
        assertEquals(5, merged.size)
        assertTrue(exceededMerged)

        // Exactly 5 photos -> keeps all 5 and does NOT flag exceeded
        val (exactFive, exceededExact) = enforceBusinessPhotoLimit(
            existing = sixPhotos.take(2),
            added = sixPhotos.slice(2..4),
        )
        assertEquals(5, exactFive.size)
        assertFalse(exceededExact)
    }

    @Test
    fun businessPayloads_includeTaxonomyMediaAndDerivedListingType() {
        val original = BusinessFormData(
            nameGu = "અજમેરી સર્વિસ",
            nameEn = "Ajmeri Service",
            listingActivities = listOf("repair", "retailer"),
            categoryId = "electronics",
            subCategory = "mobile_repair",
            workLocation = "shop",
            phone = "9876543210",
            logoUrl = "https://ik.imagekit.io/demo/logo.jpg",
            photoUrls = listOf("https://ik.imagekit.io/demo/p1.jpg"),
        )
        val createPayload = buildCreateBusinessPayload(original)
        assertEquals("service", (createPayload["listing_type"] as JsonPrimitive).content)
        assertEquals("shop", (createPayload["work_location"] as JsonPrimitive).content)
        assertEquals("electronics", (createPayload["category"] as JsonPrimitive).content)
        assertEquals("mobile_repair", (createPayload["sub_category"] as JsonPrimitive).content)
        assertEquals("https://ik.imagekit.io/demo/logo.jpg", (createPayload["logo_url"] as JsonPrimitive).content)
        assertEquals(2, (createPayload["listing_activities"] as JsonArray).size)
        assertEquals(1, (createPayload["photo_urls"] as JsonArray).size)

        // Clearing logo sends empty string "" (not null)
        val clearedLogo = original.copy(logoUrl = "")
        val diff = buildUpdateBusinessDiffPayload(original, clearedLogo)
        assertEquals("", (diff["logo_url"] as JsonPrimitive).content)
    }

    @Test
    fun photoUpload_signInRequiredErrorFormatsInBothLanguages() {
        val err = PhotoUploadException(PhotoUploadErrorKind.SIGN_IN_REQUIRED)
        assertEquals("Please sign in again", formatPhotoUploadError(err, EnglishStrings))
        assertTrue(formatPhotoUploadError(err, GujaratiStrings).isNotBlank())
    }
}
