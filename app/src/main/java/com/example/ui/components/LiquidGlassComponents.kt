package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.DynamicIslandMaterial
import com.example.data.model.DynamicIslandModel
import com.example.data.model.NoctyTab
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.player.NoctyIncomingNotification
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalBackgroundHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Canvas-based Ambient Glow backdrop that dynamically samples dominant/secondary/tertiary
 * colors from the active track's album art via the Palette API and animates soft radial orbs.
 */
@Composable
fun AtmosphericMeshGlow(
    primaryGlow: Color = Color.Transparent,
    secondaryGlow: Color = Color.Transparent,
    tertiaryGlow: Color = Color.Transparent,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val animPrimary by animateColorAsState(
        targetValue = primaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ambientPrimaryGlow"
    )
    val animSecondary by animateColorAsState(
        targetValue = secondaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ambientSecondaryGlow"
    )
    val animTertiary by animateColorAsState(
        targetValue = tertiaryGlow,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ambientTertiaryGlow"
    )

    val driftTransition = rememberInfiniteTransition(label = "ambientCanvasDrift")
    val driftPhase by driftTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientDriftPhase"
    )
    val breatheScale by driftTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientBreathe"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        val hasGlow = animPrimary.alpha > 0.01f || animSecondary.alpha > 0.01f
        if (!hasGlow || size.width <= 0f || size.height <= 0f) return@Canvas

        val maxDim = max(size.width, size.height)
        val motionAmp = if (isPlaying) 0.08f else 0.025f
        val pulse = if (isPlaying) breatheScale else 0.96f

        val orb1Center = Offset(
            x = size.width * (0.28f + cos(driftPhase) * motionAmp),
            y = size.height * (0.22f + sin(driftPhase) * motionAmp)
        )
        val orb2Center = Offset(
            x = size.width * (0.78f - sin(driftPhase * 0.8f) * motionAmp),
            y = size.height * (0.48f + cos(driftPhase * 0.7f) * motionAmp)
        )
        val orb3Center = Offset(
            x = size.width * (0.36f + sin(driftPhase * 1.1f) * motionAmp),
            y = size.height * (0.82f - cos(driftPhase * 0.9f) * motionAmp)
        )

        val primaryAlpha = if (colors.isDark) 0.28f else 0.20f
        val secondaryAlpha = if (colors.isDark) 0.18f else 0.13f
        val tertiaryAlpha = if (colors.isDark) 0.13f else 0.10f

        // Dynamic palette ambient tint across full UI background
        if (animPrimary.alpha > 0.01f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        animPrimary.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                        (if (animSecondary.alpha > 0.01f) animSecondary else animPrimary).copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                        Color.Transparent
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animPrimary.copy(alpha = primaryAlpha),
                        animPrimary.copy(alpha = primaryAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = maxDim * 0.68f * pulse
                ),
                center = orb1Center,
                radius = maxDim * 0.68f * pulse
            )
        }

        if (animSecondary.alpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animSecondary.copy(alpha = secondaryAlpha),
                        animSecondary.copy(alpha = secondaryAlpha * 0.3f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = maxDim * 0.60f * pulse
                ),
                center = orb2Center,
                radius = maxDim * 0.60f * pulse
            )
        }

        if (animTertiary.alpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animTertiary.copy(alpha = tertiaryAlpha),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = maxDim * 0.55f
                ),
                center = orb3Center,
                radius = maxDim * 0.55f
            )
        }
    }
}

