package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ManualMoodOverride
import com.example.data.model.SmartMoodContextState
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Interactive frosted glass pill displayed at the top of the Up Next queue drawer,
 * with inline expandable quick selector for locking mood manually or keeping Auto.
 */
@Composable
fun UpNextSmartMoodSection(
    moodState: SmartMoodContextState,
    isMoodRadioActive: Boolean,
    isRefreshingQueue: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectMood: (ManualMoodOverride) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val hazeState = LocalBackgroundHazeState.current
    val perfFlags = NoctyTheme.performanceFlags
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled

    val badgeText = if (isIndo) moodState.displayBadgeId else moodState.displayBadgeEn
    val reasonText = if (isIndo) moodState.reasonId else moodState.reasonEn
    val pillShape = RoundedCornerShape(22.dp)

    val supportsBlur = rememberSupportsAdaptiveBlur()
    val glassModifier = if (supportsBlur && hazeState != null && perfFlags.hazeGlass) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color(0x48FFFFFF),
                tint = HazeTint(Color(0x281B1E28)),
                blurRadius = 20.dp,
                noiseFactor = 0.02f
            )
        )
    } else {
        Modifier.background(Color.White.copy(alpha = 0.11f))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .then(glassModifier)
                .border(
                    width = 0.8.dp,
                    color = if (moodState.isLockedManually) {
                        NoctyPalette.CyanPrism.copy(alpha = 0.55f)
                    } else {
                        Color.White.copy(alpha = 0.24f)
                    },
                    shape = pillShape
                )
                .minimumInteractiveComponentSize()
                .clickable {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpanded()
                }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("up_next_mood_pill"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (moodState.isLockedManually) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NoctyPalette.CyanPrism,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (isMoodRadioActive) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NoctyPalette.CyanPrism.copy(alpha = 0.16f))
                                .border(0.5.dp, NoctyPalette.CyanPrism.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Radio ∞",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NoctyPalette.CyanPrism
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isRefreshingQueue || moodState.isRefreshingQueue) {
                        if (isIndo) "Menyesuaikan antrean lagu senada..." else "Adapting Up Next queue..."
                    } else {
                        reasonText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isRefreshingQueue || moodState.isRefreshingQueue) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = NoctyPalette.CyanPrism,
                    modifier = Modifier.size(16.dp)
                )
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (isIndo) "Pilih Mood" else "Choose Mood",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ManualMoodOverride.entries.forEach { option ->
                    val selected = moodState.overrideMode == option
                    val label = if (isIndo) option.labelId else option.labelEn
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.10f)
                            )
                            .border(
                                width = 0.6.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.24f),
                                shape = CircleShape
                            )
                            .clickable {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMood(option)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("up_next_mood_chip_${option.code}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "${option.emoji} $label",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.Black else Color.White,
                                maxLines = 1
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quick Mood Picker Modal Bottom Sheet opened when tapping the smart mood capsule
 * inside the In-App Top Header Pill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodQuickPickerSheet(
    moodState: SmartMoodContextState,
    onSelectMood: (ManualMoodOverride) -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF412141C) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NoctyPalette.CyanPrism,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (isIndo) "Konteks & Mood Pintar" else "Smart Context & Mood",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isIndo) moodState.displayBadgeId else moodState.displayBadgeEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = NoctyPalette.CyanPrism
                    )
                }
            }

            Text(
                text = if (isIndo) moodState.reasonId else moodState.reasonEn,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            ManualMoodOverride.entries.forEach { option ->
                val selected = moodState.overrideMode == option
                val title = if (isIndo) option.labelId else option.labelEn
                val desc = when (option) {
                    ManualMoodOverride.AUTO -> if (isIndo) {
                        "Deteksi otomatis dari waktu, sensor gerak, Bluetooth/Wi-Fi & pola skip"
                    } else {
                        "Auto-detect using time, motion sensors, Bluetooth/Wi-Fi & skip habits"
                    }
                    ManualMoodOverride.FOCUS -> if (isIndo) {
                        "Akustik hangat, indie santai & groove tenang untuk fokus kerja/belajar"
                    } else {
                        "Warm acoustic, chill indie & steady grooves for deep focus"
                    }
                    ManualMoodOverride.MELANCHOLIC -> if (isIndo) {
                        "Balada syahdu, R&B lembut & lagu malam penuh emosi"
                    } else {
                        "Intimate ballads, soft R&B & late-night emotional tracks"
                    }
                    ManualMoodOverride.ENERGETIC -> if (isIndo) {
                        "Lagu upbeat, sing-along & groove penuh tenaga"
                    } else {
                        "Upbeat hits, sing-along anthems & energetic grooves"
                    }
                    ManualMoodOverride.CHILL -> if (isIndo) {
                        "Santai sore, bedroom pop & neo-soul ringan"
                    } else {
                        "Laid-back bedroom pop, warm acoustic & smooth neo-soul"
                    }
                }

                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    elevated = selected,
                    accentBorderColor = if (selected) NoctyPalette.CyanPrism else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMood(option)
                            onDismiss()
                        }
                        .testTag("mood_picker_option_${option.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = option.emoji,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = NoctyPalette.CyanPrism,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
