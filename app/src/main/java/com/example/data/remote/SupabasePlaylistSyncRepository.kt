package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.local.NoctyLocalLibraryRepository
import com.example.data.local.PreferencesRepository
import com.example.data.model.SupabasePlaylistDto
import com.example.data.model.SupabasePlaylistTrackDto
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

data class PlaylistSyncOutcome(
    val pulledCount: Int = 0,
    val pushedCount: Int = 0,
    val deletedCount: Int = 0,
    val migratedCount: Int = 0,
    val skippedOfflineOrGuest: Boolean = false
)

/**
 * Hybrid Playlist Sync Engine (Offline-First Local Cache + Supabase Primary):
 * - Reads always resolve instantaneously from local DataStore / Room cache.
 * - Authenticated writes optimistically update local cache first, then push to
 *   `public.playlists` and `public.playlist_tracks` using [SupabaseClientProvider.authClient].
 * - Never persists or transmits raw audio stream URLs (`streamUrl`, `previewUrl`, `localUri`).
 */
class SupabasePlaylistSyncRepository(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val localLibraryRepository: NoctyLocalLibraryRepository? = null,
    supabaseOverride: SupabaseClient? = null
) {
    private val supabase: SupabaseClient by lazy { supabaseOverride ?: SupabaseClientProvider.authClient }
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val connectivityManager: ConnectivityManager? by lazy {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var registeredCallback: ConnectivityManager.NetworkCallback? = null

    init {
        scope.launch {
            _isOnline.value = checkCurrentConnectivity()
            registerConnectivityObserver()
        }
    }

    private fun registerConnectivityObserver() {
        val cm = connectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                triggerPendingSyncIfNeeded()
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                _isOnline.value = hasInternet
                if (hasInternet) {
                    triggerPendingSyncIfNeeded()
                }
            }

            override fun onLost(network: Network) {
                _isOnline.value = checkCurrentConnectivity()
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

    fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun currentAuthenticatedUserId(): String? =
        runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun triggerPendingSyncIfNeeded() {
        scope.launch {
            val userId = currentAuthenticatedUserId() ?: return@launch
            val isGuest = runCatching { preferencesRepository.isGuestActiveFlow.first() }.getOrDefault(false)
            if (isGuest) return@launch
            val hasPendingWrites = preferencesRepository.getPlaylistsSnapshot().any { it.pendingSync }
            val hasPendingDeletes = preferencesRepository.getPendingPlaylistDeletes().isNotEmpty()
            if (hasPendingWrites || hasPendingDeletes) {
                syncAllWithCloud(triggerMigrationIfEmpty = false)
            }
        }
    }

    fun toSupabasePlaylistId(rawId: String): String {
        val trimmed = rawId.trim()
        val isUuid = runCatching { UUID.fromString(trimmed) }.isSuccess
        if (isUuid) return trimmed
        return UUID.nameUUIDFromBytes("nocty_playlist:$trimmed".toByteArray()).toString()
    }

    private fun deterministicTrackRowId(cloudPlaylistId: String, trackId: String): String =
        UUID.nameUUIDFromBytes("nocty_pt:$cloudPlaylistId:$trackId".toByteArray()).toString()

    private fun formatIsoTimestamp(epochMs: Long): JsonElement =
        JsonPrimitive(Instant.ofEpochMilli(epochMs.coerceAtLeast(0L)).toString())

    private fun parseTimestampMs(element: JsonElement?): Long? {
        val raw = runCatching { element?.jsonPrimitive?.contentOrNull }.getOrNull()?.trim()
        if (raw.isNullOrBlank()) return null
        raw.toLongOrNull()?.let { return it }
        runCatching { return Instant.parse(raw).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
        return null
    }

    private fun inferTrackSource(track: Track): String = when {
        track.isLocalAudio -> "local"
        !track.videoId.isNullOrBlank() || track.id.startsWith("yt_") -> "youtube_music"
        else -> "nocty"
    }

    private fun toPlaylistDto(userId: String, playlist: UserPlaylist): SupabasePlaylistDto {
        val cloudId = toSupabasePlaylistId(playlist.id)
        val createdMs = playlist.createdAtMs.coerceAtLeast(1L)
        val updatedMs = playlist.updatedAtMs.coerceAtLeast(createdMs)
        return SupabasePlaylistDto(
            id = cloudId,
            userId = userId,
            name = playlist.name.trim().ifBlank { "Midnight Mix" },
            description = playlist.description,
            coverUrl = playlist.coverUrl ?: playlist.tracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
            isPublic = playlist.isPublic,
            createdAt = formatIsoTimestamp(createdMs),
            updatedAt = formatIsoTimestamp(updatedMs)
        )
    }

    private fun toTrackDto(
        cloudPlaylistId: String,
        track: Track,
        position: Int,
        addedAtMs: Long
    ): SupabasePlaylistTrackDto {
        // Deliberately excludes streamUrl / previewUrl / localUri — never store raw audio URLs in Supabase.
        return SupabasePlaylistTrackDto(
            id = deterministicTrackRowId(cloudPlaylistId, track.id),
            playlistId = cloudPlaylistId,
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.coverUrl,
            durationMs = track.durationMs.coerceAtLeast(0L),
            source = inferTrackSource(track),
            position = position,
            addedAt = formatIsoTimestamp(addedAtMs)
        )
    }

    private suspend fun upsertPlaylistAndTracksRemote(userId: String, playlist: UserPlaylist): String {
        val playlistDto = toPlaylistDto(userId, playlist)
        val cloudId = playlistDto.id
        supabase.from(TABLE_PLAYLISTS).upsert(playlistDto)

        val existingRemoteTrackIds = runCatching {
            supabase.from(TABLE_PLAYLIST_TRACKS)
                .select {
                    filter { eq("playlist_id", cloudId) }
                }
                .decodeList<SupabasePlaylistTrackDto>()
                .map { it.trackId }
                .toSet()
        }.getOrDefault(emptySet())

        val currentTrackIds = playlist.tracks.map { it.id }.toSet()
        val removedTrackIds = existingRemoteTrackIds - currentTrackIds
        for (staleTrackId in removedTrackIds) {
            supabase.from(TABLE_PLAYLIST_TRACKS).delete {
                filter {
                    eq("playlist_id", cloudId)
                    eq("track_id", staleTrackId)
                }
            }
        }

        val now = System.currentTimeMillis()
        val trackDtos = playlist.tracks.distinctBy { it.id }.mapIndexed { index, track ->
            toTrackDto(
                cloudPlaylistId = cloudId,
                track = track,
                position = index,
                addedAtMs = playlist.updatedAtMs.takeIf { it > 0L } ?: now
            )
        }
        for (chunk in trackDtos.chunked(100)) {
            if (chunk.isNotEmpty()) {
                supabase.from(TABLE_PLAYLIST_TRACKS).upsert(chunk)
            }
        }
        return cloudId
    }

    private suspend fun deletePlaylistRemote(userId: String, rawPlaylistId: String) {
        val cloudId = toSupabasePlaylistId(rawPlaylistId)
        supabase.from(TABLE_PLAYLIST_TRACKS).delete {
            filter { eq("playlist_id", cloudId) }
        }
        supabase.from(TABLE_PLAYLISTS).delete {
            filter {
                eq("id", cloudId)
                eq("user_id", userId)
            }
        }
    }

    suspend fun syncAllWithCloud(triggerMigrationIfEmpty: Boolean = true): Result<PlaylistSyncOutcome> =
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatching {
                    val isGuest = preferencesRepository.isGuestActiveFlow.first()
                    val userId = currentAuthenticatedUserId()
                    val online = checkCurrentConnectivity()
                    _isOnline.value = online

                    if (isGuest || userId == null || !online) {
                        return@runCatching PlaylistSyncOutcome(skippedOfflineOrGuest = true)
                    }

                    _isSyncing.value = true
                    try {
                        var deletedCount = 0
                        var pushedCount = 0
                        var migratedCount = 0

                        // 1. Flush pending deletes first
                        val pendingDeletes = preferencesRepository.getPendingPlaylistDeletes()
                        val remainingDeleteCloudIds = mutableSetOf<String>()
                        for (delId in pendingDeletes) {
                            val delRes = runCatching { deletePlaylistRemote(userId, delId) }
                            if (delRes.isSuccess) {
                                preferencesRepository.removePendingPlaylistDelete(delId)
                                deletedCount++
                            } else {
                                remainingDeleteCloudIds += toSupabasePlaylistId(delId)
                            }
                        }

                        // 2. Flush pending local mutations
                        val localSnapshot = preferencesRepository.getPlaylistsSnapshot()
                        for (pl in localSnapshot.filter { it.pendingSync }) {
                            val cloudId = toSupabasePlaylistId(pl.id)
                            if (cloudId in remainingDeleteCloudIds) continue
                            val pushRes = runCatching {
                                val resolvedId = upsertPlaylistAndTracksRemote(userId, pl)
                                val synced = preferencesRepository.markPlaylistSynced(pl.id, resolvedId, userId)
                                if (synced != null) {
                                    if (pl.id != resolvedId) {
                                        localLibraryRepository?.deletePlaylist(pl.id)
                                    }
                                    localLibraryRepository?.savePlaylist(synced)
                                }
                            }
                            if (pushRes.isSuccess) {
                                pushedCount++
                            }
                        }

                        // 3. Pull remote playlists from Supabase
                        val remotePlaylists = supabase.from(TABLE_PLAYLISTS)
                            .select {
                                filter { eq("user_id", userId) }
                                order(column = "updated_at", order = Order.DESCENDING)
                            }
                            .decodeList<SupabasePlaylistDto>()

                        val localAfterFlush = preferencesRepository.getPlaylistsSnapshot()

                        // 4. First-login one-time migration when Supabase playlists are empty
                        if (remotePlaylists.isEmpty()) {
                            val alreadyMigrated = preferencesRepository.hasMigratedPlaylistsForUser(userId)
                            if (triggerMigrationIfEmpty && !alreadyMigrated) {
                                val eligibleLocal = localAfterFlush.filter { pl ->
                                    (pl.ownerUserId == null || pl.ownerUserId == userId) &&
                                        toSupabasePlaylistId(pl.id) !in remainingDeleteCloudIds
                                }
                                if (eligibleLocal.isEmpty()) {
                                    preferencesRepository.markPlaylistsMigratedForUser(userId)
                                    return@runCatching PlaylistSyncOutcome(
                                        pushedCount = pushedCount,
                                        deletedCount = deletedCount
                                    )
                                }
                                var allSucceeded = true
                                for (pl in eligibleLocal) {
                                    val res = runCatching {
                                        val cloudId = upsertPlaylistAndTracksRemote(userId, pl)
                                        val synced = preferencesRepository.markPlaylistSynced(pl.id, cloudId, userId)
                                        if (synced != null) {
                                            if (pl.id != cloudId) {
                                                localLibraryRepository?.deletePlaylist(pl.id)
                                            }
                                            localLibraryRepository?.savePlaylist(synced)
                                        }
                                    }
                                    if (res.isSuccess) {
                                        migratedCount++
                                    } else {
                                        allSucceeded = false
                                    }
                                }
                                if (allSucceeded) {
                                    preferencesRepository.markPlaylistsMigratedForUser(userId)
                                }
                                return@runCatching PlaylistSyncOutcome(
                                    pushedCount = pushedCount,
                                    deletedCount = deletedCount,
                                    migratedCount = migratedCount
                                )
                            } else {
                                val stillPending = localAfterFlush.filter { it.pendingSync }
                                preferencesRepository.replacePlaylists(stillPending)
                                localLibraryRepository?.replaceAllPlaylists(stillPending)
                                return@runCatching PlaylistSyncOutcome(
                                    pulledCount = 0,
                                    pushedCount = pushedCount,
                                    deletedCount = deletedCount
                                )
                            }
                        }

                        preferencesRepository.markPlaylistsMigratedForUser(userId)

                        // 5. Pull all playlist_tracks for the remote playlists
                        val remoteIds = remotePlaylists.map { it.id }.filterNot { it in remainingDeleteCloudIds }
                        val allRemoteTracks = mutableListOf<SupabasePlaylistTrackDto>()
                        for (chunk in remoteIds.chunked(40)) {
                            if (chunk.isEmpty()) continue
                            val chunkRows = supabase.from(TABLE_PLAYLIST_TRACKS)
                                .select {
                                    filter { isIn("playlist_id", chunk) }
                                    order(column = "position", order = Order.ASCENDING)
                                }
                                .decodeList<SupabasePlaylistTrackDto>()
                            allRemoteTracks += chunkRows
                        }
                        val tracksByPlaylistId = allRemoteTracks.groupBy { it.playlistId }

                        // Build lookup pool for preserving local-only Track properties (localUri, videoId, isFavorite)
                        val existingTrackLookup = buildMap<String, Track> {
                            localAfterFlush.flatMap { it.tracks }.forEach { put(it.id, it) }
                            runCatching { preferencesRepository.localTracksFlow.first() }.getOrDefault(emptyList())
                                .forEach { putIfAbsent(it.id, it) }
                            runCatching { preferencesRepository.favoriteTracksFlow.first() }.getOrDefault(emptyList())
                                .forEach { putIfAbsent(it.id, it) }
                        }

                        val localByCloudId = localAfterFlush.associateBy { toSupabasePlaylistId(it.id) }
                        val merged = mutableListOf<UserPlaylist>()
                        val seenCloudIds = mutableSetOf<String>()

                        for (remotePl in remotePlaylists) {
                            if (remotePl.id in remainingDeleteCloudIds) continue
                            seenCloudIds += remotePl.id
                            val existingLocal = localByCloudId[remotePl.id]
                            if (existingLocal != null && existingLocal.pendingSync) {
                                // Keep un-flushed optimistic local edits intact
                                merged += existingLocal
                                continue
                            }

                            val remoteTrackRows = tracksByPlaylistId[remotePl.id]
                                .orEmpty()
                                .sortedBy { it.position }

                            val tracks = remoteTrackRows.map { row ->
                                val localMatch = existingTrackLookup[row.trackId]
                                val inferredVideoId = localMatch?.videoId
                                    ?: row.trackId.takeIf { it.startsWith("yt_") && it.length > 3 }?.removePrefix("yt_")
                                Track(
                                    id = row.trackId,
                                    title = row.title,
                                    artist = row.artist,
                                    album = row.album.orEmpty(),
                                    coverUrl = row.artworkUrl ?: localMatch?.coverUrl,
                                    previewUrl = null,
                                    streamUrl = null,
                                    localUri = localMatch?.localUri,
                                    videoId = inferredVideoId,
                                    durationMs = row.durationMs.takeIf { it > 0L }
                                        ?: localMatch?.durationMs
                                        ?: 200_000L,
                                    moodTag = localMatch?.moodTag ?: "Playlist",
                                    genre = localMatch?.genre,
                                    accentHex = localMatch?.accentHex ?: 0xFF7C9BFF,
                                    secondaryHex = localMatch?.secondaryHex ?: 0xFFD988FF,
                                    isFavorite = localMatch?.isFavorite ?: false,
                                    isLocalAudio = localMatch?.isLocalAudio ?: (row.source == "local")
                                )
                            }

                            val createdMs = parseTimestampMs(remotePl.createdAt)
                                ?: existingLocal?.createdAtMs
                                ?: System.currentTimeMillis()
                            val updatedMs = parseTimestampMs(remotePl.updatedAt)
                                ?: existingLocal?.updatedAtMs
                                ?: createdMs

                            merged += UserPlaylist(
                                id = remotePl.id,
                                name = remotePl.name,
                                tracks = tracks,
                                createdAtMs = createdMs,
                                coverUrl = remotePl.coverUrl
                                    ?: tracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl
                                    ?: existingLocal?.coverUrl,
                                sourcePlaylistId = existingLocal?.sourcePlaylistId,
                                sourcePlatform = existingLocal?.sourcePlatform,
                                sourceUrl = existingLocal?.sourceUrl,
                                keepSynced = existingLocal?.keepSynced ?: false,
                                lastSyncedAtMs = existingLocal?.lastSyncedAtMs,
                                description = remotePl.description.orEmpty(),
                                isPublic = remotePl.isPublic,
                                updatedAtMs = updatedMs,
                                pendingSync = false,
                                ownerUserId = userId
                            )
                        }

                        // Preserve any local pendingSync playlists not yet on Supabase
                        for (localPl in localAfterFlush) {
                            val cloudId = toSupabasePlaylistId(localPl.id)
                            if (localPl.pendingSync && cloudId !in seenCloudIds && cloudId !in remainingDeleteCloudIds) {
                                merged += localPl
                            }
                        }

                        preferencesRepository.replacePlaylists(merged)
                        localLibraryRepository?.replaceAllPlaylists(merged)

                        PlaylistSyncOutcome(
                            pulledCount = remotePlaylists.size,
                            pushedCount = pushedCount,
                            deletedCount = deletedCount,
                            migratedCount = migratedCount
                        )
                    } finally {
                        _isSyncing.value = false
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Hybrid playlist sync failed: ${err.message}")
                }
            }
        }

    suspend fun pushPlaylistWithTracks(playlist: UserPlaylist): Result<UserPlaylist> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val userId = currentAuthenticatedUserId()
                if (userId == null) {
                    playlist
                } else {
                    if (!checkCurrentConnectivity()) {
                        throw IllegalStateException("Offline")
                    }
                    val cloudId = upsertPlaylistAndTracksRemote(userId, playlist)
                    val synced = preferencesRepository.markPlaylistSynced(playlist.id, cloudId, userId)
                        ?: playlist.copy(id = cloudId, pendingSync = false, ownerUserId = userId)
                    if (playlist.id != cloudId) {
                        localLibraryRepository?.deletePlaylist(playlist.id)
                    }
                    localLibraryRepository?.savePlaylist(synced)
                    synced
                }
            }
        }
    }

    suspend fun pushRename(playlist: UserPlaylist): Result<UserPlaylist> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val userId = currentAuthenticatedUserId()
                if (userId == null) {
                    playlist
                } else {
                    if (!checkCurrentConnectivity()) {
                        throw IllegalStateException("Offline")
                    }
                    val cloudId = toSupabasePlaylistId(playlist.id)
                    if (playlist.pendingSync && playlist.tracks.isNotEmpty()) {
                        upsertPlaylistAndTracksRemote(userId, playlist)
                    } else {
                        supabase.from(TABLE_PLAYLISTS).upsert(toPlaylistDto(userId, playlist))
                    }
                    val synced = preferencesRepository.markPlaylistSynced(playlist.id, cloudId, userId)
                        ?: playlist.copy(id = cloudId, pendingSync = false, ownerUserId = userId)
                    localLibraryRepository?.savePlaylist(synced)
                    synced
                }
            }
        }
    }

    suspend fun pushDelete(playlistId: String): Result<Unit> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val userId = currentAuthenticatedUserId()
                if (userId != null) {
                    if (!checkCurrentConnectivity()) {
                        throw IllegalStateException("Offline")
                    }
                    deletePlaylistRemote(userId, playlistId)
                    preferencesRepository.removePendingPlaylistDelete(playlistId)
                }
            }
        }
    }

    suspend fun pushAddTrack(
        playlist: UserPlaylist,
        addedTrack: Track,
        position: Int
    ): Result<UserPlaylist> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val userId = currentAuthenticatedUserId()
                if (userId == null) {
                    playlist
                } else {
                    if (!checkCurrentConnectivity()) {
                        throw IllegalStateException("Offline")
                    }
                    val cloudId = toSupabasePlaylistId(playlist.id)
                    supabase.from(TABLE_PLAYLISTS).upsert(toPlaylistDto(userId, playlist))
                    val trackDto = toTrackDto(
                        cloudPlaylistId = cloudId,
                        track = addedTrack,
                        position = position.coerceAtLeast(0),
                        addedAtMs = playlist.updatedAtMs
                    )
                    supabase.from(TABLE_PLAYLIST_TRACKS).upsert(trackDto)
                    val synced = preferencesRepository.markPlaylistSynced(playlist.id, cloudId, userId)
                        ?: playlist.copy(id = cloudId, pendingSync = false, ownerUserId = userId)
                    localLibraryRepository?.savePlaylist(synced)
                    synced
                }
            }
        }
    }

    suspend fun pushRemoveTrack(
        playlist: UserPlaylist,
        removedTrackId: String
    ): Result<UserPlaylist> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val userId = currentAuthenticatedUserId()
                if (userId == null) {
                    playlist
                } else {
                    if (!checkCurrentConnectivity()) {
                        throw IllegalStateException("Offline")
                    }
                    val cloudId = toSupabasePlaylistId(playlist.id)
                    supabase.from(TABLE_PLAYLIST_TRACKS).delete {
                        filter {
                            eq("playlist_id", cloudId)
                            eq("track_id", removedTrackId)
                        }
                    }
                    supabase.from(TABLE_PLAYLISTS).upsert(toPlaylistDto(userId, playlist))
                    val synced = preferencesRepository.markPlaylistSynced(playlist.id, cloudId, userId)
                        ?: playlist.copy(id = cloudId, pendingSync = false, ownerUserId = userId)
                    localLibraryRepository?.savePlaylist(synced)
                    synced
                }
            }
        }
    }

    suspend fun migrateLocalPlaylistsToCloud(): Result<Int> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val isGuest = preferencesRepository.isGuestActiveFlow.first()
                val userId = currentAuthenticatedUserId()
                if (isGuest || userId == null || !checkCurrentConnectivity()) {
                    throw IllegalStateException("Offline or unauthenticated")
                }
                _isSyncing.value = true
                try {
                    val localSnapshot = preferencesRepository.getPlaylistsSnapshot()
                    val pendingDeletes = preferencesRepository.getPendingPlaylistDeletes()
                        .map { toSupabasePlaylistId(it) }
                        .toSet()

                    val toUpload = localSnapshot.filter { pl ->
                        toSupabasePlaylistId(pl.id) !in pendingDeletes &&
                            (pl.ownerUserId == null || pl.ownerUserId == userId || pl.pendingSync)
                    }
                    var uploaded = 0
                    for (pl in toUpload) {
                        val cloudId = upsertPlaylistAndTracksRemote(userId, pl)
                        val synced = preferencesRepository.markPlaylistSynced(pl.id, cloudId, userId)
                        if (synced != null) {
                            if (pl.id != cloudId) {
                                localLibraryRepository?.deletePlaylist(pl.id)
                            }
                            localLibraryRepository?.savePlaylist(synced)
                        }
                        uploaded++
                    }
                    preferencesRepository.markPlaylistsMigratedForUser(userId)
                    uploaded
                } finally {
                    _isSyncing.value = false
                }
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
        private const val TAG = "NoctyPlaylistSync"
        private const val TABLE_PLAYLISTS = "playlists"
        private const val TABLE_PLAYLIST_TRACKS = "playlist_tracks"
    }
}
