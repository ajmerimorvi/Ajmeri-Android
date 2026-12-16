package com.example.feature.admin

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.feature.directory.sanitizeIndianMobile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PersonDetailTab {
    DETAILS,
    MOBILES,
    PRIVACY,
    FAMILIES,
    ACCOUNT,
}

data class AdminPersonDetailUiState(
    val person: ManagedPerson = ManagedPerson(),
    val selectedTab: PersonDetailTab = PersonDetailTab.DETAILS,
    // Details tab
    val form: PersonFormData = PersonFormData(),
    val isSavingDetails: Boolean = false,
    val detailsValidationError: String? = null,
    val detailsError: String? = null,
    val detailsBanner: String? = null,
    val isPhotoBusy: Boolean = false,
    val photoBusyMessage: String? = null,
    val photoError: String? = null,
    // Mobiles tab
    val mobilesLoading: Boolean = false,
    val mobilesLoaded: Boolean = false,
    val mobiles: List<PersonMobileItem> = emptyList(),
    val mobilesError: String? = null,
    val mobilesActionBusy: Boolean = false,
    // Privacy tab
    val privacyLoading: Boolean = false,
    val privacyLoaded: Boolean = false,
    val privacyMap: Map<String, VisibilityOption> = emptyMap(),
    val privacyError: String? = null,
    val privacyUpdatingKeys: Set<String> = emptySet(),
    // Families tab
    val familiesLoading: Boolean = false,
    val familiesLoaded: Boolean = false,
    val familyLinks: List<PersonFamilyLinkItem> = emptyList(),
    val familiesError: String? = null,
    val familiesActionBusy: Boolean = false,
    // Account tab
    val accountsLoading: Boolean = false,
    val accountsLoaded: Boolean = false,
    val accountLinks: List<PersonAccountLinkItem> = emptyList(),
    val accountsError: String? = null,
    val accountsActionBusy: Boolean = false,
    // Delete person dialog (Super Admin only)
    val showDeleteDialog: Boolean = false,
    val deleteImpactLoading: Boolean = false,
    val deleteImpact: PersonDeleteImpact? = null,
    val deleteImpactError: String? = null,
    val deleteReason: String = "",
    val isDeletingPerson: Boolean = false,
    val deleteSubmitError: String? = null,
)

