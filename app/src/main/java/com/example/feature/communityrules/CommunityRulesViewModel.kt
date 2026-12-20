package com.example.feature.communityrules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Strictly in-memory ViewModel for reading Community Rules.
 * Never persists or caches rulebook content to disk so members-only rules
 * cannot remain on a shared device.
 */
data class CommunityRulesUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val requiresSignIn: Boolean = false,
    val visibility: String = RULE_VISIBILITY_EVERYONE,
    val displayLanguage: AppLanguage = AppLanguage.GUJARATI,
    val searchQuery: String = "",
    val sections: List<CommunityRuleSection> = emptyList(),
    val clausesBySection: Map<String, List<CommunityRuleClause>> = emptyMap(),
    val expandedSectionIds: Set<String> = emptySet(),
    val isSignedInSnapshot: Boolean = false,
) {
    val filteredSections: List<FilteredRuleSection>
        get() = filterRuleSectionsByLanguage(
            sections = sections,
            clausesBySection = clausesBySection,
            query = searchQuery,
            language = displayLanguage,
        )

    val isSearching: Boolean
        get() = searchQuery.trim().isNotEmpty()
}

class CommunityRulesViewModel(
    initialLanguage: AppLanguage,
    private val repository: CommunityRulesRepository = CommunityRulesRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CommunityRulesUiState(displayLanguage = initialLanguage),
    )
    val uiState: StateFlow<CommunityRulesUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L
    private var loadedForSignedIn: Boolean? = null

    fun load(isSignedIn: Boolean, force: Boolean = false) {
        if (!force && loadedForSignedIn == isSignedIn && !_uiState.value.isLoading) {
            return
        }
        loadedForSignedIn = isSignedIn
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    requiresSignIn = false,
                    sections = if (isSignedIn == it.isSignedInSnapshot) it.sections else emptyList(),
                    clausesBySection = if (isSignedIn == it.isSignedInSnapshot) it.clausesBySection else emptyMap(),
                    isSignedInSnapshot = isSignedIn,
                )
            }

            // Always fetch settings FIRST before loading any rules.
            val settingsResult = repository.getSettings()
            if (seq != requestSeq) return@launch

            val settings = settingsResult.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = formatCleanSupabaseError(error),
                        sections = emptyList(),
                        clausesBySection = emptyMap(),
                    )
                }
                return@launch
            }

            if (shouldGateRulebookForSignIn(settings.visibility, isSignedIn)) {
                // Explicitly clear any prior in-memory rules and load NOTHING.
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        visibility = settings.visibility,
                        requiresSignIn = true,
                        errorMessage = null,
                        sections = emptyList(),
                        clausesBySection = emptyMap(),
                        expandedSectionIds = emptySet(),
                    )
                }
                return@launch
            }

            val sectionsResult = repository.listPublishedSections()
            if (seq != requestSeq) return@launch

            val sections = sectionsResult.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        visibility = settings.visibility,
                        errorMessage = formatCleanSupabaseError(error),
                    )
                }
                return@launch
            }

            val clausesResult = repository.listPublishedClauses(sections.map { it.id })
            if (seq != requestSeq) return@launch

            val clauses = clausesResult.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        visibility = settings.visibility,
                        errorMessage = formatCleanSupabaseError(error),
                    )
                }
                return@launch
            }

            val grouped = clauses.groupBy { it.sectionId }
            val defaultExpanded = if (sections.size == 1) {
                setOf(sections.first().id)
            } else {
                emptySet()
            }

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    visibility = settings.visibility,
                    requiresSignIn = false,
                    errorMessage = null,
                    sections = sections,
                    clausesBySection = grouped,
                    expandedSectionIds = state.expandedSectionIds
                        .intersect(sections.map { it.id }.toSet())
                        .ifEmpty { defaultExpanded },
                )
            }
        }
    }

    /**
     * Switches the in-page reading language WITHOUT changing the app language.
     * Clears the search query as required.
     */
    fun selectDisplayLanguage(language: AppLanguage) {
        _uiState.update { current ->
            if (current.displayLanguage == language) {
                current
            } else {
                current.copy(
                    displayLanguage = language,
                    searchQuery = "",
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleSection(sectionId: String) {
        _uiState.update { current ->
            val next = if (sectionId in current.expandedSectionIds) {
                current.expandedSectionIds - sectionId
            } else {
                current.expandedSectionIds + sectionId
            }
            current.copy(expandedSectionIds = next)
        }
    }

    override fun onCleared() {
        // Drop references to any rulebook content on exit.
        _uiState.value = CommunityRulesUiState(displayLanguage = _uiState.value.displayLanguage)
        super.onCleared()
    }
}
