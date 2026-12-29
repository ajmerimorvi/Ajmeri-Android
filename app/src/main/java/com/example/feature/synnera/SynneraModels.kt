package com.example.feature.synnera

import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

const val SYNNERA_WEBSITE_ORIGIN = "https://www.synnera.com"
const val SYNNERA_SITE_JSON_URL = "$SYNNERA_WEBSITE_ORIGIN/content/site.json"
const val SYNNERA_SITE_GU_JSON_URL = "$SYNNERA_WEBSITE_ORIGIN/content/site.gu.json"
const val SYNNERA_DEFAULT_PHONE = "8866670222"
const val SYNNERA_DEFAULT_WHATSAPP = "8866670222"
const val SYNNERA_DEFAULT_WEBSITE = SYNNERA_WEBSITE_ORIGIN
const val SYNNERA_FALLBACK_TAGLINE = "Let your Life Flow"
const val SYNNERA_FALLBACK_PRIMARY_HEX = "#330066"
const val SYNNERA_FALLBACK_GOLD_HEX = "#FFD700"

private val SYNNERA_HEX_COLOR_STRICT_REGEX = Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")
private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")

/**
 * Normalizes Gujarati spelling of the brand name across all Synnera text from both sources.
 */
fun normalizeSynneraBrandText(raw: String): String =
    raw.replace("સિન્નેરા", "સિનેરા")

fun normalizeSynneraBrandTextOrNull(raw: String?): String? =
    raw?.trim()?.takeIf { it.isNotEmpty() }?.let(::normalizeSynneraBrandText)

/**
 * Accepts only https:// image URLs.
 * Relative paths starting with "/" (and not "//") are prefixed with https://www.synnera.com.
 * Any other scheme (http://, javascript:, data:, file:, protocol-relative "//") is rejected.
 */
fun resolveSynneraHttpsImageUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null
    val candidate = when {
        trimmed.startsWith("//") -> return null
        trimmed.startsWith("/") -> "$SYNNERA_WEBSITE_ORIGIN$trimmed"
        else -> trimmed
    }
    if (!candidate.startsWith("https://", ignoreCase = true)) return null
    if (candidate.length <= "https://".length) return null
    return candidate
}

/**
 * Converts a product title to a URL slug: lowercased, "&" -> "and", non-alphanumerics -> "-".
 */
fun slugifySynneraProductTitle(title: String): String =
    title.trim()
        .lowercase(Locale.ROOT)
        .replace("&", "and")
        .replace(NON_ALNUM_REGEX, "-")
        .trim('-')

/**
 * Builds the canonical product detail URL on synnera.com:
 * - If pageUrl is present (relative "/" or https://), return it.
 * - Otherwise build from slug (or slugified title).
 * - Special case: slug "hotel-mattresses" -> https://www.synnera.com/hotel-mattresses.
 */
fun buildSynneraProductUrl(
    pageUrl: String?,
    slug: String? = null,
    title: String? = null,
): String? {
    val resolvedPageUrl = resolveSynneraHttpsImageUrl(pageUrl)
    if (resolvedPageUrl != null) return resolvedPageUrl

    val effectiveSlug = slug?.trim()?.takeIf { it.isNotEmpty() }
        ?.let(::slugifySynneraProductTitle)
        ?.takeIf { it.isNotEmpty() }
        ?: title?.let(::slugifySynneraProductTitle)?.takeIf { it.isNotEmpty() }
        ?: return null

    return if (effectiveSlug == "hotel-mattresses") {
        "$SYNNERA_WEBSITE_ORIGIN/hotel-mattresses"
    } else {
        "$SYNNERA_WEBSITE_ORIGIN/products/$effectiveSlug"
    }
}

private fun validHexOrNull(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return trimmed.takeIf { SYNNERA_HEX_COLOR_STRICT_REGEX.matches(it) }
}

// ---------------------------------------------------------------------------
// Existing Ad / Placement models (preserved for banner, sponsored card & admin)
// ---------------------------------------------------------------------------