/**
 * True iOS 26 Dark Frosted Liquid Glass Surface:
 * Translucent dark glass rgba(28, 28, 30, 0.65) + real-time Haze backdrop blur +
 * subtle top inner glass edge + crisp 1dp border rgba(255, 255, 255, 0.14).
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    hazeState: HazeState? = LocalBackgroundHazeState.current,
    elevated: Boolean = false,
    accentBorderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = NoctyTheme.colors
    val intensity = NoctyTheme.glassIntensity
    val fillBase = if (elevated) colors.glassSurfaceElevated else colors.glassSurface

    val blurModifier = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = fillBase,
                tint = HazeTint(fillBase),
                blurRadius = (26f * intensity).dp,
                noiseFactor = 0.025f
            )
        )
    } else {
        Modifier.background(fillBase, shape)
    }

    val borderBrush = if (accentBorderColor != null) {
        Brush.verticalGradient(
            listOf(
                accentBorderColor.copy(alpha = 0.55f),
                colors.glassBorderMid,
                accentBorderColor.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(colors.glassBorderTop, colors.glassBorderMid, colors.glassBorderBottom)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(blurModifier)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.35f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    )
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun Ios26GlassPanel(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    blurRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = NoctyTheme.colors
    val intensity = NoctyTheme.glassIntensity
    val blurTint = if (colors.isDark) Color(0x781C1C1E) else Color(0x8CEFF3FA)
    val hazeModifier = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = colors.canvas,
                tint = HazeTint(blurTint),
                blurRadius = (blurRadius.value * intensity).dp,
                noiseFactor = 0.03f
            )
        )
    } else {
        Modifier.background(colors.dockSurface, shape)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 20.dp else 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .clip(shape)
            .then(hazeModifier)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.07f else 0.42f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.35f
                    )
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(colors.glassBorderTop, colors.glassBorderMid, colors.glassBorderBottom)
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Custom liquid concave-ear notch shape (Model B) merging smoothly into the top screen bezel.
 */
