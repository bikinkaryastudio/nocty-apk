package com.example.player

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.model.AudioDspState
import com.example.data.model.AudioQuality
import com.example.data.model.AudioStreamTier
import com.example.data.model.EqPreset
import com.example.data.model.MvStreamCandidate
import com.example.data.model.NoctyRepeatMode
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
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
    val playbackError: String? = null
)

class NoctyPlayerManager(
    private val context: Context,
    private val musicCatalogApi: MusicCatalogApi = MusicCatalogApi(),
    private val localLibraryRepository: NoctyLocalLibraryRepository? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val imageLoader = ImageLoader.Builder(context).build()
    private val paletteCache = LruCache<String, Triple<Color, Color, Color>>(48)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var colorJob: Job? = null
    private var resolveJob: Job? = null
    private var mvResolveJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pendingResolveAndPlay: Pair<Track, List<Track>>? = null
    private var startPositionAfterPrepareMs: Long = 0L
    private var lastRetriedTrackId: String? = null
    private var activeCandidates: List<StreamCandidate> = emptyList()
    private var activeCandidateIndex: Int = 0
    private var currentActiveUrl: String? = null

    private var onPlaybackChangedCallback: ((Track?, Boolean, Long) -> Unit)? = null

    init {
        ensureConnected()
        scope.launch {
            NoctyDspEngine.isHardwareAttached.collect { attached ->
                _state.update { it.copy(dspState = it.dspState.copy(isHardwareEqAttached = attached)) }
            }
        }
    }

    fun setPlaybackChangedCallback(callback: (Track?, Boolean, Long) -> Unit) {
        onPlaybackChangedCallback = callback
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    isConnecting = if (isPlaying) false else it.isConnecting,
                    isBuffering = if (isPlaying) false else it.isBuffering,
                    playbackError = if (isPlaying) null else it.playbackError
                )
            }
            if (isPlaying) {
                lastRetriedTrackId = null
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
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    isConnecting = if (playbackState == Player.STATE_READY) false else it.isConnecting,
                    playbackError = if (playbackState == Player.STATE_READY) null else it.playbackError,
                    durationMs = duration
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("NoctyAudio", "ExoPlayer onPlayerError code=${error.errorCodeName}: ${error.message}", error)
            NoctyMediaCache.evictCachedUrl(context, currentActiveUrl)
            val cur = _state.value
            val track = cur.currentTrack
            val controller = mediaController

            // Auto-rotate seamlessly through collected fallback candidates (InnerTube -> Piped -> Invidious -> JioSaavn)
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
                    durationMs = nextCand.durationMs.takeIf { it > 30_000L } ?: track.durationMs
                )
                currentActiveUrl = nextCand.url
                _state.update {
                    it.copy(
                        currentTrack = updatedTrack,
                        isBuffering = true,
                        isConnecting = true,
                        resolvedBitrateKbps = nextCand.bitrateKbps.takeIf { k -> k > 0 } ?: it.resolvedBitrateKbps,
                        streamCodecLabel = nextCand.codec.ifBlank { it.streamCodecLabel },
                        streamSampleRateHz = nextCand.sampleRateHz.takeIf { hz -> hz > 0 } ?: it.streamSampleRateHz,
                        playbackError = null
                    )
                }
                Log.w("NoctyAudio", "Auto-fallback to candidate #$activeCandidateIndex (${nextCand.sourceLabel}) for ${track.title}")
                prepareAndPlayMediaItem(controller, updatedTrack, nextCand.url, cur.positionMs)
                return
            }

            if (track != null && controller != null && lastRetriedTrackId != track.id) {
                lastRetriedTrackId = track.id
                musicCatalogApi.evictStreamCacheForTrack(track.id)
                resolveAndPlayInternal(controller, track.copy(streamUrl = null), cur.queue, cur.positionMs)
                return
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isResolvingStream = false,
                    isConnecting = false,
                    isPlaying = false,
                    playbackError = "Gagal memuat audio (403/Unplayable) - Ketuk untuk coba lagi"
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
        val token = SessionToken(context, ComponentName(context, NoctyPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val controller = runCatching { future.get() }.getOrNull() ?: return@addListener
            mediaController = controller
            controller.addListener(playerListener)
            applyPlaybackParametersToController(controller)
            pendingResolveAndPlay?.let { (track, queue) ->
                pendingResolveAndPlay = null
                resolveAndPlayInternal(controller, track, queue, startPositionAfterPrepareMs)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playTrack(track: Track, queue: List<Track>, startPositionMs: Long = 0L) {
        val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        startPositionAfterPrepareMs = startPositionMs.coerceAtLeast(0L)
        lastRetriedTrackId = null
        activeCandidates = emptyList()
        activeCandidateIndex = 0
        currentActiveUrl = null
        mvResolveJob?.cancel()
        _state.update {
            it.copy(
                currentTrack = track,
                queue = effectiveQueue,
                isBuffering = true,
                isResolvingStream = true,
                isConnecting = true,
                positionMs = startPositionAfterPrepareMs,
                durationMs = track.durationMs,
                mvCandidates = emptyList(),
                activeMvIndex = 0,
                isLoadingMv = false,
                playbackError = null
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
        musicCatalogApi.evictStreamCacheForTrack(track.id)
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
            val resolution = withTimeoutOrNull(20_000L) {
                val dlEntity = runCatching { localLibraryRepository?.getDownload(track.id) }.getOrNull()
                val verifiedOfflineUri = withContext(Dispatchers.IO) {
                    NoctyMediaCache.verifyOfflineUri(context, track, dlEntity)
                }
                val resolved = runCatching {
                    musicCatalogApi.resolvePlayableAudioUrl(
                        track = track,
                        quality = _state.value.audioQuality,
                        offlineUri = verifiedOfflineUri
                    )
                }.getOrElse {
                    ResolvedStream(
                        url = null,
                        isFullStream = false,
                        durationMs = track.durationMs
                    )
                }
                verifiedOfflineUri to resolved
            }

            if (resolution == null) {
                Log.w("NoctyAudio", "Stream resolution timed out after 12s for ${track.title}")
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isResolvingStream = false,
                        isConnecting = false,
                        isPlaying = false,
                        activeStreamTier = null,
                        isCurrentTrackCachedOffline = false,
                        playbackError = "Gagal memuat audio (403/Unplayable) - Ketuk untuk coba lagi"
                    )
                }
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
                        playbackError = "Gagal memuat audio (403/Unplayable) - Ketuk untuk coba lagi"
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

            val updatedTrack = track.copy(
                streamUrl = if (track.isLocalAudio) track.streamUrl else streamUrl,
                previewUrl = null,
                durationMs = resolved.durationMs.takeIf { it > 0L } ?: track.durationMs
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
        when (current.repeatMode) {
            NoctyRepeatMode.ONE -> {
                seekTo(0L)
                mediaController?.play()
            }
            NoctyRepeatMode.ALL, NoctyRepeatMode.OFF -> {
                val queue = current.queue
                if (queue.isEmpty()) return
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
                }
            }
        }
    }

    fun setAudioQuality(quality: AudioQuality) {
        _state.update { it.copy(audioQuality = quality) }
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
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
        val cur = _state.value
        onPlaybackChangedCallback?.invoke(cur.currentTrack, cur.isPlaying, clamped)
    }

    fun skipNext() {
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) return
        val curIdx = queue.indexOfFirst { it.id == current.currentTrack?.id }
        val nextIdx = if (current.shuffleEnabled && queue.size > 1) {
            queue.indices.filter { it != curIdx }.random()
        } else {
            (curIdx + 1) % queue.size
        }
        playTrack(queue[nextIdx], queue)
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

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        mediaController?.volume = 1.0f
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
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
                _state.update { it.copy(sleepTimerRemainingSec = null) }
            }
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
                    NoctyOverlayStateBridge.update(_state.value.currentTrack, controller.isPlaying, pos, dur)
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
                    val palette = Palette.from(bitmap).generate()
                    val dominant = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    val secondary = palette.mutedSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                    val tertiary = palette.lightMutedSwatch?.rgb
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
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        scope.cancel()
    }
}
