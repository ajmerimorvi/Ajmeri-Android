package com.example.feature.synnera.admin

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.net.URI
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class SynneraAdminTab {
    QUICK_AD,
    CAMPAIGNS,
    ADS,
    PRODUCTS,
    PLACEMENTS,
    ANALYTICS,
    DESIGNS,
    BROCHURES,
    EDUCATION,
    BRAND,
}

enum class SynneraCampaignStatus(val dbValue: String) {
    DRAFT("draft"),
    PENDING_REVIEW("pending_review"),
    APPROVED("approved"),
    SCHEDULED("scheduled"),
    PUBLISHED("published"),
    PAUSED("paused"),
    REJECTED("rejected"),
    ARCHIVED("archived"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        DRAFT -> strings.synneraStatusDraft
        PENDING_REVIEW -> strings.synneraStatusPendingReview
        APPROVED -> strings.synneraStatusApproved
        SCHEDULED -> strings.synneraStatusScheduled
        PUBLISHED -> strings.synneraStatusPublished
        PAUSED -> strings.synneraStatusPaused
        REJECTED -> strings.synneraStatusRejected
        ARCHIVED -> strings.synneraStatusArchived
    }

    companion object {
        fun fromRaw(raw: String?): SynneraCampaignStatus? =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class SynneraCampaignAction(val rpcValue: String) {
    APPROVE("approve"),
    PUBLISH("publish"),
    SCHEDULE("schedule"),
    PAUSE("pause"),
    RESUME("resume"),
    REJECT("reject"),
    ARCHIVE("archive"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        APPROVE -> strings.synneraActionApprove
        PUBLISH -> strings.synneraActionPublish
        SCHEDULE -> strings.synneraActionSchedule
        PAUSE -> strings.synneraActionPause
        RESUME -> strings.synneraActionResume
        REJECT -> strings.synneraActionReject
        ARCHIVE -> strings.synneraActionArchive
    }
}

enum class SynneraPlacementOption(val dbValue: String) {
    DIRECTORY_BANNER("directory_banner"),
    BRAND_HUB("brand_hub"),
    BUSINESS_SPONSORED("business_sponsored"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        DIRECTORY_BANNER -> strings.synneraPlacementDirectoryBanner
        BRAND_HUB -> strings.synneraPlacementBrandHub
        BUSINESS_SPONSORED -> strings.synneraPlacementBusinessSponsored
    }

    companion object {
        fun labelForKey(key: String?, strings: AppStrings): String {
            val matched = entries.firstOrNull { it.dbValue.equals(key?.trim(), ignoreCase = true) }
            return matched?.label(strings) ?: humanizeAnalyticsKey(key.orEmpty())
        }
    }
}

enum class SynneraAdFormat(val dbValue: String) {
    IMAGE("image"),
    TEXT("text"),
    PRODUCT("product"),
    OFFER("offer"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        IMAGE -> strings.synneraAdFormatImage
        TEXT -> strings.synneraAdFormatText
        PRODUCT -> strings.synneraAdFormatProduct
        OFFER -> strings.synneraAdFormatOffer
    }

    companion object {
        fun fromRaw(raw: String?): SynneraAdFormat =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: IMAGE
    }
}

enum class SynneraDestinationType(val dbValue: String) {
    BRAND_HUB("brand_hub"),
    WEBSITE("website"),
    WHATSAPP("whatsapp"),
    PHONE("phone"),
    PRODUCT("product"),
    BROCHURE("brochure"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        BRAND_HUB -> strings.synneraAdDestBrandHub
        WEBSITE -> strings.synneraAdDestWebsite
        WHATSAPP -> strings.synneraAdDestWhatsApp
        PHONE -> strings.synneraAdDestPhone
        PRODUCT -> strings.synneraAdDestProduct
        BROCHURE -> strings.synneraAdDestBrochure
    }

    companion object {
        val quickAdTypes: List<SynneraDestinationType> = listOf(
            WEBSITE,
            WHATSAPP,
            PHONE,
            BRAND_HUB,
        )

        fun fromRaw(raw: String?): SynneraDestinationType =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: BRAND_HUB
    }
}

enum class QuickAdBadgeStatus {
    ACTIVE,
    ENDED,
    STARTS_LATER,
    OFF,
    ;

    fun label(strings: AppStrings): String = when (this) {
        ACTIVE -> strings.synneraQuickStatusActive
        ENDED -> strings.synneraQuickStatusEnded
        STARTS_LATER -> strings.synneraQuickStatusStartsLater
        OFF -> strings.synneraQuickStatusOff
    }
}

enum class SynneraProductStatus(val dbValue: String) {
    DRAFT("draft"),
    PUBLISHED("published"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        DRAFT -> strings.synneraStatusDraft
        PUBLISHED -> strings.synneraStatusPublished
    }

    companion object {
        fun fromRaw(raw: String?): SynneraProductStatus =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: DRAFT
    }
}

enum class SynneraBrochureLanguage(val dbValue: String) {
    GU("gu"),
    EN("en"),
    BOTH("both"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        GU -> strings.synneraBrochureLangGu
        EN -> strings.synneraBrochureLangEn
        BOTH -> strings.synneraBrochureLangBoth
    }

    companion object {
        fun fromRaw(raw: String?): SynneraBrochureLanguage =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: BOTH
    }
}

enum class SynneraBrandSettingKey(
    val dbKey: String,
    val isBilingual: Boolean,
    val isMultiline: Boolean = false,
    val isHexColor: Boolean = false,
) {
    BRAND_NAME("brand_name", isBilingual = true),
    TAGLINE("tagline", isBilingual = true),
    ABOUT("about", isBilingual = true, isMultiline = true),
    WEBSITE("website", isBilingual = false),
    WHATSAPP("whatsapp", isBilingual = false),
    PHONE("phone", isBilingual = false),
    PRIMARY_COLOR("primary_color", isBilingual = false, isHexColor = true),
    GOLD_COLOR("gold_color", isBilingual = false, isHexColor = true),
    ;

    fun label(strings: AppStrings): String = when (this) {
        BRAND_NAME -> strings.synneraBrandKeyBrandName
        TAGLINE -> strings.synneraBrandKeyTagline
        ABOUT -> strings.synneraBrandKeyAbout
        WEBSITE -> strings.synneraBrandKeyWebsite
        WHATSAPP -> strings.synneraBrandKeyWhatsApp
        PHONE -> strings.synneraBrandKeyPhone
        PRIMARY_COLOR -> strings.synneraBrandKeyPrimaryColor
        GOLD_COLOR -> strings.synneraBrandKeyGoldColor
    }
}

// ---- RPC Data Models (all nullable defaults; decoded with ignoreUnknownKeys = true) ----

@Serializable
data class SynneraAdminCampaign(
    @SerialName("id")
    val id: String = "",
    @SerialName("slug")
    val slug: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("starts_at")
    val startsAt: String? = null,
    @SerialName("ends_at")
    val endsAt: String? = null,
    @SerialName("priority")
    val priority: Int? = null,
    @SerialName("placements")
    val placements: List<String>? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
    @SerialName("review_note")
    val reviewNote: String? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
) {
    val cleanPlacements: List<String>
        get() = placements.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }

    val statusEnum: SynneraCampaignStatus?
        get() = SynneraCampaignStatus.fromRaw(status)

    val isQuickAd: Boolean
        get() = slug?.trim()?.startsWith("quick-ad-", ignoreCase = false) == true
}

@Serializable
data class SynneraAdminAd(
    @SerialName("id")
    val id: String = "",
    @SerialName("campaign_id")
    val campaignId: String? = null,
    @SerialName("format")
    val format: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("body_gu")
    val bodyGu: String? = null,
    @SerialName("body_en")
    val bodyEn: String? = null,
    @SerialName("cta_label_gu")
    val ctaLabelGu: String? = null,
    @SerialName("cta_label_en")
    val ctaLabelEn: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("image_alt_gu")
    val imageAltGu: String? = null,
    @SerialName("image_alt_en")
    val imageAltEn: String? = null,
    @SerialName("destination_type")
    val destinationType: String? = null,
    @SerialName("destination_value")
    val destinationValue: String? = null,
    @SerialName("product_id")
    val productId: String? = null,
    @SerialName("brochure_id")
    val brochureId: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
) {
    fun displayTitle(language: AppLanguage): String {
        val gu = titleGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = titleEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en ?: "—"
            AppLanguage.ENGLISH -> en ?: gu ?: "—"
        }
    }
}

