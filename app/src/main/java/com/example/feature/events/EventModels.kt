package com.example.feature.events

import com.example.core.i18n.AppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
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

enum class EventFeedFilter(val rpcValue: String) {
    MY_FAMILY("my_family"),
    COMMUNITY("community"),
    INVITED("invited"),
    CALENDAR("calendar");

    fun label(strings: AppStrings): String = when (this) {
        MY_FAMILY -> strings.eventsFilterMyFamily
        COMMUNITY -> strings.eventsFilterCommunity
        INVITED -> strings.eventsFilterInvited
        CALENDAR -> strings.eventsFilterCalendar
    }
}

enum class EventCategory(val rpcValue: String?) {
    ALL(null),
    WEDDING("wedding"),
    ENGAGEMENT("engagement"),
    BIRTH("birth"),
    DEATH_ANNOUNCEMENT("death_announcement"),
    BESANU("besanu"),
    RELIGIOUS("religious"),
    OTHER("other");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.eventsCategoryAll
        WEDDING -> strings.eventsCategoryWedding
        ENGAGEMENT -> strings.eventsCategoryEngagement
        BIRTH -> strings.eventsCategoryBirth
        DEATH_ANNOUNCEMENT -> strings.eventsCategoryDeathAnnouncement
        BESANU -> strings.eventsCategoryBesanu
        RELIGIOUS -> strings.eventsCategoryReligious
        OTHER -> strings.eventsCategoryOther
    }

    companion object {
        fun fromRpcValue(raw: String?): EventCategory? {
            val normalized = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return entries.firstOrNull { it.rpcValue == normalized } ?: OTHER
        }
    }
}

enum class RsvpResponseOption(val rpcValue: String) {
    GOING("going"),
    MAYBE("maybe"),
    DECLINED("declined");

    fun label(strings: AppStrings): String = when (this) {
        GOING -> strings.eventRsvpGoing
        MAYBE -> strings.eventRsvpMaybe
        DECLINED -> strings.eventRsvpDeclined
    }

    companion object {
        fun fromRpcValue(raw: String?): RsvpResponseOption? {
            val normalized = raw?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.rpcValue == normalized }
        }
    }
}

@Serializable
data class EventListItem(
    @SerialName("id")
    val id: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("start_at")
    val startAt: String? = null,
    @SerialName("end_at")
    val endAt: String? = null,
    @SerialName("venue_gu")
    val venueGu: String? = null,
    @SerialName("venue_en")
    val venueEn: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("audience_scope")
    val audienceScope: String? = null,
    @SerialName("family_id")
    val familyId: String? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("rsvp_enabled")
    val rsvpEnabled: Boolean? = null,
) {
    fun displayTitle(language: AppLanguage): String =
        localizedOrNull(titleGu, titleEn, language) ?: "—"

    fun displayVenue(language: AppLanguage): String? =
        localizedOrNull(venueGu, venueEn, language)

    fun categoryLabel(strings: AppStrings): String? =
        EventCategory.fromRpcValue(category)?.label(strings)

    val safeImageUrl: String?
        get() = imageUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val isCancelled: Boolean
        get() = status?.trim()?.equals("cancelled", ignoreCase = true) == true

    val isDraft: Boolean
        get() = status?.trim()?.equals("draft", ignoreCase = true) == true
}

