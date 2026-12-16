package com.example.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminPersonListUiState(
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val items: List<ManagedPerson> = emptyList(),
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class AdminPersonListViewModel(
    val repository: AdminPersonRepository = AdminPersonRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminPersonListUiState())
    val uiState: StateFlow<AdminPersonListUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadPersons()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadPersons()
        }
    }

    fun loadPersons() {
        val seq = ++requestSeq
        val query = _uiState.value.searchQuery
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.listPersons(search = query)
            if (seq != requestSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = list,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatCleanSupabaseError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun updateCachedPerson(updated: ManagedPerson) {
        _uiState.update { state ->
            val exists = state.items.any { it.id == updated.id }
            val next = if (exists) {
                state.items.map { if (it.id == updated.id) updated else it }
            } else {
                listOf(updated) + state.items
            }
            state.copy(items = next)
        }
    }

    fun removeCachedPerson(personId: String) {
        _uiState.update { state ->
            state.copy(items = state.items.filterNot { it.id == personId })
        }
    }
}

data class AdminAddPersonUiState(
    val form: PersonFormData = PersonFormData(),
    val assignedFamily: FamilyPickerItem? = null,
    val isSubmitting: Boolean = false,
    val validationError: String? = null,
    val submitError: String? = null,
)

class AdminAddPersonViewModel(
    val repository: AdminPersonRepository = AdminPersonRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminAddPersonUiState())
    val uiState: StateFlow<AdminAddPersonUiState> = _uiState.asStateFlow()

    fun updateForm(transform: (PersonFormData) -> PersonFormData) {
        _uiState.update {
            it.copy(
                form = transform(it.form),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun onFamilySelected(family: FamilyPickerItem) {
        _uiState.update {
            it.copy(
                assignedFamily = family,
                validationError = null,
                submitError = null,
            )
        }
    }

    fun submit(
        strings: AppStrings,
        onCreated: (ManagedPerson) -> Unit,
    ) {
        val state = _uiState.value
        if (state.isSubmitting) return

        val form = state.form
        if (form.firstNameGu.trim().isEmpty() && form.firstNameEn.trim().isEmpty()) {
            _uiState.update { it.copy(validationError = strings.personErrNameRequired) }
            return
        }
        if (form.gender == null) {
            _uiState.update { it.copy(validationError = strings.personErrGenderRequired) }
            return
        }
        val family = state.assignedFamily
        if (family == null || family.id.isBlank()) {
            _uiState.update { it.copy(validationError = strings.personErrFamilyRequired) }
            return
        }

        val payload = buildCreatePersonPayload(form)
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationError = null, submitError = null) }
            val createResult = repository.createPerson(payload)
            val newPersonId = createResult.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = formatCleanSupabaseError(error),
                    )
                }
                return@launch
            }

            val linkResult = repository.createPersonFamilyLink(
                personId = newPersonId,
                familyRecordId = family.id,
                isPrimary = true,
                linkType = "household",
            )
            linkResult.fold(
                onSuccess = {
                    val created = ManagedPerson(
                        id = newPersonId,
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
                    _uiState.update { it.copy(isSubmitting = false) }
                    onCreated(created)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }
}
