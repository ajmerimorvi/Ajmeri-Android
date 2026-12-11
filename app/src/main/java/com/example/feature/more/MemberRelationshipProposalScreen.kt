package com.example.feature.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import com.example.feature.admin.OptionalIsoDateField
import com.example.feature.admin.RelationshipTypeOption
import com.example.feature.tree.TreeSearchHit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberRelationshipProposalScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelKey: String = "member_relationship_proposal_vm",
) {
    BackHandler(onBack = onBackClick)

    val viewModel: MemberRelationshipProposalViewModel = viewModel(key = viewModelKey)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val personALabel = when (uiState.relationshipType) {
        RelationshipTypeOption.PARENT_CHILD -> strings.memberRelParentLabel
        RelationshipTypeOption.SPOUSE -> strings.memberRelPerson1Label
    }
    val personBLabel = when (uiState.relationshipType) {
        RelationshipTypeOption.PARENT_CHILD -> strings.memberRelChildLabel
        RelationshipTypeOption.SPOUSE -> strings.memberRelPerson2Label
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_member_relationship_proposal"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.memberRelTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("member_rel_back_button"),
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
            if (uiState.submittedSuccess) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("member_rel_success_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(52.dp),
                            )
                            Text(
                                text = strings.memberRelSuccessMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("member_rel_success_message"),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = viewModel::resetForAnother,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("member_rel_suggest_another"),
                                ) {
                                    Text(strings.memberRelSuggestAnotherButton)
                                }
                                Button(
                                    onClick = onBackClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("member_rel_done_button"),
                                ) {
                                    Text(strings.personDateOk)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = strings.memberRelSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )

                    // Relationship type selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.memberRelTypeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurface,
                        )
                        val options = listOf(
                            RelationshipTypeOption.PARENT_CHILD to strings.memberRelTypeParentChild,
                            RelationshipTypeOption.SPOUSE to strings.memberRelTypeSpouse,
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("member_rel_type_selector"),
                        ) {
                            options.forEachIndexed { index, (option, label) ->
                                SegmentedButton(
                                    selected = uiState.relationshipType == option,
                                    onClick = { viewModel.selectRelationshipType(option) },
                                    enabled = !uiState.isSubmitting,
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = options.size,
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = when (option) {
                                                RelationshipTypeOption.PARENT_CHILD -> Icons.Outlined.FamilyRestroom
                                                RelationshipTypeOption.SPOUSE -> Icons.Outlined.FavoriteBorder
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("member_rel_type_${option.value}"),
                                ) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Person A picker (Parent / Person 1)
                    TreePersonInlinePicker(
                        label = personALabel,
                        state = uiState.personA,
                        enabled = !uiState.isSubmitting,
                        onQueryChanged = viewModel::onPersonAQueryChanged,
                        onSelectPerson = viewModel::selectPersonA,
                        onClearPerson = viewModel::clearPersonA,
                        testTagPrefix = "member_rel_person_a",
                    )

                    // Person B picker (Child / Person 2)
                    TreePersonInlinePicker(
                        label = personBLabel,
                        state = uiState.personB,
                        enabled = !uiState.isSubmitting,
                        onQueryChanged = viewModel::onPersonBQueryChanged,
                        onSelectPerson = viewModel::selectPersonB,
                        onClearPerson = viewModel::clearPersonB,
                        testTagPrefix = "member_rel_person_b",
                    )

                    // Optional dates
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OptionalIsoDateField(
                            label = strings.relAddValidFromLabel,
                            value = uiState.validFrom,
                            onValueSelected = viewModel::onValidFromChanged,
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier.weight(1f),
                            testTag = "member_rel_valid_from",
                        )
                        OptionalIsoDateField(
                            label = strings.relAddValidToLabel,
                            value = uiState.validTo,
                            onValueSelected = viewModel::onValidToChanged,
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier.weight(1f),
                            testTag = "member_rel_valid_to",
                        )
                    }

                    // Optional note (max 500 chars)
                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = viewModel::onNoteChanged,
                        label = { Text(strings.memberRelNoteLabel) },
                        placeholder = { Text(strings.memberRelNotePlaceholder) },
                        supportingText = {
                            Text(
                                text = "${uiState.note.length} / $MEMBER_RELATIONSHIP_NOTE_MAX_LEN",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End,
                            )
                        },
                        enabled = !uiState.isSubmitting,
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("member_rel_note_field"),
                    )

                    if (!uiState.validationError.isNullOrBlank()) {
                        Text(
                            text = uiState.validationError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("member_rel_validation_error"),
                        )
                    }

                    if (!uiState.submitError.isNullOrBlank()) {
                        CleanErrorBox(
                            message = uiState.submitError!!,
                            onRetry = null,
                            modifier = Modifier.testTag("member_rel_submit_error"),
                        )
                    }

                    Button(
                        onClick = { viewModel.submit(strings) },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("member_rel_submit_button"),
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.memberRelSubmitting)
                        } else {
                            Text(strings.memberRelSubmitButton)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TreePersonInlinePicker(
    label: String,
    state: PersonSearchPickerState,
    enabled: Boolean,
    onQueryChanged: (String) -> Unit,
    onSelectPerson: (TreeSearchHit) -> Unit,
    onClearPerson: () -> Unit,
    testTagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_section"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )

            val selected = state.selectedPerson
            if (selected != null) {
                InputChip(
                    selected = true,
                    onClick = { if (enabled) onClearPerson() },
                    enabled = enabled,
                    label = {
                        Text(
                            text = selected.cleanDisplayName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                    },
                    avatar = {
                        SmallPersonAvatar(
                            photoUrl = selected.safePhotoUrl,
                            initial = selected.avatarInitial,
                            contentDescription = selected.cleanDisplayName,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.memberRelRemovePersonCd,
                            modifier = Modifier.size(InputChipDefaults.IconSize),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("${testTagPrefix}_chip"),
                )
            } else {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChanged,
                    placeholder = {
                        Text(
                            text = strings.memberRelSearchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        when {
                            state.isSearching -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                            state.query.isNotEmpty() -> {
                                IconButton(onClick = { onQueryChanged("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = strings.directoryClearSearchCd,
                                    )
                                }
                            }
                        }
                    },
                    enabled = enabled,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_search"),
                )

                val trimmedLen = state.query.trim().length
                when {
                    trimmedLen in 1 until MEMBER_RELATIONSHIP_SEARCH_MIN_CHARS -> {
                        Text(
                            text = strings.memberRelSearchMinCharsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    !state.searchError.isNullOrBlank() -> {
                        CleanErrorBox(
                            message = state.searchError,
                            onRetry = null,
                            modifier = Modifier.testTag("${testTagPrefix}_error"),
                        )
                    }

                    state.hasSearched && !state.isSearching && state.results.isEmpty() -> {
                        Text(
                            text = strings.memberRelSearchEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("${testTagPrefix}_empty"),
                        )
                    }

                    state.results.isNotEmpty() -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surface,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.results.forEachIndexed { index, hit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = enabled, role = Role.Button) {
                                                onSelectPerson(hit)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("${testTagPrefix}_result_$index"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            val safeUrl = hit.safePhotoUrl
                                            if (safeUrl != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(safeUrl)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = hit.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape),
                                                )
                                            } else {
                                                Text(
                                                    text = hit.avatarInitial,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                        Text(
                                            text = hit.cleanDisplayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (index < state.results.lastIndex) {
                                        HorizontalDivider(
                                            color = colorScheme.outlineVariant.copy(alpha = 0.4f),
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

@Composable
private fun SmallPersonAvatar(
    photoUrl: String?,
    initial: String,
    contentDescription: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (photoUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onPrimaryContainer,
            )
        }
    }
}
