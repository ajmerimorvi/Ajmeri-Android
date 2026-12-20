package com.example.feature.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppStrings
import com.example.core.model.UserProfile
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.File

sealed interface ChatBannerMessage {
    val text: String
    data class Error(override val text: String) : ChatBannerMessage
    data class Info(override val text: String) : ChatBannerMessage
}

data class ChatUiState(
    val isLoadingChannels: Boolean = false,
    val isLoadingMessages: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val isSending: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val realtimeDisconnected: Boolean = false,
    val channels: List<ChatChannelUnread> = emptyList(),
    val activeChannelId: String = CHANNEL_GENERAL,
    val messagesByChannel: Map<String, List<ChatMessageWithSender>> = emptyMap(),
    val pinnedByChannel: Map<String, List<ChatMessageWithSender>> = emptyMap(),
    val hasMoreOlderByChannel: Map<String, Boolean> = emptyMap(),
    val composerText: String = "",
    val replyTarget: ChatMessageWithSender? = null,
    val editingMessage: ChatMessageWithSender? = null,
    val myActiveMute: ChatUserMute? = null,
    val slowModeRemainingSec: Int = 0,
    val pendingReports: List<ChatReport> = emptyList(),
    val activeMutes: List<ChatUserMute> = emptyList(),
    val isLoadingModeration: Boolean = false,
    val banner: ChatBannerMessage? = null,
    val scrollToMessageId: String? = null,
    val scrollToBottomSignal: Long = 0L,
    val myPersonId: String? = null,
) {
    val activeChannel: ChatChannel?
        get() = channels.firstOrNull { it.channel.id == activeChannelId }?.channel

    val activeMessages: List<ChatMessageWithSender>
        get() = messagesByChannel[activeChannelId].orEmpty()

    val activePinned: List<ChatMessageWithSender>
        get() = pinnedByChannel[activeChannelId].orEmpty()

    val activeHasMoreOlder: Boolean
        get() = hasMoreOlderByChannel[activeChannelId] ?: false

    val totalUnreadCount: Int
        get() = totalUnreadBadgeCount(channels)

    val isMutedNow: Boolean
        get() = myActiveMute?.isCurrentlyActive() == true
}

/**
 * In-memory session ViewModel for Community Group Chat.
 * Cleared completely on logout / [onCleared]; never logs message content or persists messages to disk.
 */
