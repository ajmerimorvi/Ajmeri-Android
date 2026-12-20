package com.example.feature.admin

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ArchiveBinTab {
    ARCHIVED,
    RECYCLE_BIN,
    DELETED_PERSONS,
    ACCOUNTS,
}

data class ArchivedTabState(
    val items: List<ArchivedFamilyItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val busyFamilyId: String? = null,
    val actionError: String? = null,
)

data class RecycleBinTabState(
    val items: List<RecycleBinFamilyItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val busyFamilyId: String? = null,
    val actionError: String? = null,
)

data class DeletedPersonsTabState(
    val items: List<DeletedPerson> = emptyList(),
    val searchQuery: String = "",
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val hasMore: Boolean = false,
    val hasLoaded: Boolean = false,
    val busyPersonId: String? = null,
    val actionError: String? = null,
    val bannerMessage: String? = null,
)

data class AccountsArchiveTabState(
    val items: List<ArchivedAccountItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val busyId: String? = null,
    val actionError: String? = null,
    val bannerMessage: String? = null,
    val archivableProfiles: List<ManagedProfileRow> = emptyList(),
    val isLoadingArchivable: Boolean = false,
    val archivableError: String? = null,
    val currentUserId: String? = null,
)

data class AdminArchiveBinUiState(
    val selectedTab: ArchiveBinTab = ArchiveBinTab.ARCHIVED,
    val archived: ArchivedTabState = ArchivedTabState(),
    val recycleBin: RecycleBinTabState = RecycleBinTabState(),
    val deletedPersons: DeletedPersonsTabState = DeletedPersonsTabState(),
    val accounts: AccountsArchiveTabState = AccountsArchiveTabState(),
)

