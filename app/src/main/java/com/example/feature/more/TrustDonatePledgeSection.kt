package com.example.feature.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DonatePledgeFormCard(
    form: DonatePledgeFormState,
    currentLanguage: AppLanguage,
    onAmountChanged: (String) -> Unit,
    onPaidOnSelected: (String) -> Unit,
    onUtrChanged: (String) -> Unit,
    onPanChanged: (String) -> Unit,
    onShowNameChanged: (Boolean) -> Unit,
    onShowAmountChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val maxSelectableUtc = remember { todayEndUtcMillis() }
        val pickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= maxSelectableUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onPaidOnSelected(utcDatePickerMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("trust_donate_date_confirm"),
                ) {
                    Text(strings.accountDialogOk)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.testTag("trust_donate_date_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_donate_pledge_form_card"),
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
            Text(
                text = strings.trustDonateIHavePaidTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            if (form.submitSuccess) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trust_donate_success_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.trustDonateSuccessMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = form.amountInput,
                onValueChange = onAmountChanged,
                label = { Text(strings.trustDonateAmountLabel) },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_donate_amount_input"),
            )

            // Date paid selector (cannot be in the future)
            val displayDate = formatShortDate(form.paidOnIso, currentLanguage) ?: form.paidOnIso
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !form.isSubmitting) { showDatePicker = true }
                    .testTag("trust_donate_date_field"),
            ) {
                OutlinedTextField(
                    value = displayDate,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text(strings.trustDonateDatePaidLabel) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = strings.trustDonateDatePaidLabel,
                            tint = colorScheme.primary,
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = colorScheme.onSurface,
                        disabledBorderColor = colorScheme.outline,
                        disabledLabelColor = colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = form.utrInput,
                onValueChange = onUtrChanged,
                label = { Text(strings.trustDonateUtrLabel) },
                supportingText = { Text(strings.trustDonateUtrHint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_donate_utr_input"),
            )

            OutlinedTextField(
                value = form.panInput,
                onValueChange = onPanChanged,
                label = { Text(strings.trustDonatePanLabel) },
                supportingText = { Text(strings.trustDonatePanHint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_donate_pan_input"),
            )

            // Switch: Show my name on the donor wall
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.trustDonateShowNameLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                Switch(
                    checked = form.showName,
                    onCheckedChange = onShowNameChanged,
                    enabled = !form.isSubmitting,
                    modifier = Modifier.testTag("trust_donate_show_name_switch"),
                )
            }

            // Conditional switch: Also show my amount (ONLY when showName is on)
            if (form.showName) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.trustDonateShowAmountLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                    Switch(
                        checked = form.showAmount,
                        onCheckedChange = onShowAmountChanged,
                        enabled = !form.isSubmitting,
                        modifier = Modifier.testTag("trust_donate_show_amount_switch"),
                    )
                }
            }

            if (form.validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.errorContainer,
                ) {
                    Text(
                        text = form.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("trust_donate_validation_error"),
                    )
                }
            }

            if (form.submitError != null) {
                CleanErrorBox(
                    message = form.submitError,
                    onRetry = onSubmit,
                    modifier = Modifier.testTag("trust_donate_submit_error"),
                )
            }

            Button(
                onClick = onSubmit,
                enabled = !form.isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trust_donate_submit_button"),
            ) {
                if (form.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.trustDonateSubmitting)
                } else {
                    Text(strings.trustDonateSubmitButton)
                }
            }
        }
    }
}

