package com.example.feature.events

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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

    fun shareText(language: AppLanguage): String = buildString {
        append(displayTitle(language))
        formatEventDateTimeRange(startAt, endAt, language)?.let {
            append("\n")
            append(it)
        }
        displayVenue(language)?.let {
            append("\n")
            append(it)
        }
    }

    val safeImageUrl: String?
        get() = imageUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val isCancelled: Boolean
        get() = status?.trim()?.equals("cancelled", ignoreCase = true) == true

    val canRsvp: Boolean
        get() = rsvpEnabled == true && status?.trim()?.equals("published", ignoreCase = true) == true
}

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
