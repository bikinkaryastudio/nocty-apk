package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Camera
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
import kotlin.math.sin

enum class DepthCollagePreset(
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String
) {
    AURALYS_4CARD(
        titleId = "Auralys 4-Card 3D",
        titleEn = "Auralys 4-Card 3D",
        subtitleId = "4 kartu pemutar kaca miring + kilau sudut",
        subtitleEn = "4 tilted glass player cards + corner glints"
    ),
    APPLE_WARM(
        titleId = "Apple Music Kaca",
        titleEn = "Apple Music Glass",
        subtitleId = "4 kartu iOS hangat bernuansa sampul album",
        subtitleEn = "4 warm tinted iOS cards with volume slider"
    ),
    CAPCUT_LYRIC(
        titleId = "CapCut Lirik + Kartu",
        titleEn = "CapCut Lyric + Cards",
        subtitleId = "1 kartu lirik sinkron + 3 kartu pemutar miring",
        subtitleEn = "1 synced lyric card + 3 tilted music cards"
    ),
    MINIMAL_SILVER(
        titleId = "Silver Editorial",
        titleEn = "Silver Editorial",
        subtitleId = "4 kartu kaca perak modern & kontras tajam",
        subtitleEn = "4 crisp silver glass cards with high contrast"
    )
}

enum class DepthPhotoTone(val labelId: String, val labelEn: String) {
    CINEMATIC("Sinematik Hangat", "Warm Cinematic"),
    GOLDEN("Golden Hour", "Golden Hour"),
    ORIGINAL("Asli", "Original")
}

data class CollageCardSlot(
    val id: Int,
    val labelId: String,
    val labelEn: String,
    val track: Track,
    val normX: Float,
    val normY: Float,
    val rotZ: Float,
    val rotY: Float,
    val widthFrac: Float = 0.42f,
    val progressFrac: Float = 0.48f
)

data class DepthCollageExportResult(
    val uri: Uri,
    val displayPath: String,
    val mimeType: String
)

