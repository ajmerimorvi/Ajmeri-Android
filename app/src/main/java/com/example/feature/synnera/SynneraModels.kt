package com.example.feature.synnera

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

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
        get() = imageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

    val cleanTitle: String?
        get() = title?.trim()?.takeIf { it.isNotEmpty() }

    val cleanBody: String?
        get() = body?.trim()?.takeIf { it.isNotEmpty() }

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

@Serializable
data class SynneraBrandInfo(
    @SerialName("name") val name: String? = null,
    @SerialName("legal_name") val legalName: String? = null,
    @SerialName("tagline") val tagline: String? = null,
    @SerialName("primary_color") val primaryColor: String? = null,
    @SerialName("gold_color") val goldColor: String? = null,
) {
    val resolvedName: String
        get() = name?.trim()?.takeIf { it.isNotEmpty() } ?: "Synnera"

    val resolvedTagline: String
        get() = tagline?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_TAGLINE

    companion object {
        const val DEFAULT_TAGLINE = "Let your Life Flow"
        const val DEFAULT_PRIMARY_HEX = "#330066"
        const val DEFAULT_GOLD_HEX = "#FFD700"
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
        get() = (type ?: sectionType ?: key).orEmpty().trim().lowercase()

    val resolvedTitle: String?
        get() = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: (content as? JsonObject)?.stringField("title")
            ?: (data as? JsonObject)?.stringField("title")

    val resolvedBody: String?
        get() = body?.trim()?.takeIf { it.isNotEmpty() }
            ?: (content as? JsonObject)?.stringField("body", "text", "description")
            ?: (data as? JsonObject)?.stringField("body", "text", "description")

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
            note = note?.trim()?.takeIf { it.isNotEmpty() }
                ?: body?.trim()?.takeIf { it.isNotEmpty() }
                ?: obj?.stringField("note", "body", "text"),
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

data class SynneraProductItem(
    val id: String? = null,
    val name: String? = null,
    val category: String? = null,
    val description: String? = null,
    val primaryImageUrl: String? = null,
    val productUrl: String? = null,
) {
    val safeImageUrl: String?
        get() = primaryImageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
}

data class SynneraDesignItem(
    val id: String? = null,
    val title: String? = null,
    val caption: String? = null,
    val imageUrl: String? = null,
) {
    val safeImageUrl: String?
        get() = imageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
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
        get() = imageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
}

data class SynneraEducationItem(
    val id: String? = null,
    val title: String? = null,
    val body: String? = null,
)

data class SynneraBrochureItem(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val fileUrl: String? = null,
)

data class SynneraContactInfo(
    val website: String? = null,
    val whatsapp: String? = null,
    val phone: String? = null,
    val note: String? = null,
)

internal fun JsonObject.stringField(vararg keys: String): String? {
    for (key in keys) {
        val raw = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()
        if (!raw.isNullOrEmpty() && !raw.equals("null", ignoreCase = true)) {
            return raw
        }
    }
    return null
}

internal fun JsonObject.toProductItem(): SynneraProductItem = SynneraProductItem(
    id = stringField("id", "product_id"),
    name = stringField("name", "title"),
    category = stringField("category", "category_name"),
    description = stringField("description", "summary", "body"),
    primaryImageUrl = stringField("primary_image_url", "image_url"),
    productUrl = stringField("product_url", "url", "website_url"),
)

internal fun JsonObject.toDesignItem(): SynneraDesignItem = SynneraDesignItem(
    id = stringField("id", "design_id"),
    title = stringField("title", "name"),
    caption = stringField("caption", "description", "subtitle"),
    imageUrl = stringField("image_url", "primary_image_url"),
)

internal fun JsonObject.toOfferItem(): SynneraOfferItem = SynneraOfferItem(
    id = stringField("id", "offer_id"),
    campaignId = stringField("campaign_id"),
    advertisementId = stringField("advertisement_id"),
    imageUrl = stringField("image_url", "primary_image_url"),
    title = stringField("title", "name"),
    body = stringField("body", "description"),
    ctaLabel = stringField("cta_label"),
    destinationType = stringField("destination_type"),
    destinationValue = stringField("destination_value"),
)

internal fun JsonObject.toEducationItem(): SynneraEducationItem = SynneraEducationItem(
    id = stringField("id"),
    title = stringField("title", "name"),
    body = stringField("body", "description", "content"),
)

internal fun JsonObject.toBrochureItem(): SynneraBrochureItem = SynneraBrochureItem(
    id = stringField("id", "brochure_id"),
    title = stringField("title", "name"),
    description = stringField("description", "body", "subtitle"),
    fileUrl = stringField("file_url", "url", "brochure_url"),
)
