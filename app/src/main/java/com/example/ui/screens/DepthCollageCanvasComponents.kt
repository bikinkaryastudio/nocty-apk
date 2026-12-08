package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Track
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSlider
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlin.math.roundToInt

@Composable
internal fun InteractiveTiltedMusicCard(
    slot: CollageCardSlot,
    index: Int,
    preset: DepthCollagePreset,
    coverBitmap: Bitmap?,
    lyrics: List<String>,
    cardWidth: Dp,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    isSelected: Boolean,
    onTap: () -> Unit,
    onDragDelta: (deltaNormX: Float, deltaNormY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val cardHeight = if (preset == DepthCollagePreset.CAPCUT_LYRIC && index == 0) {
        cardWidth * 1.52f
    } else {
        cardWidth * 1.44f
    }
    val cornerRadius = cardWidth * 0.095f
    val pad = cardWidth * 0.075f
    val cardBg = when (preset) {
        DepthCollagePreset.AURALYS_4CARD -> Color(0xD81B2028)
        DepthCollagePreset.APPLE_WARM -> blendCardTint(slot.track.accentColor, Color(0xD81E1A16), 0.34f)
        DepthCollagePreset.CAPCUT_LYRIC -> Color(0xDC1C1917)
        DepthCollagePreset.MINIMAL_SILVER -> Color(0xD8484D56)
    }
    val borderColor = when {
        isSelected -> NoctyPalette.CyanPrism
        preset == DepthCollagePreset.MINIMAL_SILVER -> Color.White.copy(alpha = 0.48f)
        else -> Color.White.copy(alpha = 0.28f)
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                rotationZ = slot.rotZ
                rotationY = slot.rotY * 0.72f
                cameraDistance = 14f * density.density
            }
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(cardBg)
            .border(if (isSelected) 1.5.dp else 0.8.dp, borderColor, RoundedCornerShape(cornerRadius))
            .pointerInput(slot.id, canvasWidthPx, canvasHeightPx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val dx = dragAmount.x / canvasWidthPx.coerceAtLeast(1f)
                    val dy = dragAmount.y / canvasHeightPx.coerceAtLeast(1f)
                    onDragDelta(dx, dy)
                }
            }
            .clickable(onClick = onTap)
            .testTag("depth_card_slot_$index")
    ) {
        if (preset == DepthCollagePreset.CAPCUT_LYRIC && index == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CardAlbumArtwork(
                        coverBitmap = coverBitmap,
                        track = slot.track,
                        modifier = Modifier
                            .size(cardWidth * 0.16f)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.track.title,
                            fontSize = (cardWidth.value * 0.056f).coerceIn(7f, 11f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slot.track.artist,
                            fontSize = (cardWidth.value * 0.044f).coerceIn(6f, 9f).sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                lyrics.take(4).forEachIndexed { lineIdx, line ->
                    Text(
                        text = line,
                        fontSize = (cardWidth.value * 0.064f).coerceIn(8f, 12f).sp,
                        fontWeight = if (lineIdx == 1) FontWeight.Bold else FontWeight.Medium,
                        lineHeight = (cardWidth.value * 0.078f).coerceIn(10f, 14f).sp,
                        color = if (lineIdx == 1) Color.White else Color.White.copy(alpha = 0.45f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                CardAlbumArtwork(
                    coverBitmap = coverBitmap,
                    track = slot.track,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(cardWidth * 0.055f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (preset == DepthCollagePreset.APPLE_WARM) "iPhone" else "~ NOCTY",
                        fontSize = (cardWidth.value * 0.042f).coerceIn(5.5f, 8.5f).sp,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size((cardWidth.value * 0.075f).coerceIn(7f, 12f).dp)
                    )
                }

                Column {
                    Text(
                        text = slot.track.title,
                        fontSize = (cardWidth.value * 0.062f).coerceIn(7.5f, 11.5f).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slot.track.artist,
                        fontSize = (cardWidth.value * 0.048f).coerceIn(6f, 9.5f).sp,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scrubber bar + timestamps
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slot.progressFrac.coerceIn(0.15f, 0.85f))
                                .fillMaxHeight()
                                .background(Color.White)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val totalSec = (slot.track.durationMs / 1000L).toInt().coerceAtLeast(150)
                        val cur = (totalSec * slot.progressFrac).roundToInt()
                        val rem = (totalSec - cur).coerceAtLeast(15)
                        Text(
                            text = "%d:%02d".format(cur / 60, cur % 60),
                            fontSize = (cardWidth.value * 0.036f).coerceIn(5f, 7.5f).sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                        Text(
                            text = "-%d:%02d".format(rem / 60, rem % 60),
                            fontSize = (cardWidth.value * 0.036f).coerceIn(5f, 7.5f).sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }

                // Transport Controls << || >>
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconDp = (cardWidth.value * 0.11f).coerceIn(10f, 16f).dp
                    Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconDp))
                    Icon(Icons.Rounded.Pause, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconDp))
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconDp))
                }

                // Mini Volume Slider Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pad * 0.6f)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.90f))
                    )
                }
            }
        }

        // Subtle corner glints in Auralys 4-Card preset
        if (preset == DepthCollagePreset.AURALYS_4CARD) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.width * 0.05f
                drawSparkle(Offset(cornerRadius.toPx() * 0.35f, cornerRadius.toPx() * 0.35f), r)
                drawSparkle(Offset(size.width - cornerRadius.toPx() * 0.35f, cornerRadius.toPx() * 0.35f), r * 0.85f)
            }
        }
    }
}

