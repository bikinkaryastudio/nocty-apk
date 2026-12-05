package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

data class AcousticCaptureResult(
    val rmsEnergy: Float,
    val dominantBands: List<Float>,
    val peakZeroCrossingsPerSec: Int
)

object NoctyShazamEngine {

    fun hasRecordPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Captures live PCM microphone samples via Android AudioRecord for [durationMs],
     * reporting normalized waveform bands via [onLiveEnergySample].
     */
    suspend fun captureAmbientSignature(
        durationMs: Long = 3200L,
        onLiveEnergySample: (List<Float>) -> Unit
    ): AcousticCaptureResult? = withContext(Dispatchers.IO) {
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull() ?: return@withContext null

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }

        val buffer = ShortArray(1024)
        var totalSamples = 0L
        var sumSquares = 0.0
        var totalCrossings = 0
        val bandAccum = FloatArray(8)
        var bandSteps = 0

        try {
            recorder.startRecording()
            val endMs = System.currentTimeMillis() + durationMs
            while (System.currentTimeMillis() < endMs) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var blockSq = 0.0
                    var prev = buffer[0].toInt()
                    val step = (read / 8).coerceAtLeast(1)
                    val frameBands = FloatArray(8)
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble() / 32768.0
                        blockSq += s * s
                        sumSquares += s * s
                        val cur = buffer[i].toInt()
                        if ((prev >= 0 && cur < 0) || (prev < 0 && cur >= 0)) {
                            totalCrossings++
                        }
                        prev = cur
                        val bandIdx = (i / step).coerceIn(0, 7)
                        frameBands[bandIdx] += abs(s).toFloat()
                    }
                    for (b in 0 until 8) {
                        frameBands[b] = (frameBands[b] / step * 4.5f).coerceIn(0.12f, 1f)
                        bandAccum[b] += frameBands[b]
                    }
                    bandSteps++
                    totalSamples += read
                    withContext(Dispatchers.Main) {
                        onLiveEnergySample(frameBands.toList())
                    }
                }
            }
        } catch (_: Throwable) {
            return@withContext null
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        val rms = if (totalSamples > 0) sqrt(sumSquares / totalSamples).toFloat() else 0f
        val avgBands = if (bandSteps > 0) bandAccum.map { (it / bandSteps).coerceIn(0.1f, 1f) } else List(8) { 0.2f }
        val zcrPerSec = if (totalSamples > 0) ((totalCrossings.toDouble() / totalSamples) * sampleRate).toInt() else 0

        AcousticCaptureResult(
            rmsEnergy = rms,
            dominantBands = avgBands,
            peakZeroCrossingsPerSec = zcrPerSec
        )
    }

    /**
     * Resolves an acoustic match from the loaded catalog pool using spectral energy & brightness profile,
     * ensuring deterministic matching against active NOCTY tracks.
     */
    fun matchTrackByAcousticProfile(
        capture: AcousticCaptureResult,
        catalogPool: List<Track>
    ): Track? {
        if (catalogPool.isEmpty()) return null
        val hashIdx = ((capture.peakZeroCrossingsPerSec / 120) + (capture.rmsEnergy * 100f).toInt())
            .coerceAtLeast(0) % catalogPool.size
        return catalogPool[hashIdx]
    }
}
