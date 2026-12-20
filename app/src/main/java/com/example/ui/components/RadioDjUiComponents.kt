package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RadioDjBroadcastState
import com.example.data.model.RadioDjVoiceStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.sin

/**
 * Clean iOS Inset Grouped dark liquid-glass settings card for NOCTY Radio:
 * - Row 1: Icon + "NOCTY Radio" + 1-line auto-mood subtitle + iOS Switch
 * - Row 2 (AnimatedVisibility when ON): "Suara Penyiar" + compact spring capsule Segmented Control ("Cowok | Cewek")
 */
@Composable
fun NoctyRadioSettingsCard(
    enabled: Boolean,
    voiceStyle: RadioDjVoiceStyle,
    isIndonesian: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectVoiceStyle: (RadioDjVoiceStyle) -> Unit,
    onTestVoice: (() -> Unit)? = null,
    isTestingVoice: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = if (colors.isDark) Color.White.copy(alpha = 0.06f) else colors.glassSurface
    val cardBorder = if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.glassBorderMid

    Surface(
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(0.5.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_nocty_radio_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: NOCTY Radio + Auto-mood subtitle + iOS Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clickable { onToggleEnabled(!enabled) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("settings_ai_radio_dj_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (enabled) Color(0xFF34C759).copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.07f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Radio,
                        contentDescription = null,
                        tint = if (enabled) Color(0xFF34C759) else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "NOCTY Radio",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isIndonesian) {
                            "Penyiar otomatis menyesuaikan mood lagu"
                        } else {
                            "Host auto-adapts to your current track mood"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                NoctyGlassSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            // Row 2: Suara Penyiar + Spring Capsule Segmented Control (Cowok | Cewek)
            AnimatedVisibility(
                visible = enabled,
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = if (colors.isDark) Color.White.copy(alpha = 0.10f) else colors.glassBorderMid.copy(alpha = 0.5f),
                        modifier = Modifier.padding(start = 60.dp, end = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isIndonesian) "Suara Penyiar" else "Host Voice",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )

                        RadioVoiceSegmentedCapsule(
                            selected = voiceStyle,
                            onSelect = onSelectVoiceStyle
                        )
                    }

                    if (onTestVoice != null) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = if (colors.isDark) Color.White.copy(alpha = 0.10f) else colors.glassBorderMid.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 60.dp, end = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isIndonesian) {
                                    "Uji kejernihan & volume penyiar"
                                } else {
                                    "Preview host voice & loudness"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            )

                            Surface(
                                shape = CircleShape,
                                color = if (colors.isDark) {
                                    Color.White.copy(alpha = 0.10f)
                                } else {
                                    Color.Black.copy(alpha = 0.06f)
                                },
                                border = BorderStroke(
                                    0.5.dp,
                                    if (colors.isDark) Color.White.copy(alpha = 0.18f) else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onTestVoice)
                                    .testTag("settings_radio_dj_test_voice_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isTestingVoice) {
                                        CircularProgressIndicator(
                                            strokeWidth = 1.8.dp,
                                            color = NoctyPalette.CyanPrism,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.VolumeUp,
                                            contentDescription = if (isIndonesian) "Tes Suara" else "Test Voice",
                                            tint = NoctyPalette.CyanPrism,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isTestingVoice) {
                                            if (isIndonesian) "Hentikan" else "Stop"
                                        } else {
                                            if (isIndonesian) "Tes Suara" else "Test Voice"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioVoiceSegmentedCapsule(
    selected: RadioDjVoiceStyle,
    onSelect: (RadioDjVoiceStyle) -> Unit
) {
    val colors = NoctyTheme.colors
    val options = RadioDjVoiceStyle.entries
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .width(152.dp)
            .height(34.dp)
            .clip(CircleShape)
            .background(
                if (colors.isDark) Color.White.copy(alpha = 0.07f)
                else Color.Black.copy(alpha = 0.06f)
            )
            .border(
                width = 0.5.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.glassBorderMid,
                shape = CircleShape
            )
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "radioVoiceSegmentOffset"
        )

        // Sliding liquid-glass indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    if (colors.isDark) Color.White.copy(alpha = 0.18f)
                    else Color.White.copy(alpha = 0.92f)
                )
                .border(
                    width = 0.5.dp,
                    color = if (colors.isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.08f),
                    shape = CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onSelect(option)
                        }
                        .testTag("settings_radio_dj_voice_${option.code}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.labelId,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass mini capsule shown above player controls while NOCTY Radio
 * is preparing or speaking, displaying a live audio waveform and clean subtitle text.
 */
@Composable
fun RadioDjLiveSubtitleCapsule(
    state: RadioDjBroadcastState,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onStopBroadcast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.isSpeaking || state.isLoading || !state.errorMessage.isNullOrBlank()
    val colors = NoctyTheme.colors
    val accent = if (state.isMiniPodcast) NoctyPalette.AuroraViolet else Color(0xFF40C8FF)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + expandVertically(tween(260)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(220)),
        modifier = modifier
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(20.dp),
            elevated = true,
            hazeState = hazeState,
            accentBorderColor = accent.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag("now_playing_radio_dj_live_capsule")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = accent
                            )
                        } else {
                            DjMiniWaveformBars(
                                active = state.isSpeaking,
                                accentColor = accent
                            )
                        }

                        IosEmojiText(
                            text = if (state.isMiniPodcast) {
                                if (isIndonesian) "🎙️ Mini Podcast Pribadi" else "🎙️ Personal Mini Podcast"
                            } else {
                                "📻 NOCTY Radio"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.sourceLabel.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = state.sourceLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable(onClick = onStopBroadcast)
                                .testTag("radio_dj_stop_broadcast_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isIndonesian) "Hentikan Penyiar" else "Stop DJ",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                val bodyText = when {
                    !state.errorMessage.isNullOrBlank() -> state.errorMessage
                    state.subtitleText.isNotBlank() -> state.subtitleText
                    state.isLoading -> if (isIndonesian) "Menyiapkan suara penyiar..." else "Preparing host broadcast..."
                    else -> ""
                }
                if (bodyText.isNotBlank()) {
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                            fontSize = 12.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = if (state.isMiniPodcast) 4 else 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("radio_dj_live_subtitle_text")
                    )
                }
            }
        }
    }
}

@Composable
private fun DjMiniWaveformBars(
    active: Boolean,
    accentColor: Color
) {
    val transition = rememberInfiniteTransition(label = "djWaveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "djWaveformPhase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "djWaveformPulse"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(16.dp)
    ) {
        for (i in 0 until 5) {
            val hFactor = if (active) {
                (0.28f + 0.72f * abs(sin(phase + i * 0.9f))).coerceIn(0.24f, 1.0f) * pulse
            } else {
                0.28f
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((15f * hFactor).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, Color.White.copy(alpha = 0.9f))
                        )
                    )
            )
        }
    }
}

