package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.MoreStatusView
import com.example.feature.more.formatShortDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCorrectionsScreen(
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onActionCompleted: (approved: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminCorrectionsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    val activeDetail = uiState.activeDetail
    if (activeDetail != null) {
        AdminCorrectionDetailScreen(
            detailState = activeDetail,
            userRole = userRole,
            currentLanguage = currentLanguage,
            onBackClick = viewModel::closeDetail,
            onRetryFamily = viewModel::retryDetailFamily,
            onNoteChanged = viewModel::onDetailNoteChanged,
            onRecommend = {
                viewModel.submitSubAdminReview(recommend = true) { onActionCompleted(false) }
            },
            onDoNotRecommend = {
                viewModel.submitSubAdminReview(recommend = false) { onActionCompleted(false) }
            },
            onApprove = {
                viewModel.submitSuperAdminDecision(approve = true) { onActionCompleted(true) }
            },
            onReject = {
                viewModel.submitSuperAdminDecision(approve = false) { onActionCompleted(false) }
            },
            modifier = modifier,
        )
        return
    }

    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_corrections"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.correctionsInboxTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("corrections_back"),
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
                    navigationIconContentColor = colorScheme.onBackground,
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                // Status filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("corrections_filter_chips"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CorrectionStatusFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.selectedFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) },
                            label = { Text(filter.label(strings)) },
                            modifier = Modifier.testTag("corrections_chip_${filter.name.lowercase()}"),
                        )
                    }
                }

                when {
                    uiState.isLoadingInitial && uiState.items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.errorMessage != null && uiState.items.isEmpty() -> {
                        Box(modifier = Modifier.padding(20.dp)) {
                            CleanErrorBox(
                                message = uiState.errorMessage!!,
                                onRetry = viewModel::loadFirstPage,
                                modifier = Modifier.testTag("corrections_error"),
                            )
                        }
                    }

                    uiState.items.isEmpty() -> {
                        MoreStatusView(
                            icon = Icons.AutoMirrored.Outlined.FactCheck,
                            title = strings.correctionsEmptyTitle,
                            message = strings.correctionsEmptyMessage,
                            actionLabel = null,
                            onAction = null,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .testTag("corrections_list"),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = uiState.items,
                                key = { index, item -> item.id ?: "correction_$index" },
                            ) { index, item ->
                                CorrectionInboxCard(
                                    item = item,
                                    currentLanguage = currentLanguage,
                                    onClick = { viewModel.openDetail(item) },
                                    modifier = Modifier.testTag("correction_card_$index"),
                                )
                            }

                            if (uiState.errorMessage != null) {
                                item(key = "corrections_load_more_error") {
                                    CleanErrorBox(
                                        message = uiState.errorMessage!!,
                                        onRetry = viewModel::loadMore,
                                    )
                                }
                            }

                            if (uiState.hasMore) {
                                item(key = "corrections_load_more") {
                                    FilledTonalButton(
                                        onClick = viewModel::loadMore,
                                        enabled = !uiState.isLoadingMore,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("corrections_load_more_button"),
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
}

@Composable
private fun CorrectionInboxCard(
    item: CorrectionRequestItem,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val status = item.parsedStatus
    val (chipBg, chipFg) = correctionStatusChipColors(status)
    val dateLabel = formatShortDate(item.createdAt, currentLanguage)
    val changeCount = item.requestedChanges?.size ?: 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.displayHeadName(currentLanguage),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                            )
                        }
                        if (dateLabel != null) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = chipBg,
                    contentColor = chipFg,
                ) {
                    Text(
                        text = status.label(strings, item.status),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            if (changeCount > 0) {
                val keysPreview = item.requestedChanges!!.keys
                    .take(3)
                    .joinToString(", ") { correctionFieldLabel(it, strings) }
                Text(
                    text = keysPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            item.cleanMemberNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun correctionStatusChipColors(status: CorrectionStatus): Pair<Color, Color> {
    val colorScheme = MaterialTheme.colorScheme
    return when (status) {
        CorrectionStatus.SUBMITTED -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        CorrectionStatus.SUB_ADMIN_RECOMMENDED -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        CorrectionStatus.SUB_ADMIN_REJECTED -> colorScheme.errorContainer.copy(alpha = 0.75f) to colorScheme.onErrorContainer
        CorrectionStatus.APPROVED -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        CorrectionStatus.REJECTED -> colorScheme.errorContainer to colorScheme.onErrorContainer
        CorrectionStatus.UNKNOWN -> colorScheme.surfaceContainerHighest to colorScheme.onSurfaceVariant
    }
}