@Serializable
data class SynneraPlacement(
    @SerialName("campaign_id") val campaignId: String? = null,
    @SerialName("advertisement_id") val advertisementId: String? = null,
    @SerialName("placement_key") val placementKey: String? = null,
    @SerialName("format") val format: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("cta_label") val ctaLabel: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("image_alt") val imageAlt: String? = null,
    @SerialName("destination_type") val destinationType: String? = null,
    @SerialName("destination_value") val destinationValue: String? = null,
    @SerialName("product_id") val productId: String? = null,
    @SerialName("brochure_id") val brochureId: String? = null,
    @SerialName("settings") val settings: JsonElement? = null,
) {
    val safeHttpsImageUrl: String?
        get() = resolveSynneraHttpsImageUrl(imageUrl)

    val cleanTitle: String?
        get() = normalizeSynneraBrandTextOrNull(title)

    val cleanBody: String?
        get() = normalizeSynneraBrandTextOrNull(body)

    val hasRenderableContent: Boolean
        get() = cleanTitle != null || cleanBody != null || safeHttpsImageUrl != null

    /**
     * Stable identifier for impression deduplication of a displayed creative.
     */
    fun creativeKey(fallbackPlacementKey: String): String =
        listOf(
            placementKey?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackPlacementKey,
            campaignId?.trim().orEmpty(),
            advertisementId?.trim().orEmpty(),
            cleanTitle.orEmpty(),
        ).joinToString(separator = "|")
}

// ---------------------------------------------------------------------------
// Database RPC models (`synnera_get_public_brand_hub`)
// ---------------------------------------------------------------------------

@Serializable
data class SynneraBrandInfo(
    @SerialName("name") val name: String? = null,
    @SerialName("legal_name") val legalName: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("primary_color") val primaryColor: String? = null,
    @SerialName("gold_color") val goldColor: String? = null,
) {
    val resolvedName: String
        get() = normalizeSynneraBrandTextOrNull(name) ?: "Synnera"

    val resolvedTagline: String
        get() = normalizeSynneraBrandTextOrNull(tagline) ?: DEFAULT_TAGLINE

    companion object {
        const val DEFAULT_TAGLINE = SYNNERA_FALLBACK_TAGLINE
        const val DEFAULT_PRIMARY_HEX = SYNNERA_FALLBACK_PRIMARY_HEX
        const val DEFAULT_GOLD_HEX = SYNNERA_FALLBACK_GOLD_HEX
    }
}

@Serializable
data class SynneraBrandHubSection(
    @SerialName("type") val type: String? = null,
    @SerialName("section_type") val sectionType: String? = null,
    @SerialName("key") val key: String? = null,
    @SerialName("enabled") val enabled: Boolean? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("note") val note: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("whatsapp") val whatsapp: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("items") val items: List<JsonObject>? = null,
    @SerialName("content") val content: JsonElement? = null,
    @SerialName("data") val data: JsonElement? = null,
    @SerialName("contact") val contact: JsonObject? = null,
) {
    val isEnabled: Boolean
        get() = enabled != false

    val normalizedType: String
        get() = (type ?: sectionType ?: key).orEmpty().trim().lowercase(Locale.ROOT)

    val resolvedTitle: String?
        get() = normalizeSynneraBrandTextOrNull(title)
            ?: normalizeSynneraBrandTextOrNull((content as? JsonObject)?.stringField("title"))
            ?: normalizeSynneraBrandTextOrNull((data as? JsonObject)?.stringField("title"))

    val resolvedBody: String?
        get() = normalizeSynneraBrandTextOrNull(body)
            ?: normalizeSynneraBrandTextOrNull((content as? JsonObject)?.stringField("body", "text", "description"))
            ?: normalizeSynneraBrandTextOrNull((data as? JsonObject)?.stringField("body", "text", "description"))

    fun resolvedItemObjects(): List<JsonObject> {
        if (!items.isNullOrEmpty()) return items
        val fromContent = extractObjectList(content)
        if (fromContent.isNotEmpty()) return fromContent
        return extractObjectList(data)
    }

    fun resolvedContact(): SynneraContactInfo {
        val obj = contact
            ?: (content as? JsonObject)
            ?: (data as? JsonObject)
        return SynneraContactInfo(
            website = website?.trim()?.takeIf { it.isNotEmpty() } ?: obj?.stringField("website", "website_url"),
            whatsapp = whatsapp?.trim()?.takeIf { it.isNotEmpty() } ?: obj?.stringField("whatsapp", "whatsapp_url", "whatsapp_number"),
            phone = phone?.trim()?.takeIf { it.isNotEmpty() } ?: obj?.stringField("phone", "phone_number", "call"),
            note = normalizeSynneraBrandTextOrNull(note)
                ?: normalizeSynneraBrandTextOrNull(body)
                ?: normalizeSynneraBrandTextOrNull(obj?.stringField("note", "body", "text")),
        )
    }

    private fun extractObjectList(element: JsonElement?): List<JsonObject> = when (element) {
        is JsonArray -> element.mapNotNull { it as? JsonObject }
        is JsonObject -> {
            val nested = element["items"] as? JsonArray
            nested?.mapNotNull { it as? JsonObject }.orEmpty()
        }
        else -> emptyList()
    }
}

