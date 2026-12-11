package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class DepthToolSheet {
    NONE,
    SONGS,
    DEPTH_EFFECT,
    POSTER_STYLE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepthCollageStudioTab(
    activeTrack: Track,
    tracksPool: List<Track>,
    lyrics: List<LyricLine>,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val selectableTracks = remember(activeTrack, tracksPool) {
        (listOf(activeTrack) + tracksPool).distinctBy { it.id }.take(24)
    }

    var cardSlots by remember(activeTrack.id) {
        mutableStateOf(defaultCollageCardSlots(selectableTracks, activeTrack))
    }
    var activeCardIndex by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(DepthCollagePreset.AURALYS_4CARD) }
    var selectedTone by remember { mutableStateOf(DepthPhotoTone.CINEMATIC) }
    var depthEnabled by remember { mutableStateOf(true) }
    var showWatermark by remember { mutableStateOf(true) }
    var exportAsJpeg by remember { mutableStateOf(false) }

    var subjectScale by remember { mutableFloatStateOf(1f) }
    var subjectOffsetX by remember { mutableFloatStateOf(0f) }
    var subjectOffsetY by remember { mutableFloatStateOf(0f) }

    var bgPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cutoutBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val coverBitmaps = remember { mutableStateMapOf<String, Bitmap?>() }

    var isSegmenting by remember { mutableStateOf(false) }
    var segmentationNotice by remember { mutableStateOf<String?>(null) }
    var activeSheet by remember { mutableStateOf(DepthToolSheet.NONE) }

    var isExportingPhoto by remember { mutableStateOf(false) }
    var isExportingVideo by remember { mutableStateOf(false) }
    var videoExportProgress by remember { mutableFloatStateOf(0f) }
    var lastExportResult by remember { mutableStateOf<DepthCollageExportResult?>(null) }

    val lyricLinesText = remember(lyrics, activeTrack.id) {
        val synced = lyrics.map { it.text.trim() }.filter { it.isNotEmpty() }
        if (synced.isNotEmpty()) synced
        else listOf(
            "And I can take you with me",
            "Underneath the liquid glass sky",
            activeTrack.title,
            activeTrack.artist
        )
    }

    // Load cover bitmaps for all 4 card slots
    LaunchedEffect(cardSlots.map { it.track.coverUrl }) {
        cardSlots.forEach { slot ->
            val url = slot.track.coverUrl
            if (!url.isNullOrBlank() && !coverBitmaps.containsKey(url)) {
                coverBitmaps[url] = DepthCollageExporter.loadAlbumCoverBitmap(context, url)
            }
        }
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
                    if (fg != null) {
                        depthEnabled = true
                    }
                    segmentationNotice = if (fg != null) {
                        if (isIndo) "Subjek 3D berhasil dipisahkan (ML Kit)" else "3D subject separated (ML Kit)"
                    } else {
                        if (isIndo) "Subjek tidak terdeteksi — menampilkan komposisi 2D" else "No subject detected — using 2D composition"
                    }
                }
                isSegmenting = false
            }
        }
    }

    val toneColorFilter = remember(selectedTone) {
        when (selectedTone) {
            DepthPhotoTone.ORIGINAL -> null
            DepthPhotoTone.CINEMATIC -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.06f, 0.04f, 0f, 0f, 6f,
                        0.02f, 1.01f, 0f, 0f, 2f,
                        0f, 0.02f, 0.90f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            DepthPhotoTone.GOLDEN -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.14f, 0.05f, 0f, 0f, 10f,
                        0.03f, 1.04f, 0f, 0f, 4f,
                        0f, 0f, 0.84f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    fun triggerPosterExport() {
        if (isExportingPhoto || isExportingVideo) return
        scope.launch {
            isExportingPhoto = true
            val res = DepthCollageExporter.exportHdPhoto(
                context = context,
                backgroundPhoto = bgPhotoBitmap,
                foregroundCutout = cutoutBitmap,
                slots = cardSlots,
                coverBitmaps = coverBitmaps.toMap(),
                lyrics = lyricLinesText,
                preset = selectedPreset,
                tone = selectedTone,
                depthEnabled = depthEnabled,
                showWatermark = showWatermark,
                exportAsJpeg = exportAsJpeg,
                subjectScale = subjectScale,
                subjectOffsetX = subjectOffsetX,
                subjectOffsetY = subjectOffsetY
            )
            isExportingPhoto = false
            res.onSuccess { exported ->
                lastExportResult = exported
                Toast.makeText(
                    context,
                    if (isIndo) "Poster 9:16 tersimpan ke ${exported.displayPath}" else "9:16 Poster saved to ${exported.displayPath}",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 8.dp)
    ) {
        val isCompactScreen = maxWidth < 360.dp
        val isLargeScreen = maxWidth >= 600.dp
        val headerHorizPad = if (isCompactScreen) 6.dp else 12.dp
        val toolbarHorizPad = if (isCompactScreen) 8.dp else 12.dp
        val toolbarGap = if (isCompactScreen) 5.dp else 8.dp
        val baseTitleSp = when {
            isCompactScreen -> 14f
            isLargeScreen -> 18f
            else -> 16f
        }
        val baseToolSp = when {
            isCompactScreen -> 9.2f
            isLargeScreen -> 11.2f
            else -> 10.2f
        }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Minimalist Top Header: < | Nocty Depth Collage Studio | Simpan Poster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = headerHorizPad, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactScreen) 4.dp else 8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("studio_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary
                )
            }

            var headerTitleFontSp by remember(baseTitleSp) { mutableFloatStateOf(baseTitleSp) }
            Text(
                text = "Nocty Depth Collage Studio",
                fontSize = headerTitleFontSp.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                onTextLayout = { result ->
                    if (result.didOverflowWidth && headerTitleFontSp > 11.5f) {
                        headerTitleFontSp = (headerTitleFontSp - 0.5f).coerceAtLeast(11.5f)
                    }
                },
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = CircleShape,
                color = if (isExportingPhoto) colors.pillBackground else Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = !isExportingPhoto && !isExportingVideo, onClick = ::triggerPosterExport)
                    .testTag("depth_export_photo_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isCompactScreen) 10.dp else 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isExportingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.textPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Color(0xFF0A0B10),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (isExportingPhoto) "..." else if (isIndo) "Simpan Poster" else "Save Poster",
                        fontSize = if (isCompactScreen) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isExportingPhoto) colors.textPrimary else Color(0xFF0A0B10),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 2. Large Center 9:16 3-Layer Interactive Poster Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (isCompactScreen) 10.dp else 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val availW = maxWidth
            val availH = maxHeight
            val targetAspect = 9f / 16f
            val canvasWidth = if (availW / availH > targetAspect) availH * targetAspect else availW
            val canvasHeight = canvasWidth / targetAspect
            val canvasWidthPx = with(density) { canvasWidth.toPx() }
            val canvasHeightPx = with(density) { canvasHeight.toPx() }

            Box(
                modifier = Modifier
                    .width(canvasWidth)
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                    .background(Color(0xFF101218))
                    .testTag("depth_collage_preview_canvas")
            ) {
                // LAYER 1 (zIndex 0): Full-bleed Background User Photo + Vignette
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                ) {
                    val bgBmp = bgPhotoBitmap
                    if (bgBmp != null) {
                        Image(
                            bitmap = bgBmp.asImageBitmap(),
                            contentDescription = "Poster Background",
                            contentScale = ContentScale.Crop,
                            colorFilter = toneColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1E2638), Color(0xFF10131C), Color(0xFF0A0B10))
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.14f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.30f)
                                    )
                                )
                            )
                    )
                }

                // LAYER 2 (zIndex 1): 4 Tilted iOS / Apple Music Player Cards
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                ) {
                    cardSlots.forEachIndexed { idx, slot ->
                        val cardW = canvasWidth * slot.widthFrac
                        val xPx = (slot.normX * canvasWidthPx).roundToInt()
                        val yPx = (slot.normY * canvasHeightPx).roundToInt()
                        InteractiveTiltedMusicCard(
                            slot = slot,
                            index = idx,
                            preset = selectedPreset,
                            coverBitmap = coverBitmaps[slot.track.coverUrl],
                            lyrics = lyricLinesText,
                            cardWidth = cardW,
                            canvasWidthPx = canvasWidthPx,
                            canvasHeightPx = canvasHeightPx,
                            isSelected = activeSheet == DepthToolSheet.SONGS && activeCardIndex == idx,
                            onTap = {
                                activeCardIndex = idx
                                activeSheet = DepthToolSheet.SONGS
                            },
                            onDragDelta = { dx, dy ->
                                cardSlots = cardSlots.mapIndexed { i, current ->
                                    if (i == idx) {
                                        current.copy(
                                            normX = (current.normX + dx).coerceIn(-0.08f, 0.72f),
                                            normY = (current.normY + dy).coerceIn(0.02f, 0.76f)
                                        )
                                    } else {
                                        current
                                    }
                                }
                            },
                            modifier = Modifier.offset { IntOffset(xPx, yPx) }
                        )
                    }
                }

                // LAYER 3 (zIndex 2): Foreground Subject Cutout ABOVE Layer 2 + NOCTY watermark
                val fgBmp = cutoutBitmap
                if (depthEnabled && fgBmp != null) {
                    Image(
                        bitmap = fgBmp.asImageBitmap(),
                        contentDescription = "3D Subject Foreground Cutout",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(2f)
                            .graphicsLayer {
                                translationX = canvasWidthPx * subjectOffsetX
                                translationY = canvasHeightPx * subjectOffsetY
                                scaleX = subjectScale
                                scaleY = subjectScale
                            }
                    )
                }

                if (showWatermark) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .zIndex(2.5f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(NoctyPalette.CyanPrism)
                        )
                        Text(
                            text = "NOCTY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = Color.White
                        )
                    }
                }

                if (bgPhotoBitmap == null) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC11131A),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .zIndex(3f)
                            .clip(CircleShape)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isIndo) "Pilih Foto Potret Kamu" else "Pick Your Portrait Photo",
                                style = MaterialTheme.typography.labelMedium,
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
                            .zIndex(4f)
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = Color.White)
                            Text(
                                text = if (isIndo) "Memisahkan subjek 3D (ML Kit)..." else "Separating 3D subject...",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Optional quick share pill right after exporting
        lastExportResult?.let { exported ->
            Surface(
                shape = CircleShape,
                color = colors.lensFill,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .clickable {
                        runCatching {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = exported.mimeType
                                putExtra(Intent.EXTRA_STREAM, exported.uri)
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${cardSlots.first().track.title} — Created with NOCTY Depth Collage"
                                )
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    share,
                                    if (isIndo) "Bagikan Poster 9:16" else "Share 9:16 Poster"
                                )
                            )
                        }
                    }
                    .testTag("depth_share_exported_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (isIndo) "Bagikan (${exported.displayPath})" else "Share (${exported.displayPath})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Bottom Horizontal Toolbar: + Tambah Foto | ♪ Tambah Lagu | ✨ Efek 3D Depth | 🎨 Gaya Poster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = toolbarHorizPad, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(toolbarGap)
        ) {
            DepthToolbarButton(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = if (isIndo) "+ Tambah Foto" else "+ Add Photo",
                selected = false,
                baseFontSp = baseToolSp,
                isCompact = isCompactScreen,
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("depth_pick_photo_button")
            )
            DepthToolbarButton(
                icon = Icons.Rounded.MusicNote,
                label = if (isIndo) "Tambah Lagu" else "Add Songs",
                selected = activeSheet == DepthToolSheet.SONGS,
                baseFontSp = baseToolSp,
                isCompact = isCompactScreen,
                onClick = { activeSheet = DepthToolSheet.SONGS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("depth_tool_songs")
            )
            DepthToolbarButton(
                icon = Icons.Rounded.AutoAwesome,
                label = if (isIndo) "Efek 3D Depth" else "3D Depth",
                selected = activeSheet == DepthToolSheet.DEPTH_EFFECT,
                baseFontSp = baseToolSp,
                isCompact = isCompactScreen,
                onClick = { activeSheet = DepthToolSheet.DEPTH_EFFECT },
                modifier = Modifier
                    .weight(1f)
                    .testTag("depth_tool_effect")
            )
            DepthToolbarButton(
                icon = Icons.Rounded.Palette,
                label = if (isIndo) "Gaya Poster" else "Poster Style",
                selected = activeSheet == DepthToolSheet.POSTER_STYLE,
                baseFontSp = baseToolSp,
                isCompact = isCompactScreen,
                onClick = { activeSheet = DepthToolSheet.POSTER_STYLE },
                modifier = Modifier
                    .weight(1f)
                    .testTag("depth_tool_style")
            )
        }
    }
    }

    if (activeSheet != DepthToolSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = DepthToolSheet.NONE },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (colors.isDark) Color(0xF515171F) else Color(0xF8FFFFFF)
        ) {
            when (activeSheet) {
                DepthToolSheet.SONGS -> DepthSongPickerSheetContent(
                    isIndo = isIndo,
                    slots = cardSlots,
                    activeCardIndex = activeCardIndex,
                    selectableTracks = selectableTracks,
                    onSelectCardSlot = { activeCardIndex = it },
                    onAssignTrackToSlot = { slotIdx, chosenTrack ->
                        cardSlots = cardSlots.mapIndexed { idx, slot ->
                            if (idx == slotIdx) slot.copy(track = chosenTrack) else slot
                        }
                        onPlayTrack(chosenTrack, selectableTracks)
                    },
                    onResetPositions = {
                        val defaults = defaultCollageCardSlots(selectableTracks, activeTrack)
                        cardSlots = cardSlots.mapIndexed { idx, slot ->
                            val d = defaults.getOrNull(idx)
                            if (d != null) slot.copy(normX = d.normX, normY = d.normY, rotZ = d.rotZ, rotY = d.rotY) else slot
                        }
                    }
                )

                DepthToolSheet.DEPTH_EFFECT -> DepthEffectSheetContent(
                    isIndo = isIndo,
                    depthEnabled = depthEnabled,
                    hasCutout = cutoutBitmap != null,
                    segmentationNotice = segmentationNotice,
                    subjectScale = subjectScale,
                    subjectOffsetX = subjectOffsetX,
                    subjectOffsetY = subjectOffsetY,
                    onToggleDepth = { depthEnabled = it },
                    onScaleChange = { subjectScale = it },
                    onOffsetXChange = { subjectOffsetX = it },
                    onOffsetYChange = { subjectOffsetY = it },
                    onResetTransform = {
                        subjectScale = 1f
                        subjectOffsetX = 0f
                        subjectOffsetY = 0f
                    }
                )

                DepthToolSheet.POSTER_STYLE -> DepthStyleSheetContent(
                    isIndo = isIndo,
                    selectedPreset = selectedPreset,
                    selectedTone = selectedTone,
                    showWatermark = showWatermark,
                    exportAsJpeg = exportAsJpeg,
                    isExportingVideo = isExportingVideo,
                    videoExportProgress = videoExportProgress,
                    onSelectPreset = { selectedPreset = it },
                    onSelectTone = { selectedTone = it },
                    onToggleWatermark = { showWatermark = it },
                    onSelectExportFormat = { exportAsJpeg = it },
                    onExportVideo = {
                        if (!isExportingPhoto && !isExportingVideo) {
                            scope.launch {
                                isExportingVideo = true
                                videoExportProgress = 0.02f
                                val res = DepthCollageExporter.exportDepthVideoMp4(
                                    context = context,
                                    backgroundPhoto = bgPhotoBitmap,
                                    foregroundCutout = cutoutBitmap,
                                    slots = cardSlots,
                                    coverBitmaps = coverBitmaps.toMap(),
                                    primaryTrack = cardSlots.first().track,
                                    lyrics = lyricLinesText,
                                    preset = selectedPreset,
                                    tone = selectedTone,
                                    depthEnabled = depthEnabled,
                                    showWatermark = showWatermark,
                                    subjectScale = subjectScale,
                                    subjectOffsetX = subjectOffsetX,
                                    subjectOffsetY = subjectOffsetY,
                                    durationSeconds = 15,
                                    onProgress = { videoExportProgress = it }
                                )
                                isExportingVideo = false
                                res.onSuccess { exported ->
                                    lastExportResult = exported
                                    activeSheet = DepthToolSheet.NONE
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
                    }
                )

                DepthToolSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun DepthToolbarButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    baseFontSp: Float,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    var fontSp by remember(label, baseFontSp) { mutableFloatStateOf(baseFontSp) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.lensFill else colors.pillBackground,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.glassBorderMid),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 4.dp else 6.dp,
                vertical = if (isCompact) 8.dp else 9.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) colors.accent else colors.textPrimary,
                modifier = Modifier.size(if (isCompact) 17.dp else 19.dp)
            )
            Text(
                text = label,
                fontSize = fontSp.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                onTextLayout = { result ->
                    if (result.didOverflowWidth && fontSp > 7.5f) {
                        fontSp = (fontSp - 0.5f).coerceAtLeast(7.5f)
                    }
                }
            )
        }
    }
}
