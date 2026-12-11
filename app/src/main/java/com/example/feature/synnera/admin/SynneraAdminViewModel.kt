package com.example.feature.synnera.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class QuickAdFormInput(
    val existingCampaign: SynneraAdminCampaign? = null,
    val existingAd: SynneraAdminAd? = null,
    val titleGu: String,
    val titleEn: String,
    val bodyGu: String,
    val bodyEn: String,
    val ctaLabelGu: String,
    val ctaLabelEn: String,
    val imageUrl: String,
    val destinationType: SynneraDestinationType,
    val destinationValue: String,
    val placements: Set<SynneraPlacementOption>,
    val endDateIso: String,
    val showNow: Boolean,
)

data class CampaignFormInput(
    val existingId: String? = null,
    val slug: String,
    val name: String,
    val status: SynneraCampaignStatus,
    val startsAtIso: String?,
    val endsAtIso: String?,
    val priority: Int,
    val placements: List<String>,
    val isEnabled: Boolean,
)

data class AdFormInput(
    val existingId: String? = null,
    val campaignId: String,
    val format: SynneraAdFormat,
    val titleGu: String,
    val titleEn: String,
    val bodyGu: String,
    val bodyEn: String,
    val ctaLabelGu: String,
    val ctaLabelEn: String,
    val imageUrl: String,
    val imageAltGu: String,
    val imageAltEn: String,
    val destinationType: SynneraDestinationType,
    val destinationValue: String,
    val sortOrder: Int,
    val isEnabled: Boolean,
)

data class ProductFormInput(
    val existingId: String? = null,
    val slug: String,
    val nameEn: String,
    val nameGu: String,
    val category: String,
    val descriptionGu: String,
    val descriptionEn: String,
    val primaryImageUrl: String,
    val productUrl: String,
    val status: SynneraProductStatus,
    val sortOrder: Int,
    val isEnabled: Boolean,
    val specRows: List<Pair<String, String>>,
)

data class DesignFormInput(
    val existingId: String? = null,
    val imageUrl: String,
    val titleGu: String,
    val titleEn: String,
    val captionGu: String,
    val captionEn: String,
    val category: String,
    val imageAltGu: String,
    val imageAltEn: String,
    val status: SynneraProductStatus,
    val sortOrder: Int,
    val isEnabled: Boolean,
)

data class BrochureFormInput(
    val existingId: String? = null,
    val titleEn: String,
    val titleGu: String,
    val descriptionGu: String,
    val descriptionEn: String,
    val language: SynneraBrochureLanguage,
    val fileUrl: String,
    val status: SynneraProductStatus,
    val sortOrder: Int,
    val isEnabled: Boolean,
)

data class EducationFormInput(
    val existingId: String? = null,
    val slug: String,
    val titleEn: String,
    val titleGu: String,
    val bodyGu: String,
    val bodyEn: String,
    val status: SynneraProductStatus,
    val sortOrder: Int,
    val isEnabled: Boolean,
)

data class SynneraAdminUiState(
    val selectedTab: SynneraAdminTab = SynneraAdminTab.QUICK_AD,
    val bannerMessage: String? = null,
    val actionBusy: Boolean = false,
    val actionError: String? = null,
    // Quick Ad tab
    val quickAdsLoading: Boolean = false,
    val quickAdsLoaded: Boolean = false,
    val quickAds: List<QuickAdItem> = emptyList(),
    val quickAdsError: String? = null,
    // Campaigns tab
    val campaignStatusFilter: SynneraCampaignStatus? = null,
    val campaignsLoading: Boolean = false,
    val campaignsLoaded: Boolean = false,
    val allCampaigns: List<SynneraAdminCampaign> = emptyList(),
    val filteredCampaigns: List<SynneraAdminCampaign> = emptyList(),
    val campaignsError: String? = null,
    // Ads tab
    val selectedAdsCampaignId: String? = null,
    val adsLoading: Boolean = false,
    val adsLoadedForCampaignId: String? = null,
    val ads: List<SynneraAdminAd> = emptyList(),
    val adsError: String? = null,
    // Products tab
    val productsLoading: Boolean = false,
    val productsLoaded: Boolean = false,
    val products: List<SynneraAdminProduct> = emptyList(),
    val productsError: String? = null,
    // Placements tab
    val placementsLoading: Boolean = false,
    val placementsLoaded: Boolean = false,
    val placements: List<SynneraPlacementSetting> = emptyList(),
    val placementsError: String? = null,
    // Analytics tab
    val analyticsCampaignId: String? = null,
    val analyticsFromDate: String = "",
    val analyticsToDate: String = "",
    val analyticsLoading: Boolean = false,
    val analyticsLoaded: Boolean = false,
    val analyticsView: SynneraAnalyticsView = SynneraAnalyticsView.Empty,
    val analyticsError: String? = null,
    // Designs tab (Part C)
    val designsLoading: Boolean = false,
    val designsLoaded: Boolean = false,
    val designs: List<SynneraAdminDesign> = emptyList(),
    val designsError: String? = null,
    // Brochures tab (Part C)
    val brochuresLoading: Boolean = false,
    val brochuresLoaded: Boolean = false,
    val brochures: List<SynneraAdminBrochure> = emptyList(),
    val brochuresError: String? = null,
    // Education tab (Part C)
    val educationLoading: Boolean = false,
    val educationLoaded: Boolean = false,
    val educationArticles: List<SynneraAdminEducation> = emptyList(),
    val educationError: String? = null,
    // Brand settings tab (Part C)
    val brandLoading: Boolean = false,
    val brandLoaded: Boolean = false,
    val brandSettings: Map<String, SynneraBrandSettingRow> = emptyMap(),
    val brandError: String? = null,
    val brandSavingKey: String? = null,
    val brandSavedKeys: Set<String> = emptySet(),
    val brandCardErrors: Map<String, String> = emptyMap(),
)

