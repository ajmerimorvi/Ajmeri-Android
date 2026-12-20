package com.example.feature.communityrules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.feature.admin.ManagedProfileRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RulesAdminTab {
    CONTENT,
    PERMISSIONS,
    HISTORY,
}

sealed interface RulesBannerMessage {
    data class Success(val text: String) : RulesBannerMessage
    data class Error(val text: String) : RulesBannerMessage
}

data class AdminCommunityRulesUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val activeTab: RulesAdminTab = RulesAdminTab.CONTENT,
    val visibility: String = RULE_VISIBILITY_EVERYONE,
    val sections: List<CommunityRuleSection> = emptyList(),
    val selectedSectionId: String? = null,
    val clauses: List<CommunityRuleClause> = emptyList(),
    val isLoadingClauses: Boolean = false,
    val banner: RulesBannerMessage? = null,
    val contentError: String? = null,
    // Permissions tab (Super Admin only)
    val subAdmins: List<ManagedProfileRow> = emptyList(),
    val isLoadingSubAdmins: Boolean = false,
    val selectedSubAdminId: String? = null,
    val draftPermissions: CommunityRulePermissions = CommunityRulePermissions(),
    val hasExistingPermissionRow: Boolean = false,
    val isLoadingSelectedPermission: Boolean = false,
    val permissionsError: String? = null,
    // History tab (Super Admin or view_history)
    val revisions: List<CommunityRuleRevision> = emptyList(),
    val auditLogs: List<CommunityRuleAuditLog> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val historyError: String? = null,
    val historyLoaded: Boolean = false,
    val permissionsLoaded: Boolean = false,
) {
    val selectedSection: CommunityRuleSection?
        get() = sections.firstOrNull { it.id == selectedSectionId }
}

