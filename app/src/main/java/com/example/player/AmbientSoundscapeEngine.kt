package com.example.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientLayerType(
    val id: String,
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String
) {
    RAIN("rain", "Hujan Malam", "Midnight Rain", "Rintik hujan lembut di kaca", "Soft rain drops on glass"),
    CAFE("cafe", "Kafe Malam", "Night Café", "Suasana ruangan tenang & hangat", "Warm nocturnal café murmur"),
    VINYL("vinyl", "Vinyl Crackle", "Vinyl Crackle", "Desis piringan hitam analog", "Analog turntable dust crackle"),
    OCEAN("ocean", "Ombak Tenang", "Calm Ocean", "Alunan ombak pantai larut malam", "Gentle midnight shoreline swell")
}

data class AmbientLayerState(
    val type: AmbientLayerType,
    val enabled: Boolean = false,
    val volume: Float = 0.45f
)

/**
 * Lightweight, zero-asset procedural Android `AudioTrack` Ambient Soundscape Mixer.
 * Synthesizes Rain, Night Café, Vinyl Crackle, and Ocean Waves concurrently alongside music
 * playback on `Dispatchers.IO` and automatically releases audio hardware when muted.
 */
class AmbientSoundscapeEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _layers = MutableStateFlow(
        AmbientLayerType.entries.map { AmbientLayerState(type = it) }
    )
    val layers: StateFlow<List<AmbientLayerState>> = _layers.asStateFlow()

    @Volatile
    private var activeLayersSnapshot: List<AmbientLayerState> = _layers.value
    private var playbackJob: Job? = null

    fun toggleLayer(type: AmbientLayerType) {
        _layers.update { list ->
            list.map { if (it.type == type) it.copy(enabled = !it.enabled) else it }
        }
        syncPlaybackLoop()
    }

    fun setLayerVolume(type: AmbientLayerType, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _layers.update { list ->
            list.map {
                if (it.type == type) {
                    it.copy(volume = clamped, enabled = if (clamped > 0.02f) it.enabled else false)
                } else it
            }
        }
        syncPlaybackLoop()
    }

    fun muteAll() {
        _layers.update { list -> list.map { it.copy(enabled = false) } }
        syncPlaybackLoop()
    }

    private fun syncPlaybackLoop() {
        val current = _layers.value
        activeLayersSnapshot = current
        val anyEnabled = current.any { it.enabled && it.volume > 0.01f }
        if (anyEnabled) {
            if (playbackJob?.isActive != true) {
                startAudioLoop()
            }
        } else {
            playbackJob?.cancel()
            playbackJob = null
        }
    }

    private fun startAudioLoop() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val sampleRate = 22_050
            val chunkSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val pcm = ShortArray(chunkSamples)
            var rainLp = 0f
            var cafeLp = 0f
            var oceanLp = 0f
            var oceanPhase = 0.0
            var vinylPhase = 0.0
            val rng = Random(System.currentTimeMillis())

            runCatching { track.play() }

            try {
                while (isActive) {
                    val snapshot = activeLayersSnapshot
                    val rainVol = snapshot.firstOrNull { it.type == AmbientLayerType.RAIN && it.enabled }?.volume ?: 0f
                    val cafeVol = snapshot.firstOrNull { it.type == AmbientLayerType.CAFE && it.enabled }?.volume ?: 0f
                    val vinylVol = snapshot.firstOrNull { it.type == AmbientLayerType.VINYL && it.enabled }?.volume ?: 0f
                    val oceanVol = snapshot.firstOrNull { it.type == AmbientLayerType.OCEAN && it.enabled }?.volume ?: 0f

                    if (rainVol + cafeVol + vinylVol + oceanVol <= 0.005f) break

                    for (i in 0 until chunkSamples) {
                        var sample = 0f
                        val white = rng.nextFloat() * 2f - 1f

                        if (rainVol > 0f) {
                            rainLp = rainLp * 0.78f + white * 0.22f
                            sample += rainLp * 0.42f * rainVol
                        }
                        if (cafeVol > 0f) {
                            cafeLp = cafeLp * 0.94f + white * 0.06f
                            sample += cafeLp * 0.55f * cafeVol
                        }
                        if (vinylVol > 0f) {
                            vinylPhase += (2.0 * PI * 60.0) / sampleRate
                            val hum = sin(vinylPhase).toFloat() * 0.05f
                            val crackle = if (rng.nextFloat() < 0.0045f) (rng.nextFloat() * 2f - 1f) * 0.48f else 0f
                            sample += (hum + crackle + white * 0.03f) * vinylVol
                        }
                        if (oceanVol > 0f) {
                            oceanPhase += (2.0 * PI * 0.14) / sampleRate
                            val env = (0.35f + 0.65f * ((sin(oceanPhase).toFloat() + 1f) * 0.5f))
                            oceanLp = oceanLp * 0.91f + white * 0.09f
                            sample += oceanLp * env * 0.72f * oceanVol
                        }

                        pcm[i] = (sample.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(pcm, 0, chunkSamples)
                }
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun release() {
        playbackJob?.cancel()
        playbackJob = null
        scope.cancel()
    }
}
