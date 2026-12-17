package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.player.NoctyOverlayStateBridge
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Stable
private class AudioReactiveWaveState {
    var tick by mutableLongStateOf(0L)
    var phase: Float = 0f
    var energy: Float = 0f
    var bass: Float = 0f
    var lowMid: Float = 0f
    var highMid: Float = 0f
    var treble: Float = 0f
    var beatPulse: Float = 0f
    var lastFrameNanos: Long = 0L

    fun step(frameNanos: Long, isPlaying: Boolean): Boolean {
        val prev = lastFrameNanos
        lastFrameNanos = frameNanos
        val dt = if (prev == 0L) 0.016f else ((frameNanos - prev) / 1_000_000_000f).coerceIn(0.001f, 0.05f)

        val targetEnergy: Float
        val targetBass: Float
        val targetLowMid: Float
        val targetHighMid: Float
        val targetTreble: Float
        val targetBeat: Float

        if (isPlaying) {
            val ageMs = SystemClock.uptimeMillis() - NoctyOverlayStateBridge.liveAudioUpdatedAtMs
            if (NoctyOverlayStateBridge.liveAudioUpdatedAtMs > 0L && ageMs <= 320L) {
                targetEnergy = NoctyOverlayStateBridge.liveAudioEnergy
                targetBass = NoctyOverlayStateBridge.liveAudioBass
                targetLowMid = NoctyOverlayStateBridge.liveAudioLowMid
                targetHighMid = NoctyOverlayStateBridge.liveAudioHighMid
                targetTreble = NoctyOverlayStateBridge.liveAudioTreble
                targetBeat = NoctyOverlayStateBridge.liveAudioBeatPulse
            } else {
                // Smooth harmonic fallback when audio uses hardware offload
                val t = phase
                targetBass = (0.34f + 0.24f * abs(sin(t * 1.35f))).coerceIn(0f, 1f)
                targetLowMid = (0.30f + 0.26f * abs(sin(t * 1.95f + 0.8f))).coerceIn(0f, 1f)
                targetHighMid = (0.26f + 0.24f * abs(cos(t * 2.45f + 1.5f))).coerceIn(0f, 1f)
                targetTreble = (0.22f + 0.20f * abs(sin(t * 3.10f + 2.2f))).coerceIn(0f, 1f)
                targetEnergy = (targetBass * 0.4f + targetLowMid * 0.35f + targetHighMid * 0.25f)
                targetBeat = (0.22f + 0.25f * abs(sin(t * 1.35f))).coerceIn(0f, 1f)
            }
        } else {
            targetEnergy = 0f
            targetBass = 0f
            targetLowMid = 0f
            targetHighMid = 0f
            targetTreble = 0f
            targetBeat = 0f
        }

        val attack = (dt * 18f).coerceIn(0.05f, 0.65f)
        val release = (dt * 7.5f).coerceIn(0.03f, 0.40f)

        energy += (targetEnergy - energy) * if (targetEnergy > energy) attack else release
        bass += (targetBass - bass) * if (targetBass > bass) attack else release
        lowMid += (targetLowMid - lowMid) * if (targetLowMid > lowMid) attack else release
        highMid += (targetHighMid - highMid) * if (targetHighMid > highMid) attack else release
        treble += (targetTreble - treble) * if (targetTreble > treble) attack else release
        beatPulse += (targetBeat - beatPulse) * if (targetBeat > beatPulse) attack else release

        if (isPlaying || energy > 0.01f) {
            phase = (phase + dt * (1.8f + energy * 3.2f)) % (200f * PI.toFloat())
        }

        tick = frameNanos
        return isPlaying || energy > 0.004f || bass > 0.004f || beatPulse > 0.004f
    }
}

/**
 * 60-120fps zero-recomposition Jetpack Compose Canvas that draws layered, real-time
 * audio-reactive ambient glow waves and halo bloom directly behind player cards.
 */
