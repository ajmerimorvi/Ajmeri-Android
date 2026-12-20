package com.example.feature.tree

import com.example.core.preferences.AppLanguage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

data class FamilyPersonOption(
    val id: String,
    val personCode: String? = null,
    val fullNameGu: String? = null,
    val fullNameEn: String? = null,
    val firstNameGu: String? = null,
    val firstNameEn: String? = null,
    val middleNameGu: String? = null,
    val middleNameEn: String? = null,
    val lastNameGu: String? = null,
    val lastNameEn: String? = null,
    val isHead: Boolean = false,
    val isDeceased: Boolean = false,
    val status: String? = null,
    val photoUrl: String? = null,
    val gender: String? = null,
) {
    fun displayName(language: AppLanguage): String {
        val gu = fullNameGu?.trim()?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(
                firstNameGu?.trim()?.takeIf { it.isNotEmpty() },
                middleNameGu?.trim()?.takeIf { it.isNotEmpty() },
                lastNameGu?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ").takeIf { it.isNotEmpty() }

        val en = fullNameEn?.trim()?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(
                firstNameEn?.trim()?.takeIf { it.isNotEmpty() },
                middleNameEn?.trim()?.takeIf { it.isNotEmpty() },
                lastNameEn?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ").takeIf { it.isNotEmpty() }

        return when (language) {
            AppLanguage.GUJARATI -> gu ?: en
            AppLanguage.ENGLISH -> en ?: gu
        } ?: personCode?.trim()?.takeIf { it.isNotEmpty() } ?: id
    }

    fun initial(language: AppLanguage): String =
        displayName(language).trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

sealed interface FamilyTreeOpenResult {
    data object Empty : FamilyTreeOpenResult
    data class Single(val personId: String) : FamilyTreeOpenResult
    data class Multiple(val people: List<FamilyPersonOption>) : FamilyTreeOpenResult
}

/**
 * Resolves the Family -> Tree action from `get_family_people_phase5`:
 * - 0 visible people -> show empty guidance message
 * - 1 visible person -> open tree directly
 * - >1 visible people -> show "Whose tree?" picker sorted with head(s) first
 */
fun resolveFamilyTreeOpenResult(people: List<FamilyPersonOption>): FamilyTreeOpenResult {
    val valid = people.filter { it.id.isNotBlank() }
    return when {
        valid.isEmpty() -> FamilyTreeOpenResult.Empty
        valid.size == 1 -> FamilyTreeOpenResult.Single(valid.first().id)
        else -> {
            val sorted = valid.sortedWith(
                compareByDescending<FamilyPersonOption> { it.isHead }
                    .thenBy { it.isDeceased },
            )
            FamilyTreeOpenResult.Multiple(sorted)
        }
    }
}

private fun JsonObject.firstString(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key]
        if (elem is JsonPrimitive && elem !is JsonNull) {
            elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        } else {
            null
        }
    }

private fun JsonObject.firstBoolean(vararg keys: String): Boolean? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key] as? JsonPrimitive ?: return@firstNotNullOfOrNull null
        elem.booleanOrNull ?: when (elem.contentOrNull?.trim()?.lowercase(Locale.US)) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
    }

fun parseFamilyPeoplePhase5(element: JsonElement): List<FamilyPersonOption> {
    val array: JsonArray = when (element) {
        is JsonArray -> element
        is JsonObject -> {
            listOf("people", "members", "items", "data")
                .firstNotNullOfOrNull { key -> element[key] as? JsonArray }
                ?: JsonArray(emptyList())
        }
        else -> JsonArray(emptyList())
    }

    return array.mapNotNull { entry ->
        val obj = entry as? JsonObject ?: return@mapNotNull null
        val id = obj.firstString("person_id", "id") ?: return@mapNotNull null
        val status = obj.firstString("status")?.lowercase(Locale.US)
        val linkType = obj.firstString("link_type", "role", "relation")?.lowercase(Locale.US)
        val isHead = obj.firstBoolean("is_head", "head", "is_family_head")
            ?: (linkType == "head" || obj.firstBoolean("is_primary") == true && linkType == "head")
        val isDeceased = obj.firstBoolean("is_deceased", "deceased")
            ?: (status == "deceased")

        FamilyPersonOption(
            id = id,
            personCode = obj.firstString("person_code", "member_code"),
            fullNameGu = obj.firstString("full_name_gu", "display_name_gu", "name_gu"),
            fullNameEn = obj.firstString("full_name_en", "display_name_en", "name_en"),
            firstNameGu = obj.firstString("first_name_gu"),
            firstNameEn = obj.firstString("first_name_en"),
            middleNameGu = obj.firstString("middle_name_gu"),
            middleNameEn = obj.firstString("middle_name_en"),
            lastNameGu = obj.firstString("last_name_gu"),
            lastNameEn = obj.firstString("last_name_en"),
            isHead = isHead,
            isDeceased = isDeceased,
            status = status,
            photoUrl = obj.firstString("photo_url"),
            gender = obj.firstString("gender"),
        )
    }
}
