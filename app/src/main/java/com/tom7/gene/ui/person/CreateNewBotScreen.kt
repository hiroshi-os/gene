package com.tom7.gene.ui.person

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobCharacterPicker
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.BlobShape
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.common.GrokCloseButton
import com.tom7.gene.ui.theme.BlobPalette
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.rememberGeneColors

private val PillShape = RoundedCornerShape(100.dp)
private val FieldShape = RoundedCornerShape(20.dp)

private val DefaultCreateColor = BlobPalette[3] // orange
private val DefaultCreateBlob = BlobConfig(
    shape = BlobShape.Cloud,
    color = DefaultCreateColor,
    eyeColor = Color(0xFF111111)
)

@Composable
fun CreateNewBotScreen(
    db: GeneDatabase,
    onClose: () -> Unit,
    onCreated: (personId: Long) -> Unit
) {
    val colors = rememberGeneColors(true)
    var name by remember { mutableStateOf("") }
    var blob by remember { mutableStateOf(DefaultCreateBlob) }
    val focusManager = LocalFocusManager.current
    val canCreate = name.isNotBlank()

    fun create() {
        if (!canCreate) return
        focusManager.clearFocus()
        val id = db.addPerson(name.trim(), avatar = blob.serialize())
        if (id > 0) onCreated(id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            GrokCloseButton(onClick = onClose, colors = colors)
            Text(
                "Create New Bot",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontFamily = GeneFontFamily,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = GrokChromeBtnSize + 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))
            BlobAvatar(config = blob, size = 120.dp, animated = true)
            Spacer(Modifier.height(36.dp))

            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { create() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(FieldShape)
                    .background(colors.surface)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (name.isEmpty()) {
                            Text(
                                "Name your Bot",
                                color = colors.textTertiary,
                                fontSize = 17.sp,
                                fontFamily = GeneFontFamily,
                                textAlign = TextAlign.Center
                            )
                        }
                        inner()
                    }
                }
            )

            Spacer(Modifier.height(28.dp))
            BlobCharacterPicker(
                config = blob,
                colors = colors,
                onChange = { blob = it },
                showReset = false
            )
            Spacer(Modifier.height(16.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
                .height(GrokChromeBtnSize)
                .clip(PillShape)
                .background(if (canCreate) colors.textPrimary else colors.elevated)
                .then(
                    if (!canCreate) Modifier.border(1.dp, colors.controlBorder, PillShape)
                    else Modifier
                )
                .clickable(
                    enabled = canCreate,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { create() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Create",
                color = if (canCreate) Color(0xFF111111) else colors.textTertiary,
                fontSize = 17.sp,
                fontFamily = GeneFontFamily
            )
        }
    }
}
