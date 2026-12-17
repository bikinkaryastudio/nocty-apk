package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import com.example.data.model.TwinListenerSample
import com.example.data.model.TwinRoomUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

/**
 * Real-time listening statistics dashboard shown inside active Twin Public Rooms,
 * displaying active listener peaks via a Jetpack Compose Canvas chart alongside
 * ranked top streamed tracks.
 */
@Composable
fun TwinRoomStatsDashboard(
    twinState: TwinRoomUiState,
    isIndonesian: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    val activeCount = twinState.participants.size.coerceAtLeast(1)
    val peakCount = maxOf(twinState.peakListenerCount, activeCount)
    val streamCount = maxOf(twinState.totalStreamCount, twinState.topStreamedTracks.sumOf { it.playCount })
    val samples = remember(twinState.listenerSamples, activeCount) {
        if (twinState.listenerSamples.size >= 2) {
            twinState.listenerSamples
        } else {
            listOf(
                TwinListenerSample(count = (activeCount - 1).coerceAtLeast(1)),
                TwinListenerSample(count = activeCount)
            )
        }
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        accentBorderColor = NoctyPalette.CyanPrism.copy(alpha = 0.28f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("twin_room_stats_dashboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NoctyPalette.CyanPrism.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = NoctyPalette.CyanPrism,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isIndonesian) "Statistik Room Real-Time" else "Live Listening Stats",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (twinState.isPublic) {
                                if (isIndonesian) "Room Publik Aktif" else "Public Room Telemetry"
                            } else {
                                if (isIndonesian) "Sesi Twin Aktif" else "Live Twin Session"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.14f),
                    border = BorderStroke(0.7.dp, NoctyPalette.SuccessMint.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NoctyPalette.SuccessMint)
                        )
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = NoctyPalette.SuccessMint
                        )
                    }
                }
            }

            // 3 Compact Real-Time Metric Pills: Active, Peak Listeners, Total Streams
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsMetricTile(
                    label = if (isIndonesian) "Pendengar" else "Listeners",
                    value = activeCount.toString(),
                    accent = NoctyPalette.SuccessMint,
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    label = if (isIndonesian) "Puncak Aktif" else "Active Peak",
                    value = peakCount.toString(),
                    accent = NoctyPalette.CyanPrism,
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    label = if (isIndonesian) "Total Putar" else "Streams",
                    value = streamCount.toString(),
                    accent = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            // Active Listener Peaks Sparkline Chart (Jetpack Compose Canvas)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndonesian) "Grafik Puncak Pendengar" else "Active Listener Peaks",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Text(
                        text = if (isIndonesian) "Puncak: $peakCount" else "Peak: $peakCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = NoctyPalette.CyanPrism
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                ) {
                    ListenerPeaksCanvasChart(
                        samples = samples,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }

            // Top Streamed Tracks
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isIndonesian) "Lagu Paling Sering Diputar" else "Top Streamed Tracks",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )

                if (twinState.topStreamedTracks.isEmpty()) {
                    Text(
                        text = if (isIndonesian) {
                            "Putar lagu di room untuk mencatat statistik stream."
                        } else {
                            "Play a track in this room to record live stream stats."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                } else {
                    val allTopTracks = remember(twinState.topStreamedTracks) {
                        twinState.topStreamedTracks.map { it.track }
                    }
                    twinState.topStreamedTracks.take(4).forEachIndexed { idx, stat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable { onPlayTrack(stat.track, allTopTracks) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("twin_top_track_row_${stat.track.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (idx == 0) NoctyPalette.SuccessMint else colors.textSecondary,
                                modifier = Modifier.width(24.dp)
                            )
                            NoctyCoverArt(
                                coverUrl = stat.track.coverUrl,
                                contentDescription = stat.track.title,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stat.track.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stat.track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = NoctyPalette.CyanPrism,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${stat.playCount}x",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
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
private fun StatsMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ListenerPeaksCanvasChart(
    samples: List<TwinListenerSample>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (samples.isEmpty()) return@Canvas
        val minVal = 0f
        val maxVal = (samples.maxOf { it.count }.coerceAtLeast(2)).toFloat()
        val span = (maxVal - minVal).coerceAtLeast(1f)

        // Subtle dashed mid-grid baseline
        drawLine(
            color = Color.White.copy(alpha = 0.12f),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        )

        val stepX = if (samples.size > 1) size.width / (samples.size - 1).toFloat() else size.width
        val points = samples.mapIndexed { idx, sample ->
            val x = if (samples.size > 1) idx * stepX else size.width * 0.5f
            val norm = ((sample.count - minVal) / span).coerceIn(0f, 1f)
            val y = size.height - (norm * size.height * 0.82f + size.height * 0.08f)
            Offset(x, y)
        }

        val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y)
                else {
                    val prev = points[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    NoctyPalette.CyanPrism.copy(alpha = 0.28f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                listOf(
                    NoctyPalette.CyanPrism,
                    NoctyPalette.SuccessMint
                )
            ),
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Peak point highlight dot
        val peakIdx = samples.indices.maxByOrNull { samples[it].count } ?: 0
        val peakPt = points[peakIdx]
        drawCircle(
            color = NoctyPalette.SuccessMint.copy(alpha = 0.28f),
            radius = 7.dp.toPx(),
            center = peakPt
        )
        drawCircle(
            color = Color.White,
            radius = 3.5.dp.toPx(),
            center = peakPt
        )
    }
}
