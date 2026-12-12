package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.UserProfile
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PassportPage01Identity(
    profile: UserProfile,
    metrics: ComputedRecapMetrics,
    isIndonesian: Boolean,
    modifier: Modifier = Modifier
) {
    PassportSpreadBookFrame(
        modifier = modifier.testTag("passport_page_01"),
        leftContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "01 YOUR SOUND IDENTITY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = TextUnit(if (isCompact) 8.5f else 10f, TextUnitType.Sp),
                        letterSpacing = TextUnit(0.8f, TextUnitType.Sp)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = PassportPalette.RoyalBlue,
                    maxLines = 2
                )

                // Soft-blue passport photo frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(0.88f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PassportPalette.SoftPhotoBlue)
                        .border(1.5.dp, PassportPalette.InkDark.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val avatar = profile.localAvatarUri?.takeIf { it.isNotBlank() }
                        ?: profile.avatarUrl?.takeIf { it.isNotBlank() }
                    if (avatar != null) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(7.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_nocty_brand_icon),
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(7.dp))
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = TextUnit(if (isCompact) 13f else 15f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = PassportPalette.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = TextUnit(if (isCompact) 9f else 10f, TextUnitType.Sp)
                        ),
                        color = PassportPalette.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PassportMiniStat(
                        label = "DAYS LISTENING",
                        value = "${metrics.daysListening}",
                        isCompact = isCompact,
                        modifier = Modifier.weight(1f)
                    )
                    PassportMiniStat(
                        label = "SONGS PLAYED",
                        value = "${metrics.songsPlayedCount}",
                        isCompact = isCompact,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        rightContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "YOUR YEAR,\nSTAMPED",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = TextUnit(if (isCompact) 15f else 18f, TextUnitType.Sp),
                            lineHeight = TextUnit(if (isCompact) 18f else 21f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = PassportPalette.InkDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isIndonesian) "Bulan aktif terstempel otomatis" else "Active listening months stamped",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = TextUnit(if (isCompact) 9f else 10f, TextUnitType.Sp)
                        ),
                        color = PassportPalette.InkMuted,
                        maxLines = 2
                    )
                }

                // 12-Month Stamp Grid (JAN-DEC)
                val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (rowIdx in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                        ) {
                            for (colIdx in 0 until 3) {
                                val mIdx = rowIdx * 3 + colIdx
                                val active = mIdx in metrics.activeMonths
                                val tint = when {
                                    !active -> PassportPalette.InkMuted.copy(alpha = 0.28f)
                                    mIdx % 3 == 0 -> PassportPalette.RoyalBlue
                                    mIdx % 3 == 1 -> PassportPalette.CoralRed
                                    else -> PassportPalette.StampGreen
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isCompact) 26.dp else 30.dp)
                                        .rotate(if (mIdx % 2 == 0) -4f else 4f)
                                        .border(
                                            width = if (active) 1.5.dp else 1.dp,
                                            color = tint,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .background(
                                            if (active) tint.copy(alpha = 0.08f) else Color.Transparent,
                                            RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = months[mIdx],
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = TextUnit(if (isCompact) 9f else 10f, TextUnitType.Sp)
                                        ),
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = tint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Tilted HELLO, my vibe is [Mood] Sticker
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PassportPalette.SunYellow,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, PassportPalette.InkDark.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .rotate(-2.8f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "HELLO, my vibe is",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = TextUnit(if (isCompact) 8.5f else 9.5f, TextUnitType.Sp)
                            ),
                            fontWeight = FontWeight.Bold,
                            color = PassportPalette.InkDark
                        )
                        Text(
                            text = metrics.dominantMood,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = TextUnit(if (isCompact) 13f else 15f, TextUnitType.Sp)
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = PassportPalette.InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun PassportMiniStat(
    label: String,
    value: String,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = TextUnit(if (isCompact) 7f else 8f, TextUnitType.Sp)
            ),
            color = PassportPalette.InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = TextUnit(if (isCompact) 15f else 18f, TextUnitType.Sp),
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.ExtraBold,
            color = PassportPalette.InkDark,
            maxLines = 1
        )
    }
}

