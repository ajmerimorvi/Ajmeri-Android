package com.example.feature.business

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CopyErrorButton
import com.example.core.ui.FullScreenImageViewer
import com.example.feature.directory.dialIndianMobile
import com.example.feature.directory.openHttpsUrl
import com.example.feature.directory.openWhatsAppIndianMobile
import com.example.feature.directory.shareFamilyText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDetailScreen(
    detailState: BusinessDetailUiState,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onTrackCall: (String) -> Unit,
    onTrackWhatsApp: (String) -> Unit,
    onToggleRecommend: () -> Unit,
    onToggleSave: () -> Unit = {},
    onSubmitReport: (String) -> Unit,
    onResetReportState: () -> Unit,
    modifier: Modifier = Modifier,
    isGuest: Boolean = false,
    onOpenLogin: (() -> Unit)? = null,
    onEditListing: ((String, BusinessListingDetail) -> Unit)? = null,
    onOpenMyBusinesses: (() -> Unit)? = null,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val loadedState = detailState as? BusinessDetailUiState.Loaded
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_business_detail"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.businessDetailTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("business_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    if (loadedState != null) {
                        if (!isGuest) {
                            IconButton(
                                onClick = onToggleSave,
                                enabled = !loadedState.isTogglingSave,
                                modifier = Modifier.testTag("business_detail_save_button"),
                            ) {
                                if (loadedState.isTogglingSave) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = colorScheme.primary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (loadedState.hasSaved) {
                                            Icons.Filled.Bookmark
                                        } else {
                                            Icons.Outlined.BookmarkBorder
                                        },
                                        contentDescription = if (loadedState.hasSaved) {
                                            strings.businessDetailUnsaveCd
                                        } else {
                                            strings.businessDetailSaveCd
                                        },
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                shareFamilyText(
                                    context = context,
                                    text = loadedState.detail.shareText(currentLanguage, strings, loadedState.businessId),
                                    chooserTitle = strings.profileShareLabel,
                                )
                            },
                            modifier = Modifier.testTag("business_detail_top_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.profileShareLabel,
                            )
                        }

                        if (!isGuest) {
                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.testTag("business_detail_more_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = strings.businessMoreOptionsCd,
                                    )
                                }

                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.businessReportMenuItem) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Flag,
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onResetReportState()
                                            showReportDialog = true
                                        },
                                        modifier = Modifier.testTag("business_report_menu_item"),
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                    actionIconContentColor = colorScheme.primary,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (detailState) {
                BusinessDetailUiState.Closed -> Unit

                is BusinessDetailUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                            Text(
                                text = strings.businessDetailLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is BusinessDetailUiState.NotAvailable -> {
                    BusinessStatusView(
                        icon = Icons.Outlined.Storefront,
                        title = strings.businessDetailNotAvailable,
                        message = strings.businessEmptyMessage,
                        actionLabel = null,
                        onAction = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("business_detail_not_available"),
                    )
                }

                is BusinessDetailUiState.Error -> {
                    BusinessStatusView(
                        icon = Icons.Outlined.ErrorOutline,
                        title = strings.businessDetailErrorTitle,
                        message = detailState.message,
                        actionLabel = strings.directoryRetry,
                        onAction = onRetryClick,
                        showCopyError = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is BusinessDetailUiState.Loaded -> {
                    BusinessDetailLoadedContent(
                        state = detailState,
                        currentLanguage = currentLanguage,
                        isGuest = isGuest,
                        onOpenLogin = onOpenLogin,
                        onTrackCall = onTrackCall,
                        onTrackWhatsApp = onTrackWhatsApp,
                        onToggleRecommend = onToggleRecommend,
                        onEditListing = if (isGuest) null else onEditListing,
                        onOpenMyBusinesses = if (isGuest) null else onOpenMyBusinesses,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }

    if (!isGuest && showReportDialog && loadedState != null) {
        ReportBusinessDialog(
            isSubmitting = loadedState.isSubmittingReport,
            errorMessage = loadedState.reportError,
            submitted = loadedState.reportSubmitted,
            onSubmit = onSubmitReport,
            onDismiss = {
                showReportDialog = false
                onResetReportState()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessDetailLoadedContent(
    state: BusinessDetailUiState.Loaded,
    currentLanguage: AppLanguage,
    isGuest: Boolean,
    onOpenLogin: (() -> Unit)?,
    onTrackCall: (String) -> Unit,
    onTrackWhatsApp: (String) -> Unit,
    onToggleRecommend: () -> Unit,
    onEditListing: ((String, BusinessListingDetail) -> Unit)?,
    onOpenMyBusinesses: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val detail = state.detail

    val name = detail.displayName(currentLanguage)
    val categoryWithSub = detail.displayCategoryWithSub(strings)
    val listingTypeLabel = BusinessListingTypeOption.localizedTypeLabel(detail.listingType, strings)
    val description = detail.displayDescription(currentLanguage)
    val photos = detail.safePhotoUrls
    val callDigits = detail.sanitizedCallDigits
    val whatsappDigits = detail.sanitizedWhatsAppDigits
    val mapUrl = detail.publicSafeHttpsMapUrl
    val websiteUrl = detail.safeHttpWebsiteUrl
    val emailAddress = detail.cleanEmail
    var viewerImage by remember(state.businessId) { mutableStateOf<Pair<String, String>?>(null) }

    viewerImage?.let { (url, title) ->
        FullScreenImageViewer(
            imageUrl = url,
            title = title,
            onDismiss = { viewerImage = null },
        )
    }

    val hasAnyBadge = detail.isVerified == true ||
        detail.isEmergency24x7 == true ||
        detail.isHomeBased == true ||
        detail.offersDelivery == true ||
        detail.offersOnline == true

    val infoRows = buildList {
        categoryWithSub?.let { add(BusinessInfoItem(Icons.Outlined.Category, strings.businessDetailCategory, it)) }
        listingTypeLabel?.let {
            add(BusinessInfoItem(Icons.Outlined.BusinessCenter, strings.businessDetailListingType, it))
        }
        detail.formattedPhoneDisplay?.let {
            add(BusinessInfoItem(Icons.Outlined.Phone, strings.businessDetailPhone, it))
        }
        detail.formattedWorkingHours?.let {
            add(BusinessInfoItem(Icons.Outlined.Schedule, strings.businessDetailWorkingHours, it))
        }
        detail.cleanYearEstablished?.let {
            add(BusinessInfoItem(Icons.Outlined.CalendarToday, strings.businessDetailYearEstablished, it))
        }
        detail.publicDisplayAddress(currentLanguage)?.let {
            add(BusinessInfoItem(Icons.Outlined.Home, strings.profileAddress, it))
        }
        detail.displayArea(currentLanguage)?.let {
            add(BusinessInfoItem(Icons.Outlined.LocationOn, strings.profileArea, it))
        }
        detail.displayCity(currentLanguage)?.let {
            add(BusinessInfoItem(Icons.Outlined.LocationCity, strings.businessFilterCityLabel, it))
        }
        detail.cleanPincode?.let {
            add(BusinessInfoItem(Icons.Outlined.PinDrop, strings.businessDetailPincode, it))
        }
        if (websiteUrl != null) {
            add(
                BusinessInfoItem(
                    icon = Icons.Outlined.Language,
                    label = strings.businessDetailWebsite,
                    value = websiteUrl,
                    onClick = { openHttpUrl(context, websiteUrl) },
                ),
            )
        }
        if (emailAddress != null) {
            add(
                BusinessInfoItem(
                    icon = Icons.Outlined.Email,
                    label = strings.businessDetailEmail,
                    value = emailAddress,
                    onClick = { openEmailApp(context, emailAddress) },
                ),
            )
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Optional creation / update status banner
        state.statusBanner?.let { banner ->
            val bannerText = when (banner) {
                BusinessDetailBanner.CREATED_PENDING -> strings.businessCreatedPendingBanner
                BusinessDetailBanner.UPDATED -> strings.businessUpdatedBanner
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_detail_status_banner"),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // Owner Stats & Edit Panel (shown ONLY when get_business_owner_stats returned a non-null object)
        state.ownerStats?.let { stats ->
            BusinessOwnerStatsPanel(
                stats = stats,
                onEditClick = onEditListing?.let { editCallback ->
                    { editCallback(state.businessId, detail) }
                },
                onOpenMyBusinesses = onOpenMyBusinesses,
            )
        }

        state.saveError?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_detail_save_error"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val heroImageUrl = detail.cardImageUrl
                BusinessLogoAvatar(
                    logoUrl = heroImageUrl,
                    initial = detail.avatarInitial(currentLanguage),
                    contentDescription = name,
                    size = 84.dp,
                    modifier = if (!heroImageUrl.isNullOrBlank()) {
                        Modifier.clickable(role = Role.Image) {
                            viewerImage = heroImageUrl to name
                        }
                    } else {
                        Modifier
                    },
                )

                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("business_detail_name"),
                )

                if (categoryWithSub != null) {
                    Text(
                        text = categoryWithSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }

                // Feature badges: Verified, 24x7, Home-based, Delivery, Online
                if (hasAnyBadge) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (detail.isVerified == true) {
                            DetailBadgePill(
                                label = strings.businessBadgeVerified,
                                icon = Icons.Outlined.Verified,
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            )
                        }
                        if (detail.isEmergency24x7 == true) {
                            DetailBadgePill(
                                label = strings.businessBadge24x7,
                                icon = null,
                                containerColor = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                            )
                        }
                        if (detail.isHomeBased == true) {
                            DetailBadgePill(
                                label = strings.businessBadgeHomeBased,
                                icon = Icons.Outlined.HomeWork,
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                            )
                        }
                        if (detail.offersDelivery == true) {
                            DetailBadgePill(
                                label = strings.businessBadgeDelivery,
                                icon = Icons.Outlined.LocalShipping,
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                            )
                        }
                        if (detail.offersOnline == true) {
                            DetailBadgePill(
                                label = strings.businessBadgeOnline,
                                icon = Icons.Outlined.Public,
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                // Call + WhatsApp buttons (shown only when sanitized 10-digit Indian mobile is valid)
                if (callDigits != null || whatsappDigits != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (callDigits != null) {
                            FilledTonalButton(
                                onClick = {
                                    onTrackCall(state.businessId)
                                    dialIndianMobile(context, callDigits)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("business_detail_call_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.profileCall)
                            }
                        }

                        if (whatsappDigits != null) {
                            Button(
                                onClick = {
                                    onTrackWhatsApp(state.businessId)
                                    openWhatsAppIndianMobile(context, whatsappDigits)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("business_detail_whatsapp_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.profileWhatsApp)
                            }
                        }
                    }
                }

                // Recommend toggle button (signed-in) or compact Login prompt (guest)
                if (isGuest) {
                    if (onOpenLogin != null) {
                        OutlinedButton(
                            onClick = onOpenLogin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("business_detail_guest_login_prompt"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.guestLoginToUse)
                        }
                    }
                } else {
                    val recommendLabel = if (state.hasRecommended) {
                        "${strings.businessActionRecommended} (${state.recommendCount})"
                    } else {
                        "${strings.businessActionRecommend} (${state.recommendCount})"
                    }

                    if (state.hasRecommended) {
                        Button(
                            onClick = onToggleRecommend,
                            enabled = !state.isTogglingRecommend,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("business_detail_recommend_button"),
                        ) {
                            if (state.isTogglingRecommend) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.onPrimary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.ThumbUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(recommendLabel)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onToggleRecommend,
                            enabled = !state.isTogglingRecommend,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("business_detail_recommend_button"),
                        ) {
                            if (state.isTogglingRecommend) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.ThumbUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(recommendLabel)
                        }
                    }

                    if (state.recommendError != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = state.recommendError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                            CopyErrorButton(errorText = state.recommendError)
                        }
                    }
                }

                // Open in Maps (only if map_url starts with https://) + Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (mapUrl != null) {
                        FilledTonalButton(
                            onClick = { openHttpsUrl(context, mapUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("business_detail_maps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.profileOpenInMaps)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            shareFamilyText(
                                context = context,
                                text = detail.shareText(currentLanguage, strings, state.businessId),
                                chooserTitle = strings.profileShareLabel,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .then(if (mapUrl != null) Modifier.weight(1f) else Modifier.fillMaxWidth())
                            .height(48.dp)
                            .testTag("business_detail_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileShareLabel)
                    }
                }
            }
        }

        // Horizontal Photo Gallery (when photo_urls has items)
        if (photos.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_detail_photo_gallery"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.businessDetailPhotosTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    itemsIndexed(
                        items = photos,
                        key = { index, url -> "photo_${index}_$url" },
                    ) { index, photoUrl ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(photoUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "$name ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 220.dp, height = 156.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Image) {
                                    viewerImage = photoUrl to "$name ${index + 1}"
                                },
                        )
                    }
                }
            }
        }

        // Description
        if (description != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.businessDetailDescription,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Info Fields (only populated values)
        if (infoRows.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    infoRows.forEachIndexed { index, item ->
                        BusinessInfoRow(item = item)
                        if (index < infoRows.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessOwnerStatsPanel(
    stats: BusinessOwnerStats,
    onEditClick: (() -> Unit)?,
    onOpenMyBusinesses: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val statusLabel = stats.status?.trim()?.lowercase()?.let { raw ->
        when (raw) {
            "live" -> strings.adminBusinessStatusLive
            "pending" -> strings.adminBusinessStatusPending
            "archived" -> strings.adminBusinessStatusArchived
            "rejected" -> strings.adminBusinessStatusRejected
            "draft" -> strings.adminBusinessStatusDraft
            else -> raw.replaceFirstChar { it.uppercase() }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_owner_stats_panel"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, colorScheme.primary),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.businessOwnerPanelTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (statusLabel != null) {
                        DetailBadgePill(
                            label = statusLabel,
                            icon = null,
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        )
                    }
                    if (stats.isVerified == true) {
                        DetailBadgePill(
                            label = strings.businessBadgeVerified,
                            icon = Icons.Outlined.Verified,
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OwnerStatPill(label = strings.businessStatViews, value = stats.viewCount ?: 0)
                OwnerStatPill(label = strings.businessStatWhatsapp, value = stats.whatsappClickCount ?: 0)
                OwnerStatPill(label = strings.businessStatCalls, value = stats.callClickCount ?: 0)
                OwnerStatPill(label = strings.businessStatSaves, value = stats.saveCount ?: 0)
                OwnerStatPill(label = strings.businessStatRecommends, value = stats.recommendCount ?: 0)
            }

            if (onEditClick != null) {
                FilledTonalButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("business_owner_edit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.businessOwnerEditButton)
                }
            }

            if (onOpenMyBusinesses != null) {
                OutlinedButton(
                    onClick = onOpenMyBusinesses,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("business_owner_my_businesses_button"),
                ) {
                    Text(strings.myBusinessesTitle)
                }
            }
        }
    }
}

@Composable
private fun OwnerStatPill(label: String, value: Int) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class BusinessInfoItem(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null,
)

@Composable
private fun BusinessInfoRow(item: BusinessInfoItem) {
    val colorScheme = MaterialTheme.colorScheme
    val rowModifier = if (item.onClick != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = item.onClick)
            .padding(vertical = 2.dp)
    } else {
        Modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = item.value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.onClick != null) colorScheme.primary else colorScheme.onSurface,
            )
        }
        if (item.onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(18.dp),
            )
        }
    }
}

@Composable
private fun DetailBadgePill(
    label: String,
    icon: ImageVector?,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun ReportBusinessDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    submitted: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var reason by rememberSaveable { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val trimmedLength = reason.trim().length
    val isReasonValid = trimmedLength >= BusinessViewModel.MIN_REPORT_REASON_LENGTH

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        modifier = Modifier.testTag("business_report_dialog"),
        title = { Text(strings.businessReportDialogTitle) },
        text = {
            if (submitted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("business_report_thank_you"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = strings.businessReportThankYou,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        enabled = !isSubmitting,
                        label = { Text(strings.businessReportReasonLabel) },
                        placeholder = { Text(strings.businessReportReasonPlaceholder) },
                        isError = attemptedSubmit && !isReasonValid,
                        supportingText = {
                            if (attemptedSubmit && !isReasonValid) {
                                Text(strings.businessReportMinCharsError)
                            } else {
                                Text("$trimmedLength / ${BusinessViewModel.MIN_REPORT_REASON_LENGTH}+")
                            }
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("business_report_reason_input"),
                    )

                    if (errorMessage != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                            )
                            CopyErrorButton(errorText = errorMessage)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submitted) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("business_report_done_button"),
                ) {
                    Text(strings.profileBackCd)
                }
            } else {
                Button(
                    onClick = {
                        attemptedSubmit = true
                        if (isReasonValid) {
                            onSubmit(reason)
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("business_report_submit_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(strings.businessReportSubmit)
                }
            }
        },
        dismissButton = {
            if (!submitted) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("business_report_cancel_button"),
                ) {
                    Text(strings.businessReportCancel)
                }
            }
        },
    )
}

private fun openHttpUrl(context: Context, url: String) {
    val trimmed = url.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
    runCatching { context.startActivity(intent) }
}

private fun openEmailApp(context: Context, email: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email)}"))
    runCatching { context.startActivity(intent) }
}
