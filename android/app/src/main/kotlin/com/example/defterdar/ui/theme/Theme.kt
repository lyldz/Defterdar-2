package com.example.defterdar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = primaryDark,
    primaryContainer = primaryContainerDark,
    secondary = secondaryDark,
    tertiary = tertiaryDark
)

private val LightColorScheme = lightColorScheme(
    primary = DefterdarColors.BrandNavy,
    onPrimary = Color.White,
    primaryContainer = DefterdarColors.BrandNavySoft,
    onPrimaryContainer = DefterdarColors.BrandNavy,
    secondary = DefterdarColors.Emerald,
    onSecondary = Color.White,
    secondaryContainer = DefterdarColors.EmeraldSoft,
    onSecondaryContainer = DefterdarColors.EmeraldDark,
    tertiary = DefterdarColors.Gold,
    onTertiary = Color.White,
    tertiaryContainer = DefterdarColors.GoldSoft,
    onTertiaryContainer = DefterdarColors.GoldDark,
    error = DefterdarColors.Coral,
    onError = Color.White,
    errorContainer = DefterdarColors.CoralSoft,
    onErrorContainer = DefterdarColors.CoralDark,
    background = DefterdarColors.CanvasBg,
    onBackground = DefterdarColors.InkPrimary,
    surface = DefterdarColors.SurfaceCard,
    onSurface = DefterdarColors.InkPrimary,
    surfaceVariant = DefterdarColors.SurfaceSubtle,
    onSurfaceVariant = DefterdarColors.InkSecondary,
    outline = DefterdarColors.BorderStrong,
    outlineVariant = DefterdarColors.BorderHairline
)

@Composable
fun DefterdarTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
