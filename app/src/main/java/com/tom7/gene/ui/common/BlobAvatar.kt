package com.tom7.gene.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.ui.theme.BlobPalette
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class BlobShape {
    Circle, Oval, Squircle, Pill, Triangle, Hexagon, Cloud, Teardrop
}

data class BlobConfig(
    val shape: BlobShape = BlobShape.Circle,
    val color: Color = Color(0xFFFF2D55),
    val eyeColor: Color = Color(0xFF111111)
) {
    fun serialize(): String = listOf(
        "blob",
        shape.name.lowercase(),
        colorToHex(color),
        colorToHex(eyeColor)
    ).joinToString(";")

    companion object {
        private fun colorToHex(c: Color): String {
            val a = (c.alpha * 255).toInt().coerceIn(0, 255)
            val r = (c.red * 255).toInt().coerceIn(0, 255)
            val g = (c.green * 255).toInt().coerceIn(0, 255)
            val b = (c.blue * 255).toInt().coerceIn(0, 255)
            return ((a shl 24) or (r shl 16) or (g shl 8) or b).toUInt().toString(16)
        }

        private fun hexToColor(hex: String): Color =
            Color(hex.toLongOrNull(16) ?: 0xFFFF2D55)

        fun deserialize(str: String?): BlobConfig {
            if (str.isNullOrBlank()) return BlobConfig()
            val parts = str.split(";")
            if (parts.firstOrNull() != "blob") {
                // Legacy memoji or unknown → stable hash color, circle
                val seed = str.hashCode()
                val palette = BlobPalette
                val color = palette[kotlin.math.abs(seed) % palette.size]
                return BlobConfig(
                    shape = BlobShape.Circle,
                    color = color,
                    eyeColor = if (isLight(color)) Color(0xFF111111) else Color(0xFFFFFFFF)
                )
            }
            return try {
                val shape = BlobShape.entries.firstOrNull {
                    it.name.equals(parts.getOrElse(1) { "circle" }, ignoreCase = true)
                } ?: BlobShape.Circle
                val body = hexToColor(parts.getOrElse(2) { "FFFF2D55" })
                val eyes = hexToColor(parts.getOrElse(3) { "FF111111" })
                BlobConfig(shape, body, eyes)
            } catch (_: Exception) {
                BlobConfig()
            }
        }

        fun defaultForName(name: String): BlobConfig {
            val idx = kotlin.math.abs(name.hashCode()) % BlobPalette.size
            val color = BlobPalette[idx]
            return BlobConfig(
                shape = BlobShape.Circle,
                color = color,
                eyeColor = if (isLight(color)) Color(0xFF111111) else Color(0xFFFFFFFF)
            )
        }

        private fun isLight(c: Color): Boolean =
            (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) > 0.65f
    }
}

val BlobShapes = BlobShape.entries.toList()

