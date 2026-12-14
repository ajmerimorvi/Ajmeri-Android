package com.example.feature.events

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.isValidHttpsPhotoUrl
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.model.UserRole
import com.example.feature.directory.DirectoryPerson
import com.example.feature.directory.Family
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class EventPickerTarget {
    FAMILY_SCOPE,
    TARGET_FAMILY,
    TARGET_PERSON,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventFormScreen(
    formViewModel: EventFormViewModel,
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onSaved: (savedEventId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val form = uiState.form

    var activePicker by remember { mutableStateOf<EventPickerTarget?>(null) }

    val availableCategories = remember {
        EventCategory.entries.filter { it != EventCategory.ALL }
    }
    val availableScopes = remember(userRole) {
        if (userRole.isAdmin) {
            listOf(EventAudienceScope.FAMILY, EventAudienceScope.SELECTED, EventAudienceScope.COMMUNITY)
        } else {
            listOf(EventAudienceScope.FAMILY, EventAudienceScope.SELECTED)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_event_form"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) strings.eventFormEditTitle else strings.eventFormCreateTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("event_form_back_button"),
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
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Titles
                OutlinedTextField(
                    value = form.titleGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(titleGu = v) } },
                    label = { Text(strings.eventFieldTitleGu) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_form_title_gu"),
                )
                OutlinedTextField(
                    value = form.titleEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(titleEn = v) } },
                    label = { Text(strings.eventFieldTitleEn) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_form_title_en"),
                )

                // Category selector
                Text(
                    text = strings.eventsCategoryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = form.category == cat,
                            onClick = { formViewModel.updateForm { it.copy(category = cat) } },
                            label = { Text(cat.label(strings)) },
                            modifier = Modifier.testTag("event_form_cat_${cat.rpcValue}"),
                        )
                    }
                }

                // Start Date & Time (required)
                EventDateTimePickerRow(
                    label = strings.eventFieldStartAt,
                    isoDate = form.startDate,
                    hour = form.startHour,
                    minute = form.startMinute,
                    allowClear = false,
                    onDatePicked = { iso -> formViewModel.updateForm { it.copy(startDate = iso) } },
                    onTimePicked = { h, m -> formViewModel.updateForm { it.copy(startHour = h, startMinute = m) } },
                    onClear = {},
                    tagPrefix = "event_form_start",
                )

                // End Date & Time (optional)
                EventDateTimePickerRow(
                    label = strings.eventFieldEndAt,
                    isoDate = form.endDate,
                    hour = form.endHour,
                    minute = form.endMinute,
                    allowClear = true,
                    onDatePicked = { iso -> formViewModel.updateForm { it.copy(endDate = iso) } },
                    onTimePicked = { h, m -> formViewModel.updateForm { it.copy(endHour = h, endMinute = m) } },
                    onClear = { formViewModel.updateForm { it.copy(endDate = "") } },
                    tagPrefix = "event_form_end",
                )

                // Descriptions
                OutlinedTextField(
                    value = form.descriptionGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(descriptionGu = v) } },
                    label = { Text(strings.eventFieldDescGu) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.descriptionEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(descriptionEn = v) } },
                    label = { Text(strings.eventFieldDescEn) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Venue & Address
                OutlinedTextField(
                    value = form.venueGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(venueGu = v) } },
                    label = { Text(strings.eventFieldVenueGu) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.venueEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(venueEn = v) } },
                    label = { Text(strings.eventFieldVenueEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.addressGu,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(addressGu = v) } },
                    label = { Text(strings.eventFieldAddressGu) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.addressEn,
                    onValueChange = { v -> formViewModel.updateForm { it.copy(addressEn = v) } },
                    label = { Text(strings.eventFieldAddressEn) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Event cover image upload (ImageKit ajmeri/events -> image_url)
                val coverContext = LocalContext.current
                val coverPhotoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        formViewModel.uploadCoverImage(coverContext, uri, strings)
                    }
                }
                val cleanCoverUrl = form.imageUrl.trim().takeIf { isValidHttpsPhotoUrl(it) }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_form_cover_image_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.eventFieldImageUrl,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                        if (cleanCoverUrl != null) {
                            AsyncImage(
                                model = cleanCoverUrl,
                                contentDescription = strings.eventFieldImageUrl,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("event_form_cover_preview"),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    coverPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = !uiState.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("event_form_choose_cover_button"),
                            ) {
                                if (uiState.isUploadingImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.photoUploadingLabel)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.eventFormChooseCoverImage)
                                }
                            }
                            if (form.imageUrl.isNotBlank()) {
                                TextButton(
                                    onClick = formViewModel::removeCoverImage,
                                    enabled = !uiState.isBusy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("event_form_remove_cover_button"),
                                ) {
                                    Text(
                                        text = strings.businessFormRemoveMedia,
                                        color = colorScheme.error,
                                    )
                                }
                            }
                        }
                        Text(
                            text = strings.accountProfilePhotoHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        uiState.imageUploadError?.let { uploadErr ->
                            Text(
                                text = uploadErr,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                                modifier = Modifier.testTag("event_form_cover_error"),
                            )
                        }
                    }
                }

                // Enable RSVP switch
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.eventFieldEnableRsvp,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                        )
                        Switch(
                            checked = form.rsvpEnabled,
                            onCheckedChange = { checked ->
                                formViewModel.updateForm { it.copy(rsvpEnabled = checked) }
                            },
                            modifier = Modifier.testTag("event_form_rsvp_switch"),
                        )
                    }
                }

                // Audience Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.eventAudienceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                        )
                        if (uiState.isEditMode) {
                            Text(
                                text = strings.eventAudienceReadOnlyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = form.audienceScope.label(strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                availableScopes.forEach { scope ->
                                    FilterChip(
                                        selected = form.audienceScope == scope,
                                        onClick = {
                                            formViewModel.updateForm { it.copy(audienceScope = scope) }
                                        },
                                        label = { Text(scope.label(strings)) },
                                        modifier = Modifier.testTag("event_form_scope_${scope.rpcValue}"),
                                    )
                                }
                            }
                        }

                        // Family picker (for scope = family, editable on Create, read-only on Edit)
                        if (form.audienceScope == EventAudienceScope.FAMILY) {
                            if (uiState.isEditMode) {
                                form.familyLabel?.takeIf { it.isNotBlank() }?.let { lbl ->
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { activePicker = EventPickerTarget.FAMILY_SCOPE },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("event_form_pick_family_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Group,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = form.familyLabel?.takeIf { it.isNotBlank() }
                                            ?: strings.personSelectFamilyButton,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Selected targets picker (editable in both Create and Edit)
                        if (form.audienceScope == EventAudienceScope.SELECTED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { activePicker = EventPickerTarget.TARGET_FAMILY },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("event_form_add_target_family"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.eventAudienceAddFamily, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { activePicker = EventPickerTarget.TARGET_PERSON },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("event_form_add_target_person"),
                                ) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.eventAudienceAddPerson, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            if (form.targets.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    form.targets.forEach { target ->
                                        InputChip(
                                            selected = false,
                                            onClick = { formViewModel.removeTarget(target.uniqueKey) },
                                            label = {
                                                Text(
                                                    text = target.displayLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = strings.directoryClearSearchCd,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Live audience preview
                        when {
                            uiState.isLoadingPreview -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        text = strings.eventAudiencePreviewLoading,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            uiState.audiencePreview != null -> {
                                val preview = uiState.audiencePreview!!
                                val count = preview.estimatedCount ?: 0
                                val samples = preview.sampleLabels.orEmpty().filter { it.isNotBlank() }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = String.format(strings.eventAudiencePreviewFormat, count),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.onPrimaryContainer,
                                        )
                                        if (samples.isNotEmpty()) {
                                            Text(
                                                text = samples.joinToString(", "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                            uiState.previewError != null -> {
                                CleanErrorBox(message = uiState.previewError.orEmpty())
                            }
                        }
                    }
                }

                // Validation / Submit Errors
                uiState.validationError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err.message(strings),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                uiState.submitError?.let { err ->
                    CleanErrorBox(message = err)
                }

                // Submit Buttons
                if (uiState.isEditMode) {
                    Button(
                        onClick = { formViewModel.submit(publish = false, onSuccess = onSaved) },
                        enabled = !uiState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("event_form_save_changes_button"),
                    ) {
                        if (uiState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.eventSaveChangesButton)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { formViewModel.submit(publish = false, onSuccess = onSaved) },
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("event_form_save_draft_button"),
                        ) {
                            Text(strings.eventSaveDraftButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { formViewModel.submit(publish = true, onSuccess = onSaved) },
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("event_form_publish_button"),
                        ) {
                            if (uiState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.eventPublishButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Similar Events Warning Dialog
    uiState.similarEventsDialog?.let { similarItems ->
        AlertDialog(
            onDismissRequest = formViewModel::dismissSimilarDialog,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = colorScheme.tertiary,
                )
            },
            title = { Text(strings.eventSimilarTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.eventSimilarSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    similarItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.titleGu?.takeIf { it.isNotBlank() } ?: "—",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                formatEventDateTime(item.startAt, currentLanguage)?.let { dt ->
                                    Text(
                                        text = dt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                item.similarityNote?.takeIf { it.isNotBlank() }?.let { note ->
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { formViewModel.confirmSaveAfterSimilarWarning(onSuccess = onSaved) },
                    modifier = Modifier.testTag("event_similar_continue_button"),
                ) {
                    Text(strings.eventSimilarContinue)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = formViewModel::dismissSimilarDialog,
                    modifier = Modifier.testTag("event_similar_back_button"),
                ) {
                    Text(strings.eventSimilarGoBack)
                }
            },
        )
    }

    // Family / Person Search Picker Dialog
    when (activePicker) {
        EventPickerTarget.FAMILY_SCOPE, EventPickerTarget.TARGET_FAMILY -> {
            EventSearchPickerDialog(
                title = strings.personPickerFamilyTitle,
                searchHint = strings.personPickerFamilySearchHint,
                emptyText = strings.personPickerFamilyEmpty,
                onSearch = { q -> formViewModel.searchFamilies(q) },
                itemKey = { it.id.ifBlank { it.hashCode().toString() } },
                itemTitle = { fam -> fam.displayHeadName(currentLanguage) },
                itemSubtitle = { fam ->
                    listOfNotNull(
                        fam.displayLocationLine(currentLanguage),
                        fam.familyCode?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ").takeIf { it.isNotBlank() }
                },
                onSelect = { fam ->
                    val id = fam.id.trim().takeIf { it.isNotEmpty() } ?: return@EventSearchPickerDialog
                    val lbl = fam.displayHeadName(currentLanguage)
                    if (activePicker == EventPickerTarget.FAMILY_SCOPE) {
                        formViewModel.updateForm { it.copy(familyId = id, familyLabel = lbl) }
                    } else {
                        formViewModel.addTarget(
                            EventTargetSelection(
                                targetType = "family",
                                targetId = id,
                                displayLabel = lbl,
                            ),
                        )
                    }
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }

        EventPickerTarget.TARGET_PERSON -> {
            EventSearchPickerDialog(
                title = strings.relPersonPickerTitle,
                searchHint = strings.relPersonPickerSearchHint,
                emptyText = strings.relPersonPickerEmpty,
                onSearch = { q -> formViewModel.searchPersons(q) },
                itemKey = { it.id ?: it.hashCode().toString() },
                itemTitle = { p -> p.displayFullName(currentLanguage) },
                itemSubtitle = { p ->
                    listOfNotNull(
                        p.personCode?.takeIf { it.isNotBlank() },
                        p.displaySubCasteAndVillageLine(currentLanguage),
                    ).joinToString(" • ").takeIf { it.isNotBlank() }
                },
                onSelect = { person ->
                    val id = person.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@EventSearchPickerDialog
                    val lbl = person.displayFullName(currentLanguage)
                    formViewModel.addTarget(
                        EventTargetSelection(
                            targetType = "person",
                            targetId = id,
                            displayLabel = lbl,
                        ),
                    )
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }

        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDateTimePickerRow(
    label: String,
    isoDate: String,
    hour: Int,
    minute: Int,
    allowClear: Boolean,
    onDatePicked: (String) -> Unit,
    onTimePicked: (Int, Int) -> Unit,
    onClear: () -> Unit,
    tagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val timeLabel = String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )
                if (allowClear && isoDate.isNotBlank()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.personDateClearCd,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_date_button"),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = isoDate.ifBlank { strings.eventFieldPickDate },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    enabled = isoDate.isNotBlank(),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_time_button"),
                ) {
                    Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isoDate.isNotBlank()) timeLabel else strings.eventFieldPickTime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(isoDate) { parseIsoDateToUtcMillis(isoDate) }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDatePicked(utcMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour.coerceIn(0, 23),
            initialMinute = minute.coerceIn(0, 59),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.eventFieldPickTime) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimePicked(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }
}

@Composable
private fun <T> EventSearchPickerDialog(
    title: String,
    searchHint: String,
    emptyText: String,
    onSearch: suspend (String) -> Result<List<T>>,
    itemKey: (T) -> String,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<T>>(emptyList()) }
    var reloadNonce by remember { mutableStateOf(0) }

    LaunchedEffect(query, reloadNonce) {
        delay(250L)
        isLoading = true
        errorMessage = null
        val res = onSearch(query)
        res.fold(
            onSuccess = { items ->
                results = items
                isLoading = false
            },
            onFailure = { err ->
                results = emptyList()
                errorMessage = formatCleanSupabaseError(err)
                isLoading = false
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 300.dp),
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                        errorMessage != null -> {
                            CleanErrorBox(
                                message = errorMessage.orEmpty(),
                                onRetry = { reloadNonce++ },
                            )
                        }
                        results.isEmpty() -> {
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(results, key = itemKey) { item ->
                                    Surface(
                                        onClick = { onSelect(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = itemTitle(item),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colorScheme.onSurface,
                                            )
                                            itemSubtitle(item)?.let { sub ->
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.businessReportCancel)
            }
        },
    )
}

private fun parseIsoDateToUtcMillis(isoDate: String): Long? {
    val trimmed = isoDate.trim()
    if (trimmed.length < 10) return null
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        fmt.parse(trimmed.take(10))?.time
    }.getOrNull()
}

private fun utcMillisToIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}
