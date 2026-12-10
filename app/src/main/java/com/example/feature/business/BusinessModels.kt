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
    @SerialName("recommend_count")
    val recommendCount: Int? = null,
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

    /** Only allow https:// map_url; if home-based without map_url, this is null so no map button shows. */
    val safeHttpsMapUrl: String?
        get() = mapUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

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

    fun shareText(language: AppLanguage, strings: AppStrings): String = buildString {
        append(displayName(language))
        BusinessCategoryOption.localizedCategoryLabel(category, strings)?.let {
            append("\n")
            append(it)
        }
        formattedPhoneDisplay?.let {
            append("\n")
            append(it)
        }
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
