package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

data class NoctyPerformanceFlags(
    val hazeGlass: Boolean = true,
    val glassRefraction: Boolean = true,
    val lyricsBlur: Boolean = true,
    val animatedAlbumArt: Boolean = false,
    val dynamicIslandMorph: Boolean = true,
    val highRefreshRate: Boolean = true,
    val realtimeSpectrum: Boolean = false,
    val studioParticles: Boolean = false,
    val automixVisuals: Boolean = true
)

val LocalNoctyColors = staticCompositionLocalOf { DarkTokens }
val LocalGlassIntensity = staticCompositionLocalOf { 1.0f }
val LocalNoctyHapticsEnabled = staticCompositionLocalOf { true }
val LocalNoctyPerformanceFlags = staticCompositionLocalOf { NoctyPerformanceFlags() }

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

    val performanceFlags: NoctyPerformanceFlags
        @Composable
        @ReadOnlyComposable
        get() = LocalNoctyPerformanceFlags.current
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
    performanceFlags: NoctyPerformanceFlags = NoctyPerformanceFlags(),
    dynamicPrimary: Color? = null,
    dynamicSecondary: Color? = null,
    dynamicTertiary: Color? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        NoctyThemeMode.SYSTEM -> systemDark
        NoctyThemeMode.DARK -> true
        NoctyThemeMode.LIGHT -> false
    }

    val targetPrimaryTint = dynamicPrimary?.takeIf { it.alpha > 0.05f }
    val targetSecondaryTint = dynamicSecondary?.takeIf { it.alpha > 0.05f }
    val targetTertiaryTint = dynamicTertiary?.takeIf { it.alpha > 0.05f }

    val animCanvas by animateColorAsState(
        targetValue = when {
            targetPrimaryTint == null -> if (useDark) NoctyPalette.DarkCanvas else NoctyPalette.LightCanvas
            useDark -> lerp(NoctyPalette.DarkCanvas, targetPrimaryTint, 0.14f)
            else -> lerp(NoctyPalette.LightCanvas, targetPrimaryTint, 0.10f)
        },
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "dynamicThemeCanvas"
    )
    val animAccent by animateColorAsState(
        targetValue = when {
            targetPrimaryTint == null -> if (useDark) Color.White else Color(0xFF1C1C1E)
            useDark -> lerp(Color.White, targetPrimaryTint, 0.35f)
            else -> lerp(Color(0xFF1C1C1E), targetPrimaryTint, 0.45f)
        },
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "dynamicThemeAccent"
    )
    val animSecondary by animateColorAsState(
        targetValue = when {
            targetSecondaryTint == null -> if (useDark) Color(0xFF8E8E93) else Color(0xFF636366)
            useDark -> lerp(Color(0xFF8E8E93), targetSecondaryTint, 0.45f)
            else -> lerp(Color(0xFF636366), targetSecondaryTint, 0.45f)
        },
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "dynamicThemeSecondary"
    )
    val animTertiary by animateColorAsState(
        targetValue = when {
            targetTertiaryTint == null -> if (useDark) Color(0xFFE5E5EA) else Color(0xFF3A3A3C)
            else -> targetTertiaryTint
        },
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "dynamicThemeTertiary"
    )

    val baseTokens = if (useDark) DarkTokens else LightTokens
    val tintedGlassSurface = if (targetPrimaryTint != null) {
        lerp(baseTokens.glassSurface, targetPrimaryTint, if (useDark) 0.08f else 0.06f)
    } else {
        baseTokens.glassSurface
    }
    val tokens = baseTokens.copy(
        canvas = animCanvas,
        glassSurface = tintedGlassSurface,
        accent = animAccent
    )

    val colorScheme = if (useDark) {
        NoctyDarkColorScheme.copy(
            primary = animAccent,
            secondary = animSecondary,
            tertiary = animTertiary,
            background = animCanvas,
            surface = lerp(Color(0xFF121319), targetPrimaryTint ?: Color(0xFF121319), if (targetPrimaryTint != null) 0.14f else 0f)
        )
    } else {
        NoctyLightColorScheme.copy(
            primary = animAccent,
            secondary = animSecondary,
            tertiary = animTertiary,
            background = animCanvas,
            surface = lerp(Color(0xFFEFF2F9), targetPrimaryTint ?: Color(0xFFEFF2F9), if (targetPrimaryTint != null) 0.10f else 0f)
        )
    }

    CompositionLocalProvider(
        LocalNoctyColors provides tokens,
        LocalGlassIntensity provides glassIntensity.coerceIn(0.4f, 1.5f),
        LocalNoctyHapticsEnabled provides hapticsEnabled,
        LocalNoctyPerformanceFlags provides performanceFlags
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoctyTypography,
            shapes = NoctyShapes,
            content = content
        )
    }
}