data class QuickAdItem(
    val campaign: SynneraAdminCampaign,
    val primaryAd: SynneraAdminAd? = null,
) {
    fun displayTitle(language: AppLanguage): String =
        primaryAd?.displayTitle(language)?.takeIf { it != "—" }
            ?: campaign.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: campaign.slug?.trim().orEmpty()
}

@Serializable
data class SynneraAdminProduct(
    @SerialName("id")
    val id: String = "",
    @SerialName("slug")
    val slug: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("primary_image_url")
    val primaryImageUrl: String? = null,
    @SerialName("product_url")
    val productUrl: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
    @SerialName("specifications")
    val specifications: JsonObject? = null,
) {
    fun displayName(language: AppLanguage): String {
        val gu = nameGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = nameEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en ?: slug.orEmpty()
            AppLanguage.ENGLISH -> en ?: gu ?: slug.orEmpty()
        }
    }

    val safeImageUrl: String?
        get() = primaryImageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

    fun specRows(): List<Pair<String, String>> =
        specifications?.entries?.map { (k, v) ->
            val valueStr = (v as? JsonPrimitive)?.contentOrNull ?: v.toString()
            k to valueStr
        }.orEmpty()
}

@Serializable
data class SynneraPlacementSetting(
    @SerialName("placement_key")
    val placementKey: String = "",
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("settings")
    val settings: JsonObject? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
data class SynneraAdminDesign(
    @SerialName("id")
    val id: String = "",
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("caption_gu")
    val captionGu: String? = null,
    @SerialName("caption_en")
    val captionEn: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("image_alt_gu")
    val imageAltGu: String? = null,
    @SerialName("image_alt_en")
    val imageAltEn: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
) {
    fun displayTitle(language: AppLanguage): String {
        val gu = titleGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = titleEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en ?: "—"
            AppLanguage.ENGLISH -> en ?: gu ?: "—"
        }
    }

    val safeImageUrl: String?
        get() = imageUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
}

