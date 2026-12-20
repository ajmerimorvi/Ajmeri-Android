package com.example.feature.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage

// Typographic scale requested for Chat mobile UI: 16 sp headings / 13 sp content / 10 sp labels
val ChatHeadingSize = 16.sp
val ChatBodySize = 13.sp
val ChatLabelSize = 10.sp

/**
 * Distinct category accent colors for urgent notices.
 */
fun urgentNoticeAccentColor(category: UrgentNoticeCategory): Color = when (category) {
    UrgentNoticeCategory.MAYYAT -> Color(0xFF475569)          // Dignified slate
    UrgentNoticeCategory.ZIYARAT_CHEHLUM -> Color(0xFF0F766E) // Deep teal
    UrgentNoticeCategory.SAMAJ_MEETING -> Color(0xFF1D4ED8)   // Royal blue
    UrgentNoticeCategory.BLOOD_URGENT -> Color(0xFFDC2626)    // Urgent crimson
}

fun urgentNoticeIcon(category: UrgentNoticeCategory): ImageVector = when (category) {
    UrgentNoticeCategory.MAYYAT -> Icons.Outlined.Mosque
    UrgentNoticeCategory.ZIYARAT_CHEHLUM -> Icons.Outlined.NotificationsActive
    UrgentNoticeCategory.SAMAJ_MEETING -> Icons.Outlined.Groups
    UrgentNoticeCategory.BLOOD_URGENT -> Icons.Outlined.Bloodtype
}