@Composable
private fun CardAlbumArtwork(
    coverBitmap: Bitmap?,
    track: Track,
    modifier: Modifier = Modifier
) {
    if (coverBitmap != null) {
        Image(
            bitmap = coverBitmap.asImageBitmap(),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        NoctyCoverArt(
            coverUrl = track.coverUrl,
            contentDescription = track.title,
            modifier = modifier
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(center: Offset, r: Float) {
    val thin = r * 0.16f
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + thin, center.y - thin)
        lineTo(center.x + r, center.y)
        lineTo(center.x + thin, center.y + thin)
        lineTo(center.x, center.y + r)
        lineTo(center.x - thin, center.y + thin)
        lineTo(center.x - r, center.y)
        lineTo(center.x - thin, center.y - thin)
        close()
    }
    drawPath(path, Color.White.copy(alpha = 0.88f))
}

private fun blendCardTint(accent: Color, darkBase: Color, factor: Float): Color {
    return Color(
        red = darkBase.red * (1f - factor) + accent.red * factor,
        green = darkBase.green * (1f - factor) + accent.green * factor,
        blue = darkBase.blue * (1f - factor) + accent.blue * factor,
        alpha = darkBase.alpha
    )
}

@Composable
internal fun DepthSongPickerSheetContent(
    isIndo: Boolean,
    slots: List<CollageCardSlot>,
    activeCardIndex: Int,
    selectableTracks: List<Track>,
    onSelectCardSlot: (Int) -> Unit,
    onAssignTrackToSlot: (Int, Track) -> Unit,
    onResetPositions: () -> Unit
) {
    val colors = NoctyTheme.colors
    val currentSlot = slots.getOrNull(activeCardIndex) ?: slots.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isIndo) "Pilih Lagu Untuk 4 Kartu" else "Assign Songs to 4 Cards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Surface(
                shape = CircleShape,
                color = colors.pillBackground,
                border = BorderStroke(1.dp, colors.glassBorderMid),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onResetPositions)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isIndo) "Reset Posisi" else "Reset Layout",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(slots) { idx, slot ->
                val selected = idx == activeCardIndex
                NoctyGlassChip(
                    selected = selected,
                    onClick = { onSelectCardSlot(idx) },
                    label = "${idx + 1}. ${if (isIndo) slot.labelId else slot.labelEn}",
                    modifier = Modifier.testTag("depth_slot_chip_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(selectableTracks, key = { "pick_${it.id}" }) { track ->
                val isAssigned = currentSlot.track.id == track.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isAssigned) colors.lensFill else colors.pillBackground,
                    border = BorderStroke(1.dp, if (isAssigned) colors.accent else colors.glassBorderMid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onAssignTrackToSlot(activeCardIndex, track) }
                        .testTag("depth_track_chip_${track.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoctyCoverArt(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isAssigned) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DepthEffectSheetContent(
    isIndo: Boolean,
    depthEnabled: Boolean,
    hasCutout: Boolean,
    segmentationNotice: String?,
    subjectScale: Float,
    subjectOffsetX: Float,
    subjectOffsetY: Float,
    onToggleDepth: (Boolean) -> Unit,
    onScaleChange: (Float) -> Unit,
    onOffsetXChange: (Float) -> Unit,
    onOffsetYChange: (Float) -> Unit,
    onResetTransform: () -> Unit
) {
    val colors = NoctyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = colors.accent)
                Column {
                    Text(
                        text = if (isIndo) "Efek 3D Depth (Subjek di Depan)" else "3D Depth Effect (Subject in Front)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = segmentationNotice ?: if (hasCutout) {
                            if (isIndo) "Cutout subjek ML Kit aktif di lapisan depan" else "ML Kit foreground cutout active"
                        } else {
                            if (isIndo) "Pilih foto potret untuk memisahkan subjek 3D" else "Pick a portrait photo to extract 3D cutout"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
            NoctyGlassSwitch(
                checked = depthEnabled,
                onCheckedChange = onToggleDepth,
                modifier = Modifier.testTag("depth_toggle_switch")
            )
        }

        if (depthEnabled && hasCutout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isIndo) "Skala & Posisi Subjek 3D" else "3D Subject Scale & Position",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onResetTransform)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("depth_reset_subject_transform")
                )
            }
            NoctyGlassSlider(
                value = subjectScale,
                onValueChange = onScaleChange,
                valueRange = 0.85f..1.25f,
                activeColor = colors.accent,
                modifier = Modifier.testTag("depth_subject_scale_slider")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoctyGlassSlider(
                    value = subjectOffsetX,
                    onValueChange = onOffsetXChange,
                    valueRange = -0.20f..0.20f,
                    activeColor = colors.accent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("depth_subject_x_slider")
                )
                NoctyGlassSlider(
                    value = subjectOffsetY,
                    onValueChange = onOffsetYChange,
                    valueRange = -0.20f..0.20f,
                    activeColor = colors.accent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("depth_subject_y_slider")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DepthStyleSheetContent(
    isIndo: Boolean,
    selectedPreset: DepthCollagePreset,
    selectedTone: DepthPhotoTone,
    showWatermark: Boolean,
    exportAsJpeg: Boolean,
    isExportingVideo: Boolean,
    videoExportProgress: Float,
    onSelectPreset: (DepthCollagePreset) -> Unit,
    onSelectTone: (DepthPhotoTone) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onSelectExportFormat: (Boolean) -> Unit,
    onExportVideo: () -> Unit
) {
    val colors = NoctyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isIndo) "Gaya Poster 3D" else "3D Poster Style",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DepthCollagePreset.entries.forEach { preset ->
                val selected = selectedPreset == preset
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) colors.lensFill else colors.pillBackground,
                    border = BorderStroke(1.dp, if (selected) colors.accent else colors.glassBorderMid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectPreset(preset) }
                        .testTag("depth_preset_${preset.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isIndo) preset.titleId else preset.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isIndo) preset.subtitleId else preset.subtitleEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        Text(
            text = if (isIndo) "Tone Foto & Format Ekspor" else "Photo Tone & Export Format",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DepthPhotoTone.entries.forEach { tone ->
                NoctyGlassChip(
                    selected = selectedTone == tone,
                    onClick = { onSelectTone(tone) },
                    label = if (isIndo) tone.labelId else tone.labelEn,
                    modifier = Modifier.testTag("depth_tone_${tone.name.lowercase()}")
                )
            }
            NoctyGlassChip(
                selected = !exportAsJpeg,
                onClick = { onSelectExportFormat(false) },
                label = "PNG 1080×1920"
            )
            NoctyGlassChip(
                selected = exportAsJpeg,
                onClick = { onSelectExportFormat(true) },
                label = "JPEG 1080×1920"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isIndo) "Watermark kecil NOCTY" else "Small NOCTY watermark",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
            NoctyGlassSwitch(checked = showWatermark, onCheckedChange = onToggleWatermark)
        }

        if (isExportingVideo) {
            LinearProgressIndicator(
                progress = { videoExportProgress.coerceIn(0f, 1f) },
                color = NoctyPalette.AuroraViolet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }

        Button(
            onClick = onExportVideo,
            enabled = !isExportingVideo,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = NoctyPalette.AuroraViolet, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("depth_export_video_button")
        ) {
            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isExportingVideo) {
                    if (isIndo) "Merender MP4 ${(videoExportProgress * 100).toInt()}%..." else "Rendering MP4 ${(videoExportProgress * 100).toInt()}%..."
                } else {
                    if (isIndo) "Ekspor Juga Sebagai Video 15s MP4" else "Also Export 15s MP4 Video"
                }
            )
        }
    }
}