@Serializable
data class SynneraAdminBrochure(
    @SerialName("id")
    val id: String = "",
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("language")
    val language: String? = null,
    @SerialName("file_url")
    val fileUrl: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
) {
    fun displayTitle(languagePref: AppLanguage): String {
        val gu = titleGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = titleEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (languagePref) {
            AppLanguage.GUJARATI -> gu ?: en ?: "—"
            AppLanguage.ENGLISH -> en ?: gu ?: "—"
        }
    }

    fun displayDescription(languagePref: AppLanguage): String? {
        val gu = descriptionGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = descriptionEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (languagePref) {
            AppLanguage.GUJARATI -> gu ?: en
            AppLanguage.ENGLISH -> en ?: gu
        }
    }

    val safeFileUrl: String?
        get() = fileUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
}

@Serializable
data class SynneraAdminEducation(
    @SerialName("id")
    val id: String = "",
    @SerialName("slug")
    val slug: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("body_gu")
    val bodyGu: String? = null,
    @SerialName("body_en")
    val bodyEn: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("sort_order")
    val sortOrder: Int? = null,
    @SerialName("is_enabled")
    val isEnabled: Boolean? = null,
) {
    fun displayTitle(language: AppLanguage): String {
        val gu = titleGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = titleEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en ?: slug.orEmpty().ifBlank { "—" }
            AppLanguage.ENGLISH -> en ?: gu ?: slug.orEmpty().ifBlank { "—" }
        }
    }

    fun displayBody(language: AppLanguage): String? {
        val gu = bodyGu?.trim()?.takeIf { it.isNotEmpty() }
        val en = bodyEn?.trim()?.takeIf { it.isNotEmpty() }
        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en
            AppLanguage.ENGLISH -> en ?: gu
        }
    }
}

@Serializable
data class SynneraBrandSettingRow(
    @SerialName("setting_key")
    val settingKey: String = "",
    @SerialName("value_en")
    val valueEn: String? = null,
    @SerialName("value_gu")
    val valueGu: String? = null,
    @SerialName("value_json")
    val valueJson: JsonElement? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

sealed interface SynneraAnalyticsView {
    data object Empty : SynneraAnalyticsView
    data class KeyValueCards(val items: List<Pair<String, String>>) : SynneraAnalyticsView
    data class RowCards(val rows: List<List<Pair<String, String>>>) : SynneraAnalyticsView
}

// ---- Validation & Business Rules ----

private val SLUG_REGEX = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
private val DIGITS_10_TO_15_REGEX = Regex("^\\d{10,15}$")
private val PHONE_REGEX = Regex("^\\+?\\d{10,15}$")
private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
private val DIRECT_IMAGE_EXTENSIONS = listOf(".jpg", ".jpeg", ".png", ".webp")

fun isValidSynneraSlug(slug: String?): Boolean {
    val trimmed = slug?.trim() ?: return false
    return SLUG_REGEX.matches(trimmed)
}

fun generateQuickAdSlug(nowMillis: Long = System.currentTimeMillis()): String =
    "quick-ad-${nowMillis.coerceAtLeast(1L).toString(36)}"

fun isValidSynneraHttpsUrl(url: String?, allowBlank: Boolean = true): Boolean {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isEmpty()) return allowBlank
    return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > "https://".length
}