class AdminPersonDetailViewModel(
    val repository: AdminPersonRepository = AdminPersonRepository(),
    private val photoUploadService: PhotoUploadService = PhotoUploadService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminPersonDetailUiState())
    val uiState: StateFlow<AdminPersonDetailUiState> = _uiState.asStateFlow()

    private var initializedPersonId: String? = null

    fun initialize(person: ManagedPerson, initialBanner: String? = null) {
        if (initializedPersonId == person.id) return
        initializedPersonId = person.id
        _uiState.value = AdminPersonDetailUiState(
            person = person,
            form = PersonFormData.fromPerson(person),
            detailsBanner = initialBanner,
        )
    }

    fun selectTab(tab: PersonDetailTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            PersonDetailTab.DETAILS -> Unit
            PersonDetailTab.MOBILES -> if (!_uiState.value.mobilesLoaded && !_uiState.value.mobilesLoading) loadMobiles()
            PersonDetailTab.PRIVACY -> if (!_uiState.value.privacyLoaded && !_uiState.value.privacyLoading) loadPrivacy()
            PersonDetailTab.FAMILIES -> if (!_uiState.value.familiesLoaded && !_uiState.value.familiesLoading) loadFamilies()
            PersonDetailTab.ACCOUNT -> if (!_uiState.value.accountsLoaded && !_uiState.value.accountsLoading) loadAccountLinks()
        }
    }

    // ---- Tab 1: Details ----

    fun updateForm(transform: (PersonFormData) -> PersonFormData) {
        _uiState.update {
            it.copy(
                form = transform(it.form),
                detailsValidationError = null,
                detailsError = null,
                detailsBanner = null,
            )
        }
    }

    fun saveDetails(
        strings: AppStrings,
        onSaved: (ManagedPerson) -> Unit,
    ) {
        val state = _uiState.value
        if (state.isSavingDetails) return
        val form = state.form
        if (form.firstNameGu.trim().isEmpty() && form.firstNameEn.trim().isEmpty()) {
            _uiState.update { it.copy(detailsValidationError = strings.personErrNameRequired) }
            return
        }
        if (form.gender == null) {
            _uiState.update { it.copy(detailsValidationError = strings.personErrGenderRequired) }
            return
        }

        val personId = state.person.id
        val payload = buildUpdatePersonPayload(form)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingDetails = true,
                    detailsValidationError = null,
                    detailsError = null,
                    detailsBanner = null,
                )
            }
            repository.updatePerson(personId = personId, data = payload).fold(
                onSuccess = {
                    val updatedPerson = state.person.copy(
                        firstNameGu = form.firstNameGu.trim().ifEmpty { null },
                        firstNameEn = form.firstNameEn.trim().ifEmpty { null },
                        middleNameGu = form.middleNameGu.trim().ifEmpty { null },
                        middleNameEn = form.middleNameEn.trim().ifEmpty { null },
                        lastNameGu = form.lastNameGu.trim().ifEmpty { null },
                        lastNameEn = form.lastNameEn.trim().ifEmpty { null },
                        gender = form.gender.value,
                        dateOfBirth = form.dateOfBirth.trim().ifEmpty { null },
                        dateOfDeath = form.dateOfDeath.trim().ifEmpty { null },
                        isDeceased = form.isDeceased,
                        biographyGu = form.biographyGu.trim().ifEmpty { null },
                        biographyEn = form.biographyEn.trim().ifEmpty { null },
                        status = form.status.value,
                    )
                    _uiState.update {
                        it.copy(
                            person = updatedPerson,
                            isSavingDetails = false,
                            detailsBanner = strings.personUpdatedBanner,
                        )
                    }
                    onSaved(updatedPerson)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSavingDetails = false,
                            detailsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun uploadPersonPhoto(
        context: Context,
        imageUri: Uri,
        strings: AppStrings,
        onSaved: (ManagedPerson) -> Unit,
    ) {
        val state = _uiState.value
        if (state.isPhotoBusy || state.person.id.isBlank()) return
        val appContext = context.applicationContext
        val personId = state.person.id

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPhotoBusy = true,
                    photoBusyMessage = strings.photoUploadingLabel,
                    photoError = null,
                    detailsBanner = null,
                )
            }
            photoUploadService.uploadPersonPhoto(
                context = appContext,
                personId = personId,
                imageUri = imageUri,
            ).fold(
                onSuccess = { uploadedUrl ->
                    val updatedPerson = _uiState.value.person.copy(photoUrl = uploadedUrl)
                    _uiState.update {
                        it.copy(
                            person = updatedPerson,
                            isPhotoBusy = false,
                            photoBusyMessage = null,
                            photoError = null,
                            detailsBanner = strings.photoUpdatedBanner,
                        )
                    }
                    onSaved(updatedPerson)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isPhotoBusy = false,
                            photoBusyMessage = null,
                            photoError = formatPhotoUploadError(error, strings),
                        )
                    }
                },
            )
        }
    }

    fun removePersonPhoto(
        strings: AppStrings,
        onSaved: (ManagedPerson) -> Unit,
    ) {
        val state = _uiState.value
        if (state.isPhotoBusy || state.person.id.isBlank()) return
        val personId = state.person.id

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPhotoBusy = true,
                    photoBusyMessage = strings.photoRemovingLabel,
                    photoError = null,
                    detailsBanner = null,
                )
            }
            photoUploadService.removePersonPhoto(personId = personId).fold(
                onSuccess = {
                    val updatedPerson = _uiState.value.person.copy(photoUrl = null)
                    _uiState.update {
                        it.copy(
                            person = updatedPerson,
                            isPhotoBusy = false,
                            photoBusyMessage = null,
                            photoError = null,
                            detailsBanner = strings.photoRemovedBanner,
                        )
                    }
                    onSaved(updatedPerson)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isPhotoBusy = false,
                            photoBusyMessage = null,
                            photoError = formatPhotoUploadError(error, strings),
                        )
                    }
                },
            )
        }
    }

    // ---- Delete Person (Super Admin only) ----

    fun openDeleteDialog() {
        val personId = _uiState.value.person.id
        if (personId.isBlank()) return
        _uiState.update {
            it.copy(
                showDeleteDialog = true,
                deleteImpactLoading = true,
                deleteImpact = null,
                deleteImpactError = null,
                deleteReason = "",
                isDeletingPerson = false,
                deleteSubmitError = null,
            )
        }
        loadDeleteImpact(personId)
    }

    fun retryDeleteImpact() {
        val personId = _uiState.value.person.id
        if (personId.isBlank() || _uiState.value.deleteImpactLoading) return
        _uiState.update {
            it.copy(
                deleteImpactLoading = true,
                deleteImpactError = null,
                deleteSubmitError = null,
            )
        }
        loadDeleteImpact(personId)
    }

    private fun loadDeleteImpact(personId: String) {
        viewModelScope.launch {
            repository.getPersonDeleteImpact(personId).fold(
                onSuccess = { impact ->
                    _uiState.update {
                        it.copy(
                            deleteImpactLoading = false,
                            deleteImpact = impact,
                            deleteImpactError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            deleteImpactLoading = false,
                            deleteImpact = null,
                            deleteImpactError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun dismissDeleteDialog() {
        if (_uiState.value.isDeletingPerson) return
        _uiState.update {
            it.copy(
                showDeleteDialog = false,
                deleteImpactError = null,
                deleteSubmitError = null,
            )
        }
    }

    fun onDeleteReasonChanged(reason: String) {
        _uiState.update {
            it.copy(
                deleteReason = reason.take(300),
                deleteSubmitError = null,
            )
        }
    }

    fun confirmDeletePerson(onDeleted: () -> Unit) {
        val state = _uiState.value
        if (state.isDeletingPerson || state.deleteImpactLoading) return
        if (!canConfirmPersonDelete(state.deleteImpact, state.deleteReason)) return
        val personId = state.person.id
        if (personId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingPerson = true, deleteSubmitError = null) }
            repository.deletePerson(
                personId = personId,
                reason = state.deleteReason.trim(),
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isDeletingPerson = false,
                            showDeleteDialog = false,
                            deleteSubmitError = null,
                        )
                    }
                    onDeleted()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isDeletingPerson = false,
                            deleteSubmitError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 2: Mobiles ----

    fun loadMobiles() {
        val personId = _uiState.value.person.id
        if (personId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(mobilesLoading = true, mobilesError = null) }
            repository.listPersonMobiles(personId).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            mobilesLoading = false,
                            mobilesLoaded = true,
                            mobiles = list,
                            mobilesError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            mobilesLoading = false,
                            mobilesLoaded = true,
                            mobilesError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveMobile(
        editingMobileId: String?,
        rawNumber: String,
        label: String,
        visibility: VisibilityOption,
        strings: AppStrings,
        onResult: (validationError: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.mobilesActionBusy) return
        val sanitized = sanitizeIndianMobile(rawNumber)
        if (sanitized == null) {
            onResult(strings.personMobilesInvalidError, false)
            return
        }
        val personId = _uiState.value.person.id
        val action = if (editingMobileId.isNullOrBlank()) "add" else "update"

        viewModelScope.launch {
            _uiState.update { it.copy(mobilesActionBusy = true, mobilesError = null) }
            repository.managePersonMobile(
                action = action,
                personId = personId,
                mobileId = editingMobileId,
                number = sanitized,
                label = label,
                visibility = visibility.value,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(mobilesActionBusy = false) }
                    onResult(null, true)
                    loadMobiles()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            mobilesActionBusy = false,
                            mobilesError = formatCleanSupabaseError(error),
                        )
                    }
                    onResult(null, false)
                },
            )
        }
    }

    fun deleteMobile(item: PersonMobileItem) {
        if (_uiState.value.mobilesActionBusy) return
        val personId = _uiState.value.person.id
        viewModelScope.launch {
            _uiState.update { it.copy(mobilesActionBusy = true, mobilesError = null) }
            repository.managePersonMobile(
                action = "delete",
                personId = personId,
                mobileId = item.id,
                number = item.mobileNumber,
                label = item.label,
                visibility = item.visibility ?: VisibilityOption.MEMBERS.value,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(mobilesActionBusy = false) }
                    loadMobiles()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            mobilesActionBusy = false,
                            mobilesError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 3: Privacy (optimistic update + revert on failure) ----

    fun loadPrivacy() {
        val personId = _uiState.value.person.id
        if (personId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(privacyLoading = true, privacyError = null) }
            repository.listPersonFieldVisibility(personId).fold(
                onSuccess = { rows ->
                    val map = buildMap {
                        PersonPrivacyField.entries.forEach { put(it.fieldKey, VisibilityOption.MEMBERS) }
                        rows.forEach { row ->
                            val key = row.fieldKey?.trim()?.lowercase()
                            if (!key.isNullOrEmpty()) {
                                put(key, VisibilityOption.fromRaw(row.visibility))
                            }
                        }
                    }
                    _uiState.update {
                        it.copy(
                            privacyLoading = false,
                            privacyLoaded = true,
                            privacyMap = map,
                            privacyError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            privacyLoading = false,
                            privacyLoaded = true,
                            privacyError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun setFieldVisibility(fieldKey: String, newVisibility: VisibilityOption) {
        val currentState = _uiState.value
        val previous = currentState.privacyMap[fieldKey] ?: VisibilityOption.MEMBERS
        if (previous == newVisibility || fieldKey in currentState.privacyUpdatingKeys) return

        val personId = currentState.person.id
        // Optimistic update immediately
        _uiState.update {
            it.copy(
                privacyMap = it.privacyMap + (fieldKey to newVisibility),
                privacyUpdatingKeys = it.privacyUpdatingKeys + fieldKey,
                privacyError = null,
            )
        }

        viewModelScope.launch {
            repository.setPersonFieldVisibility(
                personId = personId,
                fieldKey = fieldKey,
                visibility = newVisibility.value,
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(privacyUpdatingKeys = it.privacyUpdatingKeys - fieldKey)
                    }
                },
                onFailure = { error ->
                    // Revert immediately on failure
                    _uiState.update {
                        it.copy(
                            privacyMap = it.privacyMap + (fieldKey to previous),
                            privacyUpdatingKeys = it.privacyUpdatingKeys - fieldKey,
                            privacyError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 4: Families ----

    fun loadFamilies() {
        val personId = _uiState.value.person.id
        if (personId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(familiesLoading = true, familiesError = null) }
            repository.listPersonFamilyLinks(personId).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            familiesLoading = false,
                            familiesLoaded = true,
                            familyLinks = list,
                            familiesError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            familiesLoading = false,
                            familiesLoaded = true,
                            familiesError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun addFamilyLink(familyRecordId: String) {
        if (_uiState.value.familiesActionBusy) return
        val personId = _uiState.value.person.id
        viewModelScope.launch {
            _uiState.update { it.copy(familiesActionBusy = true, familiesError = null) }
            repository.createPersonFamilyLink(
                personId = personId,
                familyRecordId = familyRecordId,
                isPrimary = false,
                linkType = "household",
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(familiesActionBusy = false) }
                    loadFamilies()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            familiesActionBusy = false,
                            familiesError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun manageFamilyLink(action: String, linkId: String) {
        if (_uiState.value.familiesActionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(familiesActionBusy = true, familiesError = null) }
            repository.managePersonFamilyLink(action = action, linkId = linkId).fold(
                onSuccess = {
                    _uiState.update { it.copy(familiesActionBusy = false) }
                    loadFamilies()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            familiesActionBusy = false,
                            familiesError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 5: Account ----

    fun loadAccountLinks() {
        val personId = _uiState.value.person.id
        if (personId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(accountsLoading = true, accountsError = null) }
            repository.listPersonAccountLinks(personId).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            accountsLoading = false,
                            accountsLoaded = true,
                            accountLinks = list,
                            accountsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            accountsLoading = false,
                            accountsLoaded = true,
                            accountsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun manageAccountLink(
        action: String,
        profileId: String? = null,
        linkId: String? = null,
        note: String? = null,
    ) {
        if (_uiState.value.accountsActionBusy) return
        val personId = _uiState.value.person.id
        viewModelScope.launch {
            _uiState.update { it.copy(accountsActionBusy = true, accountsError = null) }
            repository.managePersonAccountLink(
                action = action,
                personId = personId,
                profileId = profileId,
                linkId = linkId,
                note = note,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(accountsActionBusy = false) }
                    loadAccountLinks()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            accountsActionBusy = false,
                            accountsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }
}
