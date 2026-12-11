package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.business.AdminBusinessListingItem
import com.example.feature.business.AdminBusinessStatusFilter
import com.example.feature.business.BusinessCategoryOption
import com.example.feature.business.BusinessDetailBanner
import com.example.feature.business.BusinessDetailScreen
import com.example.feature.business.BusinessDetailUiState
import com.example.feature.business.BusinessFormScreen
import com.example.feature.business.BusinessFormViewModel
import com.example.feature.business.BusinessViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBusinessModerationScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminBusinessModerationViewModel = viewModel(),
    detailViewModel: BusinessViewModel = viewModel(key = "admin_business_detail_vm"),
    editFormViewModel: BusinessFormViewModel = viewModel(key = "admin_business_edit_vm"),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by detailViewModel.detailState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var showEditForm by remember { mutableStateOf(false) }
    var rejectTargetId by remember { mutableStateOf<String?>(null) }

    if (showEditForm) {
        BusinessFormScreen(
            formViewModel = editFormViewModel,
            onBackClick = { showEditForm = false },
            onSaved = { businessId, _ ->
                showEditForm = false
                viewModel.refresh()
                detailViewModel.openListingDetail(businessId, banner = BusinessDetailBanner.UPDATED)
            },
            modifier = modifier,
        )
        return
    }

    if (detailState !is BusinessDetailUiState.Closed) {
        BusinessDetailScreen(
            detailState = detailState,
            currentLanguage = currentLanguage,
            onBackClick = {
                detailViewModel.closeListingDetail()
                viewModel.refresh()
            },
            onRetryClick = detailViewModel::retryListingDetail,
            onTrackCall = detailViewModel::trackCallStat,
            onTrackWhatsApp = detailViewModel::trackWhatsAppStat,
            onToggleRecommend = detailViewModel::toggleRecommend,
            onSubmitReport = detailViewModel::submitReport,
            onResetReportState = detailViewModel::resetReportDialogState,
            onEditListing = { id, detail ->
                editFormViewModel.startEdit(id, detail)
                showEditForm = true
            },
            modifier = modifier,
        )
        return
    }

    BackHandler(onBack = onBackClick)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_business_moderation"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminBusinessModTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("admin_business_mod_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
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
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Status filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("admin_business_status_chips"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminBusinessStatusFilter.entries.forEach { statusFilter ->
                            FilterChip(
                                selected = uiState.selectedStatus == statusFilter,
                                onClick = { viewModel.onStatusSelected(statusFilter) },
                                label = { Text(statusFilter.label(strings)) },
                                modifier = Modifier.testTag(
                                    "admin_business_status_${statusFilter.rpcValue ?: "all"}",
                                ),
                            )
                        }
                    }

                    // Search bar
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = viewModel::onQueryChanged,
                        placeholder = {
                            Text(
                                text = strings.adminBusinessSearchHint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.query.isNotEmpty()) {
                                IconButton(onClick = viewModel::onClearSearch) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_business_search_input"),
                    )

                    uiState.actionError?.let { err ->
                        CleanErrorBox(message = err)
                    }
                }

                when {
                    uiState.isLoadingInitial && uiState.listings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.errorMessage != null && uiState.listings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CleanErrorBox(
                                message = uiState.errorMessage.orEmpty(),
                                onRetry = viewModel::retry,
                            )
                        }
                    }

                    uiState.listings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storefront,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = strings.adminBusinessEmptyTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = strings.adminBusinessEmptyMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("admin_business_list"),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 4.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = uiState.listings,
                                key = { it.id.ifBlank { it.hashCode().toString() } },
                            ) { item ->
                                AdminBusinessModerationCard(
                                    item = item,
                                    currentLanguage = currentLanguage,
                                    isBusy = uiState.busyItemId == item.id,
                                    anyBusy = uiState.busyItemId != null,
                                    onCardClick = {
                                        if (item.id.isNotBlank()) {
                                            detailViewModel.openListingDetail(item.id)
                                        }
                                    },
                                    onVerify = { viewModel.verifyListing(item.id) },
                                    onApprove = { viewModel.setStatus(item.id, "live", null) },
                                    onArchive = { viewModel.setStatus(item.id, "archived", null) },
                                    onReject = { rejectTargetId = item.id },
                                    onMovePending = { viewModel.setStatus(item.id, "pending", null) },
                                )
                            }

                            if (uiState.errorMessage != null) {
                                item(key = "admin_business_load_more_error") {
                                    CleanErrorBox(
                                        message = uiState.errorMessage.orEmpty(),
                                        onRetry = viewModel::retry,
                                    )
                                }
                            }

                            if (uiState.hasMore) {
                                item(key = "admin_business_load_more") {
                                    FilledTonalButton(
                                        onClick = viewModel::loadMore,
                                        enabled = !uiState.isLoadingMore,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_business_load_more"),
                                    ) {
                                        if (uiState.isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(strings.directoryLoadMore)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTargetId?.let { targetId ->
        AdminRejectBusinessDialog(
            onConfirm = { reason ->
                rejectTargetId = null
                viewModel.setStatus(id = targetId, newStatus = "rejected", reason = reason)
            },
            onDismiss = { rejectTargetId = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminBusinessModerationCard(
    item: AdminBusinessListingItem,
    currentLanguage: AppLanguage,
    isBusy: Boolean,
    anyBusy: Boolean,
    onCardClick: () -> Unit,
    onVerify: () -> Unit,
    onApprove: () -> Unit,
    onArchive: () -> Unit,
    onReject: () -> Unit,
    onMovePending: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val normalizedStatus = item.status?.trim()?.lowercase().orEmpty()
    val statusLabel = when (normalizedStatus) {
        "live" -> strings.adminBusinessStatusLive
        "pending" -> strings.adminBusinessStatusPending
        "archived" -> strings.adminBusinessStatusArchived
        "rejected" -> strings.adminBusinessStatusRejected
        "draft" -> strings.adminBusinessStatusDraft
        else -> normalizedStatus.ifBlank { "—" }
    }
    val categoryLabel = BusinessCategoryOption.localizedCategoryLabel(item.category, strings)

    Card(
        onClick = onCardClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = item.displayName(currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            // Category, Status chip, Verified badge
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (categoryLabel != null) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                val statusContainer = when (normalizedStatus) {
                    "live" -> colorScheme.primaryContainer
                    "rejected" -> colorScheme.errorContainer
                    else -> colorScheme.secondaryContainer
                }
                val statusContent = when (normalizedStatus) {
                    "live" -> colorScheme.onPrimaryContainer
                    "rejected" -> colorScheme.onErrorContainer
                    else -> colorScheme.onSecondaryContainer
                }
                Surface(
                    shape = CircleShape,
                    color = statusContainer,
                    contentColor = statusContent,
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                if (item.isVerified == true) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = strings.businessBadgeVerified,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }

            // Owner stats summary line
            val statsParts = listOf(
                "${strings.businessStatViews}: ${item.viewCount ?: 0}",
                "${strings.businessStatWhatsapp}: ${item.whatsappClickCount ?: 0}",
                "${strings.businessStatCalls}: ${item.callClickCount ?: 0}",
                "${strings.businessStatSaves}: ${item.saveCount ?: 0}",
                "${strings.businessStatRecommends}: ${item.recommendCount ?: 0}",
            )
            Text(
                text = statsParts.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )

            // Rejection reason if present
            item.rejectionReason?.trim()?.takeIf { it.isNotEmpty() }?.let { reason ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.errorContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${strings.adminBusinessRejectionReasonPrefix}: $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Moderation Action Buttons
            if (isBusy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (item.isVerified != true) {
                        FilledTonalButton(
                            onClick = onVerify,
                            enabled = !anyBusy,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(strings.adminBusinessActionVerify)
                        }
                    }
                    if (normalizedStatus != "live") {
                        Button(
                            onClick = onApprove,
                            enabled = !anyBusy,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(strings.adminBusinessActionApprove)
                        }
                    }
                    if (normalizedStatus == "live") {
                        OutlinedButton(
                            onClick = onArchive,
                            enabled = !anyBusy,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(strings.adminBusinessActionArchive)
                        }
                    }
                    if (normalizedStatus != "rejected") {
                        OutlinedButton(
                            onClick = onReject,
                            enabled = !anyBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.error),
                            border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.6f)),
                        ) {
                            Text(strings.adminBusinessActionReject)
                        }
                    }
                    if (normalizedStatus != "pending" && normalizedStatus != "live") {
                        OutlinedButton(
                            onClick = onMovePending,
                            enabled = !anyBusy,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(strings.adminBusinessActionMovePending)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRejectBusinessDialog(
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var reason by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }

    val trimmed = reason.trim()
    val valid = trimmed.length >= AdminBusinessModerationViewModel.MIN_REJECT_REASON_CHARS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.adminBusinessRejectDialogTitle) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(strings.adminBusinessRejectReasonLabel) },
                isError = attempted && !valid,
                supportingText = {
                    if (attempted && !valid) {
                        Text(strings.adminBusinessRejectMinChars)
                    } else {
                        Text("${trimmed.length} / ${AdminBusinessModerationViewModel.MIN_REJECT_REASON_CHARS}+")
                    }
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_business_reject_reason_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (valid) onConfirm(trimmed)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError,
                ),
                modifier = Modifier.testTag("admin_business_reject_confirm"),
            ) {
                Text(strings.adminBusinessActionReject)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.businessReportCancel)
            }
        },
    )
}
