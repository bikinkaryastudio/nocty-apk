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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SonicTier

/**
 * Wraps any circular avatar with the user's Sonic Tier ring border (Tier 1..6),
 * including animated SweepGradient rings for Aura Architect (Tier 5) &
 * Iridescent Sovereign + mini crown badge for Nocty Sovereign (Tier 6).
 */
@Composable
fun SonicTierAvatarRing(
    tier: SonicTier,
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 3.5.dp,
    innerGap: Dp = 2.5.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val needsSpin = tier == SonicTier.AURA_ARCHITECT || tier == SonicTier.NOCTY_SOVEREIGN
    val infiniteTransition = rememberInfiniteTransition(label = "sonicTierRingSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (tier == SonicTier.NOCTY_SOVEREIGN) 3_600 else 5_200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonicRingAngle"
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = ringWidth.toPx()
            val radius = (this.size.minDimension - strokePx) / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            val brush: Brush = when (tier) {
                SonicTier.LISTENER -> Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.45f)
                    )
                )
                SonicTier.CRATE_DIGGER -> Brush.linearGradient(
                    listOf(Color(0xFF0A84FF), Color(0xFF40C8FF), Color(0xFF0A84FF))
                )
                SonicTier.AUDIOPHILE -> Brush.linearGradient(
                    listOf(Color(0xFFF5F7FA), Color(0xFF8E95A2), Color(0xFFE6E9EF))
                )
                SonicTier.SONIC_CURATOR -> Brush.linearGradient(
                    listOf(Color(0xFF9B5CFF), Color(0xFFFF4D9D), Color(0xFF9B5CFF))
                )
                SonicTier.AURA_ARCHITECT -> Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFFFF1C1),
                        Color(0xFFF5C451),
                        Color(0xFFD49B28),
                        Color(0xFFFFF1C1)
                    ),
                    center = center
                )
                SonicTier.NOCTY_SOVEREIGN -> Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF8BE2FF),
                        Color(0xFFC8A6FF),
                        Color(0xFFFF70C8),
                        Color(0xFFFFE08A),
                        Color(0xFF72F2C8),
                        Color(0xFF8BE2FF)
                    ),
                    center = center
                )
            }

            if (needsSpin) {
                rotate(degrees = spinAngle, pivot = center) {
                    drawCircle(
                        brush = brush,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )
                }
            } else {
                drawCircle(
                    brush = brush,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringWidth + innerGap)
                .clip(CircleShape)
                .background(Color(0xFF1C1C1E))
                .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )

        if (tier == SonicTier.NOCTY_SOVEREIGN) {
            val badgeSize = (size * 0.28f).coerceIn(16.dp, 24.dp)
            Surface(
                shape = CircleShape,
                color = Color(0xFF14151C),
                border = BorderStroke(1.2.dp, Color(0xFFFFE08A)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
                    .size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = tier.titleEn,
                        tint = Color(0xFFFFE08A),
                        modifier = Modifier.size(badgeSize * 0.64f)
                    )
                }
            }
        }
    }
}

@Composable
fun SonicTierCompactPill(
    tier: SonicTier,
    isIndonesian: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pillAccent = when (tier) {
        SonicTier.LISTENER -> Color(0xFFD6DCE8)
        SonicTier.CRATE_DIGGER -> Color(0xFF40C8FF)
        SonicTier.AUDIOPHILE -> Color(0xFFE2E6EE)
        SonicTier.SONIC_CURATOR -> Color(0xFFE06CFF)
        SonicTier.AURA_ARCHITECT -> Color(0xFFF5C451)
        SonicTier.NOCTY_SOVEREIGN -> Color(0xFF8BE2FF)
    }
    Surface(
        shape = CircleShape,
        color = pillAccent.copy(alpha = 0.18f),
        border = BorderStroke(0.9.dp, pillAccent.copy(alpha = 0.72f)),
        modifier = modifier
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = pillAccent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (isIndonesian) tier.titleId else tier.titleEn,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