@Serializable
data class SynneraBrandHubResponse(
    @SerialName("language") val language: String? = null,
    @SerialName("brand") val brand: SynneraBrandInfo? = null,
    @SerialName("sections") val sections: List<SynneraBrandHubSection>? = null,
)

// ---------------------------------------------------------------------------
// Website JSON DTOs (`https://www.synnera.com/content/site.json`)
// ---------------------------------------------------------------------------

@Serializable
data class SynneraSiteJson(
    val home: SynneraSiteHome? = null,
    val about: SynneraSiteAbout? = null,
    val products: List<SynneraSiteProduct>? = null,
    val manufacturing: SynneraSiteManufacturing? = null,
    val capabilities: SynneraSiteCapabilities? = null,
    val brand: SynneraSiteBrand? = null,
)

@Serializable
data class SynneraSiteHome(
    val headline: String? = null,
    val subheadline: String? = null,
    val body: String? = null,
    val heroImage: String? = null,
    val ctaPrimary: String? = null,
)

@Serializable
data class SynneraSiteAbout(
    val title: String? = null,
    val body: String? = null,
    val image: String? = null,
)

@Serializable
data class SynneraSiteProduct(
    val title: String? = null,
    val slug: String? = null,
    val category: String? = null,
    val description: String? = null,
    val image: String? = null,
    val pageUrl: String? = null,
    val features: List<String>? = null,
)

@Serializable
data class SynneraSiteManufacturing(
    val title: String? = null,
    val body: String? = null,
    val steps: List<SynneraSiteStep>? = null,
)

@Serializable
data class SynneraSiteStep(
    val title: String? = null,
    val text: String? = null,
)

@Serializable
data class SynneraSiteCapabilities(
    val title: String? = null,
    val body: String? = null,
    val items: List<String>? = null,
)

@Serializable
data class SynneraSiteBrand(
    val name: String? = null,
    val legalName: String? = null,
    val tagline: String? = null,
    val primaryColor: String? = null,
    val phone: String? = null,
    val whatsapp: String? = null,
    val email: String? = null,
    val address: String? = null,
    val website: String? = null,
)

// ---------------------------------------------------------------------------
// Merged Brand Hub Domain Models (exact section order:
// hero, about, products, education, designs, offers, brochures, contact)
// ---------------------------------------------------------------------------

enum class SynneraHubSectionKind {
    HERO,
    ABOUT,
    PRODUCTS,
    EDUCATION,
    DESIGNS,
    OFFERS,
    BROCHURES,
    CONTACT,
}

data class SynneraHeroContent(
    val headline: String,
    val subheadline: String,
    val body: String? = null,
    val heroImageUrl: String? = null,
    val ctaPrimary: String? = null,
    val legalName: String? = null,
)

data class SynneraAboutContent(
    val title: String? = null,
    val body: String? = null,
    val imageUrl: String? = null,
) {
    val hasContent: Boolean
        get() = !body.isNullOrBlank() || !imageUrl.isNullOrBlank()
}

data class SynneraProductItem(
    val id: String? = null,
    val name: String? = null,
    val slug: String? = null,
    val category: String? = null,
    val description: String? = null,
    val primaryImageUrl: String? = null,
    val productUrl: String? = null,
    val features: List<String> = emptyList(),
) {
    val safeImageUrl: String?
        get() = resolveSynneraHttpsImageUrl(primaryImageUrl)

    val safeProductUrl: String?
        get() = buildSynneraProductUrl(pageUrl = productUrl, slug = slug, title = name)
}

data class SynneraDesignItem(
    val id: String? = null,
    val title: String? = null,
    val caption: String? = null,
    val imageUrl: String? = null,
) {
    val safeImageUrl: String?
        get() = resolveSynneraHttpsImageUrl(imageUrl)
}

data class SynneraOfferItem(
    val id: String? = null,
    val campaignId: String? = null,
    val advertisementId: String? = null,
    val imageUrl: String? = null,
    val title: String? = null,
    val body: String? = null,
    val ctaLabel: String? = null,
    val destinationType: String? = null,
    val destinationValue: String? = null,
) {
    val safeImageUrl: String?
        get() = resolveSynneraHttpsImageUrl(imageUrl)
}