@Serializable
data class EventDetail(
    @SerialName("id")
    val id: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("description_gu")
    val descriptionGu: String? = null,
    @SerialName("description_en")
    val descriptionEn: String? = null,
    @SerialName("category")
    val category: String? = null,
    @SerialName("start_at")
    val startAt: String? = null,
    @SerialName("end_at")
    val endAt: String? = null,
    @SerialName("venue_gu")
    val venueGu: String? = null,
    @SerialName("venue_en")
    val venueEn: String? = null,
    @SerialName("address_gu")
    val addressGu: String? = null,
    @SerialName("address_en")
    val addressEn: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("audience_scope")
    val audienceScope: String? = null,
    @SerialName("family_id")
    val familyId: String? = null,
    @SerialName("targets")
    val targets: List<EventTargetDto>? = null,
    @SerialName("status")
    val status: String? = null,
    @SerialName("rsvp_enabled")
    val rsvpEnabled: Boolean? = null,
) {
    fun displayTitle(language: AppLanguage): String =
        localizedOrNull(titleGu, titleEn, language) ?: "—"

    fun displayDescription(language: AppLanguage): String? =
        localizedOrNull(descriptionGu, descriptionEn, language)

    fun displayVenue(language: AppLanguage): String? =
        localizedOrNull(venueGu, venueEn, language)

    fun displayAddress(language: AppLanguage): String? =
        localizedOrNull(addressGu, addressEn, language)

    fun categoryLabel(strings: AppStrings): String? =
        EventCategory.fromRpcValue(category)?.label(strings)

    fun mapsSearchQuery(language: AppLanguage): String? {
        val venue = displayVenue(language)
        val address = displayAddress(language)
        return when {
            address != null && venue != null && !address.contains(venue, ignoreCase = true) ->
                "$venue, $address"
            address != null -> address
            venue != null -> venue
            else -> null
        }
    }

    fun shareText(
        language: AppLanguage,
        strings: AppStrings =
            if (language == AppLanguage.GUJARATI) {
                com.example.core.i18n.GujaratiStrings
            } else {
                com.example.core.i18n.EnglishStrings
            },
    ): String = buildString {
        append(displayTitle(language))
        categoryLabel(strings)?.let {
            append("\n")
            append(it)
        }
        formatEventDateTimeRange(startAt, endAt, language)?.let {
            append("\n")
            append(it)
        }
        displayVenue(language)?.let {
            append("\n")
            append(it)
        }
        append("\n")
        append(strings.shareFromAppFooter)
    }

    val safeImageUrl: String?
        get() = imageUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val isCancelled: Boolean
        get() = status?.trim()?.equals("cancelled", ignoreCase = true) == true

    val isDraft: Boolean
        get() = status?.trim()?.equals("draft", ignoreCase = true) == true

    fun isEnded(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val referenceIso = endAt?.trim()?.takeIf { it.isNotEmpty() }
            ?: startAt?.trim()?.takeIf { it.isNotEmpty() }
            ?: return false
        val refMillis = parseIsoTimestampMillis(referenceIso) ?: return false
        return refMillis < nowMillis
    }

    val canRsvp: Boolean
        get() = rsvpEnabled == true &&
            status?.trim()?.equals("published", ignoreCase = true) == true &&
            !isEnded()
}

const val MAX_RSVP_NOTE_LENGTH = 200

@Serializable
data class MyEventRsvp(
    @SerialName("response")
    val response: String? = null,
    @SerialName("guests")
    val guests: Int? = null,
    @SerialName("note")
    val note: String? = null,
)

@Serializable
data class EventRsvpCounts(
    @SerialName("going")
    val going: Int? = null,
    @SerialName("maybe")
    val maybe: Int? = null,
    @SerialName("declined")
    val declined: Int? = null,
    @SerialName("guests_going")
    val guestsGoing: Int? = null,
)

@Serializable
data class EventRsvpRespondent(
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("full_name")
    val fullName: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("name_gu")
    val nameGu: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("user_name")
    val userName: String? = null,
    @SerialName("person_name")
    val personName: String? = null,
    @SerialName("response")
    val response: String? = null,
    @SerialName("guests")
    val guests: Int? = null,
    @SerialName("note")
    val note: String? = null,
) {
    fun resolvedName(language: AppLanguage): String =
        localizedOrNull(nameGu, nameEn, language)
            ?: displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: fullName?.trim()?.takeIf { it.isNotEmpty() }
            ?: personName?.trim()?.takeIf { it.isNotEmpty() }
            ?: name?.trim()?.takeIf { it.isNotEmpty() }
            ?: userName?.trim()?.takeIf { it.isNotEmpty() }
            ?: "—"
}

@Serializable
data class EventRsvpSummary(
    @SerialName("counts")
    val counts: EventRsvpCounts? = null,
    @SerialName("responses")
    val responses: List<EventRsvpRespondent>? = null,
)

