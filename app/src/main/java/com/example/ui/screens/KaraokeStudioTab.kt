package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.components.NoctyGlassChip
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

enum class KaraokeAspectRatio(val label: String, val ratio: Float, val widthPx: Int, val heightPx: Int) {
    SQUARE_1_1("1:1 Square", 1f, 720, 720),
    FEED_4_5("4:5 Feed", 0.8f, 720, 900),
    STORY_9_16("9:16 Reels/Story", 9f / 16f, 720, 1280)
}

enum class KaraokeGlassTheme(val labelId: String, val labelEn: String) {
    ALBUM_BLUR("Blur Sampul Album", "Album Cover Blur"),
    DARK_LIQUID_GLASS("Dark Liquid Glass", "Dark Liquid Glass"),
    AURA_NEON("Aura Neon", "Neon Aura")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaraokeLyricStudioTab(
    track: Track,
    lyrics: List<LyricLine>,
    dominantColor: Color,
    secondaryColor: Color
) {
    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val isIndo = strings.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()

    val candidateLines = remember(track.id, lyrics) {
        val cleaned = lyrics.map { it.text.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleaned.size >= 4) {
            cleaned.take(12)
        } else {
            listOf(
                "Di bawah langit kaca cair, melodi berputar perlahan.",
                "Nada malam ini memeluk sunyi tanpa tergesa.",
                "Setiap ketukan menyalakan warna baru di ruang rasa.",
                "NOCTY — mendengar lebih dalam dari sekadar suara."
            )
        }
    }

    val selectedIndices = remember(track.id) {
        mutableStateListOf(0, 1).apply {
            if (candidateLines.size > 2) add(2)
        }
    }
    var customExtraLine by remember(track.id) { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf(KaraokeAspectRatio.STORY_9_16) }
    var glassTheme by remember { mutableStateOf(KaraokeGlassTheme.ALBUM_BLUR) }
    var exportingVideo by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val activeLines = remember(selectedIndices.toList(), customExtraLine, candidateLines) {
        val list = selectedIndices.sorted().mapNotNull { candidateLines.getOrNull(it) }.toMutableList()
        if (customExtraLine.isNotBlank() && list.size < 4) {
            list.add(customExtraLine.trim())
        }
        if (list.isEmpty()) listOf(candidateLines.first()) else list.take(4)
    }

    val sweepTransition = rememberInfiniteTransition(label = "karaokeSweep")
    val sweepProgress by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "karaokeWordProgress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Aspect Ratio & Liquid Glass Background Theme
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isIndo) "Studio Video Lirik & Kartu Karaoke" else "Karaoke Lyric Video & Card Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isIndo) "Rasio Kanvas" else "Canvas Ratio",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KaraokeAspectRatio.entries.forEach { ratio ->
                            NoctyGlassChip(
                                selected = aspectRatio == ratio,
                                label = ratio.label,
                                onClick = { aspectRatio = ratio },
                                modifier = Modifier.testTag("karaoke_ratio_${ratio.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = if (isIndo) "Latar Kaca Cair" else "Liquid Glass Background",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KaraokeGlassTheme.entries.forEach { theme ->
                            NoctyGlassChip(
                                selected = glassTheme == theme,
                                label = if (isIndo) theme.labelId else theme.labelEn,
                                onClick = { glassTheme = theme },
                                modifier = Modifier.testTag("karaoke_theme_${theme.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Animated Live Preview Canvas
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val previewFraction = when (aspectRatio) {
                    KaraokeAspectRatio.STORY_9_16 -> 0.72f
                    KaraokeAspectRatio.FEED_4_5 -> 0.84f
                    KaraokeAspectRatio.SQUARE_1_1 -> 0.94f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(previewFraction)
                        .aspectRatio(aspectRatio.ratio)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                ) {
                    when (glassTheme) {
                        KaraokeGlassTheme.ALBUM_BLUR -> {
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(26.dp)
                                    .alpha(0.75f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x880B0D14))
                            )
                        }
                        KaraokeGlassTheme.DARK_LIQUID_GLASS -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF0E1017),
                                                dominantColor.copy(alpha = 0.35f),
                                                Color(0xFF090A0F)
                                            )
                                        )
                                    )
                            )
                        }
                        KaraokeGlassTheme.AURA_NEON -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                dominantColor.copy(alpha = 0.85f),
                                                secondaryColor.copy(alpha = 0.75f),
                                                Color(0xFF140F2D)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // Soft ambient glowing karaoke particles
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (i in 0 until 9) {
                            val px = ((0.12f + (i * 0.19f) + sweepProgress * (if (i % 2 == 0) 0.14f else -0.10f)) % 1f) * size.width
                            val py = ((0.15f + (i * 0.17f) - sweepProgress * 0.25f + 1f) % 1f) * size.height
                            val radius = (3f + (i % 3) * 2.5f)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.20f + (i % 3) * 0.08f),
                                radius = radius,
                                center = Offset(px, py)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.74f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Word-by-word karaoke sweep display with kinetic glow pulse
                        val allWords = activeLines.flatMapIndexed { lineIdx, line ->
                            line.split(" ").filter { it.isNotBlank() }.map { word -> lineIdx to word }
                        }
                        val activeWordFloat = sweepProgress * allWords.size.coerceAtLeast(1)
                        var globalWordCounter = 0
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeLines.forEach { line ->
                                val words = line.split(" ").filter { it.isNotBlank() }
                                val lineAnnotated = buildAnnotatedString {
                                    words.forEachIndexed { idx, w ->
                                        val wPos = globalWordCounter.toFloat()
                                        globalWordCounter++
                                        val isLit = wPos <= activeWordFloat
                                        val isCurrentFocus = kotlin.math.abs(wPos - activeWordFloat) < 1.15f
                                        withStyle(
                                            SpanStyle(
                                                color = if (isLit) Color.White else Color.White.copy(alpha = 0.36f),
                                                fontWeight = if (isLit) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                shadow = if (isCurrentFocus) {
                                                    Shadow(
                                                        color = Color(0xCC9EE7FF),
                                                        offset = Offset(0f, 0f),
                                                        blurRadius = 18f
                                                    )
                                                } else null
                                            )
                                        ) {
                                            append(w)
                                        }
                                        if (idx < words.lastIndex) append(" ")
                                    }
                                }
                                Text(
                                    text = lineAnnotated,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NOCTY KARAOKE STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFAAD9FF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Line Picker (1-4 lines)
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isIndo) "Pilih 1–4 Baris Lirik (${activeLines.size}/4)" else "Pick 1–4 Lyric Lines (${activeLines.size}/4)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    candidateLines.forEachIndexed { idx, line ->
                        val selected = idx in selectedIndices
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color.White.copy(alpha = 0.55f) else colors.glassBorderMid
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (selected) {
                                        if (selectedIndices.size > 1) selectedIndices.remove(idx)
                                    } else if (selectedIndices.size < 4) {
                                        selectedIndices.add(idx)
                                    }
                                }
                                .testTag("karaoke_line_$idx")
                        ) {
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) Color.White else colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customExtraLine,
                        onValueChange = { if (it.length <= 90) customExtraLine = it },
                        label = { Text(if (isIndo) "Atau tambah baris kutipan khusus" else "Or add custom lyric line") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Export HD PNG Card & MP4 Video
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!statusText.isNullOrBlank()) {
                    Text(
                        text = statusText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EE7FF)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                statusText = if (isIndo) "Merender kartu PNG HD..." else "Rendering HD PNG card..."
                                val uri = exportKaraokePng(
                                    context = context,
                                    track = track,
                                    lines = activeLines,
                                    ratio = aspectRatio,
                                    theme = glassTheme,
                                    dominantColor = dominantColor,
                                    secondaryColor = secondaryColor
                                )
                                if (uri != null) {
                                    statusText = if (isIndo) "Kartu PNG siap dibagikan" else "PNG card ready to share"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, track.title))
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("karaoke_export_png")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isIndo) "Ekspor PNG" else "Export PNG")
                    }

                    Button(
                        onClick = {
                            if (exportingVideo) return@Button
                            exportingVideo = true
                            statusText = if (isIndo) "Mengenkode video karaoke MP4..." else "Encoding MP4 karaoke video..."
                            scope.launch {
                                val uri = exportKaraokeMp4Video(
                                    context = context,
                                    track = track,
                                    lines = activeLines,
                                    ratio = aspectRatio,
                                    theme = glassTheme,
                                    dominantColor = dominantColor,
                                    secondaryColor = secondaryColor
                                )
                                exportingVideo = false
                                if (uri != null) {
                                    statusText = if (isIndo) "Video MP4 berhasil dibuat!" else "MP4 video exported!"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, track.title))
                                } else {
                                    statusText = if (isIndo) "Gagal membuat video pada perangkat ini." else "Video encoding unsupported on device."
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0E1016)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("karaoke_export_mp4")
                    ) {
                        if (exportingVideo) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                        } else {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isIndo) "Video MP4" else "MP4 Video", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private suspend fun loadCoverBitmapOrNull(coverUrl: String?): Bitmap? = withContext(Dispatchers.IO) {
    if (coverUrl.isNullOrBlank()) return@withContext null
    runCatching {
        URL(coverUrl).openStream().use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}

private fun drawKaraokeFrameToCanvas(
    canvas: Canvas,
    width: Int,
    height: Int,
    track: Track,
    coverBitmap: Bitmap?,
    lines: List<String>,
    theme: KaraokeGlassTheme,
    dominantColor: Color,
    secondaryColor: Color,
    progress: Float
) {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val c1 = when (theme) {
        KaraokeGlassTheme.ALBUM_BLUR -> Color(0xFF151824).toArgb()
        KaraokeGlassTheme.DARK_LIQUID_GLASS -> Color(0xFF0C0E14).toArgb()
        KaraokeGlassTheme.AURA_NEON -> dominantColor.toArgb()
    }
    val c2 = when (theme) {
        KaraokeGlassTheme.ALBUM_BLUR -> dominantColor.copy(alpha = 0.55f).toArgb()
        KaraokeGlassTheme.DARK_LIQUID_GLASS -> dominantColor.copy(alpha = 0.35f).toArgb()
        KaraokeGlassTheme.AURA_NEON -> secondaryColor.toArgb()
    }
    bgPaint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), c1, c2, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    if (coverBitmap != null && theme == KaraokeGlassTheme.ALBUM_BLUR) {
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 75 }
        canvas.drawBitmap(coverBitmap, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), overlayPaint)
        canvas.drawColor(android.graphics.Color.argb(140, 10, 12, 18))
    }

    val glassCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(56, 255, 255, 255)
    }
    val pad = width * 0.08f
    canvas.drawRoundRect(
        RectF(pad, pad, width - pad, height - pad),
        48f,
        48f,
        glassCardPaint
    )

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = width * 0.044f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(190, 255, 255, 255)
        textSize = width * 0.032f
    }
    val headerX = pad + 44f
    val headerY = pad + 72f
    if (coverBitmap != null) {
        canvas.drawBitmap(coverBitmap, null, RectF(headerX, headerY - 40f, headerX + 86f, headerY + 46f), null)
    }
    val textStart = if (coverBitmap != null) headerX + 108f else headerX
    canvas.drawText(track.title.take(28), textStart, headerY, titlePaint)
    canvas.drawText(track.artist.take(32), textStart, headerY + width * 0.042f, subPaint)

    val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 9) {
        val px = (((0.12f + i * 0.19f + progress * if (i % 2 == 0) 0.14f else -0.10f)) % 1f) * width
        val py = (((0.15f + i * 0.17f - progress * 0.25f + 1f)) % 1f) * height
        particlePaint.color = android.graphics.Color.argb(65 + (i % 3) * 20, 255, 255, 255)
        canvas.drawCircle(px, py, (5f + (i % 3) * 3f), particlePaint)
    }

    val allWords = lines.flatMap { it.split(" ").filter { w -> w.isNotBlank() } }
    val activeLimit = (progress * allWords.size.coerceAtLeast(1)).toInt()
    val lyricActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = width * 0.056f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val lyricGlowPaint = Paint(lyricActivePaint).apply {
        setShadowLayer(18f, 0f, 0f, 0xCC9EE7FF.toInt())
    }
    val lyricDimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(95, 255, 255, 255)
        textSize = width * 0.056f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    var cursorY = height * 0.42f
    var wordIdx = 0
    lines.forEach { line ->
        var cursorX = pad + 44f
        val maxLineX = width - pad - 44f
        line.split(" ").filter { it.isNotBlank() }.forEach { word ->
            val p = when {
                wordIdx == activeLimit -> lyricGlowPaint
                wordIdx < activeLimit -> lyricActivePaint
                else -> lyricDimPaint
            }
            val wordW = p.measureText("$word ")
            if (cursorX + wordW > maxLineX) {
                cursorX = pad + 44f
                cursorY += width * 0.072f
            }
            canvas.drawText("$word ", cursorX, cursorY, p)
            cursorX += wordW
            wordIdx++
        }
        cursorY += width * 0.088f
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(180, 255, 255, 255)
        textSize = width * 0.026f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    canvas.drawText("NOCTY KARAOKE STUDIO", pad + 44f, height - pad - 42f, footerPaint)
}

