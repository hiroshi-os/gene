package com.tom7.gene.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import com.tom7.gene.data.ChatSession
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Person
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.GeneDropdownMenu
import com.tom7.gene.ui.common.GeneMenuItem
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokChromeIconSize
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors

private val CardShape = RoundedCornerShape(22.dp)
private val PillShape = RoundedCornerShape(100.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    session: ChatSession,
    db: GeneDatabase,
    onBack: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    onDeleted: () -> Unit
) {
    val colors = rememberGeneColors(true)
    var tick by remember { mutableStateOf(0) }
    val members = remember(session.id, tick) { db.sessionMembers(session.id) }
    val routines = remember(session.id, tick) { db.groupRoutines(session.id) }
    var title by remember(session.id, tick) {
        mutableStateOf(
            db.session(session.id)?.title
                ?: members.joinToString(", ") { it.name }.ifBlank { "Group chat" }
        )
    }
    var favorite by remember(session.id) { mutableStateOf(session.favorite) }
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(title) }
    var addMemberOpen by remember { mutableStateOf(false) }
    var addRoutineOpen by remember { mutableStateOf(false) }
    var routineTitle by remember { mutableStateOf("") }

    val displayName = members.joinToString(", ") { it.name }.ifBlank { title }
    val blobs = members.take(3).map { personBlob(it.avatar, it.name) }
    val allPeople = remember(tick) { db.people().filter { !it.isSelf } }
    val candidates = allPeople.filter { p -> members.none { it.id == p.id } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 58.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            LargeOverlappingBlobs(blobs = blobs)
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .clip(PillShape)
                    .background(colors.control)
                    .border(1.dp, colors.controlBorder, PillShape)
                    .clickable {
                        renameText = title
                        renameOpen = true
                    }
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Text(
                    displayName,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(colors.surface)
            ) {
                members.forEachIndexed { index, person ->
                    MemberRow(
                        name = person.name,
                        blob = personBlob(person.avatar, person.name),
                        colors = colors,
                        onClick = { onOpenPerson(person.id) }
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { addMemberOpen = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        "Add member",
                        color = colors.accent,
                        fontSize = 17.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "Routines",
                color = colors.textTertiary,
                fontSize = 14.sp,
                fontFamily = GeneFontFamily,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(start = 4.dp, bottom = 10.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(colors.surface)
            ) {
                if (routines.isEmpty()) {
                    Text(
                        "No routines yet",
                        color = colors.textTertiary,
                        fontSize = 16.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                } else {
                    routines.forEachIndexed { index, routine ->
                        Text(
                            routine.title,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontFamily = GeneFontFamily,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        )
                        if (index < routines.lastIndex) {
                            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                        }
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            routineTitle = ""
                            addRoutineOpen = true
                        }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        "Add routine",
                        color = colors.accent,
                        fontSize = 17.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GrokBackButton(onClick = onBack, colors = colors)
            Box {
                GrokCircleButton(
                    onClick = { menuOpen = true },
                    colors = colors,
                    size = GrokChromeBtnSize,
                    contentDescription = "More"
                ) {
                    Icon(
                        Icons.Outlined.MoreHoriz,
                        null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(GrokChromeIconSize)
                    )
                }
                GeneDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    colors = colors
                ) {
                    GeneMenuItem(
                        text = if (favorite) "Unfavorite" else "Favorite",
                        onClick = {
                            favorite = !favorite
                            db.setSessionFavorite(session.id, favorite)
                            menuOpen = false
                        },
                        colors = colors,
                        leadingIcon = if (favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder
                    )
                    GeneMenuItem(
                        text = "Rename",
                        onClick = {
                            menuOpen = false
                            renameText = title
                            renameOpen = true
                        },
                        colors = colors,
                        leadingIcon = Icons.Outlined.Edit
                    )
                    GeneMenuItem(
                        text = "Delete group",
                        onClick = {
                            menuOpen = false
                            db.deleteSession(session.id)
                            onDeleted()
                        },
                        colors = colors,
                        leadingIcon = Icons.Outlined.DeleteOutline,
                        destructive = true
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
                Text("Rename group", color = colors.textPrimary, fontSize = 18.sp, fontFamily = GeneFontFamily)
                BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 17.sp, fontFamily = GeneFontFamily),
                    cursorBrush = SolidColor(colors.textPrimary),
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
                            title = renameText.take(60)
                            renameOpen = false
                            tick++
                        }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (addMemberOpen) {
        ModalBottomSheet(
            onDismissRequest = { addMemberOpen = false },
            containerColor = colors.surface
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    "Add member",
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                if (candidates.isEmpty()) {
                    Text(
                        "No more bots to add",
                        color = colors.textTertiary,
                        fontSize = 15.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    candidates.forEach { person ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    db.addSessionMember(session.id, person.id)
                                    addMemberOpen = false
                                    tick++
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BlobAvatar(config = personBlob(person.avatar, person.name), size = 36.dp, animated = false)
                            Text(person.name, color = colors.textPrimary, fontSize = 17.sp, fontFamily = GeneFontFamily)
                        }
                    }
                }
            }
        }
    }

    if (addRoutineOpen) {
        ModalBottomSheet(
            onDismissRequest = { addRoutineOpen = false },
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
                Text("New routine", color = colors.textPrimary, fontSize = 18.sp, fontFamily = GeneFontFamily)
                BasicTextField(
                    value = routineTitle,
                    onValueChange = { routineTitle = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 17.sp, fontFamily = GeneFontFamily),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.input)
                        .border(1.dp, colors.controlBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    decorationBox = { inner ->
                        Box {
                            if (routineTitle.isEmpty()) {
                                Text("Routine name", color = colors.textTertiary, fontSize = 17.sp, fontFamily = GeneFontFamily)
                            }
                            inner()
                        }
                    }
                )
                Text(
                    "Add",
                    color = if (routineTitle.isNotBlank()) colors.accent else colors.textTertiary,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier
                        .clickable(enabled = routineTitle.isNotBlank()) {
                            db.addGroupRoutine(session.id, routineTitle)
                            addRoutineOpen = false
                            tick++
                        }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MemberRow(
    name: String,
    blob: BlobConfig,
    colors: com.tom7.gene.ui.theme.GeneColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BlobAvatar(config = blob, size = 36.dp, animated = true)
        Text(
            name,
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontFamily = GeneFontFamily,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun LargeOverlappingBlobs(blobs: List<BlobConfig>) {
    if (blobs.isEmpty()) {
        Spacer(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(rememberGeneColors(true).elevated)
        )
        return
    }
    val size = 88.dp
    val overlap = 36.dp
    val width = size + overlap * (blobs.size - 1).coerceAtLeast(0)
    Box(
        modifier = Modifier.width(width).height(size),
        contentAlignment = Alignment.Center
    ) {
        blobs.forEachIndexed { i, blob ->
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = overlap * i)
            ) {
                BlobAvatar(config = blob, size = size, animated = i == blobs.lastIndex)
            }
        }
    }
}