// --- Phase 11: Events Management Models ---

enum class EventAudienceScope(val rpcValue: String) {
    FAMILY("family"),
    SELECTED("selected"),
    COMMUNITY("community");

    fun label(strings: AppStrings): String = when (this) {
        FAMILY -> strings.eventAudienceFamily
        SELECTED -> strings.eventAudienceSelected
        COMMUNITY -> strings.eventAudienceCommunity
    }

    companion object {
        fun fromRpcValue(raw: String?): EventAudienceScope =
            entries.firstOrNull { it.rpcValue.equals(raw?.trim(), ignoreCase = true) } ?: FAMILY
    }
}

/**
 * Returns the event audience scopes selectable when creating an event for [role].
 * [EventAudienceScope.COMMUNITY] is restricted to Super Admin only; Sub Admin and Member
 * receive only [EventAudienceScope.FAMILY] and [EventAudienceScope.SELECTED].
 */
fun availableAudienceScopes(role: UserRole): List<EventAudienceScope> = if (role.isSuperAdmin) {
    listOf(EventAudienceScope.FAMILY, EventAudienceScope.SELECTED, EventAudienceScope.COMMUNITY)
} else {
    listOf(EventAudienceScope.FAMILY, EventAudienceScope.SELECTED)
}

@Serializable
data class EventTargetDto(
    @SerialName("target_type")
    val targetType: String? = null,
    @SerialName("target_id")
    val targetId: String? = null,
    @SerialName("label")
    val label: String? = null,
    @SerialName("label_gu")
    val labelGu: String? = null,
    @SerialName("label_en")
    val labelEn: String? = null,
)

data class EventTargetSelection(
    val targetType: String, // "person" or "family"
    val targetId: String,
    val displayLabel: String,
) {
    val uniqueKey: String get() = "$targetType:$targetId"
}

@Serializable
data class EventAudiencePreview(
    @SerialName("scope")
    val scope: String? = null,
    @SerialName("estimated_count")
    val estimatedCount: Int? = null,
    @SerialName("sample_labels")
    val sampleLabels: List<String>? = null,
)

@Serializable
data class SimilarEventItem(
    @SerialName("similar_event_id")
    val similarEventId: String? = null,
    @SerialName("title_gu")
    val titleGu: String? = null,
    @SerialName("start_at")
    val startAt: String? = null,
    @SerialName("similarity_note")
    val similarityNote: String? = null,
)

@Serializable
data class EventPermissions(
    @SerialName("can_manage")
    val canManage: Boolean? = null,
    @SerialName("is_owner")
    val isOwner: Boolean? = null,
)

@Serializable
data class EventRevisionItem(
    @SerialName("id")
    val id: String? = null,
    @SerialName("change_type")
    val changeType: String? = null,
    @SerialName("summary_gu")
    val summaryGu: String? = null,
    @SerialName("summary_en")
    val summaryEn: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
) {
    fun displaySummary(language: AppLanguage): String =
        localizedOrNull(summaryGu, summaryEn, language)
            ?: changeType?.takeIf { it.isNotBlank() }
            ?: "—"
}

@Serializable
data class EventCoOrganizerItem(
    @SerialName("profile_id")
    val profileId: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
    @SerialName("added_at")
    val addedAt: String? = null,
)

@Serializable
data class EventCoOrganizerCandidate(
    @SerialName("profile_id")
    val profileId: String? = null,
    @SerialName("id")
    val id: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("member_code")
    val memberCode: String? = null,
) {
    val resolvedProfileId: String
        get() = profileId?.takeIf { it.isNotBlank() } ?: id.orEmpty()
}

