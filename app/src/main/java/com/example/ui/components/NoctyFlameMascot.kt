package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.example.R
import com.example.data.model.StreakTier
import com.example.data.model.StreakVisualMood
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FIRE_LOTTIE_WIDTH = 500f
private const val FIRE_LOTTIE_HEIGHT = 690f
private const val FIRE_LOTTIE_ASPECT = FIRE_LOTTIE_WIDTH / FIRE_LOTTIE_HEIGHT
private const val FIRE_BOX_SCALE = 0.88f

@Composable
fun NoctyFlameMascot(
    tier: StreakTier,
    mood: StreakVisualMood,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    interactive: Boolean = true,
    showBackgroundGlow: Boolean = true,
    onTapped: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val infiniteTransition = rememberInfiniteTransition(label = "nocty_flame_anim")

    var isBlinking by remember { mutableStateOf(false) }
    var isTapReacting by remember { mutableStateOf(false) }

    LaunchedEffect(mood) {
        if (mood == StreakVisualMood.EXTINGUISHED) {
            isBlinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay(3300L)
            isBlinking = true
            delay(130L)
            isBlinking = false
        }
    }

    val tapScale by animateFloatAsState(
        targetValue = if (isTapReacting) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "flame_tap_scale"
    )

    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flame_particles"
    )

    val auroraPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    val atRiskPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "at_risk_pulse"
    )

    val shiverPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "frozen_shiver"
    )

    // Animated aurora gradient colors (#38BDF8 -> #A855F7 -> #FB7185) for Tier 10
    val auroraStops = remember(auroraPhase, tier, mood) {
        val c1 = Color(0xFF38BDF8)
        val c2 = Color(0xFFA855F7)
        val c3 = Color(0xFFFB7185)
        fun sample(p: Float): Color {
            val t = ((p % 1f) + 1f) % 1f
            return when {
                t < 0.333f -> lerp(c1, c2, t / 0.333f)
                t < 0.666f -> lerp(c2, c3, (t - 0.333f) / 0.333f)
                else -> lerp(c3, c1, (t - 0.666f) / 0.334f)
            }
        }
        val a = sample(auroraPhase)
        val b = sample(auroraPhase + 0.333f)
        val c = sample(auroraPhase + 0.666f)
        if (mood == StreakVisualMood.AT_RISK) {
            Triple(
                lerp(a, Color(0xFF94A3B8), 0.45f),
                lerp(b, Color(0xFF94A3B8), 0.45f),
                lerp(c, Color(0xFF94A3B8), 0.45f)
            )
        } else {
            Triple(a, b, c)
        }
    }

    val auroraMainColor = if (tier == StreakTier.NOCTY_AURORA) auroraStops.first else tier.mainColor

    val effectiveOuterColor = when (mood) {
        StreakVisualMood.EXTINGUISHED -> Color(0xFF475569)
        StreakVisualMood.FROZEN -> Color(0xFF7DD3FC)
        StreakVisualMood.AT_RISK -> lerp(auroraMainColor, Color(0xFF94A3B8), 0.45f)
        StreakVisualMood.NORMAL -> auroraMainColor
    }
    val effectiveMidColor = when (mood) {
        StreakVisualMood.EXTINGUISHED -> Color(0xFF64748B)
        StreakVisualMood.FROZEN -> Color(0xFFBAE6FD)
        StreakVisualMood.AT_RISK -> lerp(tier.coreColor, auroraMainColor, 0.55f)
        StreakVisualMood.NORMAL -> lerp(auroraMainColor, tier.coreColor, 0.45f)
    }
    val effectiveCoreColor = when (mood) {
        StreakVisualMood.EXTINGUISHED -> Color(0xFF94A3B8)
        StreakVisualMood.FROZEN -> Color(0xFFE0F2FE)
        StreakVisualMood.AT_RISK -> lerp(tier.coreColor, Color(0xFFE2E8F0), 0.38f)
        StreakVisualMood.NORMAL -> tier.coreColor
    }

    // Multi-stop gradients preserving Fire.json's exact layer depth (3 stops outer/mid, 5 stops White Fire core)
    val isAuroraGradient =
        tier == StreakTier.NOCTY_AURORA && (mood == StreakVisualMood.NORMAL || mood == StreakVisualMood.AT_RISK)

    val outerFlameGradient = if (isAuroraGradient) {
        arrayOf(auroraStops.first.toArgb(), auroraStops.second.toArgb(), auroraStops.third.toArgb())
    } else {
        arrayOf(
            lerp(effectiveOuterColor, Color(0xFF09090B), 0.10f).toArgb(),
            effectiveOuterColor.toArgb(),
            lerp(effectiveOuterColor, effectiveCoreColor, 0.25f).toArgb()
        )
    }

    val midFlameGradient = if (isAuroraGradient) {
        arrayOf(auroraStops.second.toArgb(), auroraStops.third.toArgb(), auroraStops.first.toArgb())
    } else {
        arrayOf(
            lerp(effectiveOuterColor, Color(0xFF09090B), 0.14f).toArgb(),
            effectiveOuterColor.toArgb(),
            effectiveMidColor.toArgb()
        )
    }

    val backBellyGradient = if (isAuroraGradient) {
        arrayOf(auroraStops.third.toArgb(), auroraStops.second.toArgb(), auroraStops.first.toArgb())
    } else {
        arrayOf(
            lerp(effectiveOuterColor, effectiveMidColor, 0.35f).toArgb(),
            effectiveOuterColor.toArgb(),
            lerp(effectiveOuterColor, Color(0xFF09090B), 0.08f).toArgb()
        )
    }

    val sparkEmberGradient = if (isAuroraGradient) {
        arrayOf(auroraStops.first.toArgb(), auroraStops.third.toArgb(), Color.White.toArgb())
    } else {
        arrayOf(
            effectiveOuterColor.toArgb(),
            effectiveMidColor.toArgb(),
            effectiveCoreColor.toArgb()
        )
    }

    val whiteCoreGradient = if (isAuroraGradient) {
        arrayOf(
            lerp(auroraStops.first, Color.White, 0.68f).toArgb(),
            lerp(auroraStops.second, Color.White, 0.85f).toArgb(),
            Color.White.toArgb(),
            lerp(auroraStops.third, Color.White, 0.55f).toArgb(),
            auroraStops.second.toArgb()
        )
    } else {
        arrayOf(
            lerp(effectiveMidColor, effectiveCoreColor, 0.72f).toArgb(),
            lerp(effectiveMidColor, effectiveCoreColor, 0.90f).toArgb(),
            lerp(effectiveCoreColor, Color.White, 0.25f).toArgb(),
            lerp(effectiveOuterColor, effectiveCoreColor, 0.50f).toArgb(),
            effectiveOuterColor.toArgb()
        )
    }

    val shiverOffsetPx = if (mood == StreakVisualMood.FROZEN) {
        if (shiverPhase < 0.28f) sin(shiverPhase * 90f) * 2.5f else 0f
    } else 0f

    val activeScale = tapScale * (if (mood == StreakVisualMood.AT_RISK) atRiskPulse else 1f)

    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.nocty_fire))
    val dynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = whiteCoreGradient,
            keyPath = arrayOf("**", "White Fire ", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = midFlameGradient,
            keyPath = arrayOf("**", "Mid ", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = outerFlameGradient,
            keyPath = arrayOf("**", "Right ", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = outerFlameGradient,
            keyPath = arrayOf("**", "Flame ", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = backBellyGradient,
            keyPath = arrayOf("**", "Back", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = sparkEmberGradient,
            keyPath = arrayOf("**", "Indv. Flame 02", "**")
        ),
        rememberLottieDynamicProperty(
            property = LottieProperty.GRADIENT_COLOR,
            value = sparkEmberGradient,
            keyPath = arrayOf("**", "Indv. Flame 01", "**")
        )
    )

    val lottieSpeed = if (mood == StreakVisualMood.AT_RISK) 0.5f else 1.0f
    val isLottiePlaying = mood == StreakVisualMood.NORMAL || mood == StreakVisualMood.AT_RISK

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Nocty Streak Mascot ${tier.title}"
            }
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            isTapReacting = true
                            delay(1000L)
                            isTapReacting = false
                        }
                        onTapped?.invoke()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Aura Glow & Floating Ember Particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (showBackgroundGlow && mood != StreakVisualMood.EXTINGUISHED) {
                val glowPrimary = when (mood) {
                    StreakVisualMood.FROZEN -> Color(0xFF7DD3FC)
                    StreakVisualMood.AT_RISK -> tier.glowColor.copy(alpha = 0.45f)
                    else -> if (tier == StreakTier.NOCTY_AURORA) auroraMainColor else tier.glowColor
                }
                val glowSecondary = when (mood) {
                    StreakVisualMood.FROZEN -> Color(0xFFBAE6FD)
                    StreakVisualMood.AT_RISK -> null
                    else -> if (tier == StreakTier.NOCTY_AURORA) auroraStops.third else tier.secondaryGlowColor
                }

                val center = Offset(this.size.width * 0.5f, this.size.height * 0.58f)
                val radius = this.size.minDimension * 0.52f

                if (glowSecondary != null) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowSecondary.copy(alpha = 0.30f),
                                Color.Transparent
                            ),
                            center = center + Offset(-radius * 0.16f, -radius * 0.08f),
                            radius = radius * 0.95f
                        ),
                        radius = radius * 0.95f,
                        center = center + Offset(-radius * 0.16f, -radius * 0.08f)
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowPrimary.copy(alpha = if (mood == StreakVisualMood.AT_RISK) 0.22f else 0.42f),
                            glowPrimary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            if (mood == StreakVisualMood.NORMAL || mood == StreakVisualMood.AT_RISK) {
                val count = if (mood == StreakVisualMood.AT_RISK) 3 else 7
                val pAlphaBase = if (mood == StreakVisualMood.AT_RISK) 0.35f else 0.80f
                for (i in 0 until count) {
                    val offsetPhase = (particlePhase + i / count.toFloat()) % 1f
                    val xSeed = sin(i * 2.15f + 0.7f) * 0.28f
                    val px = this.size.width * (0.5f + xSeed + sin(offsetPhase * 2f * PI.toFloat() + i) * 0.04f)
                    val py = this.size.height * (0.84f - offsetPhase * 0.72f)
                    val particleAlpha = (sin(offsetPhase * PI.toFloat()).coerceAtLeast(0f)) * pAlphaBase
                    val dotRadius = this.size.minDimension * (0.013f + (i % 3) * 0.005f)
                    val pColor = if (i % 2 == 0) effectiveCoreColor else effectiveOuterColor
                    drawCircle(
                        color = pColor.copy(alpha = particleAlpha),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Layer 2: Original Fire.json Lottie Animation (500x690 preserved 100%, dynamically recolored)
        Box(
            modifier = Modifier
                .size(size * FIRE_BOX_SCALE)
                .graphicsLayer {
                    scaleX = activeScale
                    scaleY = activeScale
                    translationX = shiverOffsetPx
                    alpha = if (mood == StreakVisualMood.EXTINGUISHED) 0.36f else 1f
                },
            contentAlignment = Alignment.Center
        ) {
            if (composition != null) {
                LottieAnimation(
                    composition = composition,
                    isPlaying = isLottiePlaying,
                    iterations = LottieConstants.IterateForever,
                    speed = lottieSpeed,
                    dynamicProperties = dynamicProperties,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Layer 3: Compose Canvas Overlay aligned precisely to Fire.json's 500x690 rendered frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = activeScale
                    scaleY = activeScale
                    translationX = shiverOffsetPx
                }
        ) {
            val w = this.size.width
            val h = this.size.height
            val lottieBoxW = w * FIRE_BOX_SCALE
            val lottieBoxH = h * FIRE_BOX_SCALE
            val renderedH = minOf(lottieBoxH, lottieBoxW / FIRE_LOTTIE_ASPECT)
            val renderedW = renderedH * FIRE_LOTTIE_ASPECT
            val renderedLeft = (w - renderedW) * 0.5f
            val renderedTop = (h - renderedH) * 0.5f

            // In Fire.json (500x690): Rear belly is centered around (255, 489) -> (0.510, 0.708)
            val unit = renderedW
            val cx = renderedLeft + renderedW * 0.510f
            val cy = renderedTop + renderedH * 0.708f

            if (mood == StreakVisualMood.EXTINGUISHED) {
                drawExtinguishedSmoke(
                    cx = cx,
                    cy = renderedTop + renderedH * 0.27f,
                    w = renderedW,
                    h = renderedH,
                    phase = particlePhase
                )
            }

            if (mood != StreakVisualMood.EXTINGUISHED) {
                if (tier.tierNumber >= 3) {
                    drawLittleHands(
                        cx = cx,
                        cy = cy,
                        unit = unit,
                        tint = effectiveOuterColor,
                        wavePhase = particlePhase,
                        raised = isTapReacting
                    )
                }

                if (tier == StreakTier.ELECTRIC_VIOLET || tier == StreakTier.NOCTY_AURORA) {
                    drawOrbitRing(
                        cx = cx,
                        cy = cy - unit * 0.05f,
                        unit = unit,
                        ringColor = if (tier == StreakTier.NOCTY_AURORA) auroraMainColor else Color(0xFFC4B5FD),
                        phase = particlePhase
                    )
                }
            }

            drawMascotFace(
                cx = cx,
                cy = cy,
                unit = unit,
                mood = mood,
                tier = tier,
                isBlinking = isBlinking,
                isTapReacting = isTapReacting
            )

            if (mood != StreakVisualMood.EXTINGUISHED) {
                val crownBaseY = renderedTop + renderedH * 0.365f
                when (tier) {
                    StreakTier.SKY_PULSE -> drawMiniHeadphones(cx, cy, unit, Color(0xFF0284C7), Color(0xFFE0F2FE))
                    StreakTier.ELECTRIC_VIOLET -> drawMiniHeadphones(cx, cy, unit, Color(0xFF7C3AED), Color(0xFFEDE9FE))
                    StreakTier.CRIMSON_ECHO -> {
                        drawMiniHeadphones(cx, cy, unit, Color(0xFFE11D48), Color(0xFFFFE4E6))
                        drawFloatingStars(cx, cy, unit, Color(0xFFFDA4AF), particlePhase)
                    }
                    StreakTier.CYBER_CYAN -> {
                        drawCyberVisor(cx, cy, unit, particlePhase)
                    }
                    StreakTier.SOLAR_GOLD -> {
                        drawMiniCrown(cx, crownBaseY, unit, Color(0xFFFBBF24), Color(0xFFFEF3C7))
                        drawFloatingStars(cx, cy, unit, Color(0xFFFEF3C7), particlePhase)
                    }
                    StreakTier.OBSIDIAN_NOVA -> {
                        drawMiniCrown(cx, crownBaseY, unit, Color(0xFFF472B6), Color(0xFF818CF8))
                        drawFloatingStars(cx, cy, unit, Color(0xFFFBCFE8), particlePhase)
                    }
                    StreakTier.NOCTY_AURORA -> {
                        drawMiniCrown(cx, crownBaseY, unit, Color(0xFF38BDF8), Color(0xFFFB7185))
                        drawOrbitalSparkles(cx, cy, unit, particlePhase)
                    }
                    else -> Unit
                }
            }

            if (mood == StreakVisualMood.FROZEN) {
                drawFrozenIceCube(
                    cx = cx,
                    renderedTop = renderedTop,
                    renderedH = renderedH,
                    unit = unit,
                    phase = particlePhase
                )
            }
        }
    }
}

private fun DrawScope.drawMascotFace(
    cx: Float,
    cy: Float,
    unit: Float,
    mood: StreakVisualMood,
    tier: StreakTier,
    isBlinking: Boolean,
    isTapReacting: Boolean
) {
    val eyeSpacing = unit * 0.112f
    val eyeY = cy - unit * 0.025f
    val eyeR = unit * 0.036f
    val inkColor = Color(0xFF141118)

    // Tier 2+ Blush cheeks
    if (mood == StreakVisualMood.NORMAL && tier.tierNumber >= 2) {
        val blushColor = Color(0xFFFF7AA2).copy(alpha = 0.55f)
        drawOval(
            color = blushColor,
            topLeft = Offset(cx - eyeSpacing - unit * 0.070f, eyeY + unit * 0.034f),
            size = Size(unit * 0.068f, unit * 0.036f)
        )
        drawOval(
            color = blushColor,
            topLeft = Offset(cx + eyeSpacing + unit * 0.002f, eyeY + unit * 0.034f),
            size = Size(unit * 0.068f, unit * 0.036f)
        )
    }

    when (mood) {
        StreakVisualMood.EXTINGUISHED -> {
            val strokeW = unit * 0.022f
            drawLine(
                color = Color(0xFFE2E8F0).copy(alpha = 0.72f),
                start = Offset(cx - eyeSpacing - eyeR, eyeY),
                end = Offset(cx - eyeSpacing + eyeR, eyeY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFE2E8F0).copy(alpha = 0.72f),
                start = Offset(cx + eyeSpacing - eyeR, eyeY),
                end = Offset(cx + eyeSpacing + eyeR, eyeY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFE2E8F0).copy(alpha = 0.58f),
                start = Offset(cx - unit * 0.038f, cy + unit * 0.065f),
                end = Offset(cx + unit * 0.038f, cy + unit * 0.065f),
                strokeWidth = unit * 0.019f,
                cap = StrokeCap.Round
            )
        }

        StreakVisualMood.FROZEN -> {
            val sw = unit * 0.021f
            val leftEye = Path().apply {
                moveTo(cx - eyeSpacing - eyeR, eyeY - eyeR * 0.6f)
                lineTo(cx - eyeSpacing + eyeR * 0.7f, eyeY)
                lineTo(cx - eyeSpacing - eyeR, eyeY + eyeR * 0.6f)
            }
            val rightEye = Path().apply {
                moveTo(cx + eyeSpacing + eyeR, eyeY - eyeR * 0.6f)
                lineTo(cx + eyeSpacing - eyeR * 0.7f, eyeY)
                lineTo(cx + eyeSpacing + eyeR, eyeY + eyeR * 0.6f)
            }
            drawPath(leftEye, color = Color(0xFF0F172A), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(rightEye, color = Color(0xFF0F172A), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

            val shiverMouth = Path().apply {
                val my = cy + unit * 0.064f
                moveTo(cx - unit * 0.056f, my)
                lineTo(cx - unit * 0.028f, my - unit * 0.013f)
                lineTo(cx, my + unit * 0.013f)
                lineTo(cx + unit * 0.028f, my - unit * 0.013f)
                lineTo(cx + unit * 0.056f, my)
            }
            drawPath(shiverMouth, color = Color(0xFF0F172A), style = Stroke(unit * 0.019f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        StreakVisualMood.AT_RISK -> {
            drawLine(
                color = inkColor,
                start = Offset(cx - eyeSpacing - eyeR, eyeY - eyeR * 1.4f),
                end = Offset(cx - eyeSpacing + eyeR, eyeY - eyeR * 2.0f),
                strokeWidth = unit * 0.018f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = inkColor,
                start = Offset(cx + eyeSpacing - eyeR, eyeY - eyeR * 2.0f),
                end = Offset(cx + eyeSpacing + eyeR, eyeY - eyeR * 1.4f),
                strokeWidth = unit * 0.018f,
                cap = StrokeCap.Round
            )
            drawCircle(inkColor, radius = eyeR * 1.05f, center = Offset(cx - eyeSpacing, eyeY))
            drawCircle(inkColor, radius = eyeR * 1.05f, center = Offset(cx + eyeSpacing, eyeY))
            drawCircle(Color.White, radius = eyeR * 0.36f, center = Offset(cx - eyeSpacing - eyeR * 0.28f, eyeY - eyeR * 0.28f))
            drawCircle(Color.White, radius = eyeR * 0.36f, center = Offset(cx + eyeSpacing - eyeR * 0.28f, eyeY - eyeR * 0.28f))

            drawOval(
                color = inkColor,
                topLeft = Offset(cx - unit * 0.028f, cy + unit * 0.048f),
                size = Size(unit * 0.056f, unit * 0.046f),
                style = Stroke(width = unit * 0.019f)
            )

            // 1 small sweat drop near upper right brow
            val sx = cx + eyeSpacing + unit * 0.105f
            val sy = eyeY - unit * 0.105f
            val dropPath = Path().apply {
                moveTo(sx, sy)
                cubicTo(sx + unit * 0.028f, sy + unit * 0.040f, sx + unit * 0.028f, sy + unit * 0.070f, sx, sy + unit * 0.075f)
                cubicTo(sx - unit * 0.028f, sy + unit * 0.070f, sx - unit * 0.028f, sy + unit * 0.040f, sx, sy)
                close()
            }
            drawPath(dropPath, color = Color(0xFF38BDF8))
        }

        StreakVisualMood.NORMAL -> {
            if (isTapReacting) {
                val sw = unit * 0.022f
                val leftArc = Path().apply {
                    moveTo(cx - eyeSpacing - eyeR, eyeY + eyeR * 0.2f)
                    quadraticTo(cx - eyeSpacing, eyeY - eyeR * 1.1f, cx - eyeSpacing + eyeR, eyeY + eyeR * 0.2f)
                }
                val rightArc = Path().apply {
                    moveTo(cx + eyeSpacing - eyeR, eyeY + eyeR * 0.2f)
                    quadraticTo(cx + eyeSpacing, eyeY - eyeR * 1.1f, cx + eyeSpacing + eyeR, eyeY + eyeR * 0.2f)
                }
                drawPath(leftArc, color = inkColor, style = Stroke(sw, cap = StrokeCap.Round))
                drawPath(rightArc, color = inkColor, style = Stroke(sw, cap = StrokeCap.Round))

                drawOval(
                    color = inkColor,
                    topLeft = Offset(cx - unit * 0.032f, cy + unit * 0.045f),
                    size = Size(unit * 0.064f, unit * 0.054f)
                )
            } else if (isBlinking) {
                drawLine(
                    color = inkColor,
                    start = Offset(cx - eyeSpacing - eyeR, eyeY),
                    end = Offset(cx - eyeSpacing + eyeR, eyeY),
                    strokeWidth = unit * 0.021f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = inkColor,
                    start = Offset(cx + eyeSpacing - eyeR, eyeY),
                    end = Offset(cx + eyeSpacing + eyeR, eyeY),
                    strokeWidth = unit * 0.021f,
                    cap = StrokeCap.Round
                )
                val smile = Path().apply {
                    moveTo(cx - unit * 0.045f, cy + unit * 0.054f)
                    quadraticTo(cx, cy + unit * 0.092f, cx + unit * 0.045f, cy + unit * 0.054f)
                }
                drawPath(smile, color = inkColor, style = Stroke(unit * 0.020f, cap = StrokeCap.Round))
            } else {
                drawCircle(inkColor, radius = eyeR, center = Offset(cx - eyeSpacing, eyeY))
                drawCircle(inkColor, radius = eyeR, center = Offset(cx + eyeSpacing, eyeY))
                drawCircle(Color.White, radius = eyeR * 0.36f, center = Offset(cx - eyeSpacing - eyeR * 0.25f, eyeY - eyeR * 0.28f))
                drawCircle(Color.White, radius = eyeR * 0.36f, center = Offset(cx + eyeSpacing - eyeR * 0.25f, eyeY - eyeR * 0.28f))
                drawCircle(Color.White.copy(alpha = 0.75f), radius = eyeR * 0.16f, center = Offset(cx - eyeSpacing + eyeR * 0.28f, eyeY + eyeR * 0.25f))
                drawCircle(Color.White.copy(alpha = 0.75f), radius = eyeR * 0.16f, center = Offset(cx + eyeSpacing + eyeR * 0.28f, eyeY + eyeR * 0.25f))

                val smile = Path().apply {
                    moveTo(cx - unit * 0.048f, cy + unit * 0.052f)
                    quadraticTo(cx, cy + unit * 0.100f, cx + unit * 0.048f, cy + unit * 0.052f)
                }
                drawPath(smile, color = inkColor, style = Stroke(unit * 0.021f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawLittleHands(
    cx: Float,
    cy: Float,
    unit: Float,
    tint: Color,
    wavePhase: Float,
    raised: Boolean
) {
    val wave = sin(wavePhase * 2f * PI.toFloat()) * unit * 0.022f
    val lift = if (raised) -unit * 0.058f else 0f
    val strokeW = unit * 0.038f
    val handColor = lerp(tint, Color.White, 0.26f)

    val leftArm = Path().apply {
        moveTo(cx - unit * 0.30f, cy + unit * 0.05f)
        quadraticTo(
            cx - unit * 0.40f, cy + unit * 0.01f + lift,
            cx - unit * 0.44f, cy - unit * 0.07f + wave + lift
        )
    }
    val rightArm = Path().apply {
        moveTo(cx + unit * 0.30f, cy + unit * 0.05f)
        quadraticTo(
            cx + unit * 0.40f, cy + unit * 0.01f + lift,
            cx + unit * 0.44f, cy - unit * 0.07f - wave + lift
        )
    }
    drawPath(leftArm, color = handColor, style = Stroke(strokeW, cap = StrokeCap.Round))
    drawPath(rightArm, color = handColor, style = Stroke(strokeW, cap = StrokeCap.Round))
    drawCircle(handColor, radius = strokeW * 0.56f, center = Offset(cx - unit * 0.44f, cy - unit * 0.07f + wave + lift))
    drawCircle(handColor, radius = strokeW * 0.56f, center = Offset(cx + unit * 0.44f, cy - unit * 0.07f - wave + lift))
}

private fun DrawScope.drawMiniHeadphones(
    cx: Float,
    cy: Float,
    unit: Float,
    accent: Color,
    cushion: Color
) {
    val bandY = cy - unit * 0.085f
    val arch = Path().apply {
        moveTo(cx - unit * 0.305f, bandY + unit * 0.05f)
        cubicTo(
            cx - unit * 0.305f, bandY - unit * 0.27f,
            cx + unit * 0.305f, bandY - unit * 0.27f,
            cx + unit * 0.305f, bandY + unit * 0.05f
        )
    }
    drawPath(
        path = arch,
        color = Color(0xFF1E293B),
        style = Stroke(width = unit * 0.032f, cap = StrokeCap.Round)
    )
    drawPath(
        path = arch,
        color = accent.copy(alpha = 0.78f),
        style = Stroke(width = unit * 0.014f, cap = StrokeCap.Round)
    )

    val cupW = unit * 0.072f
    val cupH = unit * 0.145f
    // Left cup
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(cx - unit * 0.355f, bandY + unit * 0.006f),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(cupW * 0.45f, cupW * 0.45f)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(cx - unit * 0.342f, bandY + unit * 0.025f),
        size = Size(cupW * 0.65f, cupH * 0.72f),
        cornerRadius = CornerRadius(cupW * 0.35f, cupW * 0.35f)
    )
    // Right cup
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(cx + unit * 0.355f - cupW, bandY + unit * 0.006f),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(cupW * 0.45f, cupW * 0.45f)
    )
    drawRoundRect(
        color = cushion.copy(alpha = 0.85f),
        topLeft = Offset(cx + unit * 0.342f - cupW * 0.65f, bandY + unit * 0.025f),
        size = Size(cupW * 0.65f, cupH * 0.72f),
        cornerRadius = CornerRadius(cupW * 0.35f, cupW * 0.35f)
    )
}

private fun DrawScope.drawOrbitRing(
    cx: Float,
    cy: Float,
    unit: Float,
    ringColor: Color,
    phase: Float
) {
    rotate(degrees = -18f, pivot = Offset(cx, cy)) {
        drawOval(
            color = ringColor.copy(alpha = 0.54f),
            topLeft = Offset(cx - unit * 0.49f, cy - unit * 0.14f),
            size = Size(unit * 0.98f, unit * 0.28f),
            style = Stroke(width = unit * 0.015f)
        )
        val angle = phase * 2f * PI.toFloat()
        val ox = cx + cos(angle) * unit * 0.49f
        val oy = cy + sin(angle) * unit * 0.14f
        drawCircle(Color.White, radius = unit * 0.020f, center = Offset(ox, oy))
    }
}

private fun DrawScope.drawCyberVisor(cx: Float, cy: Float, unit: Float, phase: Float) {
    val eyeY = cy - unit * 0.025f
    val visorW = unit * 0.40f
    val visorH = unit * 0.108f
    val topLeft = Offset(cx - visorW * 0.5f, eyeY - visorH * 0.5f)
    drawRoundRect(
        color = Color(0xFF06B6D4).copy(alpha = 0.78f),
        topLeft = topLeft,
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(unit * 0.036f, unit * 0.036f)
    )
    drawRoundRect(
        color = Color(0xFFA5F3FC),
        topLeft = topLeft,
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(unit * 0.036f, unit * 0.036f),
        style = Stroke(width = unit * 0.014f)
    )
    val glintX = topLeft.x + ((phase * 1.4f) % 1f) * (visorW - unit * 0.06f)
    drawLine(
        color = Color.White.copy(alpha = 0.72f),
        start = Offset(glintX, topLeft.y + unit * 0.012f),
        end = Offset(glintX + unit * 0.045f, topLeft.y + visorH - unit * 0.012f),
        strokeWidth = unit * 0.017f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMiniCrown(
    cx: Float,
    baseY: Float,
    unit: Float,
    primary: Color,
    highlight: Color
) {
    val crownW = unit * 0.24f
    val crownH = unit * 0.135f
    val crown = Path().apply {
        moveTo(cx - crownW * 0.5f, baseY)
        lineTo(cx - crownW * 0.55f, baseY - crownH * 0.85f)
        lineTo(cx - crownW * 0.20f, baseY - crownH * 0.35f)
        lineTo(cx, baseY - crownH)
        lineTo(cx + crownW * 0.20f, baseY - crownH * 0.35f)
        lineTo(cx + crownW * 0.55f, baseY - crownH * 0.85f)
        lineTo(cx + crownW * 0.5f, baseY)
        close()
    }
    drawPath(
        path = crown,
        brush = Brush.linearGradient(
            colors = listOf(primary, highlight, primary),
            start = Offset(cx - crownW * 0.5f, baseY - crownH),
            end = Offset(cx + crownW * 0.5f, baseY)
        )
    )
    drawPath(
        path = crown,
        color = Color.White.copy(alpha = 0.6f),
        style = Stroke(width = unit * 0.010f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFloatingStars(
    cx: Float,
    cy: Float,
    unit: Float,
    starColor: Color,
    phase: Float
) {
    val bob = sin(phase * 2f * PI.toFloat()) * unit * 0.024f
    drawFourPointStar(Offset(cx - unit * 0.38f, cy - unit * 0.30f + bob), unit * 0.044f, starColor)
    drawFourPointStar(Offset(cx + unit * 0.38f, cy - unit * 0.33f - bob), unit * 0.040f, starColor)
}

private fun DrawScope.drawOrbitalSparkles(cx: Float, cy: Float, unit: Float, phase: Float) {
    val colors = listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFFB7185), Color.White)
    for (i in 0 until 4) {
        val angle = phase * 2f * PI.toFloat() + i * (PI.toFloat() / 2f)
        val rx = cx + cos(angle) * unit * 0.46f
        val ry = cy - unit * 0.08f + sin(angle) * unit * 0.34f
        drawFourPointStar(Offset(rx, ry), unit * 0.032f, colors[i % colors.size])
    }
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawFrozenIceCube(
    cx: Float,
    renderedTop: Float,
    renderedH: Float,
    unit: Float,
    phase: Float
) {
    val cubeW = unit * 0.92f
    val cubeH = renderedH * 0.72f
    val left = cx - cubeW * 0.5f
    val top = renderedTop + renderedH * 0.28f
    val corner = CornerRadius(unit * 0.14f, unit * 0.14f)

    // Translucent ice cube body
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFBAE6FD).copy(alpha = 0.26f),
                Color(0xFF7DD3FC).copy(alpha = 0.18f),
                Color(0xFF38BDF8).copy(alpha = 0.28f)
            ),
            start = Offset(left, top),
            end = Offset(left + cubeW, top + cubeH)
        ),
        topLeft = Offset(left, top),
        size = Size(cubeW, cubeH),
        cornerRadius = corner
    )

    // Diagonal white glass sheen (alpha 0.35f)
    val sheen = Path().apply {
        moveTo(left + cubeW * 0.12f, top + cubeH * 0.06f)
        lineTo(left + cubeW * 0.42f, top + cubeH * 0.06f)
        lineTo(left + cubeW * 0.10f, top + cubeH * 0.72f)
        lineTo(left + cubeW * 0.05f, top + cubeH * 0.46f)
        close()
    }
    drawPath(sheen, color = Color.White.copy(alpha = 0.35f))

    // Ice cube border
    drawRoundRect(
        color = Color(0xFFBAE6FD).copy(alpha = 0.88f),
        topLeft = Offset(left, top),
        size = Size(cubeW, cubeH),
        cornerRadius = corner,
        style = Stroke(width = unit * 0.017f)
    )

    // 3 snowflakes outside the cube
    val flakes = listOf(
        Offset(left - unit * 0.06f, top + cubeH * 0.24f),
        Offset(left + cubeW + unit * 0.07f, top + cubeH * 0.16f),
        Offset(left + cubeW + unit * 0.05f, top + cubeH * 0.76f)
    )
    flakes.forEachIndexed { idx, base ->
        val driftY = sin((phase + idx * 0.33f) * 2f * PI.toFloat()) * unit * 0.024f
        val p = Offset(base.x, base.y + driftY)
        val r = unit * 0.036f
        val sw = unit * 0.010f
        val c = Color(0xFFE0F2FE).copy(alpha = 0.85f)
        drawLine(c, Offset(p.x - r, p.y), Offset(p.x + r, p.y), sw, StrokeCap.Round)
        drawLine(c, Offset(p.x, p.y - r), Offset(p.x, p.y + r), sw, StrokeCap.Round)
        drawLine(c, Offset(p.x - r * 0.65f, p.y - r * 0.65f), Offset(p.x + r * 0.65f, p.y + r * 0.65f), sw, StrokeCap.Round)
        drawLine(c, Offset(p.x + r * 0.65f, p.y - r * 0.65f), Offset(p.x - r * 0.65f, p.y + r * 0.65f), sw, StrokeCap.Round)
    }
}

private fun DrawScope.drawExtinguishedSmoke(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    phase: Float
) {
    val smokeColor = Color(0xFF94A3B8)
    for (i in 0 until 2) {
        val t = (phase + i * 0.48f) % 1f
        val alpha = sin(t * PI.toFloat()).coerceAtLeast(0f) * 0.42f
        val rise = t * h * 0.24f
        val sway = sin(t * 2f * PI.toFloat() + i) * w * 0.05f
        val startX = cx + (if (i == 0) -w * 0.05f else w * 0.06f)
        val path = Path().apply {
            moveTo(startX, cy - rise * 0.2f)
            cubicTo(
                startX - w * 0.08f + sway, cy - rise * 0.6f,
                startX + w * 0.08f - sway, cy - rise * 1.1f,
                startX + sway, cy - rise * 1.45f
            )
        }
        drawPath(
            path = path,
            color = smokeColor.copy(alpha = alpha),
            style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
        )
    }
}