@Composable
fun AudioReactiveAmbientGlowWaves(
    primaryGlow: Color,
    secondaryGlow: Color,
    tertiaryGlow: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    intensity: Float = 1.0f,
    compactMode: Boolean = false
) {
    val animPrimary by animateColorAsState(
        targetValue = primaryGlow,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "wavePrimaryGlow"
    )
    val animSecondary by animateColorAsState(
        targetValue = secondaryGlow,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "waveSecondaryGlow"
    )
    val animTertiary by animateColorAsState(
        targetValue = tertiaryGlow,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "waveTertiaryGlow"
    )

    val waveState = remember { AudioReactiveWaveState() }
    val wavePaths = remember { Array(3) { Path() } }
    val fillPaths = remember { Array(3) { Path() } }

    LaunchedEffect(isPlaying) {
        waveState.lastFrameNanos = 0L
        var keepRunning = true
        while (keepRunning) {
            withInfiniteAnimationFrameNanos { frameNanos ->
                keepRunning = waveState.step(frameNanos, isPlaying)
            }
        }
    }

    Canvas(modifier = modifier) {
        // Subscribe strictly inside DrawScope to skip Composition & Layout passes at 60-120fps
        @Suppress("UNUSED_VARIABLE")
        val frameTick = waveState.tick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val e = (waveState.energy * intensity).coerceIn(0f, 1.35f)
        val b = (waveState.bass * intensity).coerceIn(0f, 1.35f)
        val lm = (waveState.lowMid * intensity).coerceIn(0f, 1.35f)
        val hm = (waveState.highMid * intensity).coerceIn(0f, 1.35f)
        val tr = (waveState.treble * intensity).coerceIn(0f, 1.35f)
        val beat = (waveState.beatPulse * intensity).coerceIn(0f, 1.35f)
        val ph = waveState.phase

        val baseGlowFloor = if (isPlaying) 0.16f else 0.08f
        val energyGain = max(e, b * 0.85f)
        val center = Offset(w * 0.5f, h * 0.5f)
        val minDim = kotlin.math.min(w, h)

        // 1. Central bass-reactive halo aura behind the player card
        val primaryHaloRadius = minDim * (0.56f + b * 0.24f + beat * 0.10f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animPrimary.copy(alpha = ((0.22f + b * 0.34f + beat * 0.14f) * intensity).coerceIn(0f, 0.72f)),
                    animSecondary.copy(alpha = ((0.10f + e * 0.16f) * intensity).coerceIn(0f, 0.42f)),
                    Color.Transparent
                ),
                center = Offset(
                    x = center.x + cos(ph * 0.65f) * w * 0.04f,
                    y = center.y + sin(ph * 0.52f) * h * 0.03f
                ),
                radius = primaryHaloRadius
            ),
            center = center,
            radius = primaryHaloRadius,
            blendMode = BlendMode.Screen
        )

        val secondaryHaloRadius = minDim * (0.48f + lm * 0.20f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animSecondary.copy(alpha = ((0.14f + lm * 0.26f) * intensity).coerceIn(0f, 0.56f)),
                    animTertiary.copy(alpha = ((0.06f + hm * 0.12f) * intensity).coerceIn(0f, 0.30f)),
                    Color.Transparent
                ),
                center = Offset(
                    x = center.x - sin(ph * 0.80f) * w * 0.06f,
                    y = center.y + cos(ph * 0.68f) * h * 0.04f
                ),
                radius = secondaryHaloRadius
            ),
            center = center,
            radius = secondaryHaloRadius,
            blendMode = BlendMode.Screen
        )

        // 2. Three layered audio-reactive sine/harmonic ambient glow waves behind the card
        val segments = if (compactMode) 28 else 40
        val yRatios = floatArrayOf(0.32f, 0.52f, 0.70f)
        val ampLevels = floatArrayOf(
            baseGlowFloor + b * 0.92f + beat * 0.22f,
            baseGlowFloor * 0.9f + lm * 0.84f + hm * 0.26f,
            baseGlowFloor * 0.8f + hm * 0.68f + tr * 0.42f
        )
        val freqs = floatArrayOf(1.65f, 2.25f, 2.95f)
        val waveColors = arrayOf(animPrimary, animSecondary, animTertiary)
        val bandEnergies = floatArrayOf(
            (b * 0.75f + energyGain * 0.35f).coerceIn(0f, 1.3f),
            (lm * 0.65f + hm * 0.40f).coerceIn(0f, 1.3f),
            (hm * 0.50f + tr * 0.60f).coerceIn(0f, 1.3f)
        )
        val speedMultipliers = floatArrayOf(1.0f, -1.32f, 1.72f)
        val maxWaveAmp = if (compactMode) h * 0.22f else h * 0.14f

        for (layer in 0 until 3) {
            val yRatio = yRatios[layer]
            val ampLevel = ampLevels[layer]
            val freq = freqs[layer]
            val waveColor = waveColors[layer]
            val strokePath = wavePaths[layer]
            val fillPath = fillPaths[layer]
            strokePath.reset()
            fillPath.reset()

            val baseY = h * yRatio
            val amplitude = maxWaveAmp * ampLevel.coerceIn(0.06f, 1.25f)
            val layerPhase = ph * speedMultipliers[layer] + layer * 1.4f
            val bandValue = bandEnergies[layer]

            var prevX = 0f
            var prevY = baseY
            for (step in 0..segments) {
                val u = step.toFloat() / segments.toFloat()
                val x = u * w
                // Window envelope feathers edges smoothly to 0 so glow waves never clip harshly
                val envelope = sin(u * PI.toFloat())
                val harmonic1 = sin(u * freq * 2f * PI.toFloat() + layerPhase)
                val harmonic2 = cos(u * (freq * 1.6f) * 2f * PI.toFloat() - layerPhase * 0.75f) * 0.45f
                val y = baseY + (harmonic1 + harmonic2) * amplitude * envelope

                if (step == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    val midX = (prevX + x) * 0.5f
                    val midY = (prevY + y) * 0.5f
                    strokePath.quadraticTo(prevX, prevY, midX, midY)
                    fillPath.quadraticTo(prevX, prevY, midX, midY)
                }
                prevX = x
                prevY = y
            }
            strokePath.lineTo(w, prevY)
            fillPath.lineTo(w, prevY)
            fillPath.lineTo(w, h)
            fillPath.close()

            val veilAlpha = ((0.06f + bandValue * 0.16f) * intensity).coerceIn(0f, 0.34f)
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        waveColor.copy(alpha = veilAlpha),
                        waveColor.copy(alpha = veilAlpha * 0.35f),
                        Color.Transparent
                    ),
                    startY = (baseY - amplitude).coerceAtLeast(0f),
                    endY = h
                ),
                blendMode = BlendMode.Screen
            )

            val outerWidthPx = ((if (compactMode) 10.dp else 24.dp).toPx()) * (0.75f + bandValue * 0.65f)
            val outerAlpha = ((0.14f + bandValue * 0.30f) * intensity).coerceIn(0f, 0.55f)
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        waveColor.copy(alpha = outerAlpha),
                        animSecondary.copy(alpha = outerAlpha * 0.9f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = outerWidthPx, cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )

            val coreWidthPx = ((if (compactMode) 1.6.dp else 2.6.dp).toPx()) * (0.85f + beat * 0.45f)
            val coreAlpha = ((0.22f + bandValue * 0.46f) * intensity).coerceIn(0f, 0.85f)
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = coreAlpha * 0.7f),
                        waveColor.copy(alpha = coreAlpha),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = coreWidthPx, cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
        }
    }
}

