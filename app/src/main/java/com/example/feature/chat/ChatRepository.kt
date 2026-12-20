package com.example.feature.chat

import android.content.Context
import android.net.Uri
import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.media.IMAGEKIT_CHAT_MEDIA_FOLDER
import com.example.core.media.IMAGEKIT_CHAT_VOICE_FOLDER
import com.example.core.media.PhotoUploadService
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.File

private const val MESSAGE_SELECT_COLUMNS =
    "id,channel_id,sender_auth_id,sender_person_id,message_type,content," +
        "media_url,media_duration_sec,notice_payload,notice_status,expires_at," +
        "reply_to_id,is_pinned,is_deleted,edited_at,created_at," +
        "persons:sender_person_id(first_name_gu,first_name_en,last_name_gu,last_name_en,person_code)," +
        "chat_message_reactions(emoji,user_id)"

data class ChannelSubscriptionHandlers(
    val onInsert: (JsonObject) -> Unit = {},
    val onUpdate: (JsonObject) -> Unit = {},
    val onReactionChange: (messageId: String) -> Unit = {},
    val onStatusChange: (isDisconnected: Boolean) -> Unit = {},
)

/**
 * Community Group Chat repository mirroring `src/modules/chat/chatService.ts` function by function.
 * All media uploads go exclusively to ImageKit via [PhotoUploadService] (`imagekit-auth`).
 * Never logs message content or persists messages to disk.
 */
class ChatRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
    private val photoUploadService: PhotoUploadService = PhotoUploadService(clientProvider),
) {
    fun currentUserId(): String? = runCatching {
        clientProvider().auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    suspend fun resolveMyPersonId(): String? = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc(RPC_RESOLVE_MY_PERSON_ID)
        val raw = response.data.trim()
        when {
            raw.isEmpty() || raw == "null" -> null
            raw.startsWith('"') && raw.endsWith('"') -> raw.trim('"').takeIf { it.isNotEmpty() }
            raw.startsWith('{') -> {
                val obj = runCatching {
                    SupabaseClientProvider.appJson.parseToJsonElement(raw) as? JsonObject
                }.getOrNull()
                (obj?.get("person_id") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: (obj?.get("id") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            }
            else -> raw.takeIf { it.length >= 8 }
        }
    }.getOrNull()

    // --- Channels & unread ---

    suspend fun fetchChannelsWithUnread(): Result<List<ChatChannelUnread>> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val db = clientProvider()

        val channels = db.from(TABLE_CHAT_CHANNELS)
            .select {
                filter { eq("is_active", true) }
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseChatChannel)

        val reads = db.from(TABLE_CHAT_READS)
            .select(Columns.raw("channel_id,last_read_at")) {
                filter { eq("user_id", uid) }
            }
            .decodeList<JsonObject>()

        val readMap = reads.associate { row ->
            val cid = (row["channel_id"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val lastRead = (row["last_read_at"] as? JsonPrimitive)?.contentOrNull
            cid to lastRead
        }

        channels.map { ch ->
            val lastRead = readMap[ch.id]
            val unreadCount = db.from(TABLE_CHAT_MESSAGES)
                .select(columns = Columns.list("id")) {
                    count(Count.EXACT)
                    head = true
                    filter {
                        eq("channel_id", ch.id)
                        eq("is_deleted", false)
                        if (!lastRead.isNullOrBlank()) {
                            gt("created_at", lastRead)
                        }
                    }
                }
                .countOrNull()
                ?.toInt()
                ?: 0

            ChatChannelUnread(
                channel = ch,
                unreadCount = unreadCount.coerceAtLeast(0),
                lastReadAt = lastRead,
            )
        }
    }

    suspend fun fetchChannel(channelId: String): Result<ChatChannel?> = runIoCatching {
        ensureConfigured()
        clientProvider().from(TABLE_CHAT_CHANNELS)
            .select {
                filter {
                    eq("id", channelId.trim())
                    eq("is_active", true)
                }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()
            ?.let(::parseChatChannel)
    }

    suspend fun markChannelRead(channelId: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("user_id", uid)
            put("channel_id", channelId.trim())
            put("last_read_at", currentUtcIsoTimestamp())
        }
        clientProvider().from(TABLE_CHAT_READS)
            .upsert(payload) {
                onConflict = "user_id,channel_id"
            }
    }.map { }

    // --- Messages ---

    suspend fun fetchMessages(
        channelId: String,
        limit: Long = CHAT_PAGE_LIMIT,
        beforeTimestamp: String? = null,
        defaultMemberName: String = "Member",
    ): Result<List<ChatMessageWithSender>> = runIoCatching {
        ensureConfigured()
        val uid = currentUserId()
        val db = clientProvider()

        val rawRows = db.from(TABLE_CHAT_MESSAGES)
            .select(Columns.raw(MESSAGE_SELECT_COLUMNS)) {
                filter {
                    eq("channel_id", channelId.trim())
                    eq("is_deleted", false)
                    if (!beforeTimestamp.isNullOrBlank()) {
                        lt("created_at", beforeTimestamp)
                    }
                }
                order(column = "created_at", order = Order.DESCENDING)
                limit(limit)
            }
            .decodeList<JsonObject>()

        val enriched = enrichMessagesWithProfiles(db, rawRows, uid, defaultMemberName)
        // Oldest -> newest for UI feed
        enriched.reversed()
    }

    suspend fun fetchSingleMessage(
        messageId: String,
        defaultMemberName: String = "Member",
    ): Result<ChatMessageWithSender?> = runIoCatching {
        ensureConfigured()
        val uid = currentUserId()
        val db = clientProvider()
        val row = db.from(TABLE_CHAT_MESSAGES)
            .select(Columns.raw(MESSAGE_SELECT_COLUMNS)) {
                filter { eq("id", messageId.trim()) }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull() ?: return@runIoCatching null
        enrichMessagesWithProfiles(db, listOf(row), uid, defaultMemberName).firstOrNull()
    }

    suspend fun fetchPinnedMessages(
        channelId: String,
        defaultMemberName: String = "Member",
    ): Result<List<ChatMessageWithSender>> = runIoCatching {
        ensureConfigured()
        val uid = currentUserId()
        val db = clientProvider()
        val rawRows = db.from(TABLE_CHAT_MESSAGES)
            .select(Columns.raw(MESSAGE_SELECT_COLUMNS)) {
                filter {
                    eq("channel_id", channelId.trim())
                    eq("is_pinned", true)
                    eq("is_deleted", false)
                }
                order(column = "created_at", order = Order.DESCENDING)
                limit(20)
            }
            .decodeList<JsonObject>()
        enrichMessagesWithProfiles(db, rawRows, uid, defaultMemberName)
    }

    private suspend fun enrichMessagesWithProfiles(
        db: SupabaseClient,
        rawRows: List<JsonObject>,
        myUserId: String?,
        defaultMemberName: String,
    ): List<ChatMessageWithSender> {
        val senderIds = rawRows.mapNotNull { row ->
            (row["sender_auth_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }.distinct()

        val profileMap = mutableMapOf<String, Pair<String?, String?>>()
        if (senderIds.isNotEmpty()) {
            val profiles = runCatching {
                db.from(TABLE_PROFILES)
                    .select(Columns.raw("id,display_name,full_name,role")) {
                        filter { isIn("id", senderIds) }
                    }
                    .decodeList<JsonObject>()
            }.getOrDefault(emptyList())

            for (p in profiles) {
                val id = (p["id"] as? JsonPrimitive)?.contentOrNull ?: continue
                val displayName = (p["display_name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: (p["full_name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                val role = (p["role"] as? JsonPrimitive)?.contentOrNull
                profileMap[id] = displayName to role
            }
        }

        val parsed = rawRows.map { parseChatMessageWithSender(it, myUserId, profileMap, defaultMemberName) }
        val byId = parsed.associateBy { it.id }

        // Resolve reply previews for replies inside the same batch
        return parsed.map { msg ->
            val replyId = msg.replyToId
            if (!replyId.isNullOrBlank()) {
                val target = byId[replyId]
                if (target != null) {
                    msg.copy(
                        replyPreview = ChatReplyPreview(
                            id = target.id,
                            content = target.content,
                            senderDisplayName = target.senderDisplayName,
                            messageType = target.messageType,
                        ),
                    )
                } else {
                    msg
                }
            } else {
                msg
            }
        }
    }

    suspend fun sendMessage(
        payload: SendMessagePayload,
        defaultMemberName: String = "Member",
    ): Result<ChatMessageWithSender> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val body = buildJsonObject {
            put("channel_id", payload.channelId.trim())
            put("sender_auth_id", uid)
            payload.senderPersonId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("sender_person_id", it) }
            put("message_type", payload.messageType)
            put("content", payload.content)
            if (payload.mediaUrl.isNullOrBlank()) put("media_url", JsonNull) else put("media_url", payload.mediaUrl)
            if (payload.mediaDurationSec == null) {
                put("media_duration_sec", JsonNull)
            } else {
                put("media_duration_sec", clampVoiceDurationSec(payload.mediaDurationSec))
            }
            if (payload.noticePayload == null) {
                put("notice_payload", JsonNull)
            } else {
                put("notice_payload", payload.noticePayload.toJsonObject())
            }
            put("notice_status", payload.noticeStatus)
            if (payload.expiresAt.isNullOrBlank()) put("expires_at", JsonNull) else put("expires_at", payload.expiresAt)
            if (payload.replyToId.isNullOrBlank()) put("reply_to_id", JsonNull) else put("reply_to_id", payload.replyToId)
        }

        val inserted = clientProvider().from(TABLE_CHAT_MESSAGES)
            .insert(body) {
                select()
            }
            .decodeSingle<JsonObject>()
        val msgId = (inserted["id"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        if (msgId.isNotEmpty()) {
            fetchSingleMessage(msgId, defaultMemberName).getOrNull()
                ?: parseChatMessageWithSender(inserted, uid, emptyMap(), defaultMemberName)
        } else {
            parseChatMessageWithSender(inserted, uid, emptyMap(), defaultMemberName)
        }
    }

    suspend fun editOwnMessage(
        messageId: String,
        newContent: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("content", newContent)
        }
        clientProvider().from(TABLE_CHAT_MESSAGES)
            .update(payload) {
                filter { eq("id", messageId.trim()) }
            }
    }.map { }

    suspend fun deleteOwnMessage(messageId: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("is_deleted", true)
            put("media_url", JsonNull)
        }
        clientProvider().from(TABLE_CHAT_MESSAGES)
            .update(payload) {
                filter { eq("id", messageId.trim()) }
            }
    }.map { }

    // --- Media (ImageKit only) ---

    suspend fun uploadChatImage(context: Context, imageUri: Uri): Result<String> =
        photoUploadService.uploadImageToFolder(
            context = context,
            uri = imageUri,
            folder = IMAGEKIT_CHAT_MEDIA_FOLDER,
        )

    suspend fun uploadChatVoice(audioFile: File, durationSec: Int): Result<Pair<String, Int>> {
        val clamped = clampVoiceDurationSec(durationSec)
        val validation = validateChatVoice(audioFile.length(), clamped)
        if (validation != null) {
            return Result.failure(IllegalArgumentException(
                if (validation == ChatVoiceValidationError.INVALID_DURATION) {
                    "Voice note must be 60 seconds or less."
                } else {
                    "Voice note exceeds 1 MB."
                },
            ))
        }
        return photoUploadService.uploadAudioToFolder(
            audioFile = audioFile,
            folder = IMAGEKIT_CHAT_VOICE_FOLDER,
            mimeType = "audio/mp4",
        ).map { url -> url to clamped }
    }

    suspend fun sendImageMessage(
        context: Context,
        channelId: String,
        imageUri: Uri,
        replyToId: String?,
        senderPersonId: String?,
        defaultMemberName: String = "Member",
    ): Result<ChatMessageWithSender> {
        val url = uploadChatImage(context, imageUri).getOrElse { return Result.failure(it) }
        return sendMessage(
            payload = SendMessagePayload(
                channelId = channelId,
                messageType = MSG_TYPE_IMAGE,
                content = "",
                mediaUrl = url,
                replyToId = replyToId,
                senderPersonId = senderPersonId,
            ),
            defaultMemberName = defaultMemberName,
        )
    }

    suspend fun sendVoiceMessage(
        channelId: String,
        audioFile: File,
        durationSec: Int,
        replyToId: String?,
        senderPersonId: String?,
        defaultMemberName: String = "Member",
    ): Result<ChatMessageWithSender> {
        val (url, clampedDuration) = uploadChatVoice(audioFile, durationSec)
            .getOrElse { return Result.failure(it) }
        return sendMessage(
            payload = SendMessagePayload(
                channelId = channelId,
                messageType = MSG_TYPE_VOICE,
                content = "",
                mediaUrl = url,
                mediaDurationSec = clampedDuration,
                replyToId = replyToId,
                senderPersonId = senderPersonId,
            ),
            defaultMemberName = defaultMemberName,
        )
    }

    // --- Reactions ---

    suspend fun toggleReaction(messageId: String, emoji: String): Result<Boolean> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val db = clientProvider()

        val existing = db.from(TABLE_CHAT_REACTIONS)
            .select(Columns.raw("emoji")) {
                filter {
                    eq("message_id", messageId.trim())
                    eq("user_id", uid)
                    eq("emoji", emoji)
                }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()

        if (existing != null) {
            db.from(TABLE_CHAT_REACTIONS).delete {
                filter {
                    eq("message_id", messageId.trim())
                    eq("user_id", uid)
                    eq("emoji", emoji)
                }
            }
            false
        } else {
            val payload = buildJsonObject {
                put("message_id", messageId.trim())
                put("user_id", uid)
                put("emoji", emoji)
            }
            db.from(TABLE_CHAT_REACTIONS).insert(payload)
            true
        }
    }

    // --- Reports & mutes ---

    suspend fun reportMessage(messageId: String, reason: String): Result<ChatReport> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val payload = buildJsonObject {
            put("message_id", messageId.trim())
            put("reported_by", uid)
            put("reason", reason.trim())
        }
        val row = clientProvider().from(TABLE_CHAT_REPORTS)
            .insert(payload) { select() }
            .decodeSingle<JsonObject>()
        parseChatReport(row)
    }

    suspend fun fetchMyActiveMute(): Result<ChatUserMute?> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val row = clientProvider().from(TABLE_CHAT_USER_MUTES)
            .select {
                filter { eq("user_id", uid) }
                limit(1)
            }
            .decodeList<JsonObject>()
            .firstOrNull()
        row?.let(::parseChatUserMute)?.takeIf { it.isCurrentlyActive() }
    }

    suspend fun listActiveMutes(): Result<List<ChatUserMute>> = runIoCatching {
        ensureConfigured()
        clientProvider().from(TABLE_CHAT_USER_MUTES)
            .select {
                order(column = "muted_until", order = Order.DESCENDING)
            }
            .decodeList<JsonObject>()
            .map(::parseChatUserMute)
            .filter { it.isCurrentlyActive() }
    }

    suspend fun listPendingReports(limit: Long = 30): Result<List<ChatReport>> = runIoCatching {
        ensureConfigured()
        clientProvider().from(TABLE_CHAT_REPORTS)
            .select {
                filter { eq("status", REPORT_STATUS_PENDING) }
                order(column = "created_at", order = Order.DESCENDING)
                limit(limit)
            }
            .decodeList<JsonObject>()
            .map(::parseChatReport)
    }

    // --- Announcement push (idempotent by message_id) ---

    suspend fun enqueueAnnouncementPush(messageId: String): Result<Boolean> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_message_id", messageId.trim())
        }
        val response = clientProvider().postgrest.rpc(RPC_CHAT_ENQUEUE_ANNOUNCEMENT_PUSH, params)
        val obj = runCatching {
            SupabaseClientProvider.appJson.parseToJsonElement(response.data) as? JsonObject
        }.getOrNull()
        val enqueued = (obj?.get("enqueued") as? JsonPrimitive)?.booleanOrNull ?: false
        val reason = (obj?.get("reason") as? JsonPrimitive)?.contentOrNull
        if (reason == "already_sent") true else enqueued
    }

    // --- Admin actions (each writes chat_audit_logs via chat_write_audit) ---

    private suspend fun writeAudit(
        action: String,
        targetMessageId: String? = null,
        targetUserId: String? = null,
        metadata: JsonObject = buildJsonObject {},
    ) {
        val params = buildJsonObject {
            put("p_action", action)
            if (targetMessageId.isNullOrBlank()) put("p_target_message_id", JsonNull) else put("p_target_message_id", targetMessageId)
            if (targetUserId.isNullOrBlank()) put("p_target_user_id", JsonNull) else put("p_target_user_id", targetUserId)
            put("p_metadata", metadata)
        }
        clientProvider().postgrest.rpc(RPC_CHAT_WRITE_AUDIT, params)
    }

    suspend fun adminUpdateUrgentNotice(
        messageId: String,
        updates: AdminUrgentNoticeUpdate,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            updates.noticePayload?.let { put("notice_payload", it.toJsonObject()) }
            updates.noticeStatus?.let { put("notice_status", it) }
            updates.content?.let { put("content", it) }
            if (updates.expiresAt != null) put("expires_at", updates.expiresAt)
            put("edited_at", currentUtcIsoTimestamp())
        }
        clientProvider().from(TABLE_CHAT_MESSAGES)
            .update(payload) {
                filter {
                    eq("id", messageId.trim())
                    eq("message_type", MSG_TYPE_URGENT_NOTICE)
                }
            }
        val action = if (updates.noticeStatus == NOTICE_STATUS_RESOLVED) "resolve_notice" else "correct_notice"
        writeAudit(
            action = action,
            targetMessageId = messageId.trim(),
            metadata = buildJsonObject {
                updates.noticeStatus?.let { put("notice_status", it) }
            },
        )
    }.map { }

    suspend fun adminTogglePin(messageId: String, isPinned: Boolean): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject { put("is_pinned", isPinned) }
        clientProvider().from(TABLE_CHAT_MESSAGES)
            .update(payload) {
                filter { eq("id", messageId.trim()) }
            }
        writeAudit(
            action = if (isPinned) "pin_message" else "unpin_message",
            targetMessageId = messageId.trim(),
        )
    }.map { }

    suspend fun adminDeleteMessage(messageId: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("is_deleted", true)
            put("media_url", JsonNull)
        }
        clientProvider().from(TABLE_CHAT_MESSAGES)
            .update(payload) {
                filter { eq("id", messageId.trim()) }
            }
        writeAudit(
            action = "delete_message",
            targetMessageId = messageId.trim(),
        )
    }.map { }

    suspend fun adminMuteUser(
        userId: String,
        hours: Int,
        reason: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val mutedUntilMs = System.currentTimeMillis() + hours.coerceAtLeast(1) * 3_600_000L
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val mutedUntilIso = fmt.format(java.util.Date(mutedUntilMs))
        val payload = buildJsonObject {
            put("user_id", userId.trim())
            put("muted_until", mutedUntilIso)
            put("reason", reason.trim())
            put("muted_by", uid)
        }
        clientProvider().from(TABLE_CHAT_USER_MUTES)
            .upsert(payload) {
                onConflict = "user_id"
            }
        writeAudit(
            action = "mute_user",
            targetUserId = userId.trim(),
            metadata = buildJsonObject {
                put("hours", hours)
                put("reason", reason.trim())
                put("muted_until", mutedUntilIso)
            },
        )
    }.map { }

    suspend fun adminUnmuteUser(userId: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        clientProvider().from(TABLE_CHAT_USER_MUTES)
            .delete {
                filter { eq("user_id", userId.trim()) }
            }
        writeAudit(
            action = "unmute_user",
            targetUserId = userId.trim(),
        )
    }.map { }

    suspend fun adminSetSlowMode(channelId: String, seconds: Int): Result<Unit> = runIoCatching {
        ensureConfigured()
        val safeSec = seconds.coerceAtLeast(0)
        val payload = buildJsonObject { put("slow_mode_seconds", safeSec) }
        clientProvider().from(TABLE_CHAT_CHANNELS)
            .update(payload) {
                filter { eq("id", channelId.trim()) }
            }
        writeAudit(
            action = "slow_mode",
            metadata = buildJsonObject {
                put("channel_id", channelId.trim())
                put("seconds", safeSec)
            },
        )
    }.map { }

    suspend fun adminResolveReport(
        reportId: String,
        status: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = requireCurrentUserId()
        val normalized = if (status == REPORT_STATUS_REVIEWED) REPORT_STATUS_REVIEWED else REPORT_STATUS_DISMISSED
        val payload = buildJsonObject {
            put("status", normalized)
            put("reviewed_by", uid)
        }
        clientProvider().from(TABLE_CHAT_REPORTS)
            .update(payload) {
                filter { eq("id", reportId.trim()) }
            }
        writeAudit(
            action = if (normalized == REPORT_STATUS_REVIEWED) "resolve_report" else "dismiss_report",
            metadata = buildJsonObject { put("report_id", reportId.trim()) },
        )
    }.map { }

    // --- Realtime subscription ---

    fun subscribeToChannel(
        channelId: String,
        scope: CoroutineScope,
        handlers: ChannelSubscriptionHandlers,
    ): () -> Unit {
        if (!SupabaseConfig.isConfigured) {
            handlers.onStatusChange(true)
            return {}
        }
        val db = clientProvider()
        val realtime = db.realtime
        val msgTopic = "chat-messages:$channelId"
        val rxnTopic = "chat-reactions:$channelId"

        val msgChannel = realtime.channel(msgTopic) {}
        val rxnChannel = realtime.channel(rxnTopic) {}

        val jobs = mutableListOf<kotlinx.coroutines.Job>()
        var hasSubscribedOnce = false

        jobs += msgChannel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = TABLE_CHAT_MESSAGES
            filter("channel_id", FilterOperator.EQ, channelId)
        }.onEach { action ->
            handlers.onInsert(action.record)
        }.launchIn(scope)

        jobs += msgChannel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = TABLE_CHAT_MESSAGES
            filter("channel_id", FilterOperator.EQ, channelId)
        }.onEach { action ->
            handlers.onUpdate(action.record)
        }.launchIn(scope)

        jobs += rxnChannel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = TABLE_CHAT_REACTIONS
        }.onEach { action ->
            val record = when (action) {
                is PostgresAction.Insert -> action.record
                is PostgresAction.Update -> action.record
                is PostgresAction.Delete -> action.oldRecord
                else -> null
            }
            val messageId = (record?.get("message_id") as? JsonPrimitive)?.contentOrNull
            if (!messageId.isNullOrBlank()) {
                handlers.onReactionChange(messageId)
            }
        }.launchIn(scope)

        jobs += msgChannel.status.onEach { status ->
            if (status == RealtimeChannel.Status.SUBSCRIBED) {
                hasSubscribedOnce = true
                handlers.onStatusChange(false)
            } else if (hasSubscribedOnce && status == RealtimeChannel.Status.UNSUBSCRIBED) {
                handlers.onStatusChange(true)
            }
        }.launchIn(scope)

        scope.launch {
            runCatching {
                realtime.connect()
                msgChannel.subscribe(blockUntilSubscribed = false)
                rxnChannel.subscribe(blockUntilSubscribed = false)
            }.onFailure {
                handlers.onStatusChange(true)
            }
        }

        return {
            jobs.forEach { it.cancel() }
            scope.launch {
                runCatching { realtime.removeChannel(msgChannel) }
                runCatching { realtime.removeChannel(rxnChannel) }
            }
        }
    }

    // --- Helpers ---

    private suspend inline fun <T> runIoCatching(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    private fun requireCurrentUserId(): String =
        currentUserId() ?: throw IllegalStateException("Authentication required")
}
