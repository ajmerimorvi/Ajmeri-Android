package com.example.feature.business

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.util.Calendar

enum class BusinessSortOption(val rpcValue: String) {
    RECOMMENDED("recommended"),
    NEWEST("newest"),
    CONTACTED("contacted");

    fun label(strings: AppStrings): String = when (this) {
        RECOMMENDED -> strings.businessSortRecommended
        NEWEST -> strings.businessSortNewest
        CONTACTED -> strings.businessSortContacted
    }
}

enum class BusinessCategoryOption(val rpcValue: String?) {
    ALL(null),
    MEDICAL("Medical"),
    GROCERY("Grocery"),
    CLOTHING("Clothing"),
    TUITION("Tuition"),
    BEAUTY("Beauty"),
    HOME_REPAIR("Home repair"),
    FOOD("Food"),
    REAL_ESTATE("Real estate"),
    TRANSPORT("Transport"),
    PROFESSIONAL("Professional"),
    OTHER("Other");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAllOption
        MEDICAL -> strings.businessCatMedical
        GROCERY -> strings.businessCatGrocery
        CLOTHING -> strings.businessCatClothing
        TUITION -> strings.businessCatTuition
        BEAUTY -> strings.businessCatBeauty
        HOME_REPAIR -> strings.businessCatHomeRepair
        FOOD -> strings.businessCatFood
        REAL_ESTATE -> strings.businessCatRealEstate
        TRANSPORT -> strings.businessCatTransport
        PROFESSIONAL -> strings.businessCatProfessional
        OTHER -> strings.businessCatOther
    }

    companion object {
        fun localizedCategoryLabel(raw: String?, strings: AppStrings): String? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val normalized = trimmed.lowercase().replace('_', ' ').replace('-', ' ')
            val matched = entries.firstOrNull { option ->
                option.rpcValue?.lowercase() == normalized
            }
            return matched?.label(strings) ?: trimmed
        }
    }
}

enum class BusinessListingTypeOption(val rpcValue: String?) {
    ALL(null),
    SHOP("shop"),
    SERVICE("service"),
    PROFESSION("profession"),
    FREELANCER("freelancer"),
    STARTUP("startup");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAllOption
        SHOP -> strings.businessTypeShop
        SERVICE -> strings.businessTypeService
        PROFESSION -> strings.businessTypeProfession
        FREELANCER -> strings.businessTypeFreelancer
        STARTUP -> strings.businessTypeStartup
    }

    companion object {
        fun localizedTypeLabel(raw: String?, strings: AppStrings): String? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val matched = entries.firstOrNull { it.rpcValue.equals(trimmed, ignoreCase = true) }
            return matched?.label(strings) ?: trimmed
        }
    }
}

enum class BusinessServiceModeOption(val rpcValue: String?) {
    ALL(null),
    OFFLINE("offline"),
    ONLINE("online"),
    BOTH("both");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAllOption
        OFFLINE -> strings.businessModeOffline
        ONLINE -> strings.businessModeOnline
        BOTH -> strings.businessModeBoth
    }
}

data class SearchBusinessParams(
    val query: String? = null,
    val category: String? = null,
    val listingType: String? = null,
    val area: String? = null,
    val city: String? = null,
    val pincode: String? = null,
    val serviceMode: String? = null,
    val verifiedOnly: Boolean = false,
    val emergencyOnly: Boolean = false,
    val homeBasedOnly: Boolean = false,
    val sort: String = BusinessSortOption.RECOMMENDED.rpcValue,
    val offset: Int = 0,
    val limit: Int = BusinessRepository.PAGE_SIZE,
)