data class SynneraEducationItem(
    val id: String? = null,
    val title: String? = null,
    val body: String? = null,
)

data class SynneraEducationContent(
    val title: String? = null,
    val manufacturingTitle: String? = null,
    val manufacturingBody: String? = null,
    val manufacturingSteps: List<SynneraEducationItem> = emptyList(),
    val capabilitiesTitle: String? = null,
    val capabilitiesBody: String? = null,
    val capabilitiesItems: List<String> = emptyList(),
    val dbItems: List<SynneraEducationItem> = emptyList(),
) {
    val hasContent: Boolean
        get() = !manufacturingBody.isNullOrBlank() ||
            manufacturingSteps.isNotEmpty() ||
            !capabilitiesBody.isNullOrBlank() ||
            capabilitiesItems.isNotEmpty() ||
            dbItems.isNotEmpty()
}

data class SynneraBrochureItem(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val fileUrl: String? = null,
)

data class SynneraContactInfo(
    val title: String? = null,
    val website: String? = null,
    val whatsapp: String? = null,
    val phone: String? = null,
    val note: String? = null,
)

data class SynneraMergedBrandHub(
    val brand: SynneraBrandInfo,
    val hero: SynneraHeroContent,
    val about: SynneraAboutContent? = null,
    val productsTitle: String? = null,
    val products: List<SynneraProductItem> = emptyList(),
    val education: SynneraEducationContent? = null,
    val designsTitle: String? = null,
    val designs: List<SynneraDesignItem> = emptyList(),
    val offersTitle: String? = null,
    val offers: List<SynneraOfferItem> = emptyList(),
    val brochuresTitle: String? = null,
    val brochures: List<SynneraBrochureItem> = emptyList(),
    val contact: SynneraContactInfo,
    val usedWebsiteContent: Boolean,
    val usedDatabaseContent: Boolean,
    val sectionOrder: List<SynneraHubSectionKind>,
)

/**
 * Pure merge function matching PWA V1.10.2 rules plus Gujarati website overlay (V1.11.0):
 * - Returns null ONLY if website JSON (site / siteGu) and database hub are all unavailable.
 * - Section order: hero, about, products, education, designs, offers, brochures, contact.
 * - designs, offers, and brochures ALWAYS come strictly from the database (hidden if none).
 * - When language is GUJARATI:
 *   - Uses site.gu.json text for brand, home, about, products, manufacturing, capabilities.
 *   - Matches products by slug (or slugified English title if English product has no slug).
 *   - Always takes images, links, phone, WhatsApp, email, website, and colours from site.json.
 *   - Falls back to Gujarati database content when Gujarati website text is missing or site.gu.json fails.
 *   - A product with no Gujarati entry in site.gu.json may stay in English.
 * - When language is ENGLISH: ignores siteGu; existing English behaviour is unchanged.
 * - Applies brand-text normalizer ("સિન્નેરા" -> "સિનેરા") to ALL text from all sources.
 * - Enforces HTTPS-only images (prefixing "/" paths with https://www.synnera.com).
 * - Defaults: primary #330066, gold #FFD700, tagline "Let your Life Flow",
 *   phone/WhatsApp 8866670222, website https://www.synnera.com.
 */
