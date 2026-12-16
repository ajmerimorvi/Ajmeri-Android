package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CompactScrollableTabRow
import com.example.core.ui.CompactTabSpec
import com.example.feature.more.MoreStatusView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPersonDetailScreen(
    person: ManagedPerson,
    initialBanner: String?,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onPersonUpdated: (ManagedPerson) -> Unit,
    onPersonDeleted: (personName: String) -> Unit = {},
    modifier: Modifier = Modifier,
    userRole: UserRole = UserRole.SUB_ADMIN,
) {
    BackHandler(onBack = onBackClick)

    val viewModel: AdminPersonDetailViewModel = viewModel(key = "admin_person_detail_${person.id}")
    LaunchedEffect(person.id) {
        viewModel.initialize(person, initialBanner)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val tabs = PersonDetailTab.entries
    val selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_person_detail"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.person.fullNameFor(currentLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        uiState.person.personCode?.takeIf { it.isNotBlank() }?.let { code ->
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("person_detail_back"),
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
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                CompactScrollableTabRow(
                    tabs = tabs.map { tab ->
                        val title = when (tab) {
                            PersonDetailTab.DETAILS -> strings.personMgmtTabDetails
                            PersonDetailTab.MOBILES -> strings.personMgmtTabMobiles
                            PersonDetailTab.PRIVACY -> strings.personMgmtTabPrivacy
                            PersonDetailTab.FAMILIES -> strings.personMgmtTabFamilies
                            PersonDetailTab.ACCOUNT -> strings.personMgmtTabAccount
                        }
                        CompactTabSpec(
                            title = title,
                            testTag = "person_tab_${tab.name.lowercase()}",
                        )
                    },
                    selectedIndex = selectedIndex,
                    onSelectIndex = { index -> tabs.getOrNull(index)?.let(viewModel::selectTab) },
                    modifier = Modifier.testTag("person_detail_tabs"),
                )

                when (uiState.selectedTab) {
                    PersonDetailTab.DETAILS -> PersonDetailsTabContent(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        canManagePhoto = userRole.isAdmin,
                        canDeletePerson = userRole.isSuperAdmin &&
                            !uiState.person.status.equals("deleted", ignoreCase = true),
                        onUpdateForm = viewModel::updateForm,
                        onUploadPhoto = { ctx, uri ->
                            viewModel.uploadPersonPhoto(ctx, uri, strings, onPersonUpdated)
                        },
                        onRemovePhoto = {
                            viewModel.removePersonPhoto(strings, onPersonUpdated)
                        },
                        onSave = { viewModel.saveDetails(strings, onPersonUpdated) },
                        onOpenDeleteDialog = viewModel::openDeleteDialog,
                        onRetryDeleteImpact = viewModel::retryDeleteImpact,
                        onDismissDeleteDialog = viewModel::dismissDeleteDialog,
                        onDeleteReasonChanged = viewModel::onDeleteReasonChanged,
                        onConfirmDeletePerson = {
                            val deletedName = uiState.person.fullNameFor(currentLanguage)
                            viewModel.confirmDeletePerson {
                                onPersonDeleted(deletedName)
                            }
                        },
                    )

                    PersonDetailTab.MOBILES -> PersonMobilesTabContent(
                        uiState = uiState,
                        onRetry = viewModel::loadMobiles,
                        onSaveMobile = { editId, num, lbl, vis, cb ->
                            viewModel.saveMobile(editId, num, lbl, vis, strings, cb)
                        },
                        onDeleteMobile = viewModel::deleteMobile,
                    )

                    PersonDetailTab.PRIVACY -> PersonPrivacyTabContent(
                        uiState = uiState,
                        onRetry = viewModel::loadPrivacy,
                        onVisibilityChange = viewModel::setFieldVisibility,
                    )

                    PersonDetailTab.FAMILIES -> PersonFamiliesTabContent(
                        uiState = uiState,
                        repository = viewModel.repository,
                        currentLanguage = currentLanguage,
                        onRetry = viewModel::loadFamilies,
                        onAddFamilyLink = viewModel::addFamilyLink,
                        onManageLink = viewModel::manageFamilyLink,
                    )

                    PersonDetailTab.ACCOUNT -> PersonAccountTabContent(
                        uiState = uiState,
                        repository = viewModel.repository,
                        currentLanguage = currentLanguage,
                        onRetry = viewModel::loadAccountLinks,
                        onManageAccountLink = viewModel::manageAccountLink,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonDetailsTabContent(
    uiState: AdminPersonDetailUiState,
    currentLanguage: AppLanguage,
    canManagePhoto: Boolean,
    canDeletePerson: Boolean,
    onUpdateForm: ((PersonFormData) -> PersonFormData) -> Unit,
    onUploadPhoto: (android.content.Context, android.net.Uri) -> Unit,
    onRemovePhoto: () -> Unit,
    onSave: () -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onRetryDeleteImpact: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onDeleteReasonChanged: (String) -> Unit,
    onConfirmDeletePerson: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var showRemovePhotoConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && canManagePhoto) {
            onUploadPhoto(context, uri)
        }
    }

    if (showRemovePhotoConfirm) {
        AlertDialog(
            onDismissRequest = { showRemovePhotoConfirm = false },
            title = { Text(strings.photoRemoveConfirmTitle) },
            text = { Text(strings.photoRemoveConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showRemovePhotoConfirm = false
                        onRemovePhoto()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("person_remove_photo_confirm"),
                ) {
                    Text(strings.photoRemoveAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemovePhotoConfirm = false },
                    modifier = Modifier.testTag("person_remove_photo_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }

    if (uiState.showDeleteDialog) {
        PersonDeleteConfirmDialog(
            uiState = uiState,
            onRetryImpact = onRetryDeleteImpact,
            onReasonChanged = onDeleteReasonChanged,
            onConfirm = onConfirmDeletePerson,
            onDismiss = onDismissDeleteDialog,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!uiState.detailsBanner.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("person_details_banner"),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = uiState.detailsBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Photo preview & admin upload/remove controls
        val safePhotoUrl = uiState.person.photoUrl
            ?.trim()
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
        val hasAnyPhoto = !uiState.person.photoUrl.isNullOrBlank()
        val displayName = uiState.person.fullNameFor(currentLanguage)
        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("person_photo_card"),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (safePhotoUrl != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(safePhotoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        } else {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.headlineSmall,
                                color = colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.photoSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = if (hasAnyPhoto) {
                                displayName
                            } else {
                                strings.photoNoPhotoHint
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (uiState.isPhotoBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("person_photo_progress"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = uiState.photoBusyMessage ?: strings.photoUploadingLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!uiState.photoError.isNullOrBlank()) {
                    CleanErrorBox(
                        message = uiState.photoError,
                        onRetry = null,
                        modifier = Modifier.testTag("person_photo_error"),
                    )
                }

                if (canManagePhoto) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !uiState.isPhotoBusy && !uiState.isSavingDetails,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("person_upload_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.photoUploadAction)
                        }

                        if (hasAnyPhoto) {
                            OutlinedButton(
                                onClick = { showRemovePhotoConfirm = true },
                                enabled = !uiState.isPhotoBusy && !uiState.isSavingDetails,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colorScheme.error,
                                ),
                                border = BorderStroke(1.dp, colorScheme.error),
                                modifier = Modifier.testTag("person_remove_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.HideImage,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.photoRemoveAction)
                            }
                        }
                    }
                }
            }
        }

        PersonFormFieldsSection(
            form = uiState.form,
            enabled = !uiState.isSavingDetails && !uiState.isPhotoBusy,
            onUpdate = onUpdateForm,
        )

        if (uiState.detailsValidationError != null) {
            Text(
                text = uiState.detailsValidationError,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.error,
            )
        }

        if (uiState.detailsError != null) {
            CleanErrorBox(
                message = uiState.detailsError,
                onRetry = null,
                modifier = Modifier.testTag("person_details_error"),
            )
        }

        Button(
            onClick = onSave,
            enabled = !uiState.isSavingDetails,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("person_details_save"),
        ) {
            if (uiState.isSavingDetails) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.onPrimary,
                )
            } else {
                Text(strings.personSaveButton)
            }
        }

        if (canDeletePerson) {
            OutlinedButton(
                onClick = onOpenDeleteDialog,
                enabled = !uiState.isSavingDetails && !uiState.isPhotoBusy && !uiState.isDeletingPerson,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colorScheme.error,
                ),
                border = BorderStroke(1.dp, colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("person_delete_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.deletePersonButton)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PersonDeleteConfirmDialog(
    uiState: AdminPersonDetailUiState,
    onRetryImpact: () -> Unit,
    onReasonChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val impact = uiState.deleteImpact
    val canConfirm = !uiState.deleteImpactLoading &&
        !uiState.isDeletingPerson &&
        canConfirmPersonDelete(impact, uiState.deleteReason)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.deletePersonDialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    uiState.deleteImpactLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("person_delete_impact_loading"),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = strings.deletePersonImpactLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    uiState.deleteImpactError != null -> {
                        CleanErrorBox(
                            message = uiState.deleteImpactError,
                            onRetry = onRetryImpact,
                            modifier = Modifier.testTag("person_delete_impact_error"),
                        )
                    }

                    impact != null -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_delete_impact_card"),
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = strings.deletePersonImpactSummaryTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onSurface,
                                )
                                PersonImpactRow(strings.deletePersonImpactApprovedFamilyLinks, impact.approvedFamilyLinks)
                                PersonImpactRow(strings.deletePersonImpactPendingFamilyLinks, impact.pendingFamilyLinks)
                                PersonImpactRow(strings.deletePersonImpactApprovedRelationships, impact.approvedRelationships)
                                PersonImpactRow(strings.deletePersonImpactMobileNumbers, impact.mobileNumbers)
                                PersonImpactRow(strings.deletePersonImpactVerifiedAccounts, impact.verifiedAccounts)
                                PersonImpactRow(strings.deletePersonImpactOwnedActiveBusinesses, impact.ownedActiveBusinessListings)
                            }
                        }

                        if (impact.blockers.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("person_delete_blockers"),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                impact.blockers.forEachIndexed { idx, blocker ->
                                    if (blocker.isNotBlank()) {
                                        Text(
                                            text = "• $blocker",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.error,
                                            modifier = Modifier.testTag("person_delete_blocker_$idx"),
                                        )
                                    }
                                }
                            }
                        }

                        if (impact.verifiedAccounts > 0 && impact.canDelete) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("person_delete_linked_account_note"),
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = strings.deletePersonLinkedAccountNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Text(
                            text = strings.deletePersonExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )

                        OutlinedTextField(
                            value = uiState.deleteReason,
                            onValueChange = onReasonChanged,
                            label = { Text(strings.deletePersonReasonLabel) },
                            placeholder = { Text(strings.deletePersonReasonPlaceholder) },
                            supportingText = { Text("${uiState.deleteReason.length}/300") },
                            minLines = 2,
                            maxLines = 4,
                            enabled = !uiState.isDeletingPerson,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_delete_reason_input"),
                        )
                    }
                }

                if (uiState.deleteSubmitError != null) {
                    CleanErrorBox(
                        message = uiState.deleteSubmitError,
                        onRetry = null,
                        modifier = Modifier.testTag("person_delete_submit_error"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError,
                ),
                modifier = Modifier.testTag("person_delete_confirm_button"),
            ) {
                if (uiState.isDeletingPerson) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onError,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(strings.deletePersonConfirmButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !uiState.isDeletingPerson,
                modifier = Modifier.testTag("person_delete_cancel_button"),
            ) {
                Text(strings.trustAidConfirmDialogCancel)
            }
        },
    )
}

@Composable
private fun PersonImpactRow(
    label: String,
    count: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonMobilesTabContent(
    uiState: AdminPersonDetailUiState,
    onRetry: () -> Unit,
    onSaveMobile: (
        editingMobileId: String?,
        rawNumber: String,
        label: String,
        visibility: VisibilityOption,
        onResult: (validationError: String?, success: Boolean) -> Unit,
    ) -> Unit,
    onDeleteMobile: (PersonMobileItem) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingItem by remember { mutableStateOf<PersonMobileItem?>(null) }
    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<PersonMobileItem?>(null) }

    if (showAddOrEditDialog) {
        var numberText by remember(editingItem) { mutableStateOf(editingItem?.mobileNumber.orEmpty()) }
        var labelText by remember(editingItem) { mutableStateOf(editingItem?.label.orEmpty()) }
        var visibility by remember(editingItem) {
            mutableStateOf(
                editingItem?.visibility?.let { VisibilityOption.fromRaw(it) } ?: VisibilityOption.MEMBERS,
            )
        }
        var localValidationError by remember(editingItem) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!uiState.mobilesActionBusy) showAddOrEditDialog = false },
            title = {
                Text(
                    text = if (editingItem == null) strings.personMobilesAddTitle else strings.personMobilesEditTitle,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = numberText,
                        onValueChange = {
                            numberText = it.take(25)
                            localValidationError = null
                        },
                        label = { Text(strings.adminFieldMobileNumber) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mobile_dialog_number"),
                    )
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it.take(50) },
                        label = { Text(strings.adminFieldMobileLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mobile_dialog_label"),
                    )
                    Text(
                        text = strings.personMobilesVisibilityLabel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VisibilityOption.entries.forEach { option ->
                            FilterChip(
                                selected = visibility == option,
                                onClick = { visibility = option },
                                label = { Text(option.label(strings)) },
                                modifier = Modifier.testTag("mobile_dialog_vis_${option.value}"),
                            )
                        }
                    }
                    if (localValidationError != null) {
                        Text(
                            text = localValidationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveMobile(
                            editingItem?.id,
                            numberText,
                            labelText,
                            visibility,
                        ) { err, ok ->
                            if (err != null) {
                                localValidationError = err
                            } else if (ok) {
                                showAddOrEditDialog = false
                            } else {
                                showAddOrEditDialog = false
                            }
                        }
                    },
                    enabled = !uiState.mobilesActionBusy,
                    modifier = Modifier.testTag("mobile_dialog_save"),
                ) {
                    Text(strings.personSaveButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddOrEditDialog = false },
                    enabled = !uiState.mobilesActionBusy,
                ) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.personMobilesDeleteTitle) },
            text = {
                Text(
                    "${strings.personMobilesDeleteMessage}\n${pendingDelete.mobileNumber.orEmpty()}",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        onDeleteMobile(pendingDelete)
                    },
                    modifier = Modifier.testTag("mobile_delete_confirm"),
                ) {
                    Text(strings.personMobilesDeleteButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                onClick = {
                    editingItem = null
                    showAddOrEditDialog = true
                },
                enabled = !uiState.mobilesActionBusy,
                modifier = Modifier.testTag("person_mobiles_add_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(strings.personMobilesAddButton)
            }
        }

        if (uiState.mobilesError != null) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                CleanErrorBox(
                    message = uiState.mobilesError,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("person_mobiles_error"),
                )
            }
        }

        when {
            uiState.mobilesLoading && uiState.mobiles.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorScheme.primary)
                }
            }

            uiState.mobiles.isEmpty() -> {
                MoreStatusView(
                    icon = Icons.Outlined.Phone,
                    title = strings.personMobilesEmptyTitle,
                    message = strings.personMobilesEmptyMessage,
                    actionLabel = null,
                    onAction = null,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(uiState.mobiles, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_mobile_card_${item.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.mobileNumber.orEmpty(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        item.label?.takeIf { it.isNotBlank() }?.let { lbl ->
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = VisibilityOption.fromRaw(item.visibility).label(strings),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingItem = item
                                        showAddOrEditDialog = true
                                    },
                                    enabled = !uiState.mobilesActionBusy,
                                    modifier = Modifier.testTag("person_mobile_edit_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = strings.profileEditAction,
                                        tint = colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { deleteCandidate = item },
                                    enabled = !uiState.mobilesActionBusy,
                                    modifier = Modifier.testTag("person_mobile_delete_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.personMobilesDeleteButton,
                                        tint = colorScheme.error,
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
