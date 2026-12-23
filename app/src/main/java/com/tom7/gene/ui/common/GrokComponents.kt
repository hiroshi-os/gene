package com.tom7.gene.ui.common

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.GrokToggleThumbOff
import com.tom7.gene.ui.theme.GrokToggleThumbOn
import com.tom7.gene.ui.theme.GrokToggleTrackOff
import com.tom7.gene.ui.theme.GrokToggleTrackOn

private val CardShape = RoundedCornerShape(20.dp)
private val PillShape = RoundedCornerShape(100.dp)

/** Shared chrome size — back button height drives other header buttons. */
val GrokChromeBtnSize: Dp = 46.dp
val GrokChromeIconSize: Dp = 28.dp

@Composable
fun GrokCircleButton(
    onClick: () -> Unit,
    colors: GeneColors,
    modifier: Modifier = Modifier,
    size: Dp = GrokChromeBtnSize,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.control)
            .border(1.dp, colors.controlBorder, CircleShape)
            .clickable(
                onClick = onClick,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GrokBackButton(onClick: () -> Unit, colors: GeneColors, modifier: Modifier = Modifier) {
    GrokCircleButton(
        onClick = onClick,
        colors = colors,
        modifier = modifier,
        size = GrokChromeBtnSize,
        contentDescription = "Back"
    ) {
        Icon(
            Icons.Outlined.ChevronLeft,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(GrokChromeIconSize)
        )
    }
}

@Composable
fun GrokCloseButton(onClick: () -> Unit, colors: GeneColors, modifier: Modifier = Modifier) {
    GrokCircleButton(onClick = onClick, colors = colors, modifier = modifier, size = GrokChromeBtnSize, contentDescription = "Close") {
        Icon(Icons.Outlined.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
    }
}

/** Slightly squarer chrome control (group header actions). */
@Composable
fun GrokSquareButton(
    onClick: () -> Unit,
    colors: GeneColors,
    modifier: Modifier = Modifier,
    size: Dp = GrokChromeBtnSize,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.control)
            .border(1.dp, colors.controlBorder, shape)
            .clickable(
                onClick = onClick,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GrokCard(
    colors: GeneColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface)
            .padding(horizontal = 16.dp),
        content = content
    )
}

@Composable
fun GrokSectionLabel(text: String, colors: GeneColors, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontFamily = GeneFontFamily,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
fun GrokToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = if (checked) GrokToggleTrackOn else GrokToggleTrackOff
    val thumbColor = if (checked) GrokToggleThumbOn else GrokToggleThumbOff
    val thumbOffset by animateDpAsState(if (checked) 22.dp else 2.dp, label = "toggle")

    Box(
        modifier = modifier
            .width(52.dp)
            .height(32.dp)
            .clip(PillShape)
            .background(trackColor)
            .clickable(
                onClick = { onCheckedChange(!checked) },
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            )
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .align(Alignment.CenterStart)
                .size(28.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun GrokSettingsRow(
    title: String,
    colors: GeneColors,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    toggle: Boolean? = null,
    onToggle: ((Boolean) -> Unit)? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    showDivider: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) Modifier.clickable(
                        onClick = onClick,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) else Modifier
                )
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (danger) colors.danger else colors.textPrimary,
                    fontSize = 17.sp,
                    fontFamily = GeneFontFamily
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = GeneFontFamily,
                        lineHeight = 18.sp
                    )
                }
            }
            if (value != null) {
                Text(
                    text = value,
                    color = colors.textSecondary,
                    fontSize = 16.sp,
                    fontFamily = GeneFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showChevron) Spacer(Modifier.width(4.dp))
            }
            if (toggle != null && onToggle != null) {
                GrokToggle(checked = toggle, onCheckedChange = onToggle)
            } else if (showChevron) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
        }
    }
}

/** Active person / session pill in chat header — matches Grokbot. */
@Composable
fun GrokChatTab(
    label: String,
    selected: Boolean,
    colors: GeneColors,
    blob: BlobConfig? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = colors.control
    val fg = if (selected) colors.textPrimary else colors.textTertiary
    Row(
        modifier = modifier
            .height(GrokChromeBtnSize)
            .clip(PillShape)
            .background(bg)
            .border(1.dp, colors.controlBorder, PillShape)
            .clickable(
                onClick = onClick,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (blob != null) {
            BlobAvatar(config = blob, size = 22.dp, animated = selected)
        }
        Text(
            text = label,
            color = fg,
            fontSize = 16.sp,
            fontFamily = GeneFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Compact Chat | Memory control replacing the monitor icon. */
@Composable
fun GrokModeToggle(
    chatSelected: Boolean,
    onSelectChat: () -> Unit,
    onSelectMemory: () -> Unit,
    colors: GeneColors,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(PillShape)
            .background(colors.control)
            .border(1.dp, colors.controlBorder, PillShape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeChip("Chat", chatSelected, colors, onSelectChat)
        ModeChip("Memory", !chatSelected, colors, onSelectMemory)
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    colors: GeneColors,
    onClick: () -> Unit
) {
    Text(
        text = label,
        color = if (selected) colors.textPrimary else colors.textTertiary,
        fontSize = 13.sp,
        fontFamily = GeneFontFamily,
        modifier = Modifier
            .clip(PillShape)
            .background(if (selected) colors.elevated else Color.Transparent)
            .clickable(
                onClick = onClick,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
fun GrokHelpText(text: String, colors: GeneColors, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontFamily = GeneFontFamily,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 8.dp)
    )
}

@Composable
fun RowScope.GrokSavePill(
    enabled: Boolean,
    colors: GeneColors,
    onClick: () -> Unit,
    label: String = "Save"
) {
    Text(
        text = label,
        color = if (enabled) Color(0xFF1C1C1E) else colors.textTertiary,
        fontSize = 16.sp,
        fontFamily = GeneFontFamily,
        modifier = Modifier
            .clip(PillShape)
            .background(if (enabled) Color(0xFFA0A0A0) else colors.control)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