class AdminCommunityRulesViewModel(
    private val isSuperAdmin: Boolean,
    private val initialCapabilities: CommunityRuleCapabilities,
    private val repository: CommunityRulesRepository = CommunityRulesRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminCommunityRulesUiState())
    val uiState: StateFlow<AdminCommunityRulesUiState> = _uiState.asStateFlow()

    private val _capabilities = MutableStateFlow(initialCapabilities)
    val capabilities: StateFlow<CommunityRuleCapabilities> = _capabilities.asStateFlow()

    private var hasInitialized = false

    fun initialize() {
        if (hasInitialized) return
        hasInitialized = true
        loadContent()
    }

    fun clearBanner() {
        _uiState.update { it.copy(banner = null) }
    }

    fun selectTab(tab: RulesAdminTab) {
        val caps = _capabilities.value
        val allowed = when (tab) {
            RulesAdminTab.CONTENT -> true
            RulesAdminTab.PERMISSIONS -> caps.canManagePermissions
            RulesAdminTab.HISTORY -> caps.canViewHistory
        }
        if (!allowed) return
        _uiState.update { it.copy(activeTab = tab, banner = null) }
        if (tab == RulesAdminTab.PERMISSIONS && !_uiState.value.permissionsLoaded) {
            loadSubAdmins()
        } else if (tab == RulesAdminTab.HISTORY && !_uiState.value.historyLoaded) {
            loadHistory()
        }
    }

    fun loadContent() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, contentError = null) }
            val settingsRes = repository.getSettings()
            val sectionsRes = repository.listAllSections()

            val settings = settingsRes.getOrNull()
            sectionsRes.fold(
                onSuccess = { sections ->
                    val currentSelected = _uiState.value.selectedSectionId
                        ?.takeIf { id -> sections.any { it.id == id } }
                        ?: sections.firstOrNull()?.id
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            visibility = settings?.visibility ?: it.visibility,
                            sections = sections,
                            selectedSectionId = currentSelected,
                            contentError = null,
                        )
                    }
                    if (currentSelected != null) {
                        loadClausesFor(currentSelected)
                    } else {
                        _uiState.update { it.copy(clauses = emptyList()) }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            contentError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun selectSection(sectionId: String) {
        if (_uiState.value.selectedSectionId == sectionId) return
        _uiState.update { it.copy(selectedSectionId = sectionId, clauses = emptyList()) }
        loadClausesFor(sectionId)
    }

    private fun loadClausesFor(sectionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingClauses = true) }
            repository.listClausesForSection(sectionId).fold(
                onSuccess = { list ->
                    if (_uiState.value.selectedSectionId == sectionId) {
                        _uiState.update { it.copy(isLoadingClauses = false, clauses = list) }
                    }
                },
                onFailure = { error ->
                    if (_uiState.value.selectedSectionId == sectionId) {
                        _uiState.update {
                            it.copy(
                                isLoadingClauses = false,
                                banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                            )
                        }
                    }
                },
            )
        }
    }

    fun updateVisibility(visibility: String, strings: AppStrings) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.updateVisibility(visibility).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            visibility = visibility,
                            banner = RulesBannerMessage.Success(strings.rulesAdminVisibilitySaved),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    fun saveSection(
        editingId: String?,
        titleGu: String,
        titleEn: String,
        sortOrder: Int,
        strings: AppStrings,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            val result = if (editingId.isNullOrBlank()) {
                repository.createSection(titleGu, titleEn, sortOrder)
            } else {
                repository.updateSection(editingId, titleGu, titleEn, sortOrder)
            }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Success(strings.rulesAdminSectionSaved),
                            historyLoaded = false,
                        )
                    }
                    onDone()
                    loadContent()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    fun setSectionStatus(id: String, newStatus: String, strings: AppStrings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.setSectionStatus(id, newStatus).fold(
                onSuccess = {
                    val msg = if (newStatus == RULE_STATUS_ARCHIVED) {
                        strings.rulesAdminArchivedSuccess
                    } else {
                        strings.rulesAdminRestoredSuccess
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Success(msg),
                            historyLoaded = false,
                        )
                    }
                    loadContent()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    fun saveClause(
        editingId: String?,
        sectionId: String,
        titleGu: String,
        titleEn: String,
        contentGu: String,
        contentEn: String,
        sortOrder: Int,
        strings: AppStrings,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            val result = if (editingId.isNullOrBlank()) {
                repository.createClause(sectionId, titleGu, titleEn, contentGu, contentEn, sortOrder)
            } else {
                repository.updateClause(editingId, titleGu, titleEn, contentGu, contentEn, sortOrder)
            }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Success(strings.rulesAdminClauseSaved),
                            historyLoaded = false,
                        )
                    }
                    onDone()
                    loadClausesFor(sectionId)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    fun setClauseStatus(id: String, sectionId: String, newStatus: String, strings: AppStrings) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.setClauseStatus(id, newStatus).fold(
                onSuccess = {
                    val msg = if (newStatus == RULE_STATUS_ARCHIVED) {
                        strings.rulesAdminArchivedSuccess
                    } else {
                        strings.rulesAdminRestoredSuccess
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Success(msg),
                            historyLoaded = false,
                        )
                    }
                    loadClausesFor(sectionId)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    // --- Permissions Tab ---

    fun loadSubAdmins() {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSubAdmins = true, permissionsError = null) }
            repository.listActiveSubAdmins().fold(
                onSuccess = { list ->
                    val nextSelected = _uiState.value.selectedSubAdminId
                        ?.takeIf { id -> list.any { it.id == id } }
                        ?: list.firstOrNull()?.id
                    _uiState.update {
                        it.copy(
                            isLoadingSubAdmins = false,
                            subAdmins = list,
                            selectedSubAdminId = nextSelected,
                            permissionsLoaded = true,
                        )
                    }
                    if (nextSelected != null) {
                        loadPermissionsForSubAdmin(nextSelected)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSubAdmins = false,
                            permissionsError = formatCleanSupabaseError(error),
                            permissionsLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun selectSubAdmin(subAdminId: String) {
        if (_uiState.value.selectedSubAdminId == subAdminId) return
        _uiState.update {
            it.copy(
                selectedSubAdminId = subAdminId,
                draftPermissions = CommunityRulePermissions(),
                hasExistingPermissionRow = false,
                banner = null,
            )
        }
        loadPermissionsForSubAdmin(subAdminId)
    }

    private fun loadPermissionsForSubAdmin(subAdminId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSelectedPermission = true, permissionsError = null) }
            repository.getPermissionsForSubAdmin(subAdminId).fold(
                onSuccess = { record ->
                    if (_uiState.value.selectedSubAdminId == subAdminId) {
                        _uiState.update {
                            it.copy(
                                isLoadingSelectedPermission = false,
                                draftPermissions = record?.permissions ?: CommunityRulePermissions(),
                                hasExistingPermissionRow = record != null,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    if (_uiState.value.selectedSubAdminId == subAdminId) {
                        _uiState.update {
                            it.copy(
                                isLoadingSelectedPermission = false,
                                permissionsError = formatCleanSupabaseError(error),
                            )
                        }
                    }
                },
            )
        }
    }

    fun updateDraftPermissions(transform: (CommunityRulePermissions) -> CommunityRulePermissions) {
        _uiState.update { it.copy(draftPermissions = transform(it.draftPermissions), banner = null) }
    }

    fun saveSelectedPermissions(strings: AppStrings) {
        val subAdminId = _uiState.value.selectedSubAdminId ?: return
        val draft = _uiState.value.draftPermissions
        when (validateCommunityRulePermissions(draft)) {
            PermissionValidationResult.AccessRequiredWithOtherPermissions -> {
                _uiState.update {
                    it.copy(banner = RulesBannerMessage.Error(strings.rulesPermValidationAccessRequired))
                }
                return
            }
            PermissionValidationResult.Valid -> Unit
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.savePermissions(subAdminId, draft).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            hasExistingPermissionRow = true,
                            banner = RulesBannerMessage.Success(strings.rulesPermSavedMessage),
                            historyLoaded = false,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    fun revokeSelectedPermissions(strings: AppStrings) {
        val subAdminId = _uiState.value.selectedSubAdminId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.revokePermissions(subAdminId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            draftPermissions = CommunityRulePermissions(),
                            hasExistingPermissionRow = false,
                            banner = RulesBannerMessage.Success(strings.rulesPermRevokedMessage),
                            historyLoaded = false,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }

    // --- History Tab ---

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true, historyError = null) }
            val revRes = repository.listRevisions(100)
            val logRes = repository.listAuditLogs(100)

            val firstErr = revRes.exceptionOrNull() ?: logRes.exceptionOrNull()
            if (firstErr != null) {
                _uiState.update {
                    it.copy(
                        isLoadingHistory = false,
                        historyError = formatCleanSupabaseError(firstErr),
                        historyLoaded = true,
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isLoadingHistory = false,
                    revisions = revRes.getOrDefault(emptyList()),
                    auditLogs = logRes.getOrDefault(emptyList()),
                    historyError = null,
                    historyLoaded = true,
                )
            }
        }
    }

    fun restoreRevision(revision: CommunityRuleRevision, strings: AppStrings) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, banner = null) }
            repository.restoreRevision(revision.id).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Success(strings.rulesHistoryRevisionRestored),
                        )
                    }
                    loadContent()
                    loadHistory()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            banner = RulesBannerMessage.Error(formatCleanSupabaseError(error)),
                        )
                    }
                },
            )
        }
    }
}
