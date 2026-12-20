package com.example.feature.events

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.IMAGEKIT_EVENTS_FOLDER
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.DirectoryRepository
import com.example.feature.directory.Family
import com.example.feature.directory.SearchFamiliesParams
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EventFormValidationError {
    TITLE_GU_REQUIRED,
    START_REQUIRED,
    END_BEFORE_START,
    FAMILY_REQUIRED,
    TARGETS_REQUIRED,
    NO_CHANGES;

    fun message(strings: AppStrings): String = when (this) {
        TITLE_GU_REQUIRED -> strings.eventErrTitleGuRequired
        START_REQUIRED -> strings.eventErrStartRequired
        END_BEFORE_START -> strings.eventErrEndBeforeStart
        FAMILY_REQUIRED -> strings.eventErrFamilyRequired
        TARGETS_REQUIRED -> strings.eventErrTargetsRequired
        NO_CHANGES -> strings.eventErrNoChanges
    }
}

sealed interface EventFormMode {
    data object Create : EventFormMode
    data class Edit(val eventId: String, val originalDetail: EventDetail) : EventFormMode
}

data class EventFormUiState(
    val mode: EventFormMode = EventFormMode.Create,
    val form: EventFormData = EventFormData(),
    val originalForm: EventFormData? = null,
    val audiencePreview: EventAudiencePreview? = null,
    val isLoadingPreview: Boolean = false,
    val previewError: String? = null,
    val validationError: EventFormValidationError? = null,
    val submitError: String? = null,
    val isCheckingSimilar: Boolean = false,
    val isSubmitting: Boolean = false,
    val isUploadingImage: Boolean = false,
    val imageUploadError: String? = null,
    val similarEventsDialog: List<SimilarEventItem>? = null,
    val pendingPublishFlag: Boolean = false,
) {
    val isEditMode: Boolean get() = mode is EventFormMode.Edit
    val isBusy: Boolean get() = isCheckingSimilar || isSubmitting || isUploadingImage
}

