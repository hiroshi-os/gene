package com.tom7.gene.ui.memory

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Interaction
import com.tom7.gene.data.Person
import com.tom7.gene.data.TYPE_TEXT
import com.tom7.gene.ui.chat.ChatExpandableComposer
import com.tom7.gene.ui.chat.VoiceRecordingBar
import com.tom7.gene.ui.chat.chatEdgeFades
import com.tom7.gene.ui.chat.rememberMicPermissionLauncher
import com.tom7.gene.ui.chat.rememberVoiceCaptureState
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokChromeIconSize
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val HUB_ID = -1L

private data class MemoryGraphNode(
    val id: Long,
    val memory: Interaction?,
    val isHub: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f
)

@Composable
fun PersonMemoryScreen(
    person: Person,
    memories: List<Interaction>,
    db: GeneDatabase,
    onBack: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onChanged: () -> Unit
) {
    val colors = rememberGeneColors(MaterialTheme.colorScheme.background.luminance() < 0.5f)
    var tick by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    val voice = rememberVoiceCaptureState()
    val requestMic = rememberMicPermissionLauncher { voice.begin() }
    val items = remember(person.id, tick, memories.size) { db.interactions(person.id) }

    fun saveMemory() {
        val body = draft.text.trim()
        if (body.isEmpty()) return
        db.addInteraction(person.id, TYPE_TEXT, body)
        draft = TextFieldValue("")
        tick++
        onChanged()
    }

    fun saveVoiceMemory() {
        if (voice.finishAsMemory(db, person.id) != null) {
            tick++
            onChanged()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        // Nodes-only memory view (no list / no mode switch).
        MemoryForceGraph(
            person = person,
            memories = items,
            colors = colors,
            modifier = Modifier
                .fillMaxSize()
                .chatEdgeFades(bg = colors.bg),
            onOpenMemory = onOpenMemory
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GrokBackButton(onClick = onBack, colors = colors)
            Text(
                text = person.name.lowercase(),
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontFamily = GeneFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (voice.recording || voice.busy) {
                VoiceRecordingBar(
                    elapsedMs = voice.elapsedMs,
                    amplitudes = voice.amplitudes.toList(),
                    colors = colors,
                    onStop = { voice.discard() },
                    onSend = { saveVoiceMemory() }
                )
            } else {
                ChatExpandableComposer(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = "Add a memory…",
                    colors = colors,
                    enabled = true,
                    sending = false,
                    listening = false,
                    onSend = { saveMemory() },
                    onVoice = { requestMic() },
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
}

/** Obsidian-style force graph: person hub at center, memories as connected nodes. */
@Composable
private fun MemoryForceGraph(
    person: Person,
    memories: List<Interaction>,
    colors: GeneColors,
    modifier: Modifier = Modifier,
    onOpenMemory: (Long) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frame by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val nodes = remember { mutableStateMapOf<Long, MemoryGraphNode>() }
    val textMeasurer = rememberTextMeasurer()
    val latestOnOpen by rememberUpdatedState(onOpenMemory)

    LaunchedEffect(person.id, memories.map { it.id }) {
        if (nodes[HUB_ID] == null) {
            nodes[HUB_ID] = MemoryGraphNode(HUB_ID, null, true, 0f, 0f)
        }
        memories.forEachIndexed { index, memory ->
            if (nodes[memory.id] == null) {
                val angle = (index.toFloat() / memories.size.coerceAtLeast(1)) * Math.PI.toFloat() * 2f
                val radius = 150f + (index % 4) * 36f
                nodes[memory.id] = MemoryGraphNode(
                    id = memory.id,
                    memory = memory,
                    isHub = false,
                    x = cos(angle) * radius + Random.nextFloat() * 16f,
                    y = sin(angle) * radius + Random.nextFloat() * 16f
                )
            } else {
                nodes[memory.id] = nodes[memory.id]!!.copy(memory = memory)
            }
        }
        val alive = memories.map { it.id }.toSet() + HUB_ID
        nodes.keys.filter { it !in alive }.forEach { nodes.remove(it) }
    }

    LaunchedEffect(person.id, memories.size) {
        repeat(80) {
            val list = nodes.values.toList()
            val hub = nodes[HUB_ID]
            for (n in list) {
                n.vx *= 0.86f
                n.vy *= 0.86f
            }
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    val a = list[i]
                    val b = list[j]
                    var dx = b.x - a.x
                    var dy = b.y - a.y
                    var dist = hypot(dx, dy).coerceAtLeast(1f)
                    val push = 3800f / (dist * dist)
                    dx /= dist
                    dy /= dist
                    a.vx -= dx * push
                    a.vy -= dy * push
                    b.vx += dx * push
                    b.vy += dy * push
                }
            }
            if (hub != null) {
                for (n in list) {
                    if (n.isHub) continue
                    val dx = hub.x - n.x
                    val dy = hub.y - n.y
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    val pull = (dist - 150f) * 0.022f
                    val ux = dx / dist
                    val uy = dy / dist
                    n.vx += ux * pull
                    n.vy += uy * pull
                    hub.vx -= ux * pull * 0.15f
                    hub.vy -= uy * pull * 0.15f
                }
                hub.vx -= hub.x * 0.08f
                hub.vy -= hub.y * 0.08f
            }
            for (n in list) {
                if (!n.isHub) {
                    n.vx -= n.x * 0.0018f
                    n.vy -= n.y * 0.0018f
                }
                n.x += n.vx
                n.y += n.vy
            }
            frame++
            delay(16)
        }
    }

    fun screenToWorld(p: Offset, canvasSize: Size, pan: Offset, zoom: Float): Offset {
        val cx = canvasSize.width / 2f
        val cy = canvasSize.height / 2f
        return Offset((p.x - cx - pan.x) / zoom, (p.y - cy - pan.y) / zoom)
    }

    Box(modifier = modifier.background(colors.bg)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 58.dp, bottom = 100.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(0.4f, 2.6f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val worldUnder = (centroid - center - offset) / oldScale
                        scale = newScale
                        offset = centroid - center - worldUnder * newScale + pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tap ->
                            val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
                            val world = screenToWorld(tap, canvasSize, offset, scale)
                            val hitRadius = 34f / scale.coerceAtLeast(0.5f)
                            val hit = nodes.values
                                .filter { !it.isHub }
                                .minByOrNull { hypot(it.x - world.x, it.y - world.y) }
                            if (hit != null && hypot(hit.x - world.x, hit.y - world.y) < hitRadius) {
                                selectedId = hit.id
                            } else {
                                selectedId = null
                            }
                        },
                        onDoubleTap = { tap ->
                            val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
                            val world = screenToWorld(tap, canvasSize, offset, scale)
                            val hit = nodes.values
                                .filter { !it.isHub }
                                .minByOrNull { hypot(it.x - world.x, it.y - world.y) }
                            if (hit != null && hypot(hit.x - world.x, hit.y - world.y) < 40f) {
                                latestOnOpen(hit.id)
                            }
                        }
                    )
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frame
            val cx = size.width / 2f
            val cy = size.height / 2f
            fun toScreen(nx: Float, ny: Float) = Offset(cx + offset.x + nx * scale, cy + offset.y + ny * scale)

            val dotColor = colors.controlBorder.copy(alpha = 0.5f)
            var gy = 0f
            while (gy < size.height) {
                var gx = 0f
                while (gx < size.width) {
                    drawCircle(dotColor, radius = 1.15f, center = Offset(gx, gy))
                    gx += 28f
                }
                gy += 28f
            }

            val hub = nodes[HUB_ID]
            val hubScreen = hub?.let { toScreen(it.x, it.y) }

            if (hubScreen != null) {
                for (n in nodes.values) {
                    if (n.isHub) continue
                    val p = toScreen(n.x, n.y)
                    val selected = n.id == selectedId
                    drawLine(
                        color = if (selected) colors.accent.copy(alpha = 0.85f)
                        else colors.textTertiary.copy(alpha = 0.45f),
                        start = hubScreen,
                        end = p,
                        strokeWidth = if (selected) 2.8f else 1.8f
                    )
                }
            }

            for (n in nodes.values) {
                if (n.isHub) continue
                val p = toScreen(n.x, n.y)
                val selected = n.id == selectedId
                val fill = colors.pastel((n.memory?.type?.hashCode() ?: n.id.toInt()))
                val r = 20f * scale.coerceIn(0.65f, 1.5f)
                drawCircle(color = fill, radius = r, center = p)
                drawCircle(
                    color = if (selected) colors.accent else colors.controlBorder.copy(alpha = 0.8f),
                    radius = if (selected) r + 4f else r,
                    center = p,
                    style = Stroke(width = if (selected) 2.4f else 1.2f)
                )
                val label = (n.memory?.body ?: "").trim().replace('\n', ' ').take(18)
                    .let { t -> if ((n.memory?.body?.length ?: 0) > 18) "$t…" else t }
                if (label.isNotBlank()) {
                    val layout = textMeasurer.measure(
                        text = label,
                        style = TextStyle(
                            color = colors.textPrimary,
                            fontSize = (11.5f * scale.coerceIn(0.75f, 1.25f)).sp,
                            fontFamily = GeneFontFamily,
                            background = colors.bg.copy(alpha = 0.78f)
                        )
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(p.x - layout.size.width / 2f, p.y + r + 5f)
                    )
                }
            }

            if (hub != null && hubScreen != null) {
                val r = 30f * scale.coerceIn(0.65f, 1.5f)
                drawCircle(color = colors.control, radius = r, center = hubScreen)
                drawCircle(
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    radius = r,
                    center = hubScreen,
                    style = Stroke(width = 2f)
                )
                val nameLayout = textMeasurer.measure(
                    text = person.name.take(16),
                    style = TextStyle(
                        color = colors.textPrimary,
                        fontSize = (13f * scale.coerceIn(0.75f, 1.25f)).sp,
                        fontFamily = GeneFontFamily,
                        background = colors.bg.copy(alpha = 0.8f)
                    )
                )
                drawText(
                    textLayoutResult = nameLayout,
                    topLeft = Offset(
                        hubScreen.x - nameLayout.size.width / 2f,
                        hubScreen.y + r + 6f
                    )
                )
            }
        }

        if (memories.isEmpty()) {
            Text(
                "No memories yet",
                color = colors.textTertiary,
                fontSize = 17.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
