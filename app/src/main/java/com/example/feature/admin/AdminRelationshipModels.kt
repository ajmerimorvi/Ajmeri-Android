package com.example.feature.admin

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class RelationshipTypeOption(val value: String) {
    PARENT_CHILD("parent_child"),
    SPOUSE("spouse");

    fun label(strings: AppStrings): String = when (this) {
        PARENT_CHILD -> strings.relTypeParentChild
        SPOUSE -> strings.relTypeSpouse
    }

    val connectorSymbol: String
        get() = when (this) {
            PARENT_CHILD -> "->"
            SPOUSE -> "<->"
        }

    companion object {
        fun fromRaw(raw: String?): RelationshipTypeOption =
            if (raw?.trim().equals("spouse", ignoreCase = true)) SPOUSE else PARENT_CHILD
    }
}

enum class RelationshipAction(val value: String) {
    ADD("add"),
    CHANGE("change"),
    END("end"),
    REMOVE("remove");

    fun shortLabel(strings: AppStrings): String = when (this) {
        ADD -> strings.relActionAdd
        CHANGE -> strings.relActionChange
        END -> strings.relActionEnd
        REMOVE -> strings.relActionRemove
    }

    fun longLabel(strings: AppStrings): String = when (this) {
        ADD -> strings.relActionAddLong
        CHANGE -> strings.relActionChangeLong
        END -> strings.relActionEndLong
        REMOVE -> strings.relActionRemoveLong
    }

    val requiresExistingRelationship: Boolean
        get() = this != ADD

    companion object {
        fun fromRaw(raw: String?): RelationshipAction =
            entries.firstOrNull { it.value.equals(raw?.trim(), ignoreCase = true) } ?: ADD
    }
}

enum class RelationshipScope(val value: String) {
    PENDING("pending"),
    HISTORY("history");

    fun label(strings: AppStrings): String = when (this) {
        PENDING -> strings.relScopePending
        HISTORY -> strings.relScopeHistory
    }
}

enum class RelationshipStatusFilter(val rpcValue: String?) {
    ALL(null),
    APPROVED("approved"),
    PENDING("pending");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.relListStatusAll
        APPROVED -> strings.relListStatusApproved
        PENDING -> strings.relListStatusPending
    }
}

@Serializable
data class RelationshipRequestItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("action")
    val action: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("relationship_type")
    val relationshipType: String? = null,
    @SerialName("requester_name")
    val requesterName: String? = null,
    @SerialName("requester_role")
    val requesterRole: String? = null,
    @SerialName("requester_note")
    val requesterNote: String? = null,
    @SerialName("sub_admin_note")
    val subAdminNote: String? = null,
    @SerialName("decision_note")
    val decisionNote: String? = null,
    @SerialName("proposed_valid_from")
    val proposedValidFrom: String? = null,
    @SerialName("proposed_valid_to")
    val proposedValidTo: String? = null,
    @SerialName("person_a_id")
    val personAId: String? = null,
    @SerialName("person_a_name_gu")
    val personANameGu: String? = null,
    @SerialName("person_a_name_en")
    val personANameEn: String? = null,
    @SerialName("person_a_code")
    val personACode: String? = null,
    @SerialName("person_b_id")
    val personBId: String? = null,
    @SerialName("person_b_name_gu")
    val personBNameGu: String? = null,
    @SerialName("person_b_name_en")
    val personBNameEn: String? = null,
    @SerialName("person_b_code")
    val personBCode: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    fun personANameFor(language: AppLanguage): String =
        pickLocalized(language, personANameGu, personANameEn, personACode ?: "—")

    fun personBNameFor(language: AppLanguage): String =
        pickLocalized(language, personBNameGu, personBNameEn, personBCode ?: "—")

    fun pairDisplay(language: AppLanguage): String {
        val sym = RelationshipTypeOption.fromRaw(relationshipType).connectorSymbol
        return "${personANameFor(language)} $sym ${personBNameFor(language)}"
    }
}

