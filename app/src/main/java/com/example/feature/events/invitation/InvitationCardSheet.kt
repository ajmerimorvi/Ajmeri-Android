package com.example.feature.events.invitation

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.events.EventCategory
import com.example.feature.events.EventDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvitationCardDialog(
    detail: EventDetail,
    appLanguage: AppLanguage,
    defaultHostName: String?,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val category = remember(detail.category) { EventCategory.fromRpcValue(detail.category) }
    val suggestedTemplate = remember(category) { suggestedInvitationTemplate(category) }

    var cardLanguage by remember(detail.id, appLanguage) { mutableStateOf(appLanguage) }
    var selectedTemplate by remember(detail.id, suggestedTemplate) { mutableStateOf(suggestedTemplate) }
    var hostName by remember(detail.id, defaultHostName) {
        mutableStateOf(defaultHostName?.trim().orEmpty())
    }
    var greeting by remember(detail.id, category, cardLanguage) {
        mutableStateOf(defaultInvitationGreeting(cardLanguage, category))
    }
    var showHijriDate by remember(detail.id) { mutableStateOf(true) }
    var hijriOverride by remember(detail.id, detail.startAt, cardLanguage) {
        mutableStateOf(approximateHijriDate(detail.startAt, cardLanguage).orEmpty())
    }

    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isBusyAction by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val cardData = remember(
        detail,
        selectedTemplate,
        cardLanguage,
        hostName,
        greeting,
        showHijriDate,
        hijriOverride,
    ) {
        buildInvitationCardData(
            detail = detail,
            template = selectedTemplate,
            cardLanguage = cardLanguage,
            hostName = hostName,
            greeting = greeting,
            showHijriDate = showHijriDate,
            hijriDateOverride = hijriOverride,
        )
    }

    // Re-render off the main thread whenever card state changes
    LaunchedEffect(cardData) {
        isRendering = true
        val bitmap = withContext(Dispatchers.Default) {
            renderInvitationCardBitmap(context, cardData)
        }
        renderedBitmap = bitmap
        isRendering = false
    }

    // Fallback SAF launcher for API 24-28 (zero storage permissions needed)
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bmp = renderedBitmap ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusyAction = true
            statusMessage = null
            writeInvitationPngToUri(context, bmp, uri).fold(
                onSuccess = {
                    statusIsError = false
                    statusMessage = strings.eventInvitationSavedFeedback
                },
                onFailure = {
                    statusIsError = true
                    statusMessage = strings.eventInvitationErrorFeedback
                },
            )
            isBusyAction = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen_invitation_card"),
            containerColor = colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.eventInvitationTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("invitation_card_back_button"),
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
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Live 4:5 (1080 x 1350) card preview
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .align(Alignment.CenterHorizontally)
                            .aspectRatio(4f / 5f)
                            .testTag("invitation_card_preview"),
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        color = colorScheme.surfaceContainerLow,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val bmp = renderedBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = strings.eventInvitationPreviewCd,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (isRendering) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colorScheme.scrim.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorScheme.surface,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Text(
                                                text = strings.eventInvitationRenderingLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Share & Save actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val bmp = renderedBitmap ?: return@Button
                                scope.launch {
                                    isBusyAction = true
                                    statusMessage = null
                                    runCatching {
                                        val file = writeInvitationPngToCache(context, bmp, detail.id)
                                        val caption = buildInvitationShareCaption(cardData)
                                        shareInvitationPng(
                                            context = context,
                                            file = file,
                                            caption = caption,
                                            chooserTitle = strings.eventInvitationShareButton,
                                        )
                                    }.onFailure {
                                        statusIsError = true
                                        statusMessage = strings.eventInvitationErrorFeedback
                                    }
                                    isBusyAction = false
                                }
                            },
                            enabled = renderedBitmap != null && !isBusyAction,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("invitation_card_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.eventInvitationShareButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val bmp = renderedBitmap ?: return@OutlinedButton
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                val fileName = "Ajmeri_Invitation_$stamp.png"
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    scope.launch {
                                        isBusyAction = true
                                        statusMessage = null
                                        saveInvitationPngToMediaStore(context, bmp, fileName).fold(
                                            onSuccess = {
                                                statusIsError = false
                                                statusMessage = strings.eventInvitationSavedFeedback
                                            },
                                            onFailure = {
                                                statusIsError = true
                                                statusMessage = strings.eventInvitationErrorFeedback
                                            },
                                        )
                                        isBusyAction = false
                                    }
                                } else {
                                    createDocumentLauncher.launch(fileName)
                                }
                            },
                            enabled = renderedBitmap != null && !isBusyAction,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("invitation_card_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.eventInvitationSaveButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (statusIsError) colorScheme.errorContainer else colorScheme.primaryContainer,
                            contentColor = if (statusIsError) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invitation_card_status_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!statusIsError) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    // Independent card language toggle
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.eventInvitationLanguageLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = cardLanguage == AppLanguage.GUJARATI,
                                    onClick = { cardLanguage = AppLanguage.GUJARATI },
                                    label = { Text("ગુજરાતી") },
                                    modifier = Modifier.testTag("invitation_lang_gu"),
                                )
                                FilterChip(
                                    selected = cardLanguage == AppLanguage.ENGLISH,
                                    onClick = { cardLanguage = AppLanguage.ENGLISH },
                                    label = { Text("English") },
                                    modifier = Modifier.testTag("invitation_lang_en"),
                                )
                            }
                        }
                    }

                    // 4 Templates selector
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.eventInvitationTemplateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                maxItemsInEachRow = 2,
                            ) {
                                InvitationTemplate.entries.forEach { template ->
                                    val selected = selectedTemplate == template
                                    val isSuggested = template == suggestedTemplate
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) colorScheme.primaryContainer else colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedTemplate = template }
                                            .testTag("invitation_template_${template.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(template.bgTopArgb)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(template.accentArgb)),
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = Color(template.primaryTextArgb),
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = template.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (isSuggested) {
                                                    Text(
                                                        text = strings.eventInvitationSuggestedBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Editable fields: Host name, Greeting, Optional Hijri date
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = hostName,
                                onValueChange = { hostName = it.take(80) },
                                label = { Text(strings.eventInvitationHostLabel) },
                                placeholder = { Text(strings.eventInvitationHostHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invitation_host_input"),
                            )
                            OutlinedTextField(
                                value = greeting,
                                onValueChange = { greeting = it.take(120) },
                                label = { Text(strings.eventInvitationGreetingLabel) },
                                minLines = 1,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invitation_greeting_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.eventInvitationHijriToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = showHijriDate,
                                    onCheckedChange = { showHijriDate = it },
                                    modifier = Modifier.testTag("invitation_hijri_switch"),
                                )
                            }
                            if (showHijriDate) {
                                OutlinedTextField(
                                    value = hijriOverride,
                                    onValueChange = { hijriOverride = it.take(60) },
                                    label = { Text(strings.eventInvitationHijriLabel) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invitation_hijri_input"),
                                )
                            }
                        }
                    }

                    // Local-only privacy notice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.eventInvitationNoUploadHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
