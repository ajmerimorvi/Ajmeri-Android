package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.feature.synnera.SYNNERA_DEFAULT_PHONE
import com.example.feature.synnera.SYNNERA_DEFAULT_WEBSITE
import com.example.feature.synnera.SYNNERA_DEFAULT_WHATSAPP
import com.example.feature.synnera.SYNNERA_FALLBACK_GOLD_HEX
import com.example.feature.synnera.SYNNERA_FALLBACK_PRIMARY_HEX
import com.example.feature.synnera.SYNNERA_FALLBACK_TAGLINE
import com.example.feature.synnera.SynneraBrandHubResponse
import com.example.feature.synnera.SynneraBrandHubSection
import com.example.feature.synnera.SynneraBrandInfo
import com.example.feature.synnera.SynneraHubSectionKind
import com.example.feature.synnera.SynneraRepository
import com.example.feature.synnera.SynneraSiteAbout
import com.example.feature.synnera.SynneraSiteBrand
import com.example.feature.synnera.SynneraSiteCapabilities
import com.example.feature.synnera.SynneraSiteHome
import com.example.feature.synnera.SynneraSiteJson
import com.example.feature.synnera.SynneraSiteManufacturing
import com.example.feature.synnera.SynneraSiteProduct
import com.example.feature.synnera.SynneraSiteStep
import com.example.feature.synnera.buildSynneraProductUrl
import com.example.feature.synnera.mergeSynneraBrandHub
import com.example.feature.synnera.normalizeSynneraBrandText
import com.example.feature.synnera.resolveSynneraHttpsImageUrl
import com.example.feature.synnera.slugifySynneraProductTitle
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step3SynneraHubTest {

    @Test
    fun normalizeBrandText_replacesOldGujaratiSpelling() {
        assertEquals("સિનેરા", normalizeSynneraBrandText("સિન્નેરા"))
        assertEquals("સિનેરા ફોમ અને ગાદલા", normalizeSynneraBrandText("સિન્નેરા ફોમ અને ગાદલા"))
        assertEquals("સિનેરા / સિનેરા", normalizeSynneraBrandText("સિન્નેરા / સિન્નેરા"))
        assertEquals("Synnera", normalizeSynneraBrandText("Synnera"))
    }

    @Test
    fun httpsImageValidation_prefixesRelativeAndRejectsUnsafeSchemes() {
        assertEquals(
            "https://www.synnera.com/images/hero.webp",
            resolveSynneraHttpsImageUrl("/images/hero.webp"),
        )
        assertEquals(
            "https://cdn.example.com/photo.jpg",
            resolveSynneraHttpsImageUrl("https://cdn.example.com/photo.jpg"),
        )
        assertNull(resolveSynneraHttpsImageUrl("http://www.synnera.com/hero.jpg"))
        assertNull(resolveSynneraHttpsImageUrl("//evil.example.com/x.png"))
        assertNull(resolveSynneraHttpsImageUrl("javascript:alert(1)"))
        assertNull(resolveSynneraHttpsImageUrl("data:image/png;base64,AAAA"))
        assertNull(resolveSynneraHttpsImageUrl("   "))
        assertNull(resolveSynneraHttpsImageUrl(null))
        assertNull(resolveSynneraHttpsImageUrl("https://example.com/bad path.png"))
    }

    @Test
    fun productUrlBuilder_handlesPageUrlSlugTitleAndHotelMattressesSpecialCase() {
        assertEquals(
            "https://www.synnera.com/custom-page",
            buildSynneraProductUrl(pageUrl = "/custom-page", slug = "ignored", title = "Ignored"),
        )
        assertEquals(
            "https://www.synnera.com/custom-https",
            buildSynneraProductUrl(pageUrl = "https://www.synnera.com/custom-https", slug = "x", title = "Y"),
        )
        assertEquals(
            "https://www.synnera.com/hotel-mattresses",
            buildSynneraProductUrl(pageUrl = null, slug = "hotel-mattresses", title = "Hotel Mattresses"),
        )
        assertEquals(
            "https://www.synnera.com/hotel-mattresses",
            buildSynneraProductUrl(pageUrl = null, slug = null, title = "Hotel Mattresses"),
        )
        assertEquals(
            "memory-and-orthopedic-foam",
            slugifySynneraProductTitle("Memory & Orthopedic Foam!"),
        )
        assertEquals(
            "https://www.synnera.com/products/memory-and-orthopedic-foam",
            buildSynneraProductUrl(pageUrl = null, slug = null, title = "Memory & Orthopedic Foam!"),
        )
        assertNull(buildSynneraProductUrl(pageUrl = "http://insecure.example/x", slug = null, title = null))
    }

    @Test
    fun merge_returnsNullWhenBothSourcesFail() {
        assertNull(mergeSynneraBrandHub(dbHub = null, site = null))
    }

    @Test
    fun merge_enforcesSectionOrderDbOnlyDesignsOffersBrochuresAndNormalizesText() {
        val dbHub = SynneraBrandHubResponse(
            language = "gu",
            brand = SynneraBrandInfo(
                name = "સિન્નેરા",
                tagline = null,
                primaryColor = "not-a-color",
                goldColor = "#FFD700",
            ),
            sections = listOf(
                SynneraBrandHubSection(
                    type = "designs",
                    enabled = true,
                    title = "સિન્નેરા ડિઝાઇન્સ",
                    items = listOf(
                        buildJsonObject {
                            put("id", "d1")
                            put("title", "સિન્નેરા Royal")
                            put("image_url", "https://cdn.example.com/d1.jpg")
                        },
                    ),
                ),
                SynneraBrandHubSection(
                    type = "offers",
                    enabled = true,
                    title = "Offers",
                    items = listOf(
                        buildJsonObject {
                            put("id", "o1")
                            put("campaign_id", "c1")
                            put("title", "સિન્નેરા Festive")
                            put("destination_type", "website")
                            put("destination_value", "https://www.synnera.com")
                        },
                    ),
                ),
                SynneraBrandHubSection(
                    type = "brochures",
                    enabled = true,
                    title = "Brochures",
                    items = listOf(
                        buildJsonObject {
                            put("id", "b1")
                            put("title", "Catalog")
                            put("file_url", "https://cdn.example.com/cat.pdf")
                        },
                    ),
                ),
            ),
        )

        val site = SynneraSiteJson(
            home = SynneraSiteHome(
                headline = "સિન્નેરા Comfort",
                subheadline = "Sleep better",
                heroImage = "/images/hero.jpg",
                ctaPrimary = "Explore",
            ),
            about = SynneraSiteAbout(
                title = "About સિન્નેરા",
                body = "Quality foam since day one.",
                image = "/images/about.jpg",
            ),
            products = listOf(
                SynneraSiteProduct(
                    title = "Hotel Mattresses",
                    category = "Hospitality",
                    description = "Built for hotels",
                    image = "/images/hotel.jpg",
                    features = listOf("Durable", "સિન્નેરા certified"),
                ),
            ),
            manufacturing = SynneraSiteManufacturing(
                title = "Manufacturing",
                steps = listOf(SynneraSiteStep(title = "Pouring", text = "Precision foam pouring")),
            ),
            capabilities = SynneraSiteCapabilities(
                title = "Capabilities",
                items = listOf("Custom cutting"),
            ),
            brand = SynneraSiteBrand(
                name = "Synnera",
                primaryColor = "#441177",
                address = "Morbi, Gujarat",
                email = "info@synnera.com",
            ),
        )

        val merged = mergeSynneraBrandHub(dbHub = dbHub, site = site)
        assertNotNull(merged)
        merged!!

        assertEquals(
            listOf(
                SynneraHubSectionKind.HERO,
                SynneraHubSectionKind.ABOUT,
                SynneraHubSectionKind.PRODUCTS,
                SynneraHubSectionKind.EDUCATION,
                SynneraHubSectionKind.DESIGNS,
                SynneraHubSectionKind.OFFERS,
                SynneraHubSectionKind.BROCHURES,
                SynneraHubSectionKind.CONTACT,
            ),
            merged.sectionOrder,
        )
        assertTrue(merged.usedWebsiteContent)
        assertTrue(merged.usedDatabaseContent)
        assertEquals("#441177", merged.brand.primaryColor)
        assertEquals(SYNNERA_FALLBACK_GOLD_HEX, merged.brand.goldColor)
        assertEquals(SYNNERA_FALLBACK_TAGLINE, merged.brand.tagline)
        assertEquals("સિનેરા Comfort", merged.hero.headline)
        assertEquals("https://www.synnera.com/images/hero.jpg", merged.hero.heroImageUrl)
        assertEquals("About સિનેરા", merged.about?.title)
        assertEquals("https://www.synnera.com/hotel-mattresses", merged.products.first().safeProductUrl)
        assertEquals("સિનેરા certified", merged.products.first().features[1])
        assertEquals("સિનેરા ડિઝાઇન્સ", merged.designsTitle)
        assertEquals("સિનેરા Royal", merged.designs.first().title)
        assertEquals("સિનેરા Festive", merged.offers.first().title)
        assertEquals(1, merged.brochures.size)
        assertEquals(SYNNERA_DEFAULT_PHONE, merged.contact.phone)
        assertEquals(SYNNERA_DEFAULT_WHATSAPP, merged.contact.whatsapp)
        assertEquals(SYNNERA_DEFAULT_WEBSITE, merged.contact.website)
        assertTrue(merged.contact.note.orEmpty().contains("Morbi, Gujarat"))
        assertTrue(merged.contact.note.orEmpty().contains("info@synnera.com"))
    }

    @Test
    fun merge_fallsBackToDatabaseOnlyWhenWebsiteFails() {
        val dbHub = SynneraBrandHubResponse(
            brand = SynneraBrandInfo(name = "Synnera", primaryColor = "bad-hex"),
            sections = listOf(
                SynneraBrandHubSection(
                    type = "products",
                    enabled = true,
                    title = "Products",
                    items = listOf(
                        buildJsonObject {
                            put("id", "p1")
                            put("name", "Classic Foam")
                            put("primary_image_url", "https://cdn.example.com/classic.jpg")
                        },
                    ),
                ),
            ),
        )

        val merged = mergeSynneraBrandHub(dbHub = dbHub, site = null)!!
        assertFalse(merged.usedWebsiteContent)
        assertTrue(merged.usedDatabaseContent)
        assertEquals(SYNNERA_FALLBACK_PRIMARY_HEX, merged.brand.primaryColor)
        assertEquals(SYNNERA_FALLBACK_TAGLINE, merged.brand.tagline)
        assertEquals(1, merged.products.size)
        assertTrue(merged.designs.isEmpty())
        assertTrue(merged.offers.isEmpty())
        assertTrue(merged.brochures.isEmpty())
        assertFalse(SynneraHubSectionKind.DESIGNS in merged.sectionOrder)
        assertFalse(SynneraHubSectionKind.OFFERS in merged.sectionOrder)
        assertFalse(SynneraHubSectionKind.BROCHURES in merged.sectionOrder)
    }

    @Test
    fun decodeSiteJson_ignoresUnknownKeysAndFailsSoftOnInvalidJson() {
        val parsed = SynneraRepository.decodeSiteJson(
            """
            {
              "unknownTopLevel": 123,
              "home": { "headline": "Hi", "extra": true },
              "products": [ { "title": "Foam A", "slug": "foam-a", "extraField": "ok" } ]
            }
            """.trimIndent(),
        )
        assertNotNull(parsed)
        assertEquals("Hi", parsed?.home?.headline)
        assertEquals("Foam A", parsed?.products?.firstOrNull()?.title)
        assertNull(SynneraRepository.decodeSiteJson("{ broken json"))
        assertNull(SynneraRepository.decodeSiteJson(""))
    }

    @Test
    fun step3Strings_presentAndUseCorrectGujaratiSpelling() {
        listOf(GujaratiStrings, EnglishStrings).forEach { s ->
            assertTrue(s.synneraSectionAbout.isNotBlank())
            assertTrue(s.synneraSectionProducts.isNotBlank())
            assertTrue(s.synneraSectionEducation.isNotBlank())
            assertTrue(s.synneraSectionDesigns.isNotBlank())
            assertTrue(s.synneraSectionOffers.isNotBlank())
            assertTrue(s.synneraSectionBrochures.isNotBlank())
            assertTrue(s.synneraSectionContact.isNotBlank())
            assertTrue(s.synneraProductAllProducts.isNotBlank())
            assertTrue(s.synneraProductMoreOnWebsite.isNotBlank())
            assertTrue(s.synneraProductFeaturesTitle.isNotBlank())
            assertTrue(s.synneraEducationManufacturingFallback.isNotBlank())
            assertTrue(s.synneraEducationCapabilitiesFallback.isNotBlank())
        }
        assertFalse(GujaratiStrings.synneraProductMoreOnWebsite.contains("સિન્નેરા"))
        assertTrue(GujaratiStrings.synneraProductMoreOnWebsite.contains("સિનેરા"))
    }
}
