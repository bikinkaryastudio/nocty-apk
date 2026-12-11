package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

enum class PlaylistExportFormat(val ext: String, val mimeType: String, val label: String) {
    TXT("txt", "text/plain", "Teks (.txt)"),
    CSV("csv", "text/csv", "Spreadsheet (.csv)"),
    JSON("json", "application/json", "Backup NOCTY (.json)")
}

@Serializable
data class NoctyPlaylistBackup(
    val version: Int = 1,
    val app: String = "NOCTY",
    val name: String,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val tracks: List<Track> = emptyList()
)

object PlaylistExportHelper {

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun formatDurationMmSs(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatPlaylistAsTxt(playlist: UserPlaylist): String {
        val sb = StringBuilder()
        sb.appendLine("NOCTY Playlist: ${playlist.name} (${playlist.tracks.size} lagu)")
        sb.appendLine("=".repeat(42))
        playlist.tracks.forEachIndexed { idx, track ->
            sb.appendLine("${idx + 1} - ${track.title} - ${track.artist} - ${formatDurationMmSs(track.durationMs)}")
        }
        return sb.toString().trimEnd()
    }

    fun formatPlaylistAsCsv(playlist: UserPlaylist): String {
        val sb = StringBuilder()
        sb.appendLine("No,Judul Lagu,Artis,Album,Durasi")
        playlist.tracks.forEachIndexed { idx, track ->
            val fields = listOf(
                (idx + 1).toString(),
                csvEscape(track.title),
                csvEscape(track.artist),
                csvEscape(track.album.ifBlank { track.artist }),
                csvEscape(formatDurationMmSs(track.durationMs))
            )
            sb.appendLine(fields.joinToString(","))
        }
        return sb.toString().trimEnd()
    }

    fun formatPlaylistForClipboard(playlist: UserPlaylist): String {
        val sb = StringBuilder()
        sb.appendLine("${playlist.name} (${playlist.tracks.size} lagu)")
        playlist.tracks.forEachIndexed { idx, track ->
            sb.appendLine("${idx + 1}. ${track.title} — ${track.artist}")
        }
        return sb.toString().trimEnd()
    }

    fun formatPlaylistAsNoctyJson(playlist: UserPlaylist): String {
        val backup = NoctyPlaylistBackup(
            version = 1,
            app = "NOCTY",
            name = playlist.name,
            exportedAtMs = System.currentTimeMillis(),
            tracks = playlist.tracks
        )
        return prettyJson.encodeToString(backup)
    }

    fun parseNoctyBackupJson(rawText: String): Result<UserPlaylist> = runCatching {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) {
            throw IllegalArgumentException("Konten backup JSON kosong.")
        }
        val backup = runCatching { lenientJson.decodeFromString<NoctyPlaylistBackup>(trimmed) }.getOrNull()
        if (backup != null && backup.tracks.isNotEmpty()) {
            return@runCatching UserPlaylist(
                id = "pl_${UUID.randomUUID().toString().take(8)}",
                name = backup.name.ifBlank { "NOCTY Backup Playlist" },
                tracks = backup.tracks.distinctBy { it.id }
            )
        }
        val directPl = runCatching { lenientJson.decodeFromString<UserPlaylist>(trimmed) }.getOrNull()
        if (directPl != null && directPl.tracks.isNotEmpty()) {
            return@runCatching directPl.copy(id = "pl_${UUID.randomUUID().toString().take(8)}")
        }
        val trackList = runCatching { lenientJson.decodeFromString<List<Track>>(trimmed) }.getOrNull()
        if (!trackList.isNullOrEmpty()) {
            return@runCatching UserPlaylist(
                id = "pl_${UUID.randomUUID().toString().take(8)}",
                name = "NOCTY Backup (${trackList.size} lagu)",
                tracks = trackList.distinctBy { it.id }
            )
        }
        throw IllegalArgumentException("Format file backup NOCTY (.json) tidak dikenali.")
    }

    suspend fun saveToDownloads(
        context: Context,
        playlist: UserPlaylist,
        format: PlaylistExportFormat
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val content = buildContent(playlist, format)
            val fileName = buildSafeFileName(playlist.name, format.ext)
            val bytes = content.toByteArray(Charsets.UTF_8)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NOCTY")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Gagal membuat file di Downloads")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/NOCTY/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "NOCTY"
                ).apply { mkdirs() }
                val outFile = File(dir, fileName)
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }
        }
    }

    suspend fun shareViaSystemSheet(
        context: Context,
        playlist: UserPlaylist,
        format: PlaylistExportFormat
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = buildContent(playlist, format)
            val fileName = buildSafeFileName(playlist.name, format.ext)
            val dir = File(context.cacheDir, "shared_playlists").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "NOCTY Playlist: ${playlist.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Bagikan ${playlist.name} (${format.label})").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }

    private fun buildContent(playlist: UserPlaylist, format: PlaylistExportFormat): String =
        when (format) {
            PlaylistExportFormat.TXT -> formatPlaylistAsTxt(playlist)
            PlaylistExportFormat.CSV -> formatPlaylistAsCsv(playlist)
            PlaylistExportFormat.JSON -> formatPlaylistAsNoctyJson(playlist)
        }

    private fun buildSafeFileName(name: String, ext: String): String {
        val slug = name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "playlist" }
        return "NOCTY_${slug}.$ext"
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