class EventFormViewModel(
    private val eventsRepository: EventsRepository = EventsRepository(),
    private val directoryRepository: DirectoryRepository = DirectoryRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventFormUiState())
    val uiState: StateFlow<EventFormUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null
    private var previewSeq: Long = 0L
    private var currentUserRole: UserRole = UserRole.MEMBER

    fun syncUserRole(userRole: UserRole) {
        currentUserRole = userRole
        val state = _uiState.value
        if (!userRole.isSuperAdmin && state.form.audienceScope == EventAudienceScope.COMMUNITY) {
            previewJob?.cancel()
            if (!state.isEditMode) {
                _uiState.update {
                    it.copy(
                        form = it.form.copy(audienceScope = EventAudienceScope.FAMILY),
                        audiencePreview = null,
                        isLoadingPreview = false,
                        previewError = null,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        audiencePreview = null,
                        isLoadingPreview = false,
                        previewError = null,
                    )
                }
            }
        }
    }

    fun startCreate(userRole: UserRole = currentUserRole) {
        previewJob?.cancel()
        currentUserRole = userRole
        val initial = EventFormData()
        _uiState.value = EventFormUiState(
            mode = EventFormMode.Create,
            form = initial,
            originalForm = null,
        )
    }

    fun startEdit(
        eventId: String,
        detail: EventDetail,
        language: AppLanguage,
        userRole: UserRole = currentUserRole,
    ) {
        previewJob?.cancel()
        currentUserRole = userRole
        val mapped = EventFormData.fromDetail(detail, language)
        _uiState.value = EventFormUiState(
            mode = EventFormMode.Edit(eventId = eventId, originalDetail = detail),
            form = mapped,
            originalForm = mapped,
        )
        scheduleAudiencePreview(mapped)
    }

    fun updateForm(transform: (EventFormData) -> EventFormData) {
        val state = _uiState.value
        val prev = state.form
        val rawNext = transform(prev)
        val next = if (
            !state.isEditMode &&
            rawNext.audienceScope == EventAudienceScope.COMMUNITY &&
            !currentUserRole.isSuperAdmin
        ) {
            rawNext.copy(
                audienceScope = if (prev.audienceScope != EventAudienceScope.COMMUNITY) {
                    prev.audienceScope
                } else {
                    EventAudienceScope.FAMILY
                },
            )
        } else {
            rawNext
        }
        _uiState.update {
            it.copy(
                form = next,
                validationError = null,
                submitError = null,
            )
        }
        val audienceChanged = prev.audienceScope != next.audienceScope ||
            prev.familyId != next.familyId ||
            prev.targets != next.targets
        if (audienceChanged) {
            scheduleAudiencePreview(next)
        }
    }

    fun addTarget(selection: EventTargetSelection) {
        if (!selection.targetType.equals("family", ignoreCase = true)) return
        val cleanId = selection.targetId.trim()
        if (cleanId.isEmpty()) return
        val familyTarget = selection.copy(targetType = "family", targetId = cleanId)
        updateForm { current ->
            if (current.targets.any { it.uniqueKey == familyTarget.uniqueKey }) {
                current
            } else {
                current.copy(targets = current.targets + familyTarget)
            }
        }
    }

    fun toggleFamilyTarget(familyId: String, displayLabel: String) {
        val cleanId = familyId.trim()
        if (cleanId.isEmpty()) return
        val key = "family:$cleanId"
        updateForm { current ->
            if (current.targets.any { it.uniqueKey == key }) {
                current.copy(targets = current.targets.filterNot { it.uniqueKey == key })
            } else {
                current.copy(
                    targets = current.targets + EventTargetSelection(
                        targetType = "family",
                        targetId = cleanId,
                        displayLabel = displayLabel,
                    ),
                )
            }
        }
    }

    fun removeTarget(uniqueKey: String) {
        updateForm { current ->
            current.copy(targets = current.targets.filterNot { it.uniqueKey == uniqueKey })
        }
    }

    fun dismissSimilarDialog() {
        _uiState.update { it.copy(similarEventsDialog = null) }
    }

    fun uploadCoverImage(context: Context, uri: Uri, strings: AppStrings) {
        if (_uiState.value.isUploadingImage || _uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingImage = true,
                    imageUploadError = null,
                    validationError = null,
                    submitError = null,
                )
            }
            photoUploadService.uploadImageToFolder(
                context = context,
                uri = uri,
                folder = IMAGEKIT_EVENTS_FOLDER,
            ).fold(
                onSuccess = { uploadedUrl ->
                    _uiState.update { state ->
                        state.copy(
                            isUploadingImage = false,
                            imageUploadError = null,
                            form = state.form.copy(imageUrl = uploadedUrl),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isUploadingImage = false,
                            imageUploadError = formatPhotoUploadError(err, strings),
                        )
                    }
                },
            )
        }
    }

    fun removeCoverImage() {
        if (_uiState.value.isUploadingImage) return
        _uiState.update { state ->
            state.copy(
                imageUploadError = null,
                validationError = null,
                submitError = null,
                form = state.form.copy(imageUrl = ""),
            )
        }
    }

    suspend fun searchFamilies(
        query: String,
        subCaste: String? = null,
        village: String? = null,
        offset: Int = 0,
        limit: Int = FAMILY_PICKER_PAGE_SIZE,
    ): Result<List<Family>> =
        directoryRepository.searchFamilies(
            SearchFamiliesParams(
                query = query.trim().takeIf { it.isNotEmpty() },
                subCaste = subCaste?.trim()?.takeIf { it.isNotEmpty() },
                village = village?.trim()?.takeIf { it.isNotEmpty() },
                limit = limit,
                offset = offset,
            ),
        )

    suspend fun getSubCasteFilterOptions(language: AppLanguage): Result<List<String>> =
        directoryRepository.getFilterOptions(DirectoryRepository.FIELD_SUB_CASTE, language)

    suspend fun getVillageFilterOptions(language: AppLanguage): Result<List<String>> =
        directoryRepository.getFilterOptions(DirectoryRepository.FIELD_VILLAGE_CITY, language)

    private fun scheduleAudiencePreview(form: EventFormData) {
        previewJob?.cancel()
        val ready = when (form.audienceScope) {
            EventAudienceScope.COMMUNITY -> currentUserRole.isSuperAdmin
            EventAudienceScope.FAMILY -> !form.familyId.isNullOrBlank()
            EventAudienceScope.SELECTED -> form.targets.isNotEmpty()
        }
        if (!ready) {
            _uiState.update {
                it.copy(
                    audiencePreview = null,
                    isLoadingPreview = false,
                    previewError = null,
                )
            }
            return
        }

        val seq = ++previewSeq
        previewJob = viewModelScope.launch {
            delay(250L)
            _uiState.update { it.copy(isLoadingPreview = true, previewError = null) }
            val result = eventsRepository.previewAudience(
                scope = form.audienceScope,
                familyId = form.familyId,
                targets = form.targets,
            )
            if (seq != previewSeq) return@launch
            result.fold(
                onSuccess = { preview ->
                    _uiState.update {
                        it.copy(
                            audiencePreview = preview,
                            isLoadingPreview = false,
                            previewError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            audiencePreview = null,
                            isLoadingPreview = false,
                            previewError = formatCleanSupabaseError(err),
                        )
                    }
                },
            )
        }
    }

    /**
     * Validates form, runs `find_v3_similar_events` (ignoring errors), and either displays
     * the similar-events warning dialog or saves directly.
     */
    fun submit(publish: Boolean, onSuccess: (savedEventId: String) -> Unit) {
        val state = _uiState.value
        if (state.isBusy) return
        val form = state.form

        val validation = validate(state)
        if (validation != null) {
            _uiState.update { it.copy(validationError = validation, submitError = null) }
            return
        }

        val startIso = form.buildStartIso() ?: return
        val excludeId = (state.mode as? EventFormMode.Edit)?.eventId

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingSimilar = true,
                    validationError = null,
                    submitError = null,
                    pendingPublishFlag = publish,
                )
            }

            val similarResult = eventsRepository.findSimilarEvents(
                titleGu = form.titleGu,
                startAt = startIso,
                category = form.category,
                familyId = if (form.audienceScope == EventAudienceScope.FAMILY) form.familyId else null,
                excludeEventId = excludeId,
            )

            // Per spec: if find_v3_similar_events fails, ignore the error and continue.
            val similarItems = similarResult.getOrNull().orEmpty()
            if (similarItems.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        isCheckingSimilar = false,
                        similarEventsDialog = similarItems,
                        pendingPublishFlag = publish,
                    )
                }
            } else {
                _uiState.update { it.copy(isCheckingSimilar = false) }
                performSave(publish = publish, onSuccess = onSuccess)
            }
        }
    }

    fun confirmSaveAfterSimilarWarning(onSuccess: (savedEventId: String) -> Unit) {
        val publish = _uiState.value.pendingPublishFlag
        _uiState.update { it.copy(similarEventsDialog = null) }
        viewModelScope.launch {
            performSave(publish = publish, onSuccess = onSuccess)
        }
    }

    private suspend fun performSave(
        publish: Boolean,
        onSuccess: (savedEventId: String) -> Unit,
    ) {
        val state = _uiState.value
        _uiState.update { it.copy(isSubmitting = true, submitError = null) }

        when (val mode = state.mode) {
            EventFormMode.Create -> {
                val payload = buildCreateEventPayload(form = state.form, publish = publish)
                val result = eventsRepository.createEvent(payload)
                result.fold(
                    onSuccess = { newEventId ->
                        _uiState.update { it.copy(isSubmitting = false) }
                        onSuccess(newEventId)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                submitError = formatCleanSupabaseError(err),
                            )
                        }
                    },
                )
            }

            is EventFormMode.Edit -> {
                val original = state.originalForm ?: state.form
                val diff = buildUpdateEventDiffPayload(original = original, edited = state.form)
                if (diff.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            validationError = EventFormValidationError.NO_CHANGES,
                        )
                    }
                    return
                }
                val result = eventsRepository.updateEvent(eventId = mode.eventId, data = diff)
                result.fold(
                    onSuccess = {
                        _uiState.update { it.copy(isSubmitting = false) }
                        onSuccess(mode.eventId)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                submitError = formatCleanSupabaseError(err),
                            )
                        }
                    },
                )
            }
        }
    }

    private fun validate(state: EventFormUiState): EventFormValidationError? {
        val form = state.form
        if (form.titleGu.trim().isEmpty()) return EventFormValidationError.TITLE_GU_REQUIRED

        val startIso = form.buildStartIso() ?: return EventFormValidationError.START_REQUIRED
        val endIso = form.buildEndIso()
        if (endIso != null) {
            val startMs = parseIsoTimestampMillis(startIso)
            val endMs = parseIsoTimestampMillis(endIso)
            if (startMs != null && endMs != null && endMs <= startMs) {
                return EventFormValidationError.END_BEFORE_START
            }
        }

        if (!state.isEditMode) {
            when (form.audienceScope) {
                EventAudienceScope.FAMILY -> {
                    if (form.familyId.isNullOrBlank()) return EventFormValidationError.FAMILY_REQUIRED
                }
                EventAudienceScope.SELECTED -> {
                    if (form.targets.isEmpty()) return EventFormValidationError.TARGETS_REQUIRED
                }
                EventAudienceScope.COMMUNITY -> {
                    if (!currentUserRole.isSuperAdmin) return EventFormValidationError.FAMILY_REQUIRED
                }
            }
        } else {
            if (form.audienceScope == EventAudienceScope.SELECTED && form.targets.isEmpty()) {
                return EventFormValidationError.TARGETS_REQUIRED
            }
            val original = state.originalForm
            if (original != null && buildUpdateEventDiffPayload(original, form).isEmpty()) {
                return EventFormValidationError.NO_CHANGES
            }
        }
        return null
    }

    companion object {
        const val FAMILY_PICKER_PAGE_SIZE = 25
    }
}