@Composable
fun BlobAvatar(
    config: BlobConfig,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    animated: Boolean = true
) {
    // Per-instance seeds so blinks / saccades never sync across avatars.
    val motionSeed = remember {
        kotlin.random.Random.nextFloat() * 10_000f + 17.29f
    }
    val blinkRng = remember {
        kotlin.random.Random((motionSeed * 1000f).toLong())
    }

    var elapsedMs by remember { mutableFloatStateOf(0f) }
    var blink by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(animated) {
        if (!animated) {
            blink = 1f
            return@LaunchedEffect
        }
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { frame ->
                elapsedMs = (frame - start).toFloat() + motionSeed
            }
        }
    }

    LaunchedEffect(animated, motionSeed) {
        if (!animated) {
            blink = 1f
            return@LaunchedEffect
        }
        // Stagger first blink so avatars don't all fire together.
        delay(blinkRng.nextLong(200L, 2_800L))
        while (true) {
            // Close ~80ms, open ~80ms (avatar-lab style blink pulse)
            val closeMs = 80
            val openMs = 80
            val t0 = withFrameMillis { it }
            while (true) {
                val p = ((withFrameMillis { it } - t0) / closeMs.toFloat()).coerceIn(0f, 1f)
                blink = (1f - p).coerceIn(0.08f, 1f)
                if (p >= 1f) break
            }
            val t1 = withFrameMillis { it }
            while (true) {
                val p = ((withFrameMillis { it } - t1) / openMs.toFloat()).coerceIn(0f, 1f)
                blink = (0.08f + (1f - 0.08f) * p).coerceIn(0.08f, 1f)
                if (p >= 1f) break
            }
            blink = 1f
            delay(blinkRng.nextLong(2_200L, 5_400L))
        }
    }

    // Micro-saccades (from bible-strong-avatar-lab ambientMotion): discrete look targets, not a sine wave.
    val saccadeX = if (animated) ambientSaccade(elapsedMs, axis = 0, seed = motionSeed) * 0.055f else 0f
    val saccadeY = if (animated) ambientSaccade(elapsedMs, axis = 1, seed = motionSeed) * 0.035f else 0f
    val driftY = if (animated) ambientSmoothNoise(elapsedMs, axis = 4, seed = motionSeed, interval = 3700f) * 0.018f else 0f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f * (1f + driftY)

        drawBlobShape(config.shape, config.color, cx, cy, w * 0.92f, h * 0.92f)

        val eyeW = w * 0.11f
        val eyeH = h * 0.18f * blink
        val spacing = w * 0.22f
        val eyeY = cy - h * 0.06f + saccadeY * h
        val leftX = cx - spacing / 2f + saccadeX * w
        val rightX = cx + spacing / 2f + saccadeX * w

        drawTiltedEye(leftX, eyeY, eyeW, eyeH, -12f, config.eyeColor)
        drawTiltedEye(rightX, eyeY, eyeW, eyeH, 12f, config.eyeColor)
    }
}

/** Hash noise in [-1, 1] — mirrors avatar-lab ambientMotion.hash */
private fun ambientHash(value: Float): Float {
    val raw = sin(value * 127.1f + 311.7f) * 43758.5453f
    return (raw - kotlin.math.floor(raw)) * 2f - 1f
}

private fun ambientSmoothstep(value: Float): Float = value * value * (3f - 2f * value)

/** Discrete look-at targets every ~1.1s with 140ms ease (avatar-lab saccade). */
private fun ambientSaccade(elapsedMs: Float, axis: Int, seed: Float): Float {
    if (elapsedMs <= 0f) return 0f
    val interval = 1100f
    val duration = 140f
    val step = kotlin.math.floor(elapsedMs / interval)
    val progress = (elapsedMs - step * interval) / duration
    val blend = ambientSmoothstep(progress.coerceAtMost(1f))
    val previous = if (step == 0f) 0f else ambientHash((step - 1f) * 2f + axis + seed)
    val next = ambientHash(step * 2f + axis + seed)
    return previous + (next - previous) * blend
}

private fun ambientSmoothNoise(elapsedMs: Float, axis: Int, seed: Float, interval: Float): Float {
    val progress = elapsedMs / interval
    val step = kotlin.math.floor(progress)
    val blend = ambientSmoothstep(progress - step)
    val previous = ambientHash(step * 3f + axis + seed)
    val next = ambientHash((step + 1f) * 3f + axis + seed)
    return previous + (next - previous) * blend
}

private fun DrawScope.drawTiltedEye(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    degrees: Float,
    color: Color
) {
    rotate(degrees, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - w / 2f, cy - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(w / 2f, w / 2f)
        )
    }
}