fun mergeSynneraBrandHub(
    dbHub: SynneraBrandHubResponse?,
    site: SynneraSiteJson?,
    siteGu: SynneraSiteJson? = null,
    language: AppLanguage = AppLanguage.ENGLISH,
): SynneraMergedBrandHub? {
    val isGujarati = language == AppLanguage.GUJARATI
    val effectiveSiteGu = if (isGujarati) siteGu else null
    if (dbHub == null && site == null && effectiveSiteGu == null) return null

    val dbSections = dbHub?.sections.orEmpty().filter { it.isEnabled }
    fun findDbSection(type: String): SynneraBrandHubSection? =
        dbSections.firstOrNull { it.normalizedType == type }

    val dbBrand = dbHub?.brand
    val siteBrand = site?.brand
    val guBrand = effectiveSiteGu?.brand

    fun pickLocalized(guText: String?, dbText: String?, enText: String?): String? = if (isGujarati) {
        normalizeSynneraBrandTextOrNull(guText)
            ?: normalizeSynneraBrandTextOrNull(dbText)
            ?: normalizeSynneraBrandTextOrNull(enText)
    } else {
        normalizeSynneraBrandTextOrNull(enText)
            ?: normalizeSynneraBrandTextOrNull(dbText)
    }

    val mergedBrandName = if (isGujarati) {
        normalizeSynneraBrandTextOrNull(guBrand?.name)
            ?: normalizeSynneraBrandTextOrNull(dbBrand?.name)
            ?: "સિનેરા"
    } else {
        normalizeSynneraBrandTextOrNull(siteBrand?.name)
            ?: normalizeSynneraBrandTextOrNull(dbBrand?.name)
            ?: "Synnera"
    }

    val mergedBrand = SynneraBrandInfo(
        name = mergedBrandName,
        legalName = pickLocalized(guBrand?.legalName, dbBrand?.legalName, siteBrand?.legalName),
        tagline = pickLocalized(guBrand?.tagline, dbBrand?.tagline, siteBrand?.tagline)
            ?: SYNNERA_FALLBACK_TAGLINE,
        primaryColor = validHexOrNull(siteBrand?.primaryColor)
            ?: validHexOrNull(dbBrand?.primaryColor)
            ?: SYNNERA_FALLBACK_PRIMARY_HEX,
        goldColor = validHexOrNull(dbBrand?.goldColor)
            ?: SYNNERA_FALLBACK_GOLD_HEX,
    )

    // 1. Hero (image ALWAYS from site.json)
    val dbHero = findDbSection("hero")
    val hero = SynneraHeroContent(
        headline = pickLocalized(effectiveSiteGu?.home?.headline, dbHero?.resolvedTitle, site?.home?.headline)
            ?: mergedBrand.resolvedName,
        subheadline = pickLocalized(effectiveSiteGu?.home?.subheadline, dbHero?.subtitle, site?.home?.subheadline)
            ?: mergedBrand.resolvedTagline,
        body = pickLocalized(effectiveSiteGu?.home?.body, dbHero?.resolvedBody, site?.home?.body),
        heroImageUrl = resolveSynneraHttpsImageUrl(site?.home?.heroImage),
        ctaPrimary = pickLocalized(effectiveSiteGu?.home?.ctaPrimary, null, site?.home?.ctaPrimary),
        legalName = mergedBrand.legalName?.takeIf { !it.equals(mergedBrand.resolvedName, ignoreCase = true) },
    )

    // 2. About (image ALWAYS from site.json)
    val dbAbout = findDbSection("about")
    val about = if (site?.about != null || effectiveSiteGu?.about != null) {
        SynneraAboutContent(
            title = pickLocalized(effectiveSiteGu?.about?.title, dbAbout?.resolvedTitle, site?.about?.title),
            body = pickLocalized(effectiveSiteGu?.about?.body, dbAbout?.resolvedBody, site?.about?.body),
            imageUrl = resolveSynneraHttpsImageUrl(site?.about?.image),
        ).takeIf { it.hasContent }
    } else if (dbAbout != null) {
        SynneraAboutContent(
            title = dbAbout.resolvedTitle,
            body = dbAbout.resolvedBody,
        ).takeIf { it.hasContent }
    } else {
        null
    }

    // 3. Products (match by slug; fallback to slugified English title; images & links ALWAYS from site.json)
    val dbProductsSection = findDbSection("products")
    val dbProducts = dbProductsSection?.resolvedItemObjects()?.map { it.toProductItem() }.orEmpty()

    fun productMatchKey(product: SynneraSiteProduct): String? =
        product.slug?.trim()?.takeIf { it.isNotEmpty() }
            ?.let(::slugifySynneraProductTitle)
            ?.takeIf { it.isNotEmpty() }
            ?: product.title?.let(::slugifySynneraProductTitle)?.takeIf { it.isNotEmpty() }

    val guProductsBySlug: Map<String, SynneraSiteProduct> = if (isGujarati) {
        effectiveSiteGu?.products.orEmpty()
            .mapNotNull { gp -> productMatchKey(gp)?.let { key -> key to gp } }
            .toMap()
    } else {
        emptyMap()
    }

    val siteProducts = site?.products.orEmpty()
        .mapNotNull { p ->
            val enTitle = normalizeSynneraBrandTextOrNull(p.title)
            val slug = p.slug?.trim()?.takeIf { it.isNotEmpty() }
            val matchKey = productMatchKey(p)
            val guMatch = if (isGujarati && matchKey != null) guProductsBySlug[matchKey] else null

            val title = normalizeSynneraBrandTextOrNull(guMatch?.title) ?: enTitle
            val description = normalizeSynneraBrandTextOrNull(guMatch?.description)
                ?: normalizeSynneraBrandTextOrNull(p.description)
            val category = normalizeSynneraBrandTextOrNull(guMatch?.category)
                ?: normalizeSynneraBrandTextOrNull(p.category)
            val guFeatures = guMatch?.features.orEmpty().mapNotNull(::normalizeSynneraBrandTextOrNull)
            val enFeatures = p.features.orEmpty().mapNotNull(::normalizeSynneraBrandTextOrNull)
            val features = if (guFeatures.isNotEmpty()) guFeatures else enFeatures

            // Images and links always come from site.json
            val image = resolveSynneraHttpsImageUrl(p.image)
            val productUrl = buildSynneraProductUrl(pageUrl = p.pageUrl, slug = slug, title = enTitle)

            if (title == null && slug == null && description == null) {
                null
            } else {
                SynneraProductItem(
                    id = slug ?: enTitle?.let(::slugifySynneraProductTitle) ?: title?.let(::slugifySynneraProductTitle),
                    name = title,
                    slug = slug,
                    category = category,
                    description = description,
                    primaryImageUrl = image,
                    productUrl = productUrl,
                    features = features,
                )
            }
        }

    val products = when {
        isGujarati && effectiveSiteGu == null && dbProducts.isNotEmpty() -> {
            // site.gu.json failed/missing -> prefer Gujarati DB products, filling images/links from site.json when slugs match
            val siteBySlug = site?.products.orEmpty()
                .mapNotNull { sp -> productMatchKey(sp)?.let { key -> key to sp } }
                .toMap()
            dbProducts.map { dbProd ->
                val dbKey = dbProd.slug?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let(::slugifySynneraProductTitle)
                    ?.takeIf { it.isNotEmpty() }
                    ?: dbProd.name?.let(::slugifySynneraProductTitle)?.takeIf { it.isNotEmpty() }
                val sp = dbKey?.let { siteBySlug[it] }
                if (sp != null) {
                    val enSlug = sp.slug?.trim()?.takeIf { it.isNotEmpty() } ?: dbProd.slug
                    dbProd.copy(
                        primaryImageUrl = resolveSynneraHttpsImageUrl(sp.image) ?: dbProd.primaryImageUrl,
                        productUrl = buildSynneraProductUrl(
                            pageUrl = sp.pageUrl,
                            slug = enSlug,
                            title = sp.title ?: dbProd.name,
                        ) ?: dbProd.productUrl,
                    )
                } else {
                    dbProd
                }
            }
        }
        siteProducts.isNotEmpty() -> siteProducts
        else -> dbProducts
    }

    // 4. Education (manufacturing steps + capabilities)
    val dbEducationSection = findDbSection("education")
    val dbEducationItems = dbEducationSection?.resolvedItemObjects()
        ?.map { it.toEducationItem() }
        ?.filter { it.title != null || it.body != null }
        .orEmpty()

    fun mapSteps(raw: List<SynneraSiteStep>?): List<SynneraEducationItem> =
        raw.orEmpty().mapIndexedNotNull { idx, step ->
            val title = normalizeSynneraBrandTextOrNull(step.title)
            val text = normalizeSynneraBrandTextOrNull(step.text)
            if (title == null && text == null) null
            else SynneraEducationItem(id = "mfg_$idx", title = title, body = text)
        }

    val guMfgSteps = mapSteps(effectiveSiteGu?.manufacturing?.steps)
    val guCapItems = effectiveSiteGu?.capabilities?.items.orEmpty().mapNotNull(::normalizeSynneraBrandTextOrNull)
    val guMfgTitle = normalizeSynneraBrandTextOrNull(effectiveSiteGu?.manufacturing?.title)
    val guMfgBody = normalizeSynneraBrandTextOrNull(effectiveSiteGu?.manufacturing?.body)
    val guCapTitle = normalizeSynneraBrandTextOrNull(effectiveSiteGu?.capabilities?.title)
    val guCapBody = normalizeSynneraBrandTextOrNull(effectiveSiteGu?.capabilities?.body)

    val enMfgSteps = mapSteps(site?.manufacturing?.steps)
    val enCapItems = site?.capabilities?.items.orEmpty().mapNotNull(::normalizeSynneraBrandTextOrNull)
    val enMfgTitle = normalizeSynneraBrandTextOrNull(site?.manufacturing?.title)
    val enMfgBody = normalizeSynneraBrandTextOrNull(site?.manufacturing?.body)
    val enCapTitle = normalizeSynneraBrandTextOrNull(site?.capabilities?.title)
    val enCapBody = normalizeSynneraBrandTextOrNull(site?.capabilities?.body)

    val hasGuSiteEducation = guMfgSteps.isNotEmpty() || guMfgBody != null || guCapItems.isNotEmpty() || guCapBody != null
    val preferDbOverEnglishSite = isGujarati && !hasGuSiteEducation && dbEducationItems.isNotEmpty()

    val mfgSteps = when {
        isGujarati && guMfgSteps.isNotEmpty() -> guMfgSteps
        preferDbOverEnglishSite -> emptyList()
        else -> enMfgSteps
    }
    val mfgBody = when {
        isGujarati && guMfgBody != null -> guMfgBody
        preferDbOverEnglishSite -> null
        else -> enMfgBody
    }
    val mfgTitle = when {
        isGujarati && guMfgTitle != null -> guMfgTitle
        preferDbOverEnglishSite -> null
        else -> enMfgTitle
    }
    val capItems = when {
        isGujarati && guCapItems.isNotEmpty() -> guCapItems
        preferDbOverEnglishSite -> emptyList()
        else -> enCapItems
    }
    val capBody = when {
        isGujarati && guCapBody != null -> guCapBody
        preferDbOverEnglishSite -> null
        else -> enCapBody
    }
    val capTitle = when {
        isGujarati && guCapTitle != null -> guCapTitle
        preferDbOverEnglishSite -> null
        else -> enCapTitle
    }
    val hasSiteEducation = mfgSteps.isNotEmpty() || mfgBody != null || capItems.isNotEmpty() || capBody != null

    val education = SynneraEducationContent(
        title = dbEducationSection?.resolvedTitle,
        manufacturingTitle = if (mfgSteps.isNotEmpty() || mfgBody != null) mfgTitle else null,
        manufacturingBody = mfgBody,
        manufacturingSteps = mfgSteps,
        capabilitiesTitle = if (capItems.isNotEmpty() || capBody != null) capTitle else null,
        capabilitiesBody = capBody,
        capabilitiesItems = capItems,
        dbItems = if (hasSiteEducation) emptyList() else dbEducationItems,
    ).takeIf { it.hasContent }

    // 5. Designs — ALWAYS from database only
    val dbDesignsSection = findDbSection("designs")
    val designs = dbDesignsSection?.resolvedItemObjects()
        ?.map { it.toDesignItem() }
        .orEmpty()

    // 6. Offers — ALWAYS from database only
    val dbOffersSection = findDbSection("offers")
    val offers = dbOffersSection?.resolvedItemObjects()
        ?.map { it.toOfferItem() }
        .orEmpty()

    // 7. Brochures — ALWAYS from database only
    val dbBrochuresSection = findDbSection("brochures")
    val brochures = dbBrochuresSection?.resolvedItemObjects()
        ?.map { it.toBrochureItem() }
        ?.filter { it.title != null || it.description != null }
        .orEmpty()

    // 8. Contact (phone, WhatsApp, email, website ALWAYS from site.json; address localized in Gujarati)
    val dbContactSection = findDbSection("contact")
    val dbContact = dbContactSection?.resolvedContact()
    val siteEmail = normalizeSynneraBrandTextOrNull(siteBrand?.email)
    val guAddress = normalizeSynneraBrandTextOrNull(guBrand?.address)
    val enAddress = normalizeSynneraBrandTextOrNull(siteBrand?.address)

    val contactNote = if (isGujarati) {
        when {
            guAddress != null -> listOfNotNull(guAddress, siteEmail).joinToString("\n")
            !dbContact?.note.isNullOrBlank() -> listOfNotNull(dbContact?.note, siteEmail)
                .distinct()
                .joinToString("\n")
            enAddress != null -> listOfNotNull(enAddress, siteEmail).joinToString("\n")
            else -> siteEmail
        }
    } else {
        val siteNoteParts = listOfNotNull(enAddress, siteEmail)
        siteNoteParts.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: dbContact?.note
    }

    val contact = SynneraContactInfo(
        title = dbContactSection?.resolvedTitle,
        website = siteBrand?.website?.trim()?.takeIf { it.isNotEmpty() }
            ?: dbContact?.website
            ?: SYNNERA_DEFAULT_WEBSITE,
        whatsapp = siteBrand?.whatsapp?.trim()?.takeIf { it.isNotEmpty() }
            ?: dbContact?.whatsapp
            ?: SYNNERA_DEFAULT_WHATSAPP,
        phone = siteBrand?.phone?.trim()?.takeIf { it.isNotEmpty() }
            ?: dbContact?.phone
            ?: SYNNERA_DEFAULT_PHONE,
        note = contactNote,
    )

    val sectionOrder = buildList {
        add(SynneraHubSectionKind.HERO)
        if (about != null) add(SynneraHubSectionKind.ABOUT)
        if (products.isNotEmpty()) add(SynneraHubSectionKind.PRODUCTS)
        if (education != null) add(SynneraHubSectionKind.EDUCATION)
        if (designs.isNotEmpty()) add(SynneraHubSectionKind.DESIGNS)
        if (offers.isNotEmpty()) add(SynneraHubSectionKind.OFFERS)
        if (brochures.isNotEmpty()) add(SynneraHubSectionKind.BROCHURES)
        add(SynneraHubSectionKind.CONTACT)
    }

    return SynneraMergedBrandHub(
        brand = mergedBrand,
        hero = hero,
        about = about,
        productsTitle = dbProductsSection?.resolvedTitle,
        products = products,
        education = education,
        designsTitle = dbDesignsSection?.resolvedTitle,
        designs = designs,
        offersTitle = dbOffersSection?.resolvedTitle,
        offers = offers,
        brochuresTitle = dbBrochuresSection?.resolvedTitle,
        brochures = brochures,
        contact = contact,
        usedWebsiteContent = site != null || effectiveSiteGu != null,
        usedDatabaseContent = dbHub != null,
        sectionOrder = sectionOrder,
    )
}

