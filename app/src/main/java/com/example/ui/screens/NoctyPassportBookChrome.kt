package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.theme.JetBrainsMonoFontFamily

object PassportPalette {
    val CuttingMatDark = Color(0xFF0B2118)
    val CuttingMatMid = Color(0xFF133628)
    val MidnightNavyTop = Color(0xFF0A1326)
    val MidnightNavyMid = Color(0xFF132345)
    val MidnightNavyBottom = Color(0xFF091120)
    val FoilGold = Color(0xFFE5C06B)
    val FoilGoldSoft = Color(0xFFD1A84F)
    val CreamPaper = Color(0xFFF5EFE2)
    val CreamPaperShade = Color(0xFFEAE1CF)
    val SoftPhotoBlue = Color(0xFFCEE0FA)
    val CoralRed = Color(0xFFE84D42)
    val RoyalBlue = Color(0xFF1B4DFF)
    val SunYellow = Color(0xFFFFD426)
    val StampGreen = Color(0xFF136F48)
    val InkDark = Color(0xFF151923)
    val InkMuted = Color(0xFF5D6575)
}

@Composable
fun CuttingMatBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    PassportPalette.CuttingMatDark,
                    PassportPalette.CuttingMatMid,
                    Color(0xFF091B14)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )

        val minorStep = 24.dp.toPx()
        val minorColor = Color(0xFFB8DFC6).copy(alpha = 0.08f)
        val majorColor = Color(0xFFB8DFC6).copy(alpha = 0.17f)

        var x = 0f
        var xi = 0
        while (x <= size.width) {
            drawLine(
                color = if (xi % 4 == 0) majorColor else minorColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = if (xi % 4 == 0) 1.3.dp.toPx() else 0.7.dp.toPx()
            )
            x += minorStep
            xi++
        }

        var y = 0f
        var yi = 0
        while (y <= size.height) {
            drawLine(
                color = if (yi % 4 == 0) majorColor else minorColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (yi % 4 == 0) 1.3.dp.toPx() else 0.7.dp.toPx()
            )
            y += minorStep
            yi++
        }

        // Botanical leaf shadow overlay cast across the cutting mat
        val leafShadow = Color(0xFF030D08).copy(alpha = 0.28f)
        for (i in 0..4) {
            val baseX = -size.width * 0.08f + i * (size.width * 0.11f)
            val baseY = size.height * 0.08f + i * (size.height * 0.09f)
            translate(left = baseX, top = baseY) {
                rotate(degrees = -26f + i * 13f, pivot = Offset.Zero) {
                    val leafPath = Path().apply {
                        moveTo(0f, 0f)
                        cubicTo(
                            size.width * 0.15f, -size.height * 0.06f,
                            size.width * 0.36f, -size.height * 0.03f,
                            size.width * 0.48f, size.height * 0.025f
                        )
                        cubicTo(
                            size.width * 0.32f, size.height * 0.085f,
                            size.width * 0.13f, size.height * 0.06f,
                            0f, 0f
                        )
                        close()
                    }
                    drawPath(leafPath, color = leafShadow)
                }
            }
        }
    }
}

