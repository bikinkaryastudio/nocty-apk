package com.example.player

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.data.local.NoctyDatabase
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.local.PreferencesRepository
import com.example.data.model.AudioDspState
import com.example.data.model.AudioQuality
import com.example.data.model.AudioStreamTier
import com.example.data.model.EqPreset
import com.example.data.model.MvStreamCandidate
import com.example.data.model.NoctyRepeatMode
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.data.model.TransitionMode
import com.example.data.remote.MusicCatalogApi
import com.example.data.remote.ResolvedStream
import com.example.data.remote.StreamCandidate
import com.example.ui.theme.NoctyPalette
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isResolvingStream: Boolean = false,
    val isConnecting: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: NoctyRepeatMode = NoctyRepeatMode.OFF,
    val sleepTimerRemainingSec: Int? = null,
    val sleepTimerEndOfTrack: Boolean = false,
    val dominantColor: Color = Color(0xFF3A3A3C),
    val secondaryGlowColor: Color = NoctyPalette.AuroraViolet,
    val tertiaryGlowColor: Color = Color(0xFF8E8E93),
    val dspState: AudioDspState = AudioDspState(),
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val activeStreamTier: AudioStreamTier? = null,
    val resolvedBitrateKbps: Int = 160,
    val streamCodecLabel: String = "AAC",
    val streamSampleRateHz: Int = 44100,
    val isCurrentTrackCachedOffline: Boolean = false,
    val mvCandidates: List<MvStreamCandidate> = emptyList(),
    val activeMvIndex: Int = 0,
    val isLoadingMv: Boolean = false,
    val relayStatusMessage: String? = null,
    val playbackError: String? = null,
    val transitionMode: TransitionMode = TransitionMode.AUTOMIX,
    val crossfadeSeconds: Int = 3,
    val gaplessPlayback: Boolean = true,
    val isMixing: Boolean = false,
    val mixingNextTrack: Track? = null,
    val isMoodRadioActive: Boolean = false,
    val isRadioRefreshing: Boolean = false
)

