package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.LyricLine
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.data.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String?,
    val previewUrl: String?,
    val streamUrl: String?,
    val localUri: String?,
    val durationMs: Long,
    val moodTag: String,
    val genre: String?,
    val accentHex: Long,
    val secondaryHex: Long,
    val isFavorite: Boolean,
    val isLocalAudio: Boolean,
    val videoId: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tracksJson: String,
    val createdAtMs: Long,
    val coverUrl: String? = null,
    val sourcePlaylistId: String? = null,
    val sourcePlatform: String? = null,
    val sourceUrl: String? = null,
    val keepSynced: Boolean = false,
    val lastSyncedAtMs: Long? = null
)

@Entity(tableName = "play_events")
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0L,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String? = null,
    val durationListenedMs: Long,
    val playedAtMs: Long = System.currentTimeMillis(),
    val remoteId: String = java.util.UUID.randomUUID().toString(),
    val isSynced: Boolean = false,
    val syncAttempts: Int = 0
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val status: String,
    val localFilePath: String?,
    val sourceUrl: String?,
    val fileSizeBytes: Long,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val lastPlayedAtMs: Long = updatedAtMs,
    val title: String = "",
    val artist: String = "",
    val coverUrl: String? = null,
    val durationMs: Long = 0L,
    val codecLabel: String = "",
    val bitrateKbps: Int = 0
) {
    fun toOfflineTrack(): Track = Track(
        id = trackId,
        title = title.ifBlank { "Offline Track" },
        artist = artist.ifBlank { "NOCTY Offline" },
        coverUrl = coverUrl,
        localUri = localFilePath?.let { android.net.Uri.fromFile(java.io.File(it)).toString() },
        videoId = trackId.takeIf { it.startsWith("yt_") && it.length > 3 }?.removePrefix("yt_"),
        durationMs = durationMs.takeIf { it > 0L } ?: 200_000L,
        moodTag = "Offline"
    )
}

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val cacheKey: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val linesJson: String,
    val offsetMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface NoctySongDao {
    @Query("SELECT * FROM songs ORDER BY updatedAtMs DESC")
    fun observeAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isLocalAudio = 1 ORDER BY updatedAtMs DESC")
    fun observeLocalSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isFavorite = 1 ORDER BY updatedAtMs DESC")
    fun observeFavoriteSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun getSongById(id: String): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(song: SongEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<SongEntity>)

    @Query("UPDATE songs SET isFavorite = :isFavorite, updatedAtMs = :updatedAt WHERE id = :trackId")
    suspend fun updateFavorite(trackId: String, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface NoctyPlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)
}

@Dao
interface NoctyPlayEventDao {
    @Query("SELECT * FROM play_events ORDER BY playedAtMs DESC LIMIT :limit")
    fun observeRecentEvents(limit: Int = 200): Flow<List<PlayEventEntity>>

    @Query("SELECT COUNT(*) FROM play_events WHERE isSynced = 0")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM play_events WHERE isSynced = 0 ORDER BY playedAtMs ASC LIMIT :limit")
    suspend fun getPendingSyncEvents(limit: Int = 50): List<PlayEventEntity>