fun isValidBrandWhatsAppDigits(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return true
    return DIGITS_10_TO_15_REGEX.matches(trimmed)
}

fun isValidBrandPhone(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return true
    return PHONE_REGEX.matches(trimmed)
}

fun isValidBrandHexColor(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    return HEX_COLOR_REGEX.matches(trimmed)
}

fun validateBrandSettingInput(
    key: SynneraBrandSettingKey,
    valueEn: String,
    @Suppress("UNUSED_PARAMETER") valueGu: String,
    strings: AppStrings,
): String? {
    val trimmed = valueEn.trim()
    return when (key) {
        SynneraBrandSettingKey.BRAND_NAME,
        SynneraBrandSettingKey.TAGLINE,
        SynneraBrandSettingKey.ABOUT,
        -> null
        SynneraBrandSettingKey.WEBSITE ->
            if (isValidSynneraHttpsUrl(trimmed, allowBlank = true)) null else strings.synneraErrHttpsUrlInvalid
        SynneraBrandSettingKey.WHATSAPP ->
            if (isValidBrandWhatsAppDigits(trimmed)) null else strings.synneraErrBrandWhatsAppDigitsOnly
        SynneraBrandSettingKey.PHONE ->
            if (isValidBrandPhone(trimmed)) null else strings.synneraErrPhoneInvalid
        SynneraBrandSettingKey.PRIMARY_COLOR,
        SynneraBrandSettingKey.GOLD_COLOR,
        -> if (isValidBrandHexColor(trimmed)) null else strings.synneraErrHexColorInvalid
    }
}

/**
 * Image link rule:
 * - Empty is valid (text-only ad).
 * - Otherwise must start with https:// AND either:
 *   - path (before any ?query or #fragment) ends in .jpg, .jpeg, .png, or .webp, OR
 *   - host contains "imagekit.io".
 */
fun isValidSynneraImageUrl(url: String?): Boolean {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isEmpty()) return true
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false

    val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return false
    val host = parsed.host?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: return false
    if (host.contains("imagekit.io")) return true

    val cleanPath = (parsed.path ?: trimmed.substringBefore('?').substringBefore('#'))
        .lowercase(Locale.ROOT)
    return DIRECT_IMAGE_EXTENSIONS.any { ext -> cleanPath.endsWith(ext) }
}

sealed interface DestinationValidationResult {
    data class Valid(val normalizedValue: String) : DestinationValidationResult
    data class Invalid(val errorMessage: (AppStrings) -> String) : DestinationValidationResult
}

fun validateSynneraDestination(
    type: SynneraDestinationType,
    rawValue: String?,
): DestinationValidationResult {
    val trimmed = rawValue?.trim().orEmpty()
    return when (type) {
        SynneraDestinationType.BRAND_HUB -> DestinationValidationResult.Valid("brand_hub")

        SynneraDestinationType.WEBSITE -> {
            if (isValidSynneraHttpsUrl(trimmed, allowBlank = false)) {
                DestinationValidationResult.Valid(trimmed)
            } else {
                DestinationValidationResult.Invalid { it.synneraErrHttpsUrlInvalid }
            }
        }

        SynneraDestinationType.WHATSAPP -> {
            val isDigits = DIGITS_10_TO_15_REGEX.matches(trimmed)
            val isWaLink = trimmed.startsWith("https://wa.me/", ignoreCase = true) ||
                trimmed.startsWith("https://api.whatsapp.com/", ignoreCase = true)
            if (isDigits || isWaLink) {
                DestinationValidationResult.Valid(trimmed)
            } else {
                DestinationValidationResult.Invalid { it.synneraErrWhatsAppInvalid }
            }
        }

        SynneraDestinationType.PHONE -> {
            if (PHONE_REGEX.matches(trimmed)) {
                DestinationValidationResult.Valid(trimmed)
            } else {
                DestinationValidationResult.Invalid { it.synneraErrPhoneInvalid }
            }
        }

        SynneraDestinationType.PRODUCT,
        SynneraDestinationType.BROCHURE,
        -> {
            if (trimmed.isNotEmpty()) {
                DestinationValidationResult.Valid(trimmed)
            } else {
                DestinationValidationResult.Invalid { it.synneraErrDestValueRequired }
            }
        }
    }
}

