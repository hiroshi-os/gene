package com.tom7.gene.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Interaction
import com.tom7.gene.data.LocalRelevanceSearch
import com.tom7.gene.data.Person
import com.tom7.gene.data.SessionWithPerson
import com.tom7.gene.ui.common.GeneEmptyHint
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokSectionLabel
import com.tom7.gene.ui.memory.MemoryCard
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.rememberGeneColors

private val IconTileShape = RoundedCornerShape(GeneRadius.xs)
private val PillShape = RoundedCornerShape(100.dp)

private data class MemoryHit(val memory: Interaction, val person: Person)

@Composable
fun GlobalSearchScreen(
    db: GeneDatabase,
    onBack: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    onOpenChat: (personId: Long, sessionId: Long) -> Unit,
    onOpenMemory: (personId: Long, memoryId: Long) -> Unit
) {
    val colors = rememberGeneColors(true)
    var query by remember { mutableStateOf("") }

    val people = remember { db.people(includeSelf = true) }
    val sessions = remember { db.allSessions() }
    val allMemories = remember(people) {
        people.flatMap { person ->
            db.interactions(person.id).map { MemoryHit(it, person) }
        }
    }

    val personHits = remember(people, query) {
        if (query.isBlank()) people.take(12)
        else people.filter {
            it.name.contains(query, true) || it.note.contains(query, true)
        }
    }
    val sessionHits = remember(sessions, query) {
        if (query.isBlank()) sessions.take(12)
        else sessions.filter {
            it.session.title.contains(query, true) ||
                it.personName.contains(query, true)
        }
    }
    val memoryHits = remember(allMemories, query) {
        if (query.isBlank()) allMemories.take(16)
        else {
            val byPerson = allMemories.groupBy { it.person.id }
            byPerson.values.flatMap { hits ->
                val memories = hits.map { it.memory }
                val person = hits.first().person
                LocalRelevanceSearch.relevant(memories, query, 8).map { MemoryHit(it, person) }
            }.sortedByDescending { it.memory.createdAt }.take(24)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 168.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item { GrokSectionLabel("People", colors, Modifier.padding(horizontal = 14.dp)) }
            if (personHits.isEmpty()) {
                item { GeneEmptyHint(colors = colors, message = "No people match this search.") }
            }
            items(personHits, key = { "person-${it.id}" }) { person ->
                SearchPersonRow(person, colors) { onOpenPerson(person.id) }
            }

            item {
                Spacer(Modifier.height(14.dp))
                GrokSectionLabel("Chats", colors, Modifier.padding(horizontal = 14.dp))
            }
            if (sessionHits.isEmpty()) {
                item { GeneEmptyHint(colors = colors, message = "No chats match this search.") }
            }
            items(sessionHits, key = { "session-${it.session.id}" }) { item ->
                SearchSessionRow(item, colors) { onOpenChat(item.session.personId, item.session.id) }
            }

            item {
                Spacer(Modifier.height(14.dp))
                GrokSectionLabel("Memories", colors, Modifier.padding(horizontal = 14.dp))
            }
            if (memoryHits.isEmpty()) {
                item { GeneEmptyHint(colors = colors, message = "No memories match this search.") }
            }
            items(memoryHits, key = { "memory-${it.memory.id}" }) { hit ->
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    Text(
                        hit.person.name,
                        color = colors.textTertiary,
                        fontSize = 12.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                    )
                    MemoryCard(hit.memory, onClick = { onOpenMemory(hit.person.id, hit.memory.id) })
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GrokBackButton(onClick = onBack, colors = colors)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Search",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontFamily = GeneFontFamily
                    )
                    Text(
                        "People, chats, and memories",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GrokChromeBtnSize)
                    .clip(PillShape)
                    .background(colors.control)
                    .border(1.dp, colors.controlBorder, PillShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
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
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    "Search everything",
                                    color = colors.textTertiary,
                                    fontSize = 17.sp,
                                    fontFamily = GeneFontFamily
                                )
                            }
                            inner()
                        }
                    }
                )
                if (query.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { query = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPersonRow(person: Person, colors: com.tom7.gene.ui.theme.GeneColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(IconTileShape)
                .background(colors.pastel(person.id.toInt())),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = null,
                tint = colors.textPrimary.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (person.isSelf) person.name.ifBlank { "You" } else person.name,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontFamily = GeneFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (person.note.isNotBlank()) {
                Text(
                    person.note,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SearchSessionRow(
    item: SessionWithPerson,
    colors: com.tom7.gene.ui.theme.GeneColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(IconTileShape)
                .background(colors.pastel(item.session.id.toInt())),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = colors.textPrimary.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.session.title.ifBlank { "Untitled chat" },
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontFamily = GeneFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.personName,
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontFamily = GeneFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
