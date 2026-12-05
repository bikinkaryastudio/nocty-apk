package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.sin

/**
 * Style 1: Glass Frosted Card (NIKI Reference Style)
 * Large rounded translucent frosted glass card, square rounded album cover on left,
 * bold title + artist, animated waveform on right, clean progress bar with elapsed & remaining
 * timestamps below, and transport controls (`<<`, `||`, `>>`, plus AirPlay/Audio Output).
 */
@Composable
fun GlassFrostedLockScreenCard(
    title: String,
    artist: String,
    coverUrl: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isCompactPreview: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSkipNext: () -> Unit = {}
) {
    val safeDuration = durationMs.coerceAtLeast(1_000L)
    val remaining = (safeDuration - positionMs).coerceAtLeast(0L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape(if (isCompactPreview) 24.dp else 32.dp)
    val intensity = NoctyTheme.glassIntensity

    val blurMod = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color(0xA61C1C1E),
                tint = HazeTint(Color(0x9E1C1C1E)),
                blurRadius = (26f * intensity).dp,
                noiseFactor = 0.03f
            )
        )
    } else {
        Modifier.background(
            Brush.verticalGradient(
                listOf(Color(0xD825262B), Color(0xCC141418))
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(blurMod)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.12f))
                ),
                shape = cardShape
            )
            .padding(if (isCompactPreview) 14.dp else 18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompactPreview) 10.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NoctyCoverArt(
                    coverUrl = coverUrl,
                    contentDescription = title,
                    modifier = Modifier
                        .size(if (isCompactPreview) 44.dp else 58.dp)
                        .clip(RoundedCornerShape(if (isCompactPreview) 12.dp else 15.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = if (isCompactPreview) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = if (isCompactPreview) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedAudioWaveform(
                    isPlaying = isPlaying,
                    barColor = Color.White,
                    modifier = Modifier.size(
                        width = if (isCompactPreview) 22.dp else 28.dp,
                        height = if (isCompactPreview) 16.dp else 20.dp
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationMs(positionMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Text(
                        text = "-${formatDurationMs(remaining)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(if (isCompactPreview) 24.dp else 36.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactPreview) 12.dp else 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = if (isCompactPreview) Modifier.size(32.dp) else Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompactPreview) 22.dp else 30.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = if (isCompactPreview) Modifier.size(36.dp) else Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompactPreview) 28.dp else 36.dp)
                        )
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = if (isCompactPreview) Modifier.size(32.dp) else Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompactPreview) 22.dp else 30.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = "Output Audio",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(if (isCompactPreview) 18.dp else 22.dp)
                )
            }
        }
    }
}

/**
 * Style 2: Full-Art Live Notification (The 1975 Reference Style)
 * Full-bleed album cover fills the entire card background with atmospheric scrim,
 * top-left output device pill ("Phone speaker"), bold title + artist, squiggly/wavy progress bar,
 * and transport controls (`Shuffle`, `|<`, `||`, `>|`, plus white circular Check/Like button).
 */
@Composable
fun FullArtLiveNotificationCard(
    title: String,
    artist: String,
    coverUrl: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    outputLabel: String = "Phone speaker",
    isLiked: Boolean = true,
    isCompactPreview: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onToggleLike: () -> Unit = {}
) {
    val safeDuration = durationMs.coerceAtLeast(1_000L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape(if (isCompactPreview) 24.dp else 30.dp)

    val waveTransition = rememberInfiniteTransition(label = "squiggly")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "squigglyPhase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0xFF141519))
            .border(1.dp, Color.White.copy(alpha = 0.20f), cardShape)
    ) {
        // Full-bleed background album art
        NoctyCoverArt(
            coverUrl = coverUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        // Rich dark gradient scrim ensuring crisp legibility
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x70090A0D),
                        0.45f to Color(0x880B0C10),
                        1.0f to Color(0xDF07080B)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompactPreview) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactPreview) 10.dp else 14.dp)
        ) {
            // Top-left Output Device Pill ("Phone speaker")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = outputLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = if (isCompactPreview) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = artist,
                    style = if (isCompactPreview) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Squiggly / wavy progress bar (Android Live Notification aesthetic)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactPreview) 14.dp else 18.dp)
            ) {
                val midY = size.height / 2f
                val activeX = (size.width * progress).coerceIn(6f, size.width)
                val amp = if (isPlaying) size.height * 0.24f else 0f
                val freq = 0.14f

                // Unplayed track
                drawLine(
                    color = Color.White.copy(alpha = 0.30f),
                    start = Offset(activeX, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Played squiggly path
                val path = Path().apply {
                    moveTo(0f, midY)
                    var x = 0f
                    while (x <= activeX) {
                        val y = midY + amp * sin(x * freq - wavePhase)
                        lineTo(x, y)
                        x += 4f
                    }
                }
                drawPath(
                    path = path,
                    color = Color.White,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Playhead thumb
                drawCircle(
                    color = Color.White,
                    radius = 4.5.dp.toPx(),
                    center = Offset(activeX, midY)
                )
            }

            // Bottom Controls: Shuffle | |< | || | >| | White Circle Check/Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(if (isCompactPreview) 17.dp else 21.dp)
                )

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = if (isCompactPreview) Modifier.size(30.dp) else Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompactPreview) 22.dp else 28.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(if (isCompactPreview) 12.dp else 16.dp),
                    color = Color.White.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(
                            width = if (isCompactPreview) 40.dp else 54.dp,
                            height = if (isCompactPreview) 32.dp else 44.dp
                        )
                        .clip(RoundedCornerShape(if (isCompactPreview) 12.dp else 16.dp))
                        .clickable(onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompactPreview) 20.dp else 26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = if (isCompactPreview) Modifier.size(30.dp) else Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompactPreview) 22.dp else 28.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(if (isCompactPreview) 26.dp else 34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLike)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Check else Icons.Rounded.Favorite,
                            contentDescription = "Like",
                            tint = Color.Black,
                            modifier = Modifier.size(if (isCompactPreview) 15.dp else 19.dp)
                        )
                    }
                }
            }
        }
    }
}
