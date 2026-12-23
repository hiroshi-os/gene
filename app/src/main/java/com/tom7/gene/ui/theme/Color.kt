package com.tom7.gene.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

// ─── Legacy aliases (compat) ──────────────────────────────────────────────────
val GeneBlack = Color(0xFF000000)
val GeneWhite = Color(0xFFFFFFFF)
val GeneGray = Color(0xFF8E8E93)
val GeneMutedGray = Color(0xFF636366)
val GeneDarkOutline = Color(0xFF2C2C2E)
val GeneLightOutline = Color(0xFFE5E5EA)

// ─── Grokbot Design System — Dark (matched to screenshots) ───────────────────
val GrokBg = Color(0xFF121212)
/** Controls / surfaces — tiny bump vs pure #1C for contrast on bg. */
val GrokSurface = Color(0xFF202020)
val GrokElevated = Color(0xFF323232)
val GrokBubbleAi = Color(0xFF202020)
val GrokBubbleUser = Color(0xFF4A4A4A)
val GrokInput = Color(0xFF202020)
val GrokControl = Color(0xFF202020)
val GrokControlBorder = Color(0xFF343434)
val GrokTextPrimary = Color(0xFFFFFFFF)
val GrokTextSecondary = Color(0xFF8A8A8A)
val GrokTextTertiary = Color(0xFF6B6B6B)
val GrokDivider = Color(0xFF343434)
val GrokAccent = Color(0xFF3388FF)
val GrokDanger = Color(0xFFE07070)
val GrokToggleTrackOn = Color(0xFFFFFFFF)
val GrokToggleThumbOn = Color(0xFF000000)
val GrokToggleTrackOff = Color(0xFF3A3A3C)
val GrokToggleThumbOff = Color(0xFFFFFFFF)
val GrokTabActive = Color(0xFF202020)
val GrokTabInactive = Color(0xFF202020)

// ─── Light variant (same language, inverted) ──────────────────────────────────
val GrokLightBg = Color(0xFFF2F2F7)
val GrokLightSurface = Color(0xFFFFFFFF)
val GrokLightElevated = Color(0xFFE5E5EA)
val GrokLightBubbleAi = Color(0xFFE5E5EA)
val GrokLightBubbleUser = Color(0xFFD1D1D6)
val GrokLightInput = Color(0xFFE5E5EA)
val GrokLightControl = Color(0xFFE5E5EA)
val GrokLightTextPrimary = Color(0xFF000000)
val GrokLightTextSecondary = Color(0xFF8E8E93)
val GrokLightTextTertiary = Color(0xFFAEAEB2)
val GrokLightDivider = Color(0xFFE5E5EA)

// Notion aliases kept so older call sites still compile
val NotionLightBg = GrokLightBg
val NotionLightSurface = GrokLightSurface
val NotionLightElevated = GrokLightElevated
val NotionLightFrosted = Color(0xE8FFFFFF)
val NotionLightPill = Color(0x14000000)
val NotionLightPillActive = Color(0xFF000000)
val NotionLightAvatar = Color(0xFFE5E5EA)
val NotionLightTextPrimary = GrokLightTextPrimary
val NotionLightTextSecondary = GrokLightTextSecondary
val NotionLightTextTertiary = GrokLightTextTertiary
val NotionLightDivider = GrokLightDivider
val NotionLightBorder = GrokLightDivider
val NotionLightHover = Color(0x0A000000)
val NotionLightShadow = Color(0x1A000000)

val NotionDarkBg = GrokBg
val NotionDarkSurface = GrokSurface
val NotionDarkElevated = GrokElevated
val NotionDarkFrosted = Color(0xE81C1C1E)
val NotionDarkPill = Color(0x14FFFFFF)
val NotionDarkPillActive = Color(0xFFFFFFFF)
val NotionDarkAvatar = GrokElevated
val NotionDarkTextPrimary = GrokTextPrimary
val NotionDarkTextSecondary = GrokTextSecondary
val NotionDarkTextTertiary = GrokTextTertiary
val NotionDarkDivider = GrokDivider
val NotionDarkBorder = GrokDivider
val NotionDarkHover = Color(0x14FFFFFF)
val NotionDarkShadow = Color(0x66000000)

val NotionBlue = GrokAccent
val NotionBlueDark = GrokAccent
val NotionRed = GrokDanger
val NotionRedDark = GrokDanger