class SynneraAdminViewModel(
    private val repository: SynneraAdminRepository = SynneraAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SynneraAdminUiState())
    val uiState: StateFlow<SynneraAdminUiState> = _uiState.asStateFlow()

    init {
        loadQuickAds()
    }

    fun selectTab(tab: SynneraAdminTab) {
        _uiState.update { it.copy(selectedTab = tab, actionError = null) }
        val state = _uiState.value
        when (tab) {
            SynneraAdminTab.QUICK_AD -> if (!state.quickAdsLoaded && !state.quickAdsLoading) loadQuickAds()
            SynneraAdminTab.CAMPAIGNS -> if (!state.campaignsLoaded && !state.campaignsLoading) loadCampaigns()
            SynneraAdminTab.ADS -> ensureCampaignsAndLoadAds()
            SynneraAdminTab.PRODUCTS -> if (!state.productsLoaded && !state.productsLoading) loadProducts()
            SynneraAdminTab.PLACEMENTS -> if (!state.placementsLoaded && !state.placementsLoading) loadPlacements()
            SynneraAdminTab.ANALYTICS -> {
                if (!state.campaignsLoaded && !state.campaignsLoading) loadCampaigns()
                if (!state.analyticsLoaded && !state.analyticsLoading) loadAnalytics()
            }
            SynneraAdminTab.DESIGNS -> if (!state.designsLoaded && !state.designsLoading) loadDesigns()
            SynneraAdminTab.BROCHURES -> if (!state.brochuresLoaded && !state.brochuresLoading) loadBrochures()
            SynneraAdminTab.EDUCATION -> if (!state.educationLoaded && !state.educationLoading) loadEducation()
            SynneraAdminTab.BRAND -> if (!state.brandLoaded && !state.brandLoading) loadBrandSettings()
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, actionError = null) }
    }

    // ---- 1. QUICK AD TAB ----

    fun loadQuickAds() {
        viewModelScope.launch {
            _uiState.update { it.copy(quickAdsLoading = true, quickAdsError = null) }
            repository.listCampaigns(status = null, limit = 50, offset = 0).fold(
                onSuccess = { campaigns ->
                    val quickCampaigns = campaigns.filter { it.isQuickAd }
                    val quickItems = coroutineScope {
                        quickCampaigns.map { camp ->
                            async {
                                val firstAd = repository.listAdvertisements(camp.id)
                                    .getOrNull()
                                    ?.firstOrNull()
                                QuickAdItem(campaign = camp, primaryAd = firstAd)
                            }
                        }.awaitAll()
                    }
                    _uiState.update { state ->
                        val nextSelectedAdsId = state.selectedAdsCampaignId
                            ?.takeIf { sel -> campaigns.any { it.id == sel } }
                            ?: campaigns.firstOrNull()?.id
                        state.copy(
                            quickAdsLoading = false,
                            quickAdsLoaded = true,
                            quickAds = quickItems,
                            quickAdsError = null,
                            allCampaigns = campaigns,
                            campaignsLoaded = true,
                            filteredCampaigns = filterCampaignList(campaigns, state.campaignStatusFilter),
                            selectedAdsCampaignId = nextSelectedAdsId,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            quickAdsLoading = false,
                            quickAdsLoaded = true,
                            quickAdsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveQuickAd(
        input: QuickAdFormInput,
        currentLanguage: AppLanguage,
        strings: AppStrings,
        onComplete: (validationOrServerError: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return

        val titleGu = input.titleGu.trim()
        val titleEn = input.titleEn.trim()
        if (titleGu.isEmpty() && titleEn.isEmpty()) {
            onComplete(strings.synneraErrTitleRequired, false)
            return
        }
        if (input.placements.isEmpty()) {
            onComplete(strings.synneraErrPlacementRequired, false)
            return
        }
        if (!isValidSynneraImageUrl(input.imageUrl)) {
            onComplete(strings.synneraErrImageLinkInvalid, false)
            return
        }
        val destCheck = validateSynneraDestination(input.destinationType, input.destinationValue)
        if (destCheck is DestinationValidationResult.Invalid) {
            onComplete(destCheck.errorMessage(strings), false)
            return
        }
        val normalizedDestValue = (destCheck as DestinationValidationResult.Valid).normalizedValue

        val endsAtIso: String? = if (input.endDateIso.isNotBlank()) {
            val endIso = localDateToEndOfDayIsoOffset(input.endDateIso)
            val endMillis = parseIsoTimestampToEpochMillis(endIso)
            if (endIso == null || endMillis == null || endMillis <= System.currentTimeMillis()) {
                onComplete(strings.synneraErrEndMustBeFuture, false)
                return
            }
            endIso
        } else {
            null
        }

        val campaignName = when (currentLanguage) {
            AppLanguage.GUJARATI -> titleGu.ifEmpty { titleEn }
            AppLanguage.ENGLISH -> titleEn.ifEmpty { titleGu }
        }
        val placementKeys = input.placements.map { it.dbValue }
        val imageUrlClean = input.imageUrl.trim().takeIf { it.isNotEmpty() }
        val adFormat = if (imageUrlClean != null) SynneraAdFormat.IMAGE.dbValue else SynneraAdFormat.TEXT.dbValue

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            try {
                val existingCampaign = input.existingCampaign
                if (existingCampaign == null) {
                    // Exact 5-step Quick Ad creation sequence
                    val slug = generateQuickAdSlug()
                    val createdId = repository.saveCampaign(
                        id = null,
                        slug = slug,
                        name = campaignName,
                        status = SynneraCampaignStatus.DRAFT.dbValue,
                        startsAt = null,
                        endsAt = endsAtIso,
                        priority = 100,
                        placements = placementKeys,
                        isEnabled = true,
                        reviewNote = null,
                    ).getOrThrow()

                    repository.transitionCampaign(
                        id = createdId,
                        action = SynneraCampaignAction.APPROVE.rpcValue,
                        reason = null,
                    ).getOrThrow()

                    repository.transitionCampaign(
                        id = createdId,
                        action = SynneraCampaignAction.PUBLISH.rpcValue,
                        reason = null,
                    ).getOrThrow()

                    if (!input.showNow) {
                        repository.saveCampaign(
                            id = createdId,
                            slug = slug,
                            name = campaignName,
                            status = SynneraCampaignStatus.PUBLISHED.dbValue,
                            startsAt = null,
                            endsAt = endsAtIso,
                            priority = 100,
                            placements = placementKeys,
                            isEnabled = false,
                            reviewNote = null,
                        ).getOrThrow()
                    }

                    repository.saveAdvertisement(
                        id = null,
                        campaignId = createdId,
                        format = adFormat,
                        titleGu = titleGu.ifEmpty { null },
                        titleEn = titleEn.ifEmpty { null },
                        bodyGu = input.bodyGu.trim().ifEmpty { null },
                        bodyEn = input.bodyEn.trim().ifEmpty { null },
                        ctaLabelGu = input.ctaLabelGu.trim().ifEmpty { null },
                        ctaLabelEn = input.ctaLabelEn.trim().ifEmpty { null },
                        imageUrl = imageUrlClean,
                        imageAltGu = titleGu.ifEmpty { null },
                        imageAltEn = titleEn.ifEmpty { null },
                        destinationType = input.destinationType.dbValue,
                        destinationValue = normalizedDestValue,
                        productId = null,
                        brochureId = null,
                        sortOrder = 100,
                        isEnabled = true,
                    ).getOrThrow()
                } else {
                    // Edit existing Quick Ad
                    repository.saveCampaign(
                        id = existingCampaign.id,
                        slug = existingCampaign.slug.orEmpty(),
                        name = campaignName,
                        status = SynneraCampaignStatus.PUBLISHED.dbValue,
                        startsAt = existingCampaign.startsAt,
                        endsAt = endsAtIso,
                        priority = existingCampaign.priority ?: 100,
                        placements = placementKeys,
                        isEnabled = input.showNow,
                        reviewNote = null,
                    ).getOrThrow()

                    repository.saveAdvertisement(
                        id = input.existingAd?.id?.takeIf { it.isNotBlank() },
                        campaignId = existingCampaign.id,
                        format = adFormat,
                        titleGu = titleGu.ifEmpty { null },
                        titleEn = titleEn.ifEmpty { null },
                        bodyGu = input.bodyGu.trim().ifEmpty { null },
                        bodyEn = input.bodyEn.trim().ifEmpty { null },
                        ctaLabelGu = input.ctaLabelGu.trim().ifEmpty { null },
                        ctaLabelEn = input.ctaLabelEn.trim().ifEmpty { null },
                        imageUrl = imageUrlClean,
                        imageAltGu = titleGu.ifEmpty { null },
                        imageAltEn = titleEn.ifEmpty { null },
                        destinationType = input.destinationType.dbValue,
                        destinationValue = normalizedDestValue,
                        productId = null,
                        brochureId = null,
                        sortOrder = input.existingAd?.sortOrder ?: 100,
                        isEnabled = true,
                    ).getOrThrow()
                }

                val banner = if (input.showNow) strings.synneraQuickAdSavedLive else strings.synneraQuickAdSavedOff
                _uiState.update { it.copy(actionBusy = false, bannerMessage = banner, actionError = null) }
                onComplete(null, true)
                loadQuickAds()
            } catch (t: Throwable) {
                val clean = formatCleanSupabaseError(t)
                _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                onComplete(clean, false)
            }
        }
    }

    fun toggleQuickAdEnabled(item: QuickAdItem, enabled: Boolean, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        val camp = item.campaign
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveCampaign(
                id = camp.id,
                slug = camp.slug.orEmpty(),
                name = camp.name.orEmpty(),
                status = SynneraCampaignStatus.PUBLISHED.dbValue,
                startsAt = camp.startsAt,
                endsAt = camp.endsAt,
                priority = camp.priority ?: 100,
                placements = camp.cleanPlacements,
                isEnabled = enabled,
                reviewNote = null,
            ).fold(
                onSuccess = {
                    val banner = if (enabled) strings.synneraQuickAdSavedLive else strings.synneraQuickAdSavedOff
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = banner) }
                    loadQuickAds()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    fun archiveQuickAd(campaignId: String, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.transitionCampaign(
                id = campaignId,
                action = SynneraCampaignAction.ARCHIVE.rpcValue,
                reason = null,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadQuickAds()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    // ---- 2. CAMPAIGNS TAB ----

    fun selectCampaignStatusFilter(status: SynneraCampaignStatus?) {
        _uiState.update { state ->
            state.copy(
                campaignStatusFilter = status,
                filteredCampaigns = filterCampaignList(state.allCampaigns, status),
            )
        }
        loadCampaigns(statusFilter = status)
    }

    fun loadCampaigns(statusFilter: SynneraCampaignStatus? = _uiState.value.campaignStatusFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(campaignsLoading = true, campaignsError = null) }
            val allResult = repository.listCampaigns(status = null, limit = 50, offset = 0)
            val filteredResult = if (statusFilter == null) {
                allResult
            } else {
                repository.listCampaigns(status = statusFilter.dbValue, limit = 50, offset = 0)
            }

            filteredResult.fold(
                onSuccess = { filteredList ->
                    val allList = allResult.getOrDefault(filteredList)
                    _uiState.update { state ->
                        val nextSelectedAdsId = state.selectedAdsCampaignId
                            ?.takeIf { sel -> allList.any { it.id == sel } }
                            ?: allList.firstOrNull()?.id
                        state.copy(
                            campaignsLoading = false,
                            campaignsLoaded = true,
                            allCampaigns = allList,
                            filteredCampaigns = filteredList,
                            campaignsError = null,
                            selectedAdsCampaignId = nextSelectedAdsId,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            campaignsLoading = false,
                            campaignsLoaded = true,
                            campaignsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveCampaign(
        input: CampaignFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidSynneraSlug(input.slug)) {
            onComplete(strings.synneraErrSlugInvalid, false)
            return
        }
        if (input.name.trim().isEmpty()) {
            onComplete(strings.synneraErrNameRequired, false)
            return
        }
        if (input.placements.isEmpty()) {
            onComplete(strings.synneraErrPlacementRequired, false)
            return
        }
        val startMillis = parseIsoTimestampToEpochMillis(input.startsAtIso)
        val endMillis = parseIsoTimestampToEpochMillis(input.endsAtIso)
        if (startMillis != null && endMillis != null && endMillis <= startMillis) {
            onComplete(strings.synneraErrEndBeforeStart, false)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveCampaign(
                id = input.existingId,
                slug = input.slug,
                name = input.name,
                status = input.status.dbValue,
                startsAt = input.startsAtIso,
                endsAt = input.endsAtIso,
                priority = input.priority,
                placements = input.placements,
                isEnabled = input.isEnabled,
                reviewNote = null,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadCampaigns()
                    if (_uiState.value.quickAdsLoaded) loadQuickAds()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    fun transitionCampaign(
        campaignId: String,
        action: SynneraCampaignAction,
        reason: String?,
        strings: AppStrings,
    ) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.transitionCampaign(
                id = campaignId,
                action = action.rpcValue,
                reason = reason?.trim()?.takeIf { it.isNotEmpty() },
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadCampaigns()
                    if (_uiState.value.quickAdsLoaded) loadQuickAds()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    fun openAdsForCampaign(campaignId: String) {
        _uiState.update {
            it.copy(
                selectedTab = SynneraAdminTab.ADS,
                selectedAdsCampaignId = campaignId,
                actionError = null,
            )
        }
        loadAdsForCampaign(campaignId)
    }

    // ---- 3. ADS TAB ----

    private fun ensureCampaignsAndLoadAds() {
        val state = _uiState.value
        val existingId = state.selectedAdsCampaignId
        if (!state.campaignsLoaded) {
            viewModelScope.launch {
                _uiState.update { it.copy(adsLoading = true, adsError = null) }
                repository.listCampaigns(status = null, limit = 50, offset = 0).fold(
                    onSuccess = { list ->
                        val targetId = existingId?.takeIf { sel -> list.any { it.id == sel } }
                            ?: list.firstOrNull()?.id
                        _uiState.update {
                            it.copy(
                                allCampaigns = list,
                                campaignsLoaded = true,
                                filteredCampaigns = filterCampaignList(list, it.campaignStatusFilter),
                                selectedAdsCampaignId = targetId,
                            )
                        }
                        if (targetId != null) {
                            loadAdsForCampaign(targetId)
                        } else {
                            _uiState.update { it.copy(adsLoading = false, ads = emptyList()) }
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { it.copy(adsLoading = false, adsError = formatCleanSupabaseError(error)) }
                    },
                )
            }
        } else if (existingId != null && state.adsLoadedForCampaignId != existingId) {
            loadAdsForCampaign(existingId)
        }
    }

    fun selectAdsCampaign(campaignId: String) {
        _uiState.update { it.copy(selectedAdsCampaignId = campaignId, adsError = null) }
        loadAdsForCampaign(campaignId)
    }

    fun loadAdsForCampaign(campaignId: String? = _uiState.value.selectedAdsCampaignId) {
        if (campaignId.isNullOrBlank()) {
            _uiState.update { it.copy(adsLoading = false, ads = emptyList(), adsError = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adsLoading = true, adsError = null) }
            repository.listAdvertisements(campaignId).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            adsLoading = false,
                            adsLoadedForCampaignId = campaignId,
                            ads = list,
                            adsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            adsLoading = false,
                            adsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveAd(
        input: AdFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (input.titleGu.trim().isEmpty() && input.titleEn.trim().isEmpty()) {
            onComplete(strings.synneraErrTitleRequired, false)
            return
        }
        if (!isValidSynneraImageUrl(input.imageUrl)) {
            onComplete(strings.synneraErrImageLinkInvalid, false)
            return
        }
        val destCheck = validateSynneraDestination(input.destinationType, input.destinationValue)
        if (destCheck is DestinationValidationResult.Invalid) {
            onComplete(destCheck.errorMessage(strings), false)
            return
        }
        val normalizedDest = (destCheck as DestinationValidationResult.Valid).normalizedValue

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveAdvertisement(
                id = input.existingId,
                campaignId = input.campaignId,
                format = input.format.dbValue,
                titleGu = input.titleGu.trim().ifEmpty { null },
                titleEn = input.titleEn.trim().ifEmpty { null },
                bodyGu = input.bodyGu.trim().ifEmpty { null },
                bodyEn = input.bodyEn.trim().ifEmpty { null },
                ctaLabelGu = input.ctaLabelGu.trim().ifEmpty { null },
                ctaLabelEn = input.ctaLabelEn.trim().ifEmpty { null },
                imageUrl = input.imageUrl.trim().ifEmpty { null },
                imageAltGu = input.imageAltGu.trim().ifEmpty { null },
                imageAltEn = input.imageAltEn.trim().ifEmpty { null },
                destinationType = input.destinationType.dbValue,
                destinationValue = normalizedDest,
                productId = null,
                brochureId = null,
                sortOrder = input.sortOrder,
                isEnabled = input.isEnabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadAdsForCampaign(input.campaignId)
                    if (_uiState.value.quickAdsLoaded) loadQuickAds()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    // ---- 4. PRODUCTS TAB (Part B) ----

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(productsLoading = true, productsError = null) }
            repository.listProducts().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            productsLoading = false,
                            productsLoaded = true,
                            products = list,
                            productsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            productsLoading = false,
                            productsLoaded = true,
                            productsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveProduct(
        input: ProductFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidSynneraSlug(input.slug)) {
            onComplete(strings.synneraErrSlugInvalid, false)
            return
        }
        if (input.nameEn.trim().isEmpty()) {
            onComplete(strings.synneraErrNameRequired, false)
            return
        }
        if (input.category.trim().isEmpty()) {
            onComplete(strings.synneraErrCategoryRequired, false)
            return
        }
        if (!isValidSynneraHttpsUrl(input.primaryImageUrl, allowBlank = true)) {
            onComplete(strings.synneraErrHttpsUrlInvalid, false)
            return
        }
        if (!isValidSynneraHttpsUrl(input.productUrl, allowBlank = true)) {
            onComplete(strings.synneraErrHttpsUrlInvalid, false)
            return
        }

        val specsJson: JsonObject = buildJsonObject {
            input.specRows.forEach { (k, v) ->
                val cleanKey = k.trim()
                val cleanVal = v.trim()
                if (cleanKey.isNotEmpty() && cleanVal.isNotEmpty()) {
                    put(cleanKey, cleanVal)
                }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveProduct(
                id = input.existingId,
                slug = input.slug,
                nameGu = input.nameGu.trim().ifEmpty { null },
                nameEn = input.nameEn.trim(),
                category = input.category.trim(),
                descriptionGu = input.descriptionGu.trim().ifEmpty { null },
                descriptionEn = input.descriptionEn.trim().ifEmpty { null },
                primaryImageUrl = input.primaryImageUrl.trim().ifEmpty { null },
                productUrl = input.productUrl.trim().ifEmpty { null },
                status = input.status.dbValue,
                sortOrder = input.sortOrder,
                isEnabled = input.isEnabled,
                specifications = specsJson,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadProducts()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    fun toggleProductEnabled(product: SynneraAdminProduct, enabled: Boolean, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveProduct(
                id = product.id,
                slug = product.slug.orEmpty(),
                nameGu = product.nameGu,
                nameEn = product.nameEn.orEmpty(),
                category = product.category.orEmpty(),
                descriptionGu = product.descriptionGu,
                descriptionEn = product.descriptionEn,
                primaryImageUrl = product.primaryImageUrl,
                productUrl = product.productUrl,
                status = product.status ?: SynneraProductStatus.DRAFT.dbValue,
                sortOrder = product.sortOrder ?: 100,
                isEnabled = enabled,
                specifications = product.specifications ?: buildJsonObject { },
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadProducts()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    // ---- 5. PLACEMENTS TAB (Part B) ----

    fun loadPlacements() {
        viewModelScope.launch {
            _uiState.update { it.copy(placementsLoading = true, placementsError = null) }
            repository.listPlacementSettings().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            placementsLoading = false,
                            placementsLoaded = true,
                            placements = list,
                            placementsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            placementsLoading = false,
                            placementsLoaded = true,
                            placementsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun savePlacementSetting(
        placementKey: String,
        isEnabled: Boolean,
        sortOrder: Int,
        settings: JsonObject?,
        strings: AppStrings,
        onComplete: ((error: String?, success: Boolean) -> Unit)? = null,
    ) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.savePlacementSettings(
                placementKey = placementKey,
                isEnabled = isEnabled,
                sortOrder = sortOrder,
                settings = settings,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraPlacementSavedBanner) }
                    onComplete?.invoke(null, true)
                    loadPlacements()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete?.invoke(clean, false)
                },
            )
        }
    }

    // ---- 6. ANALYTICS TAB (Part B) ----

    fun setAnalyticsCampaignFilter(campaignId: String?) {
        _uiState.update { it.copy(analyticsCampaignId = campaignId) }
        loadAnalytics()
    }

    fun setAnalyticsFromDate(dateIso: String) {
        _uiState.update { it.copy(analyticsFromDate = dateIso) }
        loadAnalytics()
    }

    fun setAnalyticsToDate(dateIso: String) {
        _uiState.update { it.copy(analyticsToDate = dateIso) }
        loadAnalytics()
    }

    fun loadAnalytics() {
        val state = _uiState.value
        val fromIso = state.analyticsFromDate.takeIf { it.isNotBlank() }?.let { localDateToStartOfDayIsoOffset(it) }
        val toIso = state.analyticsToDate.takeIf { it.isNotBlank() }?.let { localDateToEndOfDayIsoOffset(it) }

        viewModelScope.launch {
            _uiState.update { it.copy(analyticsLoading = true, analyticsError = null) }
            repository.getCampaignAnalytics(
                campaignId = state.analyticsCampaignId,
                fromIso = fromIso,
                toIso = toIso,
            ).fold(
                onSuccess = { root ->
                    _uiState.update {
                        it.copy(
                            analyticsLoading = false,
                            analyticsLoaded = true,
                            analyticsView = parseAnalyticsAggregates(root),
                            analyticsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            analyticsLoading = false,
                            analyticsLoaded = true,
                            analyticsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    private fun filterCampaignList(
        list: List<SynneraAdminCampaign>,
        status: SynneraCampaignStatus?,
    ): List<SynneraAdminCampaign> =
        if (status == null) {
            list
        } else {
            list.filter { it.status?.trim().equals(status.dbValue, ignoreCase = true) }
        }

    // ---- 7. DESIGNS TAB (Part C) ----

    fun loadDesigns() {
        viewModelScope.launch {
            _uiState.update { it.copy(designsLoading = true, designsError = null) }
            repository.listDesigns().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            designsLoading = false,
                            designsLoaded = true,
                            designs = list,
                            designsError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            designsLoading = false,
                            designsLoaded = true,
                            designsError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveDesign(
        input: DesignFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidSynneraHttpsUrl(input.imageUrl, allowBlank = false)) {
            onComplete(strings.synneraErrBrandImageUrlRequired, false)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveDesign(
                id = input.existingId,
                titleGu = input.titleGu.trim().ifEmpty { null },
                titleEn = input.titleEn.trim().ifEmpty { null },
                captionGu = input.captionGu.trim().ifEmpty { null },
                captionEn = input.captionEn.trim().ifEmpty { null },
                category = input.category.trim().ifEmpty { null },
                imageUrl = input.imageUrl.trim(),
                imageAltGu = input.imageAltGu.trim().ifEmpty { null },
                imageAltEn = input.imageAltEn.trim().ifEmpty { null },
                status = input.status.dbValue,
                sortOrder = input.sortOrder,
                isEnabled = input.isEnabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadDesigns()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    fun toggleDesignEnabled(design: SynneraAdminDesign, enabled: Boolean, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveDesign(
                id = design.id,
                titleGu = design.titleGu,
                titleEn = design.titleEn,
                captionGu = design.captionGu,
                captionEn = design.captionEn,
                category = design.category,
                imageUrl = design.imageUrl.orEmpty(),
                imageAltGu = design.imageAltGu,
                imageAltEn = design.imageAltEn,
                status = design.status ?: SynneraProductStatus.DRAFT.dbValue,
                sortOrder = design.sortOrder ?: 100,
                isEnabled = enabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadDesigns()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    fun hideDesign(design: SynneraAdminDesign, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveDesign(
                id = design.id,
                titleGu = design.titleGu,
                titleEn = design.titleEn,
                captionGu = design.captionGu,
                captionEn = design.captionEn,
                category = design.category,
                imageUrl = design.imageUrl.orEmpty(),
                imageAltGu = design.imageAltGu,
                imageAltEn = design.imageAltEn,
                status = SynneraProductStatus.DRAFT.dbValue,
                sortOrder = design.sortOrder ?: 100,
                isEnabled = false,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadDesigns()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    // ---- 8. BROCHURES TAB (Part C) ----

    fun loadBrochures() {
        viewModelScope.launch {
            _uiState.update { it.copy(brochuresLoading = true, brochuresError = null) }
            repository.listBrochures().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            brochuresLoading = false,
                            brochuresLoaded = true,
                            brochures = list,
                            brochuresError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            brochuresLoading = false,
                            brochuresLoaded = true,
                            brochuresError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveBrochure(
        input: BrochureFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (input.titleEn.trim().isEmpty()) {
            onComplete(strings.synneraErrTitleEnRequired, false)
            return
        }
        if (!isValidSynneraHttpsUrl(input.fileUrl, allowBlank = false)) {
            onComplete(strings.synneraErrBrochureFileUrlRequired, false)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveBrochure(
                id = input.existingId,
                titleGu = input.titleGu.trim().ifEmpty { null },
                titleEn = input.titleEn.trim(),
                descriptionGu = input.descriptionGu.trim().ifEmpty { null },
                descriptionEn = input.descriptionEn.trim().ifEmpty { null },
                language = input.language.dbValue,
                fileUrl = input.fileUrl.trim(),
                status = input.status.dbValue,
                sortOrder = input.sortOrder,
                isEnabled = input.isEnabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadBrochures()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    fun toggleBrochureEnabled(brochure: SynneraAdminBrochure, enabled: Boolean, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveBrochure(
                id = brochure.id,
                titleGu = brochure.titleGu,
                titleEn = brochure.titleEn.orEmpty(),
                descriptionGu = brochure.descriptionGu,
                descriptionEn = brochure.descriptionEn,
                language = SynneraBrochureLanguage.fromRaw(brochure.language).dbValue,
                fileUrl = brochure.fileUrl.orEmpty(),
                status = brochure.status ?: SynneraProductStatus.DRAFT.dbValue,
                sortOrder = brochure.sortOrder ?: 100,
                isEnabled = enabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadBrochures()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    fun hideBrochure(brochure: SynneraAdminBrochure, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveBrochure(
                id = brochure.id,
                titleGu = brochure.titleGu,
                titleEn = brochure.titleEn.orEmpty(),
                descriptionGu = brochure.descriptionGu,
                descriptionEn = brochure.descriptionEn,
                language = SynneraBrochureLanguage.fromRaw(brochure.language).dbValue,
                fileUrl = brochure.fileUrl.orEmpty(),
                status = SynneraProductStatus.DRAFT.dbValue,
                sortOrder = brochure.sortOrder ?: 100,
                isEnabled = false,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadBrochures()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    // ---- 9. EDUCATION TAB (Part C) ----

    fun loadEducation() {
        viewModelScope.launch {
            _uiState.update { it.copy(educationLoading = true, educationError = null) }
            repository.listEducation().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            educationLoading = false,
                            educationLoaded = true,
                            educationArticles = list,
                            educationError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            educationLoading = false,
                            educationLoaded = true,
                            educationError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun saveEducation(
        input: EducationFormInput,
        strings: AppStrings,
        onComplete: (error: String?, success: Boolean) -> Unit,
    ) {
        if (_uiState.value.actionBusy) return
        if (!isValidSynneraSlug(input.slug)) {
            onComplete(strings.synneraErrSlugInvalid, false)
            return
        }
        if (input.titleEn.trim().isEmpty()) {
            onComplete(strings.synneraErrTitleEnRequired, false)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveEducation(
                id = input.existingId,
                slug = input.slug.trim(),
                titleGu = input.titleGu.trim().ifEmpty { null },
                titleEn = input.titleEn.trim(),
                bodyGu = input.bodyGu.trim().ifEmpty { null },
                bodyEn = input.bodyEn.trim().ifEmpty { null },
                status = input.status.dbValue,
                sortOrder = input.sortOrder,
                isEnabled = input.isEnabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    onComplete(null, true)
                    loadEducation()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { it.copy(actionBusy = false, actionError = clean) }
                    onComplete(clean, false)
                },
            )
        }
    }

    fun toggleEducationEnabled(article: SynneraAdminEducation, enabled: Boolean, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveEducation(
                id = article.id,
                slug = article.slug.orEmpty(),
                titleGu = article.titleGu,
                titleEn = article.titleEn.orEmpty(),
                bodyGu = article.bodyGu,
                bodyEn = article.bodyEn,
                status = article.status ?: SynneraProductStatus.DRAFT.dbValue,
                sortOrder = article.sortOrder ?: 100,
                isEnabled = enabled,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadEducation()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    fun hideEducation(article: SynneraAdminEducation, strings: AppStrings) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, actionError = null, bannerMessage = null) }
            repository.saveEducation(
                id = article.id,
                slug = article.slug.orEmpty(),
                titleGu = article.titleGu,
                titleEn = article.titleEn.orEmpty(),
                bodyGu = article.bodyGu,
                bodyEn = article.bodyEn,
                status = SynneraProductStatus.DRAFT.dbValue,
                sortOrder = article.sortOrder ?: 100,
                isEnabled = false,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(actionBusy = false, bannerMessage = strings.synneraSavedBanner) }
                    loadEducation()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(actionBusy = false, actionError = formatCleanSupabaseError(error)) }
                },
            )
        }
    }

    // ---- 10. BRAND SETTINGS TAB (Part C) ----

    fun loadBrandSettings() {
        viewModelScope.launch {
            _uiState.update { it.copy(brandLoading = true, brandError = null) }
            repository.listBrandSettings().fold(
                onSuccess = { rows ->
                    val map = rows.associateBy { it.settingKey.trim() }
                    _uiState.update {
                        it.copy(
                            brandLoading = false,
                            brandLoaded = true,
                            brandSettings = map,
                            brandError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            brandLoading = false,
                            brandLoaded = true,
                            brandError = formatCleanSupabaseError(error),
                        )
                    }
                },
            )
        }
    }

    fun clearBrandCardFeedback(key: SynneraBrandSettingKey) {
        _uiState.update { state ->
            state.copy(
                brandSavedKeys = state.brandSavedKeys - key.dbKey,
                brandCardErrors = state.brandCardErrors - key.dbKey,
            )
        }
    }

    fun saveBrandSetting(
        key: SynneraBrandSettingKey,
        valueEn: String,
        valueGu: String,
        strings: AppStrings,
    ) {
        if (_uiState.value.brandSavingKey != null) return

        val validationError = validateBrandSettingInput(key, valueEn, valueGu, strings)
        if (validationError != null) {
            _uiState.update { state ->
                state.copy(
                    brandSavedKeys = state.brandSavedKeys - key.dbKey,
                    brandCardErrors = state.brandCardErrors + (key.dbKey to validationError),
                )
            }
            return
        }

        val cleanEn = valueEn.trim().ifEmpty { null }
        val cleanGu = if (key.isBilingual) valueGu.trim().ifEmpty { null } else cleanEn

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    brandSavingKey = key.dbKey,
                    brandSavedKeys = state.brandSavedKeys - key.dbKey,
                    brandCardErrors = state.brandCardErrors - key.dbKey,
                    actionError = null,
                )
            }
            repository.saveBrandSetting(
                settingKey = key.dbKey,
                valueEn = cleanEn,
                valueGu = cleanGu,
            ).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            brandSavingKey = null,
                            brandSavedKeys = state.brandSavedKeys + key.dbKey,
                            brandCardErrors = state.brandCardErrors - key.dbKey,
                        )
                    }
                    loadBrandSettings()
                },
                onFailure = { error ->
                    val clean = formatCleanSupabaseError(error)
                    _uiState.update { state ->
                        state.copy(
                            brandSavingKey = null,
                            brandCardErrors = state.brandCardErrors + (key.dbKey to clean),
                        )
                    }
                },
            )
        }
    }
}
