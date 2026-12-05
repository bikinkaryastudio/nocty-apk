package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoctyDarkColorScheme = darkColorScheme(
    primary = NoctyPalette.LuminousFrost,
    onPrimary = NoctyPalette.OnLuminousFrost,
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = NoctyPalette.DarkTextPrimary,
    secondary = Color(0xFF8E8E93),
    onSecondary = NoctyPalette.OnLuminousFrost,
    secondaryContainer = NoctyPalette.DarkGlassCard,
    onSecondaryContainer = NoctyPalette.DarkTextPrimary,
    tertiary = Color(0xFFE5E5EA),
    background = NoctyPalette.DarkCanvas,
    onBackground = NoctyPalette.DarkTextPrimary,
    surface = Color(0xFF121319),
    onSurface = NoctyPalette.DarkTextPrimary,
    surfaceVariant = NoctyPalette.DarkGlassCard,
    onSurfaceVariant = NoctyPalette.DarkTextSecondary,
    outline = NoctyPalette.DarkGlassBorderMid,
    outlineVariant = Color(0x14FFFFFF),
    error = NoctyPalette.ErrorRose
)

private val NoctyLightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1C1E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E5EA),
    onPrimaryContainer = NoctyPalette.LightTextPrimary,
    secondary = Color(0xFF636366),
    onSecondary = Color.White,
    secondaryContainer = NoctyPalette.LightGlassCard,
    onSecondaryContainer = NoctyPalette.LightTextPrimary,
    tertiary = Color(0xFF3A3A3C),
    background = NoctyPalette.LightCanvas,
    onBackground = NoctyPalette.LightTextPrimary,
    surface = Color(0xFFEFF2F9),
    onSurface = NoctyPalette.LightTextPrimary,
    surfaceVariant = NoctyPalette.LightGlassCard,
    onSurfaceVariant = NoctyPalette.LightTextSecondary,
    outline = NoctyPalette.LightGlassBorderMid,
    outlineVariant = Color(0x0D0F172A),
    error = NoctyPalette.ErrorRose
)

private val DarkTokens = NoctyColorTokens(
    isDark = true,
    canvas = NoctyPalette.DarkCanvas,
    glassSurface = NoctyPalette.DarkGlassCard,
    glassSurfaceElevated = NoctyPalette.DarkGlassCardElevated,
    glassBorderTop = NoctyPalette.DarkGlassBorderTop,
    glassBorderMid = NoctyPalette.DarkGlassBorderMid,
    glassBorderBottom = NoctyPalette.DarkGlassBorderBottom,
    dockSurface = NoctyPalette.DarkDockSurface,
    lensFill = NoctyPalette.DarkLensFill,
    lensBorder = NoctyPalette.DarkLensBorder,
    textPrimary = NoctyPalette.DarkTextPrimary,
    textSecondary = NoctyPalette.DarkTextSecondary,
    textMuted = NoctyPalette.DarkTextMuted,
    accent = Color.White,
    onAccent = Color(0xFF07070A),
    pillBackground = Color(0x22FFFFFF)
)

private val LightTokens = NoctyColorTokens(
    isDark = false,
    canvas = NoctyPalette.LightCanvas,
    glassSurface = NoctyPalette.LightGlassCard,
    glassSurfaceElevated = NoctyPalette.LightGlassCardElevated,
    glassBorderTop = NoctyPalette.LightGlassBorderTop,
    glassBorderMid = NoctyPalette.LightGlassBorderMid,
    glassBorderBottom = NoctyPalette.LightGlassBorderBottom,
    dockSurface = NoctyPalette.LightDockSurface,
    lensFill = NoctyPalette.LightLensFill,
    lensBorder = NoctyPalette.LightLensBorder,
    textPrimary = NoctyPalette.LightTextPrimary,
    textSecondary = NoctyPalette.LightTextSecondary,
    textMuted = NoctyPalette.LightTextMuted,
    accent = Color(0xFF1C1C1E),
    onAccent = Color.White,
    pillBackground = Color(0x140F172A)
)

val LocalNoctyColors = staticCompositionLocalOf { DarkTokens }
val LocalGlassIntensity = staticCompositionLocalOf { 1.0f }
val LocalNoctyHapticsEnabled = staticCompositionLocalOf { true }

object NoctyTheme {
    val colors: NoctyColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalNoctyColors.current

    val glassIntensity: Float
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassIntensity.current

    val hapticsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalNoctyHapticsEnabled.current
}

private val NoctyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun NoctyTheme(
    themeMode: NoctyThemeMode = NoctyThemeMode.DARK,
    glassIntensity: Float = 1.0f,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        NoctyThemeMode.SYSTEM -> systemDark
        NoctyThemeMode.DARK -> true
        NoctyThemeMode.LIGHT -> false
    }
    val tokens = if (useDark) DarkTokens else LightTokens
    val colorScheme = if (useDark) NoctyDarkColorScheme else NoctyLightColorScheme

    CompositionLocalProvider(
        LocalNoctyColors provides tokens,
        LocalGlassIntensity provides glassIntensity.coerceIn(0.4f, 1.5f),
        LocalNoctyHapticsEnabled provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoctyTypography,
            shapes = NoctyShapes,
            content = content
        )
    }
}
