package com.example.feature.events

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.CompactLanguageToggleButton
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.ActiveFiltersSummaryRow
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CollapsibleScrollAwayBox
import com.example.core.ui.CompactHeaderActionButton
import com.example.core.ui.CompactSearchField
import com.example.core.ui.CopyErrorButton
import com.example.core.ui.LoadMoreOnScroll
import com.example.core.ui.PaginationFooter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    userRole: UserRole = UserRole.MEMBER,
    userDisplayName: String? = null,
    onBackClick: (() -> Unit)? = null,
    viewModel: EventsViewModel = viewModel(),
    formViewModel: EventFormViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val feedListState = viewModel.feedListState

    LaunchedEffect(uiState.scrollResetToken) {
        if (uiState.scrollResetToken > 0) {
            feedListState.scrollToItem(0)
        }
    }

    var showEventForm by remember { mutableStateOf(false) }
    var historyDialogEventId by remember { mutableStateOf<String?>(null) }
    var coOrganizersDialogEventId by remember { mutableStateOf<String?>(null) }

    if (showEventForm) {
        EventFormScreen(
            formViewModel = formViewModel,
            userRole = userRole,
            currentLanguage = currentLanguage,
            onBackClick = { showEventForm = false },
            onSaved = { savedEventId ->
                showEventForm = false
                viewModel.refreshFeed()
                viewModel.openEventDetail(savedEventId)
            },
            modifier = modifier,
        )
        return
    }

    if (detailState !is EventDetailUiState.Closed) {
        val currentEventId = (detailState as? EventDetailUiState.Loaded)?.eventId
        EventDetailScreen(
            detailState = detailState,
            currentLanguage = currentLanguage,
            onBackClick = viewModel::closeEventDetail,
            onRetryClick = viewModel::retryEventDetail,
            onRsvpResponseSelected = viewModel::onRsvpResponseSelected,
            onRsvpGuestsDelta = viewModel::onRsvpGuestsDelta,
            onRsvpNoteChanged = viewModel::onRsvpNoteChanged,
            onSaveRsvp = viewModel::saveRsvp,
            onClearRsvp = viewModel::clearRsvp,
            onEditEvent = { eventId, detail ->
                formViewModel.startEdit(eventId, detail, currentLanguage, userRole = userRole)
                showEventForm = true
            },
            onPublishEvent = { viewModel.publishCurrentEvent() },
            onCancelEvent = { reason -> viewModel.cancelCurrentEvent(reason) },
            onOpenHistory = { currentEventId?.let { historyDialogEventId = it } },
            onOpenCoOrganizers = { currentEventId?.let { coOrganizersDialogEventId = it } },
            userDisplayName = userDisplayName,
            modifier = modifier,
        )

        historyDialogEventId?.let { eventId ->
            EventRevisionsDialog(
                eventId = eventId,
                currentLanguage = currentLanguage,
                repository = viewModel.repository,
                onDismiss = { historyDialogEventId = null },
            )
        }

        coOrganizersDialogEventId?.let { eventId ->
            EventCoOrganizersDialog(
                eventId = eventId,
                currentLanguage = currentLanguage,
                repository = viewModel.repository,
                onChanged = {
                    viewModel.refreshFeed()
                    viewModel.retryEventDetail()
                },
                onDismiss = { coOrganizersDialogEventId = null },
            )
        }
        return
    }

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    if (onBackClick != null) {
        BackHandler(onBack = onBackClick)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_events")
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.10f),
                            colorScheme.primary.copy(alpha = 0.0f),
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.06f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.90f, size.height * 0.06f),
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
        ) {
            // Scroll-away 56 dp TopAppBar
            TopAppBar(
                expandedHeight = 56.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                navigationIcon = {
                    if (onBackClick != null) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("events_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.profileBackCd,
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = strings.eventsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("events_title"),
                    )
                },
                actions = {
                    CompactLanguageToggleButton(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )
                },
            )

            // Filter chips (My family, Community, Invited, Calendar) scrolling away with the top bar
            CollapsibleScrollAwayBox(
                collapsedFraction = { scrollBehavior.state.collapsedFraction },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .testTag("events_filter_chips"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EventFeedFilter.entries.forEach { filter ->
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = filter.label(strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            },
                            leadingIcon = when {
                                filter == EventFeedFilter.CALENDAR -> {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                selected -> {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                else -> null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("events_filter_${filter.rpcValue}"),
                        )
                    }
                }
            }

            // Pinned 52 dp search + Category icon button row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                CompactSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    placeholder = strings.eventsSearchPlaceholder,
                    clearContentDescription = strings.directoryClearSearchCd,
                    onClear = viewModel::onClearSearch,
                    onSearch = {
                        keyboardController?.hide()
                        viewModel.onSearchSubmit()
                    },
                    testTag = "events_search_input",
                    clearButtonTestTag = "events_clear_search_button",
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                )

                Box {
                    CompactHeaderActionButton(
                        icon = Icons.Outlined.Category,
                        contentDescription = strings.eventsCategoryLabel,
                        onClick = { categoryMenuExpanded = true },
                        testTag = "events_category_button",
                        showActiveDot = uiState.selectedCategory != EventCategory.ALL,
                    )
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false },
                        modifier = Modifier.testTag("events_category_menu"),
                    ) {
                        EventCategory.entries.forEach { category ->
                            val isSelected = category == uiState.selectedCategory
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = category.label(strings),
                                        color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                onClick = {
                                    categoryMenuExpanded = false
                                    viewModel.onCategorySelected(category)
                                },
                                modifier = Modifier.testTag("events_category_${category.rpcValue ?: "all"}"),
                            )
                        }
                    }
                }
            }

            if (uiState.selectedCategory != EventCategory.ALL) {
                ActiveFiltersSummaryRow(
                    summaryText = "${strings.eventsCategoryLabel}: ${uiState.selectedCategory.label(strings)}",
                    clearLabel = strings.filterClear,
                    onClear = { viewModel.onCategorySelected(EventCategory.ALL) },
                    rowTestTag = "events_active_filters_row",
                    clearTestTag = "events_active_filters_clear",
                )
            }

            // Body: Calendar mode vs Feed list mode
            if (uiState.selectedFilter == EventFeedFilter.CALENDAR) {
                EventCalendarSection(
                    displayedMonth = uiState.displayedMonth,
                    selectedDay = uiState.selectedDay,
                    events = uiState.calendarEvents,
                    isLoading = uiState.isLoadingCalendar,
                    errorMessage = uiState.calendarErrorMessage,
                    currentLanguage = currentLanguage,
                    onPreviousMonth = viewModel::onPreviousMonth,
                    onNextMonth = viewModel::onNextMonth,
                    onSelectDay = viewModel::onSelectCalendarDay,
                    onEventClick = viewModel::openEventDetail,
                    onRetry = viewModel::retryCalendar,
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                )
            } else {
                val hasFilters = uiState.query.isNotBlank() || uiState.selectedCategory != EventCategory.ALL
                when {
                    uiState.isLoadingInitial && uiState.events.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                                Text(
                                    text = strings.eventsLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null && uiState.events.isEmpty() -> {
                        EventsStatusView(
                            icon = Icons.Outlined.ErrorOutline,
                            title = strings.eventsErrorTitle,
                            message = uiState.errorMessage.orEmpty(),
                            actionLabel = strings.directoryRetry,
                            onAction = viewModel::retryFeed,
                            showCopyError = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    uiState.events.isEmpty() -> {
                        EventsStatusView(
                            icon = Icons.Outlined.EventBusy,
                            title = strings.eventsEmptyTitle,
                            message = strings.eventsEmptyMessage,
                            actionLabel = if (hasFilters) strings.filterClear else null,
                            onAction = if (hasFilters) viewModel::onClearSearchAndCategory else null,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    else -> {
                        LoadMoreOnScroll(
                            listState = feedListState,
                            enabled = uiState.hasMore && !uiState.isLoadingInitial && !uiState.isLoadingMore,
                            hasError = uiState.errorMessage != null,
                            onLoadMore = viewModel::loadMoreFeed,
                        )

                        LazyColumn(
                            state = feedListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                                .testTag("events_feed_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 76.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = uiState.events,
                                key = { index, item -> item.id ?: "event_$index" },
                            ) { index, event ->
                                EventCard(
                                    event = event,
                                    currentLanguage = currentLanguage,
                                    onClick = {
                                        event.id?.takeIf { it.isNotBlank() }?.let(viewModel::openEventDetail)
                                    },
                                    modifier = Modifier.testTag("event_card_$index"),
                                )
                            }

                            if (uiState.isLoadingMore || uiState.errorMessage != null) {
                                item(key = "events_pagination_footer") {
                                    PaginationFooter(
                                        isLoadingMore = uiState.isLoadingMore,
                                        errorMessage = uiState.errorMessage,
                                        onRetry = viewModel::retryFeed,
                                        loadingTestTag = "events_loading_footer",
                                        errorTestTag = "events_error_footer",
                                        retryTestTag = "events_retry_button",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                formViewModel.startCreate(userRole = userRole)
                showEventForm = true
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                )
            },
            text = { Text(strings.eventsCreateButton) },
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 12.dp)
                .testTag("events_create_fab"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventCard(
    event: EventListItem,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val title = event.displayTitle(currentLanguage)
    val categoryLabel = event.categoryLabel(strings)
    val dateTimeText = formatEventDateTime(event.startAt, currentLanguage)
    val venue = event.displayVenue(currentLanguage)
    val imageUrl = event.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = com.example.core.ui.AjmeriCardDefaults.colors(),
        border = com.example.core.ui.AjmeriCardDefaults.border(
            color = if (event.isCancelled) colorScheme.error else colorScheme.outlineVariant,
        ),
        elevation = com.example.core.ui.AjmeriCardDefaults.elevation(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (imageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Category chip + Draft + Cancelled chips
                if (categoryLabel != null || event.isCancelled || event.isDraft) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (event.isDraft) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("event_draft_chip"),
                            ) {
                                Text(
                                    text = strings.eventStatusDraft,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (event.isCancelled) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                                modifier = Modifier.testTag("event_cancelled_chip"),
                            ) {
                                Text(
                                    text = strings.eventsStatusCancelled,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (dateTimeText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = dateTimeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (venue != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventsStatusView(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showCopyError: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (showCopyError && message.isNotBlank()) {
                CopyErrorButton(errorText = message)
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
