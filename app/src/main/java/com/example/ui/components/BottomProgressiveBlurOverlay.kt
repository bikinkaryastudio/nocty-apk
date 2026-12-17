package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Cassette-library-style bottom progressive blur & dark gradient fade overlay.
 * Placed between the scrollable content layer (with `.hazeSource(hazeState)`) and
 * the floating Mini Player + Bottom Navigation dock so scrolled cards dissolve and
 * blur organically rather than getting clipped along a hard edge.
 */
@Composable
fun BottomProgressiveBlurOverlay(
    hazeState: HazeState,
    hasMiniPlayer: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val perfFlags = NoctyTheme.performanceFlags
    val supportsBlur = rememberSupportsAdaptiveBlur()

    val targetHeight by animateDpAsState(
        targetValue = if (hasMiniPlayer) 196.dp else 132.dp,
        animationSpec = tween(durationMillis = 280),
        label = "bottomProgressiveBlurHeight"
    )

    val blurModifier = if (supportsBlur && perfFlags.hazeGlass) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = colors.canvas,
                tint = HazeTint(colors.canvas.copy(alpha = 0.24f)),
                blurRadius = 24.dp,
                noiseFactor = 0f
            )
        ) {
            progressive = HazeProgressive.verticalGradient(
                startIntensity = 0f,
                endIntensity = 1f
            )
        }
    } else {
        Modifier
    }

    val fadeStops = if (colors.isDark) {
        arrayOf(
            0.00f to Color.Transparent,
            0.22f to colors.canvas.copy(alpha = 0.14f),
            0.52f to colors.canvas.copy(alpha = 0.54f),
            0.78f to colors.canvas.copy(alpha = 0.86f),
            1.00f to colors.canvas.copy(alpha = 0.98f)
        )
    } else {
        arrayOf(
            0.00f to Color.Transparent,
            0.24f to colors.canvas.copy(alpha = 0.18f),
            0.54f to colors.canvas.copy(alpha = 0.58f),
            0.80f to colors.canvas.copy(alpha = 0.88f),
            1.00f to colors.canvas.copy(alpha = 0.97f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(targetHeight)
            .then(blurModifier)
            .background(Brush.verticalGradient(colorStops = fadeStops))
    )
}