class NoctyPlayerManager(
    context: Context,
    private val musicCatalogApi: MusicCatalogApi = MusicCatalogApi(),
    private val localLibraryRepository: NoctyLocalLibraryRepository? = null
) {
    private val context: Context = context.applicationContext
    private val preferencesRepository by lazy { PreferencesRepository(this.context) }
    /**
     * Single-Door On-Demand Audio Resolver:
     * Tier 1 Local -> Tier 2 Verified Offline -> Tier 3a InnerTube (ANDROID_MUSIC/IOS_MUSIC)
     * -> Tier 3b Piped/Invidious (4s mirror timeout) -> Tier 3c Hidden WebView Bridge,
     * strictly locked to the same [Track.videoId].
     */
    private suspend fun resolveAudioSingleDoor(
        track: Track,
        quality: AudioQuality
    ): Pair<String?, ResolvedStream> {
        val dlEntity = runCatching { localLibraryRepository?.getDownload(track.id) }.getOrNull()
        val verifiedOfflineUri = withContext(Dispatchers.IO) {
            NoctyMediaCache.verifyOfflineUri(context, track, dlEntity)
        }

        if (track.isLocalAudio || track.localUri?.startsWith("local:") == true || !verifiedOfflineUri.isNullOrBlank()) {
            val fastLocal = musicCatalogApi.resolvePlayableAudioUrl(
                track = track,
                quality = quality,
                offlineUri = verifiedOfflineUri
            )
            return verifiedOfflineUri to fastLocal
        }

        val resolved = runCatching {
            musicCatalogApi.resolvePlayableAudioUrl(
                track = track,
                quality = quality,
                offlineUri = null
            )
        }.getOrElse {
            ResolvedStream(url = null, isFullStream = false, durationMs = track.durationMs)
        }

        if (!resolved.url.isNullOrBlank()) {
            return null to resolved
        }

        val lockedVideoId = resolved.permanentMediaId
            ?: track.videoId?.takeIf { it.isNotBlank() }
            ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
            ?: runCatching { musicCatalogApi.resolveOrLockVideoId(track) }.getOrNull()

        if (!lockedVideoId.isNullOrBlank()) {
            val webViewCandidate = NoctyWebViewAudioBridge.extractAudioStreamByVideoId(
                context = context,
                videoId = lockedVideoId,
                quality = quality,
                fallbackDurationMs = track.durationMs
            )
            if (webViewCandidate != null) {
                return null to ResolvedStream(
                    url = webViewCandidate.url,
                    isFullStream = true,
                    durationMs = webViewCandidate.durationMs.takeIf { it > 60_000L } ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = webViewCandidate.bitrateKbps,
                    codec = webViewCandidate.codec,
                    sampleRateHz = webViewCandidate.sampleRateHz,
                    userAgent = webViewCandidate.userAgent,
                    useBrowserReferer = webViewCandidate.useBrowserReferer,
                    fallbackCandidates = listOf(webViewCandidate),
                    permanentMediaId = lockedVideoId,
                    permanentSourceType = "YOUTUBE"
                )
            }
        }

        return null to resolved
    }

    companion object {
        const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        const val MIRROR_CONNECT_TIMEOUT_MS = 4_000
        const val MIRROR_READ_TIMEOUT_MS = 8_000

        @Volatile
        private var sharedInstance: NoctyPlayerManager? = null

        fun getInstance(
            context: Context,
            musicCatalogApi: MusicCatalogApi = MusicCatalogApi(),
            localLibraryRepository: NoctyLocalLibraryRepository? = null
        ): NoctyPlayerManager {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: NoctyPlayerManager(
                    context = context.applicationContext,
                    musicCatalogApi = musicCatalogApi,
                    localLibraryRepository = localLibraryRepository ?: NoctyLocalLibraryRepository(
                        NoctyDatabase.getInstance(context.applicationContext)
                    )
                ).also { sharedInstance = it }
            }
        }

        fun instanceOrNull(): NoctyPlayerManager? = sharedInstance
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val imageLoader = ImageLoader.Builder(context).build()
    private val paletteCache = LruCache<String, Triple<Color, Color, Color>>(48)

    @OptIn(UnstableApi::class)
    val browserHttpDataSourceFactory: DefaultHttpDataSource.Factory =
        createBrowserHttpDataSourceFactory()

    @OptIn(UnstableApi::class)
    fun createBrowserHttpDataSourceFactory(
        userAgentOverride: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): DefaultHttpDataSource.Factory {
        val candidateUa = userAgentOverride?.trim().orEmpty()
        val effectiveUserAgent = if (candidateUa.contains("com.google.android.youtube")) {
            candidateUa
        } else {
            BROWSER_USER_AGENT
        }
        val requestHeaders = buildMap {
            put("User-Agent", effectiveUserAgent)
            putAll(extraHeaders)
        }
        return DefaultHttpDataSource.Factory()
            .setUserAgent(effectiveUserAgent)
            .setDefaultRequestProperties(requestHeaders)
            .setConnectTimeoutMs(MIRROR_CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(MIRROR_READ_TIMEOUT_MS)
            .setAllowCrossProtocolRedirects(true)
    }

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var colorJob: Job? = null
    private var resolveJob: Job? = null
    private var mvResolveJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var precueJob: Job? = null
    private var pendingResolveAndPlay: Pair<Track, List<Track>>? = null
    private var startPositionAfterPrepareMs: Long = 0L
    private var lastRetriedTrackId: String? = null
    private var relayRecoveryTrackId: String? = null
    private var relayRecoveryJob: Job? = null
    private var mirrorWatchdogJob: Job? = null
    private var activeCandidates: List<StreamCandidate> = emptyList()
    private var activeCandidateIndex: Int = 0
    private var currentActiveUrl: String? = null

    private var plannedNextForTrackId: String? = null
    private var plannedNextTrack: Track? = null
    private var precuedPairKey: String? = null
    private var precuedReadyPairKey: String? = null
    private var precuedNextStreamUrl: String? = null
    private var standbyReadyTrackId: String? = null
    private var transitionStartedForPairKey: String? = null

    private var onPlaybackChangedCallback: ((Track?, Boolean, Long) -> Unit)? = null
    private var onTrackCompletedNaturallyCallback: ((Track) -> Unit)? = null
    private var onQueueExhaustedCallback: ((Track) -> Unit)? = null

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            if (extras.containsKey(NoctyPlaybackService.EXTRA_SLEEP_REMAINING_SEC) ||
                extras.containsKey(NoctyPlaybackService.EXTRA_SLEEP_END_OF_TRACK)
            ) {
                val rem = extras.getInt(NoctyPlaybackService.EXTRA_SLEEP_REMAINING_SEC, -1)
                val endOfTrack = extras.getBoolean(NoctyPlaybackService.EXTRA_SLEEP_END_OF_TRACK, false)
                _state.update {
                    it.copy(
                        sleepTimerRemainingSec = rem.takeIf { s -> s >= 0 },
                        sleepTimerEndOfTrack = endOfTrack
                    )
                }
            }
            if (extras.containsKey(NoctyPlaybackService.EXTRA_STANDBY_READY_TRACK_ID)) {
                standbyReadyTrackId = extras.getString(NoctyPlaybackService.EXTRA_STANDBY_READY_TRACK_ID)
            } else if (extras.containsKey(NoctyPlaybackService.EXTRA_MIX_ACTIVE)) {
                standbyReadyTrackId = null
            }
            val completedId = extras.getString(NoctyPlaybackService.EXTRA_MIX_COMPLETED_TRACK_ID)
            val mixActive = extras.getBoolean(NoctyPlaybackService.EXTRA_MIX_ACTIVE, false)
            if (!completedId.isNullOrBlank()) {
                val target = _state.value.mixingNextTrack?.takeIf { it.id == completedId }
                    ?: _state.value.queue.firstOrNull { it.id == completedId }
                if (target != null) {
                    val resolvedTrack = if (!precuedNextStreamUrl.isNullOrBlank() && !target.isLocalAudio) {
                        target.copy(streamUrl = precuedNextStreamUrl)
                    } else target
                    resetDeckPlanning()
                    _state.update {
                        it.copy(
                            currentTrack = resolvedTrack,
                            isMixing = false,
                            mixingNextTrack = null,
                            positionMs = 0L,
                            durationMs = resolvedTrack.durationMs,
                            isBuffering = false,
                            isResolvingStream = false,
                            isConnecting = false,
                            playbackError = null
                        )
                    }
                    extractDynamicColors(resolvedTrack)
                    NoctyOverlayStateBridge.update(resolvedTrack, true, 0L, resolvedTrack.durationMs)
                    onPlaybackChangedCallback?.invoke(resolvedTrack, true, 0L)
                } else {
                    _state.update { it.copy(isMixing = false, mixingNextTrack = null) }
                }
            } else if (extras.containsKey(NoctyPlaybackService.EXTRA_MIX_ACTIVE)) {
                _state.update {
                    it.copy(
                        isMixing = mixActive,
                        mixingNextTrack = if (mixActive) it.mixingNextTrack else null
                    )
                }
            }
        }
    }

    init {
        NoctyStreamHeaderBridge.httpDataSourceFactoryProvider = { uriStr, policy ->
            val headers = if (policy.useBrowserReferer && (
                    uriStr.contains("googlevideo.com", ignoreCase = true) ||
                        uriStr.contains("youtube.com", ignoreCase = true)
                    )
            ) {
                mapOf("Referer" to "https://www.youtube.com/")
            } else {
                emptyMap()
            }
            createBrowserHttpDataSourceFactory(
                userAgentOverride = policy.userAgent,
                extraHeaders = headers
            )
        }
        ensureConnected()
        scope.launch {
            NoctyDspEngine.isHardwareAttached.collect { attached ->
                _state.update { it.copy(dspState = it.dspState.copy(isHardwareEqAttached = attached)) }
            }
        }
    }

    fun setPlaybackChangedCallback(callback: ((Track?, Boolean, Long) -> Unit)?) {
        onPlaybackChangedCallback = callback
    }

    fun setTrackCompletedNaturallyCallback(callback: ((Track) -> Unit)?) {
        onTrackCompletedNaturallyCallback = callback
    }

    fun setQueueExhaustedCallback(callback: ((Track) -> Unit)?) {
        onQueueExhaustedCallback = callback
    }

    fun setMoodRadioStatus(active: Boolean, refreshing: Boolean = _state.value.isRadioRefreshing) {
        _state.update { it.copy(isMoodRadioActive = active, isRadioRefreshing = refreshing) }
    }

    fun replaceUpcomingQueueAfterCurrent(anchorTrackId: String, newUpcoming: List<Track>) {
        val current = _state.value
        val curTrack = current.currentTrack ?: return
        if (curTrack.id != anchorTrackId) return

        val curIdx = current.queue.indexOfFirst { it.id == anchorTrackId }
        val keptPrefix = if (curIdx >= 0) current.queue.take(curIdx + 1) else listOf(curTrack)
        val prefixIds = keptPrefix.map { it.id }.toSet()
        val prefixVids = keptPrefix.mapNotNull { it.videoId?.takeIf(String::isNotBlank) }.toSet()

        val filteredUpcoming = newUpcoming.filter { cand ->
            cand.id !in prefixIds &&
                (cand.videoId.isNullOrBlank() || cand.videoId !in prefixVids)
        }
        val nextImmediate = filteredUpcoming.firstOrNull()
        val prevPlannedNext = plannedNextTrack
        val updatedQueue = keptPrefix + filteredUpcoming

        if (prevPlannedNext != null && nextImmediate?.id != prevPlannedNext.id) {
            if (current.isMixing) cancelActiveTransition()
            resetDeckPlanning()
        }

        _state.update {
            it.copy(
                queue = updatedQueue,
                isMoodRadioActive = true,
                isRadioRefreshing = false
            )
        }
    }

    fun appendTracksToQueue(newTracks: List<Track>) {
        if (newTracks.isEmpty()) {
            _state.update { it.copy(isRadioRefreshing = false) }
            return
        }
        _state.update { current ->
            val existingIds = current.queue.map { it.id }.toSet()
            val existingVids = current.queue.mapNotNull { it.videoId?.takeIf(String::isNotBlank) }.toSet()
            val additions = newTracks.filter { cand ->
                cand.id !in existingIds &&
                    (cand.videoId.isNullOrBlank() || cand.videoId !in existingVids)
            }
            if (additions.isEmpty()) {
                current.copy(isRadioRefreshing = false)
            } else {
                current.copy(
                    queue = current.queue + additions,
                    isMoodRadioActive = true,
                    isRadioRefreshing = false
                )
            }
        }
    }

    fun hasNavigableQueue(): Boolean {
        val cur = _state.value
        return cur.queue.isNotEmpty() || cur.currentTrack != null
    }

    fun isActivelyResolvingOrPlaying(): Boolean {
        val cur = _state.value
        return cur.isPlaying || cur.isBuffering || cur.isResolvingStream || cur.isConnecting || cur.isMixing
    }

    fun installBackgroundFavoriteHandler() {
        NoctyOverlayStateBridge.setOnToggleFavoriteHandler {
            val active = _state.value.currentTrack ?: return@setOnToggleFavoriteHandler
            scope.launch(Dispatchers.IO) {
                val updated = runCatching { preferencesRepository.toggleFavoriteTrack(active) }.getOrNull()
                    ?: return@launch
                val favIds = updated.map { it.id }.toSet()
                val isFav = active.id in favIds
                runCatching { localLibraryRepository?.setFavorite(active, isFav) }
                syncFavoriteStatus(favIds)
                val snap = _state.value
                NoctyOverlayStateBridge.update(snap.currentTrack, snap.isPlaying, snap.positionMs, snap.durationMs)
            }
        }
    }

    fun pauseAndStopFromNotificationClose() {
        resolveJob?.cancel()
        relayRecoveryJob?.cancel()
        mirrorWatchdogJob?.cancel()
        precueJob?.cancel()
        cancelActiveTransition()
        resetDeckPlanning()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                isResolvingStream = false,
                isConnecting = false,
                relayStatusMessage = null,
                isMixing = false,
                mixingNextTrack = null
            )
        }
        val cur = _state.value
        NoctyOverlayStateBridge.update(cur.currentTrack, false, cur.positionMs, cur.durationMs)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    isConnecting = if (isPlaying) false else it.isConnecting,
                    isBuffering = if (isPlaying) false else it.isBuffering,
                    relayStatusMessage = if (isPlaying) null else it.relayStatusMessage,
                    playbackError = if (isPlaying) null else it.playbackError
                )
            }
            if (isPlaying) {
                lastRetriedTrackId = null
                relayRecoveryTrackId = null
                mirrorWatchdogJob?.cancel()
                startProgressLoop()
            } else {
                stopProgressLoop()
            }
            val cur = _state.value
            NoctyOverlayStateBridge.update(cur.currentTrack, isPlaying, cur.positionMs, cur.durationMs)
            onPlaybackChangedCallback?.invoke(cur.currentTrack, isPlaying, cur.positionMs)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val controller = mediaController
            val duration = controller?.duration?.takeIf { it > 0L }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            if (playbackState == Player.STATE_READY) {
                mirrorWatchdogJob?.cancel()
            }
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    isConnecting = if (playbackState == Player.STATE_READY) false else it.isConnecting,
                    isResolvingStream = if (playbackState == Player.STATE_READY) false else it.isResolvingStream,
                    relayStatusMessage = if (playbackState == Player.STATE_READY) null else it.relayStatusMessage,
                    playbackError = if (playbackState == Player.STATE_READY) null else it.playbackError,
                    durationMs = duration
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                if (_state.value.sleepTimerEndOfTrack) {
                    _state.update { it.copy(sleepTimerEndOfTrack = false, sleepTimerRemainingSec = null) }
                    return
                }
                handleTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.w("NoctyAudio", "ExoPlayer onPlayerError code=${error.errorCodeName}: ${error.message}")
            NoctyMediaCache.evictCachedUrl(context, currentActiveUrl)
            val cur = _state.value
            val track = cur.currentTrack
            val controller = mediaController
            if (track != null) {
                musicCatalogApi.evictStreamCacheForTrack(track.id, track.videoId)
            }

            // Auto-rotate seamlessly through collected fallback candidates for this exact videoId
            if (track != null && controller != null && activeCandidateIndex + 1 < activeCandidates.size) {
                activeCandidateIndex += 1
                val nextCand = activeCandidates[activeCandidateIndex]
                NoctyStreamHeaderBridge.rememberForUrl(
                    url = nextCand.url,
                    userAgent = nextCand.userAgent,
                    useBrowserReferer = nextCand.useBrowserReferer
                )
                val updatedTrack = track.copy(
                    streamUrl = if (track.isLocalAudio) track.streamUrl else nextCand.url,
                    videoId = nextCand.permanentMediaId ?: track.videoId,
                    durationMs = nextCand.durationMs.takeIf { it > 60_000L } ?: track.durationMs
                )
                currentActiveUrl = nextCand.url
                _state.update {
                    it.copy(
                        currentTrack = updatedTrack,
                        isBuffering = true,
                        isConnecting = true,
                        relayStatusMessage = "Menghubungkan jalur audio...",
                        resolvedBitrateKbps = nextCand.bitrateKbps.takeIf { k -> k > 0 } ?: it.resolvedBitrateKbps,
                        streamCodecLabel = nextCand.codec.ifBlank { it.streamCodecLabel },
                        streamSampleRateHz = nextCand.sampleRateHz.takeIf { hz -> hz > 0 } ?: it.streamSampleRateHz,
                        playbackError = null
                    )
                }
                Log.i("NoctyAudio", "Auto-fallback to candidate #$activeCandidateIndex (${nextCand.sourceLabel}) for ${track.title}")
                prepareAndPlayMediaItem(controller, updatedTrack, nextCand.url, cur.positionMs)
                return
            }

            // Tier 2 / Tier 3 Recovery on the exact same locked videoId: 4s Mirrors -> Hidden WebView Bridge
            if (track != null && controller != null && relayRecoveryTrackId != track.id) {
                relayRecoveryTrackId = track.id
                _state.update {
                    it.copy(
                        isBuffering = true,
                        isConnecting = true,
                        relayStatusMessage = "Menghubungkan jalur audio...",
                        playbackError = null
                    )
                }
                relayRecoveryJob?.cancel()
                relayRecoveryJob = scope.launch {
                    val relayCandidates = runCatching {
                        musicCatalogApi.resolveAudioViaFallbackRelays(track, _state.value.audioQuality)
                    }.getOrElse { emptyList() }.toMutableList()

                    if (relayCandidates.isEmpty()) {
                        val lockedVid = track.videoId
                            ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                            ?: runCatching { musicCatalogApi.resolveOrLockVideoId(track) }.getOrNull()
                        if (!lockedVid.isNullOrBlank()) {
                            NoctyWebViewAudioBridge.extractAudioStreamByVideoId(
                                context = context,
                                videoId = lockedVid,
                                quality = _state.value.audioQuality,
                                fallbackDurationMs = track.durationMs
                            )?.let { relayCandidates += it }
                        }
                    }

                    val activeCtrl = mediaController
                    if (relayCandidates.isNotEmpty() && activeCtrl != null && _state.value.currentTrack?.id == track.id) {
                        activeCandidates = relayCandidates
                        activeCandidateIndex = 0
                        val best = relayCandidates.first()
                        relayCandidates.forEach { cand ->
                            NoctyStreamHeaderBridge.rememberForUrl(cand.url, cand.userAgent, cand.useBrowserReferer)
                        }
                        currentActiveUrl = best.url
                        val updatedTrack = track.copy(
                            streamUrl = if (track.isLocalAudio) track.streamUrl else best.url,
                            videoId = best.permanentMediaId ?: track.videoId,
                            durationMs = best.durationMs.takeIf { d -> d > 60_000L } ?: track.durationMs
                        )
                        _state.update {
                            it.copy(
                                currentTrack = updatedTrack,
                                isBuffering = true,
                                isConnecting = true,
                                relayStatusMessage = "Menghubungkan jalur audio...",
                                resolvedBitrateKbps = best.bitrateKbps,
                                streamCodecLabel = best.codec,
                                streamSampleRateHz = best.sampleRateHz,
                                playbackError = null
                            )
                        }
                        prepareAndPlayMediaItem(activeCtrl, updatedTrack, best.url, cur.positionMs)
                        return@launch
                    }

                    if (lastRetriedTrackId != track.id && activeCtrl != null && _state.value.currentTrack?.id == track.id) {
                        lastRetriedTrackId = track.id
                        musicCatalogApi.evictStreamCacheForTrack(track.id, track.videoId)
                        resolveAndPlayInternal(activeCtrl, track.copy(streamUrl = null), cur.queue, cur.positionMs)
                    } else if (_state.value.currentTrack?.id == track.id) {
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isResolvingStream = false,
                                isConnecting = false,
                                isPlaying = false,
                                relayStatusMessage = null,
                                playbackError = "Jalur audio sibuk — Ketuk untuk muat ulang"
                            )
                        }
                    }
                }
                return
            }

            if (track != null && controller != null && lastRetriedTrackId != track.id) {
                lastRetriedTrackId = track.id
                musicCatalogApi.evictStreamCacheForTrack(track.id, track.videoId)
                resolveAndPlayInternal(controller, track.copy(streamUrl = null), cur.queue, cur.positionMs)
                return
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isResolvingStream = false,
                    isConnecting = false,
                    isPlaying = false,
                    relayStatusMessage = null,
                    playbackError = "Jalur audio sibuk — Ketuk untuk muat ulang"
                )
            }
        }
    }

    fun ensureConnected() {
        if (mediaController == null && controllerFuture == null) {
            connectController()
        }
    }

    private fun connectController() {
        try {
            val token = SessionToken(context, ComponentName(context, NoctyPlaybackService::class.java))
            val future = MediaController.Builder(context, token)
                .setListener(controllerListener)
                .buildAsync()
            controllerFuture = future
            future.addListener({
                val controller = runCatching { future.get() }.getOrNull()
                if (controller == null) {
                    controllerFuture = null
                    return@addListener
                }
                mediaController = controller
                controller.addListener(playerListener)
                applyPlaybackParametersToController(controller)
                pendingResolveAndPlay?.let { (track, queue) ->
                    pendingResolveAndPlay = null
                    resolveAndPlayInternal(controller, track, queue, startPositionAfterPrepareMs)
                }
            }, ContextCompat.getMainExecutor(context))
        } catch (e: Throwable) {
            e.printStackTrace()
            controllerFuture = null
        }
    }

    fun playTrack(track: Track, queue: List<Track>, startPositionMs: Long = 0L) {
        val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        // Immediately stop prior extraction jobs, mirror watchdogs, and active/standby decks so old songs never stick
        resolveJob?.cancel()
        relayRecoveryJob?.cancel()
        mirrorWatchdogJob?.cancel()
        mvResolveJob?.cancel()
        cancelActiveTransition()
        resetDeckPlanning()
        mediaController?.let { ctrl ->
            runCatching {
                ctrl.pause()
                ctrl.stop()
                ctrl.clearMediaItems()
                ctrl.sendCustomCommand(
                    SessionCommand(NoctyPlaybackService.ACTION_RESET_ACTIVE_DECK, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
        }

        startPositionAfterPrepareMs = startPositionMs.coerceAtLeast(0L)
        lastRetriedTrackId = null
        relayRecoveryTrackId = null
        activeCandidates = emptyList()
        activeCandidateIndex = 0
        currentActiveUrl = null
        _state.update {
            it.copy(
                currentTrack = track,
                queue = effectiveQueue,
                isPlaying = false,
                isBuffering = true,
                isResolvingStream = true,
                isConnecting = true,
                relayStatusMessage = "Menghubungkan jalur audio...",
                positionMs = startPositionAfterPrepareMs,
                durationMs = track.durationMs,
                mvCandidates = emptyList(),
                activeMvIndex = 0,
                isLoadingMv = false,
                playbackError = null,
                isMixing = false,
                mixingNextTrack = null
            )
        }
        extractDynamicColors(track)

        val controller = mediaController
        if (controller == null) {
            pendingResolveAndPlay = track to effectiveQueue
            ensureConnected()
        } else {
            resolveAndPlayInternal(controller, track, effectiveQueue, startPositionAfterPrepareMs)
        }
    }

    fun retryCurrentTrack() {
        val cur = _state.value
        val track = cur.currentTrack ?: return
        lastRetriedTrackId = null
        musicCatalogApi.evictStreamCacheForTrack(track.id, track.videoId)
        playTrack(track.copy(streamUrl = null), cur.queue, cur.positionMs)
    }

    private fun resolveAndPlayInternal(
        controller: MediaController,
        track: Track,
        queue: List<Track>,
        startPositionMs: Long
    ) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            val resolution = withTimeoutOrNull(22_000L) {
                resolveAudioSingleDoor(
                    track = track,
                    quality = _state.value.audioQuality
                )
            }

            // Abort cleanly if user tapped another song while resolving
            if (_state.value.currentTrack?.id != track.id) return@launch

            if (resolution == null) {
                Log.w("NoctyAudio", "Stream resolution timed out for ${track.title}, trying 4s mirror relays")
                val relayCandidates = runCatching {
                    musicCatalogApi.resolveAudioViaFallbackRelays(track, _state.value.audioQuality)
                }.getOrElse { emptyList() }
                if (_state.value.currentTrack?.id != track.id) return@launch
                if (relayCandidates.isEmpty()) {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isResolvingStream = false,
                            isConnecting = false,
                            isPlaying = false,
                            activeStreamTier = null,
                            isCurrentTrackCachedOffline = false,
                            relayStatusMessage = null,
                            playbackError = "Jalur audio sibuk — Ketuk untuk muat ulang"
                        )
                    }
                    return@launch
                }
                activeCandidates = relayCandidates
                activeCandidateIndex = 0
                val firstRelay = relayCandidates.first()
                relayCandidates.forEach { NoctyStreamHeaderBridge.rememberForUrl(it.url, it.userAgent, it.useBrowserReferer) }
                currentActiveUrl = firstRelay.url
                val updatedTrack = track.copy(streamUrl = firstRelay.url, durationMs = firstRelay.durationMs.takeIf { d -> d > 0L } ?: track.durationMs)
                _state.update {
                    it.copy(
                        currentTrack = updatedTrack,
                        isResolvingStream = false,
                        isConnecting = false,
                        relayStatusMessage = null,
                        durationMs = updatedTrack.durationMs,
                        resolvedBitrateKbps = firstRelay.bitrateKbps,
                        streamCodecLabel = firstRelay.codec,
                        streamSampleRateHz = firstRelay.sampleRateHz,
                        playbackError = null
                    )
                }
                prepareAndPlayMediaItem(controller, updatedTrack, firstRelay.url, startPositionMs)
                return@launch
            }

            val (verifiedOfflineUri, resolved) = resolution
            val candidatePool = buildList {
                val primaryUrl = normalizePlayableUrl(resolved.url)
                if (!primaryUrl.isNullOrBlank()) {
                    add(
                        StreamCandidate(
                            url = primaryUrl,
                            userAgent = resolved.resolvedUserAgent,
                            useBrowserReferer = resolved.useBrowserReferer,
                            bitrateKbps = resolved.bitrateKbps,
                            codec = resolved.codec,
                            sampleRateHz = resolved.sampleRateHz,
                            durationMs = resolved.durationMs,
                            sourceLabel = "Primary"
                        )
                    )
                }
                resolved.fallbackCandidates.forEach { cand ->
                    val normalized = normalizePlayableUrl(cand.url)
                    if (!normalized.isNullOrBlank() && none { it.url == normalized }) {
                        add(cand.copy(url = normalized))
                    }
                }
            }.ifEmpty {
                musicCatalogApi.resolveAudioViaFallbackRelays(track, _state.value.audioQuality)
            }

            if (candidatePool.isEmpty()) {
                Log.w("NoctyAudio", "No playable stream URL found for ${track.title}")
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isResolvingStream = false,
                        isConnecting = false,
                        isPlaying = false,
                        activeStreamTier = null,
                        isCurrentTrackCachedOffline = false,
                        relayStatusMessage = null,
                        playbackError = "Jalur audio sibuk — Ketuk untuk muat ulang"
                    )
                }
                return@launch
            }

            activeCandidates = candidatePool
            activeCandidateIndex = 0
            val firstCand = candidatePool.first()
            val streamUrl = firstCand.url
            currentActiveUrl = streamUrl

            candidatePool.forEach { cand ->
                NoctyStreamHeaderBridge.rememberForUrl(
                    url = cand.url,
                    userAgent = cand.userAgent,
                    useBrowserReferer = cand.useBrowserReferer
                )
            }

            val resolvedTrackVideoId = resolved.permanentMediaId
                ?: firstCand.permanentMediaId
                ?: track.videoId
                ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")

            val updatedTrack = track.copy(
                streamUrl = if (track.isLocalAudio) track.streamUrl else streamUrl,
                previewUrl = null,
                videoId = resolvedTrackVideoId,
                durationMs = resolved.durationMs.takeIf { it > 60_000L } ?: track.durationMs
            )
            val updatedQueue = queue.map { if (it.id == updatedTrack.id) updatedTrack else it }
            val isOfflineReady = resolved.tier == AudioStreamTier.TIER1_LOCAL ||
                resolved.tier == AudioStreamTier.TIER2_OFFLINE_CACHE ||
                !verifiedOfflineUri.isNullOrBlank()

            _state.update {
                it.copy(
                    currentTrack = updatedTrack,
                    queue = updatedQueue,
                    isResolvingStream = false,
                    isConnecting = false,
                    durationMs = updatedTrack.durationMs,
                    activeStreamTier = resolved.tier,
                    resolvedBitrateKbps = firstCand.bitrateKbps.takeIf { kbps -> kbps > 0 }
                        ?: _state.value.audioQuality.targetKbps,
                    streamCodecLabel = firstCand.codec.ifBlank { "AAC" },
                    streamSampleRateHz = firstCand.sampleRateHz.takeIf { hz -> hz > 0 } ?: 44100,
                    isCurrentTrackCachedOffline = isOfflineReady,
                    playbackError = null
                )
            }

            prepareAndPlayMediaItem(controller, updatedTrack, streamUrl, startPositionMs)
        }
    }

    fun loadMvStreamsForCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        if (_state.value.mvCandidates.isNotEmpty() || _state.value.isLoadingMv) return
        mvResolveJob?.cancel()
        mvResolveJob = scope.launch {
            _state.update { it.copy(isLoadingMv = true) }
            val candidates = musicCatalogApi.resolveMvStreams(track)
            if (_state.value.currentTrack?.id == track.id) {
                _state.update {
                    it.copy(
                        mvCandidates = candidates,
                        activeMvIndex = 0,
                        isLoadingMv = false
                    )
                }
            }
        }
    }

    fun cycleMvSource() {
        val current = _state.value
        if (current.mvCandidates.isEmpty()) {
            loadMvStreamsForCurrentTrack()
            return
        }
        val nextIdx = (current.activeMvIndex + 1) % current.mvCandidates.size
        _state.update { it.copy(activeMvIndex = nextIdx) }
    }

    fun downloadTrackForOffline(track: Track) {
        if (track.isLocalAudio) return
        scope.launch {
            runCatching {
                localLibraryRepository?.updateDownloadStatus(track.id, TrackDownloadStatus.DOWNLOADING)
            }
            val dlEntity = runCatching { localLibraryRepository?.getDownload(track.id) }.getOrNull()
            val alreadyVerified = withContext(Dispatchers.IO) {
                NoctyMediaCache.verifyOfflineUri(context, track, dlEntity)
            }
            if (!alreadyVerified.isNullOrBlank() && alreadyVerified.startsWith("file://")) {
                val path = Uri.parse(alreadyVerified).path
                val size = path?.let { java.io.File(it).length() } ?: 0L
                runCatching {
                    localLibraryRepository?.updateDownloadStatus(
                        trackId = track.id,
                        status = TrackDownloadStatus.COMPLETED,
                        localFilePath = path,
                        sourceUrl = track.streamUrl,
                        fileSizeBytes = size
                    )
                }
                if (_state.value.currentTrack?.id == track.id) {
                    _state.update { it.copy(isCurrentTrackCachedOffline = true) }
                }
                return@launch
            }

            val resolved = musicCatalogApi.resolvePlayableAudioUrl(
                track = track,
                quality = _state.value.audioQuality,
                offlineUri = null
            )
            val sourceUrl = normalizePlayableUrl(resolved.url)
            if (sourceUrl.isNullOrBlank() || !sourceUrl.startsWith("https://")) {
                runCatching {
                    localLibraryRepository?.updateDownloadStatus(track.id, TrackDownloadStatus.FAILED)
                }
                return@launch
            }

            NoctyStreamHeaderBridge.rememberForUrl(
                url = sourceUrl,
                userAgent = resolved.resolvedUserAgent,
                useBrowserReferer = resolved.useBrowserReferer
            )
            NoctyMediaCache.downloadTrackToOffline(context, track, sourceUrl)
                .onSuccess { (path, size) ->
                    runCatching {
                        localLibraryRepository?.updateDownloadStatus(
                            trackId = track.id,
                            status = TrackDownloadStatus.COMPLETED,
                            localFilePath = path,
                            sourceUrl = sourceUrl,
                            fileSizeBytes = size
                        )
                    }
                    if (_state.value.currentTrack?.id == track.id) {
                        _state.update { it.copy(isCurrentTrackCachedOffline = true) }
                    }
                }
                .onFailure {
                    runCatching {
                        localLibraryRepository?.updateDownloadStatus(track.id, TrackDownloadStatus.FAILED)
                    }
                }
        }
    }

    private fun prepareAndPlayMediaItem(
        controller: MediaController,
        track: Track,
        playableUrl: String,
        startPositionMs: Long
    ) {
        val safeCover = normalizePlayableUrl(track.coverUrl)
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .apply {
                safeCover?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(playableUrl)
            .setMediaMetadata(metadata)
            .build()

        controller.volume = 1.0f
        applyPlaybackParametersToController(controller)
        controller.setMediaItem(mediaItem, startPositionMs)
        controller.prepare()
        controller.play()
        NoctyOverlayStateBridge.update(track, true, startPositionMs, track.durationMs)
        scheduleMirrorStallWatchdog(controller, track, startPositionMs)
    }

    private fun scheduleMirrorStallWatchdog(
        controller: MediaController,
        track: Track,
        positionMs: Long
    ) {
        mirrorWatchdogJob?.cancel()
        if (track.isLocalAudio) return
        mirrorWatchdogJob = scope.launch {
            delay(4_800L)
            val cur = _state.value
            if (cur.currentTrack?.id == track.id &&
                !cur.isPlaying &&
                controller.playbackState == Player.STATE_BUFFERING &&
                activeCandidateIndex + 1 < activeCandidates.size
            ) {
                activeCandidateIndex += 1
                val nextCand = activeCandidates[activeCandidateIndex]
                NoctyStreamHeaderBridge.rememberForUrl(
                    url = nextCand.url,
                    userAgent = nextCand.userAgent,
                    useBrowserReferer = nextCand.useBrowserReferer
                )
                currentActiveUrl = nextCand.url
                val updatedTrack = track.copy(
                    streamUrl = nextCand.url,
                    durationMs = nextCand.durationMs.takeIf { it > 30_000L } ?: track.durationMs
                )
                _state.update {
                    it.copy(
                        currentTrack = updatedTrack,
                        resolvedBitrateKbps = nextCand.bitrateKbps.takeIf { k -> k > 0 } ?: it.resolvedBitrateKbps,
                        streamCodecLabel = nextCand.codec.ifBlank { it.streamCodecLabel },
                        streamSampleRateHz = nextCand.sampleRateHz.takeIf { hz -> hz > 0 } ?: it.streamSampleRateHz
                    )
                }
                Log.i("NoctyAudio", "Mirror watchdog switched to #${activeCandidateIndex} (${nextCand.sourceLabel})")
                prepareAndPlayMediaItem(controller, updatedTrack, nextCand.url, positionMs)
            }
        }
    }

    private fun normalizePlayableUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://" + trimmed.substring(7)
        } else trimmed
    }

    private fun handleTrackEnded() {
        val current = _state.value
        val curTrack = current.currentTrack ?: return
        onTrackCompletedNaturallyCallback?.invoke(curTrack)
        when (current.repeatMode) {
            NoctyRepeatMode.ONE -> {
                seekTo(0L)
                mediaController?.play()
            }
            NoctyRepeatMode.ALL, NoctyRepeatMode.OFF -> {
                val queue = current.queue
                if (queue.isEmpty()) {
                    if (current.repeatMode == NoctyRepeatMode.OFF) {
                        onQueueExhaustedCallback?.invoke(curTrack)
                    }
                    return
                }
                val curIdx = queue.indexOfFirst { it.id == curTrack.id }
                val nextIdx = if (current.shuffleEnabled && queue.size > 1) {
                    queue.indices.filter { it != curIdx }.random()
                } else {
                    curIdx + 1
                }
                if (nextIdx in queue.indices) {
                    playTrack(queue[nextIdx], queue)
                } else if (current.repeatMode == NoctyRepeatMode.ALL) {
                    playTrack(queue.first(), queue)
                } else {
                    onQueueExhaustedCallback?.invoke(curTrack)
                }
            }
        }
    }

    fun setAudioQuality(quality: AudioQuality) {
        _state.update { it.copy(audioQuality = quality) }
    }

    fun setTransitionConfig(mode: TransitionMode, gapless: Boolean, crossfadeSec: Int) {
        _state.update {
            it.copy(
                transitionMode = mode,
                gaplessPlayback = gapless,
                crossfadeSeconds = crossfadeSec.coerceIn(1, 12)
            )
        }
    }

    fun switchQualityAndReload(quality: AudioQuality) {
        val prev = _state.value.audioQuality
        _state.update { it.copy(audioQuality = quality) }
        val active = _state.value.currentTrack
        if (prev != quality && active != null && !active.isLocalAudio && !_state.value.isResolvingStream) {
            retryCurrentTrack()
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        val bands = preset.bandsDb
        NoctyDspEngine.applyBandsDb(bands)
        _state.update {
            it.copy(dspState = it.dspState.copy(preset = preset, bandsDb = bands))
        }
    }

    fun updateEqBand(index: Int, db: Float) {
        val current = _state.value.dspState.bandsDb.toMutableList()
        if (index !in current.indices) return
        current[index] = db.coerceIn(-12f, 12f)
        NoctyDspEngine.applyBandsDb(current)
        _state.update {
            it.copy(dspState = it.dspState.copy(bandsDb = current))
        }
    }

    fun setPlaybackSpeed(speed: Float, pitchLock: Boolean = _state.value.dspState.pitchLock) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val nextPitch = if (pitchLock) 1.0f else clamped
        _state.update {
            it.copy(
                dspState = it.dspState.copy(
                    playbackSpeed = clamped,
                    playbackPitch = nextPitch,
                    pitchLock = pitchLock
                )
            )
        }
        mediaController?.let { applyPlaybackParametersToController(it) }
    }

    fun setPlaybackSpeedAndPitch(
        speed: Float,
        pitch: Float,
        pitchLock: Boolean = false
    ) {
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
        val clampedPitch = if (pitchLock) 1.0f else pitch.coerceIn(0.5f, 2.0f)
        _state.update {
            it.copy(
                dspState = it.dspState.copy(
                    playbackSpeed = clampedSpeed,
                    playbackPitch = clampedPitch,
                    pitchLock = pitchLock
                )
            )
        }
        mediaController?.let { applyPlaybackParametersToController(it) }
    }

    fun setPitchLock(enabled: Boolean) {
        val speed = _state.value.dspState.playbackSpeed
        setPlaybackSpeed(speed, enabled)
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        NoctyDspEngine.applyBassBoost(clamped)
        _state.update { it.copy(dspState = it.dspState.copy(bassBoostStrength = clamped)) }
    }

    fun setReverbPreset(preset: Int) {
        val clamped = preset.coerceIn(0, 6)
        NoctyDspEngine.applyReverbPreset(clamped)
        _state.update { it.copy(dspState = it.dspState.copy(reverbPreset = clamped)) }
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1500)
        NoctyDspEngine.applyLoudnessEnhancer(clamped)
        _state.update { it.copy(dspState = it.dspState.copy(loudnessGainMb = clamped)) }
    }

    private fun applyPlaybackParametersToController(controller: MediaController) {
        val dsp = _state.value.dspState
        val pitch = if (dsp.pitchLock) 1.0f else dsp.playbackPitch.coerceIn(0.5f, 2.0f)
        runCatching {
            controller.playbackParameters = PlaybackParameters(dsp.playbackSpeed.coerceIn(0.5f, 2.0f), pitch)
        }
    }

    fun addToQueue(track: Track) {
        _state.update { state ->
            if (state.queue.any { it.id == track.id }) state
            else state.copy(queue = state.queue + track)
        }
    }

    fun syncFavoriteStatus(favoriteIds: Set<String>) {
        _state.update { current ->
            val updatedQueue = current.queue.map { it.copy(isFavorite = it.id in favoriteIds) }
            val updatedTrack = current.currentTrack?.let { it.copy(isFavorite = it.id in favoriteIds) }
            current.copy(queue = updatedQueue, currentTrack = updatedTrack)
        }
    }

    fun togglePlayPause() {
        if (_state.value.playbackError != null && _state.value.currentTrack != null) {
            retryCurrentTrack()
            return
        }
        val controller = mediaController ?: run {
            _state.value.currentTrack?.let { playTrack(it, _state.value.queue) }
            return
        }
        controller.volume = 1.0f
        if (controller.isPlaying) {
            controller.pause()
        } else {
            val active = _state.value.currentTrack
            if (controller.playbackState == Player.STATE_IDLE && active != null) {
                playTrack(active, _state.value.queue, _state.value.positionMs)
                return
            }
            controller.play()
        }
    }

    fun pauseOnly() {
        cancelActiveTransition()
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        cancelActiveTransition()
        resetDeckPlanning()
        val clamped = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped, isMixing = false, mixingNextTrack = null) }
        val cur = _state.value
        onPlaybackChangedCallback?.invoke(cur.currentTrack, cur.isPlaying, clamped)
    }

    fun skipNext() {
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) {
            current.currentTrack?.let { onQueueExhaustedCallback?.invoke(it) }
            return
        }
        val curIdx = queue.indexOfFirst { it.id == current.currentTrack?.id }
        val nextTrack = resolvePlannedNextTrack(current) ?: run {
            if (current.shuffleEnabled && queue.size > 1) {
                val nextIdx = queue.indices.filter { it != curIdx }.random()
                queue[nextIdx]
            } else if (curIdx + 1 in queue.indices) {
                queue[curIdx + 1]
            } else if (current.repeatMode == NoctyRepeatMode.ALL) {
                queue.first()
            } else {
                // RepeatMode.OFF at queue tail: never loop back to track 0 / Beranda; trigger infinite extension
                current.currentTrack?.let { onQueueExhaustedCallback?.invoke(it) }
                return
            }
        }

        val controller = mediaController
        val pairKey = "${current.currentTrack?.id}->${nextTrack.id}"
        val preStreamUrl = precuedNextStreamUrl
        if (controller != null &&
            !preStreamUrl.isNullOrBlank() &&
            (standbyReadyTrackId == nextTrack.id || precuedReadyPairKey == pairKey)
        ) {
            val readyTrack = if (nextTrack.isLocalAudio) nextTrack else nextTrack.copy(streamUrl = preStreamUrl)
            resetDeckPlanning()
            _state.update {
                it.copy(
                    currentTrack = readyTrack,
                    isMixing = false,
                    mixingNextTrack = null,
                    isPlaying = true,
                    isBuffering = false,
                    isResolvingStream = false,
                    isConnecting = false,
                    relayStatusMessage = null,
                    playbackError = null,
                    positionMs = 0L,
                    durationMs = readyTrack.durationMs
                )
            }
            extractDynamicColors(readyTrack)
            val args = Bundle().apply {
                putString(NoctyPlaybackService.EXTRA_NEXT_TRACK_ID, readyTrack.id)
                putString(NoctyPlaybackService.EXTRA_NEXT_STREAM_URL, preStreamUrl)
                putString(NoctyPlaybackService.EXTRA_NEXT_TITLE, readyTrack.title)
                putString(NoctyPlaybackService.EXTRA_NEXT_ARTIST, readyTrack.artist)
                putString(NoctyPlaybackService.EXTRA_NEXT_ALBUM, readyTrack.album)
                normalizePlayableUrl(readyTrack.coverUrl)?.let {
                    putString(NoctyPlaybackService.EXTRA_NEXT_COVER_URL, it)
                }
            }
            controller.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_IMMEDIATE_SWAP_DECK_B, Bundle.EMPTY),
                args
            )
            NoctyOverlayStateBridge.update(readyTrack, true, 0L, readyTrack.durationMs)
            onPlaybackChangedCallback?.invoke(readyTrack, true, 0L)
            return
        }

        playTrack(nextTrack, queue)
    }

    fun skipPrevious() {
        val controller = mediaController
        if (controller != null && controller.currentPosition > 3_500L) {
            seekTo(0L)
            return
        }
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) return
        val curIdx = queue.indexOfFirst { it.id == current.currentTrack?.id }.coerceAtLeast(0)
        val prevIdx = if (curIdx > 0) curIdx - 1 else queue.lastIndex
        playTrack(queue[prevIdx], queue)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                NoctyRepeatMode.OFF -> NoctyRepeatMode.ALL
                NoctyRepeatMode.ALL -> NoctyRepeatMode.ONE
                NoctyRepeatMode.ONE -> NoctyRepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun setBroadcastDuckVolume(volume: Float) {
        val clamped = volume.coerceIn(0.10f, 1.0f)
        val args = Bundle().apply {
            putFloat(NoctyPlaybackService.EXTRA_DUCK_VOLUME, clamped)
        }
        mediaController?.sendCustomCommand(
            SessionCommand(NoctyPlaybackService.ACTION_SET_BROADCAST_DUCK_VOLUME, Bundle.EMPTY),
            args
        )
    }

    fun currentUpcomingTrack(): Track? = resolvePlannedNextTrack(_state.value)

    fun setSleepTimer(minutes: Int?, endOfTrack: Boolean = false) {
        sleepTimerJob?.cancel()
        val controller = mediaController
        controller?.volume = 1.0f

        if (endOfTrack) {
            _state.update { it.copy(sleepTimerRemainingSec = null, sleepTimerEndOfTrack = true) }
            if (controller != null) {
                val args = Bundle().apply {
                    putInt(NoctyPlaybackService.EXTRA_DURATION_SEC, 0)
                    putBoolean(NoctyPlaybackService.EXTRA_END_OF_TRACK, true)
                }
                controller.sendCustomCommand(
                    SessionCommand(NoctyPlaybackService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY),
                    args
                )
            }
            return
        }

        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null, sleepTimerEndOfTrack = false) }
            controller?.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY),
                Bundle.EMPTY
            )
            return
        }

        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec, sleepTimerEndOfTrack = false) }
        if (controller != null) {
            val args = Bundle().apply {
                putInt(NoctyPlaybackService.EXTRA_DURATION_SEC, totalSec)
                putBoolean(NoctyPlaybackService.EXTRA_END_OF_TRACK, false)
            }
            controller.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY),
                args
            )
            return
        }

        // Fallback local timer if MediaController is not connected yet
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                if (remaining in 1..8) {
                    mediaController?.volume = (remaining / 8f).coerceIn(0.05f, 1.0f)
                }
            }
            if (isActive && remaining <= 0) {
                mediaController?.pause()
                mediaController?.volume = 1.0f
                _state.update { it.copy(sleepTimerRemainingSec = null, sleepTimerEndOfTrack = false) }
            }
        }
    }

    private fun resetDeckPlanning() {
        precueJob?.cancel()
        precueJob = null
        plannedNextForTrackId = null
        plannedNextTrack = null
        precuedPairKey = null
        precuedReadyPairKey = null
        precuedNextStreamUrl = null
        standbyReadyTrackId = null
        transitionStartedForPairKey = null
    }

    private fun cancelActiveTransition() {
        if (_state.value.isMixing || transitionStartedForPairKey != null) {
            mediaController?.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_CANCEL_DECK_TRANSITION, Bundle.EMPTY),
                Bundle.EMPTY
            )
            _state.update { it.copy(isMixing = false, mixingNextTrack = null) }
        }
    }

    private fun resolvePlannedNextTrack(cur: PlaybackUiState): Track? {
        val curTrack = cur.currentTrack ?: return null
        if (cur.repeatMode == NoctyRepeatMode.ONE || cur.sleepTimerEndOfTrack) return null
        if (plannedNextForTrackId == curTrack.id && plannedNextTrack != null) {
            return plannedNextTrack
        }
        val queue = cur.queue
        if (queue.size <= 1 && cur.repeatMode != NoctyRepeatMode.ALL) return null
        val curIdx = queue.indexOfFirst { it.id == curTrack.id }
        val nextTrack = if (cur.shuffleEnabled && queue.size > 1) {
            queue.filter { it.id != curTrack.id }.randomOrNull()
        } else {
            val nextIdx = curIdx + 1
            when {
                nextIdx in queue.indices -> queue[nextIdx]
                cur.repeatMode == NoctyRepeatMode.ALL && queue.isNotEmpty() -> queue.first()
                else -> null
            }
        }
        plannedNextForTrackId = curTrack.id
        plannedNextTrack = nextTrack
        return nextTrack
    }

    private fun precueNextTrackOnDeckB(curTrackId: String, nextTrack: Track) {
        val pairKey = "$curTrackId->${nextTrack.id}"
        precuedPairKey = pairKey
        precueJob?.cancel()
        precueJob = scope.launch {
            val (_, resolved) = withTimeoutOrNull(12_000L) {
                resolveAudioSingleDoor(
                    track = nextTrack,
                    quality = _state.value.audioQuality
                )
            } ?: (null to ResolvedStream(url = null, durationMs = nextTrack.durationMs))
            val streamUrl = normalizePlayableUrl(resolved.url)
                ?: normalizePlayableUrl(nextTrack.streamUrl)
                ?: return@launch
            NoctyStreamHeaderBridge.rememberForUrl(streamUrl, resolved.resolvedUserAgent, resolved.useBrowserReferer)
            val controller = mediaController ?: return@launch
            if (_state.value.currentTrack?.id != curTrackId) return@launch
            val args = Bundle().apply {
                putString(NoctyPlaybackService.EXTRA_NEXT_TRACK_ID, nextTrack.id)
                putString(NoctyPlaybackService.EXTRA_NEXT_STREAM_URL, streamUrl)
                putString(NoctyPlaybackService.EXTRA_NEXT_TITLE, nextTrack.title)
                putString(NoctyPlaybackService.EXTRA_NEXT_ARTIST, nextTrack.artist)
                putString(NoctyPlaybackService.EXTRA_NEXT_ALBUM, nextTrack.album)
                normalizePlayableUrl(nextTrack.coverUrl)?.let {
                    putString(NoctyPlaybackService.EXTRA_NEXT_COVER_URL, it)
                }
            }
            controller.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_PRECUE_DECK_B, Bundle.EMPTY),
                args
            )
            precuedNextStreamUrl = streamUrl
            precuedReadyPairKey = pairKey
        }
    }

    private fun maybeAdvanceDualDeck(cur: PlaybackUiState, pos: Long, dur: Long) {
        val curTrack = cur.currentTrack ?: return
        if (cur.isMixing || dur <= 22_000L || pos <= 1_000L) return
        val mode = when {
            cur.transitionMode == TransitionMode.OFF && cur.gaplessPlayback -> TransitionMode.GAPLESS
            else -> cur.transitionMode
        }
        val transitionLeadMs = when (mode) {
            TransitionMode.OFF -> 0L
            TransitionMode.GAPLESS -> 450L
            TransitionMode.CROSSFADE -> cur.crossfadeSeconds.coerceIn(1, 12) * 1_000L
            TransitionMode.AUTOMIX -> (cur.crossfadeSeconds.takeIf { it > 3 } ?: 8).coerceIn(1, 12) * 1_000L
            TransitionMode.CLUB_ECHO -> 6_000L
        }

        val nextTrack = resolvePlannedNextTrack(cur) ?: return
        val pairKey = "${curTrack.id}->${nextTrack.id}"

        // Smart 15-Second Pre-Fetch: only prepare 1 next track on Deck B when <= 15s remain on Deck A
        val remainingMs = (dur - pos).coerceAtLeast(0L)
        if (remainingMs <= 15_000L && precuedPairKey != pairKey && precueJob?.isActive != true) {
            precueNextTrackOnDeckB(curTrack.id, nextTrack)
            return
        }

        if (transitionLeadMs <= 0L) return
        if (precuedReadyPairKey == pairKey &&
            remainingMs in 350L..transitionLeadMs &&
            transitionStartedForPairKey != pairKey
        ) {
            transitionStartedForPairKey = pairKey
            val streamUrl = precuedNextStreamUrl ?: return
            val controller = mediaController ?: return
            _state.update { it.copy(isMixing = true, mixingNextTrack = nextTrack) }
            val args = Bundle().apply {
                putString(NoctyPlaybackService.EXTRA_NEXT_TRACK_ID, nextTrack.id)
                putString(NoctyPlaybackService.EXTRA_NEXT_STREAM_URL, streamUrl)
                putString(NoctyPlaybackService.EXTRA_NEXT_TITLE, nextTrack.title)
                putString(NoctyPlaybackService.EXTRA_NEXT_ARTIST, nextTrack.artist)
                putString(NoctyPlaybackService.EXTRA_NEXT_ALBUM, nextTrack.album)
                normalizePlayableUrl(nextTrack.coverUrl)?.let {
                    putString(NoctyPlaybackService.EXTRA_NEXT_COVER_URL, it)
                }
                putString(NoctyPlaybackService.EXTRA_TRANSITION_MODE, mode.code)
                putLong(NoctyPlaybackService.EXTRA_TRANSITION_DURATION_MS, transitionLeadMs)
            }
            controller.sendCustomCommand(
                SessionCommand(NoctyPlaybackService.ACTION_START_DECK_TRANSITION, Bundle.EMPTY),
                args
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _state.value.currentTrack?.durationMs
                        ?: 0L
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    val cur = _state.value
                    NoctyOverlayStateBridge.update(cur.currentTrack, controller.isPlaying, pos, dur)
                    if (controller.isPlaying) {
                        maybeAdvanceDualDeck(cur, pos, dur)
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun extractDynamicColors(track: Track) {
        val cacheKey = track.coverUrl ?: track.id
        paletteCache.get(cacheKey)?.let { cached ->
            _state.update {
                it.copy(
                    dominantColor = cached.first,
                    secondaryGlowColor = cached.second,
                    tertiaryGlowColor = cached.third
                )
            }
            return
        }

        colorJob?.cancel()
        colorJob = scope.launch {
            val colors = withContext(Dispatchers.IO) {
                val cover = normalizePlayableUrl(track.coverUrl)
                val bitmap: Bitmap? = if (!cover.isNullOrBlank()) {
                    val req = ImageRequest.Builder(context)
                        .data(cover)
                        .allowHardware(false)
                        .size(128)
                        .build()
                    runCatching { imageLoader.execute(req).image?.toBitmap() }.getOrNull()
                } else null

                if (bitmap != null) {
                    val palette = Palette.from(bitmap)
                        .maximumColorCount(24)
                        .generate()
                    val dominant = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    val secondary = palette.darkVibrantSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                    val tertiary = palette.lightVibrantSwatch?.rgb
                        ?: palette.lightMutedSwatch?.rgb
                        ?: palette.darkMutedSwatch?.rgb
                    Triple(
                        dominant?.let { Color(it) } ?: track.accentColor,
                        secondary?.let { Color(it) } ?: track.secondaryColor,
                        tertiary?.let { Color(it) } ?: Color(0xFF8E8E93)
                    )
                } else {
                    Triple(track.accentColor, track.secondaryColor, Color(0xFF8E8E93))
                }
            }
            paletteCache.put(cacheKey, colors)
            _state.update {
                it.copy(
                    dominantColor = colors.first,
                    secondaryGlowColor = colors.second,
                    tertiaryGlowColor = colors.third
                )
            }
        }
    }

    fun release() {
        stopProgressLoop()
        colorJob?.cancel()
        resolveJob?.cancel()
        mvResolveJob?.cancel()
        relayRecoveryJob?.cancel()
        mirrorWatchdogJob?.cancel()
        sleepTimerJob?.cancel()
        precueJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        scope.cancel()
    }
}
