package com.example.feature.synnera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SynneraPlacementViewModel(
    private val repository: SynneraRepository = SynneraRepository(),
) : ViewModel() {

    private val _directoryBanner = MutableStateFlow<SynneraPlacement?>(null)
    val directoryBanner: StateFlow<SynneraPlacement?> = _directoryBanner.asStateFlow()

    private val _businessSponsored = MutableStateFlow<SynneraPlacement?>(null)
    val businessSponsored: StateFlow<SynneraPlacement?> = _businessSponsored.asStateFlow()

    private var loadedDirectoryLang: AppLanguage? = null
    private var loadedBusinessLang: AppLanguage? = null
    private var directoryJob: Job? = null
    private var businessJob: Job? = null

    private val recordedImpressions = mutableSetOf<String>()

    fun ensureDirectoryBannerLoaded(language: AppLanguage) {
        if (loadedDirectoryLang == language && directoryJob?.isActive != true) return
        loadedDirectoryLang = language
        directoryJob?.cancel()
        directoryJob = viewModelScope.launch {
            val placement = repository.getPublicPlacement(
                placementKey = SynneraRepository.PLACEMENT_DIRECTORY_BANNER,
                language = language,
            )
            _directoryBanner.value = placement
        }
    }

    fun ensureBusinessSponsoredLoaded(language: AppLanguage) {
        if (loadedBusinessLang == language && businessJob?.isActive != true) return
        loadedBusinessLang = language
        businessJob?.cancel()
        businessJob = viewModelScope.launch {
            val placement = repository.getPublicPlacement(
                placementKey = SynneraRepository.PLACEMENT_BUSINESS_SPONSORED,
                language = language,
            )
            _businessSponsored.value = placement
        }
    }

    fun recordImpressionOnce(
        placement: SynneraPlacement,
        fallbackPlacementKey: String,
        language: AppLanguage,
    ) {
        val dedupeKey = "${language.code}|${placement.creativeKey(fallbackPlacementKey)}"
        if (!recordedImpressions.add(dedupeKey)) return

        val resolvedPlacementKey = placement.placementKey?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallbackPlacementKey

        viewModelScope.launch {
            repository.recordCampaignEvent(
                campaignId = placement.campaignId,
                advertisementId = placement.advertisementId,
                eventType = SynneraRepository.EVENT_IMPRESSION,
                placementKey = resolvedPlacementKey,
                language = language,
            )
        }
    }

    fun recordPlacementTap(
        placement: SynneraPlacement,
        fallbackPlacementKey: String,
        language: AppLanguage,
        resolvedDestination: ResolvedSynneraDestination,
    ) {
        val resolvedPlacementKey = placement.placementKey?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallbackPlacementKey

        viewModelScope.launch {
            repository.recordCampaignEvent(
                campaignId = placement.campaignId,
                advertisementId = placement.advertisementId,
                eventType = SynneraRepository.EVENT_CLICK,
                placementKey = resolvedPlacementKey,
                language = language,
            )
            val outboundType = resolvedDestination.outboundType
            if (resolvedDestination.isOutbound && outboundType != null) {
                repository.recordCampaignEvent(
                    campaignId = placement.campaignId,
                    advertisementId = placement.advertisementId,
                    eventType = SynneraRepository.EVENT_OUTBOUND_CLICK,
                    placementKey = resolvedPlacementKey,
                    language = language,
                    metadata = buildJsonObject {
                        put("destination_type", outboundType)
                    },
                )
            }
        }
    }
}

data class SynneraBrandHubUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val hub: SynneraMergedBrandHub? = null,
    val isUnavailable: Boolean = false,
)

class SynneraBrandHubViewModel(
    private val repository: SynneraRepository = SynneraRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SynneraBrandHubUiState())
    val uiState: StateFlow<SynneraBrandHubUiState> = _uiState.asStateFlow()

    private var loadedLanguage: AppLanguage? = null
    private var requestSeq: Long = 0L

    fun ensureLoaded(language: AppLanguage) {
        if (loadedLanguage == language && (_uiState.value.hub != null || _uiState.value.isLoading)) {
            return
        }
        load(language = language, isRefresh = false)
    }

    fun refresh(language: AppLanguage) {
        load(language = language, isRefresh = true)
    }

    private fun load(language: AppLanguage, isRefresh: Boolean) {
        val languageChanged = loadedLanguage != null && loadedLanguage != language
        val seq = ++requestSeq
        loadedLanguage = language
        viewModelScope.launch {
            _uiState.update { current ->
                if (languageChanged) {
                    SynneraBrandHubUiState(
                        isLoading = true,
                        isRefreshing = false,
                        hub = null,
                        isUnavailable = false,
                    )
                } else {
                    current.copy(
                        isLoading = !isRefresh && current.hub == null,
                        isRefreshing = isRefresh,
                        isUnavailable = if (!isRefresh) false else current.isUnavailable,
                    )
                }
            }

            // Fetch website JSON (plus site.gu.json in Gujarati) and database hub concurrently;
            // any source may fail soft.
            val dbDeferred = async { repository.getPublicBrandHub(language) }
            val siteDeferred = async { repository.fetchWebsiteContent() }
            val siteGuDeferred = if (language == AppLanguage.GUJARATI) {
                async { repository.fetchGujaratiWebsiteContent() }
            } else {
                null
            }

            val dbHub = dbDeferred.await()
            val site = siteDeferred.await()
            val siteGu = siteGuDeferred?.await()
            if (seq != requestSeq) return@launch

            val merged = mergeSynneraBrandHub(
                dbHub = dbHub,
                site = site,
                siteGu = siteGu,
                language = language,
            )

            if (merged != null) {
                _uiState.value = SynneraBrandHubUiState(
                    isLoading = false,
                    isRefreshing = false,
                    hub = merged,
                    isUnavailable = false,
                )
            } else {
                _uiState.value = SynneraBrandHubUiState(
                    isLoading = false,
                    isRefreshing = false,
                    hub = null,
                    isUnavailable = true,
                )
            }
        }
    }

    fun recordOfferTap(
        offer: SynneraOfferItem,
        language: AppLanguage,
        resolvedDestination: ResolvedSynneraDestination,
    ) {
        viewModelScope.launch {
            repository.recordCampaignEvent(
                campaignId = offer.campaignId,
                advertisementId = offer.advertisementId,
                eventType = SynneraRepository.EVENT_CLICK,
                placementKey = SynneraRepository.PLACEMENT_BRAND_HUB_OFFERS,
                language = language,
            )
            val outboundType = resolvedDestination.outboundType
            if (resolvedDestination.isOutbound && outboundType != null) {
                repository.recordCampaignEvent(
                    campaignId = offer.campaignId,
                    advertisementId = offer.advertisementId,
                    eventType = SynneraRepository.EVENT_OUTBOUND_CLICK,
                    placementKey = SynneraRepository.PLACEMENT_BRAND_HUB_OFFERS,
                    language = language,
                    metadata = buildJsonObject {
                        put("destination_type", outboundType)
                    },
                )
            }
        }
    }
}
