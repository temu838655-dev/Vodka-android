package com.vodka.android.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val VodkaColorScheme = darkColorScheme(
    primary = VodkaColors.Accent,
    onPrimary = VodkaColors.OnAccent,
    secondary = VodkaColors.Violet,
    onSecondary = VodkaColors.OnAccent,
    secondaryContainer = VodkaColors.AccentDim,
    onSecondaryContainer = VodkaColors.Accent,
    background = VodkaColors.Background,
    onBackground = VodkaColors.TextPrimary,
    surface = VodkaColors.Surface,
    onSurface = VodkaColors.TextPrimary,
    surfaceVariant = VodkaColors.SurfaceHigh,
    onSurfaceVariant = VodkaColors.TextSecondary,
    outline = VodkaColors.Outline,
    outlineVariant = VodkaColors.Outline,
    error = VodkaColors.Error,
    onError = VodkaColors.OnAccent,
)

private val VodkaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

/** Monospace style for technical values (IDs, extension names, hex). */
val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 17.sp,
)

@Composable
fun VodkaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VodkaColorScheme,
        typography = VodkaTypography,
        content = content,
    )
}
