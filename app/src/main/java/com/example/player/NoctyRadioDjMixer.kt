package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import com.example.data.model.RadioDjVoiceStyle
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
    private var voiceLoudnessEnhancer: LoudnessEnhancer? = null
    private var voiceSoftLimiter: DynamicsProcessing? = null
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
        voiceStyle: RadioDjVoiceStyle = RadioDjVoiceStyle.COWOK,
        onSetMusicDuckVolume: (Float) -> Unit,
        onSpeakingStarted: () -> Unit,
        onFinished: () -> Unit
    ) {
        scope.launch {
            activeBroadcastJob?.cancelAndJoin()
            activeBroadcastJob = launch {
                val duckTarget = 0.10f
                try {
                    // 1. Smoothly fade background music down (~550ms) before announcer speaks
                    rampVolume(
                        from = currentDuckVolume,
                        to = duckTarget,
                        durationMs = 550L,
                        onStep = { v ->
                            currentDuckVolume = v
                            onSetMusicDuckVolume(v)
                        }
                    )

                    onSpeakingStarted()

                    // 2. Soft 0.4s radio chime before DJ speaks
                    withContext(Dispatchers.IO) {
                        playSingleShotFile(chimeFile, isChime = true, voiceStyle = voiceStyle)
                    }
                    if (!isActive) return@launch

                    // 3. Play DJ voice audio (short transition, long story, or Mini-Podcast)
                    withContext(Dispatchers.IO) {
                        playSingleShotFile(audioFile, isChime = false, voiceStyle = voiceStyle)
                    }
                } finally {
                    // 4. Smoothly fade music back up (~750ms) to 100% after broadcast ends
                    rampVolume(
                        from = currentDuckVolume,
                        to = 1.0f,
                        durationMs = 750L,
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
        val steps = 16
        val stepDelay = (durationMs / steps).coerceAtLeast(20L)
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val eased = t * t * (3f - 2f * t)
            val v = (from + (to - from) * eased).coerceIn(0.10f, 1.0f)
            onStep(v)
            delay(stepDelay)
        }
    }

    private suspend fun playSingleShotFile(
        file: File,
        isChime: Boolean,
        voiceStyle: RadioDjVoiceStyle = RadioDjVoiceStyle.COWOK
    ) {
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
            val vol = if (isChime) 0.30f else 1.0f
            player.setVolume(vol, vol)
            player.setOnCompletionListener {
                if (!done.isCompleted) done.complete(Unit)
            }
            player.setOnErrorListener { _, _, _ ->
                if (!done.isCompleted) done.complete(Unit)
                true
            }
            player.prepare()
            if (!isChime) {
                val gainMb = when (voiceStyle) {
                    RadioDjVoiceStyle.CEWEK -> 450 // +4.5 dB gentle clarity without clipping
                    RadioDjVoiceStyle.COWOK -> 250 // +2.5 dB balanced warmth without clipping
                }
                releaseVoiceEffects()
                voiceLoudnessEnhancer = runCatching {
                    LoudnessEnhancer(player.audioSessionId).apply {
                        setTargetGain(gainMb)
                        enabled = true
                    }
                }.getOrNull()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    voiceSoftLimiter = runCatching {
                        val dpConfig = DynamicsProcessing.Config.Builder(
                            DynamicsProcessing.VARIANT_FAVOR_TIME_RESOLUTION,
                            2,
                            false,
                            0,
                            false,
                            0,
                            false,
                            0,
                            true
                        ).build()
                        DynamicsProcessing(0, player.audioSessionId, dpConfig).apply {
                            setLimiterAllChannelsTo(
                                DynamicsProcessing.Limiter(
                                    true,
                                    true,
                                    0,
                                    1.0f,
                                    45.0f,
                                    10.0f,
                                    -1.5f,
                                    0.0f
                                )
                            )
                            enabled = true
                        }
                    }.getOrNull()
                }
            }
            player.start()
            done.await()
        } catch (_: Throwable) {
            if (!done.isCompleted) done.complete(Unit)
        } finally {
            if (!isChime) {
                releaseVoiceEffects()
            }
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
            if (isChime && chimePlayer === player) chimePlayer = null
            if (!isChime && voicePlayer === player) voicePlayer = null
        }
    }

    private fun releaseVoiceEffects() {
        runCatching {
            voiceLoudnessEnhancer?.enabled = false
            voiceLoudnessEnhancer?.release()
        }
        voiceLoudnessEnhancer = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                voiceSoftLimiter?.enabled = false
                voiceSoftLimiter?.release()
            }
        }
        voiceSoftLimiter = null
    }

    private fun releasePlayers() {
        releaseVoiceEffects()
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