class ConcaveNotchShape(
    private val earRadiusDp: Dp = 16.dp,
    private val bottomRadiusDp: Dp = 24.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val ear = with(density) { earRadiusDp.toPx() }.coerceAtMost(w * 0.14f)
        val br = with(density) { bottomRadiusDp.toPx() }.coerceAtMost((h * 0.55f).coerceAtLeast(8f))

        val path = Path().apply {
            moveTo(0f, 0f)
            // Left concave inverted ear curve
            quadraticTo(ear, 0f, ear, ear.coerceAtMost(h * 0.45f))
            lineTo(ear, (h - br).coerceAtLeast(ear))
            // Bottom-left convex curve
            quadraticTo(ear, h, ear + br, h)
            lineTo((w - ear - br).coerceAtLeast(ear + br), h)
            // Bottom-right convex curve
            quadraticTo(w - ear, h, w - ear, (h - br).coerceAtLeast(ear))
            lineTo(w - ear, ear.coerceAtMost(h * 0.45f))
            // Right concave inverted ear curve
            quadraticTo(w - ear, 0f, w, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Dynamic Island / iOS 26 Live Activity Audio Widget supporting Model A (Floating Capsule),
 * Model B (Concave Notch), OLED Black vs Liquid Glass material, Notification Morphing, and
 * full swipe/tap gestures.
 */
@Composable
fun DynamicIslandWidget(
    track: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    dominantGlow: Color,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenQualitySheet: () -> Unit,
    modifier: Modifier = Modifier,
    model: DynamicIslandModel = DynamicIslandModel.CAPSULE,
    material: DynamicIslandMaterial = DynamicIslandMaterial.OLED_BLACK,
    offsetX: Int = 0,
    currentLyricLine: String? = null,
    incomingNotification: NoctyIncomingNotification? = null,
    onDismissNotification: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val hazeState = LocalBackgroundHazeState.current
    val safeDuration = durationMs.coerceAtLeast(1_000L)
    val remainingMs = (safeDuration - positionMs).coerceAtLeast(0L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val hasNotif = incomingNotification != null

    val stageKey = when {
        hasNotif -> "notif"
        expanded -> "expanded"
        else -> "compact"
    }

    val morphTransition = updateTransition(targetState = stageKey, label = "dynamicIslandMorph")
    val targetCorner by morphTransition.animateDp(
        transitionSpec = { spring(dampingRatio = 0.82f, stiffness = 360f) },
        label = "islandCorner"
    ) { stage ->
        when {
            model == DynamicIslandModel.CONCAVE_NOTCH -> 24.dp
            stage == "expanded" || stage == "notif" -> 34.dp
            else -> 99.dp
        }
    }
    val containerScale by morphTransition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.82f, stiffness = 360f) },
        label = "islandScale"
    ) { stage ->
        if (stage == "compact") 0.992f else 1.0f
    }

    val shape: Shape = if (model == DynamicIslandModel.CONCAVE_NOTCH && !expanded && !hasNotif) {
        ConcaveNotchShape(earRadiusDp = 16.dp, bottomRadiusDp = 24.dp)
    } else if (model == DynamicIslandModel.CONCAVE_NOTCH) {
        ConcaveNotchShape(earRadiusDp = 18.dp, bottomRadiusDp = 32.dp)
    } else {
        RoundedCornerShape(targetCorner)
    }

    val isGlass = material == DynamicIslandMaterial.LIQUID_GLASS_BLUR
    val bgColor = if (isGlass) Color(0xCC16171C) else Color(0xFF000000)

    var horizDragAccum by remember { mutableFloatStateOf(0f) }
    var vertDragAccum by remember { mutableFloatStateOf(0f) }

    val glassModifier = if (isGlass && hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = bgColor,
                tint = HazeTint(bgColor),
                blurRadius = 24.dp,
                noiseFactor = 0.03f
            )
        )
    } else {
        Modifier.background(bgColor)
    }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX, 0) }
            .graphicsLayer {
                scaleX = containerScale
                scaleY = containerScale
            }
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
            )
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.65f))
            .clip(shape)
            .then(glassModifier)
            .then(
                if (model != DynamicIslandModel.CONCAVE_NOTCH) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isGlass) 0.30f else 0.20f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        shape = shape
                    )
                } else Modifier
            )
            .pointerInput(expanded, hasNotif) {
                detectHorizontalDragGestures(
                    onDragStart = { horizDragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizDragAccum += dragAmount },
                    onDragEnd = {
                        if (horizDragAccum > 68f) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipPrevious()
                        } else if (horizDragAccum < -68f) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipNext()
                        }
                        horizDragAccum = 0f
                    }
                )
            }
            .pointerInput(expanded) {
                detectVerticalDragGestures(
                    onDragStart = { vertDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> vertDragAccum += dragAmount },
                    onDragEnd = {
                        if (vertDragAccum < -45f && expanded) {
                            expanded = false
                        } else if (vertDragAccum > 45f && !expanded) {
                            expanded = true
                        }
                        vertDragAccum = 0f
                    }
                )
            }
            .clickable {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (hasNotif) onDismissNotification() else expanded = !expanded
            }
            .testTag("dynamic_island_widget")
    ) {
        AnimatedContent(
            targetState = stageKey,
            transitionSpec = {
                (fadeIn(tween(190)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
                )) togetherWith (fadeOut(tween(130)) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(130)
                )) using SizeTransform(clip = true) { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 360f)
                }
            },
            label = "dynamicIslandStage"
        ) { stage ->
            when (stage) {
                "notif" -> {
                    val notif = incomingNotification
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (model == DynamicIslandModel.CONCAVE_NOTCH) 26.dp else 14.dp,
                                end = if (model == DynamicIslandModel.CONCAVE_NOTCH) 26.dp else 14.dp,
                                top = 10.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(NoctyPalette.SuccessMint.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = NoctyPalette.SuccessMint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            IosEmojiText(
                                text = notif?.sender ?: "NOCTY",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IosEmojiText(
                                text = notif?.message ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                "compact" -> {
                    val horizontalPad = when (model) {
                        DynamicIslandModel.CONCAVE_NOTCH -> 24.dp
                        DynamicIslandModel.COMPACT_MINIMAL -> 11.dp
                        else -> 12.dp
                    }
                    val verticalPad = if (model == DynamicIslandModel.COMPACT_MINIMAL) 5.dp else 7.dp
                    Row(
                        modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (model == DynamicIslandModel.COMPACT_MINIMAL) 8.dp else 10.dp)
                    ) {
                        when (model) {
                            DynamicIslandModel.COMPACT_MINIMAL -> {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlaying) NoctyPalette.SuccessMint else Color.White.copy(alpha = 0.45f))
                                )
                                IosEmojiText(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(min = 54.dp, max = 124.dp)
                                )
                                Text(
                                    text = formatDurationMs(positionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }

                            DynamicIslandModel.MINI_LYRICS -> {
                                NoctyCoverArt(
                                    coverUrl = track.coverUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                val lyricOrTrack = currentLyricLine
                                    ?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "${track.title} • ${track.artist}"
                                IosEmojiText(
                                    text = lyricOrTrack,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(min = 96.dp, max = 188.dp)
                                )
                                AnimatedAudioWaveform(
                                    isPlaying = isPlaying,
                                    barColor = if (isPlaying) dominantGlow else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(width = 18.dp, height = 14.dp)
                                )
                            }

                            DynamicIslandModel.SPECTRUM_CAPSULE -> {
                                NoctyCoverArt(
                                    coverUrl = track.coverUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                )
                                IosEmojiText(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(min = 64.dp, max = 104.dp)
                                )
                                AnimatedAudioWaveform(
                                    isPlaying = isPlaying,
                                    barColor = if (isPlaying) dominantGlow else Color.White.copy(alpha = 0.42f),
                                    modifier = Modifier.size(width = 36.dp, height = 18.dp)
                                )
                                Text(
                                    text = formatDurationMs(positionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }

                            else -> {
                                if (isPlaying) {
                                    NoctyCoverArt(
                                        coverUrl = track.coverUrl,
                                        contentDescription = track.title,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(NoctyPalette.SuccessMint)
                                        )
                                        Text(
                                            text = formatDurationMs(positionMs),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                    IosEmojiText(
                                        text = track.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(min = 64.dp, max = 104.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.45f))
                                    )
                                    IosEmojiText(
                                        text = track.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(min = 76.dp, max = 122.dp)
                                    )
                                }
                                AnimatedAudioWaveform(
                                    isPlaying = isPlaying,
                                    barColor = if (isPlaying) dominantGlow else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(width = 24.dp, height = 16.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    val sidePad = if (model == DynamicIslandModel.CONCAVE_NOTCH) 26.dp else 18.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sidePad, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNowPlaying),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                IosEmojiText(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IosEmojiText(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            AnimatedAudioWaveform(
                                isPlaying = isPlaying,
                                barColor = dominantGlow,
                                modifier = Modifier.size(width = 30.dp, height = 22.dp)
                            )
                        }

                        // Progress bar with tabular timestamps (elapsed & -remaining)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatDurationMs(positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f))
                                )
                            }
                            Text(
                                text = "-${formatDurationMs(remainingMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        }

                        // Transport Controls + Audio Output / AirPlay button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.width(36.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onSkipPrevious,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FastRewind,
                                        contentDescription = "Previous",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onSkipNext,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FastForward,
                                        contentDescription = "Next",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenQualitySheet,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = "Audio output & quality",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedAudioWaveform(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val barCount = 5
        val spacing = size.width / (barCount * 2f)
        val barWidth = spacing.coerceAtLeast(2.5f)
        for (i in 0 until barCount) {
            val factor = if (isPlaying) {
                (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase + i * 0.9f))).coerceIn(0.22f, 1f)
            } else {
                0.28f
            }
            val barH = size.height * factor
            val x = i * (barWidth + spacing) + spacing * 0.4f
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Floating iOS 26 Dock (`Beranda`, `Jelajah`, `Twin`, `Koleksi`, `Profil`) with smooth spring-physics
 * sliding liquid-glass pill bubble (`stiffness = Spring.StiffnessLow`, `dampingRatio = 0.78f`)
 * + Separate Search Orb.
 */
@Composable
fun Ios26BottomDockAndSearchOrb(
    selectedTab: NoctyTab,
    isSearchOpen: Boolean,
    hazeState: HazeState,
    onSelectTab: (NoctyTab) -> Unit,
    onToggleSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val density = LocalDensity.current

    val tabs = remember(strings) {
        listOf(
            Triple(NoctyTab.HOME, strings.navHome, Icons.Rounded.Home),
            Triple(NoctyTab.EXPLORE, strings.navExplore, Icons.Rounded.Explore),
            Triple(NoctyTab.TWIN, strings.navTwin, Icons.Rounded.Group),
            Triple(NoctyTab.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryMusic),
            Triple(NoctyTab.PROFILE, strings.navProfile, Icons.Rounded.Person)
        )
    }

    val targetIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 420f
        ),
        label = "dockBubbleIndex"
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isSearchOpen) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 420f
        ),
        label = "dockBubbleAlpha"
    )
    val searchOrbScale by animateFloatAsState(
        targetValue = if (isSearchOpen) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 420f
        ),
        label = "searchOrbScale"
    )
    val dockMorphScale by animateFloatAsState(
        targetValue = if (isSearchOpen) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 420f
        ),
        label = "dockMorphScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ios26GlassPanel(
            hazeState = hazeState,
            shape = CircleShape,
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .graphicsLayer {
                    scaleX = dockMorphScale
                    scaleY = dockMorphScale
                }
                .testTag("bottom_dock_capsule")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                val slotWidth = maxWidth / tabs.size.toFloat()
                val slotWidthPx = with(density) { slotWidth.toPx() }
                val motionStretch = abs(animatedIndex - targetIndex.toFloat()).coerceIn(0f, 1.5f)
                val stretchX = 1f + motionStretch * 0.14f
                val stretchY = 1f - motionStretch * 0.045f

                // Smooth spring-animated active Liquid Glass pill sliding underneath tab labels
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(x = (animatedIndex * slotWidthPx).roundToInt(), y = 0)
                        }
                        .width(slotWidth)
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = bubbleAlpha
                            scaleX = stretchX
                            scaleY = stretchY
                        }
                        .clip(CircleShape)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = if (colors.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = (0.24f + motionStretch * 0.08f).coerceAtMost(0.38f)),
                                        Color.White.copy(alpha = 0.11f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.96f),
                                        Color(0x16000000)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    colors.lensBorder.copy(alpha = (0.75f + motionStretch * 0.25f).coerceAtMost(1f)),
                                    Color.White.copy(alpha = 0.14f)
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { idx, (tab, label, icon) ->
                        val isSelected = !isSearchOpen && selectedTab == tab
                        val proximity = (1f - abs(animatedIndex - idx.toFloat())).coerceIn(0f, 1f) * bubbleAlpha
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectTab(tab)
                                    }
                                )
                                .testTag("nav_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            val activeTint = if (colors.isDark) Color.White else Color(0xFF1C1C1E)
                            val inactiveTint = colors.textSecondary
                            val iconTint = Color(
                                red = inactiveTint.red + (activeTint.red - inactiveTint.red) * proximity,
                                green = inactiveTint.green + (activeTint.green - inactiveTint.green) * proximity,
                                blue = inactiveTint.blue + (activeTint.blue - inactiveTint.blue) * proximity,
                                alpha = inactiveTint.alpha + (activeTint.alpha - inactiveTint.alpha) * proximity
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .graphicsLayer {
                                        val s = 1f + proximity * 0.05f
                                        scaleX = s
                                        scaleY = s
                                    }
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = iconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = TextUnit(9.5f, TextUnitType.Sp)
                                    ),
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = iconTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }
            }
        }

        // Standalone Floating Circular Search Orb (`ios26-search-orb`)
        Ios26GlassPanel(
            hazeState = hazeState,
            shape = CircleShape,
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = searchOrbScale
                    scaleY = searchOrbScale
                }
                .then(
                    if (isSearchOpen) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.72f),
                            shape = CircleShape
                        )
                    } else Modifier
                )
                .clickable {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSearch()
                }
                .testTag("search_orb_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isSearchOpen) {
                            Color.White.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.navSearchOrb,
                    tint = if (isSearchOpen) {
                        if (colors.isDark) Color.White else Color(0xFF1C1C1E)
                    } else {
                        colors.textPrimary
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    dominantGlow: Color,
    hazeState: HazeState,
    playbackError: String? = null,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val strings = LocalNoctyStrings.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Ios26GlassPanel(
        hazeState = hazeState,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onOpenNowPlaying)
            .testTag("mini_player_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoctyCoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    IosEmojiText(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IosEmojiText(
                        text = when {
                            !playbackError.isNullOrBlank() -> playbackError
                            isBuffering -> strings.resolvingStreamLabel
                            else -> track.artist
                        },
                        style = if (!playbackError.isNullOrBlank() || isBuffering) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = if (!playbackError.isNullOrBlank()) {
                            if (colors.isDark) Color.White.copy(alpha = 0.72f) else colors.textSecondary
                        } else {
                            colors.textSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isBuffering && playbackError.isNullOrBlank()) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp,
                        color = dominantGlow
                    )
                } else {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_play_pause")
                    ) {
                        Icon(
                            imageVector = when {
                                !playbackError.isNullOrBlank() -> Icons.Rounded.Refresh
                                isPlaying -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (!playbackError.isNullOrBlank()) {
                                if (colors.isDark) Color.White.copy(alpha = 0.78f) else colors.textPrimary
                            } else {
                                colors.textPrimary
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(colors.pillBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.92f), Color(0xFFE5E5EA))
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun NoctyCoverArt(
    coverUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Box(
        modifier = modifier.background(Color(0xFF0E0F14)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun NoctyWaveLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = Color.Black,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
        shadowElevation = 12.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
            contentDescription = "NOCTY",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

/**
 * Pure iOS 26 Liquid Glass Capsule Toggle (replaces Material Switch).
 */
@Composable
fun NoctyGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glassSwitchThumb"
    )
    val colors = NoctyTheme.colors
    val trackAlpha by animateFloatAsState(
        targetValue = if (checked) 0.92f else if (colors.isDark) 0.14f else 1f,
        animationSpec = tween(180),
        label = "glassSwitchTrackAlpha"
    )
    val uncheckedBg = if (colors.isDark) Color.White.copy(alpha = trackAlpha) else Color(0xFFE5E5EA)
    val borderColor = when {
        checked -> Color(0xFF34C759).copy(alpha = 0.55f)
        colors.isDark -> Color.White.copy(alpha = 0.18f)
        else -> Color(0xFFD1D1D6)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(
                if (checked) Color(0xFF34C759).copy(alpha = trackAlpha)
                else uncheckedBg
            )
            .border(
                width = 1.dp,
                color = borderColor,
                shape = CircleShape
            )
            .clickable(enabled = enabled) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Pure iOS 26 Thin Translucent Glass Slider with glowing active rail & optional drag thumb
 * (replaces Material Slider across NowPlaying, Studio, and Settings).
 */
@Composable
fun NoctyGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = Color.Unspecified,
    trackHeight: Dp = 4.dp,
    showThumb: Boolean = true,
    isCapsuleScrubber: Boolean = false
) {
    val colors = NoctyTheme.colors
    val resolvedActive = if (activeColor == Color.Unspecified) colors.accent else activeColor
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 16.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "glassSliderThumb"
    )
    val dynamicTrackHeight by animateDpAsState(
        targetValue = if (isCapsuleScrubber) {
            if (isDragging) 8.dp else 5.dp
        } else {
            trackHeight
        },
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        label = "glassSliderTrackHeight"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(valueRange) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.pressed) {
                            isDragging = true
                            val x = change.position.x.coerceIn(0f, size.width.toFloat().coerceAtLeast(1f))
                            val nextFraction = x / size.width.toFloat().coerceAtLeast(1f)
                            val nextVal = valueRange.start + nextFraction * span
                            onValueChange(nextVal.coerceIn(valueRange.start, valueRange.endInclusive))
                            change.consume()
                        } else if (isDragging) {
                            isDragging = false
                            onValueChangeFinished?.invoke()
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val maxW = maxWidth
        val trackBg = if (colors.isDark) {
            Color.White.copy(alpha = if (isCapsuleScrubber && isDragging) 0.24f else 0.16f)
        } else {
            Color.Black.copy(alpha = if (isCapsuleScrubber && isDragging) 0.20f else 0.12f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(dynamicTrackHeight)
                .clip(CircleShape)
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(dynamicTrackHeight)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                resolvedActive.copy(alpha = if (isCapsuleScrubber && isDragging) 1f else 0.85f),
                                resolvedActive
                            )
                        )
                    )
            )
        }

        if (showThumb && !isCapsuleScrubber) {
            val thumbOffset = ((maxW - thumbSize) * fraction).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        0.8.dp,
                        if (colors.isDark) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.18f),
                        CircleShape
                    )
            )
        }
    }
}

