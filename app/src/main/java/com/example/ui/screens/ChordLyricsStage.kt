package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordLyricsStage(
    track: Track,
    lyrics: List<LyricLine>,
    positionMs: Long,
    offsetMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN

    var transpose by remember(track.id) { mutableIntStateOf(0) }
    var inspectingChord by remember { mutableStateOf<GuitarChordDiagramSpec?>(null) }

    val baseKey = remember(track.id) { detectTrackBaseKey(track) }
    val activeKey = remember(baseKey, transpose) {
        val root = baseKey.substringBefore(" ")
        val modeSuffix = baseKey.substringAfter(" ", "")
        "${transposeChordSymbol(root, transpose)} $modeSuffix".trim()
    }

    val chordLines = remember(track.id, lyrics, transpose) {
        buildSyncedChordsAndLyrics(track = track, lyrics = lyrics, transposeSemitones = transpose)
    }

    val effectivePos = positionMs + offsetMs
    val activeIndex = remember(chordLines, effectivePos) {
        val idx = chordLines.indexOfLast { it.timestampMs <= effectivePos }
        idx.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (chordLines.isNotEmpty() && activeIndex in chordLines.indices) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Key & Transpose Control Bar
        LiquidGlassSurface(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${if (isIndo) "Nada" else "Key"}: $activeKey",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.pillBackground,
                        border = BorderStroke(0.8.dp, colors.glassBorderMid),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { transpose = (transpose - 1).coerceIn(-6, 6) }
                            .testTag("chord_transpose_down")
                    ) {
                        Text(
                            text = "-1",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = if (transpose == 0) "0" else if (transpose > 0) "+$transpose" else "$transpose",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.pillBackground,
                        border = BorderStroke(0.8.dp, colors.glassBorderMid),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { transpose = (transpose + 1).coerceIn(-6, 6) }
                            .testTag("chord_transpose_up")
                    ) {
                        Text(
                            text = "+1",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(chordLines) { idx, line ->
                val isActive = idx == activeIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSeekTo(line.timestampMs) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("chord_lyric_line_$idx"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        line.chords.forEach { anchor ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActive) colors.textPrimary.copy(alpha = 0.22f) else colors.pillBackground,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (isActive) colors.textPrimary.copy(alpha = 0.65f) else colors.glassBorderMid
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        inspectingChord = lookupGuitarChordDiagram(anchor.chord)
                                    }
                                    .testTag("chord_pill_${anchor.chord}")
                            ) {
                                Text(
                                    text = anchor.chord,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isActive) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = line.lyricText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isActive) 19.sp else 16.sp,
                            lineHeight = 25.sp
                        ),
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) colors.textPrimary else colors.textSecondary.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }

    inspectingChord?.let { diagram ->
        Dialog(onDismissRequest = { inspectingChord = null }) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .testTag("guitar_chord_diagram_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = diagram.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isIndo) "Diagram Fretboard Gitar 6-Senar" else "6-String Guitar Fretboard",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = { inspectingChord = null },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_chord_diagram_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textPrimary)
                        }
                    }

                    GuitarChordFretboardCanvas(
                        spec = diagram,
                        lineColor = colors.textSecondary.copy(alpha = 0.55f),
                        dotColor = if (colors.isDark) Color(0xFF0A84FF) else Color(0xFF007AFF),
                        labelColor = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )

                    Text(
                        text = if (isIndo) {
                            "Senar Kiri→Kanan: E A D G B e • X = Senyap • O = Terbuka"
                        } else {
                            "Strings Left→Right: E A D G B e • X = Mute • O = Open"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun GuitarChordFretboardCanvas(
    spec: GuitarChordDiagramSpec,
    lineColor: Color,
    dotColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val topOffset = size.height * 0.16f
        val bottomOffset = size.height * 0.90f
        val leftPad = size.width * 0.18f
        val rightPad = size.width * 0.86f
        val boardW = rightPad - leftPad
        val boardH = bottomOffset - topOffset
        val stringCount = 6
        val fretCount = 5
        val stringGap = boardW / (stringCount - 1)
        val fretGap = boardH / fretCount

        // Draw nut if starting at fret 1, or fret indicator label
        if (spec.baseFret <= 1) {
            drawRect(
                color = labelColor.copy(alpha = 0.88f),
                topLeft = Offset(leftPad - 2f, topOffset - 4f),
                size = Size(boardW + 4f, 8f)
            )
        } else {
            val fretTextPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = labelColor.toArgb()
                textSize = 28f
                isFakeBoldText = true
            }
            drawContext.canvas.nativeCanvas.drawText(
                "${spec.baseFret}fr",
                leftPad - 64f,
                topOffset + fretGap * 0.65f,
                fretTextPaint
            )
        }

        // Draw frets (horizontal lines)
        for (f in 0..fretCount) {
            val y = topOffset + f * fretGap
            drawLine(
                color = lineColor,
                start = Offset(leftPad, y),
                end = Offset(rightPad, y),
                strokeWidth = 2.5f
            )
        }

        // Draw 6 strings (vertical lines, thicker on bass E string)
        for (s in 0 until stringCount) {
            val x = leftPad + s * stringGap
            drawLine(
                color = lineColor.copy(alpha = 0.82f),
                start = Offset(x, topOffset),
                end = Offset(x, bottomOffset),
                strokeWidth = 4.2f - s * 0.45f
            )
        }

        // Optional barre indicator
        spec.barreFret?.let { barre ->
            val relBarre = barre - spec.baseFret + 1
            if (relBarre in 1..fretCount) {
                val firstString = spec.frets.indexOfFirst { it == barre }.coerceAtLeast(0)
                val lastString = spec.frets.indexOfLast { it == barre }.coerceAtLeast(firstString)
                val x1 = leftPad + firstString * stringGap - 14f
                val x2 = leftPad + lastString * stringGap + 14f
                val y = topOffset + (relBarre - 0.5f) * fretGap
                drawRoundRect(
                    color = dotColor.copy(alpha = 0.88f),
                    topLeft = Offset(x1, y - 14f),
                    size = Size(x2 - x1, 28f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }

        val markerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 26f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        val fingerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }

        spec.frets.forEachIndexed { stringIdx, fret ->
            val x = leftPad + stringIdx * stringGap
            when {
                fret < 0 -> {
                    drawContext.canvas.nativeCanvas.drawText("✕", x, topOffset - 16f, markerPaint)
                }
                fret == 0 -> {
                    drawContext.canvas.nativeCanvas.drawText("○", x, topOffset - 16f, markerPaint)
                }
                else -> {
                    val relFret = (fret - spec.baseFret + 1).coerceIn(1, fretCount)
                    val y = topOffset + (relFret - 0.5f) * fretGap
                    drawCircle(
                        color = dotColor,
                        radius = 18f,
                        center = Offset(x, y)
                    )
                    val finger = spec.fingers.getOrElse(stringIdx) { 0 }
                    if (finger > 0) {
                        drawContext.canvas.nativeCanvas.drawText(
                            finger.toString(),
                            x,
                            y + 8f,
                            fingerPaint
                        )
                    }
                }
            }
        }
    }
}
