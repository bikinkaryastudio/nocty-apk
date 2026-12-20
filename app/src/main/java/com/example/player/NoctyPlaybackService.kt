package com.example.player

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.MainActivity
import com.example.NoctyApplication
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.ui.screens.GlassLockScreenActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sqrt

@OptIn(UnstableApi::class)
private class RealTimeAudioAnalyzerSink(
    private val isPrimaryActive: () -> Boolean
) : TeeAudioProcessor.AudioBufferSink {
    private var encoding: Int = C.ENCODING_PCM_16BIT
    private var channels: Int = 2
    private var lastEmitMs: Long = 0L
    private var lpSlow: Float = 0f
    private var lpMid: Float = 0f
    private var prevSample: Float = 0f
    private var beatFollow: Float = 0f
    private var smoothEnergy: Float = 0f

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.encoding = encoding
        this.channels = channelCount.coerceAtLeast(1)
        lpSlow = 0f
        lpMid = 0f
        prevSample = 0f
        beatFollow = 0f
        smoothEnergy = 0f
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (!isPrimaryActive()) return
        val nowMs = SystemClock.uptimeMillis()
        if (nowMs - lastEmitMs < 28L) return

        val start = buffer.position()
        val end = buffer.limit()
        val remaining = end - start
        if (remaining < 16) return

        val isFloat = encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val frameStepBytes = bytesPerSample * channels * 4
        if (frameStepBytes <= 0) return

        var sumSq = 0f
        var bassSq = 0f
        var lowMidSq = 0f
        var highMidSq = 0f
        var trebleSq = 0f
        var count = 0

        var idx = start
        while (idx + bytesPerSample <= end && count < 96) {
            val sample = if (isFloat) {
                val b0 = buffer.get(idx).toInt() and 0xFF
                val b1 = (buffer.get(idx + 1).toInt() and 0xFF) shl 8
                val b2 = (buffer.get(idx + 2).toInt() and 0xFF) shl 16
                val b3 = (buffer.get(idx + 3).toInt() and 0xFF) shl 24
                java.lang.Float.intBitsToFloat(b0 or b1 or b2 or b3).coerceIn(-1f, 1f)
            } else {
                val lo = buffer.get(idx).toInt() and 0xFF
                val hi = buffer.get(idx + 1).toInt()
                ((hi shl 8) or lo).toShort() / 32768f
            }

            lpSlow += (sample - lpSlow) * 0.12f
            lpMid += (sample - lpMid) * 0.36f
            val bassPart = lpSlow
            val lowMidPart = lpMid - lpSlow
            val highMidPart = (sample - lpMid) * 0.85f
            val treblePart = sample - prevSample
            prevSample = sample

            sumSq += sample * sample
            bassSq += bassPart * bassPart
            lowMidSq += lowMidPart * lowMidPart
            highMidSq += highMidPart * highMidPart
            trebleSq += treblePart * treblePart

            count++
            idx += frameStepBytes
        }

        if (count <= 0) return
        val inv = 1f / count
        val rms = (sqrt(sumSq * inv) * 2.75f).coerceIn(0f, 1f)
        val bass = (sqrt(bassSq * inv) * 3.4f).coerceIn(0f, 1f)
        val lowMid = (sqrt(lowMidSq * inv) * 4.2f).coerceIn(0f, 1f)
        val highMid = (sqrt(highMidSq * inv) * 4.8f).coerceIn(0f, 1f)
        val treble = (sqrt(trebleSq * inv) * 5.2f).coerceIn(0f, 1f)

        val delta = (bass * 0.65f + rms * 0.35f) - smoothEnergy
        smoothEnergy += delta * 0.25f
        if (delta > 0.05f) {
            beatFollow = (beatFollow + delta * 2.4f).coerceIn(0f, 1f)
        } else {
            beatFollow = (beatFollow * 0.86f).coerceIn(0f, 1f)
        }

        lastEmitMs = nowMs
        NoctyOverlayStateBridge.updateAudioTelemetry(
            energy = abs(rms),
            bass = bass,
            lowMid = lowMid,
            highMid = highMid,
            treble = treble,
            beatPulse = beatFollow,
            timestampMs = nowMs
        )
    }
}

