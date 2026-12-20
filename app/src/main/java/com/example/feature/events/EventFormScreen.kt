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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.directory.Family
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class EventPickerTarget {
    FAMILY_SCOPE,
    TARGET_FAMILY,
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

    LaunchedEffect(userRole) {
        formViewModel.syncUserRole(userRole)
    }

    val availableCategories = remember {
        EventCategory.entries.filter { it != EventCategory.ALL }
    }
    val availableScopes = remember(userRole) {
        availableAudienceScopes(userRole)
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

                        // Selected families picker (families only; editable in both Create and Edit)
                        if (form.audienceScope == EventAudienceScope.SELECTED) {
                            OutlinedButton(
                                onClick = { activePicker = EventPickerTarget.TARGET_FAMILY },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("event_form_add_target_family"),
                            ) {
                                Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                val count = form.targets.size
                                Text(
                                    text = if (count > 0) {
                                        "${strings.eventAudienceAddFamily} ($count)"
                                    } else {
                                        strings.eventAudienceAddFamily
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (form.targets.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("event_form_selected_families_chips"),
                                ) {
                                    form.targets.forEach { target ->
                                        InputChip(
                                            selected = true,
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

    // Family Picker Dialog (browse whole directory, search, sub-caste/village filters, Show more)
    when (activePicker) {
        EventPickerTarget.FAMILY_SCOPE -> {
            EventFamilyPickerDialog(
                formViewModel = formViewModel,
                currentLanguage = currentLanguage,
                multiSelect = false,
                selectedTargets = emptyList(),
                onSingleSelect = { fam ->
                    val id = fam.id.trim().takeIf { it.isNotEmpty() } ?: return@EventFamilyPickerDialog
                    formViewModel.updateForm {
                        it.copy(familyId = id, familyLabel = fam.displayHeadName(currentLanguage))
                    }
                    activePicker = null
                },
                onToggleTarget = { _, _ -> },
                onRemoveTarget = {},
                onDismiss = { activePicker = null },
            )
        }

        EventPickerTarget.TARGET_FAMILY -> {
            EventFamilyPickerDialog(
                formViewModel = formViewModel,
                currentLanguage = currentLanguage,
                multiSelect = true,
                selectedTargets = form.targets.filter { it.targetType.equals("family", ignoreCase = true) },
                onSingleSelect = {},
                onToggleTarget = { familyId, label ->
                    formViewModel.toggleFamilyTarget(familyId, label)
                },
                onRemoveTarget = { uniqueKey ->
                    formViewModel.removeTarget(uniqueKey)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventFamilyPickerDialog(
    formViewModel: EventFormViewModel,
    currentLanguage: AppLanguage,
    multiSelect: Boolean,
    selectedTargets: List<EventTargetSelection>,
    onSingleSelect: (Family) -> Unit,
    onToggleTarget: (familyId: String, label: String) -> Unit,
    onRemoveTarget: (uniqueKey: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var selectedSubCaste by remember { mutableStateOf<String?>(null) }
    var selectedVillage by remember { mutableStateOf<String?>(null) }
    var subCasteOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var villageOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSubCasteMenu by remember { mutableStateOf(false) }
    var showVillageMenu by remember { mutableStateOf(false) }

    var families by remember { mutableStateOf<List<Family>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableStateOf(0) }

    val selectedIds = remember(selectedTargets) {
        selectedTargets.map { it.targetId }.toHashSet()
    }

    // Load filter options once from get_directory_filter_options
    LaunchedEffect(currentLanguage) {
        subCasteOptions = formViewModel.getSubCasteFilterOptions(currentLanguage).getOrDefault(emptyList())
        villageOptions = formViewModel.getVillageFilterOptions(currentLanguage).getOrDefault(emptyList())
    }

    // Browse directory immediately without requiring typing; re-query on search/filter change
    LaunchedEffect(query, selectedSubCaste, selectedVillage, reloadNonce) {
        if (query.isNotEmpty()) {
            delay(250L)
        }
        isLoading = true
        errorMessage = null
        formViewModel.searchFamilies(
            query = query,
            subCaste = selectedSubCaste,
            village = selectedVillage,
            offset = 0,
            limit = EventFormViewModel.FAMILY_PICKER_PAGE_SIZE,
        ).fold(
            onSuccess = { items ->
                families = items
                hasMore = items.size >= EventFormViewModel.FAMILY_PICKER_PAGE_SIZE
                isLoading = false
            },
            onFailure = { err ->
                families = emptyList()
                hasMore = false
                errorMessage = formatCleanSupabaseError(err)
                isLoading = false
            },
        )
    }

    fun loadMore() {
        if (isLoading || isLoadingMore || !hasMore) return
        val nextOffset = families.size
        scope.launch {
            isLoadingMore = true
            formViewModel.searchFamilies(
                query = query,
                subCaste = selectedSubCaste,
                village = selectedVillage,
                offset = nextOffset,
                limit = EventFormViewModel.FAMILY_PICKER_PAGE_SIZE,
            ).fold(
                onSuccess = { page ->
                    val seen = families.map { it.id }.toHashSet()
                    val unique = page.filter { seen.add(it.id) }
                    families = families + unique
                    hasMore = page.size >= EventFormViewModel.FAMILY_PICKER_PAGE_SIZE
                },
                onFailure = { err ->
                    errorMessage = formatCleanSupabaseError(err)
                },
            )
            isLoadingMore = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (multiSelect) strings.eventAudienceSelected else strings.personPickerFamilyTitle,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (multiSelect && selectedTargets.isNotEmpty()) {
                    Text(
                        text = String.format(strings.eventFamilyPickerSelectedCountFormat, selectedTargets.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Search by name or family code
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = strings.eventFamilyPickerSearchHint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.directoryClearSearchCd,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_family_picker_search"),
                )

                // Sub-caste & Village/City filters (from get_directory_filter_options)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box {
                        FilterChip(
                            selected = selectedSubCaste != null,
                            onClick = { showSubCasteMenu = true },
                            leadingIcon = {
                                Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = selectedSubCaste ?: strings.eventFamilyPickerAllSubCastes,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag("event_family_picker_subcaste_filter"),
                        )
                        DropdownMenu(
                            expanded = showSubCasteMenu,
                            onDismissRequest = { showSubCasteMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.eventFamilyPickerAllSubCastes) },
                                onClick = {
                                    selectedSubCaste = null
                                    showSubCasteMenu = false
                                },
                            )
                            subCasteOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        selectedSubCaste = opt
                                        showSubCasteMenu = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        FilterChip(
                            selected = selectedVillage != null,
                            onClick = { showVillageMenu = true },
                            label = {
                                Text(
                                    text = selectedVillage ?: strings.eventFamilyPickerAllVillages,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag("event_family_picker_village_filter"),
                        )
                        DropdownMenu(
                            expanded = showVillageMenu,
                            onDismissRequest = { showVillageMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.eventFamilyPickerAllVillages) },
                                onClick = {
                                    selectedVillage = null
                                    showVillageMenu = false
                                },
                            )
                            villageOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        selectedVillage = opt
                                        showVillageMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Multi-select chips inside the picker
                if (multiSelect && selectedTargets.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 84.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        selectedTargets.forEach { target ->
                            InputChip(
                                selected = true,
                                onClick = { onRemoveTarget(target.uniqueKey) },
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

                // Family list with Show more pagination
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp),
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        errorMessage != null && families.isEmpty() -> CleanErrorBox(
                            message = errorMessage.orEmpty(),
                            onRetry = { reloadNonce++ },
                        )
                        families.isEmpty() -> Text(
                            text = strings.personPickerFamilyEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_family_picker_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(
                                items = families,
                                key = { it.id.ifBlank { it.hashCode().toString() } },
                            ) { fam ->
                                val isSelected = multiSelect && fam.id in selectedIds
                                val title = fam.displayHeadName(currentLanguage)
                                val sub = listOfNotNull(
                                    fam.familyCode?.takeIf { it.isNotBlank() },
                                    fam.displayLocationLine(currentLanguage),
                                ).joinToString(" • ").takeIf { it.isNotBlank() }

                                Surface(
                                    onClick = {
                                        val cleanId = fam.id.trim()
                                        if (cleanId.isEmpty()) return@Surface
                                        if (multiSelect) {
                                            onToggleTarget(cleanId, title)
                                        } else {
                                            onSingleSelect(fam)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                                    border = if (isSelected) BorderStroke(1.dp, colorScheme.primary) else null,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                            )
                                            if (sub != null) {
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = colorScheme.outlineVariant)
                            }

                            if (hasMore) {
                                item(key = "show_more") {
                                    TextButton(
                                        onClick = ::loadMore,
                                        enabled = !isLoadingMore,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("event_family_picker_show_more"),
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(strings.eventFamilyPickerShowMore)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (multiSelect) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("event_family_picker_done"),
                ) {
                    Text(strings.eventFamilyPickerDone)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(strings.businessReportCancel)
                }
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
