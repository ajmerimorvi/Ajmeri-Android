package com.example.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.directory.FamilyDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CorrectionDetailState(
    val request: CorrectionRequestItem,
    val isLoadingFamily: Boolean = false,
    val currentFamily: FamilyDetails? = null,
    val familyError: String? = null,
    val noteInput: String = "",
    val isSubmittingAction: Boolean = false,
    val actionError: String? = null,
)

data class AdminCorrectionsUiState(
    val selectedFilter: CorrectionStatusFilter = CorrectionStatusFilter.ALL,
    val items: List<CorrectionRequestItem> = emptyList(),
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val activeDetail: CorrectionDetailState? = null,
)

class AdminCorrectionsViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminCorrectionsUiState())
    val uiState: StateFlow<AdminCorrectionsUiState> = _uiState.asStateFlow()

    private var currentOffset = 0
    private var listSeq = 0L
    private var detailSeq = 0L

    fun ensureLoaded() {
        val current = _uiState.value
        if (!current.hasLoaded && !current.isLoadingInitial) {
            loadFirstPage()
        }
    }

    fun onFilterSelected(filter: CorrectionStatusFilter) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        loadFirstPage()
    }

    fun loadFirstPage() {
        val seq = ++listSeq
        val filter = _uiState.value.selectedFilter
        currentOffset = 0

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingInitial = true,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
            val result = repository.listCorrectionRequests(
                status = filter.rpcValue,
                offset = 0,
            )
            if (seq != listSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    currentOffset = page.size
                    _uiState.update {
                        it.copy(
                            items = page,
                            isLoadingInitial = false,
                            hasMore = page.size >= AdminRepository.PAGE_SIZE,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            errorMessage = formatCleanSupabaseError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun loadMore() {
        val snapshot = _uiState.value
        if (snapshot.isLoadingInitial || snapshot.isLoadingMore || !snapshot.hasMore) return
        val seq = listSeq
        val offset = currentOffset

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            val result = repository.listCorrectionRequests(
                status = snapshot.selectedFilter.rpcValue,
                offset = offset,
            )
            if (seq != listSeq) return@launch

            result.fold(
                onSuccess = { page ->
                    val combined = snapshot.items + page
                    currentOffset = combined.size
                    _uiState.update {
                        it.copy(
                            items = combined,
                            isLoadingMore = false,
                            hasMore = page.size >= AdminRepository.PAGE_SIZE,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun openDetail(item: CorrectionRequestItem) {
        val seq = ++detailSeq
        _uiState.update {
            it.copy(
                activeDetail = CorrectionDetailState(
                    request = item,
                    isLoadingFamily = !item.familyRecordId.isNullOrBlank(),
                ),
            )
        }
        val familyId = item.familyRecordId?.takeIf { it.isNotBlank() } ?: return
        loadDetailFamily(familyId, seq)
    }

    fun retryDetailFamily() {
        val familyId = _uiState.value.activeDetail?.request?.familyRecordId?.takeIf { it.isNotBlank() } ?: return
        val seq = ++detailSeq
        loadDetailFamily(familyId, seq)
    }

    private fun loadDetailFamily(familyId: String, seq: Long) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    activeDetail = state.activeDetail?.copy(
                        isLoadingFamily = true,
                        familyError = null,
                    ),
                )
            }
            val result = repository.getFamilyDetails(familyId)
            if (seq != detailSeq) return@launch

            result.fold(
                onSuccess = { details ->
                    _uiState.update { state ->
                        state.copy(
                            activeDetail = state.activeDetail?.copy(
                                isLoadingFamily = false,
                                currentFamily = details,
                                familyError = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            activeDetail = state.activeDetail?.copy(
                                isLoadingFamily = false,
                                familyError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun closeDetail() {
        detailSeq++
        _uiState.update { it.copy(activeDetail = null) }
    }

    fun onDetailNoteChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                activeDetail = state.activeDetail?.copy(
                    noteInput = value.take(CORRECTION_MAX_NOTE_LEN),
                    actionError = null,
                ),
            )
        }
    }

    fun submitSubAdminReview(
        recommend: Boolean,
        onActionCompleted: () -> Unit,
    ) {
        val detail = _uiState.value.activeDetail ?: return
        val correctionId = detail.request.id?.takeIf { it.isNotBlank() } ?: return
        if (detail.isSubmittingAction) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    activeDetail = state.activeDetail?.copy(
                        isSubmittingAction = true,
                        actionError = null,
                    ),
                )
            }
            repository.reviewFamilyCorrection(
                correctionId = correctionId,
                recommend = recommend,
                note = detail.noteInput,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(activeDetail = null) }
                    loadFirstPage()
                    onActionCompleted()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            activeDetail = state.activeDetail?.copy(
                                isSubmittingAction = false,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun submitSuperAdminDecision(
        approve: Boolean,
        onActionCompleted: (approved: Boolean) -> Unit,
    ) {
        val detail = _uiState.value.activeDetail ?: return
        val correctionId = detail.request.id?.takeIf { it.isNotBlank() } ?: return
        if (detail.isSubmittingAction) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    activeDetail = state.activeDetail?.copy(
                        isSubmittingAction = true,
                        actionError = null,
                    ),
                )
            }
            repository.decideFamilyCorrection(
                correctionId = correctionId,
                approve = approve,
                decisionNote = detail.noteInput,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(activeDetail = null) }
                    loadFirstPage()
                    onActionCompleted(approve)
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            activeDetail = state.activeDetail?.copy(
                                isSubmittingAction = false,
                                actionError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }
}
