package com.tom7.gene.ui.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tom7.gene.data.ChatMessage
import com.tom7.gene.data.ChatSession
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Interaction
import com.tom7.gene.data.LocalRelevanceSearch
import com.tom7.gene.data.Person
import com.tom7.gene.data.ROLE_ASSISTANT
import com.tom7.gene.data.ROLE_USER
import com.tom7.gene.data.RemoteInsightEngine
import com.tom7.gene.ui.common.GeneBrainGlyph
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChatTab
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokChromeIconSize
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.navigation.CHAT_ASK
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val BubbleShape = ChatBubbleMultiLineShape // fallback; prefer chatBubbleShape(lines)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    person: Person,
    session: ChatSession?,
    mode: String,
    db: GeneDatabase,
    context: Context,
    onBack: () -> Unit,
    onSwitchSession: (Long?) -> Unit = {},
    onOpenMemory: (Long) -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = rememberGeneColors(dark)
    val blob = remember(person.avatar, person.name) { personBlob(person.avatar, person.name) }

    var temporary by remember(session?.id) { mutableStateOf(false) }
    var savedSessionId by remember(session?.id) { mutableStateOf(session?.id) }
    var sessionTitle by remember(session?.id) { mutableStateOf(session?.title ?: "New chat") }
    var messages by remember(session?.id) { mutableStateOf(session?.let { db.messages(it.id) } ?: emptyList()) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var sending by remember { mutableStateOf(false) }
    var expandedMessageId by remember { mutableStateOf<Long?>(null) }
    var favorite by remember(session?.id) { mutableStateOf(session?.favorite == true) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameText by remember(session?.id) { mutableStateOf(session?.title ?: "New chat") }
    var autoResponded by remember(session?.id) { mutableStateOf(false) }
    var sessionTick by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val voice = rememberVoiceCaptureState()
    val requestMic = rememberMicPermissionLauncher { voice.begin() }
    val memories = remember(person.id) { db.interactions(person.id) }
    val memoryMap = remember(memories) { memories.associateBy { it.id } }
    val sessions = remember(person.id, sessionTick, savedSessionId) {
        db.sessions(person.id).filter { !it.isGroup }
    }
    val listState = rememberLazyListState()

    fun startVoice() {
        requestMic()
    }

    fun discardVoice() {
        voice.discard()
    }

    fun requestReply(question: String, id: Long?, wasTemporary: Boolean) {
        sending = true
        scope.launch {
            val relevant = LocalRelevanceSearch.relevant(memories, question, limit = 8)
            val currentMessages = messages.filter { it.role == ROLE_USER || it.role == ROLE_ASSISTANT }.dropLast(1).takeLast(10)
            val earlierMessages = if (savedSessionId == null) {
                db.recentMessagesFromOtherSessions(person.id, -1L, limit = 8)
            } else {
                db.recentMessagesFromOtherSessions(person.id, savedSessionId!!, limit = 8)
            }
            val reply = if (mode == CHAT_ASK) {
                RemoteInsightEngine.askAbout(context, person, relevant, currentMessages, earlierMessages, question)
            } else {
                RemoteInsightEngine.personaReply(context, person, relevant, currentMessages, earlierMessages, question)
            }
            if (id != null && !wasTemporary) {
                db.addMessage(id, ROLE_ASSISTANT, reply.text, reply.confidence, reply.referenceIds)
            }
            messages = messages + ChatMessage(
                -(messages.size + 1).toLong(), id ?: -1L, ROLE_ASSISTANT, reply.text,
                System.currentTimeMillis(), reply.confidence, reply.referenceIds
            )
            sending = false
        }
    }

    fun send() {
        val question = draft.text.trim()
        if (question.isBlank() || sending) return
        draft = TextFieldValue("")
        val wasTemporary = temporary
        val id = if (wasTemporary) null else savedSessionId ?: db.addSession(person.id, mode = mode)
        if (id != null) {
            savedSessionId = id
            db.addMessage(id, ROLE_USER, question)
            if (sessionTitle == "New chat" || sessionTitle == "New conversation") {
                db.updateSessionTitle(id, question)
                sessionTitle = question.take(60)
            }
            sessionTick++
        }
        messages = messages + ChatMessage(
            -(messages.size + 1).toLong(), id ?: -1L, ROLE_USER, question,
            System.currentTimeMillis(), null, emptyList()
        )
        requestReply(question, id, wasTemporary)
    }

    fun sendVoice() {
        scope.launch {
            val transcript = voice.finishTranscript()
            if (!transcript.isNullOrBlank()) {
                val merged = listOf(draft.text.trim(), transcript).filter { it.isNotBlank() }.joinToString(" ")
                draft = TextFieldValue(merged, selection = TextRange(merged.length))
                send()
            }
        }
    }

    LaunchedEffect(session?.id, messages.size) {
        if (!autoResponded && !temporary && session != null && messages.size == 1 && messages.first().role == ROLE_USER) {
            autoResponded = true
            requestReply(messages.first().body, session.id, false)
        }
    }

    LaunchedEffect(messages.size, sending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // Edge-to-edge list: messages scroll under chrome + status bar.
        // Content padding keeps the first/last items readable when scrolled to ends.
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
            if (messages.isEmpty() && !sending) {
                item {
                    Spacer(Modifier.height(40.dp))
                }
            }

            items(messages.size) { index ->
                val message = messages[index]
                val prev = messages.getOrNull(index - 1)
                val next = messages.getOrNull(index + 1)
                val showStamp = prev == null || !sameMinuteBucket(prev.createdAt, message.createdAt)
                val sameSenderAsPrev = prev != null && prev.role == message.role && !showStamp
                val sameSenderAsNext = next != null && next.role == message.role &&
                    sameMinuteBucket(message.createdAt, next.createdAt)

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

                ChatBubble(
                    message = message,
                    memoryMap = memoryMap,
                    expanded = expandedMessageId == message.id,
                    colors = colors,
                    tightTop = sameSenderAsPrev,
                    tightBottom = sameSenderAsNext,
                    onToggleReferences = {
                        expandedMessageId = if (expandedMessageId == message.id) null else message.id
                    }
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
        // Fades are drawn on the list (chatEdgeFades), under this row, into the status bar.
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
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GrokChatTab(
                    label = person.name.lowercase(),
                    selected = true,
                    colors = colors,
                    blob = blob,
                    onClick = onOpenProfile
                )
                sessions.filter { it.id != savedSessionId }.take(6).forEach { s ->
                    GrokChatTab(
                        label = s.title.ifBlank { "chat" }.take(16).lowercase(),
                        selected = false,
                        colors = colors,
                        blob = null,
                        onClick = { onSwitchSession(s.id) }
                    )
                }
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

        // Bottom composer — + | expandable pill
        run {
            val showScrollDown = listState.canScrollForward
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (showScrollDown) {
                    Box(Modifier.fillMaxWidth()) {
                        GrokCircleButton(
                            onClick = {
                                scope.launch {
                                    listState.animateScrollToItem(messages.size.coerceAtLeast(0))
                                }
                            },
                            colors = colors,
                            size = GrokChromeBtnSize,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        ) {
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(GrokChromeIconSize)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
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
                        onValueChange = { draft = it },
                        placeholder = "Ask ${person.name.lowercase()}",
                        colors = colors,
                        enabled = true,
                        sending = sending,
                        listening = false,
                        onSend = { send() },
                        onVoice = { startVoice() },
                        leading = {
                            GrokCircleButton(
                                onClick = { onSwitchSession(null) },
                                colors = colors,
                                size = GrokChromeBtnSize,
                                contentDescription = "New chat"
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
                Text("Rename", color = colors.textPrimary, fontSize = 18.sp, fontFamily = GeneFontFamily)
                BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 17.sp, fontFamily = GeneFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(GeneRadius.md))
                        .background(colors.input)
                        .padding(16.dp)
                )
                Text(
                    "Save",
                    color = colors.accent,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier
                        .clickable {
                            if (renameText.isNotBlank() && savedSessionId != null) {
                                db.updateSessionTitle(savedSessionId!!, renameText)
                                sessionTitle = renameText.take(60)
                                renameOpen = false
                                sessionTick++
                            }
                        }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    memoryMap: Map<Long, Interaction>,
    expanded: Boolean,
    onToggleReferences: () -> Unit,
    colors: GeneColors = rememberGeneColors(MaterialTheme.colorScheme.background.luminance() < 0.5f),
    tightTop: Boolean = false,
    tightBottom: Boolean = false
) {
    val isUser = message.role == ROLE_USER
    var lineCount by remember(message.id, message.body) { mutableStateOf(1) }
    val bubbleShape = chatBubbleShape(lineCount)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (tightTop) 4.dp else 10.dp,
                bottom = if (tightBottom) 0.dp else 2.dp
            ),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(bubbleShape)
                .background(if (isUser) colors.bubbleUser else colors.bubbleAi)
                .then(
                    if (!isUser) Modifier.border(1.dp, colors.controlBorder, bubbleShape)
                    else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                message.body,
                color = colors.textPrimary,
                fontSize = 17.sp,
                lineHeight = 24.sp,
                fontFamily = GeneFontFamily,
                onTextLayout = { lineCount = it.lineCount.coerceAtLeast(1) }
            )
        }
        if (!isUser && message.confidence != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                "${message.confidence}%",
                color = colors.textTertiary,
                fontSize = 12.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier
                    .clickable(
                        onClick = onToggleReferences,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    )
                    .padding(horizontal = 4.dp)
            )
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ChatBubbleMultiLineShape)
                        .background(colors.surface)
                        .border(1.dp, colors.controlBorder, ChatBubbleMultiLineShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (message.referenceIds.isEmpty()) {
                        Text(
                            "No memory used",
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            fontFamily = GeneFontFamily
                        )
                    } else {
                        message.referenceIds.mapNotNull { memoryMap[it] }.forEach { memory ->
                            Text(
                                memory.body.take(160),
                                color = colors.textSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontFamily = GeneFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatWelcome(name: String, mode: String, temporary: Boolean, colors: GeneColors = rememberGeneColors(MaterialTheme.colorScheme.background.luminance() < 0.5f)) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (mode == CHAT_ASK) "Ask about $name" else "Talk with $name",
            color = colors.textPrimary,
            fontSize = 22.sp,
            fontFamily = GeneFontFamily
        )
        Text(
            if (temporary) "This chat disappears when you leave." else "Speak naturally.",
            color = colors.textSecondary,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontFamily = GeneFontFamily
        )
    }
}

@Composable
fun AskPersonaContext(
    person: Person,
    summary: String?,
    traits: List<String>,
    colors: GeneColors
) {
    if (summary.isNullOrBlank() && traits.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(BubbleShape)
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!summary.isNullOrBlank()) {
            Text(summary, color = colors.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontFamily = GeneFontFamily)
        }
    }
}

internal fun sameMinuteBucket(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR) &&
        ca.get(Calendar.HOUR_OF_DAY) == cb.get(Calendar.HOUR_OF_DAY) &&
        ca.get(Calendar.MINUTE) / 5 == cb.get(Calendar.MINUTE) / 5
}

internal fun formatChatTimestamp(ms: Long): String {
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val now = Calendar.getInstance()
    val timePart = SimpleDateFormat("h:mm a", Locale.US).format(Date(ms))
    val sameDay = then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Today $timePart"
    now.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    if (yesterday) return "Yesterday $timePart"
    return SimpleDateFormat("MMM d h:mm a", Locale.US).format(Date(ms))
}

fun confidenceLabel(value: Int): String = when {
    value >= 76 -> "High confidence"
    value >= 46 -> "Some confidence"
    else -> "Low confidence"
}
