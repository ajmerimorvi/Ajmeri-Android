package com.example.feature.events

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventsUiState(
    val selectedFilter: EventFeedFilter = EventFeedFilter.MY_FAMILY,
    val selectedCategory: EventCategory = EventCategory.ALL,
    val query: String = "",
    // Feed state (my_family, community, invited)
    val events: List<EventListItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val scrollResetToken: Int = 0,
    // Calendar state
    val displayedMonth: CalendarYearMonth = CalendarYearMonth.current(),
    val selectedDay: CalendarDayKey = CalendarDayKey.today(),
    val calendarEvents: List<EventListItem> = emptyList(),
    val isLoadingCalendar: Boolean = false,
    val calendarErrorMessage: String? = null,
)

enum class RsvpFeedbackType {
    SAVED,
    CLEARED,
}

data class EventRsvpUiState(
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val hasSavedRsvp: Boolean = false,
    val selectedResponse: RsvpResponseOption? = null,
    val guests: Int = 0,
    val note: String = "",
    val isSaving: Boolean = false,
    val isClearing: Boolean = false,
    val actionError: String? = null,
    val feedback: RsvpFeedbackType? = null,
    val summary: EventRsvpSummary? = null,
    val summaryError: String? = null,
)

sealed interface EventDetailUiState {
    data object Closed : EventDetailUiState
    data class Loading(val eventId: String) : EventDetailUiState
    data class NotFound(val eventId: String) : EventDetailUiState
    data class Error(val eventId: String, val message: String) : EventDetailUiState
    data class Loaded(
        val eventId: String,
        val detail: EventDetail,
        val rsvp: EventRsvpUiState = EventRsvpUiState(),
        val permissions: EventPermissions = EventPermissions(),
        val isManageActionBusy: Boolean = false,
        val manageActionError: String? = null,
    ) : EventDetailUiState
}