fun defaultCollageCardSlots(tracksPool: List<Track>, fallbackTrack: Track): List<CollageCardSlot> {
    val distinct = (tracksPool + fallbackTrack).distinctBy { it.id }
    fun pick(index: Int): Track = distinct.getOrElse(index % distinct.size.coerceAtLeast(1)) { fallbackTrack }
    return listOf(
        CollageCardSlot(
            id = 0,
            labelId = "Kiri Atas",
            labelEn = "Top Left",
            track = pick(0),
            normX = 0.045f,
            normY = 0.125f,
            rotZ = -7f,
            rotY = 12f,
            widthFrac = 0.425f,
            progressFrac = 0.56f
        ),
        CollageCardSlot(
            id = 1,
            labelId = "Kanan Atas",
            labelEn = "Top Right",
            track = pick(1),
            normX = 0.530f,
            normY = 0.085f,
            rotZ = 6f,
            rotY = -12f,
            widthFrac = 0.425f,
            progressFrac = 0.62f
        ),
        CollageCardSlot(
            id = 2,
            labelId = "Kiri Bawah",
            labelEn = "Bottom Left",
            track = pick(2),
            normX = 0.040f,
            normY = 0.505f,
            rotZ = -6f,
            rotY = 10f,
            widthFrac = 0.425f,
            progressFrac = 0.38f
        ),
        CollageCardSlot(
            id = 3,
            labelId = "Kanan Bawah",
            labelEn = "Bottom Right",
            track = pick(3),
            normX = 0.535f,
            normY = 0.545f,
            rotZ = 7f,
            rotY = -10f,
            widthFrac = 0.425f,
            progressFrac = 0.44f
        )
    )
}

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
        slots: List<CollageCardSlot>,
        coverBitmaps: Map<String, Bitmap?>,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        showWatermark: Boolean = true,
        exportAsJpeg: Boolean = false,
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
                slots = slots,
                coverBitmaps = coverBitmaps,
                lyrics = lyrics,
                preset = preset,
                tone = tone,
                depthEnabled = depthEnabled,
                showWatermark = showWatermark,
                timeSec = 0f,
                subjectScale = subjectScale,
                subjectOffsetX = subjectOffsetX,
                subjectOffsetY = subjectOffsetY,
                typefaceRegular = typefaceRegular,
                typefaceBold = typefaceBold
            )

            val ts = System.currentTimeMillis()
            val ext = if (exportAsJpeg) "jpg" else "png"
            val mime = if (exportAsJpeg) "image/jpeg" else "image/png"
            val fileName = "NOCTY_Depth_Poster_$ts.$ext"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOCTY")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore image insert failed")

            resolver.openOutputStream(uri)?.use { stream ->
                val fmt = if (exportAsJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                val quality = if (exportAsJpeg) 96 else 100
                outBitmap.compress(fmt, quality, stream)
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
                mimeType = mime
            )
        }
    }

    suspend fun exportDepthVideoMp4(
        context: Context,
        backgroundPhoto: Bitmap?,
        foregroundCutout: Bitmap?,
        slots: List<CollageCardSlot>,
        coverBitmaps: Map<String, Bitmap?>,
        primaryTrack: Track,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        showWatermark: Boolean = true,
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

            val tempAudioFile = prepareTempAudioFileIfPossible(context, primaryTrack)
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
                        renderDepthFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            backgroundPhoto = backgroundPhoto,
                            foregroundCutout = foregroundCutout,
                            slots = slots,
                            coverBitmaps = coverBitmaps,
                            lyrics = lyrics,
                            preset = preset,
                            tone = tone,
                            depthEnabled = depthEnabled,
                            showWatermark = showWatermark,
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
        slots: List<CollageCardSlot>,
        coverBitmaps: Map<String, Bitmap?>,
        lyrics: List<String>,
        preset: DepthCollagePreset,
        tone: DepthPhotoTone,
        depthEnabled: Boolean,
        showWatermark: Boolean = true,
        timeSec: Float = 0f,
        subjectScale: Float = 1f,
        subjectOffsetX: Float = 0f,
        subjectOffsetY: Float = 0f,
        typefaceRegular: Typeface = Typeface.SANS_SERIF,
        typefaceBold: Typeface = Typeface.DEFAULT_BOLD
    ) {
        // LAYER 1 (Background): User full-bleed photo with tone filter & soft vignette
        canvas.drawColor(0xFF101218.toInt())
        if (backgroundPhoto != null) {
            drawBitmapCenterCrop(canvas, backgroundPhoto, width, height, applyToneFilter(tone))
        } else {
            val bgGrad = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width, height,
                    intArrayOf(0xFF1E2638.toInt(), 0xFF10131C.toInt(), 0xFF0A0B10.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width, height, bgGrad)
        }

        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(0x22000000, 0x06000000, 0x42000000),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width, height, vignette)

        // LAYER 2 (Middle): 4 Tilted 3D iOS / Apple Music Player Cards around the subject
        val safeLyrics = lyrics.ifEmpty {
            listOf(
                "Listening closely through the night",
                "And I can take you with me",
                "Underneath the liquid glass sky"
            )
        }
        slots.forEachIndexed { idx, slot ->
            val bobY = if (timeSec > 0f) sin((timeSec * 1.4f + idx * 1.1f).toDouble()).toFloat() * height * 0.005f else 0f
            val cardW = width * slot.widthFrac
            val cardH = cardW * 1.48f
            val cardX = width * slot.normX
            val cardY = height * slot.normY + bobY
            val cover = coverBitmaps[slot.track.coverUrl]

            if (preset == DepthCollagePreset.CAPCUT_LYRIC && idx == 0) {
                drawTiltedCapCutLyricCard(
                    canvas = canvas,
                    x = cardX,
                    y = cardY,
                    w = cardW,
                    h = cardW * 1.54f,
                    rotZ = slot.rotZ,
                    rotY = slot.rotY,
                    cover = cover,
                    track = slot.track,
                    lyrics = safeLyrics,
                    reg = typefaceRegular,
                    bold = typefaceBold
                )
            } else {
                drawTiltedIosMusicCard(
                    canvas = canvas,
                    slotIndex = idx,
                    x = cardX,
                    y = cardY,
                    w = cardW,
                    h = cardH,
                    rotZ = slot.rotZ,
                    rotY = slot.rotY,
                    cover = cover,
                    track = slot.track,
                    progress = slot.progressFrac,
                    preset = preset,
                    reg = typefaceRegular,
                    bold = typefaceBold
                )
            }
        }

        // LAYER 3 (Foreground): ML Kit Subject Cutout pasted directly ON TOP of Layer 2
        if (depthEnabled && foregroundCutout != null) {
            canvas.save()
            canvas.translate(width * subjectOffsetX, height * subjectOffsetY)
            canvas.scale(subjectScale, subjectScale, width / 2f, height * 0.58f)
            drawBitmapCenterCrop(canvas, foregroundCutout, width, height, null)
            canvas.restore()
        }

        // Optional small crisp NOCTY watermark badge at bottom center (like Auralys poster)
        if (showWatermark) {
            drawNoctyWatermark(canvas, width, height, typefaceBold)
        }
    }

    private fun apply3dCardTransform(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        rotZ: Float,
        rotY: Float
    ) {
        val matrix = Matrix()
        val camera = Camera()
        camera.save()
        camera.setLocation(0f, 0f, -12f)
        camera.rotateY(rotY)
        camera.rotateZ(-rotZ)
        camera.getMatrix(matrix)
        camera.restore()
        matrix.preTranslate(-centerX, -centerY)
        matrix.postTranslate(centerX, centerY)
        canvas.concat(matrix)
    }

    private fun drawTiltedIosMusicCard(
        canvas: Canvas,
        slotIndex: Int,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        rotZ: Float,
        rotY: Float,
        cover: Bitmap?,
        track: Track,
        progress: Float,
        preset: DepthCollagePreset,
        reg: Typeface,
        bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        val radius = w * 0.145f
        val artRadius = w * 0.10f
        canvas.save()
        apply3dCardTransform(canvas, rect.centerX(), rect.centerY(), rotZ, rotY)

        // Soft drop shadow
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x58000000
            setShadowLayer(w * 0.09f, 0f, w * 0.045f, 0xA6000000.toInt())
        }
        canvas.drawRoundRect(rect, radius, radius, shadow)

        // Frosted / album-tinted #1E1E22 card surface
        val bgColor = when (preset) {
            DepthCollagePreset.AURALYS_4CARD -> blendColorWithDark(track.accentHex.toInt(), 0xE31E1E22.toInt(), 0.18f)
            DepthCollagePreset.APPLE_WARM -> blendColorWithDark(track.accentHex.toInt(), 0xE61E1E22.toInt(), 0.34f)
            DepthCollagePreset.CAPCUT_LYRIC -> 0xE31E1E22.toInt()
            DepthCollagePreset.MINIMAL_SILVER -> 0xDC3E424B.toInt()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, radius, radius, fill)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.8f, w * 0.0055f)
            color = if (preset == DepthCollagePreset.MINIMAL_SILVER) 0x72FFFFFF else 0x42FFFFFF
        }
        canvas.drawRoundRect(rect, radius, radius, border)

        val pad = w * 0.082f
        val artSize = w - pad * 2f
        val artRect = RectF(x + pad, y + pad, x + pad + artSize, y + pad + artSize)
        drawRoundedCover(canvas, artRect, artRadius, cover, track, bold)

        // Source/Device label ("iPhone" / "Pro3" / "Nocty Audio") + Title & Artist + right Waveform/AirPlay badge
        val sourceLabel = when (preset) {
            DepthCollagePreset.APPLE_WARM -> if (slotIndex % 2 == 0) "iPhone" else "Pro3"
            DepthCollagePreset.AURALYS_4CARD -> when (slotIndex) {
                0 -> "iPhone"
                1 -> "Pro3"
                2 -> "iPhone"
                else -> "Nocty Audio"
            }
            DepthCollagePreset.CAPCUT_LYRIC -> if (slotIndex % 2 == 0) "iPhone" else "Nocty Audio"
            DepthCollagePreset.MINIMAL_SILVER -> "Nocty Audio"
        }

        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x8FFFFFFF.toInt()
            typeface = reg
            textSize = w * 0.048f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.072f
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xA6FFFFFF.toInt()
            typeface = reg
            textSize = w * 0.058f
        }

        val badgeSize = w * 0.135f
        val badgeCx = x + w - pad - badgeSize * 0.5f
        val textMaxW = (w - pad * 2f - badgeSize - w * 0.03f).coerceAtLeast(w * 0.4f)

        val sourceY = artRect.bottom + w * 0.068f
        val titleY = sourceY + w * 0.074f
        val artistY = titleY + w * 0.064f

        canvas.drawText(sourceLabel, x + pad, sourceY, sourcePaint)
        val truncTitle = TextUtils.ellipsize(track.title, titlePaint, textMaxW, TextUtils.TruncateAt.END).toString()
        val truncArtist = TextUtils.ellipsize(track.artist, artistPaint, textMaxW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(truncTitle, x + pad, titleY, titlePaint)
        canvas.drawText(truncArtist, x + pad, artistY, artistPaint)

        // Right-aligned AirPlay / Waveform circle badge
        val badgeCy = (sourceY + artistY) * 0.5f - w * 0.015f
        drawMiniWaveformBadge(canvas, badgeCx, badgeCy, badgeSize * 0.5f)

        // Progress Scrubber Bar + Timestamps (2.44 / -1.04)
        val barY = artistY + w * 0.056f
        val barH = max(2.6f, w * 0.017f)
        val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3DFFFFFF }
        val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF0FFFFFF.toInt() }
        canvas.drawRoundRect(RectF(x + pad, barY, x + w - pad, barY + barH), barH, barH, barBg)
        val fillRight = x + pad + (w - pad * 2f) * progress.coerceIn(0.15f, 0.85f)
        canvas.drawRoundRect(RectF(x + pad, barY, fillRight, barY + barH), barH, barH, barFg)

        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x94FFFFFF.toInt()
            typeface = reg
            textSize = w * 0.042f
        }
        val totalSec = (track.durationMs / 1000L).toInt().coerceAtLeast(164)
        val curSec = (totalSec * progress).toInt()
        val remSec = (totalSec - curSec).coerceAtLeast(18)
        canvas.drawText(formatDotSec(curSec), x + pad, barY + w * 0.058f, timePaint)
        timePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("-${formatDotSec(remSec)}", x + w - pad, barY + w * 0.058f, timePaint)

        // Centered transport icons (<<   ||   >>)
        val ctrlY = barY + w * 0.125f
        drawTransportControls(canvas, rect.centerX(), ctrlY, w * 0.078f, w * 0.185f)

        // Bottom iOS Volume Slider Row with Quiet & Full Speaker Icons
        val volY = y + h - pad * 0.72f
        val spkSize = w * 0.054f
        drawSpeakerIcon(canvas, x + pad + spkSize * 0.45f, volY + barH * 0.45f, spkSize, isFull = false)
        drawSpeakerIcon(canvas, x + w - pad - spkSize * 0.45f, volY + barH * 0.45f, spkSize, isFull = true)
        val volLeft = x + pad + spkSize * 1.15f
        val volRight = x + w - pad - spkSize * 1.15f
        canvas.drawRoundRect(RectF(volLeft, volY, volRight, volY + barH * 0.9f), barH, barH, barBg)
        canvas.drawRoundRect(
            RectF(volLeft, volY, volLeft + (volRight - volLeft) * 0.72f, volY + barH * 0.9f),
            barH, barH, barFg
        )

        // Subtle corner glints on Auralys 4-Card preset
        if (preset == DepthCollagePreset.AURALYS_4CARD) {
            drawCornerSparkle(canvas, x + radius * 0.34f, y + radius * 0.34f, w * 0.048f)
            drawCornerSparkle(canvas, x + w - radius * 0.34f, y + radius * 0.34f, w * 0.040f)
        }

        canvas.restore()
    }

    private fun drawTiltedCapCutLyricCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        rotZ: Float,
        rotY: Float,
        cover: Bitmap?,
        track: Track,
        lyrics: List<String>,
        reg: Typeface,
        bold: Typeface
    ) {
        val rect = RectF(x, y, x + w, y + h)
        val radius = w * 0.095f
        canvas.save()
        apply3dCardTransform(canvas, rect.centerX(), rect.centerY(), rotZ, rotY)

        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x48000000
            setShadowLayer(w * 0.07f, 0f, w * 0.035f, 0x88000000.toInt())
        }
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val cardColor = blendColorWithDark(track.accentHex.toInt(), 0xCC2A221B.toInt(), 0.32f)
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor })
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.5f, w * 0.0045f)
                color = 0x48FFFFFF
            }
        )

        val pad = w * 0.08f
        val covSize = w * 0.14f
        val covRect = RectF(x + pad, y + pad, x + pad + covSize, y + pad + covSize)
        drawRoundedCover(canvas, covRect, covSize * 0.22f, cover, track, bold)

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = w * 0.050f }
        val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt(); typeface = reg; textSize = w * 0.040f }
        canvas.drawText(
            TextUtils.ellipsize(track.title, tp, w - covSize - pad * 2.6f, TextUtils.TruncateAt.END).toString(),
            covRect.right + w * 0.03f, covRect.top + covSize * 0.45f, tp
        )
        canvas.drawText(
            TextUtils.ellipsize(track.artist, ap, w - covSize - pad * 2.6f, TextUtils.TruncateAt.END).toString(),
            covRect.right + w * 0.03f, covRect.top + covSize * 0.90f, ap
        )

        val lineBright = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = w * 0.068f }
        val lineDim = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF; typeface = reg; textSize = w * 0.060f }
        var cy = covRect.bottom + w * 0.08f
        val availW = (w - pad * 2f).toInt().coerceAtLeast(40)
        for (i in 0..3) {
            val text = lyrics[i % lyrics.size]
            val p = if (i == 1) lineBright else lineDim
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, availW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            if (cy + layout.height < y + h - pad) {
                canvas.save()
                canvas.translate(x + pad, cy)
                layout.draw(canvas)
                canvas.restore()
                cy += layout.height + w * 0.04f
            }
        }
        canvas.restore()
    }

    private fun drawTransportControls(canvas: Canvas, cx: Float, cy: Float, iconSize: Float, spacing: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val half = iconSize * 0.5f

        // Previous (<<)
        val prevX = cx - spacing
        for (offset in listOf(0f, half * 0.85f)) {
            val path = Path().apply {
                moveTo(prevX - half + offset, cy)
                lineTo(prevX + half * 0.1f + offset, cy - half * 0.72f)
                lineTo(prevX + half * 0.1f + offset, cy + half * 0.72f)
                close()
            }
            canvas.drawPath(path, p)
        }

        // Pause (||)
        val barW = iconSize * 0.25f
        val barH = iconSize * 0.98f
        canvas.drawRoundRect(RectF(cx - barW * 1.45f, cy - barH * 0.5f, cx - barW * 0.45f, cy + barH * 0.5f), 4f, 4f, p)
        canvas.drawRoundRect(RectF(cx + barW * 0.45f, cy - barH * 0.5f, cx + barW * 1.45f, cy + barH * 0.5f), 4f, 4f, p)

        // Next (>>)
        val nextX = cx + spacing
        for (offset in listOf(-half * 0.85f, 0f)) {
            val path = Path().apply {
                moveTo(nextX + half + offset, cy)
                lineTo(nextX - half * 0.1f + offset, cy - half * 0.72f)
                lineTo(nextX - half * 0.1f + offset, cy + half * 0.72f)
                close()
            }
            canvas.drawPath(path, p)
        }
    }

    private fun drawMiniWaveformBadge(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            strokeCap = Paint.Cap.ROUND
            strokeWidth = max(1.8f, radius * 0.16f)
        }
        val heights = floatArrayOf(0.45f, 0.82f, 0.55f, 0.92f, 0.42f)
        val step = radius * 0.28f
        val startX = cx - step * 2f
        heights.forEachIndexed { idx, frac ->
            val bx = startX + idx * step
            val halfH = radius * 0.50f * frac
            canvas.drawLine(bx, cy - halfH, bx, cy + halfH, barPaint)
        }
    }

    private fun drawSpeakerIcon(canvas: Canvas, cx: Float, cy: Float, size: Float, isFull: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isFull) 0xCCFFFFFF.toInt() else 0xA0FFFFFF.toInt()
        }
        val path = Path().apply {
            moveTo(cx - size * 0.42f, cy - size * 0.18f)
            lineTo(cx - size * 0.16f, cy - size * 0.18f)
            lineTo(cx + size * 0.14f, cy - size * 0.42f)
            lineTo(cx + size * 0.14f, cy + size * 0.42f)
            lineTo(cx - size * 0.16f, cy + size * 0.18f)
            lineTo(cx - size * 0.42f, cy + size * 0.18f)
            close()
        }
        canvas.drawPath(path, paint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paint.color
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = max(1.4f, size * 0.11f)
        }
        val r1 = size * 0.26f
        canvas.drawArc(
            RectF(cx + size * 0.06f - r1, cy - r1, cx + size * 0.06f + r1, cy + r1),
            -45f, 90f, false, arcPaint
        )
        if (isFull) {
            val r2 = size * 0.44f
            canvas.drawArc(
                RectF(cx + size * 0.06f - r2, cy - r2, cx + size * 0.06f + r2, cy + r2),
                -48f, 96f, false, arcPaint
            )
        }
    }

    private fun drawCornerSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
        }
        val thin = r * 0.16f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + thin, cy - thin)
            lineTo(cx + r, cy)
            lineTo(cx + thin, cy + thin)
            lineTo(cx, cy + r)
            lineTo(cx - thin, cy + thin)
            lineTo(cx - r, cy)
            lineTo(cx - thin, cy - thin)
            close()
        }
        canvas.drawPath(path, p)
    }

    private fun drawNoctyWatermark(canvas: Canvas, w: Float, h: Float, bold: Typeface) {
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = w * 0.038f
            letterSpacing = 0.08f
            setShadowLayer(10f, 0f, 3f, 0x99000000.toInt())
        }
        val label = "NOCTY"
        val tw = labelPaint.measureText(label)
        val dotR = w * 0.015f
        val totalW = dotR * 2f + w * 0.016f + tw
        val startX = (w - totalW) * 0.5f
        val baseY = h * 0.955f

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7CE8FF.toInt()
            setShadowLayer(10f, 0f, 2f, 0x88000000.toInt())
        }
        canvas.drawCircle(startX + dotR, baseY - w * 0.012f, dotR, badgePaint)
        canvas.drawText(label, startX + dotR * 2f + w * 0.016f, baseY, labelPaint)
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
                textSize = rect.width() * 0.34f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                track.title.take(1).uppercase().ifEmpty { "N" },
                rect.centerX(),
                rect.centerY() + tp.textSize * 0.35f,
                tp
            )
        }
        canvas.restore()
    }

    private fun blendColorWithDark(accent: Int, darkBase: Int, factor: Float): Int {
        val a = Color.alpha(darkBase)
        val r = (Color.red(darkBase) * (1f - factor) + Color.red(accent) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(darkBase) * (1f - factor) + Color.green(accent) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(darkBase) * (1f - factor) + Color.blue(accent) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun formatDotSec(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return "%d.%02d".format(m, s)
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
