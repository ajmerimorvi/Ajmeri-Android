package com.example.feature.admin

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.more.FlexibleNullableIdSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Serializable
data class ManagedPerson(
    @SerialName("id")
    val id: String = "",
    @SerialName("person_code")
    val personCode: String? = null,
    @SerialName("first_name_gu")
    val firstNameGu: String? = null,
    @SerialName("first_name_en")
    val firstNameEn: String? = null,
    @SerialName("middle_name_gu")
    val middleNameGu: String? = null,
    @SerialName("middle_name_en")
    val middleNameEn: String? = null,
    @SerialName("last_name_gu")
    val lastNameGu: String? = null,
    @SerialName("last_name_en")
    val lastNameEn: String? = null,
    @SerialName("gender")
    val gender: String? = null,
    @SerialName("date_of_birth")
    val dateOfBirth: String? = null,
    @SerialName("date_of_death")
    val dateOfDeath: String? = null,
    @SerialName("is_deceased")
    val isDeceased: Boolean? = null,
    @SerialName("photo_url")
    val photoUrl: String? = null,
    @SerialName("biography_gu")
    val biographyGu: String? = null,
    @SerialName("biography_en")
    val biographyEn: String? = null,
    @SerialName("status")
    val status: String? = null,
) {
    fun fullNameFor(language: AppLanguage): String {
        val gu = listOfNotNull(
            firstNameGu?.trim()?.takeIf { it.isNotEmpty() },
            middleNameGu?.trim()?.takeIf { it.isNotEmpty() },
            lastNameGu?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" ")

        val en = listOfNotNull(
            firstNameEn?.trim()?.takeIf { it.isNotEmpty() },
            middleNameEn?.trim()?.takeIf { it.isNotEmpty() },
            lastNameEn?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" ")

        return when (language) {
            AppLanguage.GUJARATI -> gu.ifBlank { en }
            AppLanguage.ENGLISH -> en.ifBlank { gu }
        }.ifBlank { personCode?.takeIf { it.isNotBlank() } ?: id }
    }
}

@Serializable
data class FamilyPickerItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("status")
    val status: String? = null,
) {
    fun headNameFor(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> headNameGu?.takeIf { it.isNotBlank() } ?: headNameEn.orEmpty()
        AppLanguage.ENGLISH -> headNameEn?.takeIf { it.isNotBlank() } ?: headNameGu.orEmpty()
    }.ifBlank { familyCode.orEmpty() }
}

@Serializable
data class PersonMobileItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("mobile_number")
    val mobileNumber: String? = null,
    @SerialName("label")
    val label: String? = null,
    @SerialName("visibility")
    val visibility: String? = null,
)

@Serializable
data class PersonFieldVisibilityItem(
    @SerialName("field_key")
    val fieldKey: String? = null,
    @SerialName("visibility")
    val visibility: String? = null,
)

@Serializable
data class PersonFamilyLinkItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("family_record_id")
    val familyRecordId: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("head_name_gu")
    val headNameGu: String? = null,
    @SerialName("head_name_en")
    val headNameEn: String? = null,
    @SerialName("link_type")
    val linkType: String? = null,
    @SerialName("is_primary")
    val isPrimary: Boolean? = null,
    @SerialName("status")
    val status: String? = null,
) {
    fun headNameFor(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> headNameGu?.takeIf { it.isNotBlank() } ?: headNameEn.orEmpty()
        AppLanguage.ENGLISH -> headNameEn?.takeIf { it.isNotBlank() } ?: headNameGu.orEmpty()
    }.ifBlank { familyCode.orEmpty() }
}

@Serializable
data class PersonAccountLinkItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("profile_id")
    val profileId: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("login_identifier")
    val loginIdentifier: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("note")
    val note: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

@Serializable
data class ActiveProfilePickerItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("login_identifier")
    val loginIdentifier: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
)

enum class PersonGenderOption(val value: String) {
    MALE("male"),
    FEMALE("female"),
    OTHER("other"),
    UNKNOWN("unknown");

    fun label(strings: AppStrings): String = when (this) {
        MALE -> strings.personGenderMale
        FEMALE -> strings.personGenderFemale
        OTHER -> strings.personGenderOther
        UNKNOWN -> strings.personGenderUnknown
    }

