package com.example.feature.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage

@Composable
internal fun EventCalendarSection(
    displayedMonth: CalendarYearMonth,
    selectedDay: CalendarDayKey,
    events: List<EventListItem>,
    isLoading: Boolean,
    errorMessage: String?,
    currentLanguage: AppLanguage,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (CalendarDayKey) -> Unit,
    onEventClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val today = remember { CalendarDayKey.today() }

    val eventsByDay = remember(events, displayedMonth) {
        val map = linkedMapOf<CalendarDayKey, MutableList<EventListItem>>()
        for (event in events) {
            val days = eventDaysInMonth(event.startAt, event.endAt, displayedMonth)
            for (day in days) {
                map.getOrPut(day) { mutableListOf() }.add(event)
            }
        }
        map
    }

    val selectedDayEvents = eventsByDay[selectedDay].orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag("events_calendar_container"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "calendar_grid_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Month header with previous / next buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier.testTag("calendar_prev_month_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.eventsCalendarPrevMonthCd,
                                tint = colorScheme.primary,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = displayedMonth.displayTitle(currentLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.testTag("calendar_month_title"),
                            )
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary,
                                )
                            }
                        }

                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("calendar_next_month_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.eventsCalendarNextMonthCd,
                                tint = colorScheme.primary,
                            )
                        }
                    }

                    // Weekday headers
                    val weekdays = weekdayShortLabels(currentLanguage)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEach { dayLabel ->
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 7-column month grid
                    val leadingBlanks = displayedMonth.firstDayOfWeekOffset
                    val totalDays = displayedMonth.daysInMonth
                    val totalCells = leadingBlanks + totalDays
                    val numRows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in 0 until numRows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val dayNumber = cellIndex - leadingBlanks + 1
                                    if (dayNumber in 1..totalDays) {
                                        val dayKey = CalendarDayKey(
                                            year = displayedMonth.year,
                                            month = displayedMonth.month,
                                            day = dayNumber,
                                        )
                                        val hasEvents = eventsByDay.containsKey(dayKey)
                                        val isSelected = dayKey == selectedDay
                                        val isToday = dayKey == today

                                        CalendarDayCell(
                                            dayNumber = dayNumber,
                                            isSelected = isSelected,
                                            isToday = isToday,
                                            hasEvents = hasEvents,
                                            onClick = { onSelectDay(dayKey) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("calendar_day_$dayNumber"),
                                        )
                                    } else {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item(key = "calendar_error") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = strings.eventsErrorTitle,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(strings.directoryRetry)
                        }
                    }
                }
            }
        } else {
            item(key = "selected_day_header") {
                Text(
                    text = selectedDay.displayTitle(currentLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("calendar_selected_day_header"),
                )
            }

            if (isLoading && selectedDayEvents.isEmpty()) {
                item(key = "selected_day_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colorScheme.primary)
                    }
                }
            } else if (selectedDayEvents.isEmpty()) {
                item(key = "selected_day_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventBusy,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = strings.eventsCalendarNoEventsOnDay,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = selectedDayEvents,
                    key = { index, event -> "cal_${selectedDay.day}_${event.id ?: index}" },
                ) { index, event ->
                    EventCard(
                        event = event,
                        currentLanguage = currentLanguage,
                        onClick = {
                            event.id?.takeIf { it.isNotBlank() }?.let(onEventClick)
                        },
                        modifier = Modifier.testTag("calendar_day_event_$index"),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    hasEvents: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColor = when {
        isSelected -> colorScheme.primary
        isToday -> colorScheme.primaryContainer.copy(alpha = 0.65f)
        else -> colorScheme.surfaceContainerLow
    }
    val textColor = when {
        isSelected -> colorScheme.onPrimary
        isToday -> colorScheme.onPrimaryContainer
        else -> colorScheme.onSurface
    }
    val dotColor = if (isSelected) colorScheme.onPrimary else colorScheme.primary

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = textColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (hasEvents) dotColor else backgroundColor.copy(alpha = 0f)),
            )
        }
    }
}
