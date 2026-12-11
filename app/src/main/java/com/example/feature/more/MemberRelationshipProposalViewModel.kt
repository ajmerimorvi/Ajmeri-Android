package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.feature.admin.AdminRelationshipRepository
import com.example.feature.admin.RelationshipTypeOption
import com.example.feature.tree.FamilyTreeRepository
import com.example.feature.tree.TreeSearchHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

const val MEMBER_RELATIONSHIP_NOTE_MAX_LEN = 500
const val MEMBER_RELATIONSHIP_SEARCH_MIN_CHARS = 2
const val MEMBER_RELATIONSHIP_SEARCH_LIMIT = 20

data class PersonSearchPickerState(
    val query: String = "",
    val selectedPerson: TreeSearchHit? = null,
    val isSearching: Boolean = false,
    val results: List<TreeSearchHit> = emptyList(),
    val searchError: String? = null,
    val hasSearched: Boolean = false,
)

data class MemberRelationshipProposalUiState(
    val relationshipType: RelationshipTypeOption = RelationshipTypeOption.PARENT_CHILD,
    val personA: PersonSearchPickerState = PersonSearchPickerState(),
    val personB: PersonSearchPickerState = PersonSearchPickerState(),
    val validFrom: String = "",
    val validTo: String = "",
    val note: String = "",
    val isSubmitting: Boolean = false,
    val validationError: String? = null,
    val submitError: String? = null,
    val submittedSuccess: Boolean = false,
)

fun buildMemberRelationshipProposalPayload(
    personAId: String,
    personBId: String,
    relationshipType: RelationshipTypeOption,
    validFrom: String?,
    validTo: String?,
    note: String?,
): JsonObject = buildJsonObject {
    put("action", "add")
    put("existing_relationship_id", JsonNull)
    put("person_a_id", personAId.trim())
    put("person_b_id", personBId.trim())
    put("relationship_type", relationshipType.value)
    val cleanFrom = validFrom?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanFrom == null) put("valid_from", JsonNull) else put("valid_from", cleanFrom)
    val cleanTo = validTo?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanTo == null) put("valid_to", JsonNull) else put("valid_to", cleanTo)
    val cleanNote = note?.trim()?.take(MEMBER_RELATIONSHIP_NOTE_MAX_LEN)?.takeIf { it.isNotEmpty() }
    if (cleanNote == null) put("note", JsonNull) else put("note", cleanNote)
}

fun isDuplicateRelationshipError(rawError: String?): Boolean {
    val lower = rawError?.lowercase(Locale.ROOT) ?: return false
    return lower.contains("duplicate") ||
        lower.contains("already exists") ||
        lower.contains("already pending") ||
        lower.contains("unique constraint") ||
        lower.contains("23505")
}

