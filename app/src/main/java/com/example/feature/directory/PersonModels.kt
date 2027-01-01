package com.example.feature.directory

import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class DirectorySegment {
    FAMILIES,
    PERSONS,
}

data class SearchPersonsParams(
    val search: String? = null,
    val offset: Int = 0,
    val limit: Int = DEFAULT_PAGE_SIZE,
    val subCaste: String? = null,
    val village: String? = null,
    val area: String? = null,
    val occupation: String? = null,
    val sort: String? = DirectorySortOption.NAME.rpcValue,
) {
    companion object {
        const val DEFAULT_PAGE_SIZE = 30
    }
}

@Serializable
data class DirectoryPerson(
    @SerialName("id") val id: String? = null,
    @SerialName("person_code") val personCode: String? = null,
    @SerialName("first_name_gu") val firstNameGu: String? = null,
    @SerialName("first_name_en") val firstNameEn: String? = null,
    @SerialName("middle_name_gu") val middleNameGu: String? = null,
    @SerialName("middle_name_en") val middleNameEn: String? = null,
    @SerialName("last_name_gu") val lastNameGu: String? = null,
    @SerialName("last_name_en") val lastNameEn: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("sub_caste_gu") val subCasteGu: String? = null,
    @SerialName("sub_caste_en") val subCasteEn: String? = null,
    @SerialName("village_city_gu") val villageCityGu: String? = null,
    @SerialName("village_city_en") val villageCityEn: String? = null,
    @SerialName("area_gu") val areaGu: String? = null,
    @SerialName("area_en") val areaEn: String? = null,
) {
    fun displayFullName(language: AppLanguage): String =
        formatPersonName(
            firstGu = firstNameGu,
            middleGu = middleNameGu,
            lastGu = lastNameGu,
            firstEn = firstNameEn,
            middleEn = middleNameEn,
            lastEn = lastNameEn,
            language = language,
        ) ?: Family.MISSING_NAME_PLACEHOLDER

    fun displaySubCasteAndVillageLine(language: AppLanguage): String? {
        val subCaste = localizedOrNull(subCasteGu, subCasteEn, language)
        val village = localizedOrNull(villageCityGu, villageCityEn, language)
        return listOfNotNull(subCaste, village).takeIf { it.isNotEmpty() }?.joinToString(" • ")
    }

    fun avatarInitial(language: AppLanguage): String {
        val name = formatPersonName(
            firstGu = firstNameGu,
            middleGu = middleNameGu,
            lastGu = lastNameGu,
            firstEn = firstNameEn,
            middleEn = middleNameEn,
            lastEn = lastNameEn,
            language = language,
        )
        return name?.firstOrNull()?.uppercaseChar()?.toString() ?: Family.MISSING_NAME_PLACEHOLDER
    }

    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }
}