fun computeQuickAdStatus(
    campaign: SynneraAdminCampaign,
    nowMillis: Long = System.currentTimeMillis(),
): QuickAdBadgeStatus {
    val endsMillis = parseIsoTimestampToEpochMillis(campaign.endsAt)
    if (endsMillis != null && endsMillis <= nowMillis) {
        return QuickAdBadgeStatus.ENDED
    }
    val startsMillis = parseIsoTimestampToEpochMillis(campaign.startsAt)
    if (startsMillis != null && startsMillis > nowMillis) {
        return QuickAdBadgeStatus.STARTS_LATER
    }
    val isPublished = campaign.status?.trim().equals("published", ignoreCase = true)
    return if (isPublished && campaign.isEnabled == true) {
        QuickAdBadgeStatus.ACTIVE
    } else {
        QuickAdBadgeStatus.OFF
    }
}

fun allowedCampaignTransitions(campaign: SynneraAdminCampaign): List<SynneraCampaignAction> {
    val status = campaign.statusEnum ?: return listOf(SynneraCampaignAction.ARCHIVE)
    val hasStartsAt = !campaign.startsAt.isNullOrBlank()
    return buildList {
        when (status) {
            SynneraCampaignStatus.DRAFT -> {
                add(SynneraCampaignAction.APPROVE)
                if (hasStartsAt) add(SynneraCampaignAction.SCHEDULE)
                add(SynneraCampaignAction.REJECT)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.PENDING_REVIEW -> {
                add(SynneraCampaignAction.APPROVE)
                add(SynneraCampaignAction.REJECT)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.APPROVED -> {
                add(SynneraCampaignAction.PUBLISH)
                if (hasStartsAt) add(SynneraCampaignAction.SCHEDULE)
                add(SynneraCampaignAction.REJECT)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.SCHEDULED -> {
                add(SynneraCampaignAction.PUBLISH)
                add(SynneraCampaignAction.PAUSE)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.PUBLISHED -> {
                add(SynneraCampaignAction.PAUSE)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.PAUSED -> {
                add(SynneraCampaignAction.PUBLISH)
                add(SynneraCampaignAction.RESUME)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.REJECTED -> {
                add(SynneraCampaignAction.APPROVE)
                add(SynneraCampaignAction.ARCHIVE)
            }
            SynneraCampaignStatus.ARCHIVED -> Unit
        }
    }
}

// ---- Timestamp & Date Utilities (Phone Local Timezone with ISO 8601 Offset) ----

private val ISO_TIMESTAMP_REGEX = Regex(
    "^(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.\\d+)?)?(Z|[+-]\\d{2}:?\\d{2})?)?$",
)

fun parseIsoTimestampToEpochMillis(iso: String?): Long? {
    val trimmed = iso?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val match = ISO_TIMESTAMP_REGEX.matchEntire(trimmed) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull() ?: return null
    val day = match.groupValues[3].toIntOrNull() ?: return null
    val hour = match.groupValues[4].toIntOrNull() ?: 0
    val minute = match.groupValues[5].toIntOrNull() ?: 0
    val second = match.groupValues[6].toIntOrNull() ?: 0
    val tzPart = match.groupValues[7]

    val timeZone = when {
        tzPart.isEmpty() -> TimeZone.getDefault()
        tzPart.equals("Z", ignoreCase = true) -> TimeZone.getTimeZone("UTC")
        else -> {
            val normalizedOffset = if (tzPart.length == 5) {
                "${tzPart.substring(0, 3)}:${tzPart.substring(3, 5)}"
            } else {
                tzPart
            }
            TimeZone.getTimeZone("GMT$normalizedOffset")
        }
    }

    val cal = Calendar.getInstance(timeZone, Locale.US).apply {
        isLenient = false
        clear()
        set(year, month - 1, day, hour, minute, second)
        set(Calendar.MILLISECOND, 0)
    }
    return runCatching { cal.timeInMillis }.getOrNull()
}

fun localDateTimeToIsoOffset(
    isoDate: String,
    hour: Int,
    minute: Int,
    second: Int = 0,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? {
    val parts = isoDate.trim().split("-")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null

    val cal = Calendar.getInstance(timeZone, Locale.US).apply {
        clear()
        set(year, month - 1, day, hour.coerceIn(0, 23), minute.coerceIn(0, 59), second.coerceIn(0, 59))
        set(Calendar.MILLISECOND, 0)
    }
    val offsetMillis = timeZone.getOffset(cal.timeInMillis)
    val sign = if (offsetMillis >= 0) "+" else "-"
    val absMinutes = kotlin.math.abs(offsetMillis) / 60_000
    val offHours = absMinutes / 60
    val offMins = absMinutes % 60
    return String.format(
        Locale.US,
        "%04d-%02d-%02dT%02d:%02d:%02d%s%02d:%02d",
        year,
        month,
        day,
        hour.coerceIn(0, 23),
        minute.coerceIn(0, 59),
        second.coerceIn(0, 59),
        sign,
        offHours,
        offMins,
    )
}

fun localDateToEndOfDayIsoOffset(
    isoDate: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? = localDateTimeToIsoOffset(
    isoDate = isoDate,
    hour = 23,
    minute = 59,
    second = 59,
    timeZone = timeZone,
)

fun localDateToStartOfDayIsoOffset(
    isoDate: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String? = localDateTimeToIsoOffset(
    isoDate = isoDate,
    hour = 0,
    minute = 0,
    second = 0,
    timeZone = timeZone,
)

fun isoTimestampToLocalDateAndTime(
    iso: String?,
    timeZone: TimeZone = TimeZone.getDefault(),
): Triple<String, Int, Int>? {
    val millis = parseIsoTimestampToEpochMillis(iso) ?: return null
    val cal = Calendar.getInstance(timeZone, Locale.US).apply { timeInMillis = millis }
    val dateStr = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
    return Triple(dateStr, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
}

fun formatSynneraTimestamp(
    iso: String?,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val millis = parseIsoTimestampToEpochMillis(iso) ?: return iso?.trim().orEmpty()
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).apply {
        this.timeZone = timeZone
    }
    return sdf.format(Date(millis))
}

fun formatSynneraDateOnly(
    iso: String?,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val millis = parseIsoTimestampToEpochMillis(iso) ?: return iso?.trim().orEmpty()
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
        this.timeZone = timeZone
    }
    return sdf.format(Date(millis))
}

// ---- Analytics Dynamic Formatting (never hardcodes aggregate key names) ----

fun humanizeAnalyticsKey(key: String): String =
    key.trim()
        .replace('_', ' ')
        .replace(Regex("\\s+"), " ")
        .split(" ")
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
        }

fun formatAnalyticsValue(
    element: JsonElement?,
    locale: Locale = Locale.getDefault(),
): String {
    if (element == null || element is JsonNull) return "—"
    if (element is JsonPrimitive) {
        if (!element.isString) {
            element.booleanOrNull?.let { return if (it) "Yes" else "No" }
            element.longOrNull?.let { return NumberFormat.getIntegerInstance(locale).format(it) }
            element.doubleOrNull?.let { num ->
                val nf = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }
                return nf.format(num)
            }
        }
        val str = element.contentOrNull?.trim().orEmpty()
        if (str.isEmpty()) return "—"
        // Also format numeric strings (e.g. Postgres bigint returned as text)
        str.toLongOrNull()?.let { return NumberFormat.getIntegerInstance(locale).format(it) }
        return str
    }
    return element.toString()
}

fun parseAnalyticsAggregates(
    root: JsonElement?,
    locale: Locale = Locale.getDefault(),
): SynneraAnalyticsView {
    val aggregates: JsonElement = when (root) {
        is JsonObject -> root["aggregates"] ?: return SynneraAnalyticsView.Empty
        is JsonArray -> root
        else -> return SynneraAnalyticsView.Empty
    }

    return when (aggregates) {
        is JsonNull -> SynneraAnalyticsView.Empty
        is JsonObject -> {
            if (aggregates.isEmpty()) {
                SynneraAnalyticsView.Empty
            } else {
                val items = aggregates.entries.map { (k, v) ->
                    humanizeAnalyticsKey(k) to formatAnalyticsValue(v, locale)
                }
                SynneraAnalyticsView.KeyValueCards(items)
            }
        }
        is JsonArray -> {
            val rows = aggregates.mapNotNull { rowEl ->
                val obj = rowEl as? JsonObject ?: return@mapNotNull null
                if (obj.isEmpty()) return@mapNotNull null
                obj.entries.map { (k, v) ->
                    humanizeAnalyticsKey(k) to formatAnalyticsValue(v, locale)
                }
            }
            if (rows.isEmpty()) SynneraAnalyticsView.Empty else SynneraAnalyticsView.RowCards(rows)
        }
        else -> SynneraAnalyticsView.Empty
    }
}