internal fun JsonObject.stringField(vararg keys: String): String? {
    for (key in keys) {
        val raw = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()
        if (!raw.isNullOrEmpty() && !raw.equals("null", ignoreCase = true)) {
            return raw
        }
    }
    return null
}

internal fun JsonObject.toProductItem(): SynneraProductItem {
    val name = normalizeSynneraBrandTextOrNull(stringField("name", "title"))
    val slug = stringField("slug")
    val rawUrl = stringField("product_url", "pageUrl", "url", "website_url")
    val features = (this["features"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        ?.mapNotNull(::normalizeSynneraBrandTextOrNull)
        .orEmpty()
    return SynneraProductItem(
        id = stringField("id", "product_id"),
        name = name,
        slug = slug,
        category = normalizeSynneraBrandTextOrNull(stringField("category", "category_name")),
        description = normalizeSynneraBrandTextOrNull(stringField("description", "summary", "body")),
        primaryImageUrl = resolveSynneraHttpsImageUrl(stringField("primary_image_url", "image_url", "image")),
        productUrl = buildSynneraProductUrl(pageUrl = rawUrl, slug = slug, title = name),
        features = features,
    )
}

internal fun JsonObject.toDesignItem(): SynneraDesignItem = SynneraDesignItem(
    id = stringField("id", "design_id"),
    title = normalizeSynneraBrandTextOrNull(stringField("title", "name")),
    caption = normalizeSynneraBrandTextOrNull(stringField("caption", "description", "subtitle")),
    imageUrl = resolveSynneraHttpsImageUrl(stringField("image_url", "primary_image_url")),
)

internal fun JsonObject.toOfferItem(): SynneraOfferItem = SynneraOfferItem(
    id = stringField("id", "offer_id"),
    campaignId = stringField("campaign_id"),
    advertisementId = stringField("advertisement_id"),
    imageUrl = resolveSynneraHttpsImageUrl(stringField("image_url", "primary_image_url")),
    title = normalizeSynneraBrandTextOrNull(stringField("title", "name")),
    body = normalizeSynneraBrandTextOrNull(stringField("body", "description")),
    ctaLabel = normalizeSynneraBrandTextOrNull(stringField("cta_label")),
    destinationType = stringField("destination_type"),
    destinationValue = stringField("destination_value"),
)

internal fun JsonObject.toEducationItem(): SynneraEducationItem = SynneraEducationItem(
    id = stringField("id"),
    title = normalizeSynneraBrandTextOrNull(stringField("title", "name")),
    body = normalizeSynneraBrandTextOrNull(stringField("body", "description", "content", "text")),
)

internal fun JsonObject.toBrochureItem(): SynneraBrochureItem = SynneraBrochureItem(
    id = stringField("id", "brochure_id"),
    title = normalizeSynneraBrandTextOrNull(stringField("title", "name")),
    description = normalizeSynneraBrandTextOrNull(stringField("description", "body", "subtitle")),
    fileUrl = stringField("file_url", "url", "brochure_url"),
)