data class EventFormData(
    val titleGu: String = "",
    val titleEn: String = "",
    val descriptionGu: String = "",
    val descriptionEn: String = "",
    val category: EventCategory = EventCategory.OTHER,
    val startDate: String = "",
    val startHour: Int = 10,
    val startMinute: Int = 0,
    val endDate: String = "",
    val endHour: Int = 12,
    val endMinute: Int = 0,
    val venueGu: String = "",
    val venueEn: String = "",
    val addressGu: String = "",
    val addressEn: String = "",
    val imageUrl: String = "",
    val audienceScope: EventAudienceScope = EventAudienceScope.FAMILY,
    val familyId: String? = null,
    val familyLabel: String? = null,
    val targets: List<EventTargetSelection> = emptyList(),
    val rsvpEnabled: Boolean = true,
) {
    fun buildStartIso(): String? =
        startDate.trim().takeIf { it.isNotEmpty() }?.let { localDateTimeToIsoOffset(it, startHour, startMinute) }

    fun buildEndIso(): String? =
        endDate.trim().takeIf { it.isNotEmpty() }?.let { localDateTimeToIsoOffset(it, endHour, endMinute) }

    companion object {
        fun fromDetail(detail: EventDetail, language: AppLanguage): EventFormData {
            val startParts = isoTimestampToLocalParts(detail.startAt)
            val endParts = isoTimestampToLocalParts(detail.endAt)
            val mappedTargets = detail.targets.orEmpty().mapNotNull { dto ->
                val type = dto.targetType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                if (type != "family") return@mapNotNull null
                val id = dto.targetId?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val lbl = localizedOrNull(dto.labelGu, dto.labelEn, language)
                    ?: dto.label?.trim()?.takeIf { it.isNotEmpty() }
                    ?: id
                EventTargetSelection(targetType = "family", targetId = id, displayLabel = lbl)
            }
            val parsedCategory = EventCategory.fromRpcValue(detail.category)
                ?.takeUnless { it == EventCategory.ALL }
                ?: EventCategory.OTHER
            return EventFormData(
                titleGu = detail.titleGu.orEmpty(),
                titleEn = detail.titleEn.orEmpty(),
                descriptionGu = detail.descriptionGu.orEmpty(),
                descriptionEn = detail.descriptionEn.orEmpty(),
                category = parsedCategory,
                startDate = startParts?.isoDate.orEmpty(),
                startHour = startParts?.hour ?: 10,
                startMinute = startParts?.minute ?: 0,
                endDate = endParts?.isoDate.orEmpty(),
                endHour = endParts?.hour ?: 12,
                endMinute = endParts?.minute ?: 0,
                venueGu = detail.venueGu.orEmpty(),
                venueEn = detail.venueEn.orEmpty(),
                addressGu = detail.addressGu.orEmpty(),
                addressEn = detail.addressEn.orEmpty(),
                imageUrl = detail.imageUrl.orEmpty(),
                audienceScope = EventAudienceScope.fromRpcValue(detail.audienceScope),
                familyId = detail.familyId,
                familyLabel = detail.familyId,
                targets = mappedTargets,
                rsvpEnabled = detail.rsvpEnabled == true,
            )
        }
    }
}

/**
 * Keeps only family targets and enforces target_type = "family" with unique IDs.
 */
fun filterFamilyEventTargets(targets: List<EventTargetSelection>): List<EventTargetSelection> {
    val seen = LinkedHashMap<String, EventTargetSelection>()
    targets.forEach { target ->
        val cleanId = target.targetId.trim()
        if (cleanId.isNotEmpty() && target.targetType.trim().equals("family", ignoreCase = true)) {
            seen.putIfAbsent(
                cleanId,
                target.copy(targetType = "family", targetId = cleanId),
            )
        }
    }
    return seen.values.toList()
}

fun buildTargetsJsonArray(targets: List<EventTargetSelection>): JsonArray = buildJsonArray {
    filterFamilyEventTargets(targets).forEach { t ->
        add(
            buildJsonObject {
                put("target_type", "family")
                put("target_id", t.targetId)
            },
        )
    }
}

/**
 * Builds p_data for RPC "create_v3_event" with null for empty values and explicit publish boolean.
 */
