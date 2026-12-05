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
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.MainActivity
import com.example.NoctyApplication
import com.example.R
import com.example.ui.screens.GlassLockScreenActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
 * Spotify-grade background playback engine powered by Media3 [MediaLibraryService] + [ExoPlayer],
 * [NoctyMediaCache] (SimpleCache), hardware [NoctyDspEngine], AudioFocus handling,
 * custom Lock Screen Media Notification (Love, Prev, Play/Pause, Next, Close) + WakeLock/WifiLock.
 */
@OptIn(UnstableApi::class)
class NoctyPlaybackService : MediaLibraryService() {

    companion object {
        const val ACTION_TOGGLE_LOVE = "com.example.nocty.ACTION_TOGGLE_LOVE"
        const val ACTION_CLOSE_PLAYER = "com.example.nocty.ACTION_CLOSE_PLAYER"
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaLibrarySession: MediaLibrarySession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var isTaskRemovedInBackground = false
    private var screenOffReceiverRegistered = false
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }

    private val cmdLove = SessionCommand(ACTION_TOGGLE_LOVE, Bundle.EMPTY)
    private val cmdClose = SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY)

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_SCREEN_OFF) return
            val cfg = NoctyOverlayStateBridge.islandConfig.value
            val player = mediaLibrarySession?.player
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
                        .size(512)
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

    private val libraryCallback = object : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(cmdLove)
                .add(cmdClose)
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
                    session.player.pause()
                    session.player.stop()
                    session.player.clearMediaItems()
                    updatePowerAndWifiLocks(false)
                    stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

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

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        registerScreenOffReceiverIfNeeded()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                NoctyDspEngine.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val active = isPlaying || player.playbackState == Player.STATE_BUFFERING
                updatePowerAndWifiLocks(shouldHold = active)
                if (isTaskRemovedInBackground && !active && player.playbackState == Player.STATE_IDLE) {
                    stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    NoctyDspEngine.attachToSession(player.audioSessionId)
                }
                val active = player.isPlaying || playbackState == Player.STATE_BUFFERING
                updatePowerAndWifiLocks(shouldHold = active)
                if (isTaskRemovedInBackground && (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED)) {
                    stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
                    stopSelf()
                }
            }
        })
        NoctyDspEngine.attachToSession(player.audioSessionId)

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(customBitmapLoader)
            .setCustomLayout(buildNotificationButtons(NoctyOverlayStateBridge.snapshot.value.isFavorite))
            .build()

        serviceScope.launch(Dispatchers.Main) {
            var lastFav: Boolean? = null
            NoctyOverlayStateBridge.snapshot.collect { snap ->
                if (lastFav != snap.isFavorite) {
                    lastFav = snap.isFavorite
                    mediaLibrarySession?.setCustomLayout(buildNotificationButtons(snap.isFavorite))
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
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        isTaskRemovedInBackground = true
        val player = mediaLibrarySession?.player
        // Spotify-grade anti-kill: stay alive if actively playing or buffering; otherwise immediately clean up Dynamic Island & service
        val activelyPlaying = player != null &&
            player.playWhenReady &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackState != Player.STATE_ENDED &&
            player.mediaItemCount > 0
        if (!activelyPlaying) {
            runCatching {
                stopService(Intent(this, NoctyFloatingIslandService::class.java))
            }
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (screenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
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
