package com.example.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.example.MainActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (audioSessionId == currentSessionId && equalizer != null) return
        release()
        currentSessionId = audioSessionId
        runCatching {
            val eq = Equalizer(0, audioSessionId).apply { enabled = true }
            equalizer = eq
            _isHardwareAttached.value = true
            applyBandsDb(pendingBandsDb)
        }.onFailure {
            _isHardwareAttached.value = false
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = pendingBassStrength > 0
                if (strengthSupported) {
                    setStrength(pendingBassStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            presetReverb = PresetReverb(0, audioSessionId).apply {
                preset = pendingReverbPreset.toShort()
                enabled = pendingReverbPreset > 0
            }
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(pendingLoudnessGainMb.coerceIn(0, 1500))
                enabled = pendingLoudnessGainMb > 0
            }
        }
    }

    fun applyBandsDb(bandsDb: List<Float>) {
        pendingBandsDb = bandsDb
        val eq = equalizer ?: return
        runCatching {
            val numBands = eq.numberOfBands.toInt().coerceAtMost(bandsDb.size)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            for (i in 0 until numBands) {
                val targetMb = (bandsDb[i] * 100f).toInt().coerceIn(minMb, maxMb)
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
        }
    }

    fun applyBassBoost(strength: Int) {
        pendingBassStrength = strength.coerceIn(0, 1000)
        val bb = bassBoost ?: return
        runCatching {
            bb.enabled = pendingBassStrength > 0
            if (bb.strengthSupported) {
                bb.setStrength(pendingBassStrength.toShort())
            }
        }
    }

    fun applyReverbPreset(preset: Int) {
        pendingReverbPreset = preset.coerceIn(0, 6)
        val pr = presetReverb ?: return
        runCatching {
            pr.preset = pendingReverbPreset.toShort()
            pr.enabled = pendingReverbPreset > 0
        }
    }

    fun applyLoudnessEnhancer(gainMb: Int) {
        pendingLoudnessGainMb = gainMb.coerceIn(0, 1500)
        val le = loudnessEnhancer ?: return
        runCatching {
            le.setTargetGain(pendingLoudnessGainMb)
            le.enabled = pendingLoudnessGainMb > 0
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { presetReverb?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        presetReverb = null
        loudnessEnhancer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
        _isHardwareAttached.value = false
    }
}

/**
 * Background playback engine powered by Media3 [MediaLibraryService] + [ExoPlayer],
 * [NoctyMediaCache] (SimpleCache), hardware [NoctyDspEngine], AudioFocus handling,
 * and WakeLock / WifiLock protection.
 */
class NoctyPlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private val libraryCallback = object : MediaLibrarySession.Callback {
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootItem = MediaItem.Builder()
                .setMediaId("nocty_root")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("NOCTY Audio")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val currentItems = buildList {
                val player = session.player
                for (i in 0 until player.mediaItemCount) {
                    add(player.getMediaItemAt(i))
                }
            }
            return Futures.immediateFuture(LibraryResult.ofItemList(ImmutableList.copyOf(currentItems), params))
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        initLocks()

        val cacheDataSourceFactory = NoctyMediaCache.buildCacheDataSourceFactory(this)
        val mediaSourceFactory = DefaultMediaSourceFactory(cacheDataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true) // Automatic AudioFocusRequest handling
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                NoctyDspEngine.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePowerAndWifiLocks(
                    shouldHold = isPlaying || player.playbackState == Player.STATE_BUFFERING
                )
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    NoctyDspEngine.attachToSession(player.audioSessionId)
                }
                updatePowerAndWifiLocks(
                    shouldHold = player.isPlaying || playbackState == Player.STATE_BUFFERING
                )
            }
        })
        NoctyDspEngine.attachToSession(player.audioSessionId)

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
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

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        updatePowerAndWifiLocks(false)
        NoctyDspEngine.release()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }
}
