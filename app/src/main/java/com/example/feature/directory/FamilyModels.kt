package com.example.feature.directory

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class DirectorySortOption(val rpcValue: String) {
    NAME("name"),
    RECENT("recent"),
    UPDATED("updated"),
    CITY("city"),
    SUBCASTE("subcaste"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        NAME -> strings.sortName
        RECENT -> strings.sortRecent
        UPDATED -> strings.sortUpdated
        CITY -> strings.sortCity
        SUBCASTE -> strings.sortSubCaste
    }
}

enum class DirectoryViewMode {
    CARDS,
    LIST,
}

data class SearchFamiliesParams(
    val query: String? = null,
    val subCaste: String? = null,
    val village: String? = null,
    val area: String? = null,
    val occupation: String? = null,
    val offset: Int = 0,
    val limit: Int = DEFAULT_PAGE_SIZE,
    val sort: String? = DirectorySortOption.NAME.rpcValue,
) {
    companion object {
        const val DEFAULT_PAGE_SIZE = 30
    }
}

@Serializable
data class FilterOption(
    @SerialName("value") val value: String? = null,
)

@Serializable
data class Family(
    @SerialName("id") val id: String,
    @SerialName("family_code") val familyCode: String? = null,
    @SerialName("head_name_gu") val headNameGu: String? = null,
    @SerialName("head_name_en") val headNameEn: String? = null,
    @SerialName("father_name_gu") val fatherNameGu: String? = null,
    @SerialName("father_name_en") val fatherNameEn: String? = null,
    @SerialName("sub_caste_gu") val subCasteGu: String? = null,
    @SerialName("sub_caste_en") val subCasteEn: String? = null,
    @SerialName("village_city_gu") val villageCityGu: String? = null,
    @SerialName("village_city_en") val villageCityEn: String? = null,
    @SerialName("area_gu") val areaGu: String? = null,
    @SerialName("area_en") val areaEn: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("record_visibility") val recordVisibility: String? = null,
    @SerialName("status") val status: String? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(gu = headNameGu, en = headNameEn, language = language) ?: MISSING_NAME_PLACEHOLDER

    fun displaySubCaste(language: AppLanguage): String? =
        localizedOrNull(gu = subCasteGu, en = subCasteEn, language = language)

    fun displayLocationLine(language: AppLanguage): String? {
        val area = localizedOrNull(gu = areaGu, en = areaEn, language = language)
        val villageCity = localizedOrNull(gu = villageCityGu, en = villageCityEn, language = language)
        val parts = listOfNotNull(area, villageCity)
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    fun avatarInitial(language: AppLanguage): String {
        val name = localizedOrNull(gu = headNameGu, en = headNameEn, language = language)
        return name?.firstOrNull()?.uppercaseChar()?.toString() ?: MISSING_NAME_PLACEHOLDER
    }

    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }

    companion object {
        const val MISSING_NAME_PLACEHOLDER = "—"
    }
}

@Serializable
data class FamilyMobileNumber(
    @SerialName("mobile_number") val mobileNumber: String? = null,
    @SerialName("label") val label: String? = null,
    @SerialName("is_primary") val isPrimary: Boolean? = null,
)

@Serializable
data class FamilyOccupation(
    @SerialName("occupation_type") val occupationType: String? = null,
    @SerialName("title_gu") val titleGu: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    @SerialName("organization_gu") val organizationGu: String? = null,
    @SerialName("organization_en") val organizationEn: String? = null,
)

@Serializable
data class FamilyDetails(
    @SerialName("id") val id: String? = null,
    @SerialName("family_code") val familyCode: String? = null,
    @SerialName("head_name_gu") val headNameGu: String? = null,
    @SerialName("head_name_en") val headNameEn: String? = null,
    @SerialName("father_name_gu") val fatherNameGu: String? = null,
    @SerialName("father_name_en") val fatherNameEn: String? = null,
    @SerialName("sub_caste_gu") val subCasteGu: String? = null,
    @SerialName("sub_caste_en") val subCasteEn: String? = null,
    @SerialName("village_city_gu") val villageCityGu: String? = null,
    @SerialName("village_city_en") val villageCityEn: String? = null,
    @SerialName("area_gu") val areaGu: String? = null,
    @SerialName("area_en") val areaEn: String? = null,
    @SerialName("address_gu") val addressGu: String? = null,
    @SerialName("address_en") val addressEn: String? = null,
    @SerialName("mobile_numbers") val mobileNumbers: List<FamilyMobileNumber>? = null,
    @SerialName("occupations") val occupations: List<FamilyOccupation>? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("home_map_url") val homeMapUrl: String? = null,
    @SerialName("record_visibility") val recordVisibility: String? = null,
    @SerialName("status") val status: String? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(gu = headNameGu, en = headNameEn, language = language)
            ?: Family.MISSING_NAME_PLACEHOLDER

    fun displayFatherName(language: AppLanguage): String? =
        localizedOrNull(gu = fatherNameGu, en = fatherNameEn, language = language)

    fun displaySubCaste(language: AppLanguage): String? =
        localizedOrNull(gu = subCasteGu, en = subCasteEn, language = language)

    fun displayVillageCity(language: AppLanguage): String? =
        localizedOrNull(gu = villageCityGu, en = villageCityEn, language = language)

    fun displayArea(language: AppLanguage): String? =
        localizedOrNull(gu = areaGu, en = areaEn, language = language)

    fun displayAddress(language: AppLanguage): String? =
        localizedOrNull(gu = addressGu, en = addressEn, language = language)

    fun avatarInitial(language: AppLanguage): String {
        val name = localizedOrNull(gu = headNameGu, en = headNameEn, language = language)
        return name?.firstOrNull()?.uppercaseChar()?.toString() ?: Family.MISSING_NAME_PLACEHOLDER
    }

    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }

    val safeHttpsMapUrl: String?
        get() = homeMapUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true)
        }

    val cleanMobileNumbers: List<FamilyMobileNumber>
        get() = mobileNumbers.orEmpty().filter { !it.mobileNumber.isNullOrBlank() }

    fun shareText(
        language: AppLanguage,
        strings: com.example.core.i18n.AppStrings =
            if (language == AppLanguage.GUJARATI) {
                com.example.core.i18n.GujaratiStrings
            } else {
                com.example.core.i18n.EnglishStrings
            },
        isGuest: Boolean = false,
    ): String = buildString {
        val name = displayHeadName(language)
        val code = familyCode?.trim()?.takeIf { it.isNotEmpty() }
        val header = if (code != null) "$name ($code)" else name
        append(header)
        val hideNonPublicDetails = isGuest &&
            recordVisibility != null &&
            !recordVisibility.equals("public", ignoreCase = true)
        if (!hideNonPublicDetails) {
            displaySubCaste(language)?.let {
                append("\n")
                append(it)
            }
            displayVillageCity(language)?.let {
                append("\n")
                append(it)
            }
            displayArea(language)?.let {
                append("\n")
                append(it)
            }
        }
        append("\n")
        append(strings.shareFromAppFooter)
    }
}

internal fun localizedOrNull(gu: String?, en: String?, language: AppLanguage): String? {
    val guClean = gu?.trim()?.takeIf { it.isNotEmpty() }
    val enClean = en?.trim()?.takeIf { it.isNotEmpty() }
    return when (language) {
        AppLanguage.GUJARATI -> guClean ?: enClean
        AppLanguage.ENGLISH -> enClean ?: guClean
    }
}
