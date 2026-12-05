package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val NoctyFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

val PlusJakartaSansFontFamily = NoctyFontFamily

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.inter, FontWeight.ExtraBold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

/**
 * Locked Apple iOS 26 / NOCTY typography using distinct static `.ttf` weights
 * (`Regular` 400, `Medium` 500, `SemiBold` 600, `Bold` 700, `ExtraBold` 800) across all 15 M3 slots.
 * Strictly uses `.sp` (never `.em`) so `TextField` label interpolation never crashes.
 */
val NoctyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.0f).sp
    ),
    // Screen Headers & Greetings (30.sp, ExtraBold 800, -0.8.sp)
    displayMedium = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.80f).sp
    ),
    displaySmall = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.70f).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.60f).sp
    ),
    // Now Playing Track Title
    headlineMedium = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.50f).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.40f).sp
    ),
    titleLarge = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.36f).sp
    ),
    // Song Card & Primary List Titles (Bold 700)
    titleMedium = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.25f).sp
    ),
    titleSmall = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.20f).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.20f).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.18f).sp
    ),
    bodySmall = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.15f).sp
    ),
    labelLarge = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.18f).sp,
        fontFeatureSettings = "tnum"
    ),
    // Track Durations, Counts & Tabular Figures
    labelMedium = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = (-0.20f).sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = NoctyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = (-0.15f).sp,
        fontFeatureSettings = "tnum"
    )
)
