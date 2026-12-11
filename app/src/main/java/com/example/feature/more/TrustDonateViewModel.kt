package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DonatePledgeFormState(
    val amountInput: String = "",
    val paidOnIso: String = todayLocalIsoDate(),
    val utrInput: String = "",
    val panInput: String = "",
    val showName: Boolean = false,
    val showAmount: Boolean = false,
    val validationError: String? = null,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccess: Boolean = false,
)

data class TrustDonateUiState(
    // Section 1: Education fund stats
    val isStatsLoading: Boolean = false,
    val stats: TrustEducationStats? = null,
    val statsError: String? = null,
    val hasLoadedStats: Boolean = false,
    // Section 2: How to pay (depends on fundId)
    val isSettingsLoading: Boolean = false,
    val settingsResolved: TrustDonationSettingsResolved? = null,
    val settingsError: String? = null,
    val hasLoadedSettings: Boolean = false,
    // Section 3: Pledge form
    val form: DonatePledgeFormState = DonatePledgeFormState(),
    // Section 4: My donations
    val isMyDonationsLoading: Boolean = false,
    val myDonations: List<TrustDonationPledge> = emptyList(),
    val myDonationsError: String? = null,
    val hasLoadedMyDonations: Boolean = false,
    val withdrawingPledgeId: String? = null,
    val withdrawError: String? = null,
    // Section 5: Donor wall (depends on fundId)
    val isDonorWallLoading: Boolean = false,
    val donorWall: List<TrustDonorWallEntry> = emptyList(),
    val donorWallError: String? = null,
    val hasLoadedDonorWall: Boolean = false,
)