@Composable
fun PassportPage02TopTrack(
    metrics: ComputedRecapMetrics,
    isIndonesian: Boolean,
    onPlayTopTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PassportSpreadBookFrame(
        modifier = modifier.testTag("passport_page_02"),
        leftBackgroundColor = PassportPalette.CoralRed,
        rightBackgroundColor = PassportPalette.CreamPaper,
        leftContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "02 TOP TRACK & ARTIST",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = TextUnit(if (isCompact) 8.5f else 10f, TextUnitType.Sp),
                        letterSpacing = TextUnit(0.8f, TextUnitType.Sp)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2
                )

                Column {
                    Text(
                        text = "${metrics.topTrackPlayCount}x",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = TextUnit(if (isCompact) 42f else 54f, TextUnitType.Sp),
                            fontFeatureSettings = "tnum",
                            lineHeight = TextUnit(if (isCompact) 44f else 56f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = if (isIndonesian) "diputar berulang" else "played on repeat",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = TextUnit(if (isCompact) 13f else 15f, TextUnitType.Sp)
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isIndonesian) "ARTIS TERATAS" else "TOP ARTIST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = TextUnit(if (isCompact) 8f else 9f, TextUnitType.Sp)
                        ),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = metrics.topArtistName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = TextUnit(if (isCompact) 14f else 16f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metrics.topGenre,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        rightContent = { isCompact ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = if (isCompact) 10.dp else 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isIndonesian) "KETUK SAMPUL UNTUK PUTAR" else "TAP COVER TO PLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = TextUnit(if (isCompact) 7.5f else 8.5f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.Bold,
                        color = PassportPalette.CoralRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // HD 1000x1000px Clickable Album Cover Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(10.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPlayTopTrack)
                            .testTag("passport_top_track_cover_play")
                    ) {
                        NoctyCoverArt(
                            coverUrl = metrics.hdTopTrackCoverUrl ?: metrics.topTrack.coverUrl,
                            contentDescription = "${metrics.topTrack.title} - ${metrics.topTrack.artist}",
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = if (isIndonesian) "Putar Lagu Teratas" else "Play Top Track",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = metrics.topTrack.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = TextUnit(if (isCompact) 13f else 15f, TextUnitType.Sp)
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = PassportPalette.InkDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metrics.topTrack.artist,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = TextUnit(if (isCompact) 11f else 12f, TextUnitType.Sp)
                            ),
                            color = PassportPalette.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Vertical Barcode Strip along outer right edge
                VerticalPassportBarcode(
                    modifier = Modifier
                        .width(16.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                )
            }
        }
    )
}

@Composable
private fun VerticalPassportBarcode(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        var y = 0f
        var step = 0
        while (y < size.height - 6.dp.toPx()) {
            val h = when (step % 4) {
                0 -> 3.5.dp.toPx()
                1 -> 1.5.dp.toPx()
                2 -> 5.dp.toPx()
                else -> 2.dp.toPx()
            }
            drawRect(
                color = PassportPalette.InkDark.copy(alpha = 0.85f),
                topLeft = Offset(0f, y),
                size = Size(size.width, h)
            )
            y += h + if (step % 2 == 0) 2.5.dp.toPx() else 4.dp.toPx()
            step++
        }
    }
}