@Serializable
data class RelationshipListItem(
    @SerialName("id")
    val id: String = "",
    @SerialName("relationship_type")
    val relationshipType: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("valid_from")
    val validFrom: String? = null,
    @SerialName("valid_to")
    val validTo: String? = null,
    @SerialName("person_a_id")
    val personAId: String? = null,
    @SerialName("person_a_name_gu")
    val personANameGu: String? = null,
    @SerialName("person_a_name_en")
    val personANameEn: String? = null,
    @SerialName("person_a_code")
    val personACode: String? = null,
    @SerialName("person_b_id")
    val personBId: String? = null,
    @SerialName("person_b_name_gu")
    val personBNameGu: String? = null,
    @SerialName("person_b_name_en")
    val personBNameEn: String? = null,
    @SerialName("person_b_code")
    val personBCode: String? = null,
    @SerialName("total_count")
    val totalCount: Int? = null,
) {
    fun personANameFor(language: AppLanguage): String =
        pickLocalized(language, personANameGu, personANameEn, personACode ?: "—")

    fun personBNameFor(language: AppLanguage): String =
        pickLocalized(language, personBNameGu, personBNameEn, personBCode ?: "—")

    fun pairDisplay(language: AppLanguage): String {
        val sym = RelationshipTypeOption.fromRaw(relationshipType).connectorSymbol
        return "${personANameFor(language)} $sym ${personBNameFor(language)}"
    }
}

data class PersonRef(
    val id: String,
    val nameGu: String? = null,
    val nameEn: String? = null,
    val personCode: String? = null,
) {
    fun displayNameFor(language: AppLanguage): String =
        pickLocalized(language, nameGu, nameEn, personCode ?: id)

    companion object {
        fun fromManaged(person: ManagedPerson): PersonRef = PersonRef(
            id = person.id,
            nameGu = listOfNotNull(
                person.firstNameGu?.trim()?.takeIf { it.isNotEmpty() },
                person.middleNameGu?.trim()?.takeIf { it.isNotEmpty() },
                person.lastNameGu?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ").ifBlank { null },
            nameEn = listOfNotNull(
                person.firstNameEn?.trim()?.takeIf { it.isNotEmpty() },
                person.middleNameEn?.trim()?.takeIf { it.isNotEmpty() },
                person.lastNameEn?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ").ifBlank { null },
            personCode = person.personCode,
        )
    }
}

/**
 * Builds p_data for RPC "admin_create_relationship" (super_admin + action "add").
 * Empty dates are explicitly sent as null.
 */
fun buildAdminCreateRelationshipPayload(
    personAId: String,
    personBId: String,
    relationshipType: RelationshipTypeOption,
    validFrom: String,
    validTo: String,
): JsonObject = buildJsonObject {
    put("person_a_id", personAId)
    put("person_b_id", personBId)
    put("relationship_type", relationshipType.value)
    val fromTrimmed = validFrom.trim()
    if (fromTrimmed.isEmpty()) put("valid_from", JsonNull) else put("valid_from", fromTrimmed)
    val toTrimmed = validTo.trim()
    if (toTrimmed.isEmpty()) put("valid_to", JsonNull) else put("valid_to", toTrimmed)
}

/**
 * Builds p_data for RPC "propose_relationship_phase4".
 */
fun buildProposeRelationshipPayload(
    action: RelationshipAction,
    existingRelationshipId: String?,
    personAId: String,
    personBId: String,
    relationshipType: RelationshipTypeOption,
    validFrom: String,
    validTo: String,
    note: String,
): JsonObject = buildJsonObject {
    put("action", action.value)
    val existing = if (action == RelationshipAction.ADD) null else existingRelationshipId?.trim()?.takeIf { it.isNotEmpty() }
    if (existing == null) put("existing_relationship_id", JsonNull) else put("existing_relationship_id", existing)
    put("person_a_id", personAId)
    put("person_b_id", personBId)
    put("relationship_type", relationshipType.value)
    val fromTrimmed = validFrom.trim()
    if (fromTrimmed.isEmpty()) put("valid_from", JsonNull) else put("valid_from", fromTrimmed)
    val toTrimmed = validTo.trim()
    if (toTrimmed.isEmpty()) put("valid_to", JsonNull) else put("valid_to", toTrimmed)
    val noteTrimmed = note.trim()
    if (noteTrimmed.isEmpty()) put("note", JsonNull) else put("note", noteTrimmed)
}

fun isDuplicateRelationshipError(errorText: String?): Boolean =
    errorText?.contains("duplicate relationship", ignoreCase = true) == true

private fun pickLocalized(
    language: AppLanguage,
    gu: String?,
    en: String?,
    fallback: String,
): String = when (language) {
    AppLanguage.GUJARATI -> gu?.takeIf { it.isNotBlank() } ?: en?.takeIf { it.isNotBlank() }
    AppLanguage.ENGLISH -> en?.takeIf { it.isNotBlank() } ?: gu?.takeIf { it.isNotBlank() }
} ?: fallback
