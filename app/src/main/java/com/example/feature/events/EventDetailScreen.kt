package com.example.feature.events

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.events.invitation.InvitationCardDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    detailState: EventDetailUiState,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRsvpResponseSelected: (RsvpResponseOption) -> Unit,
    onRsvpGuestsDelta: (Int) -> Unit,
    onRsvpNoteChanged: (String) -> Unit,
    onSaveRsvp: () -> Unit,
    onClearRsvp: () -> Unit,
    modifier: Modifier = Modifier,
    userDisplayName: String? = null,
    onEditEvent: ((String, EventDetail) -> Unit)? = null,
    onPublishEvent: (() -> Unit)? = null,
    onCancelEvent: ((String?) -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onOpenCoOrganizers: (() -> Unit)? = null,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val loadedState = detailState as? EventDetailUiState.Loaded
    val loadedDetail = loadedState?.detail
    val canManage = loadedState?.permissions?.canManage == true
    val isOwner = loadedState?.permissions?.isOwner == true
    val hasManageCallbacks = onEditEvent != null || onPublishEvent != null ||
        onCancelEvent != null || onOpenHistory != null || onOpenCoOrganizers != null

    var manageMenuExpanded by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showInvitationCard by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_event_detail"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.eventDetailTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("event_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    if (loadedDetail != null) {
                        IconButton(
                            onClick = {
                                shareEventText(
                                    context = context,
                                    text = loadedDetail.shareText(currentLanguage, strings),
                                    chooserTitle = strings.eventActionShare,
                                )
                            },
                            modifier = Modifier.testTag("event_detail_top_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.eventActionShare,
                            )
                        }

                        if (canManage && hasManageCallbacks) {
                            Box {
                                IconButton(
                                    onClick = { manageMenuExpanded = true },
                                    modifier = Modifier.testTag("event_detail_manage_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = strings.eventManageCd,
                                    )
                                }
                                DropdownMenu(
                                    expanded = manageMenuExpanded,
                                    onDismissRequest = { manageMenuExpanded = false },
                                    modifier = Modifier.testTag("event_detail_manage_menu"),
                                ) {
                                    if (onEditEvent != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.eventManageEdit) },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                            onClick = {
                                                manageMenuExpanded = false
                                                onEditEvent(loadedState.eventId, loadedDetail)
                                            },
                                            modifier = Modifier.testTag("event_manage_edit"),
                                        )
                                    }
                                    if (loadedDetail.isDraft && onPublishEvent != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.eventManagePublish) },
                                            leadingIcon = { Icon(Icons.Outlined.Publish, contentDescription = null) },
                                            onClick = {
                                                manageMenuExpanded = false
                                                showPublishDialog = true
                                            },
                                            modifier = Modifier.testTag("event_manage_publish"),
                                        )
                                    }
                                    if (!loadedDetail.isCancelled && onCancelEvent != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.eventManageCancel, color = colorScheme.error) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.Cancel,
                                                    contentDescription = null,
                                                    tint = colorScheme.error,
                                                )
                                            },
                                            onClick = {
                                                manageMenuExpanded = false
                                                showCancelDialog = true
                                            },
                                            modifier = Modifier.testTag("event_manage_cancel"),
                                        )
                                    }
                                    if (onOpenHistory != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.eventManageHistory) },
                                            leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                            onClick = {
                                                manageMenuExpanded = false
                                                onOpenHistory()
                                            },
                                            modifier = Modifier.testTag("event_manage_history"),
                                        )
                                    }
                                    if (isOwner && onOpenCoOrganizers != null) {
                                        DropdownMenuItem(
                                            text = { Text(strings.eventManageCoOrganizers) },
                                            leadingIcon = { Icon(Icons.Outlined.Group, contentDescription = null) },
                                            onClick = {
                                                manageMenuExpanded = false
                                                onOpenCoOrganizers()
                                            },
                                            modifier = Modifier.testTag("event_manage_co_organizers"),
                                        )
                                    }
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
                EventDetailUiState.Closed -> Unit

                is EventDetailUiState.Loading -> {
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
                                text = strings.eventDetailLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is EventDetailUiState.NotFound -> {
                    EventsStatusView(
                        icon = Icons.Outlined.EventBusy,
                        title = strings.eventDetailNotFound,
                        message = strings.eventsEmptyMessage,
                        actionLabel = null,
                        onAction = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is EventDetailUiState.Error -> {
                    EventsStatusView(
                        icon = Icons.Outlined.ErrorOutline,
                        title = strings.eventDetailErrorTitle,
                        message = detailState.message,
                        actionLabel = strings.directoryRetry,
                        onAction = onRetryClick,
                        showCopyError = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is EventDetailUiState.Loaded -> {
                    EventDetailLoadedContent(
                        state = detailState,
                        currentLanguage = currentLanguage,
                        onOpenInvitationCard = { showInvitationCard = true },
                        onRsvpResponseSelected = onRsvpResponseSelected,
                        onRsvpGuestsDelta = onRsvpGuestsDelta,
                        onRsvpNoteChanged = onRsvpNoteChanged,
                        onSaveRsvp = onSaveRsvp,
                        onClearRsvp = onClearRsvp,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }

    if (showPublishDialog && onPublishEvent != null) {
        EventPublishConfirmDialog(
            isBusy = loadedState?.isManageActionBusy == true,
            onConfirm = {
                showPublishDialog = false
                onPublishEvent()
            },
            onDismiss = { showPublishDialog = false },
        )
    }

    if (showCancelDialog && onCancelEvent != null) {
        EventCancelDialog(
            isBusy = loadedState?.isManageActionBusy == true,
            onConfirm = { reason ->
                showCancelDialog = false
                onCancelEvent(reason)
            },
            onDismiss = { showCancelDialog = false },
        )
    }
    if (showInvitationCard && loadedDetail != null && !loadedDetail.isCancelled) {
        InvitationCardDialog(
            detail = loadedDetail,
            appLanguage = currentLanguage,
            defaultHostName = userDisplayName,
            onDismiss = { showInvitationCard = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventDetailLoadedContent(
    state: EventDetailUiState.Loaded,
    currentLanguage: AppLanguage,
    onOpenInvitationCard: () -> Unit,
    onRsvpResponseSelected: (RsvpResponseOption) -> Unit,
    onRsvpGuestsDelta: (Int) -> Unit,
    onRsvpNoteChanged: (String) -> Unit,
    onSaveRsvp: () -> Unit,
    onClearRsvp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val detail = state.detail

    val title = detail.displayTitle(currentLanguage)
    val categoryLabel = detail.categoryLabel(strings)
    val dateTimeRange = formatEventDateTimeRange(detail.startAt, detail.endAt, currentLanguage)
    val venue = detail.displayVenue(currentLanguage)
    val address = detail.displayAddress(currentLanguage)
    val description = detail.displayDescription(currentLanguage)
    val mapsQuery = detail.mapsSearchQuery(currentLanguage)
    val imageUrl = detail.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    val infoRows = buildList {
        dateTimeRange?.let { add(Triple(Icons.Outlined.Schedule, strings.eventDetailDateTime, it)) }
        venue?.let { add(Triple(Icons.Outlined.LocationOn, strings.eventDetailVenue, it)) }
        address?.let { add(Triple(Icons.Outlined.Home, strings.eventDetailAddress, it)) }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Optional Hero Image
        if (imageUrl != null && !imageFailed) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("event_detail_image"),
            )
        }

        // Title + Chips + Actions Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.manageActionError?.let { err ->
                    CleanErrorBox(message = err)
                }

                if (categoryLabel != null || detail.isCancelled || detail.isDraft) {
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        if (detail.isDraft) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("event_detail_draft_chip"),
                            ) {
                                Text(
                                    text = strings.eventStatusDraft,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        if (detail.isCancelled) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                                modifier = Modifier.testTag("event_detail_cancelled_chip"),
                            ) {
                                Text(
                                    text = strings.eventsStatusCancelled,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                    modifier = Modifier.testTag("event_detail_title"),
                )

                // Add to calendar button
                Button(
                    onClick = {
                        addEventToPhoneCalendar(
                            context = context,
                            title = title,
                            startAt = detail.startAt,
                            endAt = detail.endAt,
                            location = mapsQuery,
                            description = description,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("event_detail_add_calendar_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.eventActionAddToCalendar)
                }

                // Open in Maps + Share buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (mapsQuery != null) {
                        FilledTonalButton(
                            onClick = { openMapsSearch(context, mapsQuery) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("event_detail_maps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.eventActionOpenInMaps)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            shareEventText(
                                context = context,
                                text = detail.shareText(currentLanguage, strings),
                                chooserTitle = strings.eventActionShare,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .then(if (mapsQuery != null) Modifier.weight(1f) else Modifier.fillMaxWidth())
                            .height(48.dp)
                            .testTag("event_detail_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.eventActionShare)
                    }
                }

                // Digital Invitation Card button — shown on every non-cancelled event
                if (!detail.isCancelled) {
                    FilledTonalButton(
                        onClick = onOpenInvitationCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("event_detail_invitation_card_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.eventInvitationAction)
                    }
                }
            }
        }

        // Date/Time, Venue, Address details card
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
                    infoRows.forEachIndexed { index, (icon, label, value) ->
                        EventInfoRow(
                            icon = icon,
                            label = label,
                            value = value,
                        )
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

        // Description card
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
                            text = strings.eventDetailDescription,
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

        // RSVP block — shown ONLY if rsvp_enabled is true and status is "published"
        if (detail.canRsvp) {
            EventRsvpSection(
                rsvp = state.rsvp,
                currentLanguage = currentLanguage,
                onSelectResponse = onRsvpResponseSelected,
                onGuestsDelta = onRsvpGuestsDelta,
                onNoteChanged = onRsvpNoteChanged,
                onSaveRsvp = onSaveRsvp,
                onClearRsvp = onClearRsvp,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun EventInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
            )
        }
    }
}

private fun addEventToPhoneCalendar(
    context: Context,
    title: String,
    startAt: String?,
    endAt: String?,
    location: String?,
    description: String?,
) {
    val startMillis = parseIsoTimestampMillis(startAt)
    val endMillis = parseIsoTimestampMillis(endAt)
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        if (startMillis != null) {
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        }
        if (endMillis != null && (startMillis == null || endMillis >= startMillis)) {
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
        if (!location.isNullOrBlank()) {
            putExtra(CalendarContract.Events.EVENT_LOCATION, location)
        }
        if (!description.isNullOrBlank()) {
            putExtra(CalendarContract.Events.DESCRIPTION, description)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun openMapsSearch(context: Context, query: String) {
    val encoded = Uri.encode(query)
    val url = "https://www.google.com/maps/search/?api=1&query=$encoded"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

private fun shareEventText(
    context: Context,
    text: String,
    chooserTitle: String,
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}