@Composable
fun PassportPage03Rhythm(
    metrics: ComputedRecapMetrics,
    isIndonesian: Boolean,
    modifier: Modifier = Modifier
) {
    PassportSpreadBookFrame(
        modifier = modifier.testTag("passport_page_03"),
        leftBackgroundColor = PassportPalette.RoyalBlue,
        rightBackgroundColor = PassportPalette.CreamPaper,
        leftContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "03 YOUR RHYTHM & STREAK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = TextUnit(if (isCompact) 8.5f else 10f, TextUnitType.Sp),
                        letterSpacing = TextUnit(0.8f, TextUnitType.Sp)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2
                )

                Text(
                    text = if (isIndonesian) metrics.favoriteWindowId else metrics.favoriteWindowEn,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = TextUnit(if (isCompact) 16f else 19f, TextUnitType.Sp),
                        lineHeight = TextUnit(if (isCompact) 21f else 24f, TextUnitType.Sp)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = if (isIndonesian) "JAM PUNCAK" else "PEAK HOUR",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = TextUnit(8.5f, TextUnitType.Sp)
                            ),
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = metrics.favoriteHour,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = PassportPalette.SunYellow
                        )
                    }
                }
            }
        },
        rightContent = { isCompact ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp)
            ) {
                // Corner Most Active Day Ink Stamp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .rotate(11f)
                        .border(1.8.dp, PassportPalette.CoralRed, RoundedCornerShape(8.dp))
                        .background(PassportPalette.CoralRed.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = metrics.mostActiveDayShort,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = TextUnit(if (isCompact) 10f else 12f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = PassportPalette.CoralRed
                    )
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "LONGEST STREAK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = TextUnit(if (isCompact) 8.5f else 9.5f, TextUnitType.Sp)
                            ),
                            color = PassportPalette.InkMuted
                        )
                        Text(
                            text = "${metrics.longestStreak}d",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = TextUnit(if (isCompact) 34f else 42f, TextUnitType.Sp),
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = PassportPalette.InkDark
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Glowing Yellow Streak Day Blocks
                        val litBlocks = metrics.longestStreak.coerceIn(1, 7)
                        Row(horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 5.dp)) {
                            for (i in 0 until 7) {
                                val lit = i < litBlocks
                                Box(
                                    modifier = Modifier
                                        .size(if (isCompact) 16.dp else 19.dp)
                                        .then(
                                            if (lit) Modifier.shadow(6.dp, RoundedCornerShape(4.dp), ambientColor = PassportPalette.SunYellow, spotColor = PassportPalette.SunYellow)
                                            else Modifier
                                        )
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (lit) PassportPalette.SunYellow
                                            else PassportPalette.InkDark.copy(alpha = 0.12f)
                                        )
                                )
                            }
                        }
                    }

                    // Weekly Bar Chart (Mon-Sun)
                    val dayLabels = if (isIndonesian) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                    else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isIndonesian) "AKTIVITAS MINGGUAN" else "WEEKLY RHYTHM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = TextUnit(8.5f, TextUnitType.Sp)
                            ),
                            color = PassportPalette.InkMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompact) 88.dp else 108.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            metrics.weeklyBarRatios.forEachIndexed { idx, ratio ->
                                val isPeak = idx == metrics.mostActiveDayIndex
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.Bottom,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.78f)
                                                .fillMaxHeight(ratio.coerceIn(0.14f, 1f))
                                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                                .background(
                                                    if (isPeak) PassportPalette.RoyalBlue
                                                    else PassportPalette.InkDark.copy(alpha = 0.22f)
                                                )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dayLabels[idx],
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = TextUnit(if (isCompact) 7.5f else 8.5f, TextUnitType.Sp)
                                        ),
                                        fontWeight = if (isPeak) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isPeak) PassportPalette.RoyalBlue else PassportPalette.InkMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun PassportPage04Summary(
    metrics: ComputedRecapMetrics,
    isIndonesian: Boolean,
    isSharing: Boolean,
    onSaveAndShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    PassportSpreadBookFrame(
        modifier = modifier.testTag("passport_page_04"),
        leftContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "04 MUSIC SUMMARY & SHARE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = TextUnit(if (isCompact) 8f else 9.5f, TextUnitType.Sp),
                            letterSpacing = TextUnit(0.6f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.Bold,
                        color = PassportPalette.RoyalBlue,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isIndonesian) "Ringkasan Paspor" else "Passport Totals",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = TextUnit(if (isCompact) 15f else 17f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = PassportPalette.InkDark
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)) {
                    SummaryColorPill(
                        value = "${metrics.totalMinutes}",
                        label = if (isIndonesian) "Total Menit Dengar" else "Total Minutes",
                        bgColor = PassportPalette.RoyalBlue,
                        textColor = Color.White,
                        isCompact = isCompact
                    )
                    SummaryColorPill(
                        value = "${metrics.totalLikedCount}",
                        label = if (isIndonesian) "Total Lagu Disukai" else "Liked Songs",
                        bgColor = PassportPalette.CoralRed,
                        textColor = Color.White,
                        isCompact = isCompact
                    )
                    SummaryColorPill(
                        value = "${metrics.artistCount}",
                        label = if (isIndonesian) "Artis Ditemukan" else "Artists Discovered",
                        bgColor = PassportPalette.SunYellow,
                        textColor = PassportPalette.InkDark,
                        isCompact = isCompact
                    )
                }

                Text(
                    text = if (isIndonesian) "Bulan Puncak: ${metrics.peakMonth}" else "Peak Month: ${metrics.peakMonth}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = TextUnit(if (isCompact) 8.5f else 9.5f, TextUnitType.Sp)
                    ),
                    color = PassportPalette.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        rightContent = { isCompact ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "KEEP\nLISTENING",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = TextUnit(if (isCompact) 19f else 23f, TextUnitType.Sp),
                        lineHeight = TextUnit(if (isCompact) 22f else 26f, TextUnitType.Sp)
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = PassportPalette.InkDark,
                    textAlign = TextAlign.Center
                )

                // Circular Ink Stamp "NOCTY PASSPORT" + Gold Wax Seal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 58.dp else 68.dp)
                            .rotate(-10f)
                            .border(2.dp, PassportPalette.RoyalBlue.copy(alpha = 0.85f), CircleShape)
                            .padding(4.dp)
                            .border(1.dp, PassportPalette.RoyalBlue.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NOCTY\nPASSPORT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = TextUnit(if (isCompact) 6.5f else 7.5f, TextUnitType.Sp),
                                lineHeight = TextUnit(9f, TextUnitType.Sp)
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = PassportPalette.RoyalBlue,
                            textAlign = TextAlign.Center
                        )
                    }

                    GoldWaxSealBadge(
                        modifier = Modifier.size(if (isCompact) 56.dp else 66.dp)
                    )
                }

                Button(
                    onClick = onSaveAndShare,
                    enabled = !isSharing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PassportPalette.InkDark,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("passport_save_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSharing) {
                            if (isIndonesian) "Menyiapkan..." else "Exporting..."
                        } else {
                            if (isIndonesian) "Simpan & Bagikan Paspor" else "Save & Share Passport"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = TextUnit(if (isCompact) 10.5f else 11.5f, TextUnitType.Sp)
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    )
}

