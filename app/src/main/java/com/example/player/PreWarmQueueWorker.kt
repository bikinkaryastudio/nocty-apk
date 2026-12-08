package com.example.player

import android.util.Log
import com.example.data.local.VerifiedTrackIndexStore
import com.example.data.model.AudioQuality
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Predictive background pre-warmer running on Dispatchers.IO with a strict cap of
 * 2 concurrent resolutions so mobile data stays efficient and UI stays 60–120 FPS.
 */
class PreWarmQueueWorker(
    private val strictAudioResolver: UnifiedStrictAudioResolver,
    private val verifiedTrackIndexStore: VerifiedTrackIndexStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencyGate = Semaphore(MAX_PARALLEL_REQUESTS)
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()

    private var visibleWarmJob: Job? = null
    private var queueWarmJob: Job? = null

    private val _warmedSessionCount = MutableStateFlow(0)
    val warmedSessionCount: StateFlow<Int> = _warmedSessionCount.asStateFlow()

    /**
     * Pre-warms the top [limit] tracks currently visible in Home (Putar Cepat / Top Hits),
     * Search Results, Channels, or Library collections.
     */
    fun preWarmVisibleTopTracks(
        tracks: List<Track>,
        limit: Int = 3,
        qualityProvider: () -> AudioQuality
    ) {
        val candidates = tracks
            .filter { !it.isLocalAudio && it.localUri.isNullOrBlank() }
            .distinctBy { verifiedTrackIndexStore.buildStrictKey(it) }
            .take(limit)
        if (candidates.isEmpty()) return

        visibleWarmJob?.cancel()
        visibleWarmJob = scope.launch {
            // Brief yield so initial frame composition stays silky smooth
            delay(180L)
            warmBatch(candidates, qualityProvider)
        }
    }

    /**
     * Pre-warms all remaining upcoming tracks in the active Play Queue.
     */
    fun preWarmPlayQueue(
        currentTrack: Track?,
        queue: List<Track>,
        qualityProvider: () -> AudioQuality
    ) {
        if (queue.isEmpty()) return
        val curIdx = currentTrack?.let { cur -> queue.indexOfFirst { it.id == cur.id } } ?: -1
        val upcoming = if (curIdx >= 0 && curIdx + 1 < queue.size) {
            queue.subList(curIdx + 1, queue.size)
        } else {
            queue.filter { it.id != currentTrack?.id }
        }
        val targets = upcoming
            .filter { !it.isLocalAudio && it.localUri.isNullOrBlank() }
            .distinctBy { verifiedTrackIndexStore.buildStrictKey(it) }
        if (targets.isEmpty()) return

        queueWarmJob?.cancel()
        queueWarmJob = scope.launch {
            delay(450L)
            warmBatch(targets, qualityProvider)
        }
    }

    private suspend fun warmBatch(
        tracks: List<Track>,
        qualityProvider: () -> AudioQuality
    ) = coroutineScope {
        tracks.map { track ->
            async {
                val key = verifiedTrackIndexStore.buildStrictKey(track)
                if (!inFlightKeys.add(key)) return@async
                try {
                    val alreadyFresh = runCatching {
                        verifiedTrackIndexStore.hasFreshIndexedHit(track)
                    }.getOrDefault(false)
                    if (alreadyFresh) return@async

                    concurrencyGate.withPermit {
                        val (_, resolved) = withTimeoutOrNull(10_000L) {
                            strictAudioResolver.resolve(
                                track = track,
                                quality = qualityProvider(),
                                bypassCachedUrl = false
                            )
                        } ?: return@withPermit
                        if (!resolved.url.isNullOrBlank()) {
                            _warmedSessionCount.value += 1
                            Log.d(TAG, "Pre-warmed track '${track.title}' by '${track.artist}' (${resolved.permanentMediaId})")
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Pre-warm skipped for '${track.title}': ${t.message}")
                } finally {
                    inFlightKeys.remove(key)
                }
            }
        }.awaitAll()
    }

    fun release() {
        visibleWarmJob?.cancel()
        queueWarmJob?.cancel()
        scope.cancel()
    }

    companion object {
        private const val TAG = "PreWarmQueueWorker"
        private const val MAX_PARALLEL_REQUESTS = 2
    }
}
