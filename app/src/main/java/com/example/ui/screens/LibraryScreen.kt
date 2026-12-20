package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Surface
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.LocalAudioScanner
import com.example.data.model.ArtistProfileData
import com.example.data.model.ConnectedMusicService
import com.example.data.model.LibraryFilter
import com.example.data.model.ServiceConnectionState
import com.example.data.model.Track
import com.example.data.model.TrackDownloadStatus
import com.example.data.model.UserPlaylist
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    activeFilter: LibraryFilter,
    playlists: List<UserPlaylist>,
    likedTracks: List<Track>,
    localAudioTracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    isScanningLocalAudio: Boolean = false,
    topOverlayPadding: Dp,
    bottomContentPadding: Dp,
    spotifyConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.SPOTIFY),
    ytMusicConnection: ServiceConnectionState = ServiceConnectionState(ConnectedMusicService.YOUTUBE_MUSIC),
    onOpenServiceImportSheet: (ConnectedMusicService?) -> Unit = {},
    onSelectFilter: (LibraryFilter) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenStudio: () -> Unit = {},
    onScanLocalAudio: () -> Unit = {},
    onImportLocalAudio: (List<Uri>) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onImportNoctyBackupJson: (String) -> Unit = {},
    hasIntegratedTopHeader: Boolean = false,
    resyncingPlaylistId: String? = null,
    onResyncPlaylist: (UserPlaylist) -> Unit = {},
    onToggleKeepSynced: (String, Boolean) -> Unit = { _, _ -> },
    isRefreshingPlaylists: Boolean = false,
    pendingPlaylistSyncCount: Int = 0,
    isCloudAccountLoggedIn: Boolean = false,
    onPullToRefresh: () -> Unit = {},
    onSyncPlaylistsNow: () -> Unit = {},
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onRemoveTrackFromPlaylist: (String, String) -> Unit = { _, _ -> },
    downloadsState: Map<String, DownloadEntity> = emptyMap(),
    onToggleDownloadPinned: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    val context = LocalContext.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedPlaylistForDetail by remember { mutableStateOf<UserPlaylist?>(null) }
    var playlistForExport by remember { mutableStateOf<UserPlaylist?>(null) }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { rawJson ->
                if (rawJson.isNotBlank()) {
                    onImportNoctyBackupJson(rawJson)
                }
            }
        }
    }

    // Zero-permission SAF Audio Picker (`audio/*`) fallback & manual multi-file import
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportLocalAudio(uris)
        }
    }

    // Scoped READ_MEDIA_AUDIO runtime permission flow for automatic MediaStore MP3/FLAC/M4A/WAV scan
    val readAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanLocalAudio()
        } else {
            audioPicker.launch(arrayOf("audio/*"))
        }
    }

    val triggerMediaStoreScanOrFallback = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LocalAudioScanner.hasAudioScanPermission(context)
        ) {
            readAudioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            onScanLocalAudio()
        }
    }

    val completedDownloads = remember(downloadsState) {
        downloadsState.values
            .filter { it.status == TrackDownloadStatus.COMPLETED.name }
            .sortedWith(
                compareByDescending<DownloadEntity> { it.isPinned }
                    .thenByDescending { it.lastPlayedAtMs }
                    .thenByDescending { it.updatedAtMs }
            )
    }
    val offlineTracks = remember(completedDownloads) {
        completedDownloads.map { it.toOfflineTrack() }
    }
    val allCombined = remember(likedTracks, localAudioTracks, playlists, offlineTracks) {
        (likedTracks + localAudioTracks + offlineTracks + playlists.flatMap { it.tracks }).distinctBy { it.id }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshingPlaylists,
        onRefresh = onPullToRefresh,
        modifier = modifier
            .fillMaxSize()
            .testTag("library_pull_to_refresh")
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topOverlayPadding, bottom = bottomContentPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (hasIntegratedTopHeader) Modifier else Modifier.statusBarsPadding())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.libraryTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onOpenStudio)
                            .testTag("library_studio_button")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = strings.studioTitle,
                                tint = NoctyPalette.AuroraViolet
                            )
                        }
                    }
                    LiquidGlassSurface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { audioPicker.launch(arrayOf("audio/*")) }
                            .testTag("library_import_audio_button")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = strings.importLocalAudio, tint = colors.textPrimary)
                        }
                    }
                    LiquidGlassSurface(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { showCreatePlaylistDialog = true }
                            .testTag("library_create_playlist_button")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.createPlaylist, tint = colors.textPrimary)
                        }
                    }
                }
            }

            // Filter Pills (`All` | `Playlists` | `Liked Songs` | `Local Audio`)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    LibraryFilter.ALL to strings.filterAll,
                    LibraryFilter.PLAYLISTS to strings.filterPlaylists,
                    LibraryFilter.LIKED to strings.filterLiked,
                    LibraryFilter.OFFLINE to (if (isIndonesian) "Lagu Offline" else "Offline"),
                    LibraryFilter.LOCAL_AUDIO to strings.filterLocalAudio
                )
                items(filters) { (filter, label) ->
                    val selected = activeFilter == filter
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevated = selected,
                        accentBorderColor = if (selected) NoctyPalette.LimeVolt else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectFilter(filter) }
                            .testTag("library_filter_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Quick Import Strip: Zero-Paste Spotify, YouTube Music, Link Importer, & Backup JSON
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    LibraryImportPillCard(
                        icon = Icons.Rounded.GraphicEq,
                        iconResId = R.drawable.ic_spotify_squircle,
                        title = "Spotify",
                        subtitle = if (spotifyConnection.isConnected) {
                            "${spotifyConnection.playlists.size} playlist"
                        } else if (isIndonesian) "Sync Akun" else "Connect Account",
                        accent = Color(0xFF1DB954),
                        connected = spotifyConnection.isConnected,
                        onClick = { onOpenServiceImportSheet(ConnectedMusicService.SPOTIFY) },
                        testTag = "library_import_spotify"
                    )
                }
                item {
                    LibraryImportPillCard(
                        icon = Icons.Rounded.Album,
                        iconResId = R.drawable.ic_yt_music_squircle,
                        title = "YouTube Music",
                        subtitle = if (ytMusicConnection.isConnected) {
                            "${ytMusicConnection.playlists.size} playlist"
                        } else if (isIndonesian) "Sync Akun" else "Connect Account",
                        accent = Color(0xFFFF3B5C),
                        connected = ytMusicConnection.isConnected,
                        onClick = { onOpenServiceImportSheet(ConnectedMusicService.YOUTUBE_MUSIC) },
                        testTag = "library_import_ytmusic"
                    )
                }
                item {
                    LibraryImportPillCard(
                        icon = Icons.Rounded.Link,
                        title = if (isIndonesian) "Tempel Link" else "Paste Link",
                        subtitle = if (isIndonesian) "Playlist Publik" else "Public Playlist",
                        accent = Color(0xFF40C8FF),
                        connected = true,
                        onClick = { onOpenServiceImportSheet(null) },
                        testTag = "library_import_link"
                    )
                }
                item {
                    LibraryImportPillCard(
                        icon = Icons.Rounded.DataObject,
                        title = if (isIndonesian) "Backup NOCTY (.json)" else "NOCTY Backup (.json)",
                        subtitle = if (isIndonesian) "Impor instan 1 detik" else "1-sec instant import",
                        accent = Color(0xFF34C759),
                        connected = true,
                        onClick = { jsonBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        testTag = "library_import_backup_json"
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Local Audio Quick Scan & Import Card when viewing Local Audio or All
        if (activeFilter == LibraryFilter.LOCAL_AUDIO || activeFilter == LibraryFilter.ALL) {
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clickable { triggerMediaStoreScanOrFallback() }
                        .testTag("library_scan_media_store_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = colors.textPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.importLocalAudio, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "${localAudioTracks.size} MP3 / FLAC / M4A / WAV",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        if (isScanningLocalAudio) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.textPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Playlists Section
        if (isCloudAccountLoggedIn && (pendingPlaylistSyncCount > 0 || isRefreshingPlaylists)) {
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    accentBorderColor = Color(0xFF40C8FF).copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .testTag("library_cloud_sync_status_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isRefreshingPlaylists) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF40C8FF)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = Color(0xFFFFD166),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isRefreshingPlaylists) {
                                if (isIndonesian) "Menyinkronkan playlist cloud..." else "Syncing cloud playlists..."
                            } else {
                                if (isIndonesian) {
                                    "Menunggu sinkronisasi ($pendingPlaylistSyncCount)"
                                } else {
                                    "Pending cloud sync ($pendingPlaylistSyncCount)"
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isRefreshingPlaylists && pendingPlaylistSyncCount > 0) {
                            TextButton(
                                onClick = onSyncPlaylistsNow,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("library_sync_now_button")
                            ) {
                                Text(
                                    text = if (isIndonesian) "Sinkronkan" else "Sync",
                                    color = Color(0xFF40C8FF),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        if ((activeFilter == LibraryFilter.ALL || activeFilter == LibraryFilter.PLAYLISTS) && playlists.isNotEmpty()) {
            item {
                Text(
                    text = strings.filterPlaylists,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
            items(playlists, key = { it.id }) { pl ->
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                        .clickable { selectedPlaylistForDetail = pl }
                        .testTag("library_playlist_card_${pl.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaylistCollageCover(
                            tracks = pl.tracks,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val platformBadge = when (pl.sourcePlatform) {
                                ConnectedMusicService.SPOTIFY.code -> "Spotify"
                                ConnectedMusicService.YOUTUBE_MUSIC.code -> "YT Music"
                                else -> null
                            }
                            Text(
                                text = buildString {
                                    append(if (isIndonesian) "${pl.tracks.size} lagu" else "${pl.tracks.size} songs")
                                    if (platformBadge != null) {
                                        append(" • $platformBadge")
                                        if (pl.keepSynced) append(" • Auto")
                                    } else {
                                        append(if (isIndonesian) " • Ketuk untuk lihat" else " • Tap to view")
                                    }
                                    if (pl.pendingSync) {
                                        append(if (isIndonesian) " • Menunggu sync" else " • Pending sync")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pl.pendingSync) Color(0xFFFFD166) else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!pl.sourcePlaylistId.isNullOrBlank() && !pl.sourcePlatform.isNullOrBlank()) {
                            val syncAccent = if (pl.sourcePlatform == ConnectedMusicService.SPOTIFY.code) {
                                Color(0xFF1DB954)
                            } else {
                                Color(0xFFFF3B5C)
                            }
                            IconButton(
                                onClick = { onResyncPlaylist(pl) },
                                enabled = resyncingPlaylistId != pl.id,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("library_playlist_resync_${pl.id}")
                            ) {
                                if (resyncingPlaylistId == pl.id) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = syncAccent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = if (isIndonesian) "Sync Ulang playlist" else "Resync playlist",
                                        tint = syncAccent
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { playlistForExport = pl },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_playlist_export_${pl.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = if (isIndonesian) "Ekspor playlist" else "Export playlist",
                                tint = Color(0xFF40C8FF)
                            )
                        }
                        IconButton(
                            onClick = {
                                pl.tracks.firstOrNull()?.let { first -> onPlayTrack(first, pl.tracks) }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("library_playlist_play_${pl.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play playlist", tint = colors.textPrimary)
                        }
                    }
                }
            }
        }

        // Track list according to active filter
        val displayTracks = when (activeFilter) {
            LibraryFilter.ALL -> allCombined
            LibraryFilter.LIKED -> likedTracks
            LibraryFilter.OFFLINE -> offlineTracks
            LibraryFilter.LOCAL_AUDIO -> localAudioTracks
            LibraryFilter.PLAYLISTS -> emptyList()
        }

        if (activeFilter == LibraryFilter.OFFLINE) {
            if (completedDownloads.isEmpty()) {
                item {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = if (isIndonesian) {
                                "Belum ada lagu offline. Unduh lagu favorit untuk diputar tanpa internet dan dikunci (Pin) agar tidak terhapus otomatis."
                            } else {
                                "No offline downloads yet. Download songs to play offline and pin them against auto-evict."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(completedDownloads, key = { "offline_${it.trackId}" }) { entity ->
                    val track = entity.toOfflineTrack()
                    val isCurrent = track.id == currentTrackId
                    val itemBytes = entity.localFilePath
                        ?.let { java.io.File(it).takeIf { f -> f.exists() }?.length() }
                        ?: entity.fileSizeBytes
                    val sizeMbLabel = "%.1f MB".format(itemBytes / (1024.0 * 1024.0))
                    val metaLine = buildString {
                        append(track.artist)
                        if (entity.codecLabel.isNotBlank()) {
                            append(" • ${entity.codecLabel}")
                            if (entity.bitrateKbps > 0) append(" ${entity.bitrateKbps} kbps")
                        }
                        append(" • $sizeMbLabel")
                    }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        accentBorderColor = when {
                            isCurrent -> NoctyPalette.LimeVolt
                            entity.isPinned -> NoctyPalette.LimeVolt.copy(alpha = 0.45f)
                            else -> null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .clickable { onPlayTrack(track, offlineTracks) }
                            .testTag("library_offline_track_${entity.trackId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoctyCoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) NoctyPalette.LimeVolt else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onToggleDownloadPinned(entity.trackId) },
                                modifier = Modifier.testTag("library_offline_pin_${entity.trackId}")
                            ) {
                                Icon(
                                    imageVector = if (entity.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (entity.isPinned) {
                                        if (isIndonesian) "Lepas Kunci Offline" else "Unpin Offline Track"
                                    } else {
                                        if (isIndonesian) "Pin / Kunci Offline" else "Pin / Lock Offline"
                                    },
                                    tint = if (entity.isPinned) NoctyPalette.LimeVolt else colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDeleteDownload(entity.trackId) },
                                modifier = Modifier.testTag("library_offline_delete_${entity.trackId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = if (isIndonesian) "Hapus Unduhan Offline" else "Delete Offline Download",
                                    tint = NoctyPalette.ErrorRose
                                )
                            }
                        }
                    }
                }
            }
        } else if (displayTracks.isEmpty() && (activeFilter != LibraryFilter.PLAYLISTS || playlists.isEmpty())) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = strings.emptyLibraryHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(displayTracks, key = { "${activeFilter.name}_${it.id}" }) { track ->
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                    TrackListRow(
                        track = track,
                        rank = null,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        onPlay = { onPlayTrack(track, displayTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onOpenArtist = { onOpenArtist(track.artist) }
                    )
                }
            }
        }
    }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistGlassSheet(
            onDismiss = { showCreatePlaylistDialog = false },
            onSave = { name ->
                onCreatePlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }

    selectedPlaylistForDetail?.let { detailPlaylist ->
        val livePlaylist = playlists.firstOrNull { it.id == detailPlaylist.id } ?: detailPlaylist
        PlaylistDetailModalSheet(
            playlist = livePlaylist,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onPlayTrack = onPlayTrack,
            onOpenExportSheet = { target ->
                playlistForExport = target
            },
            onDismiss = { selectedPlaylistForDetail = null },
            isResyncing = resyncingPlaylistId == livePlaylist.id,
            onResyncPlaylist = onResyncPlaylist,
            onToggleKeepSynced = { enabled ->
                onToggleKeepSynced(livePlaylist.id, enabled)
            },
            onRenamePlaylist = { pl, newName ->
                onRenamePlaylist(pl.id, newName)
            },
            onDeletePlaylist = { pl ->
                onDeletePlaylist(pl.id)
                selectedPlaylistForDetail = null
            },
            onRemoveTrack = { track ->
                onRemoveTrackFromPlaylist(livePlaylist.id, track.id)
            }
        )
    }

    playlistForExport?.let { exportTarget ->
        PlaylistExportBottomSheet(
            playlist = exportTarget,
            onDismiss = { playlistForExport = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePlaylistGlassSheet(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    var name by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.createPlaylist,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(strings.playlistNameHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(strings.cancel) }
                Button(
                    onClick = { if (name.isNotBlank()) onSave(name) },
                    enabled = name.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(strings.save) }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistProfileDialog(
    artistData: ArtistProfileData,
    isLoading: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF2141418) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NoctyCoverArt(
                    coverUrl = artistData.artworkUrl,
                    contentDescription = artistData.artistName,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artistData.artistName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.artistProfileTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accent)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (artistData.albums.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(artistData.albums) { album ->
                                    LiquidGlassSurface(shape = CircleShape) {
                                        Text(
                                            text = album,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            text = strings.topTracksByArtist,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(artistData.topTracks, key = { it.id }) { track ->
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPlayTrack(track, artistData.topTracks)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoctyCoverArt(
                                    coverUrl = track.coverUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1)
                                    Text(track.album, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.close)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun LibraryImportPillCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconResId: Int? = null,
    title: String,
    subtitle: String,
    accent: Color,
    connected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = NoctyTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xB8181A22),
        border = BorderStroke(
            0.9.dp,
            if (connected) accent.copy(alpha = 0.55f) else colors.glassBorderMid
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (iconResId != null) {
                Image(
                    painter = painterResource(id = iconResId),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(percent = 24))
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (connected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