@Composable
fun DotMatrixNoctyLogo(
    dotColor: Color,
    dotRadius: Dp = 3.2.dp,
    modifier: Modifier = Modifier
) {
    val patterns = listOf(
        listOf("10001", "11001", "10101", "10011", "10001"), // N
        listOf("01110", "10001", "10001", "10001", "01110"), // O
        listOf("01111", "10000", "10000", "10000", "01111"), // C
        listOf("11111", "00100", "00100", "00100", "00100"), // T
        listOf("10001", "01010", "00100", "00100", "00100")  // Y
    )
    Canvas(modifier = modifier) {
        val r = dotRadius.toPx()
        val spacing = r * 2.45f
        val letterW = 5 * spacing
        val letterGap = spacing * 1.0f
        val totalW = patterns.size * letterW + (patterns.size - 1) * letterGap
        val totalH = 5 * spacing
        val startX = (size.width - totalW) / 2f + spacing / 2f
        val startY = (size.height - totalH) / 2f + spacing / 2f

        patterns.forEachIndexed { li, rows ->
            val lx = startX + li * (letterW + letterGap)
            rows.forEachIndexed { rowIdx, row ->
                row.forEachIndexed { colIdx, ch ->
                    if (ch == '1') {
                        drawCircle(
                            color = dotColor,
                            radius = r,
                            center = Offset(lx + colIdx * spacing, startY + rowIdx * spacing)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PassportCover3D(
    profile: UserProfile,
    metrics: ComputedRecapMetrics,
    isIndonesian: Boolean,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxWidth < 340.dp
        val bookWidth = (maxWidth * 0.78f).coerceIn(228.dp, 340.dp)
        val bookHeight = (bookWidth * 1.42f).coerceAtMost(maxHeight * 0.90f)

        Box(
            modifier = Modifier
                .width(bookWidth + 24.dp)
                .height(bookHeight + 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Peeking colorful sticker tabs / page markers on the right edge
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-2).dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                listOf(
                    PassportPalette.CoralRed to "02",
                    PassportPalette.SunYellow to "03",
                    PassportPalette.RoyalBlue to "04"
                ).forEach { (tabColor, tagText) ->
                    Surface(
                        shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
                        color = tabColor,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .width(34.dp)
                            .height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.padding(end = 6.dp)) {
                            Text(
                                text = tagText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (tabColor == PassportPalette.SunYellow) PassportPalette.InkDark else Color.White
                            )
                        }
                    }
                }
            }

            // Main Midnight Navy Leather Cover Book
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                color = PassportPalette.MidnightNavyMid,
                shadowElevation = 22.dp,
                modifier = Modifier
                    .width(bookWidth)
                    .height(bookHeight)
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp))
                    .clickable(onClick = onOpenPassport)
                    .testTag("passport_cover_book")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    PassportPalette.MidnightNavyTop,
                                    PassportPalette.MidnightNavyMid,
                                    PassportPalette.MidnightNavyBottom
                                )
                            )
                        )
                ) {
                    // Pebbled leather grain + gold foil stitched frame + spine ridge
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle pebbled dots
                        val dotStep = 10.dp.toPx()
                        var py = 6f
                        while (py < size.height) {
                            var px = 8f
                            while (px < size.width) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.025f),
                                    radius = 0.9.dp.toPx(),
                                    center = Offset(px, py)
                                )
                                px += dotStep
                            }
                            py += dotStep
                        }

                        // Spine highlight crease along left side
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                startX = 0f,
                                endX = 18.dp.toPx()
                            ),
                            size = Size(18.dp.toPx(), size.height)
                        )

                        // Foil stitched border
                        val inset = 14.dp.toPx()
                        drawRoundRect(
                            color = PassportPalette.FoilGold.copy(alpha = 0.55f),
                            topLeft = Offset(inset + 4.dp.toPx(), inset),
                            size = Size(size.width - inset * 2 - 4.dp.toPx(), size.height - inset * 2),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(
                                width = 1.3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (compact) 18.dp else 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "NOCTY LISTENER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    letterSpacing = TextUnit(2.4f, TextUnitType.Sp),
                                    fontSize = TextUnit(if (compact) 10f else 11.5f, TextUnitType.Sp)
                                ),
                                fontWeight = FontWeight.Bold,
                                color = PassportPalette.FoilGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "PASSPORT",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = TextUnit(2.0f, TextUnitType.Sp),
                                    fontSize = TextUnit(if (compact) 22f else 26f, TextUnitType.Sp)
                                ),
                                fontWeight = FontWeight.Bold,
                                color = PassportPalette.FoilGold
                            )
                        }

                        // Centered Dot-Matrix NOCTY Emblem
                        DotMatrixNoctyLogo(
                            dotColor = PassportPalette.FoilGold,
                            dotRadius = if (compact) 2.5.dp else 3.1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 52.dp else 64.dp)
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Biometric passport emblem icon
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(22.dp)
                                    .border(1.4.dp, PassportPalette.FoilGold.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .border(1.4.dp, PassportPalette.FoilGold.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                                )
                            }

                            Text(
                                text = profile.displayName.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    letterSpacing = TextUnit(1.2f, TextUnitType.Sp)
                                ),
                                color = PassportPalette.FoilGold.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )

                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PassportPalette.FoilGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, PassportPalette.FoilGold.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwipeLeft,
                                        contentDescription = null,
                                        tint = PassportPalette.FoilGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Ketuk atau geser untuk buka" else "Tap or swipe to open",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PassportPalette.FoilGold,
                                        maxLines = 1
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
fun PassportSpreadBookFrame(
    leftContent: @Composable (isCompact: Boolean) -> Unit,
    rightContent: @Composable (isCompact: Boolean) -> Unit,
    leftBackgroundColor: Color = PassportPalette.CreamPaper,
    rightBackgroundColor: Color = PassportPalette.CreamPaper,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 370.dp
        val frameWidth = maxWidth.coerceAtMost(720.dp)
        val frameHeight = if (isCompact) {
            (maxHeight * 0.94f).coerceIn(390.dp, 540.dp)
        } else {
            (maxHeight * 0.92f).coerceIn(370.dp, 520.dp)
        }

        // Outer Midnight Navy Passport Binding Rim
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PassportPalette.MidnightNavyTop,
            border = BorderStroke(1.5.dp, PassportPalette.FoilGold.copy(alpha = 0.35f)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .width(frameWidth)
                .height(frameHeight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .clip(RoundedCornerShape(17.dp))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Page
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(leftBackgroundColor)
                    ) {
                        PaperGrainOverlay(isDarkSurface = leftBackgroundColor != PassportPalette.CreamPaper)
                        leftContent(isCompact)
                    }

                    // Right Page
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(rightBackgroundColor)
                    ) {
                        PaperGrainOverlay(isDarkSurface = rightBackgroundColor != PassportPalette.CreamPaper)
                        rightContent(isCompact)
                    }
                }

                // Center Book Spine Gutter Shadow
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(18.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun PaperGrainOverlay(isDarkSurface: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val dotColor = if (isDarkSurface) Color.White.copy(alpha = 0.03f) else Color(0xFF423A2A).copy(alpha = 0.035f)
        val step = 12.dp.toPx()
        var y = 6f
        while (y < size.height) {
            var x = 6f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = 0.8.dp.toPx(), center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}
