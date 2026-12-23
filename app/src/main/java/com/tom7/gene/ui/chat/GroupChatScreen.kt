package com.tom7.gene.ui.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tom7.gene.data.ChatMessage
import com.tom7.gene.data.ChatSession
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.LocalRelevanceSearch
import com.tom7.gene.data.MentionParser
import com.tom7.gene.data.Person
import com.tom7.gene.data.ROLE_ASSISTANT
import com.tom7.gene.data.ROLE_USER
import com.tom7.gene.data.RemoteInsightEngine
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.GeneBrainGlyph
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokChromeIconSize
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlinx.coroutines.launch

private val HeaderPillShape = RoundedCornerShape(100.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupChatScreen(
    session: ChatSession,
    db: GeneDatabase,
    context: Context,
    onBack: () -> Unit,
    onOpenDetails: () -> Unit = {},
    onOpenMemories: () -> Unit = {}
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = rememberGeneColors(dark)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    var members by remember(session.id) { mutableStateOf(db.sessionMembers(session.id)) }
    var messages by remember(session.id) { mutableStateOf(db.messages(session.id)) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var sending by remember { mutableStateOf(false) }
    var sessionTitle by remember(session.id) { mutableStateOf(session.title) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameText by remember(session.id) { mutableStateOf(session.title) }
    var replyingTo by remember(session.id) { mutableStateOf<ChatMessage?>(null) }
    val voice = rememberVoiceCaptureState()
    val requestMic = rememberMicPermissionLauncher { voice.begin() }

    val memberMap = remember(members) { members.associateBy { it.id } }
    val messageMap = remember(messages) { messages.associateBy { it.id } }
    val memberBlobs = remember(members) {
        members.associate { it.id to personBlob(it.avatar, it.name) }
    }
    val namesLabel = remember(members) {
        members.joinToString(", ") { it.name }.ifBlank { "group" }
    }
    val chipColor = colors.accent
    val chipBg = colors.accent.copy(alpha = 0.16f)
    val mentionQuery = remember(draft.text) { MentionParser.activeMentionQuery(draft.text) }
    val mentionSuggestions = remember(draft.text, members, mentionQuery) {
        if (mentionQuery == null) emptyList()
        else MentionParser.suggestions(mentionQuery, members)
    }
    val showEveryone = remember(mentionQuery) {
        mentionQuery != null && MentionParser.showEveryoneOption(mentionQuery)
    }
    val showMentionPicker = mentionQuery != null && (showEveryone || mentionSuggestions.isNotEmpty())

    fun refresh() {
        members = db.sessionMembers(session.id)
        messages = db.messages(session.id)
    }

    fun updateDraft(incoming: TextFieldValue) {
        draft = MentionField.reconcile(draft, incoming, members, chipColor, chipBg)
    }

    fun startVoice() {
        requestMic()
    }

    fun discardVoice() {
        voice.discard()
    }

    fun send() {
        val text = draft.text.trim()
        if (text.isBlank() || sending) return
        val replyTarget = replyingTo
        draft = TextFieldValue("")
        replyingTo = null
        db.addMessage(
            sessionId = session.id,
            role = ROLE_USER,
            body = text,
            replyToMessageId = replyTarget?.id
        )
        if (sessionTitle == "Group chat" || sessionTitle == "New conversation") {
            db.updateSessionTitle(session.id, text)
            sessionTitle = text.take(60)
        }
        refresh()

        val pinged = buildList {
            addAll(MentionParser.mentionedPeople(text, members))
            replyTarget?.speakerPersonId?.let { sid ->
                memberMap[sid]?.let { if (none { p -> p.id == it.id }) add(it) }
            }
        }
        if (pinged.isEmpty()) return

        sending = true
        scope.launch {
            val repliedIds = linkedSetOf<Long>()
            val queue = ArrayDeque(pinged)
            val userQuestion = buildString {
                if (replyTarget != null) {
                    val who = when {
                        replyTarget.role == ROLE_USER -> "User"
                        replyTarget.speakerPersonId != null ->
                            memberMap[replyTarget.speakerPersonId]?.name ?: "Member"
                        else -> "Assistant"
                    }
                    append("Replying to $who: \"${replyTarget.body.take(280)}\"\n")
                }
                append(text)
            }
            while (queue.isNotEmpty()) {
                val person = queue.removeFirst()
                if (!repliedIds.add(person.id)) continue

                val thread = db.messages(session.id)
                val memories = db.interactions(person.id)
                val relevant = LocalRelevanceSearch.relevant(memories, userQuestion, limit = 8)
                val conversation = thread.map { msg ->
                    val label = when {
                        msg.role == ROLE_USER -> "User"
                        msg.speakerPersonId != null -> memberMap[msg.speakerPersonId]?.name ?: "Member"
                        else -> "Assistant"
                    }
                    msg.copy(body = "$label: ${msg.body}")
                }
                val peers = members.map { it.name }
                val reply = RemoteInsightEngine.personaReply(
                    context = context,
                    person = person,
                    memories = relevant,
                    sessionMessages = conversation.takeLast(12),
                    earlierMessages = emptyList(),
                    question = userQuestion,
                    peerNames = peers
                )
                db.addMessage(
                    sessionId = session.id,
                    role = ROLE_ASSISTANT,
                    body = reply.text,
                    confidence = reply.confidence,
                    referenceIds = reply.referenceIds,
                    speakerPersonId = person.id
                )
                refresh()

                MentionParser.mentionedPeople(reply.text, members)
                    .filter { it.id !in repliedIds }
                    .forEach { queue.addLast(it) }
            }
            sending = false
        }
    }

    fun sendVoice() {
        scope.launch {
            val transcript = voice.finishTranscript()
            if (!transcript.isNullOrBlank()) {
                val merged = listOf(draft.text.trim(), transcript).filter { it.isNotBlank() }.joinToString(" ")
                updateDraft(TextFieldValue(merged, selection = TextRange(merged.length)))
                send()
            }
        }
    }

    fun replyTo(message: ChatMessage) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        replyingTo = message
        message.speakerPersonId?.let { sid ->
            memberMap[sid]?.let { person ->
                draft = MentionField.insertMention(draft, person, members, chipColor, chipBg)
            }
        }
    }

    LaunchedEffect(messages.size, sending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .chatEdgeFades(bg = colors.bg),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = statusTop + 58.dp,
                bottom = 110.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                val prev = messages.getOrNull(index - 1)
                val showStamp = prev == null || !sameMinuteBucket(prev.createdAt, message.createdAt)
                if (showStamp) {
                    Text(
                        text = formatChatTimestamp(message.createdAt),
                        color = colors.textTertiary,
                        fontSize = 13.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index == 0) 4.dp else 18.dp, bottom = 14.dp),
                        textAlign = TextAlign.Center
                    )
                }
                val quoted = message.replyToMessageId?.let { messageMap[it] }
                GroupBubble(
                    message = message,
                    speakerName = message.speakerPersonId?.let { memberMap[it]?.name },
                    speakerBlob = message.speakerPersonId?.let { memberBlobs[it] },
                    quotedMessage = quoted,
                    quotedSpeakerName = when {
                        quoted == null -> null
                        quoted.role == ROLE_USER -> "You"
                        quoted.speakerPersonId != null -> memberMap[quoted.speakerPersonId]?.name
                        else -> "Someone"
                    },
                    members = members,
                    colors = colors,
                    onLongPress = { replyTo(message) }
                )
            }
            if (sending) {
                item {
                    Text(
                        "…",
                        color = colors.textTertiary,
                        fontSize = 22.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Transparent chrome row — only the buttons themselves are opaque.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GrokBackButton(onClick = onBack, colors = colors)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(GrokChromeBtnSize)
                    .clip(HeaderPillShape)
                    .background(colors.control)
                    .border(1.dp, colors.controlBorder, HeaderPillShape)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onOpenDetails() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverlappingBlobs(blobs = members.take(3).map { personBlob(it.avatar, it.name) })
                Text(
                    namesLabel.lowercase(),
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            GrokCircleButton(
                onClick = onOpenMemories,
                colors = colors,
                size = GrokChromeBtnSize,
                contentDescription = "Memories"
            ) {
                GeneBrainGlyph(tint = colors.textPrimary)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            replyingTo?.let { target ->
                ReplyComposerBar(
                    colors = colors,
                    author = when {
                        target.role == ROLE_USER -> "You"
                        target.speakerPersonId != null ->
                            memberMap[target.speakerPersonId]?.name ?: "Member"
                        else -> "Message"
                    },
                    preview = target.body,
                    onDismiss = { replyingTo = null }
                )
            }
            if (showMentionPicker) {
                // Align with the text pill (skip + button + gap)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.width(GrokChromeBtnSize + 10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.controlBorder, RoundedCornerShape(18.dp))
                    ) {
                        val rows = buildList {
                            if (showEveryone) add(null as Person?)
                            mentionSuggestions.forEach { add(it) }
                        }
                        rows.forEachIndexed { index, person ->
                            if (person == null) {
                                MentionPickerRow(
                                    label = "everyone",
                                    onClick = {
                                        draft = MentionField.insertEveryone(
                                            draft, members, chipColor, chipBg
                                        )
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Groups,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            } else {
                                MentionPickerRow(
                                    label = person.name,
                                    onClick = {
                                        draft = MentionField.insertMention(
                                            draft, person, members, chipColor, chipBg
                                        )
                                    }
                                ) {
                                    BlobAvatar(
                                        config = personBlob(person.avatar, person.name),
                                        size = 28.dp,
                                        animated = false
                                    )
                                }
                            }
                            if (index < rows.lastIndex) {
                                HorizontalDivider(
                                    color = colors.divider,
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }
            }

            if (voice.recording || voice.busy) {
                VoiceRecordingBar(
                    elapsedMs = voice.elapsedMs,
                    amplitudes = voice.amplitudes.toList(),
                    colors = colors,
                    onStop = { discardVoice() },
                    onSend = { sendVoice() }
                )
            } else {
                ChatExpandableComposer(
                    value = draft,
                    onValueChange = { updateDraft(it) },
                    placeholder = "Message $namesLabel",
                    colors = colors,
                    enabled = true,
                    sending = sending,
                    listening = false,
                    onSend = { send() },
                    onVoice = { startVoice() },
                    leading = {
                        GrokCircleButton(
                            onClick = {},
                            colors = colors,
                            size = GrokChromeBtnSize,
                            contentDescription = "Add"
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(GrokChromeIconSize)
                            )
                        }
                    }
                )
            }
        }
    }

    if (renameOpen) {
        ModalBottomSheet(
            onDismissRequest = { renameOpen = false },
            containerColor = colors.surface
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Rename group",
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontFamily = GeneFontFamily
                )
                BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 17.sp, fontFamily = GeneFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.input)
                        .border(1.dp, colors.controlBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                )
                Text(
                    "Save",
                    color = if (renameText.isNotBlank()) colors.accent else colors.textTertiary,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier
                        .clickable(enabled = renameText.isNotBlank()) {
                            db.updateSessionTitle(session.id, renameText)
                            sessionTitle = renameText.take(60)
                            renameOpen = false
                        }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MentionPickerRow(
    label: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    val colors = rememberGeneColors(true)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            leading()
        }
        Text(
            label,
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontFamily = GeneFontFamily
        )
    }
}

@Composable
private fun OverlappingBlobs(blobs: List<BlobConfig>) {
    if (blobs.isEmpty()) return
    val size = 22.dp
    val overlap = 10.dp
    Box(modifier = Modifier.width(size + overlap * (blobs.size - 1).coerceAtLeast(0))) {
        blobs.forEachIndexed { i, blob ->
            Box(modifier = Modifier.offset(x = overlap * i)) {
                BlobAvatar(config = blob, size = size, animated = i == 0)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupBubble(
    message: ChatMessage,
    speakerName: String?,
    speakerBlob: BlobConfig?,
    quotedMessage: ChatMessage?,
    quotedSpeakerName: String?,
    members: List<Person>,
    colors: GeneColors,
    onLongPress: () -> Unit
) {
    val isUser = message.role == ROLE_USER
    val chipBg = colors.accent.copy(alpha = 0.14f)
    val annotated = remember(message.body, members, colors.accent) {
        MentionField.annotate(
            text = message.body,
            members = members,
            chipColor = colors.accent,
            chipBackground = chipBg
        )
    }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val lineCount = textLayout?.lineCount?.coerceAtLeast(1) ?: 1
    val bubbleShape = chatBubbleShape(lineCount)

    if (isUser) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(bubbleShape)
                    .background(colors.bubbleUser)
                    .combinedClickable(onClick = {}, onLongClick = onLongPress)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (quotedMessage != null) {
                        InlineReplyQuote(
                            colors = colors,
                            author = quotedSpeakerName ?: "Message",
                            preview = quotedMessage.body,
                            onUserSide = true
                        )
                    }
                    Text(
                        text = annotated,
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        lineHeight = 24.sp,
                        fontFamily = GeneFontFamily,
                        onTextLayout = { textLayout = it },
                        modifier = Modifier.drawMentionChips(
                            annotated = annotated,
                            layoutResult = textLayout,
                            background = chipBg
                        )
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (speakerBlob != null) {
                BlobAvatar(config = speakerBlob, size = 28.dp, animated = true)
            } else {
                Spacer(Modifier.size(28.dp))
            }
            Column(horizontalAlignment = Alignment.Start) {
                if (!speakerName.isNullOrBlank()) {
                    Text(
                        speakerName,
                        color = colors.textTertiary,
                        fontSize = 13.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .clip(bubbleShape)
                        .background(colors.bubbleAi)
                        .border(1.dp, colors.controlBorder, bubbleShape)
                        .combinedClickable(onClick = {}, onLongClick = onLongPress)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (quotedMessage != null) {
                            InlineReplyQuote(
                                colors = colors,
                                author = quotedSpeakerName ?: "Message",
                                preview = quotedMessage.body,
                                onUserSide = false
                            )
                        }
                        Text(
                            text = annotated,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            lineHeight = 24.sp,
                            fontFamily = GeneFontFamily,
                            onTextLayout = { textLayout = it },
                            modifier = Modifier.drawMentionChips(
                                annotated = annotated,
                                layoutResult = textLayout,
                                background = chipBg
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyComposerBar(
    colors: GeneColors,
    author: String,
    preview: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.controlBorder, RoundedCornerShape(16.dp))
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accent)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.Reply,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "Replying to $author",
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                preview.trim().replace('\n', ' '),
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontFamily = GeneFontFamily,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(
                    onClick = onDismiss,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Close, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun InlineReplyQuote(
    colors: GeneColors,
    author: String,
    preview: String,
    onUserSide: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (onUserSide) colors.bg.copy(alpha = 0.45f)
                else colors.elevated.copy(alpha = 0.55f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .width(3.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accent)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                author,
                color = colors.accent,
                fontSize = 12.sp,
                fontFamily = GeneFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                preview.trim().replace('\n', ' '),
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontFamily = GeneFontFamily,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
