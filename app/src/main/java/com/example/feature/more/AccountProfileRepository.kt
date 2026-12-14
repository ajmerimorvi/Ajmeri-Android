package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.media.isValidHttpsPhotoUrl
import com.example.core.preferences.AppLanguage
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Serializable
data class MemberProfileMobile(
    @SerialName("mobile_number")
    val mobileNumber: String? = null,
    @SerialName("label")
    val label: String? = null,
) {
    val displayText: String?
        get() {
            val number = mobileNumber?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val lbl = label?.trim()?.takeIf { it.isNotEmpty() }
            return if (lbl != null) "$number ($lbl)" else number
        }
}

@Serializable
data class MemberOwnProfile(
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
    @SerialName("gender")
    val gender: String? = null,
    @SerialName("date_of_birth")
    val dateOfBirth: String? = null,
    @SerialName("photo_url")
    val photoUrl: String? = null,
    @SerialName("family_code")
    val familyCode: String? = null,
    @SerialName("father_name_gu")
    val fatherNameGu: String? = null,
    @SerialName("father_name_en")
    val fatherNameEn: String? = null,
    @SerialName("sub_caste_gu")
    val subCasteGu: String? = null,
    @SerialName("sub_caste_en")
    val subCasteEn: String? = null,
    @SerialName("address_gu")
    val addressGu: String? = null,
    @SerialName("address_en")
    val addressEn: String? = null,
    @SerialName("area_gu")
    val areaGu: String? = null,
    @SerialName("area_en")
    val areaEn: String? = null,
    @SerialName("village_city_gu")
    val villageCityGu: String? = null,
    @SerialName("village_city_en")
    val villageCityEn: String? = null,
    @SerialName("mobile_numbers")
    val mobileNumbers: List<MemberProfileMobile>? = null,
) {
    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    fun displayFullName(language: AppLanguage): String? {
        val guParts = listOfNotNull(
            firstNameGu?.trim()?.takeIf { it.isNotEmpty() },
            middleNameGu?.trim()?.takeIf { it.isNotEmpty() },
            lastNameGu?.trim()?.takeIf { it.isNotEmpty() },
        )
        val enParts = listOfNotNull(
            firstNameEn?.trim()?.takeIf { it.isNotEmpty() },
            middleNameEn?.trim()?.takeIf { it.isNotEmpty() },
            lastNameEn?.trim()?.takeIf { it.isNotEmpty() },
        )
        val preferred = if (language == AppLanguage.GUJARATI) guParts else enParts
        val fallback = if (language == AppLanguage.GUJARATI) enParts else guParts
        return preferred.takeIf { it.isNotEmpty() }?.joinToString(" ")
            ?: fallback.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    fun displayFatherName(language: AppLanguage): String? =
        pickLocalized(fatherNameGu, fatherNameEn, language)

    fun displaySubCaste(language: AppLanguage): String? =
        pickLocalized(subCasteGu, subCasteEn, language)

    fun displayAddress(language: AppLanguage): String? =
        pickLocalized(addressGu, addressEn, language)

    fun displayArea(language: AppLanguage): String? =
        pickLocalized(areaGu, areaEn, language)

    fun displayVillageCity(language: AppLanguage): String? =
        pickLocalized(villageCityGu, villageCityEn, language)

    val formattedMobiles: String?
        get() = mobileNumbers.orEmpty()
            .mapNotNull { it.displayText }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")

    private fun pickLocalized(gu: String?, en: String?, language: AppLanguage): String? {
        val g = gu?.trim()?.takeIf { it.isNotEmpty() }
        val e = en?.trim()?.takeIf { it.isNotEmpty() }
        return if (language == AppLanguage.GUJARATI) g ?: e else e ?: g
    }
}

class AccountProfileRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    /**
     * Calls RPC `get_my_member_profile` (no params).
     * Returns null when no verified Person record is linked to this account.
     */
    suspend fun getMyMemberProfile(): Result<MemberOwnProfile?> = runSuspendCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc(function = RPC_GET_MY_MEMBER_PROFILE)
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") return@runSuspendCatching null

        val element = json.parseToJsonElement(raw)
        val unwrapped = when (element) {
            is JsonNull -> return@runSuspendCatching null
            is JsonArray -> element.firstOrNull()?.takeUnless { it is JsonNull } ?: return@runSuspendCatching null
            else -> element
        }
        if (unwrapped !is JsonObject || unwrapped.isEmpty()) return@runSuspendCatching null
        json.decodeFromJsonElement<MemberOwnProfile>(unwrapped)
    }

    /**
     * Calls RPC `set_my_person_photo` with `{ "p_photo_url": url }` (or null to remove photo).
     * Validates non-null URLs with [isValidHttpsPhotoUrl] before calling the RPC.
     */
    suspend fun setMyPersonPhoto(url: String?): Result<String?> = runSuspendCatching {
        ensureConfigured()
        val cleanUrl = url?.trim()
        if (cleanUrl != null && !isValidHttpsPhotoUrl(cleanUrl)) {
            throw IllegalArgumentException("Invalid photo URL. Only HTTPS URLs are allowed.")
        }
        val params = buildJsonObject {
            if (cleanUrl == null) {
                put("p_photo_url", JsonNull)
            } else {
                put("p_photo_url", cleanUrl)
            }
        }
        val response = clientProvider().postgrest.rpc(
            function = RPC_SET_MY_PERSON_PHOTO,
            parameters = params,
        )
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") return@runSuspendCatching null
        val element = json.parseToJsonElement(raw)
        when (element) {
            is JsonNull -> null
            is JsonPrimitive -> element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            is JsonObject -> (element["photo_url"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            else -> cleanUrl
        }
    }

    private suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val RPC_GET_MY_MEMBER_PROFILE = "get_my_member_profile"
        private const val RPC_SET_MY_PERSON_PHOTO = "set_my_person_photo"
    }
}