    companion object {
        fun fromRaw(raw: String?): PersonGenderOption? =
            entries.firstOrNull { it.value.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class PersonStatusOption(val value: String) {
    ACTIVE("active"),
    ARCHIVED("archived"),
    DECEASED("deceased");

    fun label(strings: AppStrings): String = when (this) {
        ACTIVE -> strings.personStatusActive
        ARCHIVED -> strings.personStatusArchived
        DECEASED -> strings.personStatusDeceased
    }

    companion object {
        fun fromRaw(raw: String?): PersonStatusOption =
            entries.firstOrNull { it.value.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

enum class VisibilityOption(val value: String) {
    PUBLIC("public"),
    MEMBERS("members"),
    PRIVATE("private");

    fun label(strings: AppStrings): String = when (this) {
        PUBLIC -> strings.personVisibilityPublic
        MEMBERS -> strings.personVisibilityMembers
        PRIVATE -> strings.personVisibilityPrivate
    }

    companion object {
        fun fromRaw(raw: String?): VisibilityOption =
            entries.firstOrNull { it.value.equals(raw?.trim(), ignoreCase = true) } ?: MEMBERS
    }
}

enum class PersonPrivacyField(val fieldKey: String) {
    NAME("name"),
    GENDER("gender"),
    DATE_OF_BIRTH("date_of_birth"),
    DATE_OF_DEATH("date_of_death"),
    PHOTO("photo"),
    BIOGRAPHY("biography"),
    MOBILE("mobile");

    fun label(strings: AppStrings): String = when (this) {
        NAME -> strings.personPrivacyFieldName
        GENDER -> strings.personPrivacyFieldGender
        DATE_OF_BIRTH -> strings.personPrivacyFieldDob
        DATE_OF_DEATH -> strings.personPrivacyFieldDod
        PHOTO -> strings.personPrivacyFieldPhoto
        BIOGRAPHY -> strings.personPrivacyFieldBio
        MOBILE -> strings.personPrivacyFieldMobile
    }
}

data class PersonFormData(
    val firstNameGu: String = "",
    val firstNameEn: String = "",
    val middleNameGu: String = "",
    val middleNameEn: String = "",
    val lastNameGu: String = "",
    val lastNameEn: String = "",
    val gender: PersonGenderOption? = null,
    val dateOfBirth: String = "",
    val dateOfDeath: String = "",
    val isDeceased: Boolean = false,
    val biographyGu: String = "",
    val biographyEn: String = "",
    val status: PersonStatusOption = PersonStatusOption.ACTIVE,
) {
    companion object {
        fun fromPerson(person: ManagedPerson): PersonFormData = PersonFormData(
            firstNameGu = person.firstNameGu.orEmpty(),
            firstNameEn = person.firstNameEn.orEmpty(),
            middleNameGu = person.middleNameGu.orEmpty(),
            middleNameEn = person.middleNameEn.orEmpty(),
            lastNameGu = person.lastNameGu.orEmpty(),
            lastNameEn = person.lastNameEn.orEmpty(),
            gender = PersonGenderOption.fromRaw(person.gender) ?: PersonGenderOption.UNKNOWN,
            dateOfBirth = person.dateOfBirth?.take(10).orEmpty(),
            dateOfDeath = person.dateOfDeath?.take(10).orEmpty(),
            isDeceased = person.isDeceased == true,
            biographyGu = person.biographyGu.orEmpty(),
            biographyEn = person.biographyEn.orEmpty(),
            status = PersonStatusOption.fromRaw(person.status),
        )
    }
}

/**
 * Builds p_data for RPC "create_person": includes ONLY filled fields (omits empty strings).
 */
fun buildCreatePersonPayload(form: PersonFormData): JsonObject = buildJsonObject {
    fun putIfFilled(key: String, raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty()) put(key, trimmed)
    }
    putIfFilled("first_name_gu", form.firstNameGu)
    putIfFilled("first_name_en", form.firstNameEn)
    putIfFilled("middle_name_gu", form.middleNameGu)
    putIfFilled("middle_name_en", form.middleNameEn)
    putIfFilled("last_name_gu", form.lastNameGu)
    putIfFilled("last_name_en", form.lastNameEn)
    form.gender?.let { put("gender", it.value) }
    putIfFilled("date_of_birth", form.dateOfBirth)
    putIfFilled("date_of_death", form.dateOfDeath)
    put("is_deceased", form.isDeceased)
    putIfFilled("biography_gu", form.biographyGu)
    putIfFilled("biography_en", form.biographyEn)
    put("status", form.status.value)
}

/**
 * Builds p_data for RPC "update_person": includes all editable fields (null for cleared optional text/dates).
 */
fun buildUpdatePersonPayload(form: PersonFormData): JsonObject = buildJsonObject {
    fun putOrNull(key: String, raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) put(key, JsonNull) else put(key, trimmed)
    }
    putOrNull("first_name_gu", form.firstNameGu)
    putOrNull("first_name_en", form.firstNameEn)
    putOrNull("middle_name_gu", form.middleNameGu)
    putOrNull("middle_name_en", form.middleNameEn)
    putOrNull("last_name_gu", form.lastNameGu)
    putOrNull("last_name_en", form.lastNameEn)
    put("gender", (form.gender ?: PersonGenderOption.UNKNOWN).value)
    putOrNull("date_of_birth", form.dateOfBirth)
    putOrNull("date_of_death", form.dateOfDeath)
    put("is_deceased", form.isDeceased)
    putOrNull("biography_gu", form.biographyGu)
    putOrNull("biography_en", form.biographyEn)
    put("status", form.status.value)
}

/**
 * Extracts the new person UUID from RPC "create_person" regardless of whether it returns
 * a plain JSON string, an object with "id" / "person_id", or a single-element array.
 */
fun parseCreatedPersonId(element: JsonElement): String? {
    val unwrapped = when (element) {
        is JsonArray -> element.firstOrNull() ?: return null
        else -> element
    }
    return when (unwrapped) {
        is JsonPrimitive -> unwrapped.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        is JsonObject -> {
            (unwrapped["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: (unwrapped["person_id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        }
        else -> null
    }
}

fun personGenderDisplay(raw: String?, strings: AppStrings): String =
    PersonGenderOption.fromRaw(raw)?.label(strings)
        ?: raw?.takeIf { it.isNotBlank() }
        ?: strings.personGenderUnknown

fun personStatusDisplay(raw: String?, strings: AppStrings): String = when (raw?.trim()?.lowercase()) {
    "active" -> strings.personStatusActive
    "archived" -> strings.personStatusArchived
    "deceased" -> strings.personStatusDeceased
    else -> raw?.takeIf { it.isNotBlank() } ?: strings.personStatusActive
}

// --- Super Admin Person Delete & Recycle Bin Models (v1.7.0) ---

@Serializable
data class PersonDeleteImpact(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("person_code")
    val personCode: String? = null,
    @SerialName("first_name_gu")
    val firstNameGu: String? = null,
    @SerialName("first_name_en")
    val firstNameEn: String? = null,
    @SerialName("middle_name_gu")
    val middleNameGu: String? = null,
    @SerialName("middle_name_en")
    val middleNameEn: String? = null,
    @SerialName("last_name_gu")
    val lastNameGu: String? = null,
    @SerialName("last_name_en")
    val lastNameEn: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("approved_family_links")
    val approvedFamilyLinks: Int = 0,
    @SerialName("pending_family_links")
    val pendingFamilyLinks: Int = 0,
    @SerialName("approved_relationships")
    val approvedRelationships: Int = 0,
    @SerialName("mobile_numbers")
    val mobileNumbers: Int = 0,
    @SerialName("verified_accounts")
    val verifiedAccounts: Int = 0,
    @SerialName("owned_business_listings")
    val ownedBusinessListings: Int = 0,
    @SerialName("owned_active_business_listings")
    val ownedActiveBusinessListings: Int = 0,
    @SerialName("blockers")
    val blockers: List<String> = emptyList(),
    @SerialName("can_delete")
    val canDelete: Boolean = false,
)

@Serializable
data class DeletedPerson(
    @Serializable(with = FlexibleNullableIdSerializer::class)
    @SerialName("id")
    val id: String? = null,
    @SerialName("person_code")
    val personCode: String? = null,
    @SerialName("first_name_gu")
    val firstNameGu: String? = null,
    @SerialName("first_name_en")
    val firstNameEn: String? = null,
    @SerialName("middle_name_gu")
    val middleNameGu: String? = null,
    @SerialName("middle_name_en")
    val middleNameEn: String? = null,
    @SerialName("last_name_gu")
    val lastNameGu: String? = null,
    @SerialName("last_name_en")
    val lastNameEn: String? = null,
    @SerialName("photo_url")
    val photoUrl: String? = null,
    @SerialName("status_before_delete")
    val statusBeforeDelete: String? = null,
    @SerialName("deleted_at")
    val deletedAt: String? = null,
    @SerialName("deleted_by")
    val deletedBy: String? = null,
    @SerialName("deletion_reason")
    val deletionReason: String? = null,
) {
    fun fullNameFor(language: AppLanguage): String {
        val gu = listOfNotNull(
            firstNameGu?.trim()?.takeIf { it.isNotEmpty() },
            middleNameGu?.trim()?.takeIf { it.isNotEmpty() },
            lastNameGu?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" ")

        val en = listOfNotNull(
            firstNameEn?.trim()?.takeIf { it.isNotEmpty() },
            middleNameEn?.trim()?.takeIf { it.isNotEmpty() },
            lastNameEn?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" ")

        return when (language) {
            AppLanguage.GUJARATI -> gu.ifBlank { en }
            AppLanguage.ENGLISH -> en.ifBlank { gu }
        }.ifBlank { personCode?.takeIf { it.isNotBlank() } ?: id?.takeIf { it.isNotBlank() } ?: "—" }
    }
}

fun canConfirmPersonDelete(impact: PersonDeleteImpact?, reason: String): Boolean =
    impact != null && impact.canDelete && reason.trim().length >= 3

fun canConfirmPermanentDelete(text: String): Boolean = text == "DELETE"

private val personDeleteLenientJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

fun parsePersonDeleteImpact(element: JsonElement): PersonDeleteImpact {
    val obj = when (element) {
        is JsonObject -> element
        is JsonArray -> element.firstOrNull() as? JsonObject
        else -> null
    } ?: throw IllegalStateException("Unexpected response from person_delete_impact.")
    return personDeleteLenientJson.decodeFromJsonElement(obj)
}

fun parsePersonDeleteImpact(rawJson: String): PersonDeleteImpact =
    parsePersonDeleteImpact(personDeleteLenientJson.parseToJsonElement(rawJson))

fun parseDeletedPersonRow(rawJson: String): DeletedPerson =
    personDeleteLenientJson.decodeFromString(rawJson)
