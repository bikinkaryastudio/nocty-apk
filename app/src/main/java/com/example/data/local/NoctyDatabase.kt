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
    val updatedAtMs: Long = System.currentTimeMillis()
)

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
    @Query("SELECT * FROM downloads")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownload(trackId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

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
    version = 5,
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

        fun getInstance(context: Context): NoctyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoctyDatabase::class.java,
                    "nocty_room_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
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

    suspend fun updateDownloadStatus(
        trackId: String,
        status: TrackDownloadStatus,
        localFilePath: String? = null,
        sourceUrl: String? = null,
        fileSizeBytes: Long = 0L
    ) {
        downloadDao.upsertDownload(
            DownloadEntity(
                trackId = trackId,
                status = status.name,
                localFilePath = localFilePath,
                sourceUrl = sourceUrl,
                fileSizeBytes = fileSizeBytes
            )
        )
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