@Composable
fun PinnedMessagesStrip(
    pinnedMessages: List<ChatMessageWithSender>,
    language: AppLanguage,
    onJumpToMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pinnedMessages.isEmpty()) return
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_pinned_strip"),
        color = colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = strings.chatPinnedStripTitle,
                tint = colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            pinnedMessages.forEach { msg ->
                val preview = when (msg.messageType) {
                    MSG_TYPE_IMAGE -> strings.chatImageMessageLabel
                    MSG_TYPE_VOICE -> strings.chatVoiceNoteLabel
                    MSG_TYPE_URGENT_NOTICE -> msg.noticePayload?.let { buildUrgentNoticeSummaryText(it, language) }
                        ?: msg.content.ifBlank { strings.chatUrgentNoticeLabel }
                    else -> msg.content
                }.take(48)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onJumpToMessage(msg.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Text(
                        text = preview,
                        fontSize = ChatLabelSize,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 200.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatMessageBubble(
    message: ChatMessageWithSender,
    isMine: Boolean,
    language: AppLanguage,
    playbackState: VoicePlaybackState,
    onLongPress: (ChatMessageWithSender) -> Unit,
    onImageClick: (String, String?) -> Unit,
    onToggleVoicePlay: (String, String) -> Unit,
    onReactionTap: (ChatMessageWithSender, String) -> Unit,
    onCallPhone: (String) -> Unit,
    onOpenMap: (String) -> Unit,
    onJumpToReply: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    if (message.messageType == MSG_TYPE_URGENT_NOTICE && !message.isDeleted && message.noticePayload != null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onLongPress(message) },
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            UrgentNoticeCard(
                message = message,
                payload = message.noticePayload,
                language = language,
                strings = strings,
                onCallPhone = onCallPhone,
                onOpenMap = onOpenMap,
            )
            if (message.reactionSummary.isNotEmpty()) {
                ReactionPillsRow(
                    reactions = message.reactionSummary,
                    onTap = { emoji -> onReactionTap(message, emoji) },
                )
            }
        }
        return
    }

    val bubbleColor = when {
        message.isDeleted -> colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        isMine -> colorScheme.primaryContainer
        else -> colorScheme.surfaceContainerLowest
    }
    val bubbleContentColor = when {
        message.isDeleted -> colorScheme.onSurfaceVariant
        isMine -> colorScheme.onPrimaryContainer
        else -> colorScheme.onSurface
    }
    val alignment = if (isMine) Alignment.End else Alignment.Start

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalAlignment = alignment,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 14.dp,
                        topEnd = 14.dp,
                        bottomStart = if (isMine) 14.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 14.dp,
                    ),
                )
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onLongPress(message) },
                )
                .testTag("chat_message_${message.id}"),
            color = bubbleColor,
            contentColor = bubbleContentColor,
            border = if (isMine && !message.isDeleted) null else BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Sender metadata row (name, person code, area, admin badge, pin icon)
                if (!isMine || message.isPinned || message.senderIsAdmin) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = message.senderDisplayName,
                            fontSize = ChatLabelSize,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        message.senderPersonCode?.takeIf { it.isNotBlank() }?.let { code ->
                            Text(
                                text = code,
                                fontSize = ChatLabelSize,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        message.senderArea?.takeIf { it.isNotBlank() }?.let { area ->
                            Text(
                                text = "• $area",
                                fontSize = ChatLabelSize,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (message.senderIsAdmin) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Text(
                                        text = strings.chatAdminBadge,
                                        fontSize = ChatLabelSize,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        if (message.isPinned) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = strings.chatPinnedStripTitle,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }

                // Reply preview block
                message.replyPreview?.let { reply ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onJumpToReply(reply.id) },
                        color = colorScheme.surface.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Reply,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Column {
                                Text(
                                    text = reply.senderDisplayName,
                                    fontSize = ChatLabelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when (reply.messageType) {
                                        MSG_TYPE_IMAGE -> strings.chatImageMessageLabel
                                        MSG_TYPE_VOICE -> strings.chatVoiceNoteLabel
                                        else -> reply.content
                                    },
                                    fontSize = ChatLabelSize,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Body content
                if (message.isDeleted) {
                    Text(
                        text = strings.chatDeletedPlaceholder,
                        fontSize = ChatBodySize,
                        fontStyle = FontStyle.Italic,
                        color = colorScheme.onSurfaceVariant,
                    )
                } else {
                    when (message.messageType) {
                        MSG_TYPE_IMAGE -> {
                            val url = message.mediaUrl
                            if (!url.isNullOrBlank()) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = strings.chatImageMessageLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onImageClick(url, message.senderDisplayName) }
                                        .testTag("chat_image_${message.id}"),
                                )
                            }
                            if (message.content.isNotBlank()) {
                                Text(
                                    text = message.content,
                                    fontSize = ChatBodySize,
                                    lineHeight = 18.sp,
                                )
                            }
                        }

                        MSG_TYPE_VOICE -> {
                            val url = message.mediaUrl.orEmpty()
                            val isActive = playbackState.activeMessageId == message.id
                            val isPlaying = isActive && playbackState.isPlaying
                            val isPreparing = isActive && playbackState.isPreparing
                            val progress = if (isActive) playbackState.progress else 0f
                            val totalSec = message.mediaDurationSec ?: if (isActive) playbackState.durationSec else 0
                            val displaySec = if (isActive && isPlaying) playbackState.currentPositionSec else totalSec

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconButton(
                                    onClick = { onToggleVoicePlay(message.id, url) },
                                    enabled = url.isNotBlank(),
                                    modifier = Modifier
                                        .background(colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                                        .testTag("chat_voice_play_${message.id}"),
                                ) {
                                    if (isPreparing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.primary,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = if (isPlaying) strings.chatVoicePauseCd else strings.chatVoicePlayCd,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape),
                                        color = colorScheme.primary,
                                        trackColor = colorScheme.outlineVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = strings.chatVoiceNoteLabel,
                                            fontSize = ChatLabelSize,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatDurationLabel(displaySec),
                                            fontSize = ChatLabelSize,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = message.content,
                                fontSize = ChatBodySize,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }

                // Footer row: edited label + timestamp
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (message.editedAt != null && !message.isDeleted) {
                        Text(
                            text = strings.chatEditedLabel,
                            fontSize = ChatLabelSize,
                            fontStyle = FontStyle.Italic,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = formatShortTime(message.createdAt),
                        fontSize = ChatLabelSize,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (message.reactionSummary.isNotEmpty() && !message.isDeleted) {
            ReactionPillsRow(
                reactions = message.reactionSummary,
                onTap = { emoji -> onReactionTap(message, emoji) },
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionPillsRow(
    reactions: List<ChatReactionSummary>,
    onTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        reactions.forEach { rxn ->
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .minimumInteractiveComponentSize()
                    .clickable { onTap(rxn.emoji) },
                shape = CircleShape,
                color = if (rxn.reactedByMe) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (rxn.reactedByMe) colorScheme.primary else colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = "${rxn.emoji} ${rxn.count}",
                    fontSize = ChatLabelSize,
                    fontWeight = if (rxn.reactedByMe) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (rxn.reactedByMe) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun UrgentNoticeCard(
    message: ChatMessageWithSender,
    payload: UrgentNoticePayload,
    language: AppLanguage,
    strings: AppStrings,
    onCallPhone: (String) -> Unit,
    onOpenMap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val category = payload.categoryEnum
    val accent = urgentNoticeAccentColor(category)
    val isResolved = message.noticeStatus.equals(NOTICE_STATUS_RESOLVED, ignoreCase = true)
    val isExpired = isUrgentNoticeExpired(message.noticeStatus, message.expiresAt)
    val isMutedCard = isResolved || isExpired
    val showPhone = shouldShowUrgentNoticePhone(payload, message.noticeStatus, message.expiresAt)
    val dialablePhone = if (showPhone) sanitizeDialablePhone(payload.contactPhone) else null
    val hasValidMap = isValidHttpsMapUrl(payload.mapUrl)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isMutedCard) 0.65f else 1f)
            .testTag("urgent_notice_card_${message.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, if (isMutedCard) colorScheme.outlineVariant else accent.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header stripe
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isMutedCard) colorScheme.surfaceContainerHigh else accent.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = urgentNoticeIcon(category),
                    contentDescription = null,
                    tint = if (isMutedCard) colorScheme.onSurfaceVariant else accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = category.label(strings),
                    fontSize = ChatHeadingSize,
                    fontWeight = FontWeight.Bold,
                    color = if (isMutedCard) colorScheme.onSurfaceVariant else accent,
                    modifier = Modifier.weight(1f),
                )
                if (message.editedAt != null) {
                    NoticeStatusChip(
                        label = strings.chatNoticeCorrectedBadge,
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                    )
                }
                if (isResolved) {
                    NoticeStatusChip(
                        label = strings.chatNoticeResolvedBadge,
                        containerColor = colorScheme.surfaceContainerHighest,
                        contentColor = colorScheme.onSurfaceVariant,
                    )
                } else if (isExpired) {
                    NoticeStatusChip(
                        label = strings.chatNoticeExpiredBadge,
                        containerColor = colorScheme.surfaceContainerHighest,
                        contentColor = colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                when (category) {
                    UrgentNoticeCategory.MAYYAT -> {
                        payload.deceasedName?.let { NoticeFieldRow(strings.chatNoticeDeceasedName.removeSuffix(" *"), it, bold = true) }
                        payload.age?.let { NoticeFieldRow(strings.chatNoticeAge, it.toString()) }
                        payload.fatherOrHusbandName?.let { NoticeFieldRow(strings.chatNoticeFatherHusbandName, it) }
                        payload.areaOrVillage?.let { NoticeFieldRow(strings.chatNoticeAreaVillage, it) }
                        val namazText = listOfNotNull(
                            payload.janazaNamazPreset?.let { preset ->
                                when (preset.lowercase()) {
                                    "zohar" -> strings.chatNoticeNamazZohar
                                    "asar" -> strings.chatNoticeNamazAsar
                                    "maghrib" -> strings.chatNoticeNamazMaghrib
                                    else -> strings.chatNoticeNamazCustom
                                }
                            },
                            payload.janazaTime,
                        ).joinToString(" • ").takeIf { it.isNotBlank() }
                        namazText?.let { NoticeFieldRow(strings.chatNoticeJanazaTime, it) }
                        payload.kabrastan?.let { NoticeFieldRow(strings.chatNoticeKabrastan, it) }
                        payload.homeAddress?.let { NoticeFieldRow(strings.chatNoticeHomeAddress, it) }
                    }

                    UrgentNoticeCategory.ZIYARAT_CHEHLUM -> {
                        val subtypeLabel = if (payload.eventSubtype.equals("chehlum", ignoreCase = true)) {
                            strings.chatNoticeSubtypeChehlum
                        } else {
                            strings.chatNoticeSubtypeZiyarat
                        }
                        NoticeFieldRow(strings.chatNoticeCatZiyarat, subtypeLabel, bold = true)
                        payload.marhumName?.let { NoticeFieldRow(strings.chatNoticeMarhumName.removeSuffix(" *"), it, bold = true) }
                        payload.eventDate?.let { NoticeFieldRow(strings.chatNoticeEventDate, it) }
                        payload.timeWindow?.let { NoticeFieldRow(strings.chatNoticeTimeWindow, it) }
                        payload.venue?.let { NoticeFieldRow(strings.chatNoticeVenue, it) }
                    }

                    UrgentNoticeCategory.SAMAJ_MEETING -> {
                        payload.meetingTitle?.let { NoticeFieldRow(strings.chatNoticeMeetingTitle.removeSuffix(" *"), it, bold = true) }
                        payload.targetAudience?.let { aud ->
                            val audLabel = when (aud.lowercase()) {
                                "karobari" -> strings.chatNoticeAudienceKarobari
                                "youth" -> strings.chatNoticeAudienceYouth
                                else -> strings.chatNoticeAudienceAll
                            }
                            NoticeFieldRow(strings.chatNoticeTargetAudience, audLabel)
                        }
                        val dt = listOfNotNull(payload.meetingDate, payload.meetingTime).joinToString(" • ").takeIf { it.isNotBlank() }
                        dt?.let { NoticeFieldRow(strings.chatNoticeMeetingDate, it) }
                        payload.agenda?.let { NoticeFieldRow(strings.chatNoticeAgenda, it) }
                    }

                    UrgentNoticeCategory.BLOOD_URGENT -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            payload.bloodGroup?.let { group ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent,
                                    contentColor = Color.White,
                                ) {
                                    Text(
                                        text = group,
                                        fontSize = ChatHeadingSize,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            payload.patientName?.let { name ->
                                Text(
                                    text = name,
                                    fontSize = ChatHeadingSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                        payload.unitsRequired?.let { NoticeFieldRow(strings.chatNoticeUnitsRequired, it.toString()) }
                        payload.hospitalName?.let { NoticeFieldRow(strings.chatNoticeHospitalName, it) }
                        payload.hospitalCity?.let { NoticeFieldRow(strings.chatNoticeHospitalCity, it) }
                    }
                }

                // Bilingual note follows app language (falls back to the other if one is blank)
                val note = if (language == AppLanguage.GUJARATI) {
                    payload.noteGu?.takeIf { it.isNotBlank() } ?: payload.noteEn
                } else {
                    payload.noteEn?.takeIf { it.isNotBlank() } ?: payload.noteGu
                }
                if (!note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = note,
                        fontSize = ChatBodySize,
                        color = colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                    )
                }

                // Contact phone & Map actions (STRICT consent + active status gate)
                if (dialablePhone != null || hasValidMap) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (dialablePhone != null) {
                            OutlinedButton(
                                onClick = { onCallPhone(dialablePhone) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = accent,
                                ),
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("urgent_notice_call_${message.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = strings.chatNoticeCallAction,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = payload.contactLabel?.takeIf { it.isNotBlank() }
                                        ?: payload.contactPhone.orEmpty(),
                                    fontSize = ChatBodySize,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (hasValidMap) {
                            OutlinedButton(
                                onClick = { onOpenMap(payload.mapUrl.orEmpty()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("urgent_notice_map_${message.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = strings.chatNoticeOpenMapAction,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.chatNoticeOpenMapAction,
                                    fontSize = ChatBodySize,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Meta footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message.senderDisplayName,
                        fontSize = ChatLabelSize,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatShortDateTime(message.createdAt),
                        fontSize = ChatLabelSize,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeFieldRow(
    label: String,
    value: String,
    bold: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "$label:",
            fontSize = ChatBodySize,
            color = colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = value,
            fontSize = ChatBodySize,
            color = colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NoticeStatusChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            fontSize = ChatLabelSize,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