object NoctyDspEngine {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var pendingBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)
    private var pendingBassStrength: Int = 0
    private var pendingReverbPreset: Int = 0
    private var pendingLoudnessGainMb: Int = 0

    private val _isHardwareAttached = MutableStateFlow(false)
    val isHardwareAttached: StateFlow<Boolean> = _isHardwareAttached.asStateFlow()

    private const val BYPASS_DSP_EFFECTS_FOR_TESTING = false

    fun attachToSession(audioSessionId: Int) {
        if (BYPASS_DSP_EFFECTS_FOR_TESTING) {
            release()
            return
        }
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId

        var createdEq: Equalizer? = null
        try {
            createdEq = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            equalizer = createdEq
            _isHardwareAttached.value = true
            applyBandsDb(pendingBandsDb)
        } catch (_: Throwable) {
            try {
                createdEq?.enabled = false
            } catch (_: Throwable) {
            }
            try {
                createdEq?.release()
            } catch (_: Throwable) {
            }
            equalizer = null
            _isHardwareAttached.value = false
        }

        var createdBass: BassBoost? = null
        try {
            createdBass = BassBoost(0, audioSessionId).apply {
                enabled = pendingBassStrength > 0
                if (strengthSupported) {
                    setStrength(pendingBassStrength.coerceIn(0, 1000).toShort())
                }
            }
            bassBoost = createdBass
        } catch (_: Throwable) {
            try {
                createdBass?.enabled = false
            } catch (_: Throwable) {
            }
            try {
                createdBass?.release()
            } catch (_: Throwable) {
            }
            bassBoost = null
        }

        var createdReverb: PresetReverb? = null
        try {
            createdReverb = PresetReverb(0, audioSessionId).apply {
                preset = pendingReverbPreset.toShort()
                enabled = pendingReverbPreset > 0
            }
            presetReverb = createdReverb
        } catch (_: Throwable) {
            try {
                createdReverb?.enabled = false
            } catch (_: Throwable) {
            }
            try {
                createdReverb?.release()
            } catch (_: Throwable) {
            }
            presetReverb = null
        }

        var createdLoudness: LoudnessEnhancer? = null
        try {
            createdLoudness = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(pendingLoudnessGainMb.coerceIn(0, 1500))
                enabled = pendingLoudnessGainMb > 0
            }
            loudnessEnhancer = createdLoudness
        } catch (_: Throwable) {
            try {
                createdLoudness?.enabled = false
            } catch (_: Throwable) {
            }
            try {
                createdLoudness?.release()
            } catch (_: Throwable) {
            }
            loudnessEnhancer = null
        }
    }

    fun currentBandsDb(): List<Float> = pendingBandsDb

    fun currentReverbPreset(): Int = pendingReverbPreset

    fun applyBandsDb(bandsDb: List<Float>) {
        pendingBandsDb = bandsDb
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt().coerceAtMost(bandsDb.size)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            for (i in 0 until numBands) {
                val targetMb = (bandsDb[i] * 100f).toInt().coerceIn(minMb, maxMb)
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
        } catch (_: Throwable) {
            try {
                eq.enabled = false
            } catch (_: Throwable) {
            }
            try {
                eq.release()
            } catch (_: Throwable) {
            }
            if (equalizer === eq) {
                equalizer = null
            }
            _isHardwareAttached.value = false
        }
    }

    fun applyBandsTransientDb(bandsDb: List<Float>) {
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt().coerceAtMost(bandsDb.size)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            for (i in 0 until numBands) {
                val targetMb = (bandsDb[i] * 100f).toInt().coerceIn(minMb, maxMb)
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
        } catch (_: Throwable) {
            try {
                eq.enabled = false
            } catch (_: Throwable) {
            }
            try {
                eq.release()
            } catch (_: Throwable) {
            }
            if (equalizer === eq) {
                equalizer = null
            }
            _isHardwareAttached.value = false
        }
    }

    fun applyBassBoost(strength: Int) {
        pendingBassStrength = strength.coerceIn(0, 1000)
        val bb = bassBoost ?: return
        try {
            bb.enabled = pendingBassStrength > 0
            if (bb.strengthSupported) {
                bb.setStrength(pendingBassStrength.toShort())
            }
        } catch (_: Throwable) {
            try {
                bb.enabled = false
            } catch (_: Throwable) {
            }
            try {
                bb.release()
            } catch (_: Throwable) {
            }
            if (bassBoost === bb) {
                bassBoost = null
            }
        }
    }

    fun applyReverbPreset(preset: Int) {
        pendingReverbPreset = preset.coerceIn(0, 6)
        val pr = presetReverb ?: return
        try {
            pr.preset = pendingReverbPreset.toShort()
            pr.enabled = pendingReverbPreset > 0
        } catch (_: Throwable) {
            try {
                pr.enabled = false
            } catch (_: Throwable) {
            }
            try {
                pr.release()
            } catch (_: Throwable) {
            }
            if (presetReverb === pr) {
                presetReverb = null
            }
        }
    }

    fun applyReverbTransientPreset(preset: Int) {
        val pr = presetReverb ?: return
        try {
            val safe = preset.coerceIn(0, 6)
            pr.preset = safe.toShort()
            pr.enabled = safe > 0
        } catch (_: Throwable) {
            try {
                pr.enabled = false
            } catch (_: Throwable) {
            }
            try {
                pr.release()
            } catch (_: Throwable) {
            }
            if (presetReverb === pr) {
                presetReverb = null
            }
        }
    }

    fun applyLoudnessEnhancer(gainMb: Int) {
        pendingLoudnessGainMb = gainMb.coerceIn(0, 1500)
        val le = loudnessEnhancer ?: return
        try {
            le.setTargetGain(pendingLoudnessGainMb)
            le.enabled = pendingLoudnessGainMb > 0
        } catch (_: Throwable) {
            try {
                le.enabled = false
            } catch (_: Throwable) {
            }
            try {
                le.release()
            } catch (_: Throwable) {
            }
            if (loudnessEnhancer === le) {
                loudnessEnhancer = null
            }
        }
    }

    fun release() {
        try {
            equalizer?.enabled = false
        } catch (_: Throwable) {
        }
        try {
            equalizer?.release()
        } catch (_: Throwable) {
        }
        try {
            bassBoost?.enabled = false
        } catch (_: Throwable) {
        }
        try {
            bassBoost?.release()
        } catch (_: Throwable) {
        }
        try {
            presetReverb?.enabled = false
        } catch (_: Throwable) {
        }
        try {
            presetReverb?.release()
        } catch (_: Throwable) {
        }
        try {
            loudnessEnhancer?.enabled = false
        } catch (_: Throwable) {
        }
        try {
            loudnessEnhancer?.release()
        } catch (_: Throwable) {
        }
        equalizer = null
        bassBoost = null
        presetReverb = null
        loudnessEnhancer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
        _isHardwareAttached.value = false
    }
}