/**
 * Ultra-lightweight 4-bar live audio waveform rendered at 60-120fps in Jetpack Compose Canvas
 * with zero recompositions, reacting directly to NoctyOverlayStateBridge real-time audio bands.
 */
@Composable
fun LiveMiniWaveformBars(
    isPlaying: Boolean,
    barColor: Color = Color.White.copy(alpha = 0.88f),
    idleColor: Color = Color.White.copy(alpha = 0.42f),
    modifier: Modifier = Modifier
) {
    val waveState = remember { AudioReactiveWaveState() }

    LaunchedEffect(isPlaying) {
        waveState.lastFrameNanos = 0L
        var keepRunning = true
        while (keepRunning) {
            withInfiniteAnimationFrameNanos { frameNanos ->
                keepRunning = waveState.step(frameNanos, isPlaying)
            }
        }
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val frameTick = waveState.tick

        val barCount = 4
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val totalSlot = w / barCount
        val barWidth = (totalSlot * 0.46f).coerceIn(2.dp.toPx(), 4.dp.toPx())
        val gap = if (barCount > 1) (w - barWidth * barCount) / (barCount - 1) else 0f
        val ph = waveState.phase

        val bands = floatArrayOf(
            waveState.bass,
            waveState.lowMid,
            waveState.highMid,
            waveState.treble
        )
        val activeColor = if (isPlaying) barColor else idleColor

        for (i in 0 until barCount) {
            val factor = if (isPlaying || waveState.energy > 0.01f) {
                val band = bands[i]
                val ripple = 0.5f + 0.5f * sin(ph * (1.8f + i * 0.45f) + i * 1.15f)
                (0.24f + band * 0.56f + ripple * (0.14f + waveState.energy * 0.22f)).coerceIn(0.20f, 1.0f)
            } else {
                when (i) {
                    0 -> 0.28f
                    1 -> 0.42f
                    2 -> 0.34f
                    else -> 0.24f
                }
            }
            val barH = (h * factor).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val y = (h - barH) * 0.5f
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}