@Composable
private fun SummaryColorPill(
    value: String,
    label: String,
    bgColor: Color,
    textColor: Color,
    isCompact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isCompact) 7.dp else 9.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = TextUnit(if (isCompact) 16f else 19f, TextUnitType.Sp),
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = TextUnit(if (isCompact) 9f else 10f, TextUnitType.Sp)
                ),
                color = textColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoldWaxSealBadge(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.48f
            val innerR = size.minDimension * 0.41f
            val scalloped = Path()
            val lobes = 14
            for (i in 0 until lobes * 2) {
                val angle = Math.PI * i / lobes
                val rad = if (i % 2 == 0) outerR else innerR
                val px = cx + (rad * cos(angle)).toFloat()
                val py = cy + (rad * sin(angle)).toFloat()
                if (i == 0) scalloped.moveTo(px, py) else scalloped.lineTo(px, py)
            }
            scalloped.close()
            drawPath(
                path = scalloped,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF6DF96),
                        PassportPalette.FoilGold,
                        Color(0xFFA87B22)
                    ),
                    center = Offset(cx * 0.8f, cy * 0.8f),
                    radius = outerR * 1.4f
                )
            )
            drawCircle(
                color = Color(0xFFFFF4CE).copy(alpha = 0.65f),
                radius = outerR * 0.68f,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        Text(
            text = "HI-FI\nSEAL",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = TextUnit(7f, TextUnitType.Sp),
                lineHeight = TextUnit(8.5f, TextUnitType.Sp)
            ),
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF5D4008),
            textAlign = TextAlign.Center
        )
    }
}
