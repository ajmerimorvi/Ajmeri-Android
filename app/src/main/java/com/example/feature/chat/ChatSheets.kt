package com.example.feature.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMessageActionsSheet(
    message: ChatMessageWithSender,
    myUserId: String?,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDeleteOwn: () -> Unit,
    onReport: () -> Unit,
    onAdminTogglePin: () -> Unit,
    onAdminDelete: () -> Unit,
    onAdminMute: (hours: Int) -> Unit,
    onAdminEditNotice: () -> Unit,
    onAdminResolveNotice: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isMine = !myUserId.isNullOrBlank() && message.senderAuthId == myUserId
    val canEdit = canEditOwnMessage(message, myUserId)
    val isUrgentNotice = message.messageType == MSG_TYPE_URGENT_NOTICE && !message.isDeleted

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("chat_message_actions_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = strings.chatMessageActionsTitle,
                fontSize = ChatHeadingSize,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )

            // Quick emoji reaction picker
            if (!message.isDeleted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CHAT_REACTION_EMOJIS.forEach { emoji ->
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onReact(emoji)
                                    onDismiss()
                                }
                                .testTag("chat_react_$emoji"),
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = emoji, fontSize = ChatHeadingSize)
                            }
                        }
                    }
                }
                HorizontalDivider()
            }

            if (!message.isDeleted) {
                ListItem(
                    headlineContent = { Text(strings.chatReplyAction, fontSize = ChatBodySize) },
                    leadingContent = { Icon(Icons.Outlined.Reply, contentDescription = null) },
                    modifier = Modifier.clickable { onReply(); onDismiss() },
                )
                if (message.content.isNotBlank()) {
                    ListItem(
                        headlineContent = { Text(strings.chatCopyTextAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        modifier = Modifier.clickable { onCopy(); onDismiss() },
                    )
                }
                if (canEdit) {
                    ListItem(
                        headlineContent = { Text(strings.chatEditAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.clickable { onEdit(); onDismiss() },
                    )
                }
                if (isMine && !isAdmin) {
                    ListItem(
                        headlineContent = {
                            Text(strings.chatDeleteAction, fontSize = ChatBodySize, color = colorScheme.error)
                        },
                        leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = colorScheme.error) },
                        modifier = Modifier.clickable { onDeleteOwn(); onDismiss() },
                    )
                }
                if (!isMine) {
                    ListItem(
                        headlineContent = { Text(strings.chatReportAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                        modifier = Modifier.clickable { onReport(); onDismiss() },
                    )
                }
            }

            if (isAdmin && !message.isDeleted) {
                HorizontalDivider()
                if (isUrgentNotice) {
                    ListItem(
                        headlineContent = { Text(strings.chatNoticeEditAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.clickable { onAdminEditNotice(); onDismiss() },
                    )
                    if (message.noticeStatus != NOTICE_STATUS_RESOLVED) {
                        ListItem(
                            headlineContent = { Text(strings.chatNoticeResolveAction, fontSize = ChatBodySize) },
                            leadingContent = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                            modifier = Modifier.clickable { onAdminResolveNotice(); onDismiss() },
                        )
                    }
                }
                ListItem(
                    headlineContent = {
                        Text(if (message.isPinned) strings.chatUnpinAction else strings.chatPinAction, fontSize = ChatBodySize)
                    },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable { onAdminTogglePin(); onDismiss() },
                )
                ListItem(
                    headlineContent = {
                        Text(strings.chatDeleteEveryoneAction, fontSize = ChatBodySize, color = colorScheme.error)
                    },
                    leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = colorScheme.error) },
                    modifier = Modifier.clickable { onAdminDelete(); onDismiss() },
                )
                if (!isMine) {
                    ListItem(
                        headlineContent = { Text(strings.chatMute24hAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.VolumeOff, contentDescription = null) },
                        modifier = Modifier.clickable { onAdminMute(24); onDismiss() },
                    )
                    ListItem(
                        headlineContent = { Text(strings.chatMute7dAction, fontSize = ChatBodySize) },
                        leadingContent = { Icon(Icons.Outlined.VolumeOff, contentDescription = null) },
                        modifier = Modifier.clickable { onAdminMute(24 * 7); onDismiss() },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UrgentNoticeFormSheet(
    editingMessage: ChatMessageWithSender? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (UrgentNoticePayload, expiresAtIso: String?) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initial = editingMessage?.noticePayload

    var category by remember(initial) {
        mutableStateOf(initial?.categoryEnum ?: UrgentNoticeCategory.MAYYAT)
    }
    // Contact phone is NEVER auto-filled from directory; consent defaults to false for new notices
    var showContactPhone by remember(initial) { mutableStateOf(initial?.showContactPhone ?: false) }
    var contactPhone by remember(initial) { mutableStateOf(initial?.contactPhone.orEmpty()) }
    var contactLabel by remember(initial) { mutableStateOf(initial?.contactLabel.orEmpty()) }
    var mapUrl by remember(initial) { mutableStateOf(initial?.mapUrl.orEmpty()) }
    var noteGu by remember(initial) { mutableStateOf(initial?.noteGu.orEmpty()) }
    var noteEn by remember(initial) { mutableStateOf(initial?.noteEn.orEmpty()) }

    // mayyat
    var deceasedName by remember(initial) { mutableStateOf(initial?.deceasedName.orEmpty()) }
    var ageText by remember(initial) { mutableStateOf(initial?.age?.toString().orEmpty()) }
    var fatherOrHusband by remember(initial) { mutableStateOf(initial?.fatherOrHusbandName.orEmpty()) }
    var areaVillage by remember(initial) { mutableStateOf(initial?.areaOrVillage.orEmpty()) }
    var janazaTime by remember(initial) { mutableStateOf(initial?.janazaTime.orEmpty()) }
    var namazPreset by remember(initial) { mutableStateOf(initial?.janazaNamazPreset ?: "zohar") }
    var kabrastan by remember(initial) { mutableStateOf(initial?.kabrastan.orEmpty()) }
    var homeAddress by remember(initial) { mutableStateOf(initial?.homeAddress.orEmpty()) }

    // ziyarat_chehlum
    var marhumName by remember(initial) { mutableStateOf(initial?.marhumName.orEmpty()) }
    var eventSubtype by remember(initial) { mutableStateOf(initial?.eventSubtype ?: "ziyarat") }
    var eventDate by remember(initial) { mutableStateOf(initial?.eventDate.orEmpty()) }
    var timeWindow by remember(initial) { mutableStateOf(initial?.timeWindow.orEmpty()) }
    var venue by remember(initial) { mutableStateOf(initial?.venue.orEmpty()) }

    // samaj_meeting
    var meetingTitle by remember(initial) { mutableStateOf(initial?.meetingTitle.orEmpty()) }
    var agenda by remember(initial) { mutableStateOf(initial?.agenda.orEmpty()) }
    var targetAudience by remember(initial) { mutableStateOf(initial?.targetAudience ?: "all_members") }
    var meetingDate by remember(initial) { mutableStateOf(initial?.meetingDate.orEmpty()) }
    var meetingTime by remember(initial) { mutableStateOf(initial?.meetingTime.orEmpty()) }

    // blood_urgent
    var patientName by remember(initial) { mutableStateOf(initial?.patientName.orEmpty()) }
    var bloodGroup by remember(initial) { mutableStateOf(initial?.bloodGroup ?: "O+") }
    var hospitalName by remember(initial) { mutableStateOf(initial?.hospitalName.orEmpty()) }
    var hospitalCity by remember(initial) { mutableStateOf(initial?.hospitalCity.orEmpty()) }
    var unitsText by remember(initial) { mutableStateOf(initial?.unitsRequired?.toString().orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    val accent = urgentNoticeAccentColor(category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("urgent_notice_form_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (editingMessage != null) strings.chatNoticeEditTitle else strings.chatNoticeCreateTitle,
                fontSize = ChatHeadingSize,
                fontWeight = FontWeight.Bold,
                color = accent,
            )

            // 4 category chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UrgentNoticeCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            if (editingMessage == null) {
                                category = cat
                                validationError = null
                            }
                        },
                        enabled = editingMessage == null || category == cat,
                        label = { Text(cat.label(strings), fontSize = ChatBodySize) },
                        modifier = Modifier.testTag("urgent_notice_cat_${cat.dbValue}"),
                    )
                }
            }

            when (category) {
                UrgentNoticeCategory.MAYYAT -> {
                    OutlinedTextField(value = deceasedName, onValueChange = { deceasedName = it }, label = { Text(strings.chatNoticeDeceasedName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) }, label = { Text(strings.chatNoticeAge) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.35f), singleLine = true)
                        OutlinedTextField(value = fatherOrHusband, onValueChange = { fatherOrHusband = it }, label = { Text(strings.chatNoticeFatherHusbandName) }, modifier = Modifier.weight(0.65f), singleLine = true)
                    }
                    OutlinedTextField(value = areaVillage, onValueChange = { areaVillage = it }, label = { Text(strings.chatNoticeAreaVillage) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text(strings.chatNoticeNamazPreset, fontSize = ChatLabelSize, color = colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("zohar" to strings.chatNoticeNamazZohar, "asar" to strings.chatNoticeNamazAsar, "maghrib" to strings.chatNoticeNamazMaghrib, "custom" to strings.chatNoticeNamazCustom).forEach { (key, label) ->
                            FilterChip(selected = namazPreset == key, onClick = { namazPreset = key }, label = { Text(label, fontSize = ChatBodySize) })
                        }
                    }
                    OutlinedTextField(value = janazaTime, onValueChange = { janazaTime = it }, label = { Text(strings.chatNoticeJanazaTime) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = kabrastan, onValueChange = { kabrastan = it }, label = { Text(strings.chatNoticeKabrastan) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = homeAddress, onValueChange = { homeAddress = it }, label = { Text(strings.chatNoticeHomeAddress) }, modifier = Modifier.fillMaxWidth(), singleLine = false, maxLines = 2)
                }

                UrgentNoticeCategory.ZIYARAT_CHEHLUM -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = eventSubtype == "ziyarat", onClick = { eventSubtype = "ziyarat" }, label = { Text(strings.chatNoticeSubtypeZiyarat) })
                        FilterChip(selected = eventSubtype == "chehlum", onClick = { eventSubtype = "chehlum" }, label = { Text(strings.chatNoticeSubtypeChehlum) })
                    }
                    OutlinedTextField(value = marhumName, onValueChange = { marhumName = it }, label = { Text(strings.chatNoticeMarhumName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text(strings.chatNoticeEventDate) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = timeWindow, onValueChange = { timeWindow = it }, label = { Text(strings.chatNoticeTimeWindow) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text(strings.chatNoticeVenue) }, modifier = Modifier.fillMaxWidth(), singleLine = false, maxLines = 2)
                }

                UrgentNoticeCategory.SAMAJ_MEETING -> {
                    OutlinedTextField(value = meetingTitle, onValueChange = { meetingTitle = it }, label = { Text(strings.chatNoticeMeetingTitle) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text(strings.chatNoticeTargetAudience, fontSize = ChatLabelSize, color = colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all_members" to strings.chatNoticeAudienceAll, "karobari" to strings.chatNoticeAudienceKarobari, "youth" to strings.chatNoticeAudienceYouth).forEach { (key, label) ->
                            FilterChip(selected = targetAudience == key, onClick = { targetAudience = key }, label = { Text(label, fontSize = ChatBodySize) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = meetingDate, onValueChange = { meetingDate = it }, label = { Text(strings.chatNoticeMeetingDate) }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = meetingTime, onValueChange = { meetingTime = it }, label = { Text(strings.chatNoticeMeetingTime) }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = agenda, onValueChange = { agenda = it }, label = { Text(strings.chatNoticeAgenda) }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                }

                UrgentNoticeCategory.BLOOD_URGENT -> {
                    OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text(strings.chatNoticePatientName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text(strings.chatNoticeBloodGroup, fontSize = ChatLabelSize, color = colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BLOOD_GROUP_OPTIONS.forEach { bg ->
                            FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg, fontSize = ChatBodySize) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hospitalName, onValueChange = { hospitalName = it }, label = { Text(strings.chatNoticeHospitalName) }, modifier = Modifier.weight(0.65f), singleLine = true)
                        OutlinedTextField(value = unitsText, onValueChange = { unitsText = it.filter(Char::isDigit).take(2) }, label = { Text(strings.chatNoticeUnitsRequired) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.35f), singleLine = true)
                    }
                    OutlinedTextField(value = hospitalCity, onValueChange = { hospitalCity = it }, label = { Text(strings.chatNoticeHospitalCity) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }

            HorizontalDivider()

            // Bilingual notes & map link
            OutlinedTextField(value = noteGu, onValueChange = { noteGu = it }, label = { Text(strings.chatNoticeNoteGu) }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            OutlinedTextField(value = noteEn, onValueChange = { noteEn = it }, label = { Text(strings.chatNoticeNoteEn) }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            OutlinedTextField(value = mapUrl, onValueChange = { mapUrl = it }, label = { Text(strings.chatNoticeMapUrl) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth(), singleLine = true)

            // Contact consent block (NEVER auto-filled)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showContactPhone = !showContactPhone },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = showContactPhone,
                            onCheckedChange = { showContactPhone = it },
                            modifier = Modifier.testTag("urgent_notice_consent_checkbox"),
                        )
                        Text(
                            text = strings.chatNoticeShowPhoneConsent,
                            fontSize = ChatBodySize,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = strings.chatNoticeConsentHelper,
                        fontSize = ChatLabelSize,
                        color = colorScheme.onSurfaceVariant,
                    )
                    if (showContactPhone) {
                        OutlinedTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = { Text(strings.chatNoticeContactPhone) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = contactLabel,
                            onValueChange = { contactLabel = it },
                            label = { Text(strings.chatNoticeContactLabel) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                }
            }

            validationError?.let {
                Text(text = it, color = colorScheme.error, fontSize = ChatBodySize)
            }

            Button(
                onClick = {
                    val missingRequired = when (category) {
                        UrgentNoticeCategory.MAYYAT -> deceasedName.isBlank()
                        UrgentNoticeCategory.ZIYARAT_CHEHLUM -> marhumName.isBlank()
                        UrgentNoticeCategory.SAMAJ_MEETING -> meetingTitle.isBlank()
                        UrgentNoticeCategory.BLOOD_URGENT -> patientName.isBlank() || bloodGroup.isBlank()
                    }
                    if (missingRequired) {
                        validationError = strings.chatErrNoticeRequiredFields
                        return@Button
                    }
                    validationError = null
                    val payload = UrgentNoticePayload(
                        category = category.dbValue,
                        showContactPhone = showContactPhone,
                        contactPhone = if (showContactPhone) contactPhone.trim().ifBlank { null } else null,
                        contactLabel = if (showContactPhone) contactLabel.trim().ifBlank { null } else null,
                        mapUrl = mapUrl.trim().ifBlank { null },
                        noteGu = noteGu.trim().ifBlank { null },
                        noteEn = noteEn.trim().ifBlank { null },
                        deceasedName = deceasedName.trim().ifBlank { null },
                        age = ageText.toIntOrNull(),
                        fatherOrHusbandName = fatherOrHusband.trim().ifBlank { null },
                        areaOrVillage = areaVillage.trim().ifBlank { null },
                        janazaTime = janazaTime.trim().ifBlank { null },
                        janazaNamazPreset = namazPreset,
                        kabrastan = kabrastan.trim().ifBlank { null },
                        homeAddress = homeAddress.trim().ifBlank { null },
                        marhumName = marhumName.trim().ifBlank { null },
                        eventSubtype = eventSubtype,
                        eventDate = eventDate.trim().ifBlank { null },
                        timeWindow = timeWindow.trim().ifBlank { null },
                        venue = venue.trim().ifBlank { null },
                        meetingTitle = meetingTitle.trim().ifBlank { null },
                        agenda = agenda.trim().ifBlank { null },
                        targetAudience = targetAudience,
                        meetingDate = meetingDate.trim().ifBlank { null },
                        meetingTime = meetingTime.trim().ifBlank { null },
                        patientName = patientName.trim().ifBlank { null },
                        bloodGroup = bloodGroup,
                        hospitalName = hospitalName.trim().ifBlank { null },
                        hospitalCity = hospitalCity.trim().ifBlank { null },
                        unitsRequired = unitsText.toIntOrNull(),
                    )
                    onSubmit(payload, editingMessage?.expiresAt)
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("urgent_notice_submit_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text(
                        text = if (editingMessage != null) strings.chatSaveAction else strings.chatNoticePublishAction,
                        fontSize = ChatBodySize,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatModerationSheet(
    activeChannel: ChatChannel?,
    pendingReports: List<ChatReport>,
    activeMutes: List<ChatUserMute>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onResolveReport: (ChatReport, status: String, deleteMessage: Boolean) -> Unit,
    onUnmuteUser: (String) -> Unit,
    onSetSlowMode: (Int) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("chat_moderation_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 560.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = strings.chatModerationTitle,
                fontSize = ChatHeadingSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("${strings.chatModerationTabReports} (${pendingReports.size})", fontSize = ChatBodySize) },
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("${strings.chatModerationTabMutes} (${activeMutes.size})", fontSize = ChatBodySize) },
                )
                Tab(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    text = { Text(strings.chatModerationTabSlowMode, fontSize = ChatBodySize) },
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else {
                when (tabIndex) {
                    0 -> if (pendingReports.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text(strings.chatModerationNoReports, fontSize = ChatBodySize, color = colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(pendingReports, key = { it.id }) { report ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${strings.chatModerationReportReasonPrefix} ${report.reason.ifBlank { "—" }}",
                                            fontSize = ChatBodySize,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = formatShortDateTime(report.createdAt),
                                            fontSize = ChatLabelSize,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onResolveReport(report, REPORT_STATUS_DISMISSED, false) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text(strings.chatModerationDismissAction, fontSize = ChatBodySize) }
                                            OutlinedButton(
                                                onClick = { onResolveReport(report, REPORT_STATUS_REVIEWED, false) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text(strings.chatModerationReviewedAction, fontSize = ChatBodySize) }
                                            Button(
                                                onClick = { onResolveReport(report, REPORT_STATUS_REVIEWED, true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error, contentColor = colorScheme.onError),
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) { Text(strings.chatModerationDeleteMsgAction, fontSize = ChatBodySize) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> if (activeMutes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text(strings.chatModerationNoMutes, fontSize = ChatBodySize, color = colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(activeMutes, key = { it.userId }) { mute ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(mute.userId.take(12), fontSize = ChatBodySize, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = String.format(strings.chatModerationMutedUntilFormat, formatShortDateTime(mute.mutedUntil)),
                                                fontSize = ChatLabelSize,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                            if (mute.reason.isNotBlank()) {
                                                Text(mute.reason, fontSize = ChatLabelSize, color = colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        TextButton(onClick = { onUnmuteUser(mute.userId) }) {
                                            Text(strings.chatUnmuteAction, fontSize = ChatBodySize)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${strings.chatSlowModeLabel} — ${activeChannel?.id.orEmpty()}",
                            fontSize = ChatBodySize,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val currentSlow = activeChannel?.slowModeSeconds ?: 0
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CHAT_SLOW_MODE_OPTIONS.forEach { sec ->
                                FilterChip(
                                    selected = currentSlow == sec,
                                    onClick = { onSetSlowMode(sec) },
                                    label = {
                                        Text(
                                            text = if (sec == 0) strings.chatSlowModeOff else String.format(strings.chatSlowModeSecondsFormat, sec),
                                            fontSize = ChatBodySize,
                                        )
                                    },
                                    modifier = Modifier.testTag("chat_slow_mode_$sec"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chatReportDialogTitle, fontSize = ChatHeadingSize) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(strings.chatReportReasonHint, fontSize = ChatBodySize) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason.trim()); onDismiss() },
                modifier = Modifier.testTag("chat_report_submit_button"),
            ) { Text(strings.chatReportSubmitAction, fontSize = ChatBodySize) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.chatCancelAction, fontSize = ChatBodySize) }
        },
    )
}

@Composable
fun ChatMuteUserDialog(
    hours: Int,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chatMuteConfirmTitle, fontSize = ChatHeadingSize) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (hours >= 168) strings.chatMute7dAction else strings.chatMute24hAction,
                    fontSize = ChatBodySize,
                    fontWeight = FontWeight.Medium,
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.chatMuteReasonHint, fontSize = ChatBodySize) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()); onDismiss() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(strings.chatMuteConfirmTitle, fontSize = ChatBodySize) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.chatCancelAction, fontSize = ChatBodySize) }
        },
    )
}

@Composable
fun ChatDeleteConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chatDeleteConfirmTitle, fontSize = ChatHeadingSize) },
        text = { Text(strings.chatDeleteConfirmMessage, fontSize = ChatBodySize) },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(strings.chatDeleteAction, fontSize = ChatBodySize) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.chatCancelAction, fontSize = ChatBodySize) }
        },
    )
}

@Composable
fun ChatMicRationaleDialog(
    onDismiss: () -> Unit,
    onAllow: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chatMicRationaleTitle, fontSize = ChatHeadingSize) },
        text = { Text(strings.chatMicRationaleMessage, fontSize = ChatBodySize) },
        confirmButton = {
            Button(onClick = { onDismiss(); onAllow() }) {
                Text(strings.pushPermissionAllowButton, fontSize = ChatBodySize)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.chatCancelAction, fontSize = ChatBodySize)
            }
        },
    )
}
