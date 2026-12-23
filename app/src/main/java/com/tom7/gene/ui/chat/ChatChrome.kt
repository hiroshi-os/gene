package com.tom7.gene.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.KeyboardVoice
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily

private val InputShape = RoundedCornerShape(24.dp)

/** Multi-line bubble radius from reference screenshot (~22dp rounded rect). */
val ChatBubbleCorner = 22.dp
val ChatBubbleMultiLineShape = RoundedCornerShape(ChatBubbleCorner)
/** Single-line / short bubbles use a full pill. */
val ChatBubbleSingleLineShape = RoundedCornerShape(100.dp)

fun chatBubbleShape(lineCount: Int): RoundedCornerShape =
    if (lineCount <= 1) ChatBubbleSingleLineShape else ChatBubbleMultiLineShape

/**
 * Edge fades drawn into the list itself (not a separate overlay), so:
 * - messages dissolve under chrome / into the status bar
 * - scroll gestures still reach the list
 * - chrome buttons stay a sibling layer above the fade
 */
fun Modifier.chatEdgeFades(
    bg: Color,
    topHeight: Dp = 200.dp,
    bottomHeight: Dp = 180.dp
): Modifier = this.then(
    Modifier.drawWithContent {
        drawContent()
        val topPx = topHeight.toPx()
        val bottomPx = bottomHeight.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to bg,
                    0.22f to bg,
                    0.48f to bg.copy(alpha = 0.88f),
                    0.72f to bg.copy(alpha = 0.42f),
                    1.0f to Color.Transparent
                ),
                startY = 0f,
                endY = topPx
            ),
            size = Size(size.width, topPx)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.28f to bg.copy(alpha = 0.42f),
                    0.55f to bg.copy(alpha = 0.88f),
                    0.78f to bg,
                    1.0f to bg
                ),
                startY = size.height - bottomPx,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height - bottomPx),
            size = Size(size.width, bottomPx)
        )
    }
)

/**
 * Expandable multiline composer. Enter inserts a newline (does not send).
 * Send = white circle + black up arrow; idle = mic.
 */
@Composable
fun ChatExpandableComposer(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    colors: GeneColors,
    enabled: Boolean,
    sending: Boolean,
    listening: Boolean,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = value.text.isNotBlank() && !sending && enabled
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        leading()
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = GrokChromeBtnSize, max = 148.dp)
                .clip(InputShape)
                .background(colors.input)
                .border(1.dp, colors.controlBorder, InputShape)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled && !sending,
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily,
                    lineHeight = 24.sp
                ),
                cursorBrush = SolidColor(colors.textPrimary),
                singleLine = false,
                maxLines = 6,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Default
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.text.isEmpty()) {
                            androidx.compose.material3.Text(
                                placeholder,
                                color = colors.textTertiary,
                                fontSize = 17.sp,
                                fontFamily = GeneFontFamily,
                                maxLines = 1
                            )
                        }
                        inner()
                    }
                }
            )
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (canSend) Color.White else Color.Transparent)
                    .clickable(
                        enabled = !sending && enabled,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        if (canSend) onSend() else onVoice()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (canSend) Icons.Outlined.ArrowUpward else Icons.Outlined.KeyboardVoice,
                    contentDescription = if (canSend) "Send" else "Voice",
                    tint = when {
                        canSend -> Color.Black
                        listening -> colors.accent
                        else -> colors.textSecondary
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