@Composable
internal fun DonateMyDonationsSection(
    isLoading: Boolean,
    error: String?,
    withdrawError: String?,
    pledges: List<TrustDonationPledge>,
    withdrawingPledgeId: String?,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onWithdrawConfirmed: (String) -> Unit,
    onOpenReceipt: (TrustDonationPledge) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    var pendingWithdrawId by remember { mutableStateOf<String?>(null) }

    if (pendingWithdrawId != null) {
        AlertDialog(
            onDismissRequest = { pendingWithdrawId = null },
            title = { Text(strings.trustDonateWithdrawConfirmTitle) },
            text = { Text(strings.trustDonateWithdrawConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = pendingWithdrawId
                        pendingWithdrawId = null
                        if (id != null) onWithdrawConfirmed(id)
                    },
                    modifier = Modifier.testTag("trust_donate_withdraw_confirm"),
                ) {
                    Text(
                        text = strings.trustDonateWithdrawButton,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingWithdrawId = null },
                    modifier = Modifier.testTag("trust_donate_withdraw_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (withdrawError != null) {
        CleanErrorBox(
            message = withdrawError,
            onRetry = null,
            modifier = Modifier.testTag("trust_donate_withdraw_error"),
        )
    }

    when {
        isLoading -> {
            TrustSectionLoadingCard(
                title = null,
                modifier = Modifier.testTag("trust_donate_my_loading"),
            )
        }

        error != null -> {
            CleanErrorBox(
                title = strings.trustDonateMyDonationsTitle,
                message = error,
                onRetry = onRetry,
                modifier = Modifier.testTag("trust_donate_my_error"),
            )
        }

        pledges.isEmpty() -> {
            TrustSectionEmptyCard(
                title = null,
                message = strings.trustDonateMyDonationsEmpty,
                modifier = Modifier.testTag("trust_donate_my_empty"),
            )
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pledges.forEachIndexed { index, pledge ->
                    DonatePledgeRowCard(
                        pledge = pledge,
                        isWithdrawing = withdrawingPledgeId != null && withdrawingPledgeId == pledge.id,
                        currentLanguage = currentLanguage,
                        onWithdrawClick = {
                            pledge.id?.let { pendingWithdrawId = it }
                        },
                        onOpenReceipt = { onOpenReceipt(pledge) },
                        modifier = Modifier.testTag("trust_donate_pledge_card_$index"),
                    )
                }
            }
        }
    }
}

@Composable
private fun DonatePledgeRowCard(
    pledge: TrustDonationPledge,
    isWithdrawing: Boolean,
    currentLanguage: AppLanguage,
    onWithdrawClick: () -> Unit,
    onOpenReceipt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val status = pledge.parsedStatus
    val (chipBg, chipFg) = when (status) {
        DonationPledgeStatus.SUBMITTED -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        DonationPledgeStatus.CONFIRMED -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        DonationPledgeStatus.REJECTED -> colorScheme.errorContainer to colorScheme.onErrorContainer
        DonationPledgeStatus.WITHDRAWN, DonationPledgeStatus.UNKNOWN ->
            colorScheme.surfaceContainerHighest to colorScheme.onSurfaceVariant
    }

    val dateLabel = formatShortDate(pledge.paidOn, currentLanguage)

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatIndianRupees(pledge.amount ?: 0.0),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = chipBg,
                    contentColor = chipFg,
                ) {
                    Text(
                        text = status.label(strings, pledge.status),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dateLabel != null) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                if (pledge.cleanUtr != null) {
                    Text(
                        text = "UTR: ${pledge.cleanUtr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (pledge.hasReceipt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            strings.trustDonateReceiptFormat,
                            pledge.cleanReceiptNo,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onOpenReceipt,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("trust_donate_receipt_button_${pledge.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.trustReceiptButton,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            if (status == DonationPledgeStatus.REJECTED && pledge.cleanRejectReason != null) {
                Text(
                    text = String.format(
                        Locale.getDefault(),
                        strings.trustDonateRejectReasonFormat,
                        pledge.cleanRejectReason,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error,
                )
            }

            if (pledge.canWithdraw) {
                OutlinedButton(
                    onClick = onWithdrawClick,
                    enabled = !isWithdrawing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("trust_donate_withdraw_button_${pledge.id}"),
                ) {
                    if (isWithdrawing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.error,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = strings.trustDonateWithdrawButton,
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