@Serializable
data class PersonProfileDetails(
    @SerialName("id") val id: String? = null,
    @SerialName("person_code") val personCode: String? = null,
    @SerialName("first_name_gu") val firstNameGu: String? = null,
    @SerialName("first_name_en") val firstNameEn: String? = null,
    @SerialName("middle_name_gu") val middleNameGu: String? = null,
    @SerialName("middle_name_en") val middleNameEn: String? = null,
    @SerialName("last_name_gu") val lastNameGu: String? = null,
    @SerialName("last_name_en") val lastNameEn: String? = null,
    @SerialName("gender") val gender: String? = null,
    @SerialName("date_of_birth") val dateOfBirth: String? = null,
    @SerialName("date_of_death") val dateOfDeath: String? = null,
    @SerialName("is_deceased") val isDeceased: Boolean? = null,
    @SerialName("biography_gu") val biographyGu: String? = null,
    @SerialName("biography_en") val biographyEn: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("mobile_numbers") val mobileNumbers: List<FamilyMobileNumber>? = null,
    @SerialName("family_code") val familyCode: String? = null,
    @SerialName("father_name_gu") val fatherNameGu: String? = null,
    @SerialName("father_name_en") val fatherNameEn: String? = null,
    @SerialName("sub_caste") val subCaste: String? = null,
    @SerialName("sub_caste_gu") val subCasteGu: String? = null,
    @SerialName("sub_caste_en") val subCasteEn: String? = null,
    @SerialName("village_city") val villageCity: String? = null,
    @SerialName("village_city_gu") val villageCityGu: String? = null,
    @SerialName("village_city_en") val villageCityEn: String? = null,
    @SerialName("area") val area: String? = null,
    @SerialName("area_gu") val areaGu: String? = null,
    @SerialName("area_en") val areaEn: String? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("address_gu") val addressGu: String? = null,
    @SerialName("address_en") val addressEn: String? = null,
    @SerialName("home_map_url") val homeMapUrl: String? = null,
) {
    fun displayFullName(language: AppLanguage): String =
        formatPersonName(
            firstGu = firstNameGu,
            middleGu = middleNameGu,
            lastGu = lastNameGu,
            firstEn = firstNameEn,
            middleEn = middleNameEn,
            lastEn = lastNameEn,
            language = language,
        ) ?: Family.MISSING_NAME_PLACEHOLDER

    fun displayFatherName(language: AppLanguage): String? =
        localizedOrNull(fatherNameGu, fatherNameEn, language)

    fun displayBiography(language: AppLanguage): String? =
        localizedOrNull(biographyGu, biographyEn, language)

    fun displaySubCaste(language: AppLanguage): String? =
        localizedOrNull(subCasteGu, subCasteEn, language) ?: subCaste?.trim()?.takeIf { it.isNotEmpty() }

    fun displayVillageCity(language: AppLanguage): String? =
        localizedOrNull(villageCityGu, villageCityEn, language) ?: villageCity?.trim()?.takeIf { it.isNotEmpty() }

    fun displayArea(language: AppLanguage): String? =
        localizedOrNull(areaGu, areaEn, language) ?: area?.trim()?.takeIf { it.isNotEmpty() }

    fun displayAddress(language: AppLanguage): String? =
        localizedOrNull(addressGu, addressEn, language) ?: address?.trim()?.takeIf { it.isNotEmpty() }

    fun avatarInitial(language: AppLanguage): String {
        val name = formatPersonName(
            firstGu = firstNameGu,
            middleGu = middleNameGu,
            lastGu = lastNameGu,
            firstEn = firstNameEn,
            middleEn = middleNameEn,
            lastEn = lastNameEn,
            language = language,
        )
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
    ): String = buildString {
        val name = displayFullName(language)
        val code = personCode?.trim()?.takeIf { it.isNotEmpty() }
        val header = if (code != null) "$name ($code)" else name
        append(header)
        displayVillageCity(language)?.let {
            append("\n")
            append(it)
        }
        displayArea(language)?.let {
            append("\n")
            append(it)
        }
        append("\n")
        append(strings.shareFromAppFooter)
    }
}

@Serializable
data class PersonRelationship(
    @SerialName("relation") val relation: String? = null,
    @SerialName("person_id") val personId: String? = null,
    @SerialName("person_code") val personCode: String? = null,
    @SerialName("first_name_gu") val firstNameGu: String? = null,
    @SerialName("first_name_en") val firstNameEn: String? = null,
    @SerialName("middle_name_gu") val middleNameGu: String? = null,
    @SerialName("middle_name_en") val middleNameEn: String? = null,
    @SerialName("last_name_gu") val lastNameGu: String? = null,
    @SerialName("last_name_en") val lastNameEn: String? = null,
    @SerialName("full_name_gu") val fullNameGu: String? = null,
    @SerialName("full_name_en") val fullNameEn: String? = null,
    @SerialName("is_deceased") val isDeceased: Boolean? = null,
) {
    val normalizedRelation: String
        get() = relation?.trim()?.lowercase().orEmpty()

    fun displayName(language: AppLanguage): String =
        formatPersonName(
            firstGu = firstNameGu,
            middleGu = middleNameGu,
            lastGu = lastNameGu,
            firstEn = firstNameEn,
            middleEn = middleNameEn,
            lastEn = lastNameEn,
            language = language,
        ) ?: localizedOrNull(fullNameGu, fullNameEn, language)
            ?: Family.MISSING_NAME_PLACEHOLDER
}

@Serializable
data class PersonFamilyLink(
    @SerialName("family_record_id") val familyRecordId: String? = null,
    @SerialName("family_code") val familyCode: String? = null,
    @SerialName("head_name_gu") val headNameGu: String? = null,
    @SerialName("head_name_en") val headNameEn: String? = null,
    @SerialName("link_type") val linkType: String? = null,
    @SerialName("is_primary") val isPrimary: Boolean? = null,
) {
    fun displayHeadName(language: AppLanguage): String =
        localizedOrNull(headNameGu, headNameEn, language) ?: Family.MISSING_NAME_PLACEHOLDER
}

internal fun formatPersonName(
    firstGu: String?,
    middleGu: String?,
    lastGu: String?,
    firstEn: String?,
    middleEn: String?,
    lastEn: String?,
    language: AppLanguage,
): String? {
    val guName = listOf(firstGu, middleGu, lastGu)
        .mapNotNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } }
        .joinToString(" ")
        .takeIf { it.isNotEmpty() }
    val enName = listOf(firstEn, middleEn, lastEn)
        .mapNotNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } }
        .joinToString(" ")
        .takeIf { it.isNotEmpty() }

    return when (language) {
        AppLanguage.GUJARATI -> guName ?: enName
        AppLanguage.ENGLISH -> enName ?: guName
    }
}
