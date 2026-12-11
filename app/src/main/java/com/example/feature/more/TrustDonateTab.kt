package com.example.feature.more

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import java.util.Locale

@Composable
internal fun TrustDonateTab(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    onOpenReceipt: (TrustDonationPledge, String?) -> Unit = { _, _ -> },
    viewModel: TrustDonateViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    val fundId = uiState.stats?.fundId?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding()
            .testTag("trust_donate_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Education Fund Card (independent loading / error / empty)
        when {
            uiState.isStatsLoading -> {
                TrustSectionLoadingCard(
                    title = strings.trustDonateFundTitle,
                    modifier = Modifier.testTag("trust_donate_stats_loading"),
                )
            }

            uiState.statsError != null -> {
                CleanErrorBox(
                    title = strings.trustDonateFundTitle,
                    message = uiState.statsError!!,
                    onRetry = viewModel::loadEducationStats,
                    modifier = Modifier.testTag("trust_donate_stats_error"),
                )
            }

            uiState.stats == null -> {
                TrustSectionEmptyCard(
                    title = strings.trustDonateFundTitle,
                    message = strings.trustDonateNotSetUp,
                    modifier = Modifier.testTag("trust_donate_stats_empty"),
                )
            }

            else -> {
                EducationFundStatsCard(
                    stats = uiState.stats!!,
                    currentLanguage = currentLanguage,
                )
            }
        }

        // 2. How to Pay + 3. "I have paid" pledge form (when Education Fund exists)
        if (fundId != null) {
            when {
                uiState.isSettingsLoading -> {
                    TrustSectionLoadingCard(
                        title = strings.trustDonateHowToPayTitle,
                        modifier = Modifier.testTag("trust_donate_settings_loading"),
                    )
                }

                uiState.settingsError != null -> {
                    CleanErrorBox(
                        title = strings.trustDonateHowToPayTitle,
                        message = uiState.settingsError!!,
                        onRetry = viewModel::retryDonationSettings,
                        modifier = Modifier.testTag("trust_donate_settings_error"),
                    )
                }

                uiState.settingsResolved != null -> {
                    DonateHowToPayCard(
                        resolved = uiState.settingsResolved!!,
                        amountInput = uiState.form.amountInput,
                        currentLanguage = currentLanguage,
                    )
                }
            }

            DonatePledgeFormCard(
                form = uiState.form,
                currentLanguage = currentLanguage,
                onAmountChanged = viewModel::onAmountChanged,
                onPaidOnSelected = viewModel::onPaidOnSelected,
                onUtrChanged = viewModel::onUtrChanged,
                onPanChanged = viewModel::onPanChanged,
                onShowNameChanged = viewModel::onShowNameChanged,
                onShowAmountChanged = viewModel::onShowAmountChanged,
                onSubmit = { viewModel.submitPledge(strings) },
            )
        }

        // 4. My Donations (independent loading / error / empty)
        Text(
            text = strings.trustDonateMyDonationsTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
        )

        DonateMyDonationsSection(
            isLoading = uiState.isMyDonationsLoading,
            error = uiState.myDonationsError,
            withdrawError = uiState.withdrawError,
            pledges = uiState.myDonations,
            withdrawingPledgeId = uiState.withdrawingPledgeId,
            currentLanguage = currentLanguage,
            onRetry = viewModel::loadMyDonations,
            onWithdrawConfirmed = viewModel::withdrawPledge,
            onOpenReceipt = { pledge ->
                onOpenReceipt(pledge, uiState.stats?.displayName(currentLanguage))
            },
        )

        // 5. Donor Wall (independent loading / error / empty)
        if (fundId != null) {
            Text(
                text = strings.trustDonateDonorWallTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onBackground,
            )

            when {
                uiState.isDonorWallLoading -> {
                    TrustSectionLoadingCard(
                        title = null,
                        modifier = Modifier.testTag("trust_donate_wall_loading"),
                    )
                }

                uiState.donorWallError != null -> {
                    CleanErrorBox(
                        title = strings.trustDonateDonorWallTitle,
                        message = uiState.donorWallError!!,
                        onRetry = viewModel::retryDonorWall,
                        modifier = Modifier.testTag("trust_donate_wall_error"),
                    )
                }

                uiState.donorWall.isEmpty() -> {
                    TrustSectionEmptyCard(
                        title = null,
                        message = strings.trustDonateDonorWallEmpty,
                        modifier = Modifier.testTag("trust_donate_wall_empty"),
                    )
                }

                else -> {
                    DonateDonorWallCard(
                        entries = uiState.donorWall,
                        currentLanguage = currentLanguage,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EducationFundStatsCard(
    stats: TrustEducationStats,
    currentLanguage: AppLanguage,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val title = stats.displayName(currentLanguage) ?: strings.trustDonateFundTitle
    val description = stats.displayDescription(currentLanguage)
    val target = stats.annualTargetValue
    val fyLabel = stats.financialYear?.trim()?.takeIf { it.isNotEmpty() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_donate_stats_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.VolunteerActivism,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                        )
                        if (fyLabel != null) {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    strings.trustReportsFinancialYearFormat,
                                    fyLabel,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            // Raised vs annual target with progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = strings.trustDonateRaisedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatIndianRupees(stats.raisedValue),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                        )
                    }
                    if (target != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.trustAnnualTargetLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatIndianRupees(target),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (target != null) {
                    val fraction = safeProgressFraction(stats.raisedValue, target)
                    val percentText = progressPercentText(stats.raisedValue, target)
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceContainerHighest,
                    )
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.primary,
                    )
                }
            }

            // Students supported, Donors count, and Aid disbursed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DonateMetricPill(
                    label = strings.trustDonateStudentsLabel,
                    value = stats.studentsSupportedCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                DonateMetricPill(
                    label = strings.trustDonateDonorsLabel,
                    value = stats.donorsCountValue.toString(),
                    modifier = Modifier.weight(1f),
                )
            }

            if (stats.aidDisbursed != null) {
                DonateMetricPill(
                    label = strings.trustDonateDisbursedLabel,
                    value = formatIndianRupees(stats.aidDisbursedValue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DonateMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DonateHowToPayCard(
    resolved: TrustDonationSettingsResolved,
    amountInput: String,
    currentLanguage: AppLanguage,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val settings = resolved.settings

    var noUpiAppMessage by remember { mutableStateOf(false) }
    var copiedKey by remember { mutableStateOf<String?>(null) }
    var qrLoadFailed by remember(resolved.signedQrUrl) { mutableStateOf(false) }

    val instructions = settings.displayInstructions(currentLanguage)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_donate_how_to_pay_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.trustDonateHowToPayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
            }

            if (settings.cleanUpiId != null) {
                Button(
                    onClick = {
                        val upiUri = buildUpiPayUri(
                            upiId = settings.cleanUpiId!!,
                            payeeName = settings.cleanUpiPayeeName ?: settings.cleanAccountName,
                            amountInput = amountInput,
                        )
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                        try {
                            noUpiAppMessage = false
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            noUpiAppMessage = true
                        } catch (_: Exception) {
                            noUpiAppMessage = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("trust_donate_pay_upi_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.trustDonatePayWithUpi)
                }

                if (noUpiAppMessage) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = strings.trustDonateNoUpiApp,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .testTag("trust_donate_no_upi_message"),
                        )
                    }
                }
            }

            // QR code image from signed trust-public URL
            val qrUrl = resolved.signedQrUrl
            if (!qrUrl.isNullOrBlank() && !qrLoadFailed) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        AsyncImage(
                            model = qrUrl,
                            contentDescription = strings.trustDonateQrCaption,
                            contentScale = ContentScale.Fit,
                            onError = { qrLoadFailed = true },
                            modifier = Modifier
                                .size(210.dp)
                                .padding(10.dp)
                                .testTag("trust_donate_qr_image"),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.trustDonateQrCaption,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Copyable UPI & Bank rows
            val copyRows = buildList {
                settings.cleanUpiId?.let { add(Triple("upi", strings.trustDonateUpiIdLabel, it)) }
                settings.cleanAccountName?.let { add(Triple("acc_name", strings.trustDonateAccountNameLabel, it)) }
                settings.cleanAccountNo?.let { add(Triple("acc_no", strings.trustDonateAccountNoLabel, it)) }
                settings.cleanIfsc?.let { add(Triple("ifsc", strings.trustDonateIfscLabel, it)) }
            }

            if (settings.cleanBankName != null || copyRows.isNotEmpty()) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
            }

            if (settings.cleanBankName != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.trustDonateBankNameLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = settings.cleanBankName!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface,
                    )
                }
            }

            copyRows.forEachIndexed { index, (key, label, value) ->
                DonateCopyableDetailRow(
                    label = label,
                    value = value,
                    copied = copiedKey == key,
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(value))
                        copiedKey = key
                    },
                    testTag = "trust_donate_copy_$key",
                )
                if (index < copyRows.lastIndex) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
            }

            if (instructions != null) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                Text(
                    text = instructions,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DonateCopyableDetailRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: () -> Unit,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
            )
        }
        TextButton(
            onClick = onCopy,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag),
        ) {
            Icon(
                imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (copied) strings.errorCopiedFeedback else strings.trustDonateCopyAction,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun DonateDonorWallCard(
    entries: List<TrustDonorWallEntry>,
    currentLanguage: AppLanguage,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_donate_donor_wall_card"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            entries.forEachIndexed { index, entry ->
                val dateLabel = formatShortDate(entry.paidOn, currentLanguage)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .testTag("trust_donate_wall_row_$index"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = entry.cleanDonorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (dateLabel != null) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Show amount ONLY when present (non-null)
                    if (entry.amount != null) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = formatIndianRupees(entry.amount),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                        )
                    }
                }
                if (index < entries.lastIndex) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }
    }
}