class EventsViewModel(
    val repository: EventsRepository = EventsRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    private val _detailState = MutableStateFlow<EventDetailUiState>(EventDetailUiState.Closed)
    val detailState: StateFlow<EventDetailUiState> = _detailState.asStateFlow()

    val feedListState: LazyListState = LazyListState()

    private var searchDebounceJob: Job? = null
    private var feedLoadJob: Job? = null
    private var feedLoadMoreJob: Job? = null
    private var feedRequestSeq: Long = 0L
    private var calendarRequestSeq: Long = 0L
    private var detailRequestSeq: Long = 0L
    private var currentFeedOffset: Int = 0
    private var hasLoadedFeedOnce: Boolean = false

    init {
        loadFirstFeedPage(resetScroll = false)
    }

    fun onFilterSelected(filter: EventFeedFilter) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        if (filter == EventFeedFilter.CALENDAR) {
            loadCalendarMonth()
        } else {
            loadFirstFeedPage()
        }
    }

    fun onCategorySelected(category: EventCategory) {
        if (_uiState.value.selectedCategory == category) return
        _uiState.update { it.copy(selectedCategory = category) }
        reloadActiveView()
    }

    fun onQueryChanged(newQuery: String) {
        if (_uiState.value.query == newQuery) return
        _uiState.update { it.copy(query = newQuery) }
        feedLoadMoreJob?.cancel()
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            reloadActiveView()
        }
    }

    fun onSearchSubmit() {
        searchDebounceJob?.cancel()
        reloadActiveView()
    }

    fun onClearSearch() {
        if (_uiState.value.query.isEmpty()) return
        searchDebounceJob?.cancel()
        _uiState.update { it.copy(query = "") }
        reloadActiveView()
    }

    fun onClearSearchAndCategory() {
        searchDebounceJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                selectedCategory = EventCategory.ALL,
            )
        }
        reloadActiveView()
    }

    fun onPreviousMonth() {
        val nextMonth = _uiState.value.displayedMonth.previousMonth()
        val today = CalendarDayKey.today()
        val defaultDay = if (today.year == nextMonth.year && today.month == nextMonth.month) {
            today
        } else {
            CalendarDayKey(nextMonth.year, nextMonth.month, 1)
        }
        _uiState.update {
            it.copy(
                displayedMonth = nextMonth,
                selectedDay = defaultDay,
            )
        }
        loadCalendarMonth()
    }

    fun onNextMonth() {
        val nextMonth = _uiState.value.displayedMonth.nextMonth()
        val today = CalendarDayKey.today()
        val defaultDay = if (today.year == nextMonth.year && today.month == nextMonth.month) {
            today
        } else {
            CalendarDayKey(nextMonth.year, nextMonth.month, 1)
        }
        _uiState.update {
            it.copy(
                displayedMonth = nextMonth,
                selectedDay = defaultDay,
            )
        }
        loadCalendarMonth()
    }

    fun onSelectCalendarDay(day: CalendarDayKey) {
        _uiState.update { it.copy(selectedDay = day) }
    }

    fun retryFeed() {
        if (_uiState.value.events.isEmpty()) {
            loadFirstFeedPage()
        } else {
            loadMoreFeed()
        }
    }

    fun retryCalendar() {
        loadCalendarMonth()
    }

    fun refreshFeed() {
        reloadActiveView()
    }

    private fun reloadActiveView() {
        if (_uiState.value.selectedFilter == EventFeedFilter.CALENDAR) {
            loadCalendarMonth()
        } else {
            loadFirstFeedPage()
        }
    }

    private fun loadFirstFeedPage(resetScroll: Boolean = hasLoadedFeedOnce) {
        val snapshot = _uiState.value
        val filter = snapshot.selectedFilter
        if (filter == EventFeedFilter.CALENDAR) return

        feedLoadJob?.cancel()
        feedLoadMoreJob?.cancel()
        val requestSeq = ++feedRequestSeq
        currentFeedOffset = 0
        hasLoadedFeedOnce = true

        feedLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    scrollResetToken = if (resetScroll) it.scrollResetToken + 1 else it.scrollResetToken,
                )
            }

            val result = repository.listEvents(
                filter = filter,
                category = snapshot.selectedCategory,
                fromIso = null,
                toIso = null,
                query = snapshot.query,
                limit = EventsRepository.FEED_PAGE_SIZE,
                offset = 0,
            )

            if (requestSeq != feedRequestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    currentFeedOffset = page.size
                    _uiState.update {
                        it.copy(
                            events = page,
                            isLoadingInitial = false,
                            hasMore = page.size >= EventsRepository.FEED_PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            events = emptyList(),
                            isLoadingInitial = false,
                            hasMore = false,
                            errorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreFeed() {
        val snapshot = _uiState.value
        if (snapshot.selectedFilter == EventFeedFilter.CALENDAR) return
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return

        val requestSeq = feedRequestSeq
        val offset = currentFeedOffset

        feedLoadMoreJob?.cancel()
        feedLoadMoreJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMore = true,
                    errorMessage = null,
                )
            }

            val result = repository.listEvents(
                filter = snapshot.selectedFilter,
                category = snapshot.selectedCategory,
                fromIso = null,
                toIso = null,
                query = snapshot.query,
                limit = EventsRepository.FEED_PAGE_SIZE,
                offset = offset,
            )

            if (requestSeq != feedRequestSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.events.mapNotNull { it.id?.takeIf(String::isNotBlank) }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.id?.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.events + uniqueNew
                    currentFeedOffset = offset + page.size
                    _uiState.update {
                        it.copy(
                            events = combined,
                            isLoadingMore = false,
                            hasMore = page.size >= EventsRepository.FEED_PAGE_SIZE,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    private fun loadCalendarMonth() {
        val snapshot = _uiState.value
        val month = snapshot.displayedMonth
        val requestSeq = ++calendarRequestSeq

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingCalendar = true,
                    calendarErrorMessage = null,
                )
            }

            val result = repository.listEvents(
                filter = EventFeedFilter.CALENDAR,
                category = snapshot.selectedCategory,
                fromIso = month.firstDayIso(),
                toIso = month.lastDayIso(),
                query = snapshot.query,
                limit = EventsRepository.CALENDAR_MONTH_LIMIT,
                offset = 0,
            )

            if (requestSeq != calendarRequestSeq) return@launch

            result.fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            calendarEvents = items,
                            isLoadingCalendar = false,
                            calendarErrorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            calendarEvents = emptyList(),
                            isLoadingCalendar = false,
                            calendarErrorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    // --- Event Detail & RSVP ---

    fun openEventDetail(eventId: String) {
        val trimmedId = eventId.trim()
        if (trimmedId.isEmpty()) return
        loadEventDetail(trimmedId)
    }

    fun retryEventDetail() {
        val currentId = when (val state = _detailState.value) {
            is EventDetailUiState.Error -> state.eventId
            is EventDetailUiState.NotFound -> state.eventId
            is EventDetailUiState.Loaded -> state.eventId
            is EventDetailUiState.Loading -> state.eventId
            EventDetailUiState.Closed -> null
        } ?: return
        loadEventDetail(currentId)
    }

    fun closeEventDetail() {
        detailRequestSeq++
        _detailState.value = EventDetailUiState.Closed
    }

    private fun loadEventDetail(eventId: String) {
        val requestSeq = ++detailRequestSeq
        viewModelScope.launch {
            _detailState.value = EventDetailUiState.Loading(eventId)

            val detailDeferred = async { repository.getEventDetail(eventId) }
            val permsDeferred = async { repository.getEventPermissions(eventId) }

            val detailResult = detailDeferred.await()
            val permsResult = permsDeferred.await()
            if (requestSeq != detailRequestSeq) return@launch

            detailResult.fold(
                onSuccess = { detail ->
                    if (detail == null) {
                        _detailState.value = EventDetailUiState.NotFound(eventId)
                        return@launch
                    }

                    // Mark as read in background (ignore any error)
                    launch { repository.markEventRead(eventId) }

                    val initialRsvp = if (detail.canRsvp) {
                        EventRsvpUiState(isLoading = true)
                    } else {
                        EventRsvpUiState(isLoading = false)
                    }

                    val permissions = permsResult.getOrNull() ?: EventPermissions()

                    _detailState.value = EventDetailUiState.Loaded(
                        eventId = eventId,
                        detail = detail,
                        rsvp = initialRsvp,
                        permissions = permissions,
                    )

                    if (detail.canRsvp) {
                        loadRsvpState(eventId = eventId, requestSeq = requestSeq)
                    }
                },
                onFailure = { error ->
                    _detailState.value = EventDetailUiState.Error(
                        eventId = eventId,
                        message = error.toDisplayMessage(),
                    )
                },
            )
        }
    }

    fun publishCurrentEvent(onCompleted: () -> Unit = {}) {
        val loaded = _detailState.value as? EventDetailUiState.Loaded ?: return
        if (loaded.isManageActionBusy) return
        val eventId = loaded.eventId
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            _detailState.update { state ->
                if (state is EventDetailUiState.Loaded && state.eventId == eventId) {
                    state.copy(isManageActionBusy = true, manageActionError = null)
                } else state
            }

            val result = repository.publishEvent(eventId)
            if (requestSeq != detailRequestSeq) return@launch

            result.fold(
                onSuccess = {
                    onCompleted()
                    reloadActiveView()
                    loadEventDetail(eventId)
                },
                onFailure = { err ->
                    _detailState.update { state ->
                        if (state is EventDetailUiState.Loaded && state.eventId == eventId) {
                            state.copy(
                                isManageActionBusy = false,
                                manageActionError = err.toDisplayMessage(),
                            )
                        } else state
                    }
                },
            )
        }
    }

    fun cancelCurrentEvent(reason: String?, onCompleted: () -> Unit = {}) {
        val loaded = _detailState.value as? EventDetailUiState.Loaded ?: return
        if (loaded.isManageActionBusy) return
        val eventId = loaded.eventId
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            _detailState.update { state ->
                if (state is EventDetailUiState.Loaded && state.eventId == eventId) {
                    state.copy(isManageActionBusy = true, manageActionError = null)
                } else state
            }

            val result = repository.cancelEvent(eventId = eventId, reason = reason)
            if (requestSeq != detailRequestSeq) return@launch

            result.fold(
                onSuccess = {
                    onCompleted()
                    reloadActiveView()
                    loadEventDetail(eventId)
                },
                onFailure = { err ->
                    _detailState.update { state ->
                        if (state is EventDetailUiState.Loaded && state.eventId == eventId) {
                            state.copy(
                                isManageActionBusy = false,
                                manageActionError = err.toDisplayMessage(),
                            )
                        } else state
                    }
                },
            )
        }
    }

    private suspend fun loadRsvpState(eventId: String, requestSeq: Long) {
        viewModelScope.launch {
            val myRsvpDeferred = async { repository.getMyRsvp(eventId) }
            val summaryDeferred = async { repository.getEventRsvpSummary(eventId) }

            val myRsvpResult = myRsvpDeferred.await()
            val summaryResult = summaryDeferred.await()

            if (requestSeq != detailRequestSeq) return@launch

            updateLoadedRsvp { current ->
                val myRsvp = myRsvpResult.getOrNull()
                val parsedResponse = RsvpResponseOption.fromRpcValue(myRsvp?.response)
                current.copy(
                    isLoading = false,
                    loadError = myRsvpResult.exceptionOrNull()?.toDisplayMessage(),
                    hasSavedRsvp = parsedResponse != null,
                    selectedResponse = parsedResponse,
                    guests = (myRsvp?.guests ?: 0).coerceIn(0, MAX_GUESTS),
                    note = myRsvp?.note.orEmpty(),
                    summary = summaryResult.getOrNull(),
                    summaryError = summaryResult.exceptionOrNull()?.toDisplayMessage(),
                )
            }
        }
    }

    fun onRsvpResponseSelected(option: RsvpResponseOption) {
        updateLoadedRsvp {
            it.copy(
                selectedResponse = option,
                actionError = null,
                feedback = null,
            )
        }
    }

    fun onRsvpGuestsDelta(delta: Int) {
        updateLoadedRsvp {
            it.copy(
                guests = (it.guests + delta).coerceIn(0, MAX_GUESTS),
                actionError = null,
                feedback = null,
            )
        }
    }

    fun onRsvpNoteChanged(note: String) {
        val clamped = note.take(MAX_RSVP_NOTE_LENGTH)
        updateLoadedRsvp {
            it.copy(
                note = clamped,
                actionError = null,
                feedback = null,
            )
        }
    }

    fun saveRsvp() {
        val loaded = _detailState.value as? EventDetailUiState.Loaded ?: return
        val response = loaded.rsvp.selectedResponse ?: return
        if (loaded.rsvp.isSaving || loaded.rsvp.isClearing) return

        val eventId = loaded.eventId
        val guests = loaded.rsvp.guests.coerceIn(0, MAX_GUESTS)
        val note = loaded.rsvp.note
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            updateLoadedRsvp {
                it.copy(
                    isSaving = true,
                    actionError = null,
                    feedback = null,
                )
            }

            val saveResult = repository.setEventRsvp(
                eventId = eventId,
                response = response,
                guests = guests,
                note = note,
            )
            if (requestSeq != detailRequestSeq) return@launch

            saveResult.fold(
                onSuccess = {
                    val summaryResult = repository.getEventRsvpSummary(eventId)
                    if (requestSeq != detailRequestSeq) return@launch
                    updateLoadedRsvp {
                        it.copy(
                            isSaving = false,
                            hasSavedRsvp = true,
                            actionError = null,
                            feedback = RsvpFeedbackType.SAVED,
                            summary = summaryResult.getOrNull() ?: it.summary,
                            summaryError = summaryResult.exceptionOrNull()?.toDisplayMessage(),
                        )
                    }
                },
                onFailure = { error ->
                    updateLoadedRsvp {
                        it.copy(
                            isSaving = false,
                            actionError = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun clearRsvp() {
        val loaded = _detailState.value as? EventDetailUiState.Loaded ?: return
        if (loaded.rsvp.isSaving || loaded.rsvp.isClearing) return

        val eventId = loaded.eventId
        val requestSeq = detailRequestSeq

        viewModelScope.launch {
            updateLoadedRsvp {
                it.copy(
                    isClearing = true,
                    actionError = null,
                    feedback = null,
                )
            }

            val clearResult = repository.clearEventRsvp(eventId)
            if (requestSeq != detailRequestSeq) return@launch

            clearResult.fold(
                onSuccess = {
                    val summaryResult = repository.getEventRsvpSummary(eventId)
                    if (requestSeq != detailRequestSeq) return@launch
                    updateLoadedRsvp {
                        it.copy(
                            isClearing = false,
                            hasSavedRsvp = false,
                            selectedResponse = null,
                            guests = 0,
                            note = "",
                            actionError = null,
                            feedback = RsvpFeedbackType.CLEARED,
                            summary = summaryResult.getOrNull() ?: it.summary,
                            summaryError = summaryResult.exceptionOrNull()?.toDisplayMessage(),
                        )
                    }
                },
                onFailure = { error ->
                    updateLoadedRsvp {
                        it.copy(
                            isClearing = false,
                            actionError = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    private fun updateLoadedRsvp(transform: (EventRsvpUiState) -> EventRsvpUiState) {
        _detailState.update { current ->
            if (current is EventDetailUiState.Loaded) {
                current.copy(rsvp = transform(current.rsvp))
            } else {
                current
            }
        }
    }

    private fun Throwable.toDisplayMessage(): String =
        formatCleanSupabaseError(this)

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 400L
        const val MAX_GUESTS = 10
    }
}