class ChatViewModel(
    private val userProfile: UserProfile,
    private val repository: ChatRepository = ChatRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var unsubscribeRealtime: (() -> Unit)? = null
    private var subscribedChannelId: String? = null
    private var isChatScreenVisible: Boolean = false
    private var slowModeJob: Job? = null
    private var badgePollJob: Job? = null
    private var pendingDeepLinkChannel: String? = null
    private var pendingDeepLinkMessageId: String? = null

    init {
        viewModelScope.launch {
            val personId = repository.resolveMyPersonId()
            _uiState.update { it.copy(myPersonId = personId) }
        }
        refreshChannelsAndUnread()
        refreshMyMute()
        startUnreadPollingLoop()
    }

    private fun startUnreadPollingLoop() {
        badgePollJob?.cancel()
        badgePollJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                if (!isChatScreenVisible) {
                    refreshChannelsAndUnread(silent = true)
                }
            }
        }
    }

    fun onScreenVisibilityChanged(visible: Boolean, strings: AppStrings) {
        isChatScreenVisible = visible
        if (visible) {
            val targetChannel = pendingDeepLinkChannel
            val targetMsg = pendingDeepLinkMessageId
            if (targetChannel != null) {
                pendingDeepLinkChannel = null
                pendingDeepLinkMessageId = null
                selectChannel(targetChannel, strings, scrollToMessageId = targetMsg)
            } else {
                val cid = _uiState.value.activeChannelId
                subscribeChannelIfNeeded(cid, strings)
                markActiveChannelRead()
                loadChannelMessages(cid, strings, reset = _uiState.value.messagesByChannel[cid].isNullOrEmpty())
            }
            refreshMyMute()
            refreshChannelsAndUnread(silent = true)
        } else {
            teardownRealtime()
        }
    }

    fun openFromDeepLink(channelId: String, messageId: String?, strings: AppStrings) {
        val normalized = if (channelId.equals(CHANNEL_ANNOUNCEMENTS, ignoreCase = true)) {
            CHANNEL_ANNOUNCEMENTS
        } else {
            CHANNEL_GENERAL
        }
        if (isChatScreenVisible) {
            selectChannel(normalized, strings, scrollToMessageId = messageId)
        } else {
            pendingDeepLinkChannel = normalized
            pendingDeepLinkMessageId = messageId
            _uiState.update {
                it.copy(
                    activeChannelId = normalized,
                    scrollToMessageId = messageId,
                )
            }
        }
    }

    fun consumeScrollToMessageId() {
        _uiState.update { it.copy(scrollToMessageId = null) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(banner = null) }
    }

    fun showError(message: String) {
        _uiState.update { it.copy(banner = ChatBannerMessage.Error(message)) }
    }

    fun refreshChannelsAndUnread(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isLoadingChannels = true) }
            }
            repository.fetchChannelsWithUnread().fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        val activeExists = list.any { it.channel.id == state.activeChannelId }
                        val nextActive = if (activeExists || list.isEmpty()) {
                            state.activeChannelId
                        } else {
                            list.first().channel.id
                        }
                        state.copy(
                            isLoadingChannels = false,
                            channels = list,
                            activeChannelId = nextActive,
                        )
                    }
                },
                onFailure = {
                    if (!silent) {
                        _uiState.update { it.copy(isLoadingChannels = false) }
                    }
                },
            )
        }
    }

    fun refreshMyMute() {
        viewModelScope.launch {
            repository.fetchMyActiveMute().fold(
                onSuccess = { mute -> _uiState.update { it.copy(myActiveMute = mute) } },
                onFailure = { /* keep existing */ },
            )
        }
    }

    fun selectChannel(
        channelId: String,
        strings: AppStrings,
        scrollToMessageId: String? = null,
    ) {
        _uiState.update {
            it.copy(
                activeChannelId = channelId,
                replyTarget = null,
                editingMessage = null,
                composerText = if (it.editingMessage != null) "" else it.composerText,
                scrollToMessageId = scrollToMessageId,
                banner = null,
            )
        }
        loadChannelMessages(channelId, strings, reset = true)
        subscribeChannelIfNeeded(channelId, strings)
        markActiveChannelRead()
    }

    fun reconnectRealtime(strings: AppStrings) {
        teardownRealtime()
        val cid = _uiState.value.activeChannelId
        _uiState.update { it.copy(realtimeDisconnected = false) }
        subscribeChannelIfNeeded(cid, strings)
        loadChannelMessages(cid, strings, reset = true)
        refreshChannelsAndUnread(silent = true)
    }

    private fun subscribeChannelIfNeeded(channelId: String, strings: AppStrings) {
        if (subscribedChannelId == channelId && unsubscribeRealtime != null) return
        teardownRealtime()
        subscribedChannelId = channelId
        unsubscribeRealtime = repository.subscribeToChannel(
            channelId = channelId,
            scope = viewModelScope,
            handlers = ChannelSubscriptionHandlers(
                onInsert = { record ->
                    val newId = (record["id"] as? JsonPrimitive)?.contentOrNull ?: return@ChannelSubscriptionHandlers
                    viewModelScope.launch {
                        val enriched = repository.fetchSingleMessage(newId, strings.chatDefaultMemberName).getOrNull()
                            ?: return@launch
                        if (enriched.isDeleted) return@launch
                        _uiState.update { state ->
                            val current = state.messagesByChannel[channelId].orEmpty()
                            if (current.any { it.id == enriched.id }) {
                                state
                            } else {
                                val nextList = (current + enriched).sortedBy { it.createdAt }
                                val nextPinned = if (enriched.isPinned) {
                                    (listOf(enriched) + state.pinnedByChannel[channelId].orEmpty()
                                        .filterNot { it.id == enriched.id })
                                } else {
                                    state.pinnedByChannel[channelId].orEmpty()
                                }
                                state.copy(
                                    messagesByChannel = state.messagesByChannel + (channelId to nextList),
                                    pinnedByChannel = state.pinnedByChannel + (channelId to nextPinned),
                                )
                            }
                        }
                        if (isChatScreenVisible && _uiState.value.activeChannelId == channelId) {
                            markActiveChannelRead()
                        } else {
                            refreshChannelsAndUnread(silent = true)
                        }
                    }
                },
                onUpdate = { record ->
                    val updatedId = (record["id"] as? JsonPrimitive)?.contentOrNull ?: return@ChannelSubscriptionHandlers
                    viewModelScope.launch {
                        val isDeletedFlag = (record["is_deleted"] as? JsonPrimitive)?.contentOrNull.equals("true", ignoreCase = true)
                        if (isDeletedFlag) {
                            // Keep placeholder visible for soft-deleted messages and strip media
                            _uiState.update { state ->
                                val updatedList = state.messagesByChannel[channelId].orEmpty().map { msg ->
                                    if (msg.id == updatedId) {
                                        msg.copy(isDeleted = true, mediaUrl = null, isPinned = false)
                                    } else {
                                        msg
                                    }
                                }
                                val updatedPinned = state.pinnedByChannel[channelId].orEmpty()
                                    .filterNot { it.id == updatedId }
                                state.copy(
                                    messagesByChannel = state.messagesByChannel + (channelId to updatedList),
                                    pinnedByChannel = state.pinnedByChannel + (channelId to updatedPinned),
                                )
                            }
                            return@launch
                        }

                        val enriched = repository.fetchSingleMessage(updatedId, strings.chatDefaultMemberName).getOrNull()
                            ?: return@launch
                        _uiState.update { state ->
                            val updatedList = state.messagesByChannel[channelId].orEmpty().map { msg ->
                                if (msg.id == enriched.id) enriched else msg
                            }
                            val currentPinned = state.pinnedByChannel[channelId].orEmpty().filterNot { it.id == enriched.id }
                            val updatedPinned = if (enriched.isPinned && !enriched.isDeleted) {
                                listOf(enriched) + currentPinned
                            } else {
                                currentPinned
                            }
                            state.copy(
                                messagesByChannel = state.messagesByChannel + (channelId to updatedList),
                                pinnedByChannel = state.pinnedByChannel + (channelId to updatedPinned),
                            )
                        }
                    }
                },
                onReactionChange = { messageId ->
                    viewModelScope.launch {
                        val refreshed = repository.fetchSingleMessage(messageId, strings.chatDefaultMemberName).getOrNull()
                            ?: return@launch
                        _uiState.update { state ->
                            val list = state.messagesByChannel[channelId].orEmpty()
                            if (list.none { it.id == messageId }) {
                                state
                            } else {
                                val updated = list.map { if (it.id == messageId) refreshed else it }
                                state.copy(messagesByChannel = state.messagesByChannel + (channelId to updated))
                            }
                        }
                    }
                },
                onStatusChange = { disconnected ->
                    _uiState.update { it.copy(realtimeDisconnected = disconnected) }
                },
            ),
        )
    }

    private fun teardownRealtime() {
        unsubscribeRealtime?.invoke()
        unsubscribeRealtime = null
        subscribedChannelId = null
    }

    fun loadChannelMessages(
        channelId: String,
        strings: AppStrings,
        reset: Boolean = false,
    ) {
        viewModelScope.launch {
            if (reset) {
                _uiState.update { it.copy(isLoadingMessages = true) }
            }
            val messagesRes = repository.fetchMessages(
                channelId = channelId,
                limit = CHAT_PAGE_LIMIT,
                defaultMemberName = strings.chatDefaultMemberName,
            )
            val pinnedRes = repository.fetchPinnedMessages(
                channelId = channelId,
                defaultMemberName = strings.chatDefaultMemberName,
            )
            messagesRes.fold(
                onSuccess = { list ->
                    _uiState.update { state ->
                        state.copy(
                            isLoadingMessages = false,
                            messagesByChannel = state.messagesByChannel + (channelId to list),
                            pinnedByChannel = state.pinnedByChannel + (channelId to pinnedRes.getOrDefault(emptyList())),
                            hasMoreOlderByChannel = state.hasMoreOlderByChannel + (channelId to (list.size >= CHAT_PAGE_LIMIT)),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingMessages = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                },
            )
        }
    }

    fun loadOlderMessages(strings: AppStrings) {
        val state = _uiState.value
        val cid = state.activeChannelId
        if (state.isLoadingOlder || !state.activeHasMoreOlder) return
        val oldestTimestamp = state.activeMessages.firstOrNull()?.createdAt?.takeIf { it.isNotBlank() } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOlder = true) }
            repository.fetchMessages(
                channelId = cid,
                limit = CHAT_PAGE_LIMIT,
                beforeTimestamp = oldestTimestamp,
                defaultMemberName = strings.chatDefaultMemberName,
            ).fold(
                onSuccess = { older ->
                    _uiState.update { current ->
                        val existing = current.messagesByChannel[cid].orEmpty()
                        val existingIds = existing.map { it.id }.toSet()
                        val merged = older.filterNot { it.id in existingIds } + existing
                        current.copy(
                            isLoadingOlder = false,
                            messagesByChannel = current.messagesByChannel + (cid to merged),
                            hasMoreOlderByChannel = current.hasMoreOlderByChannel + (cid to (older.size >= CHAT_PAGE_LIMIT)),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingOlder = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                },
            )
        }
    }

    private fun markActiveChannelRead() {
        val cid = _uiState.value.activeChannelId
        viewModelScope.launch {
            repository.markChannelRead(cid).onSuccess {
                _uiState.update { state ->
                    val updatedChannels = state.channels.map { entry ->
                        if (entry.channel.id == cid) entry.copy(unreadCount = 0) else entry
                    }
                    state.copy(channels = updatedChannels)
                }
            }
        }
    }

    // --- Composer & Sending ---

    fun onComposerTextChanged(text: String) {
        _uiState.update { it.copy(composerText = text.take(CHAT_TEXT_MAX_LENGTH + 50)) }
    }

    fun startReply(message: ChatMessageWithSender) {
        _uiState.update { it.copy(replyTarget = message, editingMessage = null) }
    }

    fun startEdit(message: ChatMessageWithSender) {
        _uiState.update {
            it.copy(
                editingMessage = message,
                replyTarget = null,
                composerText = message.content,
            )
        }
    }

    fun clearReplyOrEdit() {
        _uiState.update {
            it.copy(
                replyTarget = null,
                editingMessage = null,
                composerText = if (it.editingMessage != null) "" else it.composerText,
            )
        }
    }

    fun submitComposerText(strings: AppStrings) {
        val state = _uiState.value
        val trimmed = state.composerText.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.length > CHAT_TEXT_MAX_LENGTH) {
            _uiState.update { it.copy(banner = ChatBannerMessage.Error(strings.chatErrMessageTooLong)) }
            return
        }

        val editing = state.editingMessage
        if (editing != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSending = true, banner = null) }
                repository.editOwnMessage(editing.id, trimmed).fold(
                    onSuccess = {
                        val refreshed = repository.fetchSingleMessage(editing.id, strings.chatDefaultMemberName).getOrNull()
                        _uiState.update { cur ->
                            val cid = editing.channelId
                            val list = cur.messagesByChannel[cid].orEmpty().map { msg ->
                                if (msg.id == editing.id) refreshed ?: msg.copy(content = trimmed, editedAt = currentUtcIsoTimestamp()) else msg
                            }
                            cur.copy(
                                isSending = false,
                                editingMessage = null,
                                composerText = "",
                                messagesByChannel = cur.messagesByChannel + (cid to list),
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isSending = false,
                                banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                            )
                        }
                    },
                )
            }
            return
        }

        val cid = state.activeChannelId
        val replyId = state.replyTarget?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, banner = null) }
            repository.sendMessage(
                payload = SendMessagePayload(
                    channelId = cid,
                    messageType = MSG_TYPE_TEXT,
                    content = trimmed,
                    replyToId = replyId,
                    senderPersonId = state.myPersonId,
                ),
                defaultMemberName = strings.chatDefaultMemberName,
            ).fold(
                onSuccess = { sent ->
                    appendSentMessageAndNotifyIfAdminAnnouncement(sent)
                    _uiState.update { it.copy(isSending = false, composerText = "", replyTarget = null) }
                    maybeStartSlowModeCountdown(cid)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                    refreshMyMute()
                },
            )
        }
    }

    fun sendImage(context: Context, imageUri: Uri, strings: AppStrings) {
        val (mime, size) = inspectUriMetadata(context, imageUri)
        val validationError = validateChatImage(mimeType = mime, sizeBytes = size)
        if (validationError != null) {
            val msg = if (validationError == ChatImageValidationError.INVALID_TYPE) {
                strings.chatErrImageType
            } else {
                strings.chatErrImageTooLarge
            }
            _uiState.update { it.copy(banner = ChatBannerMessage.Error(msg)) }
            return
        }

        val state = _uiState.value
        val cid = state.activeChannelId
        val replyId = state.replyTarget?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingMedia = true, banner = null) }
            repository.sendImageMessage(
                context = context,
                channelId = cid,
                imageUri = imageUri,
                replyToId = replyId,
                senderPersonId = state.myPersonId,
                defaultMemberName = strings.chatDefaultMemberName,
            ).fold(
                onSuccess = { sent ->
                    appendSentMessageAndNotifyIfAdminAnnouncement(sent)
                    _uiState.update { it.copy(isUploadingMedia = false, replyTarget = null) }
                    maybeStartSlowModeCountdown(cid)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isUploadingMedia = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                },
            )
        }
    }

    fun sendVoiceNote(audioFile: File, durationSec: Int, strings: AppStrings) {
        val validation = validateChatVoice(audioFile.length(), clampVoiceDurationSec(durationSec))
        if (validation != null) {
            runCatching { audioFile.delete() }
            val msg = if (validation == ChatVoiceValidationError.INVALID_DURATION) {
                strings.chatErrVoiceDuration
            } else {
                strings.chatErrVoiceTooLarge
            }
            _uiState.update { it.copy(banner = ChatBannerMessage.Error(msg)) }
            return
        }

        val state = _uiState.value
        val cid = state.activeChannelId
        val replyId = state.replyTarget?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingMedia = true, banner = null) }
            try {
                repository.sendVoiceMessage(
                    channelId = cid,
                    audioFile = audioFile,
                    durationSec = durationSec,
                    replyToId = replyId,
                    senderPersonId = state.myPersonId,
                    defaultMemberName = strings.chatDefaultMemberName,
                ).fold(
                    onSuccess = { sent ->
                        appendSentMessageAndNotifyIfAdminAnnouncement(sent)
                        _uiState.update { it.copy(isUploadingMedia = false, replyTarget = null) }
                        maybeStartSlowModeCountdown(cid)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isUploadingMedia = false,
                                banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                            )
                        }
                    },
                )
            } finally {
                runCatching { audioFile.delete() }
            }
        }
    }

    fun publishUrgentNotice(
        payload: UrgentNoticePayload,
        expiresAtIso: String?,
        language: AppLanguage,
        strings: AppStrings,
        onComplete: () -> Unit,
    ) {
        val summary = buildUrgentNoticeSummaryText(payload, language)
        val cid = _uiState.value.activeChannelId
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, banner = null) }
            repository.sendMessage(
                payload = SendMessagePayload(
                    channelId = cid,
                    messageType = MSG_TYPE_URGENT_NOTICE,
                    content = summary,
                    noticePayload = payload,
                    noticeStatus = NOTICE_STATUS_ACTIVE,
                    expiresAt = expiresAtIso,
                    senderPersonId = _uiState.value.myPersonId,
                ),
                defaultMemberName = strings.chatDefaultMemberName,
            ).fold(
                onSuccess = { sent ->
                    appendSentMessageAndNotifyIfAdminAnnouncement(sent)
                    _uiState.update { it.copy(isSending = false) }
                    onComplete()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                },
            )
        }
    }

    fun updateUrgentNotice(
        message: ChatMessageWithSender,
        payload: UrgentNoticePayload,
        expiresAtIso: String?,
        language: AppLanguage,
        strings: AppStrings,
        onComplete: () -> Unit,
    ) {
        val summary = buildUrgentNoticeSummaryText(payload, language)
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, banner = null) }
            repository.adminUpdateUrgentNotice(
                messageId = message.id,
                updates = AdminUrgentNoticeUpdate(
                    noticePayload = payload,
                    content = summary,
                    expiresAt = expiresAtIso,
                ),
            ).fold(
                onSuccess = {
                    refreshSingleMessageIntoFeed(message.channelId, message.id, strings)
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            banner = ChatBannerMessage.Info(strings.chatActionSuccess),
                        )
                    }
                    onComplete()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            banner = ChatBannerMessage.Error(formatChatError(err, strings)),
                        )
                    }
                },
            )
        }
    }

    fun resolveUrgentNotice(message: ChatMessageWithSender, strings: AppStrings) {
        viewModelScope.launch {
            repository.adminUpdateUrgentNotice(
                messageId = message.id,
                updates = AdminUrgentNoticeUpdate(noticeStatus = NOTICE_STATUS_RESOLVED),
            ).fold(
                onSuccess = {
                    refreshSingleMessageIntoFeed(message.channelId, message.id, strings)
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatNoticeResolvedBadge)) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    private fun appendSentMessageAndNotifyIfAdminAnnouncement(sent: ChatMessageWithSender) {
        _uiState.update { state ->
            val current = state.messagesByChannel[sent.channelId].orEmpty()
            val merged = if (current.any { it.id == sent.id }) {
                current.map { if (it.id == sent.id) sent else it }
            } else {
                (current + sent).sortedBy { it.createdAt }
            }
            state.copy(
                messagesByChannel = state.messagesByChannel + (sent.channelId to merged),
                scrollToBottomSignal = state.scrollToBottomSignal + 1L,
            )
        }
        markActiveChannelRead()
        // Enqueue announcement in-app notification once per new admin post in announcements (never for edits)
        if (userProfile.role.isAdmin && sent.channelId == CHANNEL_ANNOUNCEMENTS && sent.id.isNotBlank()) {
            viewModelScope.launch {
                repository.enqueueAnnouncementPush(sent.id)
            }
        }
    }

    private fun maybeStartSlowModeCountdown(channelId: String) {
        if (userProfile.role.isAdmin) return
        val slowSec = _uiState.value.channels.firstOrNull { it.channel.id == channelId }?.channel?.slowModeSeconds ?: 0
        if (slowSec <= 0) return
        slowModeJob?.cancel()
        slowModeJob = viewModelScope.launch {
            for (remaining in slowSec downTo 1) {
                _uiState.update { it.copy(slowModeRemainingSec = remaining) }
                delay(1000L)
            }
            _uiState.update { it.copy(slowModeRemainingSec = 0) }
        }
    }

    // --- Reactions, own delete, reports ---

    fun toggleReaction(message: ChatMessageWithSender, emoji: String, strings: AppStrings) {
        viewModelScope.launch {
            repository.toggleReaction(message.id, emoji).fold(
                onSuccess = {
                    refreshSingleMessageIntoFeed(message.channelId, message.id, strings)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun deleteOwnMessage(message: ChatMessageWithSender, strings: AppStrings) {
        viewModelScope.launch {
            val res = if (userProfile.role.isAdmin) {
                repository.adminDeleteMessage(message.id)
            } else {
                repository.deleteOwnMessage(message.id)
            }
            res.fold(
                onSuccess = {
                    markLocalMessageDeleted(message.channelId, message.id)
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatDeleteOwnDone)) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun reportMessage(messageId: String, reason: String, strings: AppStrings) {
        viewModelScope.launch {
            repository.reportMessage(messageId, reason).fold(
                onSuccess = {
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatReportSubmittedToast)) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    // --- Admin Moderation ---

    fun loadModerationData() {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingModeration = true) }
            val reportsRes = repository.listPendingReports(30)
            val mutesRes = repository.listActiveMutes()
            _uiState.update {
                it.copy(
                    isLoadingModeration = false,
                    pendingReports = reportsRes.getOrDefault(emptyList()),
                    activeMutes = mutesRes.getOrDefault(emptyList()),
                )
            }
        }
    }

    fun adminTogglePin(message: ChatMessageWithSender, strings: AppStrings) {
        if (!userProfile.role.isAdmin) return
        val nextPin = !message.isPinned
        viewModelScope.launch {
            repository.adminTogglePin(message.id, nextPin).fold(
                onSuccess = {
                    refreshSingleMessageIntoFeed(message.channelId, message.id, strings)
                    loadPinnedForChannel(message.channelId, strings)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun adminDeleteMessageById(channelId: String, messageId: String, strings: AppStrings) {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            repository.adminDeleteMessage(messageId).fold(
                onSuccess = {
                    markLocalMessageDeleted(channelId, messageId)
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatDeleteOwnDone)) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun adminMuteUser(targetUserId: String, hours: Int, reason: String, strings: AppStrings) {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            repository.adminMuteUser(targetUserId, hours, reason).fold(
                onSuccess = {
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatActionSuccess)) }
                    loadModerationData()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun adminUnmuteUser(targetUserId: String, strings: AppStrings) {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            repository.adminUnmuteUser(targetUserId).fold(
                onSuccess = {
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatActionSuccess)) }
                    loadModerationData()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun adminSetSlowMode(channelId: String, seconds: Int, strings: AppStrings) {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            repository.adminSetSlowMode(channelId, seconds).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val updated = state.channels.map { entry ->
                            if (entry.channel.id == channelId) {
                                entry.copy(channel = entry.channel.copy(slowModeSeconds = seconds))
                            } else {
                                entry
                            }
                        }
                        state.copy(
                            channels = updated,
                            banner = ChatBannerMessage.Info(strings.chatActionSuccess),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    fun adminResolveReport(
        report: ChatReport,
        status: String,
        deleteMessageAlso: Boolean,
        strings: AppStrings,
    ) {
        if (!userProfile.role.isAdmin) return
        viewModelScope.launch {
            if (deleteMessageAlso) {
                repository.adminDeleteMessage(report.messageId).onSuccess {
                    markLocalMessageDeleted(_uiState.value.activeChannelId, report.messageId)
                }
            }
            repository.adminResolveReport(report.id, status).fold(
                onSuccess = {
                    loadModerationData()
                    _uiState.update { it.copy(banner = ChatBannerMessage.Info(strings.chatActionSuccess)) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(banner = ChatBannerMessage.Error(formatChatError(err, strings))) }
                },
            )
        }
    }

    private fun loadPinnedForChannel(channelId: String, strings: AppStrings) {
        viewModelScope.launch {
            repository.fetchPinnedMessages(channelId, strings.chatDefaultMemberName).onSuccess { pinned ->
                _uiState.update { it.copy(pinnedByChannel = it.pinnedByChannel + (channelId to pinned)) }
            }
        }
    }

    private fun refreshSingleMessageIntoFeed(channelId: String, messageId: String, strings: AppStrings) {
        viewModelScope.launch {
            val refreshed = repository.fetchSingleMessage(messageId, strings.chatDefaultMemberName).getOrNull()
                ?: return@launch
            _uiState.update { state ->
                val list = state.messagesByChannel[channelId].orEmpty().map { if (it.id == messageId) refreshed else it }
                val pinned = if (refreshed.isPinned && !refreshed.isDeleted) {
                    listOf(refreshed) + state.pinnedByChannel[channelId].orEmpty().filterNot { it.id == messageId }
                } else {
                    state.pinnedByChannel[channelId].orEmpty().filterNot { it.id == messageId }
                }
                state.copy(
                    messagesByChannel = state.messagesByChannel + (channelId to list),
                    pinnedByChannel = state.pinnedByChannel + (channelId to pinned),
                )
            }
        }
    }

    private fun markLocalMessageDeleted(channelId: String, messageId: String) {
        _uiState.update { state ->
            val updated = state.messagesByChannel.mapValues { (cid, list) ->
                if (cid == channelId || list.any { it.id == messageId }) {
                    list.map { if (it.id == messageId) it.copy(isDeleted = true, mediaUrl = null, isPinned = false) else it }
                } else {
                    list
                }
            }
            val updatedPinned = state.pinnedByChannel.mapValues { (_, list) ->
                list.filterNot { it.id == messageId }
            }
            state.copy(
                messagesByChannel = updated,
                pinnedByChannel = updatedPinned,
            )
        }
    }

    override fun onCleared() {
        badgePollJob?.cancel()
        slowModeJob?.cancel()
        teardownRealtime()
        // Explicitly drop in-memory message cache on logout/dispose
        _uiState.value = ChatUiState()
        super.onCleared()
    }
}