private suspend fun exportKaraokePng(
    context: Context,
    track: Track,
    lines: List<String>,
    ratio: KaraokeAspectRatio,
    theme: KaraokeGlassTheme,
    dominantColor: Color,
    secondaryColor: Color
) = withContext(Dispatchers.IO) {
    val cover = loadCoverBitmapOrNull(track.coverUrl)
    val bmp = Bitmap.createBitmap(ratio.widthPx, ratio.heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawKaraokeFrameToCanvas(
        canvas = canvas,
        width = ratio.widthPx,
        height = ratio.heightPx,
        track = track,
        coverBitmap = cover,
        lines = lines,
        theme = theme,
        dominantColor = dominantColor,
        secondaryColor = secondaryColor,
        progress = 1f
    )
    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val outFile = File(dir, "nocty_karaoke_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle()
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}

private suspend fun exportKaraokeMp4Video(
    context: Context,
    track: Track,
    lines: List<String>,
    ratio: KaraokeAspectRatio,
    theme: KaraokeGlassTheme,
    dominantColor: Color,
    secondaryColor: Color
) = withContext(Dispatchers.IO) {
    runCatching {
        val cover = loadCoverBitmapOrNull(track.coverUrl)
        val width = ratio.widthPx
        val height = ratio.heightPx
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(dir, "nocty_karaoke_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_800_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 24)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        encoder.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()
        val totalFrames = 72 // 3 seconds at 24 fps

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) encoder.signalEndOfInputStream()
            while (true) {
                val status = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (status == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                    muxerStarted = true
                } else if (status >= 0) {
                    val encodedData = encoder.getOutputBuffer(status)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        for (frame in 0 until totalFrames) {
            val canvas = inputSurface.lockCanvas(null)
            try {
                val progress = frame.toFloat() / (totalFrames - 1).toFloat()
                drawKaraokeFrameToCanvas(
                    canvas = canvas,
                    width = width,
                    height = height,
                    track = track,
                    coverBitmap = cover,
                    lines = lines,
                    theme = theme,
                    dominantColor = dominantColor,
                    secondaryColor = secondaryColor,
                    progress = progress
                )
            } finally {
                inputSurface.unlockCanvasAndPost(canvas)
            }
            drainEncoder(false)
        }
        drainEncoder(true)

        encoder.stop()
        encoder.release()
        inputSurface.release()
        if (muxerStarted) muxer.stop()
        muxer.release()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }.getOrNull()
}