class MemberRelationshipProposalViewModel(
    private val treeRepository: FamilyTreeRepository = FamilyTreeRepository(),
    private val relationshipRepository: AdminRelationshipRepository = AdminRelationshipRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MemberRelationshipProposalUiState())
    val uiState: StateFlow<MemberRelationshipProposalUiState> = _uiState.asStateFlow()

    private var searchJobA: Job? = null
    private var searchJobB: Job? = null

    fun selectRelationshipType(type: RelationshipTypeOption) {
        _uiState.update {
            it.copy(
                relationshipType = type,
                validationError = null,
                submitError = null,
            )
        }
    }

    fun onPersonAQueryChanged(query: String) {
        updatePickerQuery(isPersonA = true, query = query)
    }

    fun onPersonBQueryChanged(query: String) {
        updatePickerQuery(isPersonA = false, query = query)
    }

    fun selectPersonA(person: TreeSearchHit) {
        searchJobA?.cancel()
        _uiState.update {
            it.copy(
                personA = PersonSearchPickerState(selectedPerson = person),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun selectPersonB(person: TreeSearchHit) {
        searchJobB?.cancel()
        _uiState.update {
            it.copy(
                personB = PersonSearchPickerState(selectedPerson = person),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun clearPersonA() {
        searchJobA?.cancel()
        _uiState.update {
            it.copy(
                personA = PersonSearchPickerState(),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun clearPersonB() {
        searchJobB?.cancel()
        _uiState.update {
            it.copy(
                personB = PersonSearchPickerState(),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun onValidFromChanged(value: String) {
        _uiState.update { it.copy(validFrom = value, validationError = null, submitError = null) }
    }

    fun onValidToChanged(value: String) {
        _uiState.update { it.copy(validTo = value, validationError = null, submitError = null) }
    }

    fun onNoteChanged(value: String) {
        _uiState.update {
            it.copy(
                note = value.take(MEMBER_RELATIONSHIP_NOTE_MAX_LEN),
                validationError = null,
                submitError = null,
            )
        }
    }

    fun resetForAnother() {
        searchJobA?.cancel()
        searchJobB?.cancel()
        _uiState.value = MemberRelationshipProposalUiState()
    }

    fun submit(strings: AppStrings) {
        val state = _uiState.value
        if (state.isSubmitting) return

        val personAId = state.personA.selectedPerson?.personId?.trim()?.takeIf { it.isNotEmpty() }
        val personBId = state.personB.selectedPerson?.personId?.trim()?.takeIf { it.isNotEmpty() }
        if (personAId == null || personBId == null) {
            _uiState.update { it.copy(validationError = strings.memberRelErrSelectBoth, submitError = null) }
            return
        }
        if (personAId == personBId) {
            _uiState.update { it.copy(validationError = strings.memberRelErrDifferentPeople, submitError = null) }
            return
        }

        val payload = buildMemberRelationshipProposalPayload(
            personAId = personAId,
            personBId = personBId,
            relationshipType = state.relationshipType,
            validFrom = state.validFrom,
            validTo = state.validTo,
            note = state.note,
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    submitError = null,
                )
            }
            relationshipRepository.proposeRelationship(payload).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submittedSuccess = true,
                            submitError = null,
                            validationError = null,
                        )
                    }
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    val displayError = if (isDuplicateRelationshipError(clean) ||
                        isDuplicateRelationshipError(error.message)
                    ) {
                        strings.memberRelErrDuplicate
                    } else {
                        clean
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = displayError,
                        )
                    }
                },
            )
        }
    }

    private fun updatePickerQuery(isPersonA: Boolean, query: String) {
        if (isPersonA) searchJobA?.cancel() else searchJobB?.cancel()

        val trimmed = query.trim()
        val updatePicker: ((PersonSearchPickerState) -> PersonSearchPickerState) -> Unit = { transform ->
            _uiState.update { state ->
                if (isPersonA) {
                    state.copy(personA = transform(state.personA), validationError = null, submitError = null)
                } else {
                    state.copy(personB = transform(state.personB), validationError = null, submitError = null)
                }
            }
        }

        if (trimmed.length < MEMBER_RELATIONSHIP_SEARCH_MIN_CHARS) {
            updatePicker {
                it.copy(
                    query = query,
                    isSearching = false,
                    results = emptyList(),
                    searchError = null,
                    hasSearched = false,
                )
            }
            return
        }

        updatePicker {
            it.copy(
                query = query,
                isSearching = true,
                searchError = null,
            )
        }

        val job = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            treeRepository.searchTreePeople(
                search = trimmed,
                limit = MEMBER_RELATIONSHIP_SEARCH_LIMIT,
            ).fold(
                onSuccess = { hits ->
                    updatePicker { current ->
                        if (current.query.trim() != trimmed) {
                            current
                        } else {
                            current.copy(
                                isSearching = false,
                                results = hits,
                                searchError = null,
                                hasSearched = true,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    updatePicker { current ->
                        if (current.query.trim() != trimmed) {
                            current
                        } else {
                            current.copy(
                                isSearching = false,
                                results = emptyList(),
                                searchError = formatCleanSupabaseError(error),
                                hasSearched = true,
                            )
                        }
                    }
                },
            )
        }

        if (isPersonA) searchJobA = job else searchJobB = job
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 280L
    }
}
