package com.example.feature.more

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.IMAGEKIT_TRUST_TRUSTEES_FOLDER
import com.example.core.media.isValidHttpsPhotoUrl
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.CompactScrollableTabRow
import com.example.core.ui.CompactTabSpec
import com.example.feature.admin.OptionalIsoDateField
import java.util.Locale

private val TRUST_SETUP_PICKER_MIME_TYPES = arrayOf("image/*", "application/pdf")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrustSetupTab(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    viewModel: TrustSetupViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    val isRefreshing = when (uiState.selectedSection) {
        TrustSetupSection.PROFILE -> uiState.profileLoading
        TrustSetupSection.TRUSTEES -> uiState.trusteesLoading
        TrustSetupSection.REPORTS -> uiState.reportsLoading
        TrustSetupSection.EDUCATION_FUND -> uiState.eduLoading
        TrustSetupSection.AID_SETTINGS -> uiState.aidLoading
        TrustSetupSection.OFFICERS -> uiState.officersLoading
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("trust_setup_tab"),
    ) {
        // Compact 40 dp scrollable section tabs
        val sections = TrustSetupSection.entries
        CompactScrollableTabRow(
            tabs = sections.map { section ->
                CompactTabSpec(
                    title = section.label(strings),
                    testTag = "trust_setup_chip_${section.name.lowercase()}",
                )
            },
            selectedIndex = sections.indexOf(uiState.selectedSection).coerceAtLeast(0),
            onSelectIndex = { index -> sections.getOrNull(index)?.let(viewModel::selectSection) },
            modifier = Modifier.testTag("trust_setup_section_chips"),
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refreshCurrentSection,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.bannerMessage != null) {
                    TrustSetupSuccessBanner(
                        message = uiState.bannerMessage!!,
                        onDismiss = viewModel::clearBanner,
                    )
                }

                if (uiState.actionError != null) {
                    CleanErrorBox(
                        message = uiState.actionError!!,
                        onRetry = null,
                        modifier = Modifier.testTag("trust_setup_action_error"),
                    )
                }

                when (uiState.selectedSection) {
                    TrustSetupSection.PROFILE -> TrustProfileSetupSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                    TrustSetupSection.TRUSTEES -> TrustTrusteesSetupSection(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        viewModel = viewModel,
                    )
                    TrustSetupSection.REPORTS -> TrustReportsSetupSection(
                        uiState = uiState,
                        currentLanguage = currentLanguage,
                        viewModel = viewModel,
                    )
                    TrustSetupSection.EDUCATION_FUND -> TrustEducationFundSetupSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                    TrustSetupSection.AID_SETTINGS -> TrustAidSettingsSetupSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                    TrustSetupSection.OFFICERS -> TrustOfficersSetupSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
internal fun TrustSetupSuccessBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_success_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun TrustSetupValidationErrorBox(
    message: String,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
internal fun TrustSetupFileUploadRow(
    label: String,
    uploadedStatusText: String,
    currentPath: String?,
    folder: String,
    isUploading: Boolean,
    enabled: Boolean,
    viewModel: TrustSetupViewModel,
    onPathChanged: (String?) -> Unit,
    onLocalError: (String?) -> Unit,
    testTagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        when (val read = readOfficerDocumentFromUri(context, uri, maxBytes = TRUST_SETUP_MAX_FILE_BYTES)) {
            OfficerFileReadResult.TooLarge -> onLocalError(strings.trustSetupFileTooLarge)
            OfficerFileReadResult.Unreadable -> onLocalError(strings.trustSetupFileUnreadable)
            is OfficerFileReadResult.Success -> {
                onLocalError(null)
                viewModel.uploadFile(folder = folder, file = read.file) { uploadedPath, err ->
                    if (uploadedPath != null) {
                        onPathChanged(uploadedPath)
                    } else if (err != null) {
                        onLocalError(err)
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )

            if (!currentPath.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = uploadedStatusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = { launcher.launch(TRUST_SETUP_PICKER_MIME_TYPES) },
                    enabled = enabled && !isUploading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("${testTagPrefix}_upload_button"),
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.trustSetupUploadingFile)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.trustSetupUploadFileButton)
                    }
                }

                if (!currentPath.isNullOrBlank()) {
                    TextButton(
                        onClick = { onPathChanged(null) },
                        enabled = enabled && !isUploading,
                        modifier = Modifier.testTag("${testTagPrefix}_clear_button"),
                    ) {
                        Text(
                            text = strings.personDateClearCd,
                            color = colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrustSetupImageUploadRow(
    label: String,
    uploadedStatusText: String,
    currentPath: String?,
    imageKitFolder: String,
    isUploading: Boolean,
    enabled: Boolean,
    viewModel: TrustSetupViewModel,
    onPathChanged: (String?) -> Unit,
    onLocalError: (String?) -> Unit,
    testTagPrefix: String,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        onLocalError(null)
        viewModel.uploadImageToImageKit(
            context = context,
            uri = uri,
            folder = imageKitFolder,
            strings = strings,
        ) { uploadedUrl, err ->
            if (uploadedUrl != null) {
                onPathChanged(uploadedUrl)
            } else if (err != null) {
                onLocalError(err)
            }
        }
    }

    val previewUrl = currentPath?.trim()?.takeIf { isValidHttpsPhotoUrl(it) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )

            if (previewUrl != null) {
                AsyncImage(
                    model = previewUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.surface)
                        .testTag("${testTagPrefix}_preview"),
                )
            } else if (!currentPath.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = uploadedStatusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = {
                        launcher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = enabled && !isUploading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_upload_button"),
                ) {
                    if (isUploading) {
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
                        Text(strings.trustSetupUploadImageButton)
                    }
                }

                if (!currentPath.isNullOrBlank()) {
                    TextButton(
                        onClick = { onPathChanged(null) },
                        enabled = enabled && !isUploading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTagPrefix}_clear_button"),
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
        }
    }
}

// ============================================================
// Section 1: Trust Profile
// ============================================================

@Composable
private fun TrustProfileSetupSection(
    uiState: TrustSetupUiState,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    if (uiState.profileLoading && !uiState.profileLoaded) {
        TrustSectionLoadingCard(title = strings.trustSetupSectionProfile)
        return
    }
    if (uiState.profileError != null && uiState.profile == null) {
        CleanErrorBox(
            title = strings.trustSetupSectionProfile,
            message = uiState.profileError,
            onRetry = viewModel::loadTrustProfile,
            modifier = Modifier.testTag("trust_setup_profile_error"),
        )
        return
    }

    val loaded = uiState.profile
    var nameGu by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var registrationNo by remember { mutableStateOf("") }
    var registrationDate by remember { mutableStateOf("") }
    var addressGu by remember { mutableStateOf("") }
    var addressEn by remember { mutableStateOf("") }
    var panLast4 by remember { mutableStateOf("") }
    var reg12aNo by remember { mutableStateOf("") }
    var reg80gNo by remember { mutableStateOf("") }
    var reg80gValidUntil by remember { mutableStateOf("") }
    var certificatePath by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(loaded) {
        nameGu = loaded?.nameGu.orEmpty()
        nameEn = loaded?.nameEn.orEmpty()
        registrationNo = loaded?.registrationNo.orEmpty()
        registrationDate = loaded?.registrationDate.orEmpty()
        addressGu = loaded?.addressGu.orEmpty()
        addressEn = loaded?.addressEn.orEmpty()
        panLast4 = loaded?.panLast4.orEmpty()
        reg12aNo = loaded?.reg12aNo.orEmpty()
        reg80gNo = loaded?.reg80gNo.orEmpty()
        reg80gValidUntil = loaded?.reg80gValidUntil.orEmpty()
        certificatePath = loaded?.cleanCertificatePath
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trust_setup_profile_card"),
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
                text = strings.trustSetupSectionProfile,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            OutlinedTextField(
                value = nameGu,
                onValueChange = { nameGu = it },
                label = { Text(strings.trustSetupProfileNameGu) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_name_gu"),
            )
            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it },
                label = { Text(strings.trustSetupProfileNameEn) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_name_en"),
            )
            OutlinedTextField(
                value = registrationNo,
                onValueChange = { registrationNo = it },
                label = { Text(strings.trustSetupProfileRegNo) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_reg_no"),
            )
            OptionalIsoDateField(
                label = strings.trustSetupProfileRegDate,
                value = registrationDate,
                onValueSelected = { registrationDate = it },
                enabled = !uiState.actionBusy,
                testTag = "trust_setup_profile_reg_date",
            )
            OutlinedTextField(
                value = addressGu,
                onValueChange = { addressGu = it },
                label = { Text(strings.trustSetupProfileAddressGu) },
                minLines = 2,
                maxLines = 4,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_addr_gu"),
            )
            OutlinedTextField(
                value = addressEn,
                onValueChange = { addressEn = it },
                label = { Text(strings.trustSetupProfileAddressEn) },
                minLines = 2,
                maxLines = 4,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_addr_en"),
            )
            OutlinedTextField(
                value = panLast4,
                onValueChange = { raw ->
                    val filtered = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(4)
                    panLast4 = filtered
                    validationError = null
                },
                label = { Text(strings.trustSetupProfilePanLast4) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_pan_last4"),
            )
            OutlinedTextField(
                value = reg12aNo,
                onValueChange = { reg12aNo = it },
                label = { Text(strings.trustSetupProfile12aNo) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_12a"),
            )
            OutlinedTextField(
                value = reg80gNo,
                onValueChange = { reg80gNo = it },
                label = { Text(strings.trustSetupProfile80gNo) },
                singleLine = true,
                enabled = !uiState.actionBusy,
                modifier = Modifier.fillMaxWidth().testTag("trust_setup_profile_80g"),
            )
            OptionalIsoDateField(
                label = strings.trustSetupProfile80gValidUntil,
                value = reg80gValidUntil,
                onValueSelected = { reg80gValidUntil = it },
                enabled = !uiState.actionBusy,
                testTag = "trust_setup_profile_80g_valid",
            )

            TrustSetupFileUploadRow(
                label = strings.trustSetupProfileCertLabel,
                uploadedStatusText = strings.trustSetupCertificateUploaded,
                currentPath = certificatePath,
                folder = "certificates",
                isUploading = uiState.isUploadingFile,
                enabled = !uiState.actionBusy,
                viewModel = viewModel,
                onPathChanged = { certificatePath = it },
                onLocalError = { validationError = it },
                testTagPrefix = "trust_setup_profile_cert",
            )

            if (validationError != null) {
                TrustSetupValidationErrorBox(
                    message = validationError!!,
                    testTag = "trust_setup_profile_validation_error",
                )
            }

            Button(
                onClick = {
                    viewModel.saveTrustProfile(
                        input = TrustProfileFormInput(
                            nameGu = nameGu,
                            nameEn = nameEn,
                            registrationNo = registrationNo,
                            registrationDate = registrationDate,
                            addressGu = addressGu,
                            addressEn = addressEn,
                            panLast4 = panLast4,
                            reg12aNo = reg12aNo,
                            reg80gNo = reg80gNo,
                            reg80gValidUntil = reg80gValidUntil,
                            certificatePath = certificatePath,
                        ),
                        strings = strings,
                        onValidationError = { validationError = it },
                    )
                },
                enabled = !uiState.actionBusy && !uiState.isUploadingFile,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trust_setup_profile_save_button"),
            ) {
                if (uiState.actionBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.trustSetupSaving)
                } else {
                    Text(strings.trustSetupSaveButton)
                }
            }
        }
    }
}

// ============================================================
// Section 2: Trustees
// ============================================================

@Composable
private fun TrustTrusteesSetupSection(
    uiState: TrustSetupUiState,
    currentLanguage: AppLanguage,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingTrustee by remember { mutableStateOf<TrusteeItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = strings.trustSetupSectionTrustees,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
        )
        FilledTonalButton(
            onClick = { showCreateDialog = true },
            enabled = !uiState.actionBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(44.dp)
                .testTag("trust_setup_trustee_add_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.trustSetupTrusteeAddButton)
        }
    }

    when {
        uiState.trusteesLoading && !uiState.trusteesLoaded -> {
            TrustSectionLoadingCard(title = null)
        }
        uiState.trusteesError != null && uiState.trustees.isEmpty() -> {
            CleanErrorBox(
                title = strings.trustSetupSectionTrustees,
                message = uiState.trusteesError,
                onRetry = viewModel::loadTrustees,
                modifier = Modifier.testTag("trust_setup_trustees_error"),
            )
        }
        uiState.trustees.isEmpty() -> {
            TrustSectionEmptyCard(
                title = null,
                message = strings.trustSetupTrusteeEmpty,
                modifier = Modifier.testTag("trust_setup_trustees_empty"),
            )
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.trustees.forEachIndexed { index, display ->
                    TrusteeSetupRowCard(
                        display = display,
                        currentLanguage = currentLanguage,
                        busy = uiState.actionBusy,
                        onEdit = { editingTrustee = display.item },
                        onDelete = { display.item.id?.let { pendingDeleteId = it } },
                        modifier = Modifier.testTag("trust_setup_trustee_card_$index"),
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        TrusteeEditDialog(
            existing = null,
            busy = uiState.actionBusy,
            isUploading = uiState.isUploadingFile,
            viewModel = viewModel,
            onDismiss = { showCreateDialog = false },
            onSaved = { showCreateDialog = false },
        )
    }

    editingTrustee?.let { target ->
        TrusteeEditDialog(
            existing = target,
            busy = uiState.actionBusy,
            isUploading = uiState.isUploadingFile,
            viewModel = viewModel,
            onDismiss = { editingTrustee = null },
            onSaved = { editingTrustee = null },
        )
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(strings.trustSetupTrusteeDeleteTitle) },
            text = { Text(strings.trustSetupTrusteeDeleteMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteId = null
                        viewModel.deleteTrustee(idToDelete, strings)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("trust_setup_trustee_delete_confirm"),
                ) {
                    Text(strings.officerActionDelete)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteId = null },
                    modifier = Modifier.testTag("trust_setup_trustee_delete_cancel"),
                ) {
                    Text(strings.trustAidConfirmDialogCancel)
                }
            },
        )
    }
}

@Composable
private fun TrusteeSetupRowCard(
    display: TrusteeDisplayModel,
    currentLanguage: AppLanguage,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val item = display.item
    val name = item.displayName(currentLanguage)
    val roleLabel = item.displayRole(currentLanguage)
    val term = item.displayTerm(currentLanguage, strings.trustTrusteePresent)
    val isInactive = item.isActive == false
    var photoFailed by remember(display.resolvedPhotoUrl) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!display.resolvedPhotoUrl.isNullOrBlank() && !photoFailed) {
                        AsyncImage(
                            model = display.resolvedPhotoUrl,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            onError = { photoFailed = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = name.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isInactive) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerHighest,
                                contentColor = colorScheme.onSurfaceVariant,
                            ) {
                                Text(
                                    text = strings.trustSetupTrusteeInactiveChip,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (!roleLabel.isNullOrBlank()) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.primary,
                        )
                    }
                    if (!term.isNullOrBlank()) {
                        Text(
                            text = "${strings.trustTrusteeTermLabel}: $term",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("trust_setup_trustee_edit_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.profileEditAction)
                }

                OutlinedButton(
                    onClick = onDelete,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("trust_setup_trustee_delete_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.officerActionDelete,
                        color = colorScheme.error,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrusteeEditDialog(
    existing: TrusteeItem?,
    busy: Boolean,
    isUploading: Boolean,
    viewModel: TrustSetupViewModel,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var displayNameGu by remember(existing) { mutableStateOf(existing?.displayNameGu.orEmpty()) }
    var displayNameEn by remember(existing) { mutableStateOf(existing?.displayNameEn.orEmpty()) }
    var roleKey by remember(existing) { mutableStateOf(TrusteeRoleKey.fromRaw(existing?.roleKey)) }
    var roleMenuExpanded by remember { mutableStateOf(false) }
    var roleLabelGu by remember(existing) { mutableStateOf(existing?.roleLabelGu.orEmpty()) }
    var roleLabelEn by remember(existing) { mutableStateOf(existing?.roleLabelEn.orEmpty()) }
    var termStart by remember(existing) { mutableStateOf(existing?.termStart.orEmpty()) }
    var termEnd by remember(existing) { mutableStateOf(existing?.termEnd.orEmpty()) }
    var phonePublic by remember(existing) { mutableStateOf(existing?.phonePublic.orEmpty()) }
    var sortOrderText by remember(existing) { mutableStateOf((existing?.sortOrder ?: 100).toString()) }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var photoPath by remember(existing) { mutableStateOf(existing?.cleanPhotoPath) }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!busy && !isUploading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (existing == null) strings.trustSetupTrusteeCreateTitle else strings.trustSetupTrusteeEditTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = displayNameGu,
                    onValueChange = { displayNameGu = it; localError = null },
                    label = { Text(strings.trustSetupTrusteeNameGu) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_name_gu"),
                )
                OutlinedTextField(
                    value = displayNameEn,
                    onValueChange = { displayNameEn = it; localError = null },
                    label = { Text(strings.trustSetupTrusteeNameEn) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_name_en"),
                )

                ExposedDropdownMenuBox(
                    expanded = roleMenuExpanded,
                    onExpandedChange = { if (!busy) roleMenuExpanded = !roleMenuExpanded },
                ) {
                    OutlinedTextField(
                        value = roleKey.label(strings),
                        onValueChange = {},
                        readOnly = true,
                        enabled = !busy,
                        label = { Text(strings.trustSetupTrusteeRoleKey) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("trustee_form_role_key"),
                    )
                    ExposedDropdownMenu(
                        expanded = roleMenuExpanded,
                        onDismissRequest = { roleMenuExpanded = false },
                    ) {
                        TrusteeRoleKey.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label(strings)) },
                                onClick = {
                                    roleKey = option
                                    roleMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = roleLabelGu,
                    onValueChange = { roleLabelGu = it },
                    label = { Text(strings.trustSetupTrusteeRoleLabelGu) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_role_label_gu"),
                )
                OutlinedTextField(
                    value = roleLabelEn,
                    onValueChange = { roleLabelEn = it },
                    label = { Text(strings.trustSetupTrusteeRoleLabelEn) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_role_label_en"),
                )

                OptionalIsoDateField(
                    label = strings.trustSetupTrusteeTermStart,
                    value = termStart,
                    onValueSelected = { termStart = it },
                    enabled = !busy,
                    testTag = "trustee_form_term_start",
                )
                OptionalIsoDateField(
                    label = strings.trustSetupTrusteeTermEnd,
                    value = termEnd,
                    onValueSelected = { termEnd = it },
                    enabled = !busy,
                    testTag = "trustee_form_term_end",
                )

                OutlinedTextField(
                    value = phonePublic,
                    onValueChange = { phonePublic = it; localError = null },
                    label = { Text(strings.trustSetupTrusteePhonePublic) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_phone_public"),
                )

                OutlinedTextField(
                    value = sortOrderText,
                    onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = { Text(strings.trustSetupTrusteeSortOrder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("trustee_form_sort_order"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.trustSetupTrusteeIsActive,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        enabled = !busy,
                        modifier = Modifier.testTag("trustee_form_is_active"),
                    )
                }

                TrustSetupImageUploadRow(
                    label = strings.trustSetupTrusteePhotoLabel,
                    uploadedStatusText = strings.trustSetupTrusteePhotoUploaded,
                    currentPath = photoPath,
                    imageKitFolder = IMAGEKIT_TRUST_TRUSTEES_FOLDER,
                    isUploading = isUploading,
                    enabled = !busy,
                    viewModel = viewModel,
                    onPathChanged = { photoPath = it },
                    onLocalError = { localError = it },
                    testTagPrefix = "trustee_form_photo",
                )

                if (localError != null) {
                    TrustSetupValidationErrorBox(
                        message = localError!!,
                        testTag = "trustee_form_error",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !busy && !isUploading,
                    ) {
                        Text(strings.trustAidConfirmDialogCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedSort = sortOrderText.trim().toIntOrNull() ?: 100
                            viewModel.saveTrustee(
                                input = TrusteeFormInput(
                                    existingId = existing?.id,
                                    displayNameGu = displayNameGu,
                                    displayNameEn = displayNameEn,
                                    roleKey = roleKey,
                                    roleLabelGu = roleLabelGu,
                                    roleLabelEn = roleLabelEn,
                                    termStart = termStart,
                                    termEnd = termEnd,
                                    phonePublic = phonePublic,
                                    sortOrder = parsedSort,
                                    isActive = isActive,
                                    photoPath = photoPath,
                                ),
                                strings = strings,
                            ) { err, ok ->
                                if (ok) {
                                    onSaved()
                                } else {
                                    localError = err
                                }
                            }
                        },
                        enabled = !busy && !isUploading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("trustee_form_save_button"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.trustSetupSaveButton)
                    }
                }
            }
        }
    }
}

// ============================================================
// Section 3: Reports
// ============================================================

@Composable
private fun TrustReportsSetupSection(
    uiState: TrustSetupUiState,
    currentLanguage: AppLanguage,
    viewModel: TrustSetupViewModel,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    var showAddDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = strings.trustSetupSectionReports,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
        )
        FilledTonalButton(
            onClick = { showAddDialog = true },
            enabled = !uiState.actionBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(44.dp)
                .testTag("trust_setup_report_add_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.trustSetupReportAddButton)
        }
    }

    when {
        uiState.reportsLoading && !uiState.reportsLoaded -> {
            TrustSectionLoadingCard(title = null)
        }
        uiState.reportsError != null && uiState.reports.isEmpty() -> {
            CleanErrorBox(
                title = strings.trustSetupSectionReports,
                message = uiState.reportsError,
                onRetry = viewModel::loadReports,
                modifier = Modifier.testTag("trust_setup_reports_error"),
            )
        }
        uiState.reports.isEmpty() -> {
            TrustSectionEmptyCard(
                title = null,
                message = strings.trustSetupReportEmpty,
                modifier = Modifier.testTag("trust_setup_reports_empty"),
            )
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.reports.forEachIndexed { index, report ->
                    val isOpening = uiState.openingReportId != null &&
                        uiState.openingReportId == (report.stableKey ?: report.cleanFilePath)
                    ReportSetupRowCard(
                        report = report,
                        currentLanguage = currentLanguage,
                        busy = uiState.actionBusy,
                        isOpening = isOpening,
                        onTogglePublish = { next ->
                            viewModel.toggleReportPublished(report, next, strings)
                        },
                        onOpenFile = {
                            viewModel.openReportFile(report) { signedUrl ->
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl))
                                    context.startActivity(intent)
                                }
                            }
                        },
                        modifier = Modifier.testTag("trust_setup_report_card_$index"),
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        ReportAddDialog(
            busy = uiState.actionBusy,
            isUploading = uiState.isUploadingFile,
            viewModel = viewModel,
            onDismiss = { showAddDialog = false },
            onSaved = { showAddDialog = false },
        )
    }
}

@Composable
private fun ReportSetupRowCard(
    report: TrustReportItem,
    currentLanguage: AppLanguage,
    busy: Boolean,
    isOpening: Boolean,
    onTogglePublish: (Boolean) -> Unit,
    onOpenFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val isPublished = report.published == true
    val typeOption = TrustReportTypeOption.fromRaw(report.reportType)

    Surface(
        modifier = modifier.fillMaxWidth(),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = report.displayTitle(currentLanguage),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        report.cleanFinancialYear?.let { fy ->
                            Text(
                                text = String.format(Locale.getDefault(), strings.trustReportsFinancialYearFormat, fy),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = typeOption.label(strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = if (isPublished) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                    contentColor = if (isPublished) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = if (isPublished) strings.trustSetupReportPublishedChip else strings.trustSetupReportHiddenChip,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onTogglePublish(!isPublished) },
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("trust_setup_report_publish_${report.id}"),
                ) {
                    Icon(
                        imageVector = if (isPublished) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPublished) strings.trustSetupReportUnpublishButton else strings.trustSetupReportPublishButton,
                        maxLines = 1,
                    )
                }

                if (report.cleanFilePath != null) {
                    FilledTonalButton(
                        onClick = onOpenFile,
                        enabled = !isOpening,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("trust_setup_report_open_${report.id}"),
                    ) {
                        if (isOpening) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = strings.trustSetupReportOpenFileButton,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportAddDialog(
    busy: Boolean,
    isUploading: Boolean,
    viewModel: TrustSetupViewModel,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var titleGu by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var financialYear by remember { mutableStateOf(currentFinancialYearString()) }
    var reportType by remember { mutableStateOf(TrustReportTypeOption.AUDIT) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var filePath by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!busy && !isUploading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.trustSetupReportCreateTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = titleGu,
                    onValueChange = { titleGu = it; localError = null },
                    label = { Text(strings.trustSetupReportTitleGu) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("report_form_title_gu"),
                )
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it; localError = null },
                    label = { Text(strings.trustSetupReportTitleEn) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("report_form_title_en"),
                )
                OutlinedTextField(
                    value = financialYear,
                    onValueChange = { financialYear = it.take(7); localError = null },
                    label = { Text(strings.trustSetupReportFyLabel) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("report_form_fy"),
                )

                ExposedDropdownMenuBox(
                    expanded = typeMenuExpanded,
                    onExpandedChange = { if (!busy) typeMenuExpanded = !typeMenuExpanded },
                ) {
                    OutlinedTextField(
                        value = reportType.label(strings),
                        onValueChange = {},
                        readOnly = true,
                        enabled = !busy,
                        label = { Text(strings.trustSetupReportTypeLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("report_form_type"),
                    )
                    ExposedDropdownMenu(
                        expanded = typeMenuExpanded,
                        onDismissRequest = { typeMenuExpanded = false },
                    ) {
                        TrustReportTypeOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label(strings)) },
                                onClick = {
                                    reportType = option
                                    typeMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                TrustSetupFileUploadRow(
                    label = strings.trustSetupReportFileLabel,
                    uploadedStatusText = filePath?.substringAfterLast('/') ?: strings.trustSetupCertificateUploaded,
                    currentPath = filePath,
                    folder = "reports",
                    isUploading = isUploading,
                    enabled = !busy,
                    viewModel = viewModel,
                    onPathChanged = { filePath = it; localError = null },
                    onLocalError = { localError = it },
                    testTagPrefix = "report_form_file",
                )

                if (localError != null) {
                    TrustSetupValidationErrorBox(
                        message = localError!!,
                        testTag = "report_form_error",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !busy && !isUploading,
                    ) {
                        Text(strings.trustAidConfirmDialogCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.addReport(
                                input = ReportFormInput(
                                    titleGu = titleGu,
                                    titleEn = titleEn,
                                    financialYear = financialYear,
                                    reportType = reportType,
                                    filePath = filePath,
                                ),
                                strings = strings,
                            ) { err, ok ->
                                if (ok) {
                                    onSaved()
                                } else {
                                    localError = err
                                }
                            }
                        },
                        enabled = !busy && !isUploading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("report_form_save_button"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.trustSetupSaveButton)
                    }
                }
            }
        }
    }
}
