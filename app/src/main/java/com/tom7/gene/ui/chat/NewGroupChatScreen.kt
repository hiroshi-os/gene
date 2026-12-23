package com.tom7.gene.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Person
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokCloseButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlinx.coroutines.delay

private val PillShape = RoundedCornerShape(100.dp)
private val FieldShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewGroupChatScreen(
    db: GeneDatabase,
    onClose: () -> Unit,
    onCreated: (sessionId: Long) -> Unit
) {
    val colors = rememberGeneColors(true)
    val people = remember { db.people().filter { !it.isSelf } }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<List<Person>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    val available = remember(people, selected, query) {
        val q = query.trim().lowercase()
        people
            .filter { p -> selected.none { it.id == p.id } }
            .filter { q.isBlank() || it.name.lowercase().contains(q) }
    }
    val canNext = selected.size >= 2

    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GrokCloseButton(onClick = onClose, colors = colors)
            Text(
                "New Group Chat",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .height(GrokChromeBtnSize)
                    .clip(PillShape)
                    .background(if (canNext) colors.textPrimary else colors.control)
                    .then(
                        if (!canNext) Modifier.border(1.dp, colors.controlBorder, PillShape)
                        else Modifier
                    )
                    .clickable(enabled = canNext) {
                        val id = db.addGroupSession(selected.map { it.id })
                        if (id > 0) onCreated(id)
                    }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Next",
                    color = if (canNext) colors.bg else colors.textPrimary,
                    fontSize = 16.sp,
                    fontFamily = GeneFontFamily
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (selected.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(GrokChromeBtnSize)
                    .clip(PillShape)
                    .background(colors.control)
                    .border(1.dp, colors.controlBorder, PillShape)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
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
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    "To: Search Bots",
                                    color = colors.textTertiary,
                                    fontSize = 17.sp,
                                    fontFamily = GeneFontFamily
                                )
                            }
                            inner()
                        }
                    }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(FieldShape)
                    .background(colors.control)
                    .border(1.dp, colors.controlBorder, FieldShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text("To:", color = colors.textSecondary, fontSize = 15.sp, fontFamily = GeneFontFamily)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selected.forEach { person ->
                        SelectedChip(
                            person = person,
                            onRemove = { selected = selected.filter { it.id != person.id } }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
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
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    "Add another",
                                    color = colors.textTertiary,
                                    fontSize = 17.sp,
                                    fontFamily = GeneFontFamily
                                )
                            }
                            inner()
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            items(available, key = { it.id }) { person ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = selected + person
                            query = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BlobAvatar(
                        config = personBlob(person.avatar, person.name),
                        size = 44.dp,
                        animated = false
                    )
                    Text(
                        person.name,
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedChip(person: Person, onRemove: () -> Unit) {
    val colors = rememberGeneColors(true)
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(PillShape)
            .background(colors.elevated)
            .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BlobAvatar(config = personBlob(person.avatar, person.name), size = 26.dp, animated = false)
        Text(person.name, color = colors.textPrimary, fontSize = 15.sp, fontFamily = GeneFontFamily)
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(
                    onClick = onRemove,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = "Remove",
                tint = colors.textTertiary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
