package com.tom7.gene.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val ColorWhite = Color.White

private val DarkColorScheme = darkColorScheme(
    background = GrokBg,
    surface = GrokSurface,
    primary = GrokTextPrimary,
    onBackground = GrokTextPrimary,
    onSurface = GrokTextPrimary,
    onPrimary = GrokBg,
    secondary = GrokAccent,
    onSecondary = ColorWhite,
    outline = GrokDivider,
    surfaceVariant = GrokElevated,
    onSurfaceVariant = GrokTextSecondary
)

private val LightColorScheme = lightColorScheme(
    background = GrokLightBg,
    surface = GrokLightSurface,
    primary = GrokLightTextPrimary,
    onBackground = GrokLightTextPrimary,
    onSurface = GrokLightTextPrimary,
    onPrimary = ColorWhite,
    secondary = GrokAccent,
    onSecondary = ColorWhite,
    outline = GrokLightDivider,
    surfaceVariant = GrokLightElevated,
    onSurfaceVariant = GrokLightTextSecondary
)

/** All weights Normal — size + color carry hierarchy. */
private fun geneTypography(dark: Boolean): Typography {
    val primary = if (dark) GrokTextPrimary else GrokLightTextPrimary
    val secondary = if (dark) GrokTextSecondary else GrokLightTextSecondary
    return Typography(
        displayLarge = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.4).sp,
            color = primary
        ),
        headlineLarge = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.3).sp,
            color = primary
        ),
        titleLarge = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.2).sp,
            color = primary
        ),
        titleMedium = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            color = primary
        ),
        titleSmall = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            color = primary
        ),
        bodyLarge = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            color = primary
        ),
        bodyMedium = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = primary
        ),
        bodySmall = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = secondary
        ),
        labelLarge = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            color = primary
        ),
        labelMedium = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = secondary
        ),
        labelSmall = TextStyle(
            fontFamily = GeneFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = secondary
        )
    )
}

@Composable
fun GeneTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = geneTypography(darkTheme),
        content = content
    )
}