fun buildCreateEventPayload(
    form: EventFormData,
    publish: Boolean,
): JsonObject = buildJsonObject {
    fun putStrOrNull(key: String, raw: String?) {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmed == null) put(key, JsonNull) else put(key, trimmed)
    }

    putStrOrNull("title_gu", form.titleGu)
    putStrOrNull("title_en", form.titleEn)
    putStrOrNull("description_gu", form.descriptionGu)
    putStrOrNull("description_en", form.descriptionEn)
    put("category", form.category.rpcValue ?: EventCategory.OTHER.rpcValue!!)
    putStrOrNull("start_at", form.buildStartIso())
    putStrOrNull("end_at", form.buildEndIso())
    putStrOrNull("venue_gu", form.venueGu)
    putStrOrNull("venue_en", form.venueEn)
    putStrOrNull("address_gu", form.addressGu)
    putStrOrNull("address_en", form.addressEn)
    putStrOrNull("image_url", form.imageUrl)
    put("audience_scope", form.audienceScope.rpcValue)
    if (form.audienceScope == EventAudienceScope.FAMILY && !form.familyId.isNullOrBlank()) {
        put("family_id", form.familyId.trim())
    } else {
        put("family_id", JsonNull)
    }
    if (form.audienceScope == EventAudienceScope.SELECTED && form.targets.isNotEmpty()) {
        put("targets", buildTargetsJsonArray(form.targets))
    } else {
        put("targets", JsonNull)
    }
    put("rsvp_enabled", form.rsvpEnabled)
    put("publish", publish)
}

/**
 * Builds p_data for RPC "update_v3_event" containing ONLY the allowed fields that changed.
 * Allowed fields: title_gu, title_en, description_gu, description_en, category, start_at, end_at,
 * venue_gu, venue_en, address_gu, address_en, image_url, rsvp_enabled, targets.
 */
fun buildUpdateEventDiffPayload(
    original: EventFormData,
    edited: EventFormData,
): JsonObject = buildJsonObject {
    fun putIfStrChanged(key: String, orig: String, curr: String) {
        val o = orig.trim()
        val c = curr.trim()
        if (o != c) {
            if (c.isEmpty()) put(key, JsonNull) else put(key, c)
        }
    }

    putIfStrChanged("title_gu", original.titleGu, edited.titleGu)
    putIfStrChanged("title_en", original.titleEn, edited.titleEn)
    putIfStrChanged("description_gu", original.descriptionGu, edited.descriptionGu)
    putIfStrChanged("description_en", original.descriptionEn, edited.descriptionEn)
    if (original.category != edited.category) {
        put("category", edited.category.rpcValue ?: EventCategory.OTHER.rpcValue!!)
    }
    val origStart = original.buildStartIso().orEmpty()
    val currStart = edited.buildStartIso().orEmpty()
    if (origStart != currStart) {
        if (currStart.isEmpty()) put("start_at", JsonNull) else put("start_at", currStart)
    }
    val origEnd = original.buildEndIso().orEmpty()
    val currEnd = edited.buildEndIso().orEmpty()
    if (origEnd != currEnd) {
        if (currEnd.isEmpty()) put("end_at", JsonNull) else put("end_at", currEnd)
    }
    putIfStrChanged("venue_gu", original.venueGu, edited.venueGu)
    putIfStrChanged("venue_en", original.venueEn, edited.venueEn)
    putIfStrChanged("address_gu", original.addressGu, edited.addressGu)
    putIfStrChanged("address_en", original.addressEn, edited.addressEn)
    putIfStrChanged("image_url", original.imageUrl, edited.imageUrl)
    if (original.rsvpEnabled != edited.rsvpEnabled) {
        put("rsvp_enabled", edited.rsvpEnabled)
    }
    if (original.audienceScope == EventAudienceScope.SELECTED) {
        val origKeys = original.targets.map { it.uniqueKey }.sorted()
        val currKeys = edited.targets.map { it.uniqueKey }.sorted()
        if (origKeys != currKeys) {
            put("targets", buildTargetsJsonArray(edited.targets))
        }
    }
}

fun parseCreatedEventId(element: JsonElement): String? {
    val unwrapped = if (element is JsonArray) element.firstOrNull() ?: return null else element
    return when (unwrapped) {
        is JsonPrimitive -> unwrapped.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        is JsonObject -> {
            (unwrapped["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: (unwrapped["event_id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        }
        else -> null
    }
}
