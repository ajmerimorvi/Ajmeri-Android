package com.example.feature.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.CompactLanguageToggleButton
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import com.example.core.ui.FullScreenImageViewer
import com.example.core.ui.HeaderProfileButton
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    userProfile: UserProfile,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    viewModel: ChatViewModel,
    onLeaveChat: () -> Unit,
    onOpenMyProfile: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isAdmin = userProfile.role.isAdmin

    // Overlay / sheet states (closed by Android Back before leaving Chat)
    var actionsMessage by remember { mutableStateOf<ChatMessageWithSender?>(null) }
    var reportTargetMessage by remember { mutableStateOf<ChatMessageWithSender?>(null) }
    var deleteTargetMessage by remember { mutableStateOf<ChatMessageWithSender?>(null) }
    var muteTarget by remember { mutableStateOf<Pair<ChatMessageWithSender, Int>?>(null) }
    var showUrgentNoticeSheet by remember { mutableStateOf(false) }
    var editingNoticeMessage by remember { mutableStateOf<ChatMessageWithSender?>(null) }
    var showModerationSheet by remember { mutableStateOf(false) }
    var viewerImage by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    // Voice recorder & player (guaranteed release on exit)
    val voiceRecorder = remember(context) {
        VoiceRecorderController(
            context = context.applicationContext,
            scope = scope,
            onAutoStopped = { file, duration ->
                viewModel.sendVoiceNote(file, duration, strings)
            },
        )
    }
    val voicePlayer = remember { VoicePlayerController(scope) }
    val isRecording by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val recordingElapsedSec by voiceRecorder.elapsedSec.collectAsStateWithLifecycle()
    val playbackState by voicePlayer.state.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        viewModel.onScreenVisibilityChanged(true, strings)
        onDispose {
            viewModel.onScreenVisibilityChanged(false, strings)
            voiceRecorder.release()
            voicePlayer.releasePlayer()
            pendingCameraFile?.let { runCatching { it.delete() } }
        }
    }

    // Back closes overlays/sheets before leaving Chat
    val hasOpenOverlay = viewerImage != null ||
        actionsMessage != null ||
        reportTargetMessage != null ||
        deleteTargetMessage != null ||
        muteTarget != null ||
        showUrgentNoticeSheet ||
        showModerationSheet ||
        showMicRationale

    BackHandler(enabled = hasOpenOverlay) {
        when {
            viewerImage != null -> viewerImage = null
            actionsMessage != null -> actionsMessage = null
            reportTargetMessage != null -> reportTargetMessage = null
            deleteTargetMessage != null -> deleteTargetMessage = null
            muteTarget != null -> muteTarget = null
            showMicRationale -> showMicRationale = false
            showUrgentNoticeSheet -> {
                showUrgentNoticeSheet = false
                editingNoticeMessage = null
            }
            showModerationSheet -> showModerationSheet = false
        }
    }

    BackHandler(enabled = !hasOpenOverlay, onBack = onLeaveChat)

    // Zero-permission Photo Picker for gallery images
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.sendImage(context, uri, strings)
        }
    }

    // Camera capture via FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null && file.exists()) {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            viewModel.sendImage(context, uri, strings)
        } else {
            file?.let { runCatching { it.delete() } }
        }
    }

    // RECORD_AUDIO runtime permission flow
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            voiceRecorder.start()
        } else {
            viewModel.showError(strings.chatMicPermissionDenied)
        }
    }

    val messages = uiState.activeMessages
    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total == 0) true
            else (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= total - 2
        }
    }

    // Scroll to specific message from deep link / pinned strip
    LaunchedEffect(uiState.scrollToMessageId, messages.size) {
        val targetId = uiState.scrollToMessageId ?: return@LaunchedEffect
        val idx = messages.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
            viewModel.consumeScrollToMessageId()
        }
    }

    // Auto-scroll to bottom when user sends a message
    LaunchedEffect(uiState.scrollToBottomSignal) {
        if (uiState.scrollToBottomSignal > 0L && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Auto-scroll on incoming message ONLY when already near bottom
    LaunchedEffect(messages.lastOrNull()?.id) {
        if (isAtBottom && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Trigger paging when user scrolls near top
    val shouldLoadOlder by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex <= 1 && uiState.activeHasMoreOlder && !uiState.isLoadingOlder
        }
    }
    LaunchedEffect(shouldLoadOlder, messages.size) {
        if (shouldLoadOlder && messages.isNotEmpty()) {
            viewModel.loadOlderMessages(strings)
        }
    }

    val activeChannel = uiState.activeChannel
    val isAnnouncementsChannel = uiState.activeChannelId == CHANNEL_ANNOUNCEMENTS
    val canPostInActiveChannel = when {
        activeChannel == null -> !isAnnouncementsChannel || isAdmin
        activeChannel.isAdminOnly -> isAdmin
        else -> true
    }

    val dialPhone: (String) -> Unit = { phone ->
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        runCatching { context.startActivity(intent) }
    }
    val openMap: (String) -> Unit = { url ->
        if (isValidHttpsMapUrl(url)) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
    }
    val copyText: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("chat_message", text))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .imePadding()
            .testTag("screen_chat"),
    ) {
        // Header kept visible (no global footer/version line on Chat)
        TopAppBar(
            navigationIcon = {
                HeaderProfileButton(
                    isSignedIn = true,
                    onOpenLogin = {},
                    onOpenMyProfile = onOpenMyProfile,
                    onSignOut = onSignOut,
                    testTag = "chat_profile_button",
                )
            },
            title = {
                Text(
                    text = strings.chatScreenTitle,
                    fontSize = ChatHeadingSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            actions = {
                if (isAdmin) {
                    IconButton(
                        onClick = {
                            viewModel.loadModerationData()
                            showModerationSheet = true
                        },
                        modifier = Modifier.testTag("chat_moderation_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = strings.chatModerationOpenCd,
                            tint = colorScheme.primary,
                        )
                    }
                }
                CompactLanguageToggleButton(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colorScheme.background,
                titleContentColor = colorScheme.onBackground,
            ),
        )

        // Channel tabs with per-channel unread badge
        val channelList = uiState.channels.ifEmpty {
            listOf(
                ChatChannelUnread(ChatChannel(id = CHANNEL_ANNOUNCEMENTS, postPermission = POST_PERM_ADMIN_ONLY, sortOrder = 1)),
                ChatChannelUnread(ChatChannel(id = CHANNEL_GENERAL, postPermission = POST_PERM_ALL_MEMBERS, sortOrder = 2)),
            )
        }
        val selectedTabIndex = channelList.indexOfFirst { it.channel.id == uiState.activeChannelId }.coerceAtLeast(0)
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = colorScheme.surfaceContainerLow,
            modifier = Modifier.testTag("chat_channel_tabs"),
        ) {
            channelList.forEach { entry ->
                val isSelected = entry.channel.id == uiState.activeChannelId
                Tab(
                    selected = isSelected,
                    onClick = { viewModel.selectChannel(entry.channel.id, strings) },
                    modifier = Modifier.testTag("chat_tab_${entry.channel.id}"),
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = entry.channel.titleFor(currentLanguage, strings),
                                fontSize = ChatBodySize,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.unreadCount > 0 && !isSelected) {
                                Badge(
                                    containerColor = colorScheme.error,
                                    contentColor = colorScheme.onError,
                                ) {
                                    Text(
                                        text = if (entry.unreadCount > 99) "99+" else entry.unreadCount.toString(),
                                        fontSize = ChatLabelSize,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }

        // Realtime disconnect banner (shown ONLY on failure)
        AnimatedVisibility(visible = uiState.realtimeDisconnected) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_connection_banner"),
                color = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = strings.chatConnectionLost,
                        fontSize = ChatBodySize,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { viewModel.reconnectRealtime(strings) }) {
                        Text(strings.chatReconnectAction, fontSize = ChatBodySize)
                    }
                }
            }
        }

        // Error / info banner
        uiState.banner?.let { banner ->
            val isErr = banner is ChatBannerMessage.Error
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("chat_banner"),
                shape = RoundedCornerShape(10.dp),
                color = if (isErr) colorScheme.errorContainer else colorScheme.secondaryContainer,
                contentColor = if (isErr) colorScheme.onErrorContainer else colorScheme.onSecondaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = banner.text,
                        fontSize = ChatBodySize,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = viewModel::dismissBanner) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.dismissCd, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Pinned messages strip
        PinnedMessagesStrip(
            pinnedMessages = uiState.activePinned,
            language = currentLanguage,
            onJumpToMessage = { targetId ->
                val idx = messages.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    scope.launch { listState.animateScrollToItem(idx) }
                }
            },
        )

        // Single scrolling message feed (no double scroll)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                uiState.isLoadingMessages && messages.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(color = colorScheme.primary, modifier = Modifier.size(28.dp))
                        Text(strings.chatLoadingMessages, fontSize = ChatBodySize, color = colorScheme.onSurfaceVariant)
                    }
                }

                messages.isEmpty() -> {
                    Text(
                        text = strings.chatEmptyMessages,
                        fontSize = ChatBodySize,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_message_list"),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        if (uiState.activeHasMoreOlder) {
                            item(key = "load_older") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (uiState.isLoadingOlder) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        TextButton(onClick = { viewModel.loadOlderMessages(strings) }) {
                                            Text(strings.chatLoadOlderAction, fontSize = ChatLabelSize)
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = messages,
                            key = { it.id },
                        ) { msg ->
                            ChatMessageBubble(
                                message = msg,
                                isMine = msg.senderAuthId == userProfile.id,
                                language = currentLanguage,
                                playbackState = playbackState,
                                onLongPress = { actionsMessage = it },
                                onImageClick = { url, title -> viewerImage = url to title },
                                onToggleVoicePlay = voicePlayer::togglePlayPause,
                                onReactionTap = { m, emoji -> viewModel.toggleReaction(m, emoji, strings) },
                                onCallPhone = dialPhone,
                                onOpenMap = openMap,
                                onJumpToReply = { replyId ->
                                    val idx = messages.indexOfFirst { it.id == replyId }
                                    if (idx >= 0) {
                                        scope.launch { listState.animateScrollToItem(idx) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Uploading media bar
        if (uiState.isUploadingMedia) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = strings.chatUploadingMedia,
                fontSize = ChatLabelSize,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        // Full-width Urgent Notice button for admins in announcements channel
        if (isAdmin && isAnnouncementsChannel && !uiState.isMutedNow) {
            Button(
                onClick = {
                    editingNoticeMessage = null
                    showUrgentNoticeSheet = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .heightIn(min = 48.dp)
                    .testTag("chat_urgent_notice_button"),
            ) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.chatUrgentNoticeButton, fontSize = ChatBodySize, fontWeight = FontWeight.SemiBold)
            }
        }

        // Muted banner OR read-only announcements notice OR composer
        when {
            uiState.isMutedNow -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_muted_banner"),
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                strings.chatMutedBannerFormat,
                                formatShortDateTime(uiState.myActiveMute?.mutedUntil),
                            ),
                            fontSize = ChatBodySize,
                        )
                    }
                }
            }

            !canPostInActiveChannel -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_readonly_banner"),
                    color = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = strings.chatAnnouncementsReadOnlyNote,
                        fontSize = ChatBodySize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }

            else -> {
                // Slow mode countdown notice for non-admins
                if (!isAdmin && uiState.slowModeRemainingSec > 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                strings.chatSlowModeCountdownFormat,
                                uiState.slowModeRemainingSec,
                            ),
                            fontSize = ChatLabelSize,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }

                // Reply / edit preview strip
                val activeReply = uiState.replyTarget
                val activeEdit = uiState.editingMessage
                if (activeReply != null || activeEdit != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeEdit != null) strings.chatEditingLabel
                                    else "${strings.chatReplyingToLabel} ${activeReply?.senderDisplayName.orEmpty()}",
                                    fontSize = ChatLabelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.primary,
                                )
                                Text(
                                    text = activeEdit?.content ?: activeReply?.content.orEmpty(),
                                    fontSize = ChatLabelSize,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = viewModel::clearReplyOrEdit) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.chatCancelAction, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Composer bar (sits directly above BottomNavigationBar and IME)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_composer_bar"),
                    color = colorScheme.surfaceContainerLow,
                    tonalElevation = 1.dp,
                ) {
                    if (isRecording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = voiceRecorder::cancel,
                                modifier = Modifier.testTag("chat_voice_cancel"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.chatCancelRecordingCd,
                                    tint = colorScheme.error,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(colorScheme.error, CircleShape),
                            )
                            Text(
                                text = "${strings.chatVoiceRecordingLabel} ${formatDurationLabel(recordingElapsedSec)} / 1:00",
                                fontSize = ChatBodySize,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    val result = voiceRecorder.stopForSend()
                                    if (result != null) {
                                        viewModel.sendVoiceNote(result.first, result.second, strings)
                                    }
                                },
                                modifier = Modifier
                                    .background(colorScheme.primary, CircleShape)
                                    .testTag("chat_voice_stop_send"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = strings.chatStopRecordingCd,
                                    tint = colorScheme.onPrimary,
                                )
                            }
                        }
                    } else {
                        val slowBlocked = !isAdmin && uiState.slowModeRemainingSec > 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showAttachMenu = true },
                                    enabled = !uiState.isUploadingMedia && !slowBlocked && uiState.editingMessage == null,
                                    modifier = Modifier.testTag("chat_attach_image"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = strings.chatAttachImageCd,
                                        tint = colorScheme.primary,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.chatPickGallery, fontSize = ChatBodySize) },
                                        onClick = {
                                            showAttachMenu = false
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.chatTakePhoto, fontSize = ChatBodySize) },
                                        onClick = {
                                            showAttachMenu = false
                                            val (file, uri) = createChatCameraTempUri(context)
                                            pendingCameraFile = file
                                            cameraLauncher.launch(uri)
                                        },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = uiState.composerText,
                                onValueChange = viewModel::onComposerTextChanged,
                                placeholder = {
                                    Text(
                                        text = if (uiState.editingMessage != null) strings.chatComposerHintEdit else strings.chatComposerHint,
                                        fontSize = ChatBodySize,
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = ChatBodySize),
                                enabled = !slowBlocked,
                                maxLines = 4,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_composer_input"),
                            )

                            val hasText = uiState.composerText.isNotBlank()
                            if (hasText || uiState.editingMessage != null) {
                                IconButton(
                                    onClick = { viewModel.submitComposerText(strings) },
                                    enabled = hasText && !uiState.isSending && !slowBlocked,
                                    modifier = Modifier
                                        .background(
                                            if (hasText && !slowBlocked) colorScheme.primary else colorScheme.surfaceContainerHigh,
                                            CircleShape,
                                        )
                                        .testTag("chat_send_button"),
                                ) {
                                    if (uiState.isSending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = strings.chatSendCd,
                                            tint = if (hasText && !slowBlocked) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            voiceRecorder.start()
                                        } else {
                                            showMicRationale = true
                                        }
                                    },
                                    enabled = !uiState.isUploadingMedia && !slowBlocked,
                                    modifier = Modifier
                                        .background(colorScheme.primaryContainer, CircleShape)
                                        .testTag("chat_mic_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = strings.chatRecordVoiceCd,
                                        tint = colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Overlays / Sheets ---

    viewerImage?.let { (url, title) ->
        FullScreenImageViewer(
            imageUrl = url,
            title = title,
            onDismiss = { viewerImage = null },
        )
    }

    actionsMessage?.let { msg ->
        ChatMessageActionsSheet(
            message = msg,
            myUserId = userProfile.id,
            isAdmin = isAdmin,
            onDismiss = { actionsMessage = null },
            onReact = { emoji -> viewModel.toggleReaction(msg, emoji, strings) },
            onReply = { viewModel.startReply(msg) },
            onCopy = { copyText(msg.content) },
            onEdit = { viewModel.startEdit(msg) },
            onDeleteOwn = { deleteTargetMessage = msg },
            onReport = { reportTargetMessage = msg },
            onAdminTogglePin = { viewModel.adminTogglePin(msg, strings) },
            onAdminDelete = { deleteTargetMessage = msg },
            onAdminMute = { hours -> muteTarget = msg to hours },
            onAdminEditNotice = {
                editingNoticeMessage = msg
                showUrgentNoticeSheet = true
            },
            onAdminResolveNotice = { viewModel.resolveUrgentNotice(msg, strings) },
        )
    }

    reportTargetMessage?.let { msg ->
        ChatReportDialog(
            onDismiss = { reportTargetMessage = null },
            onSubmit = { reason -> viewModel.reportMessage(msg.id, reason, strings) },
        )
    }

    deleteTargetMessage?.let { msg ->
        ChatDeleteConfirmDialog(
            onDismiss = { deleteTargetMessage = null },
            onConfirm = {
                if (isAdmin) {
                    viewModel.adminDeleteMessageById(msg.channelId, msg.id, strings)
                } else {
                    viewModel.deleteOwnMessage(msg, strings)
                }
            },
        )
    }

    muteTarget?.let { (msg, hours) ->
        ChatMuteUserDialog(
            hours = hours,
            onDismiss = { muteTarget = null },
            onConfirm = { reason ->
                viewModel.adminMuteUser(msg.senderAuthId, hours, reason, strings)
            },
        )
    }

    if (showMicRationale) {
        ChatMicRationaleDialog(
            onDismiss = { showMicRationale = false },
            onAllow = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        )
    }

    if (showUrgentNoticeSheet) {
        UrgentNoticeFormSheet(
            editingMessage = editingNoticeMessage,
            isBusy = uiState.isSending,
            onDismiss = {
                showUrgentNoticeSheet = false
                editingNoticeMessage = null
            },
            onSubmit = { payload, expiresAt ->
                val targetEdit = editingNoticeMessage
                if (targetEdit != null) {
                    viewModel.updateUrgentNotice(targetEdit, payload, expiresAt, currentLanguage, strings) {
                        showUrgentNoticeSheet = false
                        editingNoticeMessage = null
                    }
                } else {
                    viewModel.publishUrgentNotice(payload, expiresAt, currentLanguage, strings) {
                        showUrgentNoticeSheet = false
                    }
                }
            },
        )
    }

    if (showModerationSheet) {
        ChatModerationSheet(
            activeChannel = activeChannel,
            pendingReports = uiState.pendingReports,
            activeMutes = uiState.activeMutes,
            isLoading = uiState.isLoadingModeration,
            onDismiss = { showModerationSheet = false },
            onResolveReport = { report, status, deleteMsg ->
                viewModel.adminResolveReport(report, status, deleteMsg, strings)
            },
            onUnmuteUser = { userId -> viewModel.adminUnmuteUser(userId, strings) },
            onSetSlowMode = { sec ->
                viewModel.adminSetSlowMode(uiState.activeChannelId, sec, strings)
            },
        )
    }
}
