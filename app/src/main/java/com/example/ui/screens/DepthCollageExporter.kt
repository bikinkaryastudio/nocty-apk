package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.R
import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.example.data.remote.NoctyHttp
import com.example.player.NoctyStreamHeaderBridge
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.roundToInt

enum class DepthCollagePreset(
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String
) {
    URBAN_COLLAGE(
        titleId = "Urban Street",
        titleEn = "Urban Street",
        subtitleId = "Cover atas + lirik besar & scrubber bawah",
        subtitleEn = "Top cover + lyric glass & bottom bar"
    ),
    EDITORIAL_MULTI(
        titleId = "Editorial Multi-Card",
        titleEn = "Editorial Multi-Card",
        subtitleId = "6 widget mengambang estetik berlapis",
        subtitleEn = "6 layered floating music cards"
    ),
    AESTHETIC_TILT(
        titleId = "Aesthetic Tilt",
        titleEn = "Aesthetic Tilt",
        subtitleId = "Kartu miring dinamis di belakang subjek",
        subtitleEn = "Dynamic tilted cards behind subject"
    )
}

enum class DepthPhotoTone(val labelId: String, val labelEn: String) {
    CINEMATIC("Sinematik Hangat", "Warm Cinematic"),
    GOLDEN("Golden Hour", "Golden Hour"),
    ORIGINAL("Asli", "Original")
}