/**
 * Spotify-grade background playback engine powered by Media3 [MediaSessionService] + [ExoPlayer],
 * [NoctyMediaCache] (SimpleCache 150 MB), hardware [NoctyDspEngine], AudioFocus handling,
 * Lock Screen Media Notification (Previous, Play/Pause, Next, Love, Close) + WakeLock/WifiLock.
 */
@OptIn(UnstableApi::class)
class NoctyPlaybackService : MediaSessionService() {

    companion object {
        const val ACTION_TOGGLE_LOVE = "com.example.nocty.ACTION_TOGGLE_LOVE"
        const val ACTION_CLOSE_PLAYER = "com.example.nocty.ACTION_CLOSE_PLAYER"
        const val ACTION_SET_SLEEP_TIMER = "com.example.nocty.ACTION_SET_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.example.nocty.ACTION_CANCEL_SLEEP_TIMER"
        const val ACTION_PRECUE_DECK_B = "com.example.nocty.ACTION_PRECUE_DECK_B"
        const val ACTION_START_DECK_TRANSITION = "com.example.nocty.ACTION_START_DECK_TRANSITION"
        const val ACTION_CANCEL_DECK_TRANSITION = "com.example.nocty.ACTION_CANCEL_DECK_TRANSITION"
        const val ACTION_IMMEDIATE_SWAP_DECK_B = "com.example.nocty.ACTION_IMMEDIATE_SWAP_DECK_B"
        const val ACTION_RESET_ACTIVE_DECK = "com.example.nocty.ACTION_RESET_ACTIVE_DECK"
        const val ACTION_SET_BROADCAST_DUCK_VOLUME = "com.example.nocty.ACTION_SET_BROADCAST_DUCK_VOLUME"
        const val EXTRA_DURATION_SEC = "extra_duration_sec"
        const val EXTRA_DUCK_VOLUME = "extra_duck_volume"
        const val EXTRA_END_OF_TRACK = "extra_end_of_track"
        const val EXTRA_SLEEP_REMAINING_SEC = "extra_sleep_remaining_sec"
        const val EXTRA_SLEEP_END_OF_TRACK = "extra_sleep_end_of_track"
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val EXTRA_NEXT_TRACK_ID = "extra_next_track_id"
        const val EXTRA_NEXT_STREAM_URL = "extra_next_stream_url"
        const val EXTRA_NEXT_TITLE = "extra_next_title"
        const val EXTRA_NEXT_ARTIST = "extra_next_artist"
        const val EXTRA_NEXT_ALBUM = "extra_next_album"
        const val EXTRA_NEXT_COVER_URL = "extra_next_cover_url"
        const val EXTRA_TRANSITION_MODE = "extra_transition_mode"
        const val EXTRA_TRANSITION_DURATION_MS = "extra_transition_duration_ms"
        const val EXTRA_MIX_ACTIVE = "extra_mix_active"
        const val EXTRA_MIX_COMPLETED_TRACK_ID = "extra_mix_completed_track_id"
        const val EXTRA_STANDBY_READY_TRACK_ID = "extra_standby_ready_track_id"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private lateinit var activeDeck: ExoPlayer
    private lateinit var standbyDeck: ExoPlayer
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var isTaskRemovedInBackground = false
    private var taskRemovedCleanupJob: Job? = null
    private var screenOffReceiverRegistered = false
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }
    private var sleepTimerJob: Job? = null
    private var sleepEndOfTrackArmed = false
    private var deckTransitionJob: Job? = null
    private var precuedTrackId: String? = null
    private var standbyReadyTrackId: String? = null
    private var lastSleepRemainingSec: Int = -1
    private var lastMixActive: Boolean = false
    private var broadcastDuckMultiplier: Float = 1.0f