private fun DrawScope.drawBlobShape(
    shape: BlobShape,
    color: Color,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float
) {
    val left = cx - w / 2f
    val top = cy - h / 2f
    when (shape) {
        BlobShape.Circle -> drawOval(color, Offset(left, top), Size(w, h))
        BlobShape.Oval -> drawOval(color, Offset(left, top + h * 0.12f), Size(w, h * 0.76f))
        BlobShape.Squircle -> drawRoundRect(
            color, Offset(left + w * 0.06f, top + h * 0.06f), Size(w * 0.88f, h * 0.88f),
            CornerRadius(w * 0.28f, h * 0.28f)
        )
        BlobShape.Pill -> drawRoundRect(
            color, Offset(left, top + h * 0.22f), Size(w, h * 0.56f),
            CornerRadius(h * 0.28f, h * 0.28f)
        )
        BlobShape.Triangle -> {
            val path = Path().apply {
                moveTo(cx, top + h * 0.08f)
                lineTo(left + w * 0.08f, top + h * 0.92f)
                lineTo(left + w * 0.92f, top + h * 0.92f)
                close()
            }
            drawPath(path, color)
        }
        BlobShape.Hexagon -> {
            val path = Path()
            for (i in 0 until 6) {
                val a = (PI / 3.0 * i - PI / 6.0).toFloat()
                val x = cx + cos(a) * w * 0.46f
                val y = cy + sin(a) * h * 0.46f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
        BlobShape.Cloud -> {
            val path = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(left + w * 0.08f, cy - h * 0.18f, left + w * 0.48f, cy + h * 0.28f))
                addOval(androidx.compose.ui.geometry.Rect(cx - w * 0.22f, top + h * 0.12f, cx + w * 0.28f, cy + h * 0.18f))
                addOval(androidx.compose.ui.geometry.Rect(cx + w * 0.02f, cy - h * 0.2f, left + w * 0.92f, cy + h * 0.3f))
                addRoundRect(
                    RoundRect(
                        left + w * 0.1f, cy, left + w * 0.9f, top + h * 0.88f,
                        CornerRadius(w * 0.2f, h * 0.15f)
                    )
                )
            }
            drawPath(path, color)
        }
        BlobShape.Teardrop -> {
            val path = Path().apply {
                moveTo(cx, top + h * 0.05f)
                cubicTo(
                    left + w * 0.95f, top + h * 0.35f,
                    left + w * 0.95f, top + h * 0.75f,
                    cx, top + h * 0.92f
                )
                cubicTo(
                    left + w * 0.05f, top + h * 0.75f,
                    left + w * 0.05f, top + h * 0.35f,
                    cx, top + h * 0.05f
                )
                close()
            }
            drawPath(path, color)
        }
    }
}

@Composable
fun BlobCharacterPicker(
    config: BlobConfig,
    colors: GeneColors,
    onChange: (BlobConfig) -> Unit,
    onReset: () -> Unit = {},
    modifier: Modifier = Modifier,
    showReset: Boolean = true
) {
    val selectedRing = colors.textTertiary.copy(alpha = 0.7f)
    Column(modifier = modifier.fillMaxWidth()) {
        // Shapes — two rows of 4
        BlobShapes.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { shape ->
                    val selected = config.shape == shape
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .then(
                                if (selected) Modifier.border(1.5.dp, selectedRing, CircleShape)
                                else Modifier
                            )
                            .clickable {
                                onChange(config.copy(shape = shape))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BlobAvatar(
                            config = config.copy(shape = shape),
                            size = 40.dp,
                            animated = selected
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))

        BlobPalette.chunked(6).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { swatch ->
                    val selected = config.color == swatch
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .then(
                                if (selected) Modifier.border(1.5.dp, selectedRing, CircleShape)
                                else Modifier
                            )
                            .clickable {
                                val light = (swatch.red * 0.299f + swatch.green * 0.587f + swatch.blue * 0.114f) > 0.65f
                                onChange(
                                    config.copy(
                                        color = swatch,
                                        eyeColor = if (light) Color(0xFF111111) else Color(0xFFFFFFFF)
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.size(28.dp)) {
                            drawCircle(swatch)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (showReset) {
            TextButton(onClick = onReset) {
                Text(
                    "Reset to default",
                    color = colors.accent,
                    fontSize = 15.sp,
                    fontFamily = GeneFontFamily
                )
            }
        }
    }
}

fun personBlob(avatar: String?, name: String): BlobConfig =
    if (avatar.isNullOrBlank()) BlobConfig.defaultForName(name)
    else BlobConfig.deserialize(avatar)
