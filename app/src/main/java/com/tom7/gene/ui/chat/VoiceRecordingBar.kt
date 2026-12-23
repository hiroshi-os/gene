package com.tom7.gene.ui.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.ui.common.GrokChromeBtnSize
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import kotlin.math.max
import kotlin.math.min

private val PillShape = RoundedCornerShape(100.dp)
private val StopPillWidth = 60.dp
private val SendPillWidth = 56.dp
private val WaveBarCount = 32
private val WaveBarWidth = 2.dp
private val WaveBarGap = 2.5.dp
private val StopSquareSize = 12.dp

/**
 * Dark Grok-style voice recording chrome: stop | timer + waveform | send.
 * Presentation-only — callers own [com.tom7.gene.data.AudioRecorder] and feed
 * [elapsedMs] / [amplitudes].
 */
@Composable
fun VoiceRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    colors: GeneColors,
    onStop: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor = colors.control
    val waveColor = colors.textTertiary

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Stop / discard
        Box(
            modifier = Modifier
                .height(GrokChromeBtnSize)
                .width(StopPillWidth)
                .clip(PillShape)
                .background(pillColor)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onStop
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(StopSquareSize)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        }

        // Timer + live waveform
        Row(
            modifier = Modifier
                .weight(1f)
                .height(GrokChromeBtnSize)
                .clip(PillShape)
                .background(pillColor)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = formatElapsed(elapsedMs),
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = GeneFontFamily,
                maxLines = 1
            )
            VoiceWaveform(
                amplitudes = amplitudes,
                barColor = waveColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
            )
        }

        // Send / accept
        Box(
            modifier = Modifier
                .height(GrokChromeBtnSize)
                .width(SendPillWidth)
                .clip(PillShape)
                .background(Color.White)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onSend
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ArrowUpward,
                contentDescription = "Send",
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun VoiceWaveform(
    amplitudes: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val samples = remember(amplitudes) {
        normalizeWaveSamples(amplitudes, WaveBarCount)
    }

    Canvas(modifier = modifier) {
        val count = samples.size
        if (count == 0) return@Canvas

        val gapPx = WaveBarGap.toPx()
        val barW = WaveBarWidth.toPx()
        val totalW = count * barW + (count - 1) * gapPx
        // Right-align so newest samples sit at the trailing edge as the list scrolls.
        val startX = max(0f, size.width - totalW)
        val midY = size.height / 2f
        val minH = size.height * 0.12f
        val maxH = size.height

        samples.forEachIndexed { i, amp ->
            val h = minH + (maxH - minH) * amp.coerceIn(0f, 1f)
            val x = startX + i * (barW + gapPx)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/** Formats milliseconds as m:ss (e.g. 0:04, 1:05). */
fun formatElapsed(elapsedMs: Long): String {
    val totalSec = max(0L, elapsedMs) / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${s.toString().padStart(2, '0')}"
}

/**
 * Takes the most recent [count] samples (padding with silence on the left),
 * clamped to 0..1. Empty input yields a flat idle waveform.
 */
private fun normalizeWaveSamples(amplitudes: List<Float>, count: Int): List<Float> {
    if (count <= 0) return emptyList()
    if (amplitudes.isEmpty()) {
        return List(count) { 0.08f }
    }
    val take = min(count, amplitudes.size)
    val recent = amplitudes.takeLast(take)
    val pad = count - recent.size
    return buildList(count) {
        repeat(pad) { add(0.08f) }
        recent.forEach { add(it.coerceIn(0f, 1f).let { v -> max(0.08f, v) }) }
    }
}
