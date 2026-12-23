package com.tom7.gene.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Person
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.GeneDropdownMenu
import com.tom7.gene.ui.common.GeneMenuItem
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.rememberGeneColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val HomeHeaderBtn = 44.dp
private val HomeHeaderIcon = 24.dp
private val HomeAvatar = 50.dp
private val HomeRowHPad = 18.dp
private val HomeRowVPad = 14.dp

private data class HomeRow(
    val key: String,
    val title: String,
    val preview: String,
    val timeMs: Long,
    val blob: BlobConfig,
    val secondaryBlob: BlobConfig? = null,
    val tag: String? = null,
    val kindLabel: String? = null, // "Bot" / "Group Chat" / "Message" in search
    val isGroup: Boolean,
    val personId: Long?,
    val sessionId: Long?
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    people: List<Person>,
    dark: Boolean,
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onPerson: (Long) -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit = {},
    onSelf: () -> Unit,
    onCreateNewBot: () -> Unit,
    onRefresh: () -> Unit,
    onOpenChat: (personId: Long, sessionId: Long?) -> Unit = { _, _ -> },
    onOpenGroupChat: (sessionId: Long) -> Unit = {},
    onStartGroupChat: (memberIds: List<Long>) -> Unit = {},
    onCreateGroupChat: () -> Unit = {},
    onOpenGraph: () -> Unit = {},
    onCapturePerson: (personId: Long) -> Unit = {},
    onAskPerson: (personId: Long) -> Unit = {},
    db: GeneDatabase? = null
) {
    // Home is always the Grokbot dark list — match screenshot colors exactly
    val colors = rememberGeneColors(true)
    val self = remember(db) { db?.getOrCreateSelf() }

    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var plusOpen by remember { mutableStateOf(false) }
    var showChatPicker by remember { mutableStateOf(false) }
    var personToDelete by remember { mutableStateOf<Person?>(null) }

    val rows = remember(people, db, query, searching) {
        buildHomeRows(db, people, query.trim(), searching)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                top = 72.dp,
                bottom = 40.dp
            )
        ) {
            if (rows.isEmpty()) {
                item {
                    Text(
                        if (searching && query.isNotBlank()) "No results" else "No chats yet",
                        color = colors.textTertiary,
                        fontSize = 17.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 80.dp, start = 24.dp, end = 24.dp)
                    )
                }
            }
            items(rows, key = { it.key }) { row ->
                HomeChatRow(
                    row = row,
                    colors = colors,
                    searching = searching,
                    onClick = {
                        when {
                            row.isGroup && row.sessionId != null -> onOpenGroupChat(row.sessionId)
                            row.personId != null -> onOpenChat(row.personId, row.sessionId)
                        }
                    },
                    onLongClick = {
                        row.personId?.let { onPerson(it) }
                    }
                )
            }
        }

        // Header — profile outline | spacer | search | graph | plus
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = HomeRowHPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (searching) {
                GrokCircleButton(
                    onClick = {
                        searching = false
                        query = ""
                    },
                    colors = colors,
                    size = HomeHeaderBtn,
                    contentDescription = "Close search"
                ) {
                    Icon(Icons.Outlined.Close, null, tint = colors.textPrimary, modifier = Modifier.size(HomeHeaderIcon))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(HomeHeaderBtn)
                        .clip(RoundedCornerShape(GeneRadius.pill))
                        .background(colors.control)
                        .border(1.dp, colors.controlBorder, RoundedCornerShape(GeneRadius.pill))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Search, null, tint = colors.textTertiary, modifier = Modifier.size(22.dp))
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontFamily = GeneFontFamily
                        ),
                        cursorBrush = SolidColor(colors.textPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focus),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text("Search", color = colors.textTertiary, fontSize = 17.sp, fontFamily = GeneFontFamily)
                                }
                                inner()
                            }
                        }
                    )
                }

                GrokCircleButton(
                    onClick = { },
                    colors = colors,
                    size = HomeHeaderBtn,
                    contentDescription = "Filter"
                ) {
                    Icon(Icons.Outlined.FilterList, null, tint = colors.textPrimary, modifier = Modifier.size(HomeHeaderIcon))
                }
            } else {
                // Outline-only profile — stroke ring, no fill blob
                Box(
                    modifier = Modifier
                        .size(HomeHeaderBtn)
                        .border(1.5.dp, androidx.compose.ui.graphics.Color(0xFF3A3A3A), CircleShape)
                        .clickable(
                            onClick = onSettings,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.PersonOutline,
                        contentDescription = "Profile",
                        tint = androidx.compose.ui.graphics.Color(0xFF9A9A9A),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                GrokCircleButton(
                    onClick = { searching = true },
                    colors = colors,
                    size = HomeHeaderBtn,
                    contentDescription = "Search"
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(HomeHeaderIcon)
                    )
                }

                GrokCircleButton(
                    onClick = onOpenGraph,
                    colors = colors,
                    size = HomeHeaderBtn,
                    contentDescription = "Relationships"
                ) {
                    Icon(
                        Icons.Outlined.Hub,
                        null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(HomeHeaderIcon)
                    )
                }

                Box {
                    GrokCircleButton(
                        onClick = { plusOpen = true },
                        colors = colors,
                        size = HomeHeaderBtn,
                        contentDescription = "New"
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    GeneDropdownMenu(
                        expanded = plusOpen,
                        onDismissRequest = { plusOpen = false },
                        colors = colors
                    ) {
                        GeneMenuItem(
                            text = "New Bot",
                            onClick = {
                                plusOpen = false
                                onCreateNewBot()
                            },
                            colors = colors
                        )
                        GeneMenuItem(
                            text = "New Group Chat",
                            onClick = {
                                plusOpen = false
                                if (people.size < 2) onCreateNewBot()
                                else onCreateGroupChat()
                            },
                            colors = colors
                        )
                    }
                }
            }
        }
    }

    if (showChatPicker) {
        showChatPicker = false
    }

    personToDelete?.let { person ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { personToDelete = null },
            containerColor = colors.surface,
            title = {
                Text("Delete ${person.name}?", color = colors.textPrimary, fontSize = 20.sp, fontFamily = GeneFontFamily)
            },
            text = {
                Text("Removes chats and memories.", color = colors.textSecondary, fontSize = 15.sp, fontFamily = GeneFontFamily)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (db?.deletePerson(person.id) == true) onRefresh()
                    personToDelete = null
                }) {
                    Text("Delete", color = colors.danger, fontFamily = GeneFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { personToDelete = null }) {
                    Text("Cancel", color = colors.textSecondary, fontFamily = GeneFontFamily)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeChatRow(
    row: HomeRow,
    colors: GeneColors,
    searching: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val secondary = androidx.compose.ui.graphics.Color(0xFF888888)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = HomeRowHPad, vertical = HomeRowVPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(HomeAvatar), contentAlignment = Alignment.Center) {
            if (row.secondaryBlob != null) {
                BlobAvatar(
                    config = row.secondaryBlob,
                    size = 34.dp,
                    animated = false,
                    modifier = Modifier.align(Alignment.TopStart)
                )
                BlobAvatar(
                    config = row.blob,
                    size = 38.dp,
                    animated = true,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            } else {
                BlobAvatar(config = row.blob, size = HomeAvatar, animated = true)
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Name + optional tag ........ timestamp  (one row, like screenshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.title,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 18.sp,
                        fontFamily = GeneFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!searching && !row.tag.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = row.tag,
                            color = secondary,
                            fontSize = 12.sp,
                            fontFamily = GeneFontFamily,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(colors.elevated)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    if (searching && row.kindLabel != null) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = row.kindLabel,
                            color = secondary,
                            fontSize = 14.sp,
                            fontFamily = GeneFontFamily
                        )
                    }
                }
                if (!searching && row.timeMs > 0) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = formatHomeTime(row.timeMs),
                        color = secondary,
                        fontSize = 14.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }
            if (row.preview.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = row.preview,
                    color = secondary,
                    fontSize = 15.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun buildHomeRows(
    db: GeneDatabase?,
    people: List<Person>,
    query: String,
    searching: Boolean
): List<HomeRow> {
    if (db == null) return emptyList()
    val q = query.lowercase()
    val out = mutableListOf<HomeRow>()

    // People (bots) — primary list entries
    people.forEach { person ->
        val session = db.latestSessionForPerson(person.id)
        val preview = session?.let { db.lastMessagePreview(it.id) }
        val title = person.name
        val noteTag = person.note.takeIf { it.isNotBlank() }?.take(24)
        val previewText = preview?.first?.take(80)
            ?: person.note.takeIf { it.isNotBlank() }
            ?: ""
        val time = preview?.second ?: session?.updatedAt ?: person.lastSeen
        if (q.isEmpty() || title.lowercase().contains(q) || previewText.lowercase().contains(q) || (noteTag?.lowercase()?.contains(q) == true)) {
            out.add(
                HomeRow(
                    key = "person-${person.id}",
                    title = title,
                    preview = previewText,
                    timeMs = time,
                    blob = personBlob(person.avatar, person.name),
                    tag = if (!searching) noteTag else null,
                    kindLabel = if (searching) "Bot" else null,
                    isGroup = false,
                    personId = person.id,
                    sessionId = session?.id
                )
            )
        }
    }

    // Group sessions
    db.allSessions().filter { it.session.isGroup }.forEach { item ->
        val preview = db.lastMessagePreview(item.session.id)
        val title = item.personName.ifBlank { item.session.title }.ifBlank { "Group" }
        val previewText = preview?.first?.take(80) ?: ""
        if (q.isEmpty() || title.lowercase().contains(q) || previewText.lowercase().contains(q)) {
            val members = item.memberNames
            val primary = personBlob(item.personAvatar, title)
            val secondary = if (members.size >= 2) {
                personBlob(null, members.getOrElse(1) { "g" })
            } else primary.copy(color = primary.color.copy(alpha = 0.7f))
            out.add(
                HomeRow(
                    key = "group-${item.session.id}",
                    title = title,
                    preview = previewText.ifBlank { "Group Chat" },
                    timeMs = preview?.second ?: item.session.updatedAt,
                    blob = primary,
                    secondaryBlob = secondary,
                    kindLabel = if (searching) "Group Chat" else null,
                    isGroup = true,
                    personId = item.session.personId,
                    sessionId = item.session.id
                )
            )
        }
    }

    return out.sortedByDescending { it.timeMs }
}

private fun formatHomeTime(ms: Long): String {
    if (ms <= 0) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
        isYesterday -> "Yesterday"
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) ->
            SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ms))
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupMemberPickerSheet(
    colors: GeneColors,
    people: List<Person>,
    onDismiss: () -> Unit,
    onCreate: (List<Long>) -> Unit
) {
    var selected by remember { mutableStateOf(setOf<Long>()) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            Text(
                "New Group Chat",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (people.isEmpty()) {
                Text(
                    "Add bots first.",
                    color = colors.textSecondary,
                    modifier = Modifier.padding(20.dp),
                    fontFamily = GeneFontFamily
                )
            } else {
                people.forEach { person ->
                    val checked = person.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (checked) selected - person.id else selected + person.id
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BlobAvatar(
                            config = personBlob(person.avatar, person.name),
                            size = 36.dp,
                            animated = false
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            person.name,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontFamily = GeneFontFamily,
                            modifier = Modifier.weight(1f)
                        )
                        if (checked) {
                            Text("✓", color = colors.accent, fontSize = 18.sp, fontFamily = GeneFontFamily)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Create",
                color = if (selected.size >= 2) colors.accent else colors.textTertiary,
                fontSize = 17.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = selected.size >= 2) {
                        onCreate(selected.toList())
                    }
                    .padding(vertical = 12.dp)
            )
        }
    }
}
