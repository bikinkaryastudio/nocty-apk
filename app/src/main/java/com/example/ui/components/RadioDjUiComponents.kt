package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.sin

/**
 * Floating Liquid Glass mini capsule shown above player controls while NOCTY AI Radio DJ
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
                                if (isIndonesian) "📻 Penyiar AI Radio DJ" else "📻 AI Radio DJ Live"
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
 * - AI Radio DJ (ON / OFF) toggle
 * - 🎙️ Mini Podcast trigger button (20-40s personal recap)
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
        LiquidGlassSurface(
            shape = CircleShape,
            elevated = aiRadioDjEnabled,
            hazeState = hazeState,
            accentBorderColor = if (aiRadioDjEnabled) Color(0xFF34C759).copy(alpha = 0.60f) else null,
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
                        .background(
                            if (aiRadioDjEnabled) Color(0xFF34C759) else colors.textSecondary.copy(alpha = 0.45f)
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = "AI Radio DJ",
                    tint = if (aiRadioDjEnabled) colors.textPrimary else colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (aiRadioDjEnabled) "AI Radio DJ • ON" else "AI Radio DJ • OFF",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (aiRadioDjEnabled) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = if (aiRadioDjEnabled) colors.textPrimary else colors.textSecondary,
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
                        contentDescription = if (isIndonesian) "Mini Podcast" else "Mini Podcast",
                        tint = if (podcastActive) NoctyPalette.AuroraViolet else colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IosEmojiText(
                    text = if (podcastActive) {
                        if (isIndonesian) "🎙️ Stop Podcast" else "🎙️ Stop Podcast"
                    } else {
                        "🎙️ Mini Podcast"
                    },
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
