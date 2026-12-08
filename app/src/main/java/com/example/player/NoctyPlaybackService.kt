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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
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

    fun currentBandsDb(): List<Float> = pendingBandsDb

    fun currentReverbPreset(): Int = pendingReverbPreset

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

    fun applyBandsTransientDb(bandsDb: List<Float>) {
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

    fun applyReverbTransientPreset(preset: Int) {
        val pr = presetReverb ?: return
        runCatching {
            val safe = preset.coerceIn(0, 6)
            pr.preset = safe.toShort()
            pr.enabled = safe > 0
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
        const val ACTION_SET_SLEEP_TIMER = "com.example.nocty.ACTION_SET_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.example.nocty.ACTION_CANCEL_SLEEP_TIMER"
        const val ACTION_PRECUE_DECK_B = "com.example.nocty.ACTION_PRECUE_DECK_B"
        const val ACTION_START_DECK_TRANSITION = "com.example.nocty.ACTION_START_DECK_TRANSITION"
        const val ACTION_CANCEL_DECK_TRANSITION = "com.example.nocty.ACTION_CANCEL_DECK_TRANSITION"
        const val ACTION_IMMEDIATE_SWAP_DECK_B = "com.example.nocty.ACTION_IMMEDIATE_SWAP_DECK_B"
        const val EXTRA_DURATION_SEC = "extra_duration_sec"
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
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var activeDeck: ExoPlayer
    private lateinit var standbyDeck: ExoPlayer
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var isTaskRemovedInBackground = false
    private var screenOffReceiverRegistered = false
    private val imageLoader by lazy { ImageLoader.Builder(this).build() }
    private var sleepTimerJob: Job? = null
    private var sleepEndOfTrackArmed = false
    private var deckTransitionJob: Job? = null
    private var precuedTrackId: String? = null
    private var standbyReadyTrackId: String? = null
    private var lastSleepRemainingSec: Int = -1
    private var lastMixActive: Boolean = false

    private val cmdLove = SessionCommand(ACTION_TOGGLE_LOVE, Bundle.EMPTY)
    private val cmdClose = SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY)
    private val cmdSetSleepTimer = SessionCommand(ACTION_SET_SLEEP_TIMER, Bundle.EMPTY)
    private val cmdCancelSleepTimer = SessionCommand(ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY)
    private val cmdPrecueDeckB = SessionCommand(ACTION_PRECUE_DECK_B, Bundle.EMPTY)
    private val cmdStartDeckTransition = SessionCommand(ACTION_START_DECK_TRANSITION, Bundle.EMPTY)
    private val cmdCancelDeckTransition = SessionCommand(ACTION_CANCEL_DECK_TRANSITION, Bundle.EMPTY)
    private val cmdImmediateSwapDeckB = SessionCommand(ACTION_IMMEDIATE_SWAP_DECK_B, Bundle.EMPTY)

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
                .add(cmdSetSleepTimer)
                .add(cmdCancelSleepTimer)
                .add(cmdPrecueDeckB)
                .add(cmdStartDeckTransition)
                .add(cmdCancelDeckTransition)
                .add(cmdImmediateSwapDeckB)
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
                    cancelServiceSleepTimer(session)
                    cancelDeckTransition(session)
                    session.player.pause()
                    session.player.stop()
                    session.player.clearMediaItems()
                    updatePowerAndWifiLocks(false)
                    stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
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

        fun createDeckPlayer(): ExoPlayer {
            val deck = ExoPlayer.Builder(this)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
            deck.addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (deck == activeDeck) {
                        NoctyDspEngine.attachToSession(audioSessionId)
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (deck != activeDeck) return
                    val active = isPlaying || deck.playbackState == Player.STATE_BUFFERING
                    updatePowerAndWifiLocks(shouldHold = active)
                    if (isTaskRemovedInBackground && !active && deck.playbackState == Player.STATE_IDLE) {
                        stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (deck == standbyDeck) {
                        val readyId = if (playbackState == Player.STATE_READY) precuedTrackId else null
                        if (standbyReadyTrackId != readyId) {
                            standbyReadyTrackId = readyId
                            mediaLibrarySession?.let { s ->
                                publishMixExtras(s, mixActive = lastMixActive, completedTrackId = null)
                            }
                        }
                        return
                    }
                    if (deck != activeDeck) return
                    if (playbackState == Player.STATE_READY) {
                        NoctyDspEngine.attachToSession(deck.audioSessionId)
                    }
                    if (playbackState == Player.STATE_ENDED && sleepEndOfTrackArmed) {
                        mediaLibrarySession?.let { cancelServiceSleepTimer(it) }
                        deck.pause()
                        deck.volume = 1.0f
                    }
                    val active = deck.isPlaying || playbackState == Player.STATE_BUFFERING
                    updatePowerAndWifiLocks(shouldHold = active)
                    if (isTaskRemovedInBackground && (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED)) {
                        stopService(Intent(this@NoctyPlaybackService, NoctyFloatingIslandService::class.java))
                        stopSelf()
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

        mediaLibrarySession = MediaLibrarySession.Builder(this, activeDeck, libraryCallback)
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
                            player.pause()
                            player.volume = 1.0f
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
                session.player.pause()
                session.player.volume = 1.0f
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
        runCatching {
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
        if (precuedTrackId != nextTrackId) {
            precueStandbyDeck(session, args)
        }
        deckTransitionJob?.cancel()
        deckTransitionJob = serviceScope.launch(Dispatchers.Main) {
            val outgoing = activeDeck
            val incoming = standbyDeck
            val baseBands = NoctyDspEngine.currentBandsDb()
            val baseReverb = NoctyDspEngine.currentReverbPreset()

            lastMixActive = true
            publishMixExtras(session, mixActive = true, completedTrackId = null)

            incoming.volume = 0f
            incoming.playWhenReady = true
            incoming.play()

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
                outgoing.volume = kotlin.math.cos(angle).toFloat().coerceIn(0f, 1f)
                incoming.volume = kotlin.math.sin(angle).toFloat().coerceIn(0f, 1f)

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
            incoming.volume = 1.0f
            outgoing.volume = 1.0f
            outgoing.pause()
            outgoing.stop()
            outgoing.clearMediaItems()

            activeDeck = incoming
            standbyDeck = outgoing
            precuedTrackId = null
            standbyReadyTrackId = null
            if (session.player != activeDeck) {
                session.player = activeDeck
            }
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

        incoming.volume = 1.0f
        incoming.playWhenReady = true
        incoming.play()

        outgoing.volume = 1.0f
        outgoing.pause()
        outgoing.stop()
        outgoing.clearMediaItems()

        activeDeck = incoming
        standbyDeck = outgoing
        precuedTrackId = null
        standbyReadyTrackId = null
        if (session.player != activeDeck) {
            session.player = activeDeck
        }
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
        runCatching {
            activeDeck.volume = 1.0f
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
        sleepTimerJob?.cancel()
        deckTransitionJob?.cancel()
        if (screenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        updatePowerAndWifiLocks(false)
        NoctyDspEngine.release()
        runCatching { standbyDeck.release() }
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }
}