    @Query("SELECT * FROM play_events WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): PlayEventEntity?

    @Query("SELECT COALESCE(SUM(durationListenedMs), 0) FROM play_events")
    fun observeTotalListenedMs(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: PlayEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<PlayEventEntity>)

    @Query("UPDATE play_events SET isSynced = 1 WHERE eventId IN (:eventIds)")
    suspend fun markEventsSynced(eventIds: List<Long>)

    @Query("UPDATE play_events SET syncAttempts = syncAttempts + 1 WHERE eventId IN (:eventIds)")
    suspend fun incrementSyncAttempts(eventIds: List<Long>)
}

@Dao
interface NoctyDownloadDao {
    @Query("SELECT * FROM downloads ORDER BY isPinned DESC, lastPlayedAtMs DESC, updatedAtMs DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads")
    suspend fun getAllDownloadsOnce(): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownload(trackId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("UPDATE downloads SET isPinned = :isPinned WHERE trackId = :trackId")
    suspend fun updatePinned(trackId: String, isPinned: Boolean)

    @Query("UPDATE downloads SET lastPlayedAtMs = :lastPlayedAtMs WHERE trackId = :trackId")
    suspend fun updateLastPlayed(trackId: String, lastPlayedAtMs: Long)

    @Query("DELETE FROM downloads WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)

    @Query("DELETE FROM downloads")
    suspend fun clearAllDownloads()
}

@Dao
interface NoctyLyricsDao {
    @Query("SELECT * FROM lyrics_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getCachedLyrics(cacheKey: String): LyricsCacheEntity?

    @Query("SELECT * FROM lyrics_cache WHERE trackId = :trackId LIMIT 1")
    suspend fun getCachedLyricsByTrackId(trackId: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(entry: LyricsCacheEntity)

    @Query("UPDATE lyrics_cache SET offsetMs = :offsetMs, updatedAtMs = :updatedAt WHERE trackId = :trackId")
    suspend fun updateOffsetForTrack(trackId: String, offsetMs: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM lyrics_cache")
    suspend fun clearAllLyrics()
}

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlayEventEntity::class,
        DownloadEntity::class,
        LyricsCacheEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class NoctyDatabase : RoomDatabase() {
    abstract fun songDao(): NoctySongDao
    abstract fun playlistDao(): NoctyPlaylistDao
    abstract fun playEventDao(): NoctyPlayEventDao
    abstract fun downloadDao(): NoctyDownloadDao
    abstract fun lyricsDao(): NoctyLyricsDao

    companion object {
        @Volatile
        private var INSTANCE: NoctyDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Legacy table no longer used; kept empty for clean migration chain
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS verified_track_index")
                db.execSQL("ALTER TABLE songs ADD COLUMN videoId TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playlists ADD COLUMN coverUrl TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN sourcePlaylistId TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN sourcePlatform TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN sourceUrl TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN keepSynced INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playlists ADD COLUMN lastSyncedAtMs INTEGER")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN lastPlayedAtMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN title TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE downloads ADD COLUMN artist TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE downloads ADD COLUMN coverUrl TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN durationMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN codecLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE downloads ADD COLUMN bitrateKbps INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): NoctyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoctyDatabase::class.java,
                    "nocty_room_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class NoctyLocalLibraryRepository(private val database: NoctyDatabase) {

    private val json = Json { ignoreUnknownKeys = true }
    private val songDao = database.songDao()
    private val playlistDao = database.playlistDao()
    private val playEventDao = database.playEventDao()
    private val downloadDao = database.downloadDao()
    private val lyricsDao = database.lyricsDao()

    val downloadedStatusFlow: Flow<Map<String, DownloadEntity>> =
        downloadDao.observeAllDownloads().map { list -> list.associateBy { it.trackId } }

    val favoriteSongsFlow: Flow<List<Track>> =
        songDao.observeFavoriteSongs().map { entities -> entities.map { it.toTrack() } }

    val localSongsFlow: Flow<List<Track>> =
        songDao.observeLocalSongs().map { entities -> entities.map { it.toTrack() } }

    val playlistsFlow: Flow<List<UserPlaylist>> =
        playlistDao.observePlaylists().map { rows ->
            rows.map { row ->
                val tracks = runCatching { json.decodeFromString<List<Track>>(row.tracksJson) }.getOrDefault(emptyList())
                UserPlaylist(
                    id = row.id,
                    name = row.name,
                    tracks = tracks,
                    createdAtMs = row.createdAtMs,
                    coverUrl = row.coverUrl,
                    sourcePlaylistId = row.sourcePlaylistId,
                    sourcePlatform = row.sourcePlatform,
                    sourceUrl = row.sourceUrl,
                    keepSynced = row.keepSynced,
                    lastSyncedAtMs = row.lastSyncedAtMs
                )
            }
        }

    val recentPlayEventsFlow: Flow<List<PlayEventEntity>> =
        playEventDao.observeRecentEvents(40)

    val pendingHistorySyncCountFlow: Flow<Int> =
        playEventDao.observePendingSyncCount()

    suspend fun upsertTrack(track: Track) {
        val existing = songDao.getSongById(track.id)
        songDao.upsertSong(
            track.toEntity(
                isFavorite = track.isFavorite || (existing?.isFavorite == true)
            )
        )
    }

    suspend fun upsertTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        songDao.upsertSongs(tracks.map { it.toEntity(it.isFavorite) })
    }

    suspend fun setFavorite(track: Track, isFavorite: Boolean) {
        val existing = songDao.getSongById(track.id)
        if (existing == null) {
            songDao.upsertSong(track.toEntity(isFavorite = isFavorite))
        } else {
            songDao.updateFavorite(track.id, isFavorite)
        }
    }

    suspend fun savePlaylist(playlist: UserPlaylist) {
        playlistDao.upsertPlaylist(
            PlaylistEntity(
                id = playlist.id,
                name = playlist.name,
                tracksJson = json.encodeToString(playlist.tracks),
                createdAtMs = playlist.createdAtMs,
                coverUrl = playlist.coverUrl,
                sourcePlaylistId = playlist.sourcePlaylistId,
                sourcePlatform = playlist.sourcePlatform,
                sourceUrl = playlist.sourceUrl,
                keepSynced = playlist.keepSynced,
                lastSyncedAtMs = playlist.lastSyncedAtMs
            )
        )
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun replaceAllPlaylists(playlists: List<UserPlaylist>) {
        val existingIds = playlistDao.getAllPlaylistsOnce().map { it.id }.toSet()
        val targetIds = playlists.map { it.id }.toSet()
        for (staleId in existingIds - targetIds) {
            playlistDao.deletePlaylist(staleId)
        }
        for (playlist in playlists) {
            savePlaylist(playlist)
        }
    }

    suspend fun recordPlayEvent(track: Track, durationListenedMs: Long = track.durationMs): Long {
        upsertTrack(track)
        return playEventDao.insertEvent(
            PlayEventEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                coverUrl = track.coverUrl,
                durationListenedMs = durationListenedMs,
                isSynced = false
            )
        )
    }

    suspend fun getPendingPlayEvents(limit: Int = 50): List<PlayEventEntity> =
        playEventDao.getPendingSyncEvents(limit)

    suspend fun markPlayEventsSynced(eventIds: List<Long>) {
        if (eventIds.isNotEmpty()) {
            playEventDao.markEventsSynced(eventIds)
        }
    }

    suspend fun incrementPlayEventSyncAttempts(eventIds: List<Long>) {
        if (eventIds.isNotEmpty()) {
            playEventDao.incrementSyncAttempts(eventIds)
        }
    }

    suspend fun mergeRemotePlayEvents(events: List<PlayEventEntity>) {
        val newEvents = events.filter { playEventDao.getByRemoteId(it.remoteId) == null }
        if (newEvents.isNotEmpty()) {
            playEventDao.insertEvents(newEvents)
        }
    }

    suspend fun getDownload(trackId: String): DownloadEntity? =
        downloadDao.getDownload(trackId)

    suspend fun getAllDownloadsOnce(): List<DownloadEntity> =
        downloadDao.getAllDownloadsOnce()

    suspend fun updateDownloadStatus(
        trackId: String,
        status: TrackDownloadStatus,
        localFilePath: String? = null,
        sourceUrl: String? = null,
        fileSizeBytes: Long = 0L,
        track: Track? = null,
        codecLabel: String? = null,
        bitrateKbps: Int? = null
    ) {
        val existing = downloadDao.getDownload(trackId)
        val songMeta = if (track == null) songDao.getSongById(trackId) else null
        val now = System.currentTimeMillis()
        downloadDao.upsertDownload(
            DownloadEntity(
                trackId = trackId,
                status = status.name,
                localFilePath = localFilePath ?: existing?.localFilePath,
                sourceUrl = sourceUrl ?: existing?.sourceUrl,
                fileSizeBytes = if (fileSizeBytes > 0L) fileSizeBytes else existing?.fileSizeBytes ?: 0L,
                updatedAtMs = now,
                isPinned = existing?.isPinned ?: false,
                lastPlayedAtMs = existing?.lastPlayedAtMs?.takeIf { it > 0L } ?: now,
                title = track?.title?.takeIf { it.isNotBlank() }
                    ?: existing?.title?.takeIf { it.isNotBlank() }
                    ?: songMeta?.title.orEmpty(),
                artist = track?.artist?.takeIf { it.isNotBlank() }
                    ?: existing?.artist?.takeIf { it.isNotBlank() }
                    ?: songMeta?.artist.orEmpty(),
                coverUrl = track?.coverUrl ?: existing?.coverUrl ?: songMeta?.coverUrl,
                durationMs = track?.durationMs?.takeIf { it > 0L }
                    ?: existing?.durationMs?.takeIf { it > 0L }
                    ?: songMeta?.durationMs
                    ?: 0L,
                codecLabel = codecLabel?.takeIf { it.isNotBlank() }
                    ?: existing?.codecLabel.orEmpty(),
                bitrateKbps = bitrateKbps?.takeIf { it > 0 }
                    ?: existing?.bitrateKbps
                    ?: 0
            )
        )
    }

    suspend fun setDownloadPinned(trackId: String, isPinned: Boolean) {
        downloadDao.updatePinned(trackId, isPinned)
    }

    suspend fun toggleDownloadPinned(trackId: String): Boolean {
        val current = downloadDao.getDownload(trackId)?.isPinned ?: false
        val next = !current
        downloadDao.updatePinned(trackId, next)
        return next
    }

    suspend fun touchDownloadLastPlayed(trackId: String, playedAtMs: Long = System.currentTimeMillis()) {
        if (downloadDao.getDownload(trackId) != null) {
            downloadDao.updateLastPlayed(trackId, playedAtMs)
        }
    }

    suspend fun deleteDownloadRecordAndFile(trackId: String): Boolean {
        val existing = downloadDao.getDownload(trackId) ?: return false
        existing.localFilePath?.let { path ->
            runCatching { java.io.File(path).delete() }
        }
        downloadDao.deleteDownload(trackId)
        return true
    }

    /**
     * Smart Storage Cap & Auto-Evict (LRU):
     * 1. When [smartAutoEvictEnabled] is true, deletes non-pinned offline files unplayed for > 30 days.
     * 2. When [quotaLimitBytes] > 0 and total remaining offline bytes exceed [quotaLimitBytes],
     *    if [smartAutoEvictEnabled] is true, iteratively deletes the least-recently-played non-pinned
     *    offline tracks until usage fits within [quotaLimitBytes].
     */
    suspend fun enforceSmartStorageCapAndAutoEvict(
        quotaLimitBytes: Long,
        smartAutoEvictEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        val allCompleted = downloadDao.getAllDownloadsOnce()
            .filter { it.status == TrackDownloadStatus.COMPLETED.name }
            .toMutableList()

        if (allCompleted.isEmpty()) return 0

        fun effectiveLastPlayed(entity: DownloadEntity): Long =
            if (entity.lastPlayedAtMs > 0L) entity.lastPlayedAtMs else entity.updatedAtMs

        fun actualBytes(entity: DownloadEntity): Long {
            val f = entity.localFilePath?.let { java.io.File(it) }
            return if (f != null && f.exists()) f.length() else entity.fileSizeBytes.coerceAtLeast(0L)
        }

        var evictedCount = 0

        // Phase 1: Evict non-pinned files unplayed > 30 days
        if (smartAutoEvictEnabled) {
            val expired = allCompleted
                .filter { !it.isPinned && (nowMs - effectiveLastPlayed(it)) > thirtyDaysMs }
                .sortedBy { effectiveLastPlayed(it) }
            for (item in expired) {
                item.localFilePath?.let { path -> runCatching { java.io.File(path).delete() } }
                downloadDao.deleteDownload(item.trackId)
                allCompleted.remove(item)
                evictedCount++
            }
        }

        // Phase 2: Enforce storage quota via LRU eviction on non-pinned files
        if (quotaLimitBytes > 0L && smartAutoEvictEnabled) {
            var totalBytes = allCompleted.sumOf { actualBytes(it) }
            if (totalBytes > quotaLimitBytes) {
                val evictCandidates = allCompleted
                    .filter { !it.isPinned }
                    .sortedBy { effectiveLastPlayed(it) }
                for (item in evictCandidates) {
                    if (totalBytes <= quotaLimitBytes) break
                    val freed = actualBytes(item)
                    item.localFilePath?.let { path -> runCatching { java.io.File(path).delete() } }
                    downloadDao.deleteDownload(item.trackId)
                    totalBytes = (totalBytes - freed).coerceAtLeast(0L)
                    evictedCount++
                }
            }
        }

        return evictedCount
    }

    suspend fun clearAllDownloads() = downloadDao.clearAllDownloads()

    suspend fun getCachedLyrics(trackId: String, title: String, artist: String): Pair<List<LyricLine>, Long>? {
        val key = "${title.lowercase().trim()}|${artist.lowercase().trim()}"
        val entry = lyricsDao.getCachedLyricsByTrackId(trackId) ?: lyricsDao.getCachedLyrics(key) ?: return null
        val lines = runCatching { json.decodeFromString<List<LyricLine>>(entry.linesJson) }.getOrDefault(emptyList())
        if (lines.isEmpty()) return null
        return lines to entry.offsetMs
    }

    suspend fun cacheLyrics(trackId: String, title: String, artist: String, lines: List<LyricLine>, offsetMs: Long = 0L) {
        if (lines.isEmpty()) return
        val key = "${title.lowercase().trim()}|${artist.lowercase().trim()}"
        val existing = lyricsDao.getCachedLyricsByTrackId(trackId) ?: lyricsDao.getCachedLyrics(key)
        lyricsDao.upsertLyrics(
            LyricsCacheEntity(
                cacheKey = key,
                trackId = trackId,
                title = title,
                artist = artist,
                linesJson = json.encodeToString(lines),
                offsetMs = existing?.offsetMs ?: offsetMs
            )
        )
    }

    suspend fun saveLyricOffset(trackId: String, offsetMs: Long) {
        lyricsDao.updateOffsetForTrack(trackId, offsetMs)
    }

    suspend fun clearLyricsCache() = lyricsDao.clearAllLyrics()

    private fun Track.toEntity(isFavorite: Boolean): SongEntity = SongEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        coverUrl = coverUrl,
        previewUrl = previewUrl,
        streamUrl = streamUrl,
        localUri = localUri,
        durationMs = durationMs,
        moodTag = moodTag,
        genre = genre,
        accentHex = accentHex,
        secondaryHex = secondaryHex,
        isFavorite = isFavorite,
        isLocalAudio = isLocalAudio,
        videoId = videoId
    )

    private fun SongEntity.toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        coverUrl = coverUrl,
        previewUrl = previewUrl,
        streamUrl = streamUrl,
        localUri = localUri,
        videoId = videoId,
        durationMs = durationMs,
        moodTag = moodTag,
        genre = genre,
        accentHex = accentHex,
        secondaryHex = secondaryHex,
        isFavorite = isFavorite,
        isLocalAudio = isLocalAudio
    )
}
