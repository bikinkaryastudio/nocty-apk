package com.example.data.local

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scans local device storage via [MediaStore.Audio.Media] for offline audio files
 * (MP3, FLAC, M4A, WAV) and maps them into playable [Track] items.
 */
object LocalAudioScanner {

    private val supportedExtensions = setOf("mp3", "flac", "m4a", "wav")
    private val supportedMimeTypes = setOf(
        "audio/mpeg",
        "audio/mp3",
        "audio/flac",
        "audio/x-flac",
        "audio/mp4",
        "audio/m4a",
        "audio/x-m4a",
        "audio/wav",
        "audio/x-wav",
        "audio/wave"
    )

    fun hasAudioScanPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Pre-Android 13 uses SAF picker or scoped MediaStore access without broad storage permissions
            true
        }
    }

    suspend fun scanDeviceAudio(context: Context): List<Track> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasAudioScanPermission(context)) {
            return@withContext emptyList()
        }

        val results = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.IS_MUSIC
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} IN ('audio/mpeg','audio/flac','audio/x-flac','audio/mp4','audio/x-m4a','audio/wav','audio/x-wav')"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)

                val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty().lowercase() else ""
                    val ext = displayName.substringAfterLast('.', "").lowercase()

                    // Accept MP3, FLAC, M4A, WAV (plus general music files flagged by MediaStore)
                    val isSupportedFormat = ext in supportedExtensions || mimeType in supportedMimeTypes || ext.isBlank()
                    if (!isSupportedFormat) continue

                    val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    if (durationMs in 1L..14_999L) continue // skip short ringtones / notification sounds

                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol)?.trim().orEmpty() else ""
                    val title = rawTitle.ifBlank {
                        displayName.substringBeforeLast('.').ifBlank { "Offline Track" }
                    }
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol)?.trim().orEmpty() else ""
                    val artist = if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                        "Device Audio"
                    } else rawArtist

                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol)?.trim().orEmpty() else ""
                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val coverUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else null

                    val formatBadge = ext.uppercase().takeIf { it.isNotBlank() } ?: "LOCAL"

                    results += Track(
                        id = "mediastore_$id",
                        title = title,
                        artist = artist,
                        album = rawAlbum,
                        coverUrl = coverUri,
                        localUri = contentUri.toString(),
                        durationMs = durationMs.coerceAtLeast(30_000L),
                        moodTag = "Offline $formatBadge",
                        genre = formatBadge,
                        isLocalAudio = true
                    )
                }
            }
        }
        results.take(250)
    }
}