data class DepthCollageExportResult(
    val uri: Uri,
    val displayPath: String,
    val mimeType: String
)

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { err ->
        if (cont.isActive) cont.resumeWithException(err)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

object DepthCollageExporter {

    suspend fun decodeScaledUriBitmap(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sampleSize = 1
                val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
                while (maxSide / sampleSize > maxDim) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }.getOrNull()
        }

    suspend fun extractSubjectCutout(context: Context, sourceBitmap: Bitmap): Bitmap? =
        withContext(Dispatchers.Default) {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
            val segmenter = SubjectSegmentation.getClient(options)
            try {
                val inputBitmap = normalizeLowLightForSegmentation(sourceBitmap)
                val inputImage = InputImage.fromBitmap(inputBitmap, 0)
                val result = segmenter.process(inputImage).awaitResult()
                val rawFg = result.foregroundBitmap
                if (inputBitmap !== sourceBitmap) inputBitmap.recycle()
                rawFg?.let { fg ->
                    val argb = fg.copy(Bitmap.Config.ARGB_8888, true)
                    featherCutoutAlphaEdges(argb)
                    argb
                }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { segmenter.close() }
            }
        }

    private fun normalizeLowLightForSegmentation(src: Bitmap): Bitmap {
        val sampleW = 48.coerceAtMost(src.width.coerceAtLeast(1))
        val sampleH = 48.coerceAtMost(src.height.coerceAtLeast(1))
        val thumb = Bitmap.createScaledBitmap(src, sampleW, sampleH, true)
        var lumaSum = 0L
        val total = sampleW * sampleH
        for (y in 0 until sampleH) {
            for (x in 0 until sampleW) {
                val px = thumb.getPixel(x, y)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                lumaSum += ((r * 299 + g * 587 + b * 114) / 1000)
            }
        }
        thumb.recycle()
        val avgLuma = (lumaSum / total.coerceAtLeast(1)).toInt()
        if (avgLuma >= 82) return src

        val boosted = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(boosted)
        val matrix = ColorMatrix(
            floatArrayOf(
                1.24f, 0f, 0f, 0f, 18f,
                0f, 1.24f, 0f, 0f, 18f,
                0f, 0f, 1.24f, 0f, 18f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return boosted
    }

    private fun featherCutoutAlphaEdges(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 4 || h < 4) return
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = pixels.copyOf()
        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val idx = rowOff + x
                val c = pixels[idx]
                val a = (c ushr 24) and 0xFF
                if (a in 1..254) {
                    val aL = (pixels[idx - 1] ushr 24) and 0xFF
                    val aR = (pixels[idx + 1] ushr 24) and 0xFF
                    val aU = (pixels[idx - w] ushr 24) and 0xFF
                    val aD = (pixels[idx + w] ushr 24) and 0xFF
                    val avgA = ((a * 2 + aL + aR + aU + aD) / 6).coerceIn(0, 255)
                    out[idx] = (avgA shl 24) or (c and 0x00FFFFFF)
                }
            }
        }
        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }

    suspend fun loadAlbumCoverBitmap(context: Context, coverUrl: String?): Bitmap? =
        withContext(Dispatchers.IO) {
            if (coverUrl.isNullOrBlank()) return@withContext null
            runCatching {
                val loader = ImageLoader.Builder(context).build()
                val req = ImageRequest.Builder(context)
                    .data(coverUrl)
                    .allowHardware(false)
                    .size(512)
                    .build()
                loader.execute(req).image?.toBitmap()?.copy(Bitmap.Config.ARGB_8888, false)
            }.getOrNull()
        }

    suspend fun exportHdPhoto(
        context: Context,
        backgroundPhoto: Bitmap?,
        foregroundCutout: Bitmap?,
        albumCover: Bitmap?,
        track: Track,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        subjectScale: Float = 1f,
        subjectOffsetX: Float = 0f,
        subjectOffsetY: Float = 0f
    ): Result<DepthCollageExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1920
            val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            val typefaceRegular = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular)
            }.getOrNull() ?: Typeface.SANS_SERIF
            val typefaceBold = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold)
            }.getOrNull() ?: Typeface.DEFAULT_BOLD

            renderDepthFrame(
                canvas = canvas,
                width = w.toFloat(),
                height = h.toFloat(),
                backgroundPhoto = backgroundPhoto,
                foregroundCutout = foregroundCutout,
                albumCover = albumCover,
                track = track,
                lyrics = lyrics,
                preset = preset,
                tone = tone,
                depthEnabled = depthEnabled,
                progressFrac = 0.42f,
                timeSec = 3f,
                subjectScale = subjectScale,
                subjectOffsetX = subjectOffsetX,
                subjectOffsetY = subjectOffsetY,
                typefaceRegular = typefaceRegular,
                typefaceBold = typefaceBold
            )

            val ts = System.currentTimeMillis()
            val fileName = "NOCTY_Collage_$ts.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOCTY")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore image insert failed")

            resolver.openOutputStream(uri)?.use { stream ->
                outBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: error("Failed to open image output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            outBitmap.recycle()

            DepthCollageExportResult(
                uri = uri,
                displayPath = "Pictures/NOCTY/$fileName",
                mimeType = "image/png"
            )
        }
    }

    suspend fun exportDepthVideoMp4(
        context: Context,
        backgroundPhoto: Bitmap?,
        foregroundCutout: Bitmap?,
        albumCover: Bitmap?,
        track: Track,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        subjectScale: Float = 1f,
        subjectOffsetX: Float = 0f,
        subjectOffsetY: Float = 0f,
        durationSeconds: Int = 15,
        onProgress: (Float) -> Unit = {}
    ): Result<DepthCollageExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 720
            val height = 1280
            val fps = 30
            val safeDurationSec = durationSeconds.coerceIn(10, 30)
            val totalFrames = safeDurationSec * fps
            val ts = System.currentTimeMillis()
            val tempVideoFile = File(context.cacheDir, "nocty_depth_tmp_$ts.mp4")

            val typefaceRegular = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular)
            }.getOrNull() ?: Typeface.SANS_SERIF
            val typefaceBold = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold)
            }.getOrNull() ?: Typeface.DEFAULT_BOLD

            // Prepare optional AAC audio source file if track URL/localUri yields AAC track
            val tempAudioFile = prepareTempAudioFileIfPossible(context, track)
            var audioExtractor: MediaExtractor? = null
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            if (tempAudioFile != null && tempAudioFile.exists() && tempAudioFile.length() > 4_096L) {
                runCatching {
                    val ex = MediaExtractor()
                    ex.setDataSource(tempAudioFile.absolutePath)
                    for (i in 0 until ex.trackCount) {
                        val fmt = ex.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime == MediaFormat.MIMETYPE_AUDIO_AAC || mime.contains("mp4a")) {
                            ex.selectTrack(i)
                            audioExtractor = ex
                            audioTrackIndex = i
                            audioFormat = fmt
                            break
                        }
                    }
                    if (audioTrackIndex < 0) ex.release()
                }
            }

            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 4_200_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val muxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerVideoTrack = -1
            var muxerAudioTrack = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            try {
                for (frameIdx in 0 until totalFrames) {
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        val timeSec = frameIdx.toFloat() / fps.toFloat()
                        val progress = frameIdx.toFloat() / totalFrames.toFloat()
                        renderDepthFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            backgroundPhoto = backgroundPhoto,
                            foregroundCutout = foregroundCutout,
                            albumCover = albumCover,
                            track = track,
                            lyrics = lyrics,
                            preset = preset,
                            tone = tone,
                            depthEnabled = depthEnabled,
                            progressFrac = (0.15f + progress * 0.7f).coerceIn(0f, 1f),
                            timeSec = timeSec,
                            subjectScale = subjectScale,
                            subjectOffsetX = subjectOffsetX,
                            subjectOffsetY = subjectOffsetY,
                            typefaceRegular = typefaceRegular,
                            typefaceBold = typefaceBold
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }

                    // Drain encoder output
                    var outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 2_000L)
                    while (outputIndex >= 0 || outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            if (!muxerStarted) {
                                muxerVideoTrack = muxer.addTrack(encoder.outputFormat)
                                audioFormat?.let { fmt ->
                                    runCatching { muxerAudioTrack = muxer.addTrack(fmt) }
                                }
                                muxer.start()
                                muxerStarted = true
                            }
                        } else if (outputIndex >= 0) {
                            val encodedBuf = encoder.getOutputBuffer(outputIndex)
                            if (encodedBuf != null && bufferInfo.size > 0 && muxerStarted &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                encodedBuf.position(bufferInfo.offset)
                                encodedBuf.limit(bufferInfo.offset + bufferInfo.size)
                                bufferInfo.presentationTimeUs = (frameIdx.toLong() * 1_000_000L) / fps
                                muxer.writeSampleData(muxerVideoTrack, encodedBuf, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outputIndex, false)
                        }
                        outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 0L)
                    }
                    if (frameIdx % 6 == 0) {
                        onProgress((frameIdx.toFloat() / totalFrames.toFloat()) * 0.88f)
                    }
                }

                encoder.signalEndOfInputStream()
                var eos = false
                while (!eos) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                        muxerVideoTrack = muxer.addTrack(encoder.outputFormat)
                        audioFormat?.let { fmt -> runCatching { muxerAudioTrack = muxer.addTrack(fmt) } }
                        muxer.start()
                        muxerStarted = true
                    } else if (outIdx >= 0) {
                        val encodedBuf = encoder.getOutputBuffer(outIdx)
                        if (encodedBuf != null && bufferInfo.size > 0 && muxerStarted &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                        ) {
                            encodedBuf.position(bufferInfo.offset)
                            encodedBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(muxerVideoTrack, encodedBuf, bufferInfo)
                        }
                        eos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        encoder.releaseOutputBuffer(outIdx, false)
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        eos = true
                    }
                }

                // Mux AAC audio samples up to durationSeconds
                val extractor = audioExtractor
                if (muxerStarted && muxerAudioTrack >= 0 && extractor != null) {
                    val maxAudioUs = safeDurationSec * 1_000_000L
                    val audioBuf = ByteBuffer.allocate(256 * 1024)
                    val audioInfo = MediaCodec.BufferInfo()
                    while (true) {
                        val sampleSize = extractor.readSampleData(audioBuf, 0)
                        if (sampleSize < 0) break
                        val pts = extractor.sampleTime
                        if (pts > maxAudioUs) break
                        audioInfo.offset = 0
                        audioInfo.size = sampleSize
                        audioInfo.presentationTimeUs = pts
                        audioInfo.flags = extractor.sampleFlags
                        muxer.writeSampleData(muxerAudioTrack, audioBuf, audioInfo)
                        extractor.advance()
                    }
                }
            } finally {
                runCatching { audioExtractor?.release() }
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
                runCatching { inputSurface.release() }
                if (muxerStarted) runCatching { muxer.stop() }
                runCatching { muxer.release() }
                tempAudioFile?.delete()
            }

            onProgress(0.95f)
            val fileName = "NOCTY_Depth_$ts.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NOCTY")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val videoUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore video insert failed")

            resolver.openOutputStream(videoUri)?.use { out ->
                tempVideoFile.inputStream().use { inp -> inp.copyTo(out) }
            } ?: error("Failed to write video to MediaStore")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(videoUri, values, null, null)
            }
            tempVideoFile.delete()
            onProgress(1f)

            DepthCollageExportResult(
                uri = videoUri,
                displayPath = "Movies/NOCTY/$fileName",
                mimeType = "video/mp4"
            )
        }
    }

    private fun prepareTempAudioFileIfPossible(context: Context, track: Track): File? {
        val local = track.localUri?.removePrefix("local:")
        if (!local.isNullOrBlank()) {
            val f = File(local)
            if (f.exists()) return f.copyTo(File(context.cacheDir, "tmp_src_${System.currentTimeMillis()}.m4a"), overwrite = true)
            runCatching {
                val uri = Uri.parse(local)
                val out = File(context.cacheDir, "tmp_src_${System.currentTimeMillis()}.m4a")
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(out).use { o -> inp.copyTo(o) }
                }
                if (out.exists() && out.length() > 2048L) return out
            }
        }
        val url = track.streamUrl?.takeIf { it.startsWith("https://") } ?: return null
        return runCatching {
            val policy = NoctyStreamHeaderBridge.resolvePolicy(url)
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", policy.userAgent)
                .header("Range", "bytes=0-1572864")
                .apply {
                    if (policy.useBrowserReferer) {
                        header("Origin", "https://www.youtube.com")
                        header("Referer", "https://www.youtube.com/")
                    }
                }
                .build()
            NoctyHttp.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val out = File(context.cacheDir, "tmp_stream_${System.currentTimeMillis()}.m4a")
                resp.body?.byteStream()?.use { inp ->
                    FileOutputStream(out).use { o -> inp.copyTo(o) }
                }
                out.takeIf { it.exists() && it.length() > 4096L }
            }
        }.getOrNull()
    }

    fun renderDepthFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        backgroundPhoto: Bitmap?,
        foregroundCutout: Bitmap?,
        albumCover: Bitmap?,
        track: Track,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        progressFrac: Float,
        timeSec: Float,
        subjectScale: Float = 1f,
        subjectOffsetX: Float = 0f,
        subjectOffsetY: Float = 0f,
        typefaceRegular: Typeface = Typeface.SANS_SERIF,
        typefaceBold: Typeface = Typeface.DEFAULT_BOLD
    ) {
        // 1. BACK LAYER: Photo with warm/cinematic tone
        canvas.drawColor(0xFF101116.toInt())
        if (backgroundPhoto != null) {
            drawBitmapCenterCrop(canvas, backgroundPhoto, width, height, applyToneFilter(tone))
        } else {
            val bgGrad = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width, height,
                    intArrayOf(0xFF1A1D29.toInt(), 0xFF0E0F14.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width, height, bgGrad)
        }

        // Subtle atmospheric film vignette
        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(0x28000000, 0x10000000, 0x48000000),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width, height, vignette)

        val safeLyrics = lyrics.ifEmpty {
            listOf(
                "Gotta have to always make sure",
                "Listening closely through the night",
                track.title,
                track.artist
            )
        }

        // 2. MIDDLE LAYER: Floating liquid-glass NOCTY music widgets
        when (preset) {
            DepthCollagePreset.URBAN_COLLAGE -> renderUrbanWidgets(
                canvas, width, height, albumCover, track, safeLyrics, progressFrac, timeSec, typefaceRegular, typefaceBold
            )
            DepthCollagePreset.EDITORIAL_MULTI -> renderEditorialWidgets(
                canvas, width, height, albumCover, track, safeLyrics, progressFrac, timeSec, typefaceRegular, typefaceBold
            )
            DepthCollagePreset.AESTHETIC_TILT -> renderTiltWidgets(
                canvas, width, height, albumCover, track, safeLyrics, progressFrac, timeSec, typefaceRegular, typefaceBold
            )
        }

        // 3. FRONT LAYER: Foreground cutout overlapping widgets when depth effect is enabled
        if (depthEnabled && foregroundCutout != null) {
            canvas.save()
            canvas.translate(width * subjectOffsetX, height * subjectOffsetY)
            canvas.scale(subjectScale, subjectScale, width / 2f, height * 0.6f)
            drawBitmapCenterCrop(canvas, foregroundCutout, width, height, null)
            canvas.restore()
        }
    }

    private fun renderUrbanWidgets(
        canvas: Canvas, w: Float, h: Float, cover: Bitmap?, track: Track,
        lyrics: List<String>, progress: Float, timeSec: Float,
        reg: Typeface, bold: Typeface
    ) {
        // Top-left square album cover
        drawFloatingCoverCard(canvas, w * 0.16f, h * 0.25f, w * 0.28f, -2.5f, cover, track, bold)
        // Mid-left vertical player card
        drawFullPlayerCard(canvas, w * 0.06f, h * 0.44f, w * 0.34f, h * 0.25f, -3f, cover, track, progress, reg, bold)
        // Mid-right frosted synced lyric card
        drawLyricCard(canvas, w * 0.49f, h * 0.26f, w * 0.45f, h * 0.31f, 2.2f, cover, track, lyrics, timeSec, reg, bold, darkBg = false)
        // Bottom-center wide scrubber card
        drawWideScrubberBar(canvas, w * 0.36f, h * 0.72f, w * 0.48f, h * 0.11f, -1.5f, cover, track, progress, reg, bold)
    }

    private fun renderEditorialWidgets(
        canvas: Canvas, w: Float, h: Float, cover: Bitmap?, track: Track,
        lyrics: List<String>, progress: Float, timeSec: Float,
        reg: Typeface, bold: Typeface
    ) {
        // Top-left bright mini pill
        drawBrightMiniPill(canvas, w * 0.18f, h * 0.25f, w * 0.33f, h * 0.065f, -2f, cover, track, reg, bold)
        // Top-right compact square player
        drawCompactSquarePlayer(canvas, w * 0.57f, h * 0.25f, w * 0.26f, h * 0.145f, 3f, cover, track, reg, bold)
        // Mid-left scrolling lyric glass panel
        drawLyricCard(canvas, w * 0.07f, h * 0.33f, w * 0.34f, h * 0.24f, -2.5f, cover, track, lyrics, timeSec, reg, bold, darkBg = false)
        // Mid-right tall player card
        drawFullPlayerCard(canvas, w * 0.63f, h * 0.37f, w * 0.31f, h * 0.22f, 2.5f, cover, track, progress, reg, bold)
        // Bottom-left dark quote card
        drawDarkQuoteCard(canvas, w * 0.16f, h * 0.56f, w * 0.29f, h * 0.115f, -3f, cover, track, lyrics.firstOrNull().orEmpty(), reg, bold)
        // Bottom-right floating square cover
        drawFloatingCoverCard(canvas, w * 0.60f, h * 0.61f, w * 0.17f, 2f, cover, track, bold)
    }

    private fun renderTiltWidgets(
        canvas: Canvas, w: Float, h: Float, cover: Bitmap?, track: Track,
        lyrics: List<String>, progress: Float, timeSec: Float,
        reg: Typeface, bold: Typeface
    ) {
        // Top-left wide tilted scrubber bar
        drawWideScrubberBar(canvas, w * 0.05f, h * 0.22f, w * 0.52f, h * 0.12f, -4.5f, cover, track, progress, reg, bold)
        // Mid-left compact tilted player
        drawCompactSquarePlayer(canvas, w * 0.05f, h * 0.38f, w * 0.32f, h * 0.16f, -5.5f, cover, track, reg, bold)
        // Mid-right tall tilted full player
        drawFullPlayerCard(canvas, w * 0.57f, h * 0.29f, w * 0.37f, h * 0.27f, 5.5f, cover, track, progress, reg, bold)
        // Bottom-left dark tilted lyric card
        drawDarkQuoteCard(canvas, w * 0.14f, h * 0.63f, w * 0.39f, h * 0.15f, -2f, cover, track, lyrics.getOrElse((timeSec / 3f).toInt() % lyrics.size) { lyrics.first() }, reg, bold)
    }

    private fun drawGlassRect(canvas: Canvas, rect: RectF, radius: Float, alphaHex: Int = 0xB8181A20.toInt()) {
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55000000
            setShadowLayer(22f, 0f, 10f, 0x88000000.toInt())
        }
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaHex }
        canvas.drawRoundRect(rect, radius, radius, fill)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, rect.width() * 0.004f)
            color = 0x50FFFFFF
        }
        canvas.drawRoundRect(rect, radius, radius, border)
    }

    private fun drawRoundedCover(canvas: Canvas, rect: RectF, radius: Float, cover: Bitmap?, track: Track, bold: Typeface) {
        canvas.save()
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)
        if (cover != null) {
            val scale = max(rect.width() / cover.width, rect.height() / cover.height)
            val m = Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    rect.left + (rect.width() - cover.width * scale) / 2f,
                    rect.top + (rect.height() - cover.height * scale) / 2f
                )
            }
            canvas.drawBitmap(cover, m, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val p = Paint().apply { color = track.accentHex.toInt() }
            canvas.drawRect(rect, p)
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = bold
                textSize = rect.width() * 0.3f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("N", rect.centerX(), rect.centerY() + tp.textSize * 0.35f, tp)
        }
        canvas.restore()
    }

    private fun drawFloatingCoverCard(
        canvas: Canvas, x: Float, y: Float, size: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, bold: Typeface
    ) {
        val rect = RectF(x, y, x + size, y + size)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44000000
            setShadowLayer(20f, 0f, 10f, 0x88000000.toInt())
        }
        canvas.drawRoundRect(rect, size * 0.1f, size * 0.1f, shadow)
        drawRoundedCover(canvas, rect, size * 0.1f, cover, track, bold)
        canvas.restore()
    }

    private fun drawFullPlayerCard(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, progress: Float, reg: Typeface, bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, w * 0.08f, 0xC6201D1B.toInt())

        val pad = w * 0.08f
        val artSize = minOf(w - pad * 2f, h * 0.56f)
        val artRect = RectF(x + (w - artSize) / 2f, y + pad, x + (w + artSize) / 2f, y + pad + artSize)
        drawRoundedCover(canvas, artRect, w * 0.05f, cover, track, bold)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.068f
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xB8FFFFFF.toInt()
            typeface = reg
            textSize = w * 0.052f
        }
        val ty = artRect.bottom + w * 0.09f
        val truncTitle = TextUtils.ellipsize(track.title, titlePaint, w - pad * 2f, TextUtils.TruncateAt.END).toString()
        val truncArtist = TextUtils.ellipsize(track.artist, artistPaint, w - pad * 2f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(truncTitle, x + pad, ty, titlePaint)
        canvas.drawText(truncArtist, x + pad, ty + w * 0.065f, artistPaint)

        // Progress bar
        val barY = ty + w * 0.115f
        val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFFFF }
        val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(x + pad, barY, x + w - pad, barY + w * 0.018f), 6f, 6f, barBg)
        canvas.drawRoundRect(
            RectF(x + pad, barY, x + pad + (w - pad * 2f) * progress, barY + w * 0.018f),
            6f, 6f, barFg
        )

        // Transport glyphs
        val ctrlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.085f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("<<   ||   >>", rect.centerX(), y + h - pad * 0.65f, ctrlPaint)
        canvas.restore()
    }

    private fun drawLyricCard(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, lyrics: List<String>, timeSec: Float,
        reg: Typeface, bold: Typeface, darkBg: Boolean
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, w * 0.08f, if (darkBg) 0xD9141418.toInt() else 0xB82B231D.toInt())

        val pad = w * 0.08f
        val startIdx = ((timeSec / 3.2f).toInt()).coerceAtLeast(0)
        val linePaintActive = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.066f
        }
        val linePaintDim = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x6EFFFFFF
            typeface = reg
            textSize = w * 0.060f
        }

        var cy = y + pad * 1.2f
        val contentW = (w - pad * 2f).toInt().coerceAtLeast(40)
        for (offset in 0..3) {
            val lineText = lyrics[(startIdx + offset) % lyrics.size]
            val paintToUse = if (offset == 1) linePaintActive else linePaintDim
            val layout = StaticLayout.Builder.obtain(lineText, 0, lineText.length, paintToUse, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            if (cy + layout.height < y + h - w * 0.19f) {
                canvas.save()
                canvas.translate(x + pad, cy)
                layout.draw(canvas)
                canvas.restore()
                cy += layout.height + w * 0.035f
            }
        }

        // Bottom track micro footer
        val miniCovSize = w * 0.11f
        val miniRect = RectF(x + pad, y + h - pad - miniCovSize, x + pad + miniCovSize, y + h - pad)
        drawRoundedCover(canvas, miniRect, miniCovSize * 0.2f, cover, track, bold)
        val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.044f
        }
        val metaSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x9EFFFFFF.toInt()
            typeface = reg
            textSize = w * 0.036f
        }
        val tTrunc = TextUtils.ellipsize(track.title, metaP, w - pad * 3f - miniCovSize, TextUtils.TruncateAt.END).toString()
        val aTrunc = TextUtils.ellipsize(track.artist, metaSub, w - pad * 3f - miniCovSize, TextUtils.TruncateAt.END).toString()
        canvas.drawText(tTrunc, miniRect.right + w * 0.03f, miniRect.top + miniCovSize * 0.45f, metaP)
        canvas.drawText(aTrunc, miniRect.right + w * 0.03f, miniRect.top + miniCovSize * 0.88f, metaSub)
        canvas.restore()
    }

    private fun drawWideScrubberBar(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, progress: Float, reg: Typeface, bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, h * 0.22f, 0xCC1E1F24.toInt())

        val pad = h * 0.16f
        val covSize = h * 0.42f
        val covRect = RectF(x + pad, y + pad, x + pad + covSize, y + pad + covSize)
        drawRoundedCover(canvas, covRect, covSize * 0.22f, cover, track, bold)

        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = h * 0.16f }
        val artistP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt(); typeface = reg; textSize = h * 0.13f }
        canvas.drawText(
            TextUtils.ellipsize(track.title, titleP, w - covSize - pad * 3f, TextUtils.TruncateAt.END).toString(),
            covRect.right + pad * 0.7f, covRect.top + covSize * 0.45f, titleP
        )
        canvas.drawText(
            TextUtils.ellipsize(track.artist, artistP, w - covSize - pad * 3f, TextUtils.TruncateAt.END).toString(),
            covRect.right + pad * 0.7f, covRect.top + covSize * 0.88f, artistP
        )

        val barY = covRect.bottom + pad * 0.45f
        val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFFFF }
        val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(x + pad, barY, x + w - pad, barY + h * 0.045f), 4f, 4f, barBg)
        canvas.drawRoundRect(RectF(x + pad, barY, x + pad + (w - pad * 2f) * progress, barY + h * 0.045f), 4f, 4f, barFg)

        val ctrlP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = bold; textSize = h * 0.19f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("<<   ||   >>", rect.centerX(), y + h - pad * 0.45f, ctrlP)
        canvas.restore()
    }

    private fun drawBrightMiniPill(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, reg: Typeface, bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, h * 0.28f, 0xEAFAF8F2.toInt())
        val pad = h * 0.16f
        val covSize = h - pad * 2f
        val covRect = RectF(x + pad, y + pad, x + pad + covSize, y + pad + covSize)
        drawRoundedCover(canvas, covRect, covSize * 0.2f, cover, track, bold)

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF14151A.toInt(); typeface = bold; textSize = h * 0.25f }
        val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5A5D66.toInt(); typeface = reg; textSize = h * 0.20f }
        canvas.drawText(
            TextUtils.ellipsize(track.title, tp, w - covSize - pad * 3f, TextUtils.TruncateAt.END).toString(),
            covRect.right + pad * 0.6f, y + h * 0.46f, tp
        )
        canvas.drawText(
            TextUtils.ellipsize(track.artist, ap, w - covSize - pad * 3f, TextUtils.TruncateAt.END).toString(),
            covRect.right + pad * 0.6f, y + h * 0.74f, ap
        )
        canvas.restore()
    }

    private fun drawCompactSquarePlayer(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, reg: Typeface, bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, w * 0.14f, 0xCC2A2C32.toInt())
        val pad = w * 0.10f
        val covSize = h * 0.34f
        val covRect = RectF(x + pad, y + pad, x + pad + covSize, y + pad + covSize)
        drawRoundedCover(canvas, covRect, covSize * 0.22f, cover, track, bold)

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = w * 0.092f }
        val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB8FFFFFF.toInt(); typeface = reg; textSize = w * 0.072f }
        canvas.drawText(
            TextUtils.ellipsize(track.title, tp, w - pad * 2f, TextUtils.TruncateAt.END).toString(),
            x + pad, covRect.bottom + h * 0.17f, tp
        )
        canvas.drawText(
            TextUtils.ellipsize(track.artist, ap, w - pad * 2f, TextUtils.TruncateAt.END).toString(),
            x + pad, covRect.bottom + h * 0.29f, ap
        )
        val cp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = bold; textSize = w * 0.11f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("<<   ||   >>", rect.centerX(), y + h - pad * 0.7f, cp)
        canvas.restore()
    }

    private fun drawDarkQuoteCard(
        canvas: Canvas, x: Float, y: Float, w: Float, h: Float, rotDeg: Float,
        cover: Bitmap?, track: Track, quote: String, reg: Typeface, bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.save()
        canvas.rotate(rotDeg, rect.centerX(), rect.centerY())
        drawGlassRect(canvas, rect, w * 0.09f, 0xDF16161B.toInt())
        val pad = w * 0.08f
        val covSize = h * 0.26f
        val covRect = RectF(x + pad, y + pad, x + pad + covSize, y + pad + covSize)
        drawRoundedCover(canvas, covRect, covSize * 0.2f, cover, track, bold)

        val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xD8FFFFFF.toInt(); typeface = reg; textSize = w * 0.048f }
        canvas.drawText(
            TextUtils.ellipsize(track.title, metaP, w - covSize - pad * 3f, TextUtils.TruncateAt.END).toString(),
            covRect.right + pad * 0.5f, covRect.centerY() + metaP.textSize * 0.3f, metaP
        )

        val qPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = w * 0.068f }
        val layout = StaticLayout.Builder.obtain(quote, 0, quote.length, qPaint, (w - pad * 2f).toInt().coerceAtLeast(30))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(x + pad, covRect.bottom + pad * 0.65f)
        layout.draw(canvas)
        canvas.restore()
        canvas.restore()
    }

    private fun applyToneFilter(tone: DepthPhotoTone): ColorMatrixColorFilter? {
        return when (tone) {
            DepthPhotoTone.ORIGINAL -> null
            DepthPhotoTone.CINEMATIC -> ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        1.06f, 0.04f, 0f, 0f, 6f,
                        0.02f, 1.01f, 0f, 0f, 2f,
                        0f, 0.02f, 0.90f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            DepthPhotoTone.GOLDEN -> ColorMatrixColorFilter(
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

    private fun drawBitmapCenterCrop(
        canvas: Canvas,
        bmp: Bitmap,
        targetW: Float,
        targetH: Float,
        filter: ColorMatrixColorFilter?
    ) {
        val scale = max(targetW / bmp.width.toFloat(), targetH / bmp.height.toFloat())
        val dx = (targetW - bmp.width * scale) / 2f
        val dy = (targetH - bmp.height * scale) / 2f
        val m = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = filter
        }
        canvas.drawBitmap(bmp, m, paint)
    }
}
