package com.example.feature.directory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CopyErrorButton
import com.example.core.ui.FullScreenImageViewer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonProfileScreen(
    profileState: PersonProfileState,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRelativeClick: (String) -> Unit,
    onFamilyClick: (String) -> Unit,
    onViewFamilyTree: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val loadedState = profileState as? PersonProfileState.Loaded
    val loadedDetails = loadedState?.details
    val linkedFamilyId = loadedState?.families
        ?.sortedByDescending { it.isPrimary == true }
        ?.firstOrNull { !it.familyRecordId.isNullOrBlank() }
        ?.familyRecordId

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_person_profile"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.personProfileTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("person_profile_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    if (loadedDetails != null) {
                        IconButton(
                            onClick = {
                                shareFamilyText(
                                    context = context,
                                    text = loadedDetails.shareText(
                                        language = currentLanguage,
                                        strings = strings,
                                    ),
                                    chooserTitle = strings.profileShareLabel,
                                )
                            },
                            modifier = Modifier.testTag("person_profile_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.profileShareCd,
                            )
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
            when (profileState) {
                is PersonProfileState.Loading -> {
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
                                text = strings.personsLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is PersonProfileState.NotAvailable -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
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
                                    .background(colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOff,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Text(
                                text = strings.personProfileNotAvailable,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("person_profile_not_available"),
                            )
                        }
                    }
                }

                is PersonProfileState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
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
                                    .background(colorScheme.errorContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = colorScheme.onErrorContainer,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Text(
                                text = strings.profileErrorTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = profileState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("person_profile_error_message"),
                            )
                            CopyErrorButton(errorText = profileState.message)
                            Button(
                                onClick = onRetryClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("person_profile_retry_button"),
                            ) {
                                Text(strings.directoryRetry)
                            }
                        }
                    }
                }

                is PersonProfileState.Loaded -> {
                    PersonProfileLoadedContent(
                        state = profileState,
                        currentLanguage = currentLanguage,
                        onRelativeClick = onRelativeClick,
                        onFamilyClick = onFamilyClick,
                        onViewFamilyTree = onViewFamilyTree,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonProfileLoadedContent(
    state: PersonProfileState.Loaded,
    currentLanguage: AppLanguage,
    onRelativeClick: (String) -> Unit,
    onFamilyClick: (String) -> Unit,
    onViewFamilyTree: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val details = state.details

    val fullName = details.displayFullName(currentLanguage)
    val personCode = details.personCode?.trim()?.takeIf { it.isNotEmpty() }
    val familyCode = details.familyCode?.trim()?.takeIf { it.isNotEmpty() }
    val isDeceased = details.isDeceased == true
    val biography = details.displayBiography(currentLanguage)
    val mapUrl = details.safeHttpsMapUrl
    val mobiles = details.cleanMobileNumbers
    val linkedFamilyId = state.families
        .sortedByDescending { it.isPrimary == true }
        .firstOrNull { !it.familyRecordId.isNullOrBlank() }
        ?.familyRecordId
    var viewerPhotoUrl by remember(details.safePhotoUrl) { mutableStateOf<String?>(null) }

    viewerPhotoUrl?.let { url ->
        FullScreenImageViewer(
            imageUrl = url,
            title = fullName,
            onDismiss = { viewerPhotoUrl = null },
        )
    }

    val infoItems = buildList {
        details.displayFatherName(currentLanguage)?.let {
            add(Triple(Icons.Outlined.Person, strings.profileFatherName, it))
        }
        details.gender?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(Triple(Icons.Outlined.Wc, strings.personGender, it))
        }
        details.dateOfBirth?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(Triple(Icons.Outlined.Cake, strings.personDateOfBirth, it))
        }
        details.dateOfDeath?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(Triple(Icons.Outlined.EventBusy, strings.personDateOfDeath, it))
        }
        details.displaySubCaste(currentLanguage)?.let {
            add(Triple(Icons.Outlined.Groups, strings.profileSubCaste, it))
        }
        details.displayVillageCity(currentLanguage)?.let {
            add(Triple(Icons.Outlined.LocationCity, strings.profileVillageCity, it))
        }
        details.displayArea(currentLanguage)?.let {
            add(Triple(Icons.Outlined.LocationOn, strings.profileArea, it))
        }
        details.displayAddress(currentLanguage)?.let {
            add(Triple(Icons.Outlined.Home, strings.profileAddress, it))
        }
    }

    val parents = state.relationships.filter { it.normalizedRelation == "parent" }
    val spouses = state.relationships.filter { it.normalizedRelation == "spouse" }
    val children = state.relationships.filter { it.normalizedRelation == "child" }
    val hasRelatives = parents.isNotEmpty() || spouses.isNotEmpty() || children.isNotEmpty()

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PersonAvatarLarge(
                    photoUrl = details.safePhotoUrl,
                    initial = details.avatarInitial(currentLanguage),
                    contentDescription = fullName,
                    onPhotoClick = details.safePhotoUrl?.let { url -> { viewerPhotoUrl = url } },
                )

                Text(
                    text = fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("person_profile_name"),
                )

                if (personCode != null || familyCode != null || isDeceased) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (personCode != null) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                            ) {
                                Text(
                                    text = personCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        if (familyCode != null) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                            ) {
                                Text(
                                    text = familyCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        if (isDeceased) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerHighest,
                                contentColor = colorScheme.onSurfaceVariant,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                modifier = Modifier.testTag("person_deceased_badge"),
                            ) {
                                Text(
                                    text = strings.personDeceasedBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                // View family tree entry point (hidden for visitors)
                if (onViewFamilyTree != null) {
                    Button(
                        onClick = { onViewFamilyTree(state.personId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(48.dp)
                            .testTag("person_profile_view_tree_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.viewFamilyTreeButton)
                    }
                }

                // Optional Maps + Share actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (mapUrl != null) {
                        FilledTonalButton(
                            onClick = { openHttpsUrl(context, mapUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("person_profile_maps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.profileOpenInMaps)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            shareFamilyText(
                                context = context,
                                text = details.shareText(
                                    language = currentLanguage,
                                    strings = strings,
                                ),
                                chooserTitle = strings.profileShareLabel,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .then(if (mapUrl != null) Modifier.weight(1f) else Modifier.fillMaxWidth())
                            .height(48.dp)
                            .testTag("person_profile_share_action"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileShareLabel)
                    }
                }
            }
        }

        // Biography
        if (biography != null) {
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
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.personBiography,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = biography,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Info Fields (only non-empty fields)
        if (infoItems.isNotEmpty()) {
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
                    infoItems.forEachIndexed { index, (icon, label, value) ->
                        PersonInfoRow(
                            icon = icon,
                            label = label,
                            value = value,
                        )
                        if (index < infoItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        // Mobile Numbers (reusing sanitizeIndianMobile +91 formatting and Call/WhatsApp helpers)
        if (mobiles.isNotEmpty()) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.profileMobileNumbers,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    mobiles.forEachIndexed { index, entry ->
                        val rawNumber = entry.mobileNumber.orEmpty().trim()
                        val sanitized = sanitizeIndianMobile(rawNumber)
                        val displayNumber = if (sanitized != null) {
                            "+91 ${sanitized.substring(0, 5)} ${sanitized.substring(5)}"
                        } else {
                            rawNumber
                        }
                        val label = entry.label?.trim()?.takeIf { it.isNotEmpty() }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = displayNumber,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.testTag("person_mobile_number_$index"),
                                )
                                if (label != null) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (sanitized != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { dialIndianMobile(context, sanitized) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("person_call_button_$index"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Call,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.profileCall)
                                    }

                                    Button(
                                        onClick = { openWhatsAppIndianMobile(context, sanitized) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("person_whatsapp_button_$index"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Chat,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.profileWhatsApp)
                                    }
                                }
                            }
                        }

                        if (index < mobiles.lastIndex) {
                            HorizontalDivider(
                                color = colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }

        // Relatives Section (Parents, Spouse, Children)
        if (hasRelatives || state.relationshipsError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("person_relatives_section"),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.personRelativesSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    if (state.relationshipsError != null) {
                        SectionErrorBanner(message = state.relationshipsError)
                    }

                    if (parents.isNotEmpty()) {
                        RelativeGroupBlock(
                            groupLabel = strings.personRelativesParents,
                            relatives = parents,
                            currentLanguage = currentLanguage,
                            onRelativeClick = onRelativeClick,
                        )
                    }

                    if (spouses.isNotEmpty()) {
                        RelativeGroupBlock(
                            groupLabel = strings.personRelativesSpouse,
                            relatives = spouses,
                            currentLanguage = currentLanguage,
                            onRelativeClick = onRelativeClick,
                        )
                    }

                    if (children.isNotEmpty()) {
                        RelativeGroupBlock(
                            groupLabel = strings.personRelativesChildren,
                            relatives = children,
                            currentLanguage = currentLanguage,
                            onRelativeClick = onRelativeClick,
                        )
                    }
                }
            }
        }

        // Families Section (tappable cards opening FamilyProfileScreen, marking primary)
        if (state.families.isNotEmpty() || state.familiesError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("person_families_section"),
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.personFamiliesSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    if (state.familiesError != null) {
                        SectionErrorBanner(message = state.familiesError)
                    }

                    state.families.forEachIndexed { index, familyLink ->
                        PersonFamilyLinkCard(
                            familyLink = familyLink,
                            currentLanguage = currentLanguage,
                            onClick = {
                                familyLink.familyRecordId?.takeIf { it.isNotBlank() }?.let(onFamilyClick)
                            },
                            modifier = Modifier.testTag("person_family_link_$index"),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun RelativeGroupBlock(
    groupLabel: String,
    relatives: List<PersonRelationship>,
    currentLanguage: AppLanguage,
    onRelativeClick: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = groupLabel,
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.primary,
        )

        relatives.forEach { relative ->
            val personId = relative.personId?.trim()?.takeIf { it.isNotEmpty() }
            val name = relative.displayName(currentLanguage)
            val code = relative.personCode?.trim()?.takeIf { it.isNotEmpty() }
            val isDeceased = relative.isDeceased == true

            Surface(
                onClick = { if (personId != null) onRelativeClick(personId) },
                enabled = personId != null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (code != null || isDeceased) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (code != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colorScheme.primaryContainer,
                                        contentColor = colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (isDeceased) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colorScheme.surfaceContainerHighest,
                                        contentColor = colorScheme.onSurfaceVariant,
                                    ) {
                                        Text(
                                            text = strings.personDeceasedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (personId != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonFamilyLinkCard(
    familyLink: PersonFamilyLink,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val familyId = familyLink.familyRecordId?.trim()?.takeIf { it.isNotEmpty() }
    val headName = familyLink.displayHeadName(currentLanguage)
    val familyCode = familyLink.familyCode?.trim()?.takeIf { it.isNotEmpty() }
    val linkType = familyLink.linkType?.trim()?.takeIf { it.isNotEmpty() }
    val isPrimary = familyLink.isPrimary == true

    Surface(
        onClick = onClick,
        enabled = familyId != null,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPrimary) {
                colorScheme.primary
            } else {
                colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = headName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (familyCode != null) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = familyCode,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (isPrimary) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        ) {
                            Text(
                                text = strings.personPrimaryFamilyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (linkType != null) {
                        Text(
                            text = linkType,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (familyId != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionErrorBanner(message: String) {
    CleanErrorBox(message = message)
}

@Composable
private fun PersonAvatarLarge(
    photoUrl: String?,
    initial: String,
    contentDescription: String,
    onPhotoClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    var imageFailed by remember(photoUrl) { mutableStateOf(false) }
    val canOpenViewer = photoUrl != null && !imageFailed && onPhotoClick != null

    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(colorScheme.primaryContainer)
            .then(
                if (canOpenViewer) {
                    Modifier.clickable(role = Role.Image) { onPhotoClick?.invoke() }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onPrimaryContainer,
        )

        if (photoUrl != null && !imageFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun PersonInfoRow(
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
