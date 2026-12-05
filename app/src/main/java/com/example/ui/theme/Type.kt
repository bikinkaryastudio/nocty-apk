package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val IosDisplayFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.inter, FontWeight.ExtraBold)
)

/**
 * Native iOS 26 / SF Pro-aligned typography scale using local Inter `.ttf`.
 * - Screen Headers (`displayMedium`): 32.sp, ExtraBold (800), -0.9.sp tracking.
 * - NowPlaying Title (`headlineMedium`): 22.sp, Bold (700), -0.5.sp tracking.
 * - Artist / Secondary (`titleMedium` / `bodyLarge`): 15.sp, SemiBold (600).
 * - Durations & stats (`labelMedium`): 12.sp, SemiBold (600), `tnum` tabular figures.
 *
 * Strictly uses `.sp` (never `.em`) for all 15 Material 3 slots so `TextField` / `OutlinedTextField`
 * label interpolation (`lerp`) never throws `IllegalArgumentException: Cannot perform operation for Em and Sp`.
 */
val NoctyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.08f).sp
    ),
    displayMedium = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.90f).sp
    ),
    displaySmall = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.75f).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.65f).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.50f).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.40f).sp
    ),
    titleLarge = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.36f).sp
    ),
    titleMedium = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.25f).sp
    ),
    titleSmall = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.20f).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.20f).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.18f).sp
    ),
    bodySmall = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.15f).sp
    ),
    labelLarge = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.18f).sp,
        fontFeatureSettings = "tnum"
    ),
    // Tabular figures (`tnum`) for track durations, streaks, and stats
    labelMedium = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = (-0.20f).sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = IosDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = (-0.18f).sp,
        fontFeatureSettings = "tnum"
    )
)