@Serializable
data class BusinessListingItem(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("listing_type")
    val listingType: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("sub_category")
    val subCategory: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("city_gu")
    val cityGu: String? = null,
    @SerialName("city_en")
    val cityEn: String? = null,
    @SerialName("phone")
    val phone: String? = null,
    @SerialName("whatsapp")
    val whatsapp: String? = null,
    @SerialName("logo_url")
    val logoUrl: String? = null,
    @SerialName("photo_urls")
    val photoUrls: List<String>? = null,
    @SerialName("is_verified")
    val isVerified: Boolean? = null,
    @SerialName("is_emergency_24x7")
    val isEmergency24x7: Boolean? = null,
    @SerialName("is_home_based")
    val isHomeBased: Boolean? = null,
    @SerialName("recommend_count")
    val recommendCount: Int? = null,
    @SerialName("offers_delivery")
    val offersDelivery: Boolean? = null,
    @SerialName("offers_online")
    val offersOnline: Boolean? = null,
) {
    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: "—"

    fun avatarInitial(language: AppLanguage): String =
        displayName(language).firstOrNull { !it.isWhitespace() && it != '—' }?.uppercase() ?: "?"

    fun displayLocationLine(language: AppLanguage): String? {
        val area = localizedOrNull(areaGu, areaEn, language)
        val city = localizedOrNull(cityGu, cityEn, language)
        return listOfNotNull(area, city).takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    val safeLogoUrl: String?
        get() = logoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val cardImageUrl: String?
        get() = resolveBusinessCardImageUrl(logoUrl = logoUrl, photoUrls = photoUrls)
}

/**
 * Resolves the display image for a business card:
 * returns `logoUrl` first if non-blank (valid http/https), else the first non-blank
 * (valid http/https) entry in `photoUrls`, else null.
 */
fun resolveBusinessCardImageUrl(
    logoUrl: String?,
    photoUrls: List<String>?,
): String? {
    val cleanLogo = logoUrl?.trim()?.takeIf {
        it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("http://", ignoreCase = true)
    }
    if (cleanLogo != null) return cleanLogo
    return photoUrls.orEmpty()
        .asSequence()
        .map { it.trim() }
        .firstOrNull {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
}

@Serializable
data class BusinessListingDetail(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("listing_type")
    val listingType: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("sub_category")
    val subCategory: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("address_gu")
    val addressGu: String? = null,
    @SerialName("address_en")
    val addressEn: String? = null,
    @SerialName("address")
    val address: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("city_gu")
    val cityGu: String? = null,
    @SerialName("city_en")
    val cityEn: String? = null,
    @SerialName("pincode")
    val pincode: JsonPrimitive? = null,
    @SerialName("phone")
    val phone: String? = null,
    @SerialName("whatsapp")
    val whatsapp: String? = null,
    @SerialName("email")
    val email: String? = null,
    @SerialName("website")
    val website: String? = null,
    @SerialName("map_url")
    val mapUrl: String? = null,
    @SerialName("logo_url")
    val logoUrl: String? = null,
    @SerialName("photo_urls")
    val photoUrls: List<String>? = null,
    @SerialName("working_hours")
    val workingHours: JsonElement? = null,
    @SerialName("year_established")
    val yearEstablished: JsonPrimitive? = null,
    @SerialName("is_verified")
    val isVerified: Boolean? = null,
    @SerialName("is_emergency_24x7")
    val isEmergency24x7: Boolean? = null,
    @SerialName("is_home_based")
    val isHomeBased: Boolean? = null,
    @SerialName("offers_delivery")
    val offersDelivery: Boolean? = null,
    @SerialName("offers_online")
    val offersOnline: Boolean? = null,
    @SerialName("service_mode")
    val serviceMode: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("recommend_count")
    val recommendCount: Int? = null,
    @SerialName("listing_activities")
    val listingActivities: List<String>? = null,
    @SerialName("work_location")
    val workLocation: String? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("pending_business_changes")
    val pendingBusinessChanges: JsonObject? = null,
    @SerialName("is_saved")
    val isSaved: Boolean? = null,
) {
    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: "—"

    fun avatarInitial(language: AppLanguage): String =
        displayName(language).firstOrNull { !it.isWhitespace() && it != '—' }?.uppercase() ?: "?"

    fun displayDescription(language: AppLanguage): String? =
        localizedOrNull(descriptionGu, descriptionEn, language)

    fun displayAddress(language: AppLanguage): String? =
        localizedOrNull(addressGu, addressEn, language)
            ?: address?.trim()?.takeIf { it.isNotEmpty() }

    /** Public-facing street address; always null for home-based listings. */
    fun publicDisplayAddress(language: AppLanguage): String? =
        if (isHomeBased == true) null else displayAddress(language)

    fun displayArea(language: AppLanguage): String? =
        localizedOrNull(areaGu, areaEn, language)

    fun displayCity(language: AppLanguage): String? =
        localizedOrNull(cityGu, cityEn, language)

    fun displayCategoryWithSub(strings: AppStrings): String? {
        val cat = BusinessCategoryOption.localizedCategoryLabel(category, strings)
        val sub = subCategory?.trim()?.takeIf { it.isNotEmpty() }
        return listOfNotNull(cat, sub).takeIf { it.isNotEmpty() }?.joinToString(" • ")
    }

    val safeLogoUrl: String?
        get() = logoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val safePhotoUrls: List<String>
        get() = photoUrls.orEmpty().mapNotNull { raw ->
            raw.trim().takeIf {
                it.startsWith("https://", ignoreCase = true) ||
                    it.startsWith("http://", ignoreCase = true)
            }
        }

    val cardImageUrl: String?
        get() = resolveBusinessCardImageUrl(logoUrl = logoUrl, photoUrls = photoUrls)

    /** Only allow https:// map_url; if home-based without map_url, this is null so no map button shows. */
    val safeHttpsMapUrl: String?
        get() = mapUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

    /** Public-facing map URL; always null for home-based listings. */
    val publicSafeHttpsMapUrl: String?
        get() = if (isHomeBased == true) null else safeHttpsMapUrl

    /** Only open website if it starts with http:// or https://. */
    val safeHttpWebsiteUrl: String?
        get() = website?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val cleanEmail: String?
        get() = email?.trim()?.takeIf { it.isNotEmpty() && it.contains('@') }

    val cleanPincode: String?
        get() = pincode?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val cleanYearEstablished: String?
        get() = yearEstablished?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val formattedWorkingHours: String?
        get() = formatWorkingHoursElement(workingHours)

    val sanitizedCallDigits: String?
        get() = phone?.let(::sanitizeIndianMobile)

    /** Use whatsapp number for WhatsApp button, falling back to phone. */
    val sanitizedWhatsAppDigits: String?
        get() = whatsapp?.let(::sanitizeIndianMobile) ?: phone?.let(::sanitizeIndianMobile)

    val formattedPhoneDisplay: String?
        get() {
            val tenDigits = sanitizedCallDigits
            return if (tenDigits != null) {
                "+91 ${tenDigits.substring(0, 5)} ${tenDigits.substring(5)}"
            } else {
                phone?.trim()?.takeIf { it.isNotEmpty() }
            }
        }

    fun shareText(
        language: AppLanguage,
        strings: AppStrings,
    ): String = buildString {
        append(displayName(language))
        BusinessCategoryOption.localizedCategoryLabel(category, strings)?.let {
            append("\n")
            append(it)
        }
        displayCity(language)?.let {
            append("\n")
            append(it)
        }
        displayArea(language)?.let {
            append("\n")
            append(it)
        }
        if (isHomeBased != true) {
            val phoneDisplay = formattedPhoneDisplay
            val phoneDigits = sanitizedCallDigits
            if (phoneDisplay != null) {
                append("\n")
                append(phoneDisplay)
            }
            val rawWa = whatsapp?.trim()?.takeIf { it.isNotEmpty() }
            if (rawWa != null) {
                val waDigits = sanitizeIndianMobile(rawWa)
                val waDisplay = if (waDigits != null) {
                    "+91 ${waDigits.substring(0, 5)} ${waDigits.substring(5)}"
                } else {
                    rawWa
                }
                val isDuplicate = (waDigits != null && waDigits == phoneDigits) ||
                    waDisplay == phoneDisplay
                if (!isDuplicate) {
                    append("\n")
                    append("${strings.profileWhatsApp}: $waDisplay")
                }
            }
        }
        append("\n")
        append(strings.shareFromAppFooter)
    }
}

private fun formatWorkingHoursElement(element: JsonElement?): String? = when (element) {
    null, is JsonNull -> null
    is JsonPrimitive -> element.content.trim().takeIf { it.isNotEmpty() }
    is JsonArray -> element.mapNotNull { formatWorkingHoursElement(it) }
        .takeIf { it.isNotEmpty() }
        ?.joinToString("\n")
    is JsonObject -> element.entries.mapNotNull { (key, value) ->
        val valueStr = formatWorkingHoursElement(value) ?: return@mapNotNull null
        val label = key.replaceFirstChar { it.uppercase() }
        "$label: $valueStr"
    }.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

// --- Phase 11: Business Management & Moderation Models ---

@Serializable
data class BusinessOwnerStats(
    @SerialName("view_count")
    val viewCount: Int? = null,
    @SerialName("whatsapp_click_count")
    val whatsappClickCount: Int? = null,
    @SerialName("call_click_count")
    val callClickCount: Int? = null,
    @SerialName("save_count")
    val saveCount: Int? = null,
    @SerialName("recommend_count")
    val recommendCount: Int? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("is_verified")
    val isVerified: Boolean? = null,
)

enum class AdminBusinessStatusFilter(val rpcValue: String?) {
    ALL(null),
    LIVE("live"),
    PENDING("pending"),
    ARCHIVED("archived"),
    REJECTED("rejected"),
    DRAFT("draft");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAllOption
        LIVE -> strings.adminBusinessStatusLive
        PENDING -> strings.adminBusinessStatusPending
        ARCHIVED -> strings.adminBusinessStatusArchived
        REJECTED -> strings.adminBusinessStatusRejected
        DRAFT -> strings.adminBusinessStatusDraft
    }
}

@Serializable
data class AdminBusinessListingItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("listing_type")
    val listingType: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("sub_category")
    val subCategory: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("city_gu")
    val cityGu: String? = null,
    @SerialName("city_en")
    val cityEn: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("is_verified")
    val isVerified: Boolean? = null,
    @SerialName("view_count")
    val viewCount: Int? = null,
    @SerialName("whatsapp_click_count")
    val whatsappClickCount: Int? = null,
    @SerialName("call_click_count")
    val callClickCount: Int? = null,
    @SerialName("save_count")
    val saveCount: Int? = null,
    @SerialName("recommend_count")
    val recommendCount: Int? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("pending_business_changes")
    val pendingBusinessChanges: JsonObject? = null,
) {
    val hasPendingEdit: Boolean
        get() = pendingBusinessChanges != null && pendingBusinessChanges.isNotEmpty()

    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: "—"

    fun displayLocation(language: AppLanguage): String? {
        val area = localizedOrNull(areaGu, areaEn, language)
        val city = localizedOrNull(cityGu, cityEn, language)
        return listOfNotNull(area, city).takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}

/**
 * Row returned by RPC `list_business_city_assignments` (Super Admin only).
 */
@Serializable
data class BusinessCityAssignment(
    @SerialName("id")
    val id: JsonPrimitive? = null,
    @SerialName("sub_admin_id")
    val subAdminId: String? = null,
    @SerialName("sub_admin_name")
    val subAdminName: String? = null,
    @SerialName("city_key")
    val cityKey: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val cleanId: String
        get() = id?.takeUnless { it is JsonNull }?.contentOrNull?.trim().orEmpty()
}

data class BusinessFormData(
    val nameGu: String = "",
    val nameEn: String = "",
    val listingType: BusinessListingTypeOption = BusinessListingTypeOption.SHOP,
    val category: BusinessCategoryOption = BusinessCategoryOption.OTHER,
    val subCategory: String = "",
    val descriptionGu: String = "",
    val descriptionEn: String = "",
    val addressGu: String = "",
    val addressEn: String = "",
    val areaGu: String = "",
    val areaEn: String = "",
    val cityGu: String = "",
    val cityEn: String = "",
    val pincode: String = "",
    val mapUrl: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val website: String = "",
    val isHomeBased: Boolean = false,
    val workingHours: String = "",
    val yearEstablished: String = "",
    val offersDelivery: Boolean = false,
    val offersOnline: Boolean = false,
    val isEmergency24x7: Boolean = false,
    val serviceMode: BusinessServiceModeOption = BusinessServiceModeOption.OFFLINE,
    val logoUrl: String = "",
    val photoUrls: List<String> = emptyList(),
    val listingActivities: List<String> = emptyList(),
    val categoryId: String = "",
    val workLocation: String = DEFAULT_WORK_LOCATION,
) {
    val effectiveCategoryId: String
        get() = categoryId.trim().ifEmpty { category.rpcValue.orEmpty() }

    val cleanActivities: List<String>
        get() = listingActivities.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    companion object {
        fun fromDetail(detail: BusinessListingDetail): BusinessFormData {
            val typeOpt = BusinessListingTypeOption.entries.firstOrNull {
                it != BusinessListingTypeOption.ALL && it.rpcValue.equals(detail.listingType?.trim(), ignoreCase = true)
            } ?: BusinessListingTypeOption.SHOP
            val catOpt = BusinessCategoryOption.entries.firstOrNull {
                it != BusinessCategoryOption.ALL && it.rpcValue.equals(
                    detail.category?.trim()?.replace('_', ' ')?.replace('-', ' '),
                    ignoreCase = true,
                )
            } ?: BusinessCategoryOption.OTHER
            val modeOpt = BusinessServiceModeOption.entries.firstOrNull {
                it != BusinessServiceModeOption.ALL && it.rpcValue.equals(detail.serviceMode?.trim(), ignoreCase = true)
            } ?: BusinessServiceModeOption.OFFLINE
            return BusinessFormData(
                nameGu = detail.nameGu.orEmpty(),
                nameEn = detail.nameEn.orEmpty(),
                listingType = typeOpt,
                category = catOpt,
                subCategory = detail.subCategory.orEmpty(),
                descriptionGu = detail.descriptionGu.orEmpty(),
                descriptionEn = detail.descriptionEn.orEmpty(),
                addressGu = detail.addressGu ?: detail.address.orEmpty(),
                addressEn = detail.addressEn.orEmpty(),
                areaGu = detail.areaGu.orEmpty(),
                areaEn = detail.areaEn.orEmpty(),
                cityGu = detail.cityGu.orEmpty(),
                cityEn = detail.cityEn.orEmpty(),
                pincode = detail.cleanPincode.orEmpty(),
                mapUrl = detail.mapUrl.orEmpty(),
                phone = detail.phone.orEmpty(),
                whatsapp = detail.whatsapp.orEmpty(),
                email = detail.email.orEmpty(),
                website = detail.website.orEmpty(),
                isHomeBased = detail.isHomeBased == true,
                workingHours = detail.formattedWorkingHours.orEmpty(),
                yearEstablished = detail.cleanYearEstablished.orEmpty(),
                offersDelivery = detail.offersDelivery == true,
                offersOnline = detail.offersOnline == true,
                isEmergency24x7 = detail.isEmergency24x7 == true,
                serviceMode = modeOpt,
                logoUrl = detail.logoUrl.orEmpty().trim(),
                photoUrls = capBusinessPhotoList(detail.photoUrls.orEmpty()),
                listingActivities = detail.listingActivities.orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct(),
                categoryId = detail.category.orEmpty().trim(),
                workLocation = detail.workLocation?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_WORK_LOCATION,
            )
        }

        fun fromMyListing(item: MyBusinessListingItem): BusinessFormData {
            val typeOpt = BusinessListingTypeOption.entries.firstOrNull {
                it != BusinessListingTypeOption.ALL && it.rpcValue.equals(item.listingType?.trim(), ignoreCase = true)
            } ?: BusinessListingTypeOption.SHOP
            val catOpt = BusinessCategoryOption.entries.firstOrNull {
                it != BusinessCategoryOption.ALL && it.rpcValue.equals(
                    item.category?.trim()?.replace('_', ' ')?.replace('-', ' '),
                    ignoreCase = true,
                )
            } ?: BusinessCategoryOption.OTHER
            val modeOpt = BusinessServiceModeOption.entries.firstOrNull {
                it != BusinessServiceModeOption.ALL && it.rpcValue.equals(item.serviceMode?.trim(), ignoreCase = true)
            } ?: BusinessServiceModeOption.OFFLINE
            return BusinessFormData(
                nameGu = item.nameGu.orEmpty(),
                nameEn = item.nameEn.orEmpty(),
                listingType = typeOpt,
                category = catOpt,
                subCategory = item.subCategory.orEmpty(),
                descriptionGu = item.descriptionGu.orEmpty(),
                descriptionEn = item.descriptionEn.orEmpty(),
                addressGu = item.addressGu ?: item.address.orEmpty(),
                addressEn = item.addressEn.orEmpty(),
                areaGu = item.areaGu.orEmpty(),
                areaEn = item.areaEn.orEmpty(),
                cityGu = item.cityGu.orEmpty(),
                cityEn = item.cityEn.orEmpty(),
                pincode = item.cleanPincode.orEmpty(),
                mapUrl = item.mapUrl.orEmpty(),
                phone = item.phone.orEmpty(),
                whatsapp = item.whatsapp.orEmpty(),
                email = item.email.orEmpty(),
                website = item.website.orEmpty(),
                isHomeBased = item.isHomeBased == true,
                workingHours = item.formattedWorkingHours.orEmpty(),
                yearEstablished = item.cleanYearEstablished.orEmpty(),
                offersDelivery = item.offersDelivery == true,
                offersOnline = item.offersOnline == true,
                isEmergency24x7 = item.isEmergency24x7 == true,
                serviceMode = modeOpt,
                logoUrl = item.logoUrl.orEmpty().trim(),
                photoUrls = capBusinessPhotoList(item.photoUrls.orEmpty()),
                listingActivities = item.listingActivities.orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct(),
                categoryId = item.category.orEmpty().trim(),
                workLocation = item.workLocation?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_WORK_LOCATION,
            )
        }
    }
}

const val MAX_BUSINESS_PHOTOS = 5
const val DEFAULT_WORK_LOCATION = "shop"

/**
 * Derives legacy `listing_type` from the FIRST selected activity id:
 * - contains "professional" or "consultant" -> "profession"
 * - contains "freelancer", "self-employed", "service", or "repair" -> "service"
 * - contains "startup" or "entrepreneur" -> "startup"
 * - anything else (including empty list) -> "shop"
 */
fun deriveListingTypeFromActivities(activityIds: List<String>): String {
    val first = activityIds
        .firstOrNull { it.trim().isNotEmpty() }
        ?.trim()
        ?.lowercase()
        ?: return "shop"
    return when {
        first.contains("professional") || first.contains("consultant") -> "profession"
        first.contains("freelancer") ||
            first.contains("self-employed") ||
            first.contains("service") ||
            first.contains("repair") -> "service"
        first.contains("startup") || first.contains("entrepreneur") -> "startup"
        else -> "shop"
    }
}

/**
 * Enforces the business photo limit (default 5).
 * Returns `(cappedList, exceeded)` where `exceeded` is true when input items had to be dropped.
 */
fun enforceBusinessPhotoLimit(
    existing: List<String>,
    added: List<String>,
    maxPhotos: Int = MAX_BUSINESS_PHOTOS,
): Pair<List<String>, Boolean> {
    val combined = (existing + added)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val limit = maxPhotos.coerceAtLeast(0)
    val capped = combined.take(limit)
    return capped to (combined.size > capped.size)
}

fun capBusinessPhotoList(
    photos: List<String>,
    maxPhotos: Int = MAX_BUSINESS_PHOTOS,
): List<String> = enforceBusinessPhotoLimit(emptyList(), photos, maxPhotos).first

@Serializable
data class BusinessTaxonomyOption(
    @SerialName("id")
    val id: String = "",
    @SerialName("label_en")
    val labelEn: String? = null,
    @SerialName("label_gu")
    val labelGu: String? = null,
) {
    fun displayLabel(language: AppLanguage): String =
        localizedOrNull(labelGu, labelEn, language) ?: id
}

@Serializable
data class BusinessTaxonomyCategory(
    @SerialName("id")
    val id: String = "",
    @SerialName("label_en")
    val labelEn: String? = null,
    @SerialName("label_gu")
    val labelGu: String? = null,
    @SerialName("subcategories")
    val subcategories: List<BusinessTaxonomyOption> = emptyList(),
) {
    fun displayLabel(language: AppLanguage): String =
        localizedOrNull(labelGu, labelEn, language) ?: id
}

@Serializable
data class BusinessTaxonomy(
    @SerialName("activities")
    val activities: List<BusinessTaxonomyOption> = emptyList(),
    @SerialName("categories")
    val categories: List<BusinessTaxonomyCategory> = emptyList(),
    @SerialName("work_locations")
    val workLocations: List<BusinessTaxonomyOption> = emptyList(),
)

/**
 * Full row returned by RPC "list_my_business_listings".
 */
@Serializable
data class MyBusinessListingItem(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("listing_type")
    val listingType: String? = null,
    @SerialName("listing_activities")
    val listingActivities: List<String>? = null,
    @SerialName("work_location")
    val workLocation: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("sub_category")
    val subCategory: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("address_gu")
    val addressGu: String? = null,
    @SerialName("address_en")
    val addressEn: String? = null,
    @SerialName("address")
    val address: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("city_gu")
    val cityGu: String? = null,
    @SerialName("city_en")
    val cityEn: String? = null,
    @SerialName("pincode")
    val pincode: JsonPrimitive? = null,
    @SerialName("phone")
    val phone: String? = null,
    @SerialName("whatsapp")
    val whatsapp: String? = null,
    @SerialName("email")
    val email: String? = null,
    @SerialName("website")
    val website: String? = null,
    @SerialName("map_url")
    val mapUrl: String? = null,
    @SerialName("logo_url")
    val logoUrl: String? = null,
    @SerialName("photo_urls")
    val photoUrls: List<String>? = null,
    @SerialName("working_hours")
    val workingHours: JsonElement? = null,
    @SerialName("year_established")
    val yearEstablished: JsonPrimitive? = null,
    @SerialName("is_verified")
    val isVerified: Boolean? = null,
    @SerialName("is_emergency_24x7")
    val isEmergency24x7: Boolean? = null,
    @SerialName("is_home_based")
    val isHomeBased: Boolean? = null,
    @SerialName("offers_delivery")
    val offersDelivery: Boolean? = null,
    @SerialName("offers_online")
    val offersOnline: Boolean? = null,
    @SerialName("service_mode")
    val serviceMode: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("rejection_reason")
    val rejectionReason: String? = null,
    @SerialName("pending_business_changes")
    val pendingBusinessChanges: JsonObject? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
) {
    fun displayName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language) ?: "—"

    fun displayCity(language: AppLanguage): String? =
        localizedOrNull(cityGu, cityEn, language)

    fun displayCategory(strings: AppStrings): String? =
        BusinessCategoryOption.localizedCategoryLabel(category, strings)
            ?: category?.trim()?.takeIf { it.isNotEmpty() }

    val cleanPincode: String?
        get() = pincode?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val cleanYearEstablished: String?
        get() = yearEstablished?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val formattedWorkingHours: String?
        get() = formatWorkingHoursElement(workingHours)

    val hasPendingEdit: Boolean
        get() = pendingBusinessChanges != null

    val hasPendingMedia: Boolean
        get() = pendingBusinessChanges?.let {
            it.containsKey("logo_url") || it.containsKey("photo_urls")
        } == true

    val safeLogoUrl: String?
        get() = logoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val safePhotoUrls: List<String>
        get() = photoUrls.orEmpty().mapNotNull { raw ->
            raw.trim().takeIf {
                it.startsWith("https://", ignoreCase = true) ||
                    it.startsWith("http://", ignoreCase = true)
            }
        }

    /**
     * If `pending_business_changes` contains `logo_url`, returns that pending URL (or null if cleared);
     * otherwise returns the current live `logo_url`.
     */
    val effectiveDisplayLogoUrl: String?
        get() {
            val pending = pendingBusinessChanges
            if (pending != null && pending.containsKey("logo_url")) {
                return (pending["logo_url"] as? JsonPrimitive)
                    ?.contentOrNull
                    ?.trim()
                    ?.takeIf {
                        it.startsWith("https://", ignoreCase = true) ||
                            it.startsWith("http://", ignoreCase = true)
                    }
            }
            return safeLogoUrl
        }

    /**
     * If `pending_business_changes` contains `photo_urls`, returns those pending photo URLs;
     * otherwise returns the current live `photo_urls`.
     */
    val effectiveDisplayPhotoUrls: List<String>
        get() {
            val pending = pendingBusinessChanges
            if (pending != null && pending.containsKey("photo_urls")) {
                val arr = pending["photo_urls"] as? JsonArray ?: return emptyList()
                return arr.mapNotNull { elem ->
                    (elem as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf {
                        it.startsWith("https://", ignoreCase = true) ||
                            it.startsWith("http://", ignoreCase = true)
                    }
                }
            }
            return safePhotoUrls
        }
}

/**
 * Audit history entry returned by RPC "list_business_listing_audit".
 */
@Serializable
data class BusinessAuditItem(
    @SerialName("id")
    val id: JsonPrimitive? = null,
    @SerialName("action")
    val action: String? = null,
    @SerialName("old_status")
    val oldStatus: String? = null,
    @SerialName("new_status")
    val newStatus: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    val stableId: String
        get() = id?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${action.orEmpty()}_${createdAt.orEmpty()}"
}

fun isValidOptionalPincode(raw: String): Boolean {
    val t = raw.trim()
    return t.isEmpty() || Regex("^\\d{6}$").matches(t)
}

fun isValidOptionalHttpsMapUrl(raw: String): Boolean {
    val t = raw.trim()
    return t.isEmpty() || t.startsWith("https://", ignoreCase = true)
}

fun isValidOptionalHttpWebsite(raw: String): Boolean {
    val t = raw.trim()
    return t.isEmpty() || t.startsWith("https://", ignoreCase = true) || t.startsWith("http://", ignoreCase = true)
}

fun currentCalendarYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

fun isValidOptionalYearEstablished(raw: String, maxYear: Int = currentCalendarYear()): Boolean {
    val t = raw.trim()
    if (t.isEmpty()) return true
    val year = t.toIntOrNull() ?: return false
    return year in 1800..maxYear
}

/**
 * Builds p_payload for RPC "create_business_listing".
 * Includes taxonomy fields (`listing_activities`, `work_location`, `category`, `sub_category`),
 * legacy derived `listing_type`, `logo_url` (empty string = none), and `photo_urls` (full array, max 5).
 */
fun buildCreateBusinessPayload(form: BusinessFormData): JsonObject = buildJsonObject {
    fun putIfFilled(key: String, raw: String) {
        val t = raw.trim()
        if (t.isNotEmpty()) put(key, t)
    }

    putIfFilled("name_gu", form.nameGu)
    putIfFilled("name_en", form.nameEn)
    val activities = form.cleanActivities
    if (activities.isNotEmpty()) {
        put("listing_activities", buildJsonArray { activities.forEach { add(JsonPrimitive(it)) } })
        put("listing_type", deriveListingTypeFromActivities(activities))
    } else {
        form.listingType.rpcValue?.let { put("listing_type", it) }
    }
    put("work_location", form.workLocation.trim().ifEmpty { DEFAULT_WORK_LOCATION })
    val categoryVal = form.effectiveCategoryId
    if (categoryVal.isNotEmpty()) {
        put("category", categoryVal)
    }
    putIfFilled("sub_category", form.subCategory)
    putIfFilled("description_gu", form.descriptionGu)
    putIfFilled("description_en", form.descriptionEn)
    putIfFilled("address_gu", form.addressGu)
    putIfFilled("address_en", form.addressEn)
    putIfFilled("area_gu", form.areaGu)
    putIfFilled("area_en", form.areaEn)
    putIfFilled("city_gu", form.cityGu)
    putIfFilled("city_en", form.cityEn)
    putIfFilled("pincode", form.pincode)
    putIfFilled("map_url", form.mapUrl)
    form.phone.trim().takeIf { it.isNotEmpty() }?.let { raw ->
        put("phone", sanitizeIndianMobile(raw) ?: raw)
    }
    form.whatsapp.trim().takeIf { it.isNotEmpty() }?.let { raw ->
        put("whatsapp", sanitizeIndianMobile(raw) ?: raw)
    }
    putIfFilled("email", form.email)
    putIfFilled("website", form.website)
    put("is_home_based", form.isHomeBased)
    putIfFilled("working_hours", form.workingHours)
    form.yearEstablished.trim().toIntOrNull()?.let { put("year_established", it) }
    put("offers_delivery", form.offersDelivery)
    put("offers_online", form.offersOnline)
    put("is_emergency_24x7", form.isEmergency24x7)
    form.serviceMode.rpcValue?.let { put("service_mode", it) }
    put("logo_url", form.logoUrl.trim())
    val cleanPhotos = capBusinessPhotoList(form.photoUrls)
    put("photo_urls", buildJsonArray { cleanPhotos.forEach { add(JsonPrimitive(it)) } })
}

/**
 * Builds p_payload for RPC "submit_my_business_edit" (member owner) containing ONLY changed fields.
 * For `logo_url`, an empty string `""` denotes none (removed).
 * For `photo_urls`, the full capped array (max 5) is sent whenever changed.
 */
fun buildUpdateBusinessDiffPayload(
    original: BusinessFormData,
    edited: BusinessFormData,
): JsonObject = buildJsonObject {
    fun putIfStrChanged(key: String, orig: String, curr: String) {
        val o = orig.trim()
        val c = curr.trim()
        if (o != c) {
            if (c.isEmpty()) put(key, JsonNull) else put(key, c)
        }
    }

    putIfStrChanged("name_gu", original.nameGu, edited.nameGu)
    putIfStrChanged("name_en", original.nameEn, edited.nameEn)

    val origActivities = original.cleanActivities
    val currActivities = edited.cleanActivities
    if (origActivities != currActivities) {
        put("listing_activities", buildJsonArray { currActivities.forEach { add(JsonPrimitive(it)) } })
        put("listing_type", deriveListingTypeFromActivities(currActivities))
    } else if (currActivities.isEmpty() && original.listingType != edited.listingType) {
        edited.listingType.rpcValue?.let { put("listing_type", it) }
    }

    val origWorkLoc = original.workLocation.trim()
    val currWorkLoc = edited.workLocation.trim().ifEmpty { DEFAULT_WORK_LOCATION }
    if (origWorkLoc != currWorkLoc) {
        put("work_location", currWorkLoc)
    }

    val origCategory = original.effectiveCategoryId
    val currCategory = edited.effectiveCategoryId
    if (origCategory != currCategory && currCategory.isNotEmpty()) {
        put("category", currCategory)
    }

    putIfStrChanged("sub_category", original.subCategory, edited.subCategory)
    putIfStrChanged("description_gu", original.descriptionGu, edited.descriptionGu)
    putIfStrChanged("description_en", original.descriptionEn, edited.descriptionEn)
    putIfStrChanged("address_gu", original.addressGu, edited.addressGu)
    putIfStrChanged("address_en", original.addressEn, edited.addressEn)
    putIfStrChanged("area_gu", original.areaGu, edited.areaGu)
    putIfStrChanged("area_en", original.areaEn, edited.areaEn)
    putIfStrChanged("city_gu", original.cityGu, edited.cityGu)
    putIfStrChanged("city_en", original.cityEn, edited.cityEn)
    putIfStrChanged("pincode", original.pincode, edited.pincode)
    putIfStrChanged("map_url", original.mapUrl, edited.mapUrl)

    val origPhone = original.phone.trim().let { if (it.isEmpty()) "" else sanitizeIndianMobile(it) ?: it }
    val currPhone = edited.phone.trim().let { if (it.isEmpty()) "" else sanitizeIndianMobile(it) ?: it }
    if (origPhone != currPhone) {
        if (currPhone.isEmpty()) put("phone", JsonNull) else put("phone", currPhone)
    }

    val origWa = original.whatsapp.trim().let { if (it.isEmpty()) "" else sanitizeIndianMobile(it) ?: it }
    val currWa = edited.whatsapp.trim().let { if (it.isEmpty()) "" else sanitizeIndianMobile(it) ?: it }
    if (origWa != currWa) {
        if (currWa.isEmpty()) put("whatsapp", JsonNull) else put("whatsapp", currWa)
    }

    putIfStrChanged("email", original.email, edited.email)
    putIfStrChanged("website", original.website, edited.website)
    if (original.isHomeBased != edited.isHomeBased) {
        put("is_home_based", edited.isHomeBased)
    }
    putIfStrChanged("working_hours", original.workingHours, edited.workingHours)
    val origYear = original.yearEstablished.trim().toIntOrNull()
    val currYear = edited.yearEstablished.trim().toIntOrNull()
    if (origYear != currYear) {
        if (currYear == null) put("year_established", JsonNull) else put("year_established", currYear)
    }
    if (original.offersDelivery != edited.offersDelivery) {
        put("offers_delivery", edited.offersDelivery)
    }
    if (original.offersOnline != edited.offersOnline) {
        put("offers_online", edited.offersOnline)
    }
    if (original.isEmergency24x7 != edited.isEmergency24x7) {
        put("is_emergency_24x7", edited.isEmergency24x7)
    }
    if (original.serviceMode != edited.serviceMode) {
        edited.serviceMode.rpcValue?.let { put("service_mode", it) }
    }
    val origLogo = original.logoUrl.trim()
    val currLogo = edited.logoUrl.trim()
    if (origLogo != currLogo) {
        put("logo_url", currLogo)
    }
    val origPhotos = capBusinessPhotoList(original.photoUrls)
    val currPhotos = capBusinessPhotoList(edited.photoUrls)
    if (origPhotos != currPhotos) {
        put("photo_urls", buildJsonArray { currPhotos.forEach { add(JsonPrimitive(it)) } })
    }
}

fun parseCreatedBusinessId(element: JsonElement): String? {
    val unwrapped = if (element is JsonArray) element.firstOrNull() ?: return null else element
    return when (unwrapped) {
        is JsonPrimitive -> unwrapped.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        is JsonObject -> {
            (unwrapped["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: (unwrapped["business_id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        }
        else -> null
    }
}

/**
 * Builds the parameter object for RPC `reject_my_business_edit`.
 */
fun buildRejectOwnerEditParams(id: String, reason: String): JsonObject = buildJsonObject {
    put("p_id", id.trim())
    put("p_reason", reason.trim())
}

/**
 * Extracts a person UUID/ID string from RPC `business_resolve_my_person_id` or fallback profile JSON.
 */
fun extractBusinessPersonId(element: JsonElement): String? = when (element) {
    is JsonNull -> null
    is JsonPrimitive -> element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    is JsonObject -> listOf("person_id", "id", "business_resolve_my_person_id", "result", "value")
        .firstNotNullOfOrNull { key ->
            (element[key] as? JsonPrimitive)?.contentOrNull
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        }
    is JsonArray -> element.firstOrNull()?.let(::extractBusinessPersonId)
}
