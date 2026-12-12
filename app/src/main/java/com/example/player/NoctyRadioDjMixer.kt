package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Coordinates smooth music ducking (20% for transitions, 16% lo-fi bed for 20-40s Mini-Podcasts),
 * soft 0.4s radio chime intro, voice playback without stealing AudioFocus from ExoPlayer,
 * and smooth volume restoration back to 100%.
 */
class NoctyRadioDjMixer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeBroadcastJob: Job? = null
    private var chimePlayer: MediaPlayer? = null
    private var voicePlayer: MediaPlayer? = null
    private var currentDuckVolume: Float = 1.0f

    private val chimeFile: File by lazy {
        File(context.cacheDir, "nocty_dj_soft_chime.wav").also { file ->
            if (!file.exists() || file.length() < 2_000L) {
                writeSoftRadioChimeWav(file)
            }
        }
    }

    fun startBroadcast(
        audioFile: File,
        isMiniPodcast: Boolean,
        onSetMusicDuckVolume: (Float) -> Unit,
        onSpeakingStarted: () -> Unit,
        onFinished: () -> Unit
    ) {
        scope.launch {
            activeBroadcastJob?.cancelAndJoin()
            activeBroadcastJob = launch {
                val duckTarget = if (isMiniPodcast) 0.16f else 0.20f
                try {
                    // 1. Smoothly duck background music down
                    rampVolume(
                        from = currentDuckVolume,
                        to = duckTarget,
                        durationMs = 380L,
                        onStep = { v ->
                            currentDuckVolume = v
                            onSetMusicDuckVolume(v)
                        }
                    )

                    onSpeakingStarted()

                    // 2. Soft 0.4s radio chime before DJ speaks
                    withContext(Dispatchers.IO) {
                        playSingleShotFile(chimeFile, isChime = true)
                    }
                    if (!isActive) return@launch

                    // 3. Play DJ voice audio (short transition or 20-40s Mini-Podcast)
                    withContext(Dispatchers.IO) {
                        playSingleShotFile(audioFile, isChime = false)
                    }
                } finally {
                    // 4. Smoothly restore music back to 100%
                    rampVolume(
                        from = currentDuckVolume,
                        to = 1.0f,
                        durationMs = 450L,
                        onStep = { v ->
                            currentDuckVolume = v
                            onSetMusicDuckVolume(v)
                        }
                    )
                    currentDuckVolume = 1.0f
                    onSetMusicDuckVolume(1.0f)
                    onFinished()
                }
            }
        }
    }

    fun stopBroadcast(onSetMusicDuckVolume: (Float) -> Unit) {
        activeBroadcastJob?.cancel()
        activeBroadcastJob = null
        releasePlayers()
        currentDuckVolume = 1.0f
        onSetMusicDuckVolume(1.0f)
    }

    private suspend fun rampVolume(
        from: Float,
        to: Float,
        durationMs: Long,
        onStep: (Float) -> Unit
    ) {
        val steps = 8
        val stepDelay = (durationMs / steps).coerceAtLeast(25L)
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val eased = t * t * (3f - 2f * t)
            val v = (from + (to - from) * eased).coerceIn(0.10f, 1.0f)
            onStep(v)
            delay(stepDelay)
        }
    }

    private suspend fun playSingleShotFile(file: File, isChime: Boolean) {
        if (!file.exists() || file.length() < 256L) return
        val done = CompletableDeferred<Unit>()
        val player = MediaPlayer()
        if (isChime) chimePlayer = player else voicePlayer = player

        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(
                    if (isChime) AudioAttributes.CONTENT_TYPE_SONIFICATION
                    else AudioAttributes.CONTENT_TYPE_SPEECH
                )
                .build()
            player.setAudioAttributes(attrs)
            player.setDataSource(file.absolutePath)
            val vol = if (isChime) 0.34f else 1.0f
            player.setVolume(vol, vol)
            player.setOnCompletionListener {
                if (!done.isCompleted) done.complete(Unit)
            }
            player.setOnErrorListener { _, _, _ ->
                if (!done.isCompleted) done.complete(Unit)
                true
            }
            player.prepare()
            player.start()
            done.await()
        } catch (_: Throwable) {
            if (!done.isCompleted) done.complete(Unit)
        } finally {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
            if (isChime && chimePlayer === player) chimePlayer = null
            if (!isChime && voicePlayer === player) voicePlayer = null
        }
    }

    private fun releasePlayers() {
        runCatching {
            chimePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        runCatching {
            voicePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        chimePlayer = null
        voicePlayer = null
    }

    private fun writeSoftRadioChimeWav(target: File) {
        val sampleRate = 22_050
        val durationSec = 0.42
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcmBytes = ByteArray(totalSamples * 2)
        val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            val attack = (t / 0.025).coerceIn(0.0, 1.0)
            val decay = exp(-t * 7.2)
            // Warm two-note radio bell interval (E5 + B5 soft harmonics)
            val tone1 = sin(2.0 * PI * 659.25 * t) * 0.55
            val tone2 = if (t >= 0.11) sin(2.0 * PI * 987.77 * (t - 0.11)) * 0.45 else 0.0
            val sample = ((tone1 + tone2) * attack * decay * 0.28 * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer.putShort(sample.toShort())
        }

        val byteRate = sampleRate * 2
        val dataSize = pcmBytes.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        runCatching {
            FileOutputStream(target).use { out ->
                out.write(header)
                out.write(pcmBytes)
            }
        }
    }

    fun release() {
        activeBroadcastJob?.cancel()
        releasePlayers()
    }
}