/**
 * Glass pill controls for Now Playing:
 * - NOCTY Radio (ON / OFF) toggle
 * - Mini Podcast trigger button (20-40s personal recap)
 */
@Composable
fun RadioDjControlsCapsuleRow(
    aiRadioDjEnabled: Boolean,
    broadcastState: RadioDjBroadcastState,
    isIndonesian: Boolean,
    hazeState: HazeState?,
    onToggleAiRadioDj: () -> Unit,
    onTriggerMiniPodcast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val podcastActive = broadcastState.isMiniPodcast && (broadcastState.isSpeaking || broadcastState.isLoading)

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isLiveBroadcast = aiRadioDjEnabled && (broadcastState.isSpeaking || broadcastState.isLoading)
        val dotColor = when {
            isLiveBroadcast -> Color(0xFF34C759)
            aiRadioDjEnabled -> colors.textSecondary.copy(alpha = 0.50f)
            else -> colors.textSecondary.copy(alpha = 0.35f)
        }
        val statusLabel = when {
            isLiveBroadcast -> "NOCTY Radio • Live"
            aiRadioDjEnabled -> "NOCTY Radio • Standby"
            else -> "NOCTY Radio • OFF"
        }

        LiquidGlassSurface(
            shape = CircleShape,
            elevated = isLiveBroadcast,
            hazeState = hazeState,
            accentBorderColor = if (isLiveBroadcast) Color(0xFF34C759).copy(alpha = 0.65f) else null,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onToggleAiRadioDj)
                .testTag("now_playing_ai_dj_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = "NOCTY Radio",
                    tint = if (isLiveBroadcast) Color(0xFF34C759) else colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isLiveBroadcast) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = if (isLiveBroadcast) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        LiquidGlassSurface(
            shape = CircleShape,
            elevated = podcastActive,
            hazeState = hazeState,
            accentBorderColor = if (podcastActive) NoctyPalette.AuroraViolet.copy(alpha = 0.78f) else null,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onTriggerMiniPodcast)
                .testTag("now_playing_mini_podcast_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (podcastActive && broadcastState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = NoctyPalette.AuroraViolet
                    )
                } else {
                    Icon(
                        imageVector = if (podcastActive) Icons.Rounded.Podcasts else Icons.Rounded.Mic,
                        contentDescription = "Mini Podcast",
                        tint = if (podcastActive) NoctyPalette.AuroraViolet else colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IosEmojiText(
                    text = if (podcastActive) "🎙️ Stop Podcast" else "🎙️ Mini Podcast",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(1.dp))
            }
        }
    }
}