    private val cmdLove = SessionCommand(ACTION_TOGGLE_LOVE, Bundle.EMPTY)
    private val cmdClose = SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY)
    private val cmdSetSleepTimer = SessionCommand(ACTION_SET_SLEEP_TIMER, Bundle.EMPTY)
    private val cmdCancelSleepTimer = SessionCommand(ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY)
    private val cmdPrecueDeckB = SessionCommand(ACTION_PRECUE_DECK_B, Bundle.EMPTY)
    private val cmdStartDeckTransition = SessionCommand(ACTION_START_DECK_TRANSITION, Bundle.EMPTY)
    private val cmdCancelDeckTransition = SessionCommand(ACTION_CANCEL_DECK_TRANSITION, Bundle.EMPTY)
    private val cmdImmediateSwapDeckB = SessionCommand(ACTION_IMMEDIATE_SWAP_DECK_B, Bundle.EMPTY)
    private val cmdResetActiveDeck = SessionCommand(ACTION_RESET_ACTIVE_DECK, Bundle.EMPTY)
    private val cmdSetBroadcastDuckVolume = SessionCommand(ACTION_SET_BROADCAST_DUCK_VOLUME, Bundle.EMPTY)

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_SCREEN_OFF) return
            val cfg = NoctyOverlayStateBridge.islandConfig.value
            val player = mediaSession?.player
            val playing = player?.isPlaying == true || NoctyOverlayStateBridge.snapshot.value.isPlaying
            val hasTrack = NoctyOverlayStateBridge.snapshot.value.track != null
            if (cfg.lockScreenWidgetEnabled && playing && hasTrack) {
                runCatching {
                    val lockIntent = Intent(this@NoctyPlaybackService, GlassLockScreenActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_NO_ANIMATION
                        )
                    }
                    startActivity(lockIntent)
                }
            }
        }
    }

    private val customBitmapLoader = object : BitmapLoader {
        override fun supportsMimeType(mimeType: String): Boolean = true

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            serviceScope.launch {
                runCatching {
                    BitmapFactory.decodeByteArray(data, 0, data.size)
                        ?: BitmapFactory.decodeResource(resources, R.drawable.img_nocty_brand_icon)
                }.onSuccess { future.set(it) }
                    .onFailure { future.setException(it) }
            }
            return future
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            serviceScope.launch {
                val bmp = runCatching {
                    val req = ImageRequest.Builder(this@NoctyPlaybackService)
                        .data(uri.toString())
                        .allowHardware(false)
                        .size(1024)
                        .build()
                    imageLoader.execute(req).image?.toBitmap()
                }.getOrNull()
                    ?: BitmapFactory.decodeResource(resources, R.drawable.img_nocty_brand_icon)
                if (bmp != null) {
                    future.set(bmp)
                } else {
                    future.setException(IllegalStateException("Unable to decode artwork"))
                }
            }
            return future
        }
    }

    private fun buildNotificationButtons(isFavorite: Boolean): ImmutableList<CommandButton> {
        val loveBtn = CommandButton.Builder(
            if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        )
            .setDisplayName(if (isFavorite) "Disukai" else "Sukai")
            .setSessionCommand(cmdLove)
            .setCustomIconResId(
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            .build()

        val closeBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setDisplayName("Tutup")
            .setSessionCommand(cmdClose)
            .setCustomIconResId(R.drawable.ic_notif_close)
            .build()

        return ImmutableList.of(loveBtn, closeBtn)
    }

    private fun wrapDeckForSession(deck: ExoPlayer): ForwardingPlayer {
        return object : ForwardingPlayer(deck) {
            override fun getAvailableCommands(): Player.Commands {
                val hasQueue = NoctyPlayerManager.instanceOrNull()?.hasNavigableQueue() == true ||
                    deck.mediaItemCount > 0
                return super.getAvailableCommands().buildUpon()
                    .add(COMMAND_PLAY_PAUSE)
                    .add(COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .apply {
                        if (hasQueue) {
                            add(COMMAND_SEEK_TO_PREVIOUS)
                            add(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            add(COMMAND_SEEK_TO_NEXT)
                            add(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        }
                    }
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> {
                        NoctyPlayerManager.instanceOrNull()?.hasNavigableQueue() == true ||
                            deck.mediaItemCount > 0 ||
                            super.isCommandAvailable(command)
                    }
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean =
                NoctyPlayerManager.instanceOrNull()?.hasNavigableQueue() == true ||
                    deck.mediaItemCount > 0 ||
                    super.hasNextMediaItem()

            override fun hasPreviousMediaItem(): Boolean =
                NoctyPlayerManager.instanceOrNull()?.hasNavigableQueue() == true ||
                    deck.mediaItemCount > 0 ||
                    super.hasPreviousMediaItem()

            override fun seekToNext() {
                val mgr = NoctyPlayerManager.instanceOrNull()
                if (mgr != null && mgr.hasNavigableQueue()) {
                    mgr.skipNext()
                } else {
                    super.seekToNext()
                }
            }

            override fun seekToNextMediaItem() {
                val mgr = NoctyPlayerManager.instanceOrNull()
                if (mgr != null && mgr.hasNavigableQueue()) {
                    mgr.skipNext()
                } else {
                    super.seekToNextMediaItem()
                }
            }

            override fun seekToPrevious() {
                val mgr = NoctyPlayerManager.instanceOrNull()
                if (mgr != null && mgr.hasNavigableQueue()) {
                    mgr.skipPrevious()
                } else {
                    super.seekToPrevious()
                }
            }

            override fun seekToPreviousMediaItem() {
                val mgr = NoctyPlayerManager.instanceOrNull()
                if (mgr != null && mgr.hasNavigableQueue()) {
                    mgr.skipPrevious()
                } else {
                    super.seekToPreviousMediaItem()
                }
            }
        }
    }

    private fun executeOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { action() }
        } else {
            Handler(Looper.getMainLooper()).post {
                runCatching { action() }
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(cmdLove)
                .add(cmdClose)
                .add(cmdSetSleepTimer)
                .add(cmdCancelSleepTimer)
                .add(cmdPrecueDeckB)
                .add(cmdStartDeckTransition)
                .add(cmdCancelDeckTransition)
                .add(cmdImmediateSwapDeckB)
                .add(cmdResetActiveDeck)
                .add(cmdSetBroadcastDuckVolume)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setCustomLayout(buildNotificationButtons(NoctyOverlayStateBridge.snapshot.value.isFavorite))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_TOGGLE_LOVE -> {
                    NoctyOverlayStateBridge.requestToggleFavorite()
                    val nextFav = !NoctyOverlayStateBridge.snapshot.value.isFavorite
                    session.setCustomLayout(buildNotificationButtons(nextFav))
                }
                ACTION_CLOSE_PLAYER -> {
                    taskRemovedCleanupJob?.cancel()
                    cancelServiceSleepTimer(session)
                    cancelDeckTransition(session)
                    NoctyPlayerManager.instanceOrNull()?.pauseAndStopFromNotificationClose()
                    executeOnMain {
                        activeDeck.pause()
                        activeDeck.stop()
                        activeDeck.clearMediaItems()
                    }
                    updatePowerAndWifiLocks(false)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                ACTION_SET_SLEEP_TIMER -> {
                    val durationSec = args.getInt(EXTRA_DURATION_SEC, 0)
                    val endOfTrack = args.getBoolean(EXTRA_END_OF_TRACK, false)
                    scheduleServiceSleepTimer(session, durationSec, endOfTrack)
                }
                ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelServiceSleepTimer(session)
                }
                ACTION_PRECUE_DECK_B -> {
                    precueStandbyDeck(session, args)
                }
                ACTION_START_DECK_TRANSITION -> {
                    startDeckTransition(session, args)
                }
                ACTION_CANCEL_DECK_TRANSITION -> {
                    cancelDeckTransition(session)
                }
                ACTION_IMMEDIATE_SWAP_DECK_B -> {
                    immediateSwapToStandbyDeck(session, args)
                }
                ACTION_RESET_ACTIVE_DECK -> {
                    taskRemovedCleanupJob?.cancel()
                    cancelDeckTransition(session)
                    executeOnMain {
                        activeDeck.pause()
                        activeDeck.stop()
                        activeDeck.clearMediaItems()
                        activeDeck.volume = broadcastDuckMultiplier
                    }
                    updatePowerAndWifiLocks(false)
                }
                ACTION_SET_BROADCAST_DUCK_VOLUME -> {
                    broadcastDuckMultiplier = args.getFloat(EXTRA_DUCK_VOLUME, 1.0f).coerceIn(0.08f, 1.0f)
                    if (deckTransitionJob?.isActive != true && sleepTimerJob?.isActive != true) {
                        activeDeck.volume = broadcastDuckMultiplier
                    }
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onCreate() {
        super.onCreate()
        initLocks()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NoctyApplication.PLAYBACK_CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .build().apply {
                setSmallIcon(R.drawable.ic_nocty_notif)
            }
        setMediaNotificationProvider(notificationProvider)

        val cacheDataSourceFactory = NoctyMediaCache.buildCacheDataSourceFactory(this)
        val mediaSourceFactory = ProgressiveMediaSource.Factory(cacheDataSourceFactory)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                20_000, // minBufferMs (20s buffered floor)
                60_000, // maxBufferMs (60s buffered ceiling)
                1_500,  // bufferForPlaybackMs (1.5s fast start)
                2_500   // bufferForPlaybackAfterRebufferMs (2.5s smooth resume)
            )
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        fun createDeckPlayer(): ExoPlayer {
            var deckRef: ExoPlayer? = null
            val analyzerSink = RealTimeAudioAnalyzerSink {
                val d = deckRef
                d != null && ::activeDeck.isInitialized && d === activeDeck && d.isPlaying && d.volume > 0.05f
            }
            val renderersFactory = object : DefaultRenderersFactory(this) {
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean
                ): AudioSink {
                    // Nonaktifkan sementara AudioProcessor custom saat testing agar pipeline sink stabil
                    return DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .setAudioProcessors(emptyArray())
                        .build()
                }
            }
            val deck = ExoPlayer.Builder(this, renderersFactory)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
            deckRef = deck
            deck.addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (deck == activeDeck) {
                        NoctyDspEngine.attachToSession(audioSessionId)
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (deck != activeDeck) return
                    if (!isPlaying) {
                        NoctyOverlayStateBridge.resetAudioTelemetry()
                    }
                    val active = isPlaying || deck.playbackState == Player.STATE_BUFFERING
                    if (active) {
                        taskRemovedCleanupJob?.cancel()
                    }
                    updatePowerAndWifiLocks(shouldHold = active)
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    android.util.Log.e("NOCTY_PLAYER", "code=${error.errorCodeName} cause=${error.cause?.javaClass?.simpleName}: ${error.cause?.message}", error)
                    if (deck == standbyDeck) {
                        android.util.Log.w("NoctyAudio", "Standby deck precue error: ${error.errorCodeName}")
                        standbyReadyTrackId = null
                        precuedTrackId = null
                        mediaSession?.let { s ->
                            publishMixExtras(s, mixActive = lastMixActive, completedTrackId = null)
                        }
                        executeOnMain {
                            standbyDeck.stop()
                            standbyDeck.clearMediaItems()
                        }
                        return
                    }
                    android.util.Log.e("NoctyAudio", "Active deck playback error: ${error.errorCodeName} - ${error.message}", error)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (deck == standbyDeck) {
                        val readyId = if (playbackState == Player.STATE_READY) precuedTrackId else null
                        if (standbyReadyTrackId != readyId) {
                            standbyReadyTrackId = readyId
                            mediaSession?.let { s ->
                                publishMixExtras(s, mixActive = lastMixActive, completedTrackId = null)
                            }
                        }
                        return
                    }
                    if (deck != activeDeck) return
                    if (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) {
                        taskRemovedCleanupJob?.cancel()
                    }
                    if (playbackState == Player.STATE_READY) {
                        NoctyDspEngine.attachToSession(deck.audioSessionId)
                    }
                    if (playbackState == Player.STATE_ENDED && sleepEndOfTrackArmed) {
                        mediaSession?.let { cancelServiceSleepTimer(it) }
                        executeOnMain {
                            deck.pause()
                            deck.volume = 1.0f
                        }
                    }
                    val active = deck.isPlaying || playbackState == Player.STATE_BUFFERING
                    updatePowerAndWifiLocks(shouldHold = active)
                    // Only stop after task removal when queue genuinely ended (wait 2.5s so next-track resolution / Automix isn't aborted)
                    if (isTaskRemovedInBackground && playbackState == Player.STATE_ENDED) {
                        taskRemovedCleanupJob?.cancel()
                        taskRemovedCleanupJob = serviceScope.launch(Dispatchers.Main) {
                            delay(2_500L)
                            val mgrActive = NoctyPlayerManager.instanceOrNull()?.isActivelyResolvingOrPlaying() == true
                            if (isTaskRemovedInBackground &&
                                !activeDeck.isPlaying &&
                                !activeDeck.playWhenReady &&
                                !mgrActive &&
                                activeDeck.playbackState == Player.STATE_ENDED
                            ) {
                                stopSelf()
                            }
                        }
                    }
                }
            })
            return deck
        }

        activeDeck = createDeckPlayer()
        standbyDeck = createDeckPlayer().apply { volume = 0f }

        registerScreenOffReceiverIfNeeded()
        NoctyDspEngine.attachToSession(activeDeck.audioSessionId)

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, wrapDeckForSession(activeDeck))
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(customBitmapLoader)
            .setCallback(sessionCallback)
            .setCustomLayout(buildNotificationButtons(NoctyOverlayStateBridge.snapshot.value.isFavorite))
            .build()

        serviceScope.launch(Dispatchers.Main) {
            var lastFav: Boolean? = null
            NoctyOverlayStateBridge.snapshot.collect { snap ->
                if (lastFav != snap.isFavorite) {
                    lastFav = snap.isFavorite
                    mediaSession?.setCustomLayout(buildNotificationButtons(snap.isFavorite))
                }
            }
        }
    }

    private fun initLocks() {
        runCatching {
            val pm = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NOCTY:PlaybackWakeLock")
                ?.apply { setReferenceCounted(false) }
        }
        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val lockType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm?.createWifiLock(lockType, "NOCTY:PlaybackWifiLock")
                ?.apply { setReferenceCounted(false) }
        }
    }

    private fun updatePowerAndWifiLocks(shouldHold: Boolean) {
        if (shouldHold) {
            runCatching {
                if (wakeLock?.isHeld == false) wakeLock?.acquire(60 * 60 * 1000L)
            }
            runCatching {
                if (wifiLock?.isHeld == false) wifiLock?.acquire()
            }
        } else {
            runCatching {
                if (wakeLock?.isHeld == true) wakeLock?.release()
            }
            runCatching {
                if (wifiLock?.isHeld == true) wifiLock?.release()
            }
        }
    }

    private fun registerScreenOffReceiverIfNeeded() {
        if (screenOffReceiverRegistered) return
        runCatching {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(this, screenOffReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenOffReceiver, filter)
            }
            screenOffReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isTaskRemovedInBackground = false
        taskRemovedCleanupJob?.cancel()
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        isTaskRemovedInBackground = true
        val stopOnSwipeClose = getSharedPreferences(
            PreferencesRepository.SERVICE_PREFS_NAME,
            MODE_PRIVATE
        ).getBoolean(PreferencesRepository.KEY_STOP_MUSIC_ON_SWIPE_CLOSE, false)

        val player = mediaSession?.player ?: activeDeck
        if (stopOnSwipeClose) {
            executeOnMain {
                player.playWhenReady = false
                player.pause()
            }
            stopSelf()
            return
        }

        val managerActive = NoctyPlayerManager.instanceOrNull()?.isActivelyResolvingOrPlaying() == true
        // Never call stopSelf() while player.isPlaying or player.playWhenReady is true (or resolving next track)
        val keepAlive = player.isPlaying || player.playWhenReady || managerActive
        if (!keepAlive) {
            stopSelf()
        }
    }

    private fun scheduleServiceSleepTimer(
        session: MediaSession,
        durationSec: Int,
        endOfTrack: Boolean
    ) {
        sleepTimerJob?.cancel()
        sleepEndOfTrackArmed = endOfTrack
        session.player.volume = 1.0f

        if (endOfTrack) {
            publishSleepExtras(session, remainingSec = -1, endOfTrack = true)
            sleepTimerJob = serviceScope.launch(Dispatchers.Main) {
                while (isActive && sleepEndOfTrackArmed) {
                    val player = session.player
                    val dur = player.duration
                    val pos = player.currentPosition
                    if (dur > 10_000L && pos > 0L) {
                        val leftMs = (dur - pos).coerceAtLeast(0L)
                        if (leftMs in 1..6_000L) {
                            player.volume = (leftMs / 6_000f).coerceIn(0.05f, 1.0f)
                        }
                        if (leftMs <= 350L || player.playbackState == Player.STATE_ENDED) {
                            executeOnMain {
                                player.pause()
                                player.volume = 1.0f
                            }
                            sleepEndOfTrackArmed = false
                            publishSleepExtras(session, remainingSec = -1, endOfTrack = false)
                            break
                        }
                    }
                    delay(400L)
                }
            }
            return
        }

        if (durationSec <= 0) {
            cancelServiceSleepTimer(session)
            return
        }

        var remaining = durationSec
        publishSleepExtras(session, remainingSec = remaining, endOfTrack = false)
        sleepTimerJob = serviceScope.launch(Dispatchers.Main) {
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1
                publishSleepExtras(session, remainingSec = remaining, endOfTrack = false)
                if (remaining in 1..8) {
                    session.player.volume = (remaining / 8f).coerceIn(0.05f, 1.0f)
                }
            }
            if (isActive && remaining <= 0) {
                executeOnMain {
                    session.player.pause()
                    session.player.volume = 1.0f
                }
                publishSleepExtras(session, remainingSec = -1, endOfTrack = false)
            }
        }
    }

    private fun cancelServiceSleepTimer(session: MediaSession) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepEndOfTrackArmed = false
        session.player.volume = 1.0f
        publishSleepExtras(session, remainingSec = -1, endOfTrack = false)
    }

    private fun publishSleepExtras(
        session: MediaSession,
        remainingSec: Int,
        endOfTrack: Boolean
    ) {
        lastSleepRemainingSec = remainingSec
        sleepEndOfTrackArmed = endOfTrack
        val extras = Bundle().apply {
            putInt(EXTRA_SLEEP_REMAINING_SEC, remainingSec)
            putBoolean(EXTRA_SLEEP_END_OF_TRACK, endOfTrack)
            putBoolean(EXTRA_MIX_ACTIVE, lastMixActive)
            if (!standbyReadyTrackId.isNullOrBlank()) {
                putString(EXTRA_STANDBY_READY_TRACK_ID, standbyReadyTrackId)
            }
        }
        session.setSessionExtras(extras)
    }

    private fun buildMediaItemFromBundle(args: Bundle): MediaItem? {
        val trackId = args.getString(EXTRA_NEXT_TRACK_ID)?.takeIf { it.isNotBlank() } ?: return null
        val url = args.getString(EXTRA_NEXT_STREAM_URL)?.takeIf { it.isNotBlank() } ?: return null
        val title = args.getString(EXTRA_NEXT_TITLE).orEmpty()
        val artist = args.getString(EXTRA_NEXT_ARTIST).orEmpty()
        val album = args.getString(EXTRA_NEXT_ALBUM).orEmpty()
        val cover = args.getString(EXTRA_NEXT_COVER_URL)?.takeIf { it.isNotBlank() }
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply { cover?.let { setArtworkUri(Uri.parse(it)) } }
            .build()
        return MediaItem.Builder()
            .setMediaId(trackId)
            .setUri(url)
            .setMediaMetadata(meta)
            .build()
    }

    private fun precueStandbyDeck(session: MediaSession, args: Bundle) {
        val trackId = args.getString(EXTRA_NEXT_TRACK_ID)?.takeIf { it.isNotBlank() } ?: return
        if (precuedTrackId == trackId && standbyDeck.playbackState == Player.STATE_READY) {
            standbyReadyTrackId = trackId
            publishMixExtras(session, mixActive = lastMixActive, completedTrackId = null)
            return
        }
        val item = buildMediaItemFromBundle(args) ?: return
        executeOnMain {
            standbyReadyTrackId = null
            precuedTrackId = trackId
            standbyDeck.playWhenReady = false
            standbyDeck.volume = 0f
            standbyDeck.setMediaItem(item, 0L)
            standbyDeck.prepare()
            if (standbyDeck.playbackState == Player.STATE_READY) {
                standbyReadyTrackId = trackId
            }
            publishMixExtras(session, mixActive = lastMixActive, completedTrackId = null)
        }
    }

    private fun startDeckTransition(session: MediaSession, args: Bundle) {
        val nextTrackId = args.getString(EXTRA_NEXT_TRACK_ID)?.takeIf { it.isNotBlank() } ?: return
        val modeCode = args.getString(EXTRA_TRANSITION_MODE) ?: "automix"
        val durationMs = args.getLong(EXTRA_TRANSITION_DURATION_MS, 8_000L).coerceIn(350L, 12_000L)
        if (precuedTrackId != nextTrackId ||
            standbyDeck.playbackState != Player.STATE_READY ||
            standbyReadyTrackId != nextTrackId
        ) {
            android.util.Log.w("NoctyAudio", "Skipping deck transition for $nextTrackId because standbyDeck is not STATE_READY")
            lastMixActive = false
            publishMixExtras(session, mixActive = false, completedTrackId = null)
            return
        }
        deckTransitionJob?.cancel()
        deckTransitionJob = serviceScope.launch(Dispatchers.Main) {
            val outgoing = activeDeck
            val incoming = standbyDeck
            val baseBands = NoctyDspEngine.currentBandsDb()
            val baseReverb = NoctyDspEngine.currentReverbPreset()

            lastMixActive = true
            publishMixExtras(session, mixActive = true, completedTrackId = null)

            executeOnMain {
                incoming.volume = 0f
                incoming.playWhenReady = true
                incoming.play()
            }

            if (modeCode == "club_echo") {
                NoctyDspEngine.applyReverbTransientPreset(3) // Spatial echo tail before drop
            }

            val steps = if (durationMs <= 600L) 6 else 24
            val stepDelay = (durationMs / steps).coerceAtLeast(30L)
            for (step in 1..steps) {
                if (!isActive) break
                val t = step.toFloat() / steps.toFloat()
                // Smooth equal-power crossfade curve
                val angle = t * (Math.PI / 2.0)
                outgoing.volume = (kotlin.math.cos(angle).toFloat().coerceIn(0f, 1f)) * broadcastDuckMultiplier
                incoming.volume = (kotlin.math.sin(angle).toFloat().coerceIn(0f, 1f)) * broadcastDuckMultiplier

                if (modeCode == "automix") {
                    // Subtle DJ Bass-Swap EQ curve on outgoing tail
                    val bassCut = -6.0f * kotlin.math.sin(t * Math.PI).toFloat()
                    val swappedBands = baseBands.mapIndexed { idx, db ->
                        if (idx == 0) (db + bassCut).coerceIn(-12f, 12f) else db
                    }
                    NoctyDspEngine.applyBandsTransientDb(swappedBands)
                }
                delay(stepDelay)
            }

            // Finalize handoff cleanly onto incoming deck
            executeOnMain {
                incoming.volume = broadcastDuckMultiplier
                outgoing.volume = 1.0f
                outgoing.pause()
                outgoing.stop()
                outgoing.clearMediaItems()
            }

            activeDeck = incoming
            standbyDeck = outgoing
            precuedTrackId = null
            standbyReadyTrackId = null
            session.player = wrapDeckForSession(activeDeck)
            NoctyDspEngine.attachToSession(activeDeck.audioSessionId)
            NoctyDspEngine.applyBandsDb(baseBands)
            NoctyDspEngine.applyReverbPreset(baseReverb)

            lastMixActive = false
            publishMixExtras(session, mixActive = false, completedTrackId = nextTrackId)
        }
    }

    private fun immediateSwapToStandbyDeck(session: MediaSession, args: Bundle) {
        val nextTrackId = args.getString(EXTRA_NEXT_TRACK_ID)?.takeIf { it.isNotBlank() } ?: return
        deckTransitionJob?.cancel()
        deckTransitionJob = null
        val outgoing = activeDeck
        val incoming = standbyDeck
        val baseBands = NoctyDspEngine.currentBandsDb()
        val baseReverb = NoctyDspEngine.currentReverbPreset()

        if (precuedTrackId != nextTrackId) {
            precueStandbyDeck(session, args)
        }

        executeOnMain {
            incoming.volume = broadcastDuckMultiplier
            incoming.playWhenReady = true
            incoming.play()

            outgoing.volume = 1.0f
            outgoing.pause()
            outgoing.stop()
            outgoing.clearMediaItems()
        }

        activeDeck = incoming
        standbyDeck = outgoing
        precuedTrackId = null
        standbyReadyTrackId = null
        session.player = wrapDeckForSession(activeDeck)
        NoctyDspEngine.attachToSession(activeDeck.audioSessionId)
        NoctyDspEngine.applyBandsDb(baseBands)
        NoctyDspEngine.applyReverbPreset(baseReverb)

        lastMixActive = false
        publishMixExtras(session, mixActive = false, completedTrackId = nextTrackId)
    }

    private fun cancelDeckTransition(session: MediaSession) {
        deckTransitionJob?.cancel()
        deckTransitionJob = null
        lastMixActive = false
        executeOnMain {
            activeDeck.volume = broadcastDuckMultiplier
            standbyDeck.volume = 0f
            standbyDeck.pause()
            standbyDeck.stop()
            standbyDeck.clearMediaItems()
            NoctyDspEngine.applyBandsDb(NoctyDspEngine.currentBandsDb())
            NoctyDspEngine.applyReverbPreset(NoctyDspEngine.currentReverbPreset())
        }
        precuedTrackId = null
        standbyReadyTrackId = null
        publishMixExtras(session, mixActive = false, completedTrackId = null)
    }

    private fun publishMixExtras(
        session: MediaSession,
        mixActive: Boolean,
        completedTrackId: String?
    ) {
        val extras = Bundle().apply {
            putInt(EXTRA_SLEEP_REMAINING_SEC, lastSleepRemainingSec)
            putBoolean(EXTRA_SLEEP_END_OF_TRACK, sleepEndOfTrackArmed)
            putBoolean(EXTRA_MIX_ACTIVE, mixActive)
            if (!standbyReadyTrackId.isNullOrBlank()) {
                putString(EXTRA_STANDBY_READY_TRACK_ID, standbyReadyTrackId)
            }
            if (!completedTrackId.isNullOrBlank()) {
                putString(EXTRA_MIX_COMPLETED_TRACK_ID, completedTrackId)
            }
        }
        session.setSessionExtras(extras)
    }

    override fun onDestroy() {
        taskRemovedCleanupJob?.cancel()
        sleepTimerJob?.cancel()
        deckTransitionJob?.cancel()
        if (screenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        updatePowerAndWifiLocks(false)
        NoctyDspEngine.release()
        NoctyOverlayStateBridge.resetAudioTelemetry()
        runCatching { standbyDeck.release() }
        runCatching { activeDeck.release() }
        mediaSession?.run {
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
