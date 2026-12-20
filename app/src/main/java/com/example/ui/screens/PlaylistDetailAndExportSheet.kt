package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectedMusicService
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailModalSheet(
    playlist: UserPlaylist,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenExportSheet: (UserPlaylist) -> Unit,
    onDismiss: () -> Unit,
    isResyncing: Boolean = false,
    onResyncPlaylist: (UserPlaylist) -> Unit = {},
    onToggleKeepSynced: (Boolean) -> Unit = {},
    onRenamePlaylist: (UserPlaylist, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (UserPlaylist) -> Unit = {},
    onRemoveTrack: (Track) -> Unit = {}
) {
    val colors = NoctyTheme.colors
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterQuery by remember { mutableStateOf("") }
    var showRenameSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val totalDurationText = remember(playlist.tracks) {
        val totalMin = (playlist.tracks.sumOf { it.durationMs } / 60_000L).coerceAtLeast(1L)
        if (totalMin >= 60) {
            val hrs = totalMin / 60
            val mins = totalMin % 60
            "${hrs}j ${mins}m"
        } else {
            "${totalMin} mnt"
        }
    }

    val filteredTracks = remember(playlist.tracks, filterQuery) {
        val q = filterQuery.trim()
        if (q.isBlank()) playlist.tracks
        else playlist.tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF512141B),
        scrimColor = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistCollageCover(
                    tracks = playlist.tracks,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(
                                if (isIndo) {
                                    "${playlist.tracks.size} lagu • $totalDurationText"
                                } else {
                                    "${playlist.tracks.size} tracks • $totalDurationText"
                                }
                            )
                            if (playlist.pendingSync) {
                                append(if (isIndo) " • Menunggu sync" else " • Pending sync")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (playlist.pendingSync) Color(0xFFFFD166) else colors.textSecondary
                    )
                }
                IconButton(
                    onClick = { showRenameSheet = true },
                    modifier = Modifier.testTag("playlist_detail_rename_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isIndo) "Ubah nama playlist" else "Rename playlist",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("playlist_detail_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = if (isIndo) "Hapus playlist" else "Delete playlist",
                        tint = Color(0xFFFF6B6B)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("playlist_detail_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        playlist.tracks.firstOrNull()?.let { first ->
                            onPlayTrack(first, playlist.tracks)
                        }
                    },
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0B0D12)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_detail_play_all")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isIndo) "Putar" else "Play", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (playlist.tracks.isNotEmpty()) {
                            val shuffled = playlist.tracks.shuffled()
                            onPlayTrack(shuffled.first(), shuffled)
                        }
                    },
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_detail_shuffle")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isIndo) "Acak" else "Shuffle", color = Color.White)
                }

                OutlinedButton(
                    onClick = { onOpenExportSheet(playlist) },
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF40C8FF).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_detail_export_btn")
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF40C8FF))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isIndo) "Ekspor" else "Export", color = Color(0xFF40C8FF), fontWeight = FontWeight.SemiBold)
                }
            }

            if (!playlist.sourcePlaylistId.isNullOrBlank() && !playlist.sourcePlatform.isNullOrBlank()) {
                val isSpotify = playlist.sourcePlatform == ConnectedMusicService.SPOTIFY.code
                val accent = if (isSpotify) Color(0xFF1DB954) else Color(0xFFFF3B5C)
                val platformLabel = if (isSpotify) "Spotify" else "YouTube Music"
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    accentBorderColor = accent.copy(alpha = 0.42f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isIndo) "Tersinkron • $platformLabel" else "Synced • $platformLabel",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = if (isIndo) {
                                    "Auto-sync harian: ${if (playlist.keepSynced) "Aktif" else "Mati"}"
                                } else {
                                    "Daily auto-sync: ${if (playlist.keepSynced) "On" else "Off"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = playlist.keepSynced,
                            onCheckedChange = onToggleKeepSynced,
                            modifier = Modifier.testTag("playlist_detail_keep_synced_switch")
                        )
                        OutlinedButton(
                            onClick = { onResyncPlaylist(playlist) },
                            enabled = !isResyncing,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("playlist_detail_resync_btn")
                        ) {
                            if (isResyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = accent
                                )
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(15.dp), tint = accent)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isIndo) "Sync Ulang" else "Resync",
                                color = accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (playlist.tracks.size > 12) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = {
                        Text(if (isIndo) "Cari di antara ${playlist.tracks.size} lagu..." else "Filter ${playlist.tracks.size} tracks...")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_detail_search_input")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredTracks, key = { idx, tr -> "${idx}_${tr.id}" }) { idx, track ->
                    val isCurrent = track.id == currentTrackId
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        accentBorderColor = if (isCurrent) Color(0xFF40C8FF).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(track, playlist.tracks) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isCurrent) Color(0xFF40C8FF) else colors.textSecondary,
                                modifier = Modifier.width(28.dp)
                            )
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) Color(0xFF40C8FF) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = PlaylistExportHelper.formatDurationMmSs(track.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary
                            )
                            IconButton(
                                onClick = { onRemoveTrack(track) },
                                modifier = Modifier.testTag("playlist_detail_remove_track_${track.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isIndo) "Hapus lagu dari playlist" else "Remove track from playlist",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showRenameSheet) {
        RenamePlaylistGlassSheet(
            initialName = playlist.name,
            onDismiss = { showRenameSheet = false },
            onSave = { newName ->
                onRenamePlaylist(playlist, newName)
                showRenameSheet = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF151822),
            titleContentColor = Color.White,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = if (isIndo) "Hapus Playlist?" else "Delete Playlist?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isIndo) {
                        "Playlist '${playlist.name}' akan dihapus dari perangkat dan akunmu."
                    } else {
                        "Playlist '${playlist.name}' will be removed from your device and account."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlaylist(playlist)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("playlist_detail_confirm_delete_btn")
                ) {
                    Text(
                        text = if (isIndo) "Hapus" else "Delete",
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.testTag("playlist_detail_cancel_delete_btn")
                ) {
                    Text(
                        text = if (isIndo) "Batal" else "Cancel",
                        color = Color.White
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenamePlaylistGlassSheet(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF512141B),
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isIndo) "Ubah Nama Playlist" else "Rename Playlist",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                label = { Text(if (isIndo) "Nama playlist baru" else "New playlist name") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_playlist_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("rename_playlist_cancel")
                ) {
                    Text(if (isIndo) "Batal" else "Cancel", color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = { if (nameInput.isNotBlank()) onSave(nameInput.trim()) },
                    enabled = nameInput.isNotBlank(),
                    modifier = Modifier.testTag("rename_playlist_confirm")
                ) {
                    Text(if (isIndo) "Simpan" else "Save")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistExportBottomSheet(
    playlist: UserPlaylist,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = NoctyTheme.colors
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var busyMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF512141B),
        scrimColor = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndo) "Ekspor Playlist" else "Export Playlist",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${playlist.name} • ${playlist.tracks.size} lagu",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF40C8FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (!busyMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF34C759).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFF34C759).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = busyMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF9DF7B6),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // 1. Ekspor Daftar Lagu (.txt / .csv)
            ExportOptionCard(
                icon = Icons.Rounded.Description,
                accent = Color(0xFF40C8FF),
                title = if (isIndo) "Ekspor Daftar Lagu (.txt / .csv)" else "Export Track List (.txt / .csv)",
                subtitle = if (isIndo) {
                    "Simpan ke folder Downloads/NOCTY atau bagikan via ShareSheet (${playlist.tracks.size} lagu)."
                } else {
                    "Save to Downloads/NOCTY or share via system ShareSheet (${playlist.tracks.size} tracks)."
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = PlaylistExportHelper.saveToDownloads(context, playlist, PlaylistExportFormat.TXT)
                                res.onSuccess { path ->
                                    busyMessage = "Disimpan: $path"
                                    Toast.makeText(context, "Tersimpan di $path", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_save_txt_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan .TXT")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                PlaylistExportHelper.shareViaSystemSheet(context, playlist, PlaylistExportFormat.TXT)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_txt_btn")
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagikan .TXT")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = PlaylistExportHelper.saveToDownloads(context, playlist, PlaylistExportFormat.CSV)
                                res.onSuccess { path ->
                                    busyMessage = "Disimpan: $path"
                                    Toast.makeText(context, "Tersimpan di $path", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_save_csv_btn")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan .CSV")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                PlaylistExportHelper.shareViaSystemSheet(context, playlist, PlaylistExportFormat.CSV)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_csv_btn")
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagikan .CSV")
                    }
                }
            }

            // 2. Salin Semua Judul & Artis ke Clipboard
            ExportOptionCard(
                icon = Icons.Rounded.ContentCopy,
                accent = Color(0xFFFFB84D),
                title = if (isIndo) "Salin Semua Judul & Artis ke Clipboard" else "Copy All Titles & Artists to Clipboard",
                subtitle = if (isIndo) {
                    "Salin daftar rapi seluruh ${playlist.tracks.size} lagu untuk ditempel ke catatan atau chat."
                } else {
                    "Copy clean formatted list of all ${playlist.tracks.size} tracks."
                }
            ) {
                Button(
                    onClick = {
                        val formatted = PlaylistExportHelper.formatPlaylistForClipboard(playlist)
                        clipboard.setText(AnnotatedString(formatted))
                        val msg = "${playlist.tracks.size} lagu disalin ke clipboard"
                        busyMessage = msg
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB84D),
                        contentColor = Color(0xFF14110A)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_copy_clipboard_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isIndo) "Salin ${playlist.tracks.size} Lagu ke Clipboard" else "Copy ${playlist.tracks.size} Tracks",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3. Ekspor Kode Backup NOCTY (.json)
            ExportOptionCard(
                icon = Icons.Rounded.DataObject,
                accent = Color(0xFF1DB954),
                title = if (isIndo) "Ekspor Kode Backup NOCTY (.json)" else "Export NOCTY Backup (.json)",
                subtitle = if (isIndo) {
                    "Menyertakan metadata & videoId terindeks agar pengguna NOCTY lain bisa mengimpor ulang dalam 1 detik."
                } else {
                    "Includes metadata & indexed videoIds for 1-second re-import in NOCTY."
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = PlaylistExportHelper.saveToDownloads(context, playlist, PlaylistExportFormat.JSON)
                                res.onSuccess { path ->
                                    busyMessage = "Backup JSON disimpan: $path"
                                    Toast.makeText(context, "Backup tersimpan di $path", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_save_json_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan .JSON")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                PlaylistExportHelper.shareViaSystemSheet(context, playlist, PlaylistExportFormat.JSON)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1DB954),
                            contentColor = Color(0xFF06150B)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_json_btn")
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagikan .JSON", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val jsonText = PlaylistExportHelper.formatPlaylistAsNoctyJson(playlist)
                        clipboard.setText(AnnotatedString(jsonText))
                        val msg = "Kode Backup JSON disalin ke clipboard!"
                        busyMessage = msg
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_copy_json_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isIndo) "Salin Kode Backup JSON" else "Copy Backup JSON Code")
                }
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = NoctyTheme.colors
    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        accentBorderColor = accent.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            content()
        }
    }
}

@Composable
fun PlaylistCollageCover(
    tracks: List<Track>,
    modifier: Modifier = Modifier
) {
    val distinctCovers = remember(tracks) {
        tracks.mapNotNull { it.coverUrl?.takeIf { url -> url.isNotBlank() } }.distinct().take(4)
    }
    if (distinctCovers.size >= 4) {
        Column(modifier = modifier.background(Color(0xFF1A1C24))) {
            Row(modifier = Modifier.weight(1f)) {
                NoctyCoverArt(coverUrl = distinctCovers[0], contentDescription = "", modifier = Modifier.weight(1f).fillMaxHeight())
                NoctyCoverArt(coverUrl = distinctCovers[1], contentDescription = "", modifier = Modifier.weight(1f).fillMaxHeight())
            }
            Row(modifier = Modifier.weight(1f)) {
                NoctyCoverArt(coverUrl = distinctCovers[2], contentDescription = "", modifier = Modifier.weight(1f).fillMaxHeight())
                NoctyCoverArt(coverUrl = distinctCovers[3], contentDescription = "", modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    } else {
        NoctyCoverArt(
            coverUrl = distinctCovers.firstOrNull(),
            contentDescription = "",
            modifier = modifier
        )
    }
}