class AdminArchiveBinViewModel(
    private val repository: AdminRepository = AdminRepository(),
    private val personRepository: AdminPersonRepository = AdminPersonRepository(),
    private val superAdminRepository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminArchiveBinUiState(
            accounts = AccountsArchiveTabState(currentUserId = superAdminRepository.currentUserId()),
        ),
    )
    val uiState: StateFlow<AdminArchiveBinUiState> = _uiState.asStateFlow()

    val archivedListState: LazyListState = LazyListState()
    val binListState: LazyListState = LazyListState()
    val deletedPersonsListState: LazyListState = LazyListState()
    val accountsListState: LazyListState = LazyListState()

    private var archivedOffset = 0
    private var binOffset = 0
    private var deletedPersonsOffset = 0
    private var archivedSeq = 0L
    private var binSeq = 0L
    private var deletedPersonsSeq = 0L
    private var archivedLoadJob: Job? = null
    private var archivedLoadMoreJob: Job? = null
    private var binLoadJob: Job? = null
    private var binLoadMoreJob: Job? = null
    private var deletedSearchJob: Job? = null
    private var deletedLoadJob: Job? = null
    private var deletedLoadMoreJob: Job? = null

    fun ensureLoaded() {
        val current = _uiState.value
        if (!current.archived.hasLoaded && !current.archived.isLoadingInitial) {
            loadArchivedFirstPage()
        }
    }

    fun onTabSelected(tab: ArchiveBinTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            ArchiveBinTab.ARCHIVED -> {
                if (!_uiState.value.archived.hasLoaded && !_uiState.value.archived.isLoadingInitial) {
                    loadArchivedFirstPage()
                }
            }
            ArchiveBinTab.RECYCLE_BIN -> {
                if (!_uiState.value.recycleBin.hasLoaded && !_uiState.value.recycleBin.isLoadingInitial) {
                    loadBinFirstPage()
                }
            }
            ArchiveBinTab.DELETED_PERSONS -> {
                if (!_uiState.value.deletedPersons.hasLoaded && !_uiState.value.deletedPersons.isLoadingInitial) {
                    loadDeletedPersonsFirstPage()
                }
            }
            ArchiveBinTab.ACCOUNTS -> {
                if (!_uiState.value.accounts.hasLoaded && !_uiState.value.accounts.isLoading) {
                    loadArchivedAccounts()
                }
            }
        }
    }

    fun loadArchivedFirstPage() {
        archivedLoadJob?.cancel()
        archivedLoadMoreJob?.cancel()
        val seq = ++archivedSeq
        archivedOffset = 0
        archivedLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    archived = state.archived.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        actionError = null,
                    ),
                )
            }
            val result = repository.listArchivedFamilies(offset = 0)
            if (seq != archivedSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    archivedOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                items = page,
                                isLoadingInitial = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                isLoadingInitial = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreArchived() {
        val snapshot = _uiState.value.archived
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = archivedSeq
        val offset = archivedOffset

        archivedLoadMoreJob?.cancel()
        archivedLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(archived = state.archived.copy(isLoadingMore = true, errorMessage = null))
            }
            val result = repository.listArchivedFamilies(offset = offset)
            if (seq != archivedSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.items.mapNotNull { it.id?.takeIf(String::isNotBlank) }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.id?.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.items + uniqueNew
                    archivedOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreArchived(familyId: String, onMutated: () -> Unit) {
        if (_uiState.value.archived.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    archived = state.archived.copy(busyFamilyId = familyId, actionError = null),
                )
            }
            val result = repository.restoreFamilyRecord(familyId)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                busyFamilyId = null,
                                items = state.archived.items.filterNot { it.id == familyId },
                            ),
                        )
                    }
                    onMutated()
                    loadArchivedFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            archived = state.archived.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadBinFirstPage() {
        binLoadJob?.cancel()
        binLoadMoreJob?.cancel()
        val seq = ++binSeq
        binOffset = 0
        binLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        actionError = null,
                    ),
                )
            }
            val result = repository.listRecycleBin(offset = 0)
            if (seq != binSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    binOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                items = page,
                                isLoadingInitial = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                isLoadingInitial = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreBin() {
        val snapshot = _uiState.value.recycleBin
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = binSeq
        val offset = binOffset

        binLoadMoreJob?.cancel()
        binLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(recycleBin = state.recycleBin.copy(isLoadingMore = true, errorMessage = null))
            }
            val result = repository.listRecycleBin(offset = offset)
            if (seq != binSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val seen = snapshot.items.mapNotNull {
                        it.familyRecordId?.takeIf(String::isNotBlank)
                    }.toHashSet()
                    val uniqueNew = page.filter { item ->
                        val id = item.familyRecordId?.takeIf(String::isNotBlank)
                        id == null || seen.add(id)
                    }
                    val combined = snapshot.items + uniqueNew
                    binOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= AdminRepository.PAGE_SIZE,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreFromBin(familyRecordId: String, onMutated: () -> Unit) {
        if (_uiState.value.recycleBin.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(busyFamilyId = familyRecordId, actionError = null),
                )
            }
            val result = repository.restoreFromRecycleBin(familyRecordId)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                items = state.recycleBin.items.filterNot { it.familyRecordId == familyRecordId },
                            ),
                        )
                    }
                    onMutated()
                    loadBinFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun permanentlyDelete(familyRecordId: String, onMutated: () -> Unit) {
        if (_uiState.value.recycleBin.busyFamilyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    recycleBin = state.recycleBin.copy(busyFamilyId = familyRecordId, actionError = null),
                )
            }
            val result = repository.permanentlyDeleteFamilyRecord(
                familyRecordId = familyRecordId,
                confirm = "DELETE",
            )
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                items = state.recycleBin.items.filterNot { it.familyRecordId == familyRecordId },
                            ),
                        )
                    }
                    onMutated()
                    loadBinFirstPage()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            recycleBin = state.recycleBin.copy(
                                busyFamilyId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 3: Deleted People (Super Admin only) ----

    fun onDeletedPersonsSearchChanged(query: String) {
        deletedSearchJob?.cancel()
        deletedLoadJob?.cancel()
        deletedLoadMoreJob?.cancel()
        deletedPersonsSeq++
        deletedPersonsOffset = 0

        _uiState.update { state ->
            state.copy(
                deletedPersons = state.deletedPersons.copy(
                    searchQuery = query,
                    isLoadingInitial = false,
                    isLoadingMore = false,
                    actionError = null,
                    bannerMessage = null,
                ),
            )
        }

        deletedSearchJob = viewModelScope.launch {
            delay(300L)
            loadDeletedPersonsFirstPage(clearBanner = true)
        }
    }

    fun clearDeletedPersonsBanner() {
        _uiState.update { state ->
            state.copy(
                deletedPersons = state.deletedPersons.copy(bannerMessage = null),
            )
        }
    }

    fun loadDeletedPersonsFirstPage(clearBanner: Boolean = true) {
        deletedLoadJob?.cancel()
        deletedLoadMoreJob?.cancel()
        val seq = ++deletedPersonsSeq
        deletedPersonsOffset = 0
        val query = _uiState.value.deletedPersons.searchQuery

        deletedLoadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    deletedPersons = state.deletedPersons.copy(
                        isLoadingInitial = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        actionError = null,
                        bannerMessage = if (clearBanner) null else state.deletedPersons.bannerMessage,
                    ),
                )
            }
            val result = personRepository.listDeletedPersons(
                search = query,
                offset = 0,
                limit = AdminPersonRepository.DELETED_PERSONS_PAGE_SIZE,
            )
            if (seq != deletedPersonsSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val uniqueItems = deduplicateDeletedPersons(emptyList(), page)
                    deletedPersonsOffset = page.size
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                items = uniqueItems,
                                isLoadingInitial = false,
                                hasMore = page.size >= AdminPersonRepository.DELETED_PERSONS_PAGE_SIZE,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                isLoadingInitial = false,
                                errorMessage = formatCleanSupabaseError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadMoreDeletedPersons() {
        val snapshot = _uiState.value.deletedPersons
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = deletedPersonsSeq
        val offset = deletedPersonsOffset
        val query = snapshot.searchQuery

        deletedLoadMoreJob?.cancel()
        deletedLoadMoreJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    deletedPersons = state.deletedPersons.copy(
                        isLoadingMore = true,
                        errorMessage = null,
                    ),
                )
            }
            val result = personRepository.listDeletedPersons(
                search = query,
                offset = offset,
                limit = AdminPersonRepository.DELETED_PERSONS_PAGE_SIZE,
            )
            if (seq != deletedPersonsSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val combined = deduplicateDeletedPersons(snapshot.items, page)
                    deletedPersonsOffset = offset + page.size
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                items = combined,
                                isLoadingMore = false,
                                hasMore = page.size >= AdminPersonRepository.DELETED_PERSONS_PAGE_SIZE,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                isLoadingMore = false,
                                errorMessage = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreDeletedPerson(
        personId: String,
        restoredBanner: String,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.deletedPersons.busyPersonId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    deletedPersons = state.deletedPersons.copy(
                        busyPersonId = personId,
                        actionError = null,
                        bannerMessage = null,
                    ),
                )
            }
            val result = personRepository.restoreDeletedPerson(personId)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                busyPersonId = null,
                                items = state.deletedPersons.items.filterNot { it.id == personId },
                                bannerMessage = restoredBanner,
                            ),
                        )
                    }
                    onMutated()
                    loadDeletedPersonsFirstPage(clearBanner = false)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                busyPersonId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun permanentlyDeletePerson(
        personId: String,
        deletedBanner: String,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.deletedPersons.busyPersonId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    deletedPersons = state.deletedPersons.copy(
                        busyPersonId = personId,
                        actionError = null,
                        bannerMessage = null,
                    ),
                )
            }
            val result = personRepository.permanentlyDeletePerson(
                personId = personId,
                confirm = "DELETE",
            )
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                busyPersonId = null,
                                items = state.deletedPersons.items.filterNot { it.id == personId },
                                bannerMessage = deletedBanner,
                            ),
                        )
                    }
                    onMutated()
                    loadDeletedPersonsFirstPage(clearBanner = false)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            deletedPersons = state.deletedPersons.copy(
                                busyPersonId = null,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    // ---- Tab 4: Member accounts / Sub-Admins (Super Admin only) ----

    fun clearAccountsBanner() {
        _uiState.update { state ->
            state.copy(accounts = state.accounts.copy(bannerMessage = null))
        }
    }

    fun loadArchivedAccounts(clearBanner: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    accounts = state.accounts.copy(
                        isLoading = true,
                        errorMessage = null,
                        actionError = null,
                        currentUserId = superAdminRepository.currentUserId() ?: state.accounts.currentUserId,
                        bannerMessage = if (clearBanner) null else state.accounts.bannerMessage,
                    ),
                )
            }
            superAdminRepository.listArchivedAccounts().fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                items = list,
                                isLoading = false,
                                errorMessage = null,
                                hasLoaded = true,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                isLoading = false,
                                errorMessage = formatAccountLifecycleError(error),
                                hasLoaded = true,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun loadArchivableProfiles() {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    accounts = state.accounts.copy(
                        isLoadingArchivable = true,
                        archivableError = null,
                        currentUserId = superAdminRepository.currentUserId() ?: state.accounts.currentUserId,
                    ),
                )
            }
            superAdminRepository.listProfiles(role = null, limit = 100, offset = 0).fold(
                onSuccess = { rows ->
                    val eligible = rows.filter { row ->
                        row.effectiveIsActive &&
                            !row.isSuperAdmin &&
                            !row.id.isNullOrBlank()
                    }
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                archivableProfiles = eligible,
                                isLoadingArchivable = false,
                                archivableError = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                isLoadingArchivable = false,
                                archivableError = formatAccountLifecycleError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun archiveAccountOrRole(
        profileId: String,
        successBanner: String,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.accounts.busyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    accounts = state.accounts.copy(
                        busyId = profileId,
                        actionError = null,
                        bannerMessage = null,
                    ),
                )
            }
            superAdminRepository.archiveAccountOrRole(profileId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                bannerMessage = successBanner,
                            ),
                        )
                    }
                    onMutated()
                    loadArchivedAccounts(clearBanner = false)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                actionError = formatAccountLifecycleError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun restoreArchivedAccount(
        archiveId: String,
        successBanner: String,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.accounts.busyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    accounts = state.accounts.copy(
                        busyId = archiveId,
                        actionError = null,
                        bannerMessage = null,
                    ),
                )
            }
            superAdminRepository.restoreArchivedAccount(archiveId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                items = state.accounts.items.filterNot { it.archiveId == archiveId },
                                bannerMessage = successBanner,
                            ),
                        )
                    }
                    onMutated()
                    loadArchivedAccounts(clearBanner = false)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                actionError = formatAccountLifecycleError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun purgeArchivedAccount(
        archiveId: String,
        successBanner: String,
        onMutated: () -> Unit,
    ) {
        if (_uiState.value.accounts.busyId != null) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    accounts = state.accounts.copy(
                        busyId = archiveId,
                        actionError = null,
                        bannerMessage = null,
                    ),
                )
            }
            superAdminRepository.purgeArchivedAccount(archiveId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                items = state.accounts.items.filterNot { it.archiveId == archiveId },
                                bannerMessage = successBanner,
                            ),
                        )
                    }
                    onMutated()
                    loadArchivedAccounts(clearBanner = false)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            accounts = state.accounts.copy(
                                busyId = null,
                                actionError = formatAccountLifecycleError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    private fun deduplicateDeletedPersons(
        existing: List<DeletedPerson>,
        incoming: List<DeletedPerson>,
    ): List<DeletedPerson> {
        val seen = existing.mapNotNull { it.id?.takeIf(String::isNotBlank) }.toHashSet()
        val uniqueNew = incoming.filter { item ->
            val id = item.id?.takeIf(String::isNotBlank)
            id == null || seen.add(id)
        }
        return existing + uniqueNew
    }
}
