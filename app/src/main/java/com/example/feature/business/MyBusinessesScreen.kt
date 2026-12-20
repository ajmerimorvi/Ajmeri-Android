package com.example.feature.business

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBusinessesScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onBusinessMutated: () -> Unit = {},
    initialShowEditBanner: Boolean = false,
    onConsumeInitialEditBanner: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MyBusinessesViewModel = viewModel(),
    formViewModel: BusinessFormViewModel = viewModel(key = "my_businesses_form_vm"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showBusinessForm by remember { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<MyBusinessListingItem?>(null) }

    LaunchedEffect(initialShowEditBanner) {
        if (initialShowEditBanner) {
            viewModel.showEditSubmittedBanner()
            viewModel.refresh()
            onConsumeInitialEditBanner()
        }
    }

    if (showBusinessForm) {
        BusinessFormScreen(
            formViewModel = formViewModel,
            currentLanguage = currentLanguage,
            onBackClick = { showBusinessForm = false },
            onSaved = { _, isCreated ->
                showBusinessForm = false
                if (!isCreated) {
                    viewModel.showEditSubmittedBanner()
                }
                viewModel.refresh()
                onBusinessMutated()
            },
            modifier = modifier,
        )
        return
    }

    BackHandler(onBack = onBackClick)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_my_businesses"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.myBusinessesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("my_businesses_title"),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("my_businesses_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier.testTag("my_businesses_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.myBusinessesRefreshCd,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            formViewModel.startCreate()
                            showBusinessForm = true
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("my_businesses_add_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.myBusinessesAddButton,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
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
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
            ) {
                when {
                    uiState.isLoading && uiState.listings.isEmpty() -> {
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
                                    text = strings.businessLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null && uiState.listings.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            CleanErrorBox(
                                message = uiState.errorMessage.orEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { viewModel.load(isRefresh = false) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("my_businesses_retry_button"),
                            ) {
                                Text(strings.directoryRetry)
                            }
                        }
                    }

                    uiState.listings.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (uiState.showEditSubmittedBanner) {
                                EditSubmittedBanner(
                                    text = strings.myBusinessesEditSubmittedBanner,
                                    onDismiss = viewModel::dismissEditSubmittedBanner,
                                    modifier = Modifier.padding(bottom = 20.dp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(52.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.myBusinessesEmpty,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("my_businesses_empty_text"),
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    formViewModel.startCreate()
                                    showBusinessForm = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("my_businesses_empty_add_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.myBusinessesAddButton)
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .testTag("my_businesses_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (uiState.showEditSubmittedBanner) {
                                item(key = "my_businesses_edit_banner") {
                                    EditSubmittedBanner(
                                        text = strings.myBusinessesEditSubmittedBanner,
                                        onDismiss = viewModel::dismissEditSubmittedBanner,
                                    )
                                }
                            }

                            uiState.actionErrorMessage?.let { actionErr ->
                                item(key = "my_businesses_action_error") {
                                    CleanErrorBox(
                                        message = actionErr,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            itemsIndexed(
                                items = uiState.listings,
                                key = { index, item -> item.id ?: "my_biz_$index" },
                            ) { index, item ->
                                val itemId = item.id.orEmpty()
                                val stats = uiState.statsById[itemId]
                                val isHistoryExpanded = itemId in uiState.expandedAuditIds
                                val auditState = uiState.auditById[itemId]
                                val isDeleting = uiState.deletingId == itemId

                                MyBusinessCard(
                                    item = item,
                                    stats = stats,
                                    currentLanguage = currentLanguage,
                                    isHistoryExpanded = isHistoryExpanded,
                                    auditState = auditState,
                                    isDeleting = isDeleting,
                                    onEditClick = {
                                        if (itemId.isNotBlank() && !item.hasPendingEdit) {
                                            formViewModel.startEditFromMyListing(item)
                                            showBusinessForm = true
                                        }
                                    },
                                    onDeleteClick = { deleteConfirmTarget = item },
                                    onToggleHistory = { viewModel.toggleHistory(itemId) },
                                    onRetryHistory = { viewModel.retryHistory(itemId) },
                                    modifier = Modifier.testTag("my_business_card_$index"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteConfirmTarget?.let { target ->
        val targetId = target.id.orEmpty()
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text(strings.myBusinessesDeleteTitle) },
            text = {
                Text(
                    strings.myBusinessesDeleteMessage(target.displayName(currentLanguage)),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmTarget = null
                        if (targetId.isNotBlank()) {
                            viewModel.deleteListing(targetId, onDeleted = onBusinessMutated)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("my_businesses_delete_confirm"),
                ) {
                    Text(strings.myBusinessesDeleteButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteConfirmTarget = null },
                    modifier = Modifier.testTag("my_businesses_delete_cancel"),
                ) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}

@Composable
private fun EditSubmittedBanner(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("my_businesses_edit_submitted_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("my_businesses_dismiss_banner"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.commonClose,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyBusinessCard(
    item: MyBusinessListingItem,
    stats: BusinessOwnerStats?,
    currentLanguage: AppLanguage,
    isHistoryExpanded: Boolean,
    auditState: BusinessAuditLoadState?,
    isDeleting: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleHistory: () -> Unit,
    onRetryHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val name = item.displayName(currentLanguage)
    val subtitle = listOfNotNull(
        item.displayCategory(strings),
        item.displayCity(currentLanguage),
    ).joinToString(" • ")

    val normalizedStatus = item.status?.trim()?.lowercase(Locale.ROOT).orEmpty()
    val (statusLabel, statusBg, statusFg) = when (normalizedStatus) {
        "live" -> Triple(
            strings.myBusinessesStatusLive,
            colorScheme.primaryContainer,
            colorScheme.onPrimaryContainer,
        )
        "pending" -> Triple(
            strings.myBusinessesStatusPending,
            colorScheme.secondaryContainer,
            colorScheme.onSecondaryContainer,
        )
        "rejected" -> Triple(
            strings.myBusinessesStatusRejected,
            colorScheme.errorContainer,
            colorScheme.onErrorContainer,
        )
        "archived" -> Triple(
            strings.myBusinessesStatusArchived,
            colorScheme.surfaceContainerHighest,
            colorScheme.onSurfaceVariant,
        )
        else -> Triple(
            normalizedStatus.ifEmpty { strings.myBusinessesStatusPending }.replaceFirstChar { it.uppercase() },
            colorScheme.surfaceContainerHigh,
            colorScheme.onSurfaceVariant,
        )
    }

    val displayLogo = item.effectiveDisplayLogoUrl
    val displayPhotos = item.effectiveDisplayPhotoUrls
    val allThumbnails = buildList {
        if (displayLogo != null) add(displayLogo)
        addAll(displayPhotos)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Title & category/city
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Status pills & verified badge
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusPill(
                    label = statusLabel,
                    containerColor = statusBg,
                    contentColor = statusFg,
                )
                if (item.hasPendingEdit) {
                    StatusPill(
                        label = strings.myBusinessesEditAwaitingPill,
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                        icon = Icons.Outlined.Info,
                    )
                }
                if (item.isVerified == true) {
                    StatusPill(
                        label = strings.businessBadgeVerified,
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        icon = Icons.Outlined.Verified,
                    )
                }
            }

            // Rejection reason when rejected
            if (normalizedStatus == "rejected" && !item.rejectionReason.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Text(
                        text = "${strings.myBusinessesRejectionReasonLabel}: ${item.rejectionReason.trim()}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Media thumbnails (54.dp rounded 8.dp) — prefers pending logo_url / photo_urls when present
            if (allThumbnails.isNotEmpty() || item.hasPendingMedia) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (allThumbnails.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            allThumbnails.forEachIndexed { idx, url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = if (idx == 0 && displayLogo != null) {
                                        strings.businessFormLogoLabel
                                    } else {
                                        "${strings.businessFormPhotosLabel} ${idx + 1}"
                                    },
                                    contentScale = if (idx == 0 && displayLogo != null) {
                                        ContentScale.Fit
                                    } else {
                                        ContentScale.Crop
                                    },
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colorScheme.surfaceContainerHigh),
                                )
                            }
                        }
                    }
                    if (item.hasPendingMedia) {
                        Text(
                            text = strings.myBusinessesNewMediaCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            // Owner stats row: views, WhatsApp, calls, saves, recommends
            if (stats != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OwnerStatChip(
                        icon = Icons.Outlined.Visibility,
                        label = strings.businessStatViews,
                        count = stats.viewCount ?: 0,
                    )
                    OwnerStatChip(
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        label = strings.businessStatWhatsapp,
                        count = stats.whatsappClickCount ?: 0,
                    )
                    OwnerStatChip(
                        icon = Icons.Outlined.Call,
                        label = strings.businessStatCalls,
                        count = stats.callClickCount ?: 0,
                    )
                    OwnerStatChip(
                        icon = Icons.Outlined.BookmarkBorder,
                        label = strings.businessStatSaves,
                        count = stats.saveCount ?: 0,
                    )
                    OwnerStatChip(
                        icon = Icons.Outlined.ThumbUp,
                        label = strings.businessStatRecommends,
                        count = stats.recommendCount ?: 0,
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            // Action buttons: Edit, History, Delete
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = onEditClick,
                    enabled = !item.hasPendingEdit && !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("my_business_edit_${item.id.orEmpty()}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (item.hasPendingEdit) {
                            strings.myBusinessesStatusPending
                        } else {
                            strings.myBusinessesEditButton
                        },
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onToggleHistory,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("my_business_history_${item.id.orEmpty()}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.myBusinessesHistoryButton, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colorScheme.error,
                    ),
                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("my_business_delete_${item.id.orEmpty()}"),
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.error,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.myBusinessesDeleteButton, maxLines = 1)
                }
            }

            // Expandable inline History panel
            if (isHistoryExpanded) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_business_history_panel_${item.id.orEmpty()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.myBusinessesHistoryButton,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                        when (auditState) {
                            null, is BusinessAuditLoadState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        text = strings.businessLoading,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            is BusinessAuditLoadState.Error -> {
                                CleanErrorBox(message = auditState.message)
                                TextButton(onClick = onRetryHistory) {
                                    Text(strings.directoryRetry)
                                }
                            }

                            is BusinessAuditLoadState.Loaded -> {
                                if (auditState.items.isEmpty()) {
                                    Text(
                                        text = strings.myBusinessesHistoryEmpty,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    auditState.items.forEachIndexed { idx, entry ->
                                        AuditEntryRow(entry = entry, strings = strings)
                                        if (idx < auditState.items.lastIndex) {
                                            HorizontalDivider(color = colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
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
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OwnerStatChip(
    icon: ImageVector,
    label: String,
    count: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "$label: $count",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AuditEntryRow(
    entry: BusinessAuditItem,
    strings: AppStrings,
) {
    val colorScheme = MaterialTheme.colorScheme
    val actionText = entry.action
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.replace('_', ' ')
        ?.replaceFirstChar { it.uppercase() }
        ?: "—"

    val oldStatus = entry.oldStatus?.trim()?.takeIf { it.isNotEmpty() }
    val newStatus = entry.newStatus?.trim()?.takeIf { it.isNotEmpty() }
    val statusTransition = when {
        oldStatus != null && newStatus != null && oldStatus != newStatus ->
            "${localizeBusinessStatus(oldStatus, strings)} → ${localizeBusinessStatus(newStatus, strings)}"
        newStatus != null -> localizeBusinessStatus(newStatus, strings)
        oldStatus != null -> localizeBusinessStatus(oldStatus, strings)
        else -> null
    }

    val formattedDate = formatAuditTimestamp(entry.createdAt)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (formattedDate != null) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        if (statusTransition != null) {
            Text(
                text = statusTransition,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun localizeBusinessStatus(raw: String, strings: AppStrings): String =
    when (raw.trim().lowercase(Locale.ROOT)) {
        "live" -> strings.myBusinessesStatusLive
        "pending" -> strings.myBusinessesStatusPending
        "rejected" -> strings.myBusinessesStatusRejected
        "archived" -> strings.myBusinessesStatusArchived
        else -> raw.replaceFirstChar { it.uppercase() }
    }

private fun formatAuditTimestamp(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching {
        val dt = OffsetDateTime.parse(trimmed).atZoneSameInstant(ZoneId.systemDefault())
        dt.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.getDefault()))
    }.getOrElse {
        trimmed.take(16).replace('T', ' ')
    }
}