/**
 * Pure iOS 26 Frosted Liquid Glass Pill Chip with accessible Light Mode & Dark Mode contrast.
 */
@Composable
fun NoctyGlassChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    selectedAccent: Color = Color.White
) {
    val colors = NoctyTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoctyTheme.hapticsEnabled

    val bg = when {
        selected && colors.isDark -> selectedAccent.copy(alpha = 0.92f)
        selected && !colors.isDark -> if (selectedAccent == Color.White) Color(0xFF1C1C1E) else selectedAccent
        colors.isDark -> Color(0xA61C1C1E)
        else -> Color(0xFFE5E5EA)
    }
    val textColor = when {
        selected && colors.isDark -> if (selectedAccent.luminance() > 0.55f) Color.Black else Color.White
        selected && !colors.isDark -> if (bg.luminance() > 0.60f) Color(0xFF1C1C1E) else Color.White
        colors.isDark -> Color.White
        else -> Color(0xFF1C1C1E)
    }
    val borderColor = when {
        selected && colors.isDark -> Color.White.copy(alpha = 0.45f)
        selected && !colors.isDark -> bg.copy(alpha = 0.55f)
        colors.isDark -> colors.glassBorderMid
        else -> Color(0xFFD1D1D6)
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leadingIcon?.invoke()
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
