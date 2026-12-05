package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class NoctyThemeMode(val code: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromCode(code: String?): NoctyThemeMode =
            entries.firstOrNull { it.code == code } ?: DARK
    }
}

object NoctyPalette {
    // Clean Pitch Black & Light Canvases (no colored background blobs)
    val DarkCanvas = Color(0xFF000000)
    val LightCanvas = Color(0xFFF3F5FA)

    // True iOS 26 Dark Frosted Liquid Glass Surfaces: rgba(28, 28, 30, 0.65) + 1px rgba(255, 255, 255, 0.14)
    val DarkGlassCard = Color(0xA61C1C1E)         // rgba(28, 28, 30, 0.65)
    val DarkGlassCardElevated = Color(0xBF262629) // elevated dark frosted glass
    val DarkGlassBorderTop = Color(0x3DFFFFFF)    // subtle top specular edge
    val DarkGlassBorderMid = Color(0x24FFFFFF)    // rgba(255, 255, 255, 0.14)
    val DarkGlassBorderBottom = Color(0x1CFFFFFF) // thin crisp bottom border
    val DarkDockSurface = Color(0xA61C1C1E)       // rgba(28, 28, 30, 0.65)
    val DarkLensFill = Color(0x33FFFFFF)          // active lens capsule
    val DarkLensBorder = Color(0x4DFFFFFF)

    val LightGlassCard = Color(0xA6FFFFFF)      // ~65% translucent white glass
    val LightGlassCardElevated = Color(0xCCFFFFFF)
    val LightGlassBorderTop = Color(0xEBFFFFFF)
    val LightGlassBorderMid = Color(0x260F172A)
    val LightGlassBorderBottom = Color(0x1A0F172A)
    val LightDockSurface = Color(0xB8FFFFFF)
    val LightLensFill = Color(0xE6FFFFFF)
    val LightLensBorder = Color(0x400F172A)

    val DarkTextPrimary = Color(0xFFF8F9FC)
    val DarkTextSecondary = Color(0xB8EBEFF8)
    val DarkTextMuted = Color(0x78CBD5E1)

    val LightTextPrimary = Color(0xFF0E1118)
    val LightTextSecondary = Color(0xB8334155)
    val LightTextMuted = Color(0x8064748B)

    // Welcome Auth Gate Matte Canvas
    val LoginMatteSlate = Color(0xFF5E6063)
    val LoginVignetteEdge = Color(0xFF0B0C10)

    // iOS 26 / Dynamic Island / Airbuds Accents
    val TahoeBlue = Color(0xFF0A84FF)
    val SkyGlow = Color(0xFF7DD3FC)
    val PinkRefractive = Color(0xFFF472B6)
    val IndigoGlow = Color(0xFF7C9BFF)
    val AuroraViolet = Color(0xFFD988FF)
    val CyanPrism = Color(0xFF5CE1E6)
    val WarmAmberGlow = Color(0xFFFFB86C)
    val LimeVolt = Color(0xFFD4FF54)

    val LuminousFrost = Color(0xFFF4F6FB)
    val OnLuminousFrost = Color(0xFF0B0D14)
    val ErrorRose = Color(0xFFFF5E78)
    val SuccessMint = Color(0xFF34D399)
}

data class NoctyColorTokens(
    val isDark: Boolean,
    val canvas: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val glassBorderMid: Color,
    val glassBorderBottom: Color,
    val dockSurface: Color,
    val lensFill: Color,
    val lensBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val pillBackground: Color
)
