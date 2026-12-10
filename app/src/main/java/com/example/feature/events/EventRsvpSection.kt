package com.example.feature.events

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage

@Composable
internal fun EventRsvpSection(
    rsvp: EventRsvpUiState,
    currentLanguage: AppLanguage,
    onSelectResponse: (RsvpResponseOption) -> Unit,
    onGuestsDelta: (Int) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSaveRsvp: () -> Unit,
    onClearRsvp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val isBusy = rsvp.isSaving || rsvp.isClearing

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_rsvp_section"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.eventRsvpSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
            }

            if (rsvp.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = strings.eventRsvpLoading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                if (rsvp.loadError != null) {
                    RsvpErrorBanner(message = rsvp.loadError)
                }

                // Three response buttons: Going, Maybe, Not going
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_rsvp_options_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RsvpResponseOption.entries.forEach { option ->
                        val selected = rsvp.selectedResponse == option
                        val buttonModifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("event_rsvp_option_${option.rpcValue}")

                        if (selected) {
                            Button(
                                onClick = { onSelectResponse(option) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                                modifier = buttonModifier,
                            ) {
                                Text(
                                    text = option.label(strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onSelectResponse(option) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                                modifier = buttonModifier,
                            ) {
                                Text(
                                    text = option.label(strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Guests count stepper (0 to 10)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.eventRsvpGuestsLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { onGuestsDelta(-1) },
                            enabled = !isBusy && rsvp.guests > 0,
                            modifier = Modifier.testTag("event_rsvp_guests_minus"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = strings.eventRsvpGuestsDecreaseCd,
                            )
                        }

                        Text(
                            text = rsvp.guests.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .width(28.dp)
                                .testTag("event_rsvp_guests_value"),
                        )

                        FilledTonalIconButton(
                            onClick = { onGuestsDelta(1) },
                            enabled = !isBusy && rsvp.guests < EventsViewModel.MAX_GUESTS,
                            modifier = Modifier.testTag("event_rsvp_guests_plus"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = strings.eventRsvpGuestsIncreaseCd,
                            )
                        }
                    }
                }

                // Optional note
                OutlinedTextField(
                    value = rsvp.note,
                    onValueChange = onNoteChanged,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_rsvp_note_input"),
                    label = { Text(strings.eventRsvpNoteLabel) },
                    placeholder = { Text(strings.eventRsvpNotePlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface,
                    ),
                )

                // Feedback / Action error banners
                if (rsvp.actionError != null) {
                    RsvpErrorBanner(message = rsvp.actionError)
                }

                if (rsvp.feedback != null) {
                    val feedbackText = when (rsvp.feedback) {
                        RsvpFeedbackType.SAVED -> strings.eventRsvpSavedFeedback
                        RsvpFeedbackType.CLEARED -> strings.eventRsvpClearedFeedback
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_rsvp_feedback"),
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = feedbackText,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                // Save + Clear buttons
                Button(
                    onClick = onSaveRsvp,
                    enabled = !isBusy && rsvp.selectedResponse != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("event_rsvp_save_button"),
                ) {
                    if (rsvp.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.eventRsvpSavingLabel)
                    } else {
                        Text(strings.eventRsvpSaveButton)
                    }
                }

                if (rsvp.hasSavedRsvp) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = onClearRsvp,
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("event_rsvp_clear_button"),
                        ) {
                            if (rsvp.isClearing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(strings.eventRsvpClearButton)
                        }
                    }
                }

                // RSVP Summary (counts + optional responses list when non-null)
                if (rsvp.summary != null || rsvp.summaryError != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    Text(
                        text = strings.eventRsvpSummaryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                    )

                    if (rsvp.summaryError != null) {
                        RsvpErrorBanner(message = rsvp.summaryError)
                    }

                    val counts = rsvp.summary?.counts
                    if (counts != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_rsvp_summary_counts"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val guestsGoing = counts.guestsGoing ?: 0
                            RsvpCountTile(
                                label = strings.eventRsvpGoing,
                                count = counts.going ?: 0,
                                sublabel = if (guestsGoing > 0) {
                                    strings.eventRsvpGuestsTotalFormat.format(guestsGoing)
                                } else {
                                    null
                                },
                                highlighted = true,
                                modifier = Modifier.weight(1f),
                            )
                            RsvpCountTile(
                                label = strings.eventRsvpMaybe,
                                count = counts.maybe ?: 0,
                                sublabel = null,
                                highlighted = false,
                                modifier = Modifier.weight(1f),
                            )
                            RsvpCountTile(
                                label = strings.eventRsvpDeclined,
                                count = counts.declined ?: 0,
                                sublabel = null,
                                highlighted = false,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Show names list ONLY if `responses` is NOT null
                    val responses = rsvp.summary?.responses
                    if (responses != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_rsvp_responses_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${strings.eventRsvpResponsesTitle} (${responses.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )

                            responses.forEach { respondent ->
                                val respondentOption = RsvpResponseOption.fromRpcValue(respondent.response)
                                val extraGuests = respondent.guests ?: 0
                                val respondentNote = respondent.note?.trim()?.takeIf { it.isNotEmpty() }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = respondent.resolvedName(currentLanguage),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                if (extraGuests > 0) {
                                                    Text(
                                                        text = strings.eventRsvpGuestsTotalFormat.format(extraGuests),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (respondentOption != null) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (respondentOption == RsvpResponseOption.GOING) {
                                                            colorScheme.primaryContainer
                                                        } else {
                                                            colorScheme.surfaceContainerHighest
                                                        },
                                                        contentColor = if (respondentOption == RsvpResponseOption.GOING) {
                                                            colorScheme.onPrimaryContainer
                                                        } else {
                                                            colorScheme.onSurfaceVariant
                                                        },
                                                    ) {
                                                        Text(
                                                            text = respondentOption.label(strings),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(
                                                                horizontal = 8.dp,
                                                                vertical = 2.dp,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (respondentNote != null) {
                                            Text(
                                                text = respondentNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                            )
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
private fun RsvpCountTile(
    label: String,
    count: Int,
    sublabel: String?,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                colorScheme.primary.copy(alpha = 0.35f)
            } else {
                colorScheme.outlineVariant.copy(alpha = 0.4f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (highlighted) colorScheme.primary else colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sublabel != null) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RsvpErrorBanner(message: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.errorContainer,
        contentColor = colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
