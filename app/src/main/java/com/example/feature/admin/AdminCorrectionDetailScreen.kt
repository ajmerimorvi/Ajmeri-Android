package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminCorrectionDetailScreen(
    detailState: CorrectionDetailState,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onRetryFamily: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onRecommend: () -> Unit,
    onDoNotRecommend: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val request = detailState.request
    val status = request.parsedStatus
    val (chipBg, chipFg) = correctionStatusChipColors(status)

    var showApproveConfirm by remember { mutableStateOf(false) }

    if (showApproveConfirm) {
        AlertDialog(
            onDismissRequest = { showApproveConfirm = false },
            title = { Text(strings.correctionApproveConfirmTitle) },
            text = { Text(strings.correctionApproveConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showApproveConfirm = false
                        onApprove()
                    },
                    modifier = Modifier.testTag("correction_approve_confirm"),
                ) {
                    Text(strings.correctionActionApprove)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showApproveConfirm = false },
                    modifier = Modifier.testTag("correction_approve_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    val canSubAdminReview = userRole == UserRole.SUB_ADMIN && status == CorrectionStatus.SUBMITTED
    val canSuperAdminDecide = userRole == UserRole.SUPER_ADMIN && (
        status == CorrectionStatus.SUBMITTED ||
            status == CorrectionStatus.SUB_ADMIN_RECOMMENDED ||
            status == CorrectionStatus.SUB_ADMIN_REJECTED
        )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_correction_detail"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.correctionDetailTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("correction_detail_back"),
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
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header card: family name, family code, status
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = request.displayHeadName(currentLanguage),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = CircleShape,
                                color = chipBg,
                                contentColor = chipFg,
                            ) {
                                Text(
                                    text = status.label(strings, request.status),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        request.familyCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }

                // Notes cards when present
                request.cleanMemberNote?.let { note ->
                    CorrectionNoteCard(
                        title = strings.correctionMemberNoteTitle,
                        body = note,
                        testTag = "correction_member_note",
                    )
                }

                request.cleanSubAdminNote?.let { note ->
                    CorrectionNoteCard(
                        title = strings.correctionSubAdminNoteTitle,
                        body = note,
                        testTag = "correction_sub_admin_note",
                    )
                }

                request.cleanDecisionNote?.let { note ->
                    CorrectionNoteCard(
                        title = strings.correctionDecisionNoteTitle,
                        body = note,
                        testTag = "correction_decision_note",
                    )
                }

                // Requested Changes Table (Field | Current | Requested)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("correction_changes_table"),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.correctionChangesTableTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                        )

                        if (detailState.isLoadingFamily) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary,
                                )
                                Text(
                                    text = strings.profileLoading,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        } else if (detailState.familyError != null) {
                            CleanErrorBox(
                                message = detailState.familyError,
                                onRetry = onRetryFamily,
                            )
                        }

                        // Table header row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    colorScheme.surfaceContainerHigh,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.correctionColField,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = strings.correctionColCurrent,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = strings.correctionColRequested,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val requestedEntries = request.requestedChanges?.entries?.toList().orEmpty()
                        requestedEntries.forEachIndexed { index, (key, requestedElem) ->
                            val currentVal = familyDetailFieldValue(detailState.currentFamily, key)
                            val requestedVal = jsonElementToDisplayText(requestedElem)
                            val isChanged = detailState.currentFamily == null || currentVal != requestedVal

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isChanged) {
                                            colorScheme.primaryContainer.copy(alpha = 0.28f)
                                        } else {
                                            colorScheme.surfaceContainerLow
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("correction_diff_row_$key"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = correctionFieldLabel(key, strings),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = currentVal.ifEmpty { "—" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = requestedVal.ifEmpty { "—" },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isChanged) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isChanged) colorScheme.primary else colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (index < requestedEntries.lastIndex) {
                                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))
                            }
                        }
                    }
                }

                // Role & Status gated action panel (NO buttons for approved / rejected)
                if (canSubAdminReview || canSuperAdminDecide) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("correction_actions_panel"),
                        shape = RoundedCornerShape(18.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = detailState.noteInput,
                                onValueChange = onNoteChanged,
                                label = {
                                    Text(
                                        if (canSuperAdminDecide) {
                                            strings.correctionDecisionNoteLabel
                                        } else {
                                            strings.correctionReviewNoteLabel
                                        },
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                enabled = !detailState.isSubmittingAction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("correction_action_note_input"),
                            )

                            if (detailState.actionError != null) {
                                CleanErrorBox(
                                    message = detailState.actionError,
                                    onRetry = null,
                                    modifier = Modifier.testTag("correction_action_error"),
                                )
                            }

                            if (canSubAdminReview) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onDoNotRecommend,
                                        enabled = !detailState.isSubmittingAction,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("correction_do_not_recommend_button"),
                                    ) {
                                        Text(
                                            text = strings.correctionActionDoNotRecommend,
                                            color = colorScheme.error,
                                        )
                                    }

                                    Button(
                                        onClick = onRecommend,
                                        enabled = !detailState.isSubmittingAction,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("correction_recommend_button"),
                                    ) {
                                        if (detailState.isSubmittingAction) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = colorScheme.onPrimary,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(strings.correctionActionRecommend)
                                    }
                                }
                            } else if (canSuperAdminDecide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onReject,
                                        enabled = !detailState.isSubmittingAction,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("correction_reject_button"),
                                    ) {
                                        Text(
                                            text = strings.correctionActionReject,
                                            color = colorScheme.error,
                                        )
                                    }

                                    Button(
                                        onClick = { showApproveConfirm = true },
                                        enabled = !detailState.isSubmittingAction,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colorScheme.primary,
                                            contentColor = colorScheme.onPrimary,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("correction_approve_button"),
                                    ) {
                                        if (detailState.isSubmittingAction) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = colorScheme.onPrimary,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(strings.correctionActionApprove)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CorrectionNoteCard(
    title: String,
    body: String,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
            )
        }
    }
}