class TrustDonateViewModel(
    private val repository: TrustPhase8Repository = TrustPhase8Repository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrustDonateUiState())
    val uiState: StateFlow<TrustDonateUiState> = _uiState.asStateFlow()

    private var statsSeq = 0L
    private var settingsSeq = 0L
    private var myDonationsSeq = 0L
    private var donorWallSeq = 0L

    fun ensureLoaded() {
        val current = _uiState.value
        if (!current.hasLoadedStats && !current.isStatsLoading) {
            loadEducationStats()
        }
        if (!current.hasLoadedMyDonations && !current.isMyDonationsLoading) {
            loadMyDonations()
        }
    }

    fun loadEducationStats() {
        val seq = ++statsSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isStatsLoading = true,
                    statsError = null,
                )
            }
            val result = repository.fetchEducationStats()
            if (seq != statsSeq) return@launch

            result.fold(
                onSuccess = { stats ->
                    _uiState.update {
                        it.copy(
                            isStatsLoading = false,
                            stats = stats,
                            statsError = null,
                            hasLoadedStats = true,
                        )
                    }
                    val fundId = stats?.fundId?.takeIf { it.isNotBlank() }
                    if (fundId != null) {
                        loadDonationSettings(fundId)
                        loadDonorWall(fundId)
                    } else {
                        _uiState.update {
                            it.copy(
                                isSettingsLoading = false,
                                settingsResolved = null,
                                hasLoadedSettings = true,
                                isDonorWallLoading = false,
                                donorWall = emptyList(),
                                hasLoadedDonorWall = true,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isStatsLoading = false,
                            statsError = formatCleanSupabaseError(error),
                            hasLoadedStats = true,
                        )
                    }
                },
            )
        }
    }

    fun retryDonationSettings() {
        val fundId = _uiState.value.stats?.fundId?.takeIf { it.isNotBlank() }
        if (fundId != null) {
            loadDonationSettings(fundId)
        } else {
            loadEducationStats()
        }
    }

    private fun loadDonationSettings(fundId: String) {
        val seq = ++settingsSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSettingsLoading = true,
                    settingsError = null,
                )
            }
            val result = repository.fetchDonationSettings(fundId)
            if (seq != settingsSeq) return@launch

            result.fold(
                onSuccess = { resolved ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            settingsResolved = resolved,
                            settingsError = null,
                            hasLoadedSettings = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            settingsError = formatCleanSupabaseError(error),
                            hasLoadedSettings = true,
                        )
                    }
                },
            )
        }
    }

    fun loadMyDonations() {
        val seq = ++myDonationsSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isMyDonationsLoading = true,
                    myDonationsError = null,
                    withdrawError = null,
                )
            }
            val result = repository.fetchMyDonations()
            if (seq != myDonationsSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isMyDonationsLoading = false,
                            myDonations = list,
                            myDonationsError = null,
                            hasLoadedMyDonations = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isMyDonationsLoading = false,
                            myDonationsError = formatCleanSupabaseError(error),
                            hasLoadedMyDonations = true,
                        )
                    }
                },
            )
        }
    }

    fun retryDonorWall() {
        val fundId = _uiState.value.stats?.fundId?.takeIf { it.isNotBlank() }
        if (fundId != null) {
            loadDonorWall(fundId)
        } else {
            loadEducationStats()
        }
    }

    private fun loadDonorWall(fundId: String) {
        val seq = ++donorWallSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDonorWallLoading = true,
                    donorWallError = null,
                )
            }
            val result = repository.fetchDonorWall(fundId)
            if (seq != donorWallSeq) return@launch

            result.fold(
                onSuccess = { entries ->
                    _uiState.update {
                        it.copy(
                            isDonorWallLoading = false,
                            donorWall = entries,
                            donorWallError = null,
                            hasLoadedDonorWall = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isDonorWallLoading = false,
                            donorWallError = formatCleanSupabaseError(error),
                            hasLoadedDonorWall = true,
                        )
                    }
                },
            )
        }
    }

    // --- Pledge form mutations ---

    fun onAmountChanged(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' }
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    amountInput = filtered,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun onPaidOnSelected(isoDate: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    paidOnIso = isoDate,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun onUtrChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    utrInput = value,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun onPanChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    panInput = value,
                    validationError = null,
                    submitError = null,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun onShowNameChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    showName = enabled,
                    showAmount = if (enabled) state.form.showAmount else false,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun onShowAmountChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    showAmount = if (state.form.showName) enabled else false,
                    submitSuccess = false,
                ),
            )
        }
    }

    fun submitPledge(strings: AppStrings) {
        val state = _uiState.value
        val fundId = state.stats?.fundId?.takeIf { it.isNotBlank() } ?: return
        val form = state.form
        if (form.isSubmitting) return

        val amount = form.amountInput.trim().toDoubleOrNull()
        if (amount == null || amount < 1.0) {
            setFormValidationError(strings.trustDonateErrAmount)
            return
        }
        if (isFutureIsoDate(form.paidOnIso)) {
            setFormValidationError(strings.trustDonateErrDate)
            return
        }
        val normalizedUtr = normalizeUtr(form.utrInput)
        if (!isValidUtr(normalizedUtr)) {
            setFormValidationError(strings.trustDonateErrUtr)
            return
        }
        val normalizedPan = normalizePan(form.panInput)
        if (!isValidOptionalPan(normalizedPan)) {
            setFormValidationError(strings.trustDonateErrPan)
            return
        }

        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    form = current.form.copy(
                        utrInput = normalizedUtr,
                        panInput = normalizedPan,
                        isSubmitting = true,
                        validationError = null,
                        submitError = null,
                        submitSuccess = false,
                    ),
                )
            }

            val result = repository.submitPledge(
                SubmitPledgeParams(
                    fundId = fundId,
                    amount = amount,
                    paidOnIso = form.paidOnIso,
                    utr = normalizedUtr,
                    pan = normalizedPan,
                    showName = form.showName,
                    showAmount = form.showName && form.showAmount,
                ),
            )

            result.fold(
                onSuccess = {
                    _uiState.update { current ->
                        current.copy(
                            form = DonatePledgeFormState(
                                paidOnIso = todayLocalIsoDate(),
                                submitSuccess = true,
                            ),
                        )
                    }
                    loadMyDonations()
                    loadEducationStats()
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            form = current.form.copy(
                                isSubmitting = false,
                                submitError = formatCleanSupabaseError(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun withdrawPledge(pledgeId: String) {
        if (_uiState.value.withdrawingPledgeId != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    withdrawingPledgeId = pledgeId,
                    withdrawError = null,
                )
            }
            val result = repository.withdrawPledge(pledgeId)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(withdrawingPledgeId = null, withdrawError = null) }
                    loadMyDonations()
                    loadEducationStats()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            withdrawingPledgeId = null,
                            withdrawError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    private fun setFormValidationError(message: String) {
        _uiState.update { current ->
            current.copy(
                form = current.form.copy(
                    validationError = message,
                    submitError = null,
                    submitSuccess = false,
                ),
            )
        }
    }
}