val NotionPastelYellow = Color(0xFFFBF3DB)
val NotionPastelPink = Color(0xFFF5E0E9)
val NotionPastelPurple = Color(0xFFE8DEEE)
val NotionPastelBlue = Color(0xFFD3E5EF)
val NotionPastelGreen = Color(0xFFE2ECDC)
val NotionPastelOrange = Color(0xFFFADEC9)
val NotionPastelGray = Color(0xFFEBEBEA)

val NotionPastelYellowDark = Color(0xFF3D3B2F)
val NotionPastelPinkDark = Color(0xFF3D2F35)
val NotionPastelPurpleDark = Color(0xFF352F3D)
val NotionPastelBlueDark = Color(0xFF2F353D)
val NotionPastelGreenDark = Color(0xFF2F3D32)
val NotionPastelOrangeDark = Color(0xFF3D322F)
val NotionPastelGrayDark = Color(0xFF2F2F2F)

private val LightPastels = listOf(
    NotionPastelYellow, NotionPastelPink, NotionPastelPurple,
    NotionPastelBlue, NotionPastelGreen, NotionPastelOrange, NotionPastelGray
)
private val DarkPastels = listOf(
    NotionPastelYellowDark, NotionPastelPinkDark, NotionPastelPurpleDark,
    NotionPastelBlueDark, NotionPastelGreenDark, NotionPastelOrangeDark, NotionPastelGrayDark
)

/** Blob mark colors from Grokbot character picker. */
val BlobPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF8B5A2B),
    Color(0xFFE53935),
    Color(0xFFFF8A00),
    Color(0xFFFFD60A),
    Color(0xFF34C759),
    Color(0xFF00C7BE),
    Color(0xFF007AFF),
    Color(0xFFAF52DE),
    Color(0xFFFF2D55),
    Color(0xFF8E8E93),
    Color(0xFF636366),
)

@Immutable
data class GeneColors(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val elevated: Color,
    val frosted: Color,
    val pill: Color,
    val pillActive: Color,
    val avatar: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val border: Color,
    val hover: Color,
    val shadow: Color,
    val accent: Color,
    val danger: Color,
    val onPillActive: Color,
    val bubbleAi: Color = surface,
    val bubbleUser: Color = elevated,
    val input: Color = elevated,
    val control: Color = elevated,
    val controlBorder: Color = divider,
) {
    fun pastel(index: Int): Color {
        val list = if (dark) DarkPastels else LightPastels
        return list[kotlin.math.abs(index) % list.size]
    }
}

fun geneColors(dark: Boolean): GeneColors = if (dark) {
    GeneColors(
        dark = true,
        bg = GrokBg,
        surface = GrokSurface,
        elevated = GrokElevated,
        frosted = NotionDarkFrosted,
        pill = NotionDarkPill,
        pillActive = NotionDarkPillActive,
        avatar = NotionDarkAvatar,
        textPrimary = GrokTextPrimary,
        textSecondary = GrokTextSecondary,
        textTertiary = GrokTextTertiary,
        divider = GrokDivider,
        border = GrokControlBorder,
        hover = NotionDarkHover,
        shadow = NotionDarkShadow,
        accent = GrokAccent,
        danger = GrokDanger,
        onPillActive = Color(0xFF121212),
        bubbleAi = GrokBubbleAi,
        bubbleUser = GrokBubbleUser,
        input = GrokInput,
        control = GrokControl,
        controlBorder = GrokControlBorder,
    )
} else {
    GeneColors(
        dark = false,
        bg = GrokLightBg,
        surface = GrokLightSurface,
        elevated = GrokLightElevated,
        frosted = NotionLightFrosted,
        pill = NotionLightPill,
        pillActive = NotionLightPillActive,
        avatar = NotionLightAvatar,
        textPrimary = GrokLightTextPrimary,
        textSecondary = GrokLightTextSecondary,
        textTertiary = GrokLightTextTertiary,
        divider = GrokLightDivider,
        border = GrokLightDivider,
        hover = NotionLightHover,
        shadow = NotionLightShadow,
        accent = GrokAccent,
        danger = GrokDanger,
        onPillActive = Color.White,
        bubbleAi = GrokLightBubbleAi,
        bubbleUser = GrokLightBubbleUser,
        input = GrokLightInput,
        control = GrokLightControl,
        controlBorder = GrokLightDivider,
    )
}

@Composable
fun rememberGeneColors(dark: Boolean): GeneColors = remember(dark) { geneColors(dark) }
