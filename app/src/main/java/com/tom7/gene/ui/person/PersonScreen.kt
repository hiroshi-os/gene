package com.tom7.gene.ui.person

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.Interaction
import com.tom7.gene.data.Person
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobCharacterPicker
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.GeneDropdownMenu
import com.tom7.gene.ui.common.GeneMenuItem
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokCard
import com.tom7.gene.ui.common.GrokCircleButton
import com.tom7.gene.ui.common.GrokHelpText
import com.tom7.gene.ui.common.GrokSectionLabel
import com.tom7.gene.ui.common.GrokSettingsRow
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.navigation.CHAT_TALK
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(GeneRadius.lg)
private val SheetShape = RoundedCornerShape(topStart = GeneRadius.xl, topEnd = GeneRadius.xl)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonScreen(
    person: Person,
    memories: List<Interaction>,
    dark: Boolean,
    context: Context,
    openCapture: Boolean = false,
    onOpenChat: (Long?, String) -> Unit,
    onAsk: () -> Unit,
    onSearch: () -> Unit,
    onCalendar: () -> Unit,
    onOpenGraph: () -> Unit,
    onMemory: (Long) -> Unit,
    onAllMemories: () -> Unit,
    onAllChats: () -> Unit,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    db: GeneDatabase
) {
    val colors = rememberGeneColors(dark)
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var blob by remember(person.id, person.avatar, person.name) {
        mutableStateOf(personBlob(person.avatar, person.name))
    }
    var nameText by remember(person.id, person.name) { mutableStateOf(person.name) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var instructionsOpen by remember { mutableStateOf(false) }
    var instructionsDraft by remember(person.id, person.summary) {
        mutableStateOf(person.summary.orEmpty())
    }
    var captureOpen by remember { mutableStateOf(openCapture) }
    var notifications by remember {
        mutableStateOf(
            context.getSharedPreferences("gene_settings", Context.MODE_PRIVATE)
                .getBoolean("notify_${person.id}", false)
        )
    }

    LaunchedEffect(openCapture) {
        if (openCapture) captureOpen = true
    }

    fun persistBlob(next: BlobConfig) {
        blob = next
        db.updatePersonAvatar(person.id, next.serialize())
        onChanged()
    }

    fun persistName() {
        if (nameText.isNotBlank() && nameText != person.name) {
            db.updatePersonName(person.id, nameText)
            onChanged()
        }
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
                start = 16.dp,
                end = 16.dp,
                top = 56.dp,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(8.dp))
                    BlobAvatar(config = blob, size = 88.dp, animated = true)
                    Spacer(Modifier.height(20.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CardShape)
                            .background(colors.surface)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        BasicTextField(
                            value = nameText,
                            onValueChange = { nameText = it },
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = 28.sp,
                                fontFamily = GeneFontFamily
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                Box {
                                    if (nameText.isEmpty()) {
                                        Text("Name", color = colors.textTertiary, fontSize = 28.sp, fontFamily = GeneFontFamily)
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }
            }

            item {
                GrokSectionLabel("Character", colors)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .padding(vertical = 12.dp)
                ) {
                    BlobCharacterPicker(
                        config = blob,
                        colors = colors,
                        onChange = { persistBlob(it) },
                        onReset = {
                            persistBlob(BlobConfig.defaultForName(nameText.ifBlank { person.name }))
                        }
                    )
                }
                GrokHelpText("How this mark looks everywhere", colors)
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .clickable { instructionsOpen = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Description,
                        null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        "Instructions",
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )
                    Icon(
                        Icons.Outlined.ChevronRight,
                        null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            item {
                GrokSectionLabel("Memories", colors)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                ) {
                    if (memories.isEmpty()) {
                        Text(
                            "No memories yet",
                            color = colors.textTertiary,
                            fontSize = 16.sp,
                            fontFamily = GeneFontFamily,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        memories.take(5).forEachIndexed { index, memory ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMemory(memory.id) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    memory.body,
                                    color = colors.textPrimary,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    fontFamily = GeneFontFamily,
                                    maxLines = 2
                                )
                            }
                            if (index < memories.take(5).lastIndex) {
                                HorizontalDivider(
                                    color = colors.divider,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 16.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAllMemories() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "See all",
                                color = colors.accent,
                                fontSize = 16.sp,
                                fontFamily = GeneFontFamily,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Outlined.ChevronRight, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { captureOpen = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.Add, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text(
                            " Add memory",
                            color = colors.accent,
                            fontSize = 16.sp,
                            fontFamily = GeneFontFamily
                        )
                    }
                }
            }

            item {
                GrokCard(colors = colors) {
                    GrokSettingsRow(
                        title = "Notifications",
                        colors = colors,
                        toggle = notifications,
                        onToggle = {
                            notifications = it
                            context.getSharedPreferences("gene_settings", Context.MODE_PRIVATE)
                                .edit().putBoolean("notify_${person.id}", it).apply()
                        }
                    )
                }
                GrokHelpText("Get notified when this finishes or needs input", colors)
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .clickable { onOpenChat(null, CHAT_TALK) }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Open chat",
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        fontFamily = GeneFontFamily
                    )
                }
            }
        }

        // Top chrome
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GrokBackButton(
                onClick = {
                    persistName()
                    onBack()
                },
                colors = colors
            )
            Box {
                GrokCircleButton(
                    onClick = { menuOpen = true },
                    colors = colors,
                    contentDescription = "More"
                ) {
                    Icon(Icons.Outlined.MoreHoriz, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
                GeneDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    colors = colors
                ) {
                    GeneMenuItem(
                        text = "Copy ID",
                        onClick = {
                            clipboard.setText(AnnotatedString(person.id.toString()))
                            menuOpen = false
                        },
                        colors = colors,
                        leadingIcon = Icons.Outlined.ContentCopy
                    )
                    GeneMenuItem(
                        text = "Delete",
                        onClick = {
                            menuOpen = false
                            showDelete = true
                        },
                        colors = colors,
                        leadingIcon = Icons.Outlined.DeleteOutline,
                        destructive = true
                    )
                }
            }
        }
    }

    if (instructionsOpen) {
        InstructionsSheet(
            draft = instructionsDraft,
            colors = colors,
            onDismiss = { instructionsOpen = false },
            onSave = { text ->
                instructionsDraft = text
                scope.launch {
                    db.saveSummary(person.id, text, person.summaryMemoryCount)
                    onChanged()
                }
                instructionsOpen = false
            }
        )
    }

    if (captureOpen) {
        ModalBottomSheet(
            onDismissRequest = { captureOpen = false },
            containerColor = colors.bg,
            shape = SheetShape
        ) {
            MemoryComposer(
                person = person,
                db = db,
                onSaved = {
                    captureOpen = false
                    onChanged()
                }
            )
        }
    }

    if (showDelete) {
        DeletePersonSheet(
            person = person,
            db = db,
            onDismiss = { showDelete = false },
            onDeleted = {
                showDelete = false
                onChanged()
                onBack()
            },
            colors = colors
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstructionsSheet(
    draft: String,
    colors: GeneColors,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(draft) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.bg,
        shape = SheetShape
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GrokBackButton(onClick = onDismiss, colors = colors)
                Text(
                    "Instructions",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    textAlign = TextAlign.Center
                )
                Text(
                    "Save",
                    color = if (colors.dark) androidx.compose.ui.graphics.Color(0xFF1C1C1E) else colors.textPrimary,
                    fontSize = 16.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier
                        .clip(RoundedCornerShape(GeneRadius.pill))
                        .background(androidx.compose.ui.graphics.Color(0xFFA0A0A0))
                        .clickable { onSave(text) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontFamily = GeneFontFamily
                ),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(CardShape)
                    .background(colors.surface)
                    .padding(16.dp),
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                "What this does",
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeletePersonSheet(
    person: Person,
    db: GeneDatabase,
    onDismiss: () -> Unit,
    onDeleted: () -> Unit,
    colors: GeneColors = rememberGeneColors(false)
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.bg,
        shape = SheetShape
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Delete ${person.name}?",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = GeneFontFamily
            )
            Text(
                "This removes chats and memories for this person.",
                color = colors.textSecondary,
                fontSize = 15.sp,
                fontFamily = GeneFontFamily
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Delete",
                color = colors.danger,
                fontSize = 17.sp,
                fontFamily = GeneFontFamily,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(colors.surface)
                    .clickable {
                        if (db.deletePerson(person.id)) onDeleted()
                    }
                    .padding(vertical = 16.dp)
            )
            Text(
                "Cancel",
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontFamily = GeneFontFamily,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(colors.surface)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 16.dp)
            )
        }
    }
}
