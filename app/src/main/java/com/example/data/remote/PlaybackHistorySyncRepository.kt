package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.local.PlayEventEntity
import com.example.data.model.SupabasePlaybackHistoryDto
import com.example.data.model.Track
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Synchronizes local Room playback history with Supabase Postgrest (`playback_history`),
 * guaranteeing offline buffering when disconnected and automatic background syncing
 * as soon as network connectivity is restored.
 */
class PlaybackHistorySyncRepository(
    context: Context,
    private val localLibraryRepository: NoctyLocalLibraryRepository,
    supabaseOverride: SupabaseClient? = null
) {
    private val supabase: SupabaseClient by lazy { supabaseOverride ?: SupabaseClientProvider.authClient }
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val connectivityManager: ConnectivityManager? by lazy {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }

    private val _isNetworkAvailable = MutableStateFlow(true)
    val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncedAtMs = MutableStateFlow<Long?>(null)
    val lastSyncedAtMs: StateFlow<Long?> = _lastSyncedAtMs.asStateFlow()

    val recentHistoryFlow: Flow<List<PlayEventEntity>> = localLibraryRepository.recentPlayEventsFlow
    val pendingSyncCountFlow: Flow<Int> = localLibraryRepository.pendingHistorySyncCountFlow

    private var registeredCallback: ConnectivityManager.NetworkCallback? = null

    init {
        scope.launch {
            val online = checkCurrentConnectivity()
            _isNetworkAvailable.value = online
            registerConnectivityObserver()
            if (online) {
                triggerBackgroundSync()
            }
        }
    }

    private fun registerConnectivityObserver() {
        val cm = connectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isNetworkAvailable.value = true
                triggerBackgroundSync()
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                _isNetworkAvailable.value = hasInternet
                if (hasInternet) {
                    triggerBackgroundSync()
                }
            }

            override fun onLost(network: Network) {
                _isNetworkAvailable.value = checkCurrentConnectivity()
            }
        }
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            registeredCallback = callback
        }.onFailure { err ->
            Log.w(TAG, "Unable to register NetworkCallback: ${err.message}")
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    /**
     * Always buffers playback locally into Room first (`isSynced = false`),
     * then schedules background synchronization to Supabase Postgrest if online.
     */
    suspend fun recordPlayback(
        track: Track,
        durationListenedMs: Long = track.durationMs
    ): Long = withContext(Dispatchers.IO) {
        val rowId = localLibraryRepository.recordPlayEvent(track, durationListenedMs)
        if (_isNetworkAvailable.value || checkCurrentConnectivity()) {
            triggerBackgroundSync()
        }
        rowId
    }

    fun triggerBackgroundSync() {
        scope.launch {
            syncPendingHistory()
        }
    }

    /**
     * Flushes all buffered offline playback events in chronological batches to
     * Supabase Postgrest (`playback_history`). Safe for concurrent invocations.
     */
    suspend fun syncPendingHistory(): Result<Int> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val online = _isNetworkAvailable.value || checkCurrentConnectivity()
                _isNetworkAvailable.value = online
                if (!online) return@runCatching 0

                val userId = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()
                    ?: return@runCatching 0

                _isSyncing.value = true
                var totalSynced = 0

                try {
                    while (true) {
                        val batch = localLibraryRepository.getPendingPlayEvents(limit = SYNC_BATCH_SIZE)
                        if (batch.isEmpty()) break

                        val payload = batch.map { event ->
                            SupabasePlaybackHistoryDto(
                                id = event.remoteId,
                                userId = userId,
                                trackId = event.trackId,
                                title = event.title,
                                artist = event.artist,
                                album = event.album,
                                coverUrl = event.coverUrl,
                                durationListenedMs = event.durationListenedMs,
                                playedAtMs = event.playedAtMs
                            )
                        }

                        val uploadResult = runCatching {
                            supabase.from(TABLE_PLAYBACK_HISTORY).upsert(payload)
                        }

                        if (uploadResult.isSuccess) {
                            localLibraryRepository.markPlayEventsSynced(batch.map { it.eventId })
                            totalSynced += batch.size
                            _lastSyncedAtMs.value = System.currentTimeMillis()
                        } else {
                            localLibraryRepository.incrementPlayEventSyncAttempts(batch.map { it.eventId })
                            throw uploadResult.exceptionOrNull()
                                ?: IllegalStateException("Supabase history sync failed")
                        }
                    }
                    totalSynced
                } finally {
                    _isSyncing.value = false
                }
            }.onFailure { err ->
                Log.w(TAG, "Deferred offline playback history sync (${err.message})")
            }
        }
    }

    /**
     * Pulls recent remote playback history from Supabase Postgrest and merges
     * any missing entries into the local Room cache.
     */
    suspend fun pullRemoteHistory(limit: Int = 50): Result<Int> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                if (!checkCurrentConnectivity()) return@runCatching 0
                val userId = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()
                    ?: return@runCatching 0

                val rows = supabase.from(TABLE_PLAYBACK_HISTORY)
                    .select {
                        filter { eq("user_id", userId) }
                        order(column = "played_at_ms", order = Order.DESCENDING)
                        limit(count = limit.toLong())
                    }
                    .decodeList<SupabasePlaybackHistoryDto>()

                if (rows.isEmpty()) return@runCatching 0

                val entities = rows.map { dto ->
                    PlayEventEntity(
                        trackId = dto.trackId,
                        title = dto.title,
                        artist = dto.artist,
                        album = dto.album,
                        coverUrl = dto.coverUrl,
                        durationListenedMs = dto.durationListenedMs,
                        playedAtMs = dto.playedAtMs,
                        remoteId = dto.id,
                        isSynced = true,
                        syncAttempts = 0
                    )
                }
                localLibraryRepository.mergeRemotePlayEvents(entities)
                _lastSyncedAtMs.value = System.currentTimeMillis()
                entities.size
            }.onFailure { err ->
                Log.w(TAG, "Failed to pull remote playback history (${err.message})")
            }
        }
    }

    fun release() {
        registeredCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        registeredCallback = null
        scope.cancel()
    }

    companion object {
        private const val TAG = "NoctyHistorySync"
        private const val TABLE_PLAYBACK_HISTORY = "playback_history"
        private const val SYNC_BATCH_SIZE = 50
    }
}
