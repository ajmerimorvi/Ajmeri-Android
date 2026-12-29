package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.synnera.SYNNERA_DEFAULT_PHONE
import com.example.feature.synnera.SYNNERA_DEFAULT_WEBSITE
import com.example.feature.synnera.SYNNERA_DEFAULT_WHATSAPP
import com.example.feature.synnera.SYNNERA_FALLBACK_GOLD_HEX
import com.example.feature.synnera.SYNNERA_FALLBACK_PRIMARY_HEX
import com.example.feature.synnera.SYNNERA_FALLBACK_TAGLINE
import com.example.feature.synnera.SYNNERA_SITE_GU_JSON_URL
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

    @Test
    fun gujaratiSiteOverlay_usesGujaratiTextMatchesSlugsAndKeepsSiteJsonAssets() {
        assertEquals("https://www.synnera.com/content/site.gu.json", SYNNERA_SITE_GU_JSON_URL)

        val siteEn = SynneraSiteJson(
            brand = SynneraSiteBrand(
                name = "Synnera",
                legalName = "Synnera Foams Pvt Ltd",
                tagline = "Let your Life Flow",
                primaryColor = "#330066",
                phone = "9999900001",
                whatsapp = "9999900002",
                email = "hello@synnera.com",
                address = "Morbi, Gujarat, India",
                website = "https://www.synnera.com",
            ),
            home = SynneraSiteHome(
                headline = "English Headline",
                subheadline = "English Sub",
                body = "English Body",
                heroImage = "/images/en-hero.jpg",
                ctaPrimary = "Explore",
            ),
            about = SynneraSiteAbout(
                title = "About Us",
                body = "English About",
                image = "/images/en-about.jpg",
            ),
            products = listOf(
                SynneraSiteProduct(
                    title = "Memory Foam",
                    slug = "memory-foam",
                    category = "Mattress",
                    description = "English description",
                    image = "/images/memory.jpg",
                    pageUrl = "/products/memory-foam",
                    features = listOf("Soft"),
                ),
                SynneraSiteProduct(
                    title = "Hotel & Resort Mattresses",
                    slug = null,
                    category = "Hospitality",
                    description = "Built for hotels",
                    image = "/images/hotel.jpg",
                    pageUrl = "/hotel-mattresses",
                    features = listOf("Durable"),
                ),
                SynneraSiteProduct(
                    title = "Untranslated Cushion",
                    slug = "untranslated-cushion",
                    category = "Accessories",
                    description = "English only item",
                    image = "/images/cushion.jpg",
                    pageUrl = "/products/untranslated-cushion",
                    features = listOf("Washable"),
                ),
            ),
            manufacturing = SynneraSiteManufacturing(
                title = "Manufacturing",
                body = "EN Mfg Body",
                steps = listOf(SynneraSiteStep(title = "Pouring", text = "EN Step")),
            ),
            capabilities = SynneraSiteCapabilities(
                title = "Capabilities",
                body = "EN Cap Body",
                items = listOf("CNC Cutting"),
            ),
        )

        val siteGu = SynneraSiteJson(
            brand = SynneraSiteBrand(
                name = "સિન્નેરા",
                legalName = "સિન્નેરા ફોમ્સ પ્રા. લિ.",
                tagline = "તમારું જીવન વહેવા દો",
                primaryColor = "#000000",
                phone = "1111111111",
                whatsapp = "2222222222",
                email = "wrong@example.com",
                address = "મોરબી, ગુજરાત",
                website = "https://evil.example.com",
            ),
            home = SynneraSiteHome(
                headline = "સિન્નેરા આરામદાયક ગાદલા",
                subheadline = "સારી ઊંઘ",
                body = "ગુજરાતી વિગત",
                heroImage = "/images/wrong-hero.jpg",
                ctaPrimary = "વધુ જુઓ",
            ),
            about = SynneraSiteAbout(
                title = "સિન્નેરા વિશે",
                body = "ગુજરાતી પરિચય",
                image = "/images/wrong-about.jpg",
            ),
            products = listOf(
                SynneraSiteProduct(
                    title = "મેમરી ફોમ",
                    slug = "memory-foam",
                    category = "ગાદલા",
                    description = "સિન્નેરા ગુજરાતી વર્ણન",
                    image = "/images/wrong-memory.jpg",
                    pageUrl = "/wrong-url",
                    features = listOf("નરમ"),
                ),
                SynneraSiteProduct(
                    title = "હોટેલ ગાદલા",
                    slug = "hotel-and-resort-mattresses",
                    category = "હોટેલ",
                    description = "હોટેલ માટે ઉત્તમ",
                    image = "/images/wrong-hotel.jpg",
                    pageUrl = "/wrong-hotel",
                    features = listOf("ટકાઉ"),
                ),
            ),
            manufacturing = SynneraSiteManufacturing(
                title = "ઉત્પાદન પ્રક્રિયા",
                body = "ગુજરાતી ઉત્પાદન",
                steps = listOf(SynneraSiteStep(title = "ફોમિંગ", text = "ચોક્કસ પ્રક્રિયા")),
            ),
            capabilities = SynneraSiteCapabilities(
                title = "ક્ષમતાઓ",
                body = "ગુજરાતી ક્ષમતા",
                items = listOf("કસ્ટમ કટિંગ"),
            ),
        )

        val merged = mergeSynneraBrandHub(
            dbHub = null,
            site = siteEn,
            siteGu = siteGu,
            language = AppLanguage.GUJARATI,
        )!!

        // Gujarati text + normalized brand spelling "સિનેરા"
        assertEquals("સિનેરા", merged.brand.name)
        assertEquals("સિનેરા ફોમ્સ પ્રા. લિ.", merged.brand.legalName)
        assertEquals("તમારું જીવન વહેવા દો", merged.brand.tagline)
        assertEquals("સિનેરા આરામદાયક ગાદલા", merged.hero.headline)
        assertEquals("સારી ઊંઘ", merged.hero.subheadline)
        assertEquals("ગુજરાતી વિગત", merged.hero.body)
        assertEquals("વધુ જુઓ", merged.hero.ctaPrimary)
        assertEquals("સિનેરા વિશે", merged.about?.title)
        assertEquals("ગુજરાતી પરિચય", merged.about?.body)

        // Images, links, phone, WhatsApp, email, website & colours ALWAYS from site.json
        assertEquals("#330066", merged.brand.primaryColor)
        assertEquals("9999900001", merged.contact.phone)
        assertEquals("9999900002", merged.contact.whatsapp)
        assertEquals("https://www.synnera.com", merged.contact.website)
        assertEquals("મોરબી, ગુજરાત\nhello@synnera.com", merged.contact.note)
        assertEquals("https://www.synnera.com/images/en-hero.jpg", merged.hero.heroImageUrl)
        assertEquals("https://www.synnera.com/images/en-about.jpg", merged.about?.imageUrl)

        // Products: slug match, slugified-title match, and missing Gujarati staying in English
        assertEquals(3, merged.products.size)
        val p0 = merged.products[0]
        assertEquals("મેમરી ફોમ", p0.name)
        assertEquals("સિનેરા ગુજરાતી વર્ણન", p0.description)
        assertEquals("ગાદલા", p0.category)
        assertEquals(listOf("નરમ"), p0.features)
        assertEquals("https://www.synnera.com/images/memory.jpg", p0.safeImageUrl)
        assertEquals("https://www.synnera.com/products/memory-foam", p0.safeProductUrl)

        val p1 = merged.products[1]
        assertEquals("હોટેલ ગાદલા", p1.name)
        assertEquals("https://www.synnera.com/images/hotel.jpg", p1.safeImageUrl)
        assertEquals("https://www.synnera.com/hotel-mattresses", p1.safeProductUrl)

        val p2 = merged.products[2]
        assertEquals("Untranslated Cushion", p2.name)
        assertEquals("English only item", p2.description)
        assertEquals("https://www.synnera.com/images/cushion.jpg", p2.safeImageUrl)
        assertEquals("https://www.synnera.com/products/untranslated-cushion", p2.safeProductUrl)

        // Manufacturing & capabilities in Gujarati
        assertEquals("ઉત્પાદન પ્રક્રિયા", merged.education?.manufacturingTitle)
        assertEquals("ગુજરાતી ઉત્પાદન", merged.education?.manufacturingBody)
        assertEquals("ફોમિંગ", merged.education?.manufacturingSteps?.firstOrNull()?.title)
        assertEquals("ક્ષમતાઓ", merged.education?.capabilitiesTitle)
        assertEquals(listOf("કસ્ટમ કટિંગ"), merged.education?.capabilitiesItems)

        // English mode ignores site.gu.json completely
        val mergedEn = mergeSynneraBrandHub(
            dbHub = null,
            site = siteEn,
            siteGu = siteGu,
            language = AppLanguage.ENGLISH,
        )!!
        assertEquals("Synnera", mergedEn.brand.name)
        assertEquals("English Headline", mergedEn.hero.headline)
        assertEquals("Memory Foam", mergedEn.products[0].name)
        assertEquals("Manufacturing", mergedEn.education?.manufacturingTitle)
    }

    @Test
    fun gujaratiMissingSiteGu_fallsBackToGujaratiDatabaseContentKeepingSiteAssets() {
        val dbHub = SynneraBrandHubResponse(
            language = "gu",
            brand = SynneraBrandInfo(name = "સિન્નેરા", tagline = "ગુજરાતી ટેગલાઇન"),
            sections = listOf(
                SynneraBrandHubSection(
                    type = "hero",
                    enabled = true,
                    title = "ડેટાબેઝ હેડલાઇન",
                    subtitle = "ડેટાબેઝ સબ",
                    body = "ડેટાબેઝ બોડી",
                ),
                SynneraBrandHubSection(
                    type = "about",
                    enabled = true,
                    title = "ડેટાબેઝ વિશે",
                    body = "ડેટાબેઝ પરિચય",
                ),
                SynneraBrandHubSection(
                    type = "products",
                    enabled = true,
                    title = "ઉત્પાદનો",
                    items = listOf(
                        buildJsonObject {
                            put("id", "db-p1")
                            put("slug", "memory-foam")
                            put("name", "ડેટાબેઝ મેમરી ફોમ")
                            put("description", "ગુજરાતી DB વર્ણન")
                        },
                    ),
                ),
                SynneraBrandHubSection(
                    type = "education",
                    enabled = true,
                    title = "માહિતી",
                    items = listOf(
                        buildJsonObject {
                            put("id", "e1")
                            put("title", "ફોમ શિક્ષણ")
                            put("body", "ગુજરાતી DB શિક્ષણ")
                        },
                    ),
                ),
                SynneraBrandHubSection(
                    type = "contact",
                    enabled = true,
                    note = "ડેટાબેઝ સરનામું",
                ),
            ),
        )

        val siteEn = SynneraSiteJson(
            brand = SynneraSiteBrand(
                name = "Synnera",
                primaryColor = "#551188",
                phone = "8888877777",
                email = "info@synnera.com",
                address = "English Address",
            ),
            home = SynneraSiteHome(
                headline = "English Headline",
                heroImage = "/images/hero.jpg",
            ),
            about = SynneraSiteAbout(
                title = "English About",
                body = "English About Body",
                image = "/images/about.jpg",
            ),
            products = listOf(
                SynneraSiteProduct(
                    title = "Memory Foam",
                    slug = "memory-foam",
                    image = "/images/memory.jpg",
                    pageUrl = "/products/memory-foam",
                ),
            ),
            manufacturing = SynneraSiteManufacturing(
                title = "EN Manufacturing",
                steps = listOf(SynneraSiteStep(title = "EN Step", text = "EN Text")),
            ),
        )

        val merged = mergeSynneraBrandHub(
            dbHub = dbHub,
            site = siteEn,
            siteGu = null,
            language = AppLanguage.GUJARATI,
        )!!

        // Gujarati DB text wins over English site.json when site.gu.json fails
        assertEquals("સિનેરા", merged.brand.name)
        assertEquals("ગુજરાતી ટેગલાઇન", merged.brand.tagline)
        assertEquals("ડેટાબેઝ હેડલાઇન", merged.hero.headline)
        assertEquals("ડેટાબેઝ સબ", merged.hero.subheadline)
        assertEquals("ડેટાબેઝ બોડી", merged.hero.body)
        assertEquals("ડેટાબેઝ વિશે", merged.about?.title)
        assertEquals("ડેટાબેઝ પરિચય", merged.about?.body)
        assertEquals("ડેટાબેઝ મેમરી ફોમ", merged.products.first().name)
        assertEquals("ગુજરાતી DB વર્ણન", merged.products.first().description)
        assertTrue(merged.education?.manufacturingSteps.orEmpty().isEmpty())
        assertEquals("ફોમ શિક્ષણ", merged.education?.dbItems?.firstOrNull()?.title)
        assertEquals("ડેટાબેઝ સરનામું\ninfo@synnera.com", merged.contact.note)

        // Images, links, phone & colours still come from site.json
        assertEquals("#551188", merged.brand.primaryColor)
        assertEquals("8888877777", merged.contact.phone)
        assertEquals("https://www.synnera.com/images/hero.jpg", merged.hero.heroImageUrl)
        assertEquals("https://www.synnera.com/images/about.jpg", merged.about?.imageUrl)
        assertEquals("https://www.synnera.com/images/memory.jpg", merged.products.first().safeImageUrl)
        assertEquals("https://www.synnera.com/products/memory-foam", merged.products.first().safeProductUrl)
    }

    @Test
    fun gujaratiMissingSiteGuAndNoDb_fallsBackSafelyToSiteJsonWithoutBlankTab() {
        val siteEn = SynneraSiteJson(
            brand = SynneraSiteBrand(name = "Synnera", primaryColor = "#330066"),
            home = SynneraSiteHome(headline = "English Fallback", heroImage = "/images/hero.jpg"),
            products = listOf(
                SynneraSiteProduct(title = "Foam X", slug = "foam-x", image = "/images/x.jpg"),
            ),
        )

        val merged = mergeSynneraBrandHub(
            dbHub = null,
            site = siteEn,
            siteGu = null,
            language = AppLanguage.GUJARATI,
        )
        assertNotNull(merged)
        merged!!
        assertEquals("સિનેરા", merged.brand.name)
        assertEquals("English Fallback", merged.hero.headline)
        assertEquals("https://www.synnera.com/images/hero.jpg", merged.hero.heroImageUrl)
        assertEquals(1, merged.products.size)
        assertEquals("https://www.synnera.com/images/x.jpg", merged.products.first().safeImageUrl)
    }
}
