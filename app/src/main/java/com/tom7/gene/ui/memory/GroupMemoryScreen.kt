package com.tom7.gene.ui.memory

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokChromeIconSize
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

data class GroupMemoryItem(
    val memory: Interaction,
    val person: Person
)

private data class GroupGraphNode(
    val id: Long,
    val person: Person?,
    val memory: Interaction?,
    val isPersonHub: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f
)

@Composable
fun GroupMemoryScreen(
    title: String,
    members: List<Person>,
    db: GeneDatabase,
    onBack: () -> Unit,
    onOpenMemory: (personId: Long, memoryId: Long) -> Unit,
    onChanged: () -> Unit
) {
    val colors = rememberGeneColors(MaterialTheme.colorScheme.background.luminance() < 0.5f)
    var tick by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var showMemberPicker by remember { mutableStateOf(false) }
    val voice = rememberVoiceCaptureState()
    val requestMic = rememberMicPermissionLauncher { voice.begin() }

    val bots = remember(members) { members.filter { !it.isSelf } }
    var targetPerson by remember(bots.map { it.id }) { mutableStateOf(bots.firstOrNull()) }
    val items = remember(bots.map { it.id }, tick) {
        bots.flatMap { person ->
            db.interactions(person.id).map { GroupMemoryItem(it, person) }
        }.sortedByDescending { it.memory.createdAt }
    }

    fun saveMemory() {
        val person = targetPerson ?: return
        val body = draft.text.trim()
        if (body.isEmpty()) return
        db.addInteraction(person.id, TYPE_TEXT, body)
        draft = TextFieldValue("")
        tick++
        onChanged()
    }

    fun saveVoiceMemory() {
        val person = targetPerson ?: return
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
        // Nodes-only (all member bots + memories coexist). No list / no switch.
        GroupMemoryForceGraph(
            members = bots,
            items = items,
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
                text = title.lowercase(),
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMemberPicker && bots.size > 1) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .padding(start = GrokChromeBtnSize + 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.controlBorder, RoundedCornerShape(18.dp))
                    ) {
                        bots.forEachIndexed { index, person ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        targetPerson = person
                                        showMemberPicker = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BlobAvatar(
                                    config = personBlob(person.avatar, person.name),
                                    size = 28.dp,
                                    animated = false
                                )
                                Text(
                                    person.name,
                                    color = if (person.id == targetPerson?.id) colors.textPrimary
                                    else colors.textSecondary,
                                    fontSize = 16.sp,
                                    fontFamily = GeneFontFamily
                                )
                            }
                            if (index < bots.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .background(colors.divider)
                                        .padding(vertical = 0.25.dp)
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
                    onStop = { voice.discard() },
                    onSend = { saveVoiceMemory() }
                )
            } else {
                ChatExpandableComposer(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = targetPerson?.let { "Memory for ${it.name}…" } ?: "Add a memory…",
                    colors = colors,
                    enabled = targetPerson != null,
                    sending = false,
                    listening = false,
                    onSend = { saveMemory() },
                    onVoice = { requestMic() },
                    leading = {
                        GrokCircleButton(
                            onClick = {
                                if (bots.size > 1) showMemberPicker = !showMemberPicker
                            },
                            colors = colors,
                            size = GrokChromeBtnSize,
                            contentDescription = "Choose member"
                        ) {
                            val person = targetPerson
                            if (person != null && bots.size > 1) {
                                BlobAvatar(
                                    config = personBlob(person.avatar, person.name),
                                    size = 26.dp,
                                    animated = false
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Add,
                                    null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(GrokChromeIconSize)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupMemoryForceGraph(
    members: List<Person>,
    items: List<GroupMemoryItem>,
    colors: com.tom7.gene.ui.theme.GeneColors,
    modifier: Modifier = Modifier,
    onOpenMemory: (personId: Long, memoryId: Long) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frame by remember { mutableIntStateOf(0) }
    var selectedMemoryId by remember { mutableStateOf<Long?>(null) }
    val nodes = remember { mutableStateMapOf<Long, GroupGraphNode>() }
    val textMeasurer = rememberTextMeasurer()
    val latestOpen by rememberUpdatedState(onOpenMemory)

    // Person hubs use negative ids: -personId - 1 to avoid collision with memory ids
    fun hubId(personId: Long) = -(personId + 1)

    LaunchedEffect(members.map { it.id }, items.map { it.memory.id }) {
        members.forEachIndexed { index, person ->
            val id = hubId(person.id)
            if (nodes[id] == null) {
                val angle = (index.toFloat() / members.size.coerceAtLeast(1)) * Math.PI.toFloat() * 2f
                val radius = 120f + index * 40f
                nodes[id] = GroupGraphNode(
                    id = id,
                    person = person,
                    memory = null,
                    isPersonHub = true,
                    x = cos(angle) * radius + Random.nextFloat() * 20f,
                    y = sin(angle) * radius + Random.nextFloat() * 20f
                )
            } else {
                nodes[id] = nodes[id]!!.copy(person = person)
            }
        }
        items.forEachIndexed { index, item ->
            val mid = item.memory.id
            if (nodes[mid] == null) {
                val hub = nodes[hubId(item.person.id)]
                val angle = (index.toFloat() / items.size.coerceAtLeast(1)) * Math.PI.toFloat() * 2f
                val baseX = hub?.x ?: 0f
                val baseY = hub?.y ?: 0f
                nodes[mid] = GroupGraphNode(
                    id = mid,
                    person = item.person,
                    memory = item.memory,
                    isPersonHub = false,
                    x = baseX + cos(angle) * 90f + Random.nextFloat() * 12f,
                    y = baseY + sin(angle) * 90f + Random.nextFloat() * 12f
                )
            } else {
                nodes[mid] = nodes[mid]!!.copy(memory = item.memory, person = item.person)
            }
        }
        val alive = members.map { hubId(it.id) }.toSet() + items.map { it.memory.id }.toSet()
        nodes.keys.filter { it !in alive }.forEach { nodes.remove(it) }
    }

    LaunchedEffect(members.size, items.size) {
        repeat(90) {
            val list = nodes.values.toList()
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
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    val push = 3600f / (dist * dist)
                    dx /= dist
                    dy /= dist
                    a.vx -= dx * push
                    a.vy -= dy * push
                    b.vx += dx * push
                    b.vy += dy * push
                }
            }
            // Attract memories to their person hub
            for (n in list) {
                if (n.isPersonHub || n.person == null) continue
                val hub = nodes[hubId(n.person.id)] ?: continue
                val dx = hub.x - n.x
                val dy = hub.y - n.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val pull = (dist - 110f) * 0.028f
                val ux = dx / dist
                val uy = dy / dist
                n.vx += ux * pull
                n.vy += uy * pull
                hub.vx -= ux * pull * 0.2f
                hub.vy -= uy * pull * 0.2f
            }
            // Mild attraction between person hubs (keep group together)
            val hubs = list.filter { it.isPersonHub }
            for (i in hubs.indices) {
                for (j in i + 1 until hubs.size) {
                    val a = hubs[i]
                    val b = hubs[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    val pull = (dist - 220f) * 0.012f
                    val ux = dx / dist
                    val uy = dy / dist
                    a.vx += ux * pull
                    a.vy += uy * pull
                    b.vx -= ux * pull
                    b.vy -= uy * pull
                }
            }
            for (n in list) {
                n.vx -= n.x * 0.0015f
                n.vy -= n.y * 0.0015f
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
                            val world = screenToWorld(
                                tap,
                                Size(size.width.toFloat(), size.height.toFloat()),
                                offset,
                                scale
                            )
                            val hitRadius = 32f / scale.coerceAtLeast(0.5f)
                            val hit = nodes.values
                                .filter { !it.isPersonHub }
                                .minByOrNull { hypot(it.x - world.x, it.y - world.y) }
                            selectedMemoryId =
                                if (hit != null && hypot(hit.x - world.x, hit.y - world.y) < hitRadius) hit.id
                                else null
                        },
                        onDoubleTap = { tap ->
                            val world = screenToWorld(
                                tap,
                                Size(size.width.toFloat(), size.height.toFloat()),
                                offset,
                                scale
                            )
                            val hit = nodes.values
                                .filter { !it.isPersonHub && it.memory != null && it.person != null }
                                .minByOrNull { hypot(it.x - world.x, it.y - world.y) }
                            if (hit != null && hypot(hit.x - world.x, hit.y - world.y) < 40f) {
                                latestOpen(hit.person!!.id, hit.memory!!.id)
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

            // Edges memory → person
            for (n in nodes.values) {
                if (n.isPersonHub || n.person == null) continue
                val hub = nodes[hubId(n.person.id)] ?: continue
                val selected = n.id == selectedMemoryId
                drawLine(
                    color = if (selected) colors.accent.copy(alpha = 0.85f)
                    else colors.textTertiary.copy(alpha = 0.4f),
                    start = toScreen(hub.x, hub.y),
                    end = toScreen(n.x, n.y),
                    strokeWidth = if (selected) 2.6f else 1.6f
                )
            }

            // Memory nodes
            for (n in nodes.values) {
                if (n.isPersonHub) continue
                val p = toScreen(n.x, n.y)
                val selected = n.id == selectedMemoryId
                val fill = colors.pastel((n.person?.id ?: n.id).toInt())
                val r = 18f * scale.coerceIn(0.65f, 1.5f)
                drawCircle(color = fill, radius = r, center = p)
                drawCircle(
                    color = if (selected) colors.accent else colors.controlBorder.copy(alpha = 0.8f),
                    radius = if (selected) r + 3.5f else r,
                    center = p,
                    style = Stroke(width = if (selected) 2.2f else 1.1f)
                )
                val label = (n.memory?.body ?: "").trim().replace('\n', ' ').take(16)
                    .let { t -> if ((n.memory?.body?.length ?: 0) > 16) "$t…" else t }
                if (label.isNotBlank()) {
                    val layout = textMeasurer.measure(
                        text = label,
                        style = TextStyle(
                            color = colors.textPrimary,
                            fontSize = (11f * scale.coerceIn(0.75f, 1.25f)).sp,
                            fontFamily = GeneFontFamily,
                            background = colors.bg.copy(alpha = 0.78f)
                        )
                    )
                    drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y + r + 4f))
                }
            }

            // Person hubs
            for (n in nodes.values) {
                if (!n.isPersonHub || n.person == null) continue
                val p = toScreen(n.x, n.y)
                val r = 28f * scale.coerceIn(0.65f, 1.5f)
                drawCircle(color = colors.control, radius = r, center = p)
                drawCircle(
                    color = colors.pastel(n.person.id.toInt()),
                    radius = r,
                    center = p,
                    style = Stroke(width = 2.4f)
                )
                val nameLayout = textMeasurer.measure(
                    text = n.person.name.take(14),
                    style = TextStyle(
                        color = colors.textPrimary,
                        fontSize = (12.5f * scale.coerceIn(0.75f, 1.25f)).sp,
                        fontFamily = GeneFontFamily,
                        background = colors.bg.copy(alpha = 0.8f)
                    )
                )
                drawText(nameLayout, topLeft = Offset(p.x - nameLayout.size.width / 2f, p.y + r + 6f))
            }
        }

        if (items.isEmpty()) {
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
