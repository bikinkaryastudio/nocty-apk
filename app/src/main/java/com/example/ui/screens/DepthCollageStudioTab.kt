package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassChip
import com.example.ui.components.NoctyGlassSwitch
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepthCollageStudioTab(
    activeTrack: Track,
    tracksPool: List<Track>,
    lyrics: List<LyricLine>,
    onPlayTrack: (Track, List<Track>) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()

    val selectableTracks = remember(activeTrack, tracksPool) {
        (listOf(activeTrack) + tracksPool).distinctBy { it.id }.take(12)
    }
    var selectedTrack by remember(activeTrack.id) { mutableStateOf(activeTrack) }
    var selectedPreset by remember { mutableStateOf(DepthCollagePreset.URBAN_COLLAGE) }
    var selectedTone by remember { mutableStateOf(DepthPhotoTone.CINEMATIC) }
    var depthEnabled by remember { mutableStateOf(true) }
    var subjectScale by remember { mutableFloatStateOf(1f) }
    var subjectOffsetX by remember { mutableFloatStateOf(0f) }
    var subjectOffsetY by remember { mutableFloatStateOf(0f) }
    var videoDurationSec by remember { mutableIntStateOf(15) }

    var bgPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cutoutBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSegmenting by remember { mutableStateOf(false) }
    var segmentationNotice by remember { mutableStateOf<String?>(null) }

    var isPreviewAnimated by remember { mutableStateOf(false) }
    var previewTimeSec by remember { mutableFloatStateOf(3f) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var isExportingPhoto by remember { mutableStateOf(false) }
    var isExportingVideo by remember { mutableStateOf(false) }
    var videoExportProgress by remember { mutableFloatStateOf(0f) }
    var lastExportResult by remember { mutableStateOf<DepthCollageExportResult?>(null) }

    val typefaceRegular = remember {
        runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular) }.getOrNull()
            ?: Typeface.SANS_SERIF
    }
    val typefaceBold = remember {
        runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }

    val lyricLinesText = remember(lyrics, selectedTrack.id) {
        val synced = lyrics.map { it.text.trim() }.filter { it.isNotEmpty() }
        if (synced.isNotEmpty() && selectedTrack.id == activeTrack.id) {
            synced
        } else {
            listOf(
                selectedTrack.title,
                "Gotta have to always make sure",
                "Listening closely through the night",
                "by ${selectedTrack.artist}"
            )
        }
    }

    LaunchedEffect(selectedTrack.id, selectedTrack.coverUrl) {
        coverBitmap = DepthCollageExporter.loadAlbumCoverBitmap(context, selectedTrack.coverUrl)
    }

    LaunchedEffect(isPreviewAnimated) {
        while (isPreviewAnimated) {
            delay(90L)
            previewTimeSec = (previewTimeSec + 0.09f) % videoDurationSec.toFloat()
        }
    }

    LaunchedEffect(
        bgPhotoBitmap,
        cutoutBitmap,
        coverBitmap,
        selectedTrack.id,
        selectedPreset,
        selectedTone,
        depthEnabled,
        subjectScale,
        subjectOffsetX,
        subjectOffsetY,
        previewTimeSec
    ) {
        val rendered = withContext(Dispatchers.Default) {
            val w = 540
            val h = 960
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val progressFrac = (0.18f + (previewTimeSec / videoDurationSec.toFloat()) * 0.65f).coerceIn(0f, 1f)
            DepthCollageExporter.renderDepthFrame(
                canvas = canvas,
                width = w.toFloat(),
                height = h.toFloat(),
                backgroundPhoto = bgPhotoBitmap,
                foregroundCutout = cutoutBitmap,
                albumCover = coverBitmap,
                track = selectedTrack,
                lyrics = lyricLinesText,
                preset = selectedPreset,
                tone = selectedTone,
                depthEnabled = depthEnabled,
                progressFrac = progressFrac,
                timeSec = previewTimeSec,
                subjectScale = subjectScale,
                subjectOffsetX = subjectOffsetX,
                subjectOffsetY = subjectOffsetY,
                typefaceRegular = typefaceRegular,
                typefaceBold = typefaceBold
            )
            bmp
        }
        previewBitmap = rendered
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isSegmenting = true
                segmentationNotice = null
                val decoded = DepthCollageExporter.decodeScaledUriBitmap(context, uri, maxDim = 1440)
                bgPhotoBitmap = decoded
                if (decoded != null) {
                    val fg = DepthCollageExporter.extractSubjectCutout(context, decoded)
                    cutoutBitmap = fg
                    segmentationNotice = if (fg != null) {
                        if (isIndo) "Subjek 3D berhasil dipisahkan (ML Kit)" else "3D subject separated (ML Kit)"
                    } else {
                        if (isIndo) "Subjek utama tidak terdeteksi — menampilkan kolase 2D" else "No foreground subject detected — showing 2D collage"
                    }
                }
                isSegmenting = false
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live 9:16 3D Depth Stack Preview
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isIndo) "Nocty Depth Collage Studio" else "Nocty Depth Collage Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isIndo) {
                                    "Efek 3D Depth gaya CapCut • Foto HD & Video MP4"
                                } else {
                                    "CapCut-style 3D Depth Layering • HD Photo & MP4 Video"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.lensFill,
                            border = BorderStroke(1.dp, colors.lensBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { isPreviewAnimated = !isPreviewAnimated }
                                .testTag("depth_preview_play_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPreviewAnimated) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isPreviewAnimated) (if (isIndo) "Jeda" else "Pause") else (if (isIndo) "Pratinjau" else "Animate"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(22.dp))
                            .background(Color(0xFF101116))
                            .testTag("depth_collage_preview_canvas"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Depth Collage 9:16 Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                        }

                        if (bgPhotoBitmap == null) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xCC11131A),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 14.dp)
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isIndo) "Pilih Foto Potret Kamu" else "Pick Portrait Photo",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        if (isSegmenting) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.56f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                    Text(
                                        text = if (isIndo) "Memisahkan subjek 3D..." else "Separating 3D subject...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Photo picker + ML Kit cutout status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("depth_pick_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (bgPhotoBitmap == null) {
                                    if (isIndo) "Pilih Foto Galeri" else "Pick Photo"
                                } else {
                                    if (isIndo) "Ganti Foto" else "Change Photo"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (cutoutBitmap != null) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0x2834D399),
                                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "3D Cutout",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF34D399)
                                    )
                                }
                            }
                        }
                    }

                    segmentationNotice?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        // 2. Depth Toggle, Photo Tone, and 3 CapCut Presets
        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (isIndo) "Efek Depth (Subjek di Depan)" else "Depth Effect (Subject in Front)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isIndo) {
                                        "Widget musik melayang di belakang objek orang"
                                    } else {
                                        "Music widgets float seamlessly behind your cutout"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        NoctyGlassSwitch(
                            checked = depthEnabled,
                            onCheckedChange = { depthEnabled = it },
                            modifier = Modifier.testTag("depth_toggle_switch")
                        )
                    }

                    if (depthEnabled && cutoutBitmap != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isIndo) "Atur Posisi & Skala Subjek 3D" else "Adjust 3D Subject Scale & Position",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isIndo) "Reset" else "Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            subjectScale = 1f
                                            subjectOffsetX = 0f
                                            subjectOffsetY = 0f
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("depth_reset_subject_transform")
                                )
                            }
                            Text(
                                text = "${if (isIndo) "Skala" else "Scale"} ${(subjectScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            com.example.ui.components.NoctyGlassSlider(
                                value = subjectScale,
                                onValueChange = { subjectScale = it },
                                valueRange = 0.75f..1.35f,
                                activeColor = colors.accent,
                                modifier = Modifier.testTag("depth_subject_scale_slider")
                            )
                            Text(
                                text = if (isIndo) "Geser Horizontal / Vertikal" else "Horizontal / Vertical Pan",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                com.example.ui.components.NoctyGlassSlider(
                                    value = subjectOffsetX,
                                    onValueChange = { subjectOffsetX = it },
                                    valueRange = -0.25f..0.25f,
                                    activeColor = colors.accent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("depth_subject_x_slider")
                                )
                                com.example.ui.components.NoctyGlassSlider(
                                    value = subjectOffsetY,
                                    onValueChange = { subjectOffsetY = it },
                                    valueRange = -0.25f..0.25f,
                                    activeColor = colors.accent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("depth_subject_y_slider")
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isIndo) "3 Preset Kolase CapCut" else "3 CapCut Collage Presets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DepthCollagePreset.entries.forEach { preset ->
                            val selected = selectedPreset == preset
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.lensFill else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedPreset = preset }
                                    .testTag("depth_preset_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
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
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isIndo) "Tone Foto" else "Photo Tone",
                        style = MaterialTheme.typography.titleSmall,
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
                                onClick = { selectedTone = tone },
                                label = if (isIndo) tone.labelId else tone.labelEn,
                                modifier = Modifier.testTag("depth_tone_${tone.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 3. Song & Lyrics Selector
        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isIndo) "Pilih Lagu & Lirik" else "Select Song & Lyrics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(selectableTracks, key = { it.id }) { itemTrack ->
                            val isSelected = selectedTrack.id == itemTrack.id
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) colors.lensFill else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.accent else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .width(196.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedTrack = itemTrack
                                        onPlayTrack(itemTrack, selectableTracks)
                                    }
                                    .testTag("depth_track_chip_${itemTrack.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = itemTrack.coverUrl,
                                        contentDescription = itemTrack.title,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = itemTrack.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = itemTrack.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Export HD Photo (PNG) & Video (MP4) + Share Intent
        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isIndo) "Ekspor Foto HD & Video Siap Story" else "Export HD Photo & Story Video",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 20, 30).forEach { sec ->
                            NoctyGlassChip(
                                selected = videoDurationSec == sec,
                                onClick = { videoDurationSec = sec },
                                label = "${sec}s MP4",
                                modifier = Modifier.testTag("depth_duration_$sec")
                            )
                        }
                    }

                    if (isExportingVideo) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { videoExportProgress.coerceIn(0f, 1f) },
                                color = NoctyPalette.AuroraViolet,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = if (isIndo) {
                                    "Merender video 3D MP4... ${(videoExportProgress * 100).toInt()}%"
                                } else {
                                    "Rendering 3D MP4 video... ${(videoExportProgress * 100).toInt()}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isExportingPhoto && !isExportingVideo) {
                                    scope.launch {
                                        isExportingPhoto = true
                                        val res = DepthCollageExporter.exportHdPhoto(
                                            context = context,
                                            backgroundPhoto = bgPhotoBitmap,
                                            foregroundCutout = cutoutBitmap,
                                            albumCover = coverBitmap,
                                            track = selectedTrack,
                                            lyrics = lyricLinesText,
                                            preset = selectedPreset,
                                            tone = selectedTone,
                                            depthEnabled = depthEnabled,
                                            subjectScale = subjectScale,
                                            subjectOffsetX = subjectOffsetX,
                                            subjectOffsetY = subjectOffsetY
                                        )
                                        isExportingPhoto = false
                                        res.onSuccess { exported ->
                                            lastExportResult = exported
                                            Toast.makeText(
                                                context,
                                                if (isIndo) "Foto HD tersimpan ke ${exported.displayPath}" else "Saved to ${exported.displayPath}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            enabled = !isExportingPhoto && !isExportingVideo,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("depth_export_photo_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExportingPhoto) "..." else if (isIndo) "Foto HD" else "HD Photo",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (!isExportingPhoto && !isExportingVideo) {
                                    scope.launch {
                                        isExportingVideo = true
                                        videoExportProgress = 0.02f
                                        val res = DepthCollageExporter.exportDepthVideoMp4(
                                            context = context,
                                            backgroundPhoto = bgPhotoBitmap,
                                            foregroundCutout = cutoutBitmap,
                                            albumCover = coverBitmap,
                                            track = selectedTrack,
                                            lyrics = lyricLinesText,
                                            preset = selectedPreset,
                                            tone = selectedTone,
                                            depthEnabled = depthEnabled,
                                            subjectScale = subjectScale,
                                            subjectOffsetX = subjectOffsetX,
                                            subjectOffsetY = subjectOffsetY,
                                            durationSeconds = videoDurationSec,
                                            onProgress = { p -> videoExportProgress = p }
                                        )
                                        isExportingVideo = false
                                        res.onSuccess { exported ->
                                            lastExportResult = exported
                                            Toast.makeText(
                                                context,
                                                if (isIndo) "Video MP4 tersimpan ke ${exported.displayPath}" else "Saved to ${exported.displayPath}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.localizedMessage ?: "Video export failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            enabled = !isExportingPhoto && !isExportingVideo,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NoctyPalette.AuroraViolet,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("depth_export_video_button")
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExportingVideo) "..." else if (isIndo) "Ekspor MP4" else "Export MP4",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    lastExportResult?.let { exported ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Brush.linearGradient(
                                listOf(Color(0x330026FF), Color(0x33C8FF00))
                            ).let { Color(0x22FFFFFF) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    runCatching {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = exported.mimeType
                                            putExtra(Intent.EXTRA_STREAM, exported.uri)
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "${selectedTrack.title} — ${selectedTrack.artist} • Created with NOCTY Depth Collage"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(
                                                share,
                                                if (isIndo) "Bagikan ke TikTok / IG / WhatsApp" else "Share to TikTok / IG / WhatsApp"
                                            )
                                        )
                                    }
                                }
                                .testTag("depth_share_exported_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIndo) "Bagikan ke TikTok / IG / WhatsApp" else "Share to TikTok / IG / WhatsApp",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = exported.displayPath,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
