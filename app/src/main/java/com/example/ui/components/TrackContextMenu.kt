package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun IosTrackContextMenuOverlay(
    track: Track?,
    isFavorite: Boolean,
    playlists: List<UserPlaylist>,
    hazeState: HazeState? = null,
    onDismiss: () -> Unit,
    onPlayNow: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onAddToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNoctyStrings.current
    val isIndonesian = strings.language == NoctyLanguage.INDONESIAN
    var showPlaylistPickerFor by remember(track?.id) { mutableStateOf<Track?>(null) }

    if (track != null) {
        BackHandler {
            if (showPlaylistPickerFor != null) {
                showPlaylistPickerFor = null
            } else {
                onDismiss()
            }
        }
    }

    AnimatedVisibility(
        visible = track != null,
        enter = fadeIn(
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + scaleIn(
            initialScale = 0.93f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.95f)
    ) {
        val activeTrack = track ?: return@AnimatedVisibility
        val perfFlags = NoctyTheme.performanceFlags
        val menuShape = RoundedCornerShape(22.dp)
        val previewShape = RoundedCornerShape(20.dp)

        val glassBackdrop = if (hazeState != null && perfFlags.hazeGlass) {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xD414161D),
                    tint = HazeTint(Color(0xDE161922)),
                    blurRadius = 26.dp,
                    noiseFactor = 0.04f
                )
            )
        } else {
            Modifier.background(Color(0xEE151821))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .testTag("track_context_menu_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Lifted iOS-style track preview card
                Surface(
                    shape = previewShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("track_context_preview_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(previewShape)
                            .then(glassBackdrop)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.10f),
                                        Color.Black.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NoctyCoverArt(
                            coverUrl = activeTrack.coverUrl,
                            contentDescription = activeTrack.title,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeTrack.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeTrack.durationMs > 0L && activeTrack.durationMs != 205_000L) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatDurationMs(activeTrack.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.54f)
                                )
                            }
                        }
                    }
                }

                // iOS-style Frosted Dark Glass Context Menu Actions
                Surface(
                    shape = menuShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .testTag("track_context_menu_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(menuShape)
                            .then(glassBackdrop)
                            .verticalScroll(rememberScrollState())
                    ) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.PlayArrow,
                            label = if (isIndonesian) "Putar Sekarang" else "Play Now",
                            accentTint = NoctyPalette.CyanPrism,
                            testTag = "context_action_play_now",
                            showDivider = true,
                            onClick = {
                                onPlayNow(activeTrack)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            label = if (isIndonesian) "Putar Setelah Ini" else "Play Next",
                            testTag = "context_action_play_next",
                            showDivider = true,
                            onClick = {
                                onPlayNext(activeTrack)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = if (isIndonesian) "Tambahkan ke Antrean" else "Add to Queue",
                            testTag = "context_action_add_to_queue",
                            showDivider = true,
                            onClick = {
                                onAddToQueue(activeTrack)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = when {
                                isFavorite && isIndonesian -> "Hapus dari Disukai"
                                isFavorite -> "Remove from Liked"
                                isIndonesian -> "Simpan ke Disukai"
                                else -> "Save to Liked"
                            },
                            accentTint = if (isFavorite) NoctyPalette.PinkRefractive else Color.White,
                            testTag = "context_action_toggle_favorite",
                            showDivider = true,
                            onClick = {
                                onToggleFavorite(activeTrack)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.Rounded.DownloadForOffline,
                            label = if (isIndonesian) "Download Offline" else "Download Offline",
                            testTag = "context_action_download_offline",
                            showDivider = true,
                            onClick = {
                                onDownloadOffline(activeTrack)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = if (isIndonesian) "Simpan ke Playlist" else "Save to Playlist",
                            testTag = "context_action_save_to_playlist",
                            showDivider = true,
                            onClick = {
                                showPlaylistPickerFor = activeTrack
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Person,
                            label = if (isIndonesian) "Buka Artis" else "Open Artist",
                            testTag = "context_action_open_artist",
                            showDivider = true,
                            onClick = {
                                onOpenArtist(activeTrack.artist)
                                onDismiss()
                            }
                        )
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Share,
                            label = if (isIndonesian) "Bagikan" else "Share",
                            testTag = "context_action_share",
                            showDivider = false,
                            onClick = {
                                shareTrackExternally(context, activeTrack, isIndonesian)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    val pickerTrack = showPlaylistPickerFor
    if (pickerTrack != null) {
        TrackPlaylistPickerDialog(
            track = pickerTrack,
            playlists = playlists,
            isIndonesian = isIndonesian,
            onSelectPlaylist = { playlistId ->
                onAddToPlaylist(playlistId, pickerTrack)
                showPlaylistPickerFor = null
                onDismiss()
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistWithTrack(name, pickerTrack)
                showPlaylistPickerFor = null
                onDismiss()
            },
            onDismiss = { showPlaylistPickerFor = null }
        )
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: ImageVector,
    label: String,
    accentTint: Color = Color.White,
    testTag: String,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 50.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentTint.copy(alpha = 0.92f),
                modifier = Modifier.size(20.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}

@Composable
private fun TrackPlaylistPickerDialog(
    track: Track,
    playlists: List<UserPlaylist>,
    isIndonesian: Boolean,
    onSelectPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newPlaylistName by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = shape,
            color = Color(0xF5151822),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .testTag("track_playlist_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIndonesian) "Simpan ke Playlist" else "Save to Playlist",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${track.title} • ${track.artist}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isIndonesian) "Tutup" else "Close",
                            tint = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = {
                            Text(
                                text = if (isIndonesian) "Nama playlist baru..." else "New playlist name...",
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NoctyPalette.CyanPrism,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newPlaylistName.trim()
                            if (clean.isNotEmpty()) {
                                onCreatePlaylist(clean)
                            }
                        },
                        enabled = newPlaylistName.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isIndonesian) "Buat Playlist" else "Create Playlist",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (playlists.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        playlists.forEach { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { onSelectPlaylist(playlist.id) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${playlist.tracks.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isIndonesian) {
                            "Belum ada playlist. Buat playlist baru di atas untuk langsung menyimpan lagu ini."
                        } else {
                            "No playlists yet. Create one above to save this track."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = if (isIndonesian) "Batal" else "Cancel",
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

private fun shareTrackExternally(
    context: Context,
    track: Track,
    isIndonesian: Boolean
) {
    val shareLink = track.videoId
        ?.takeIf { it.isNotBlank() }
        ?.let { "https://music.youtube.com/watch?v=$it" }
        ?: track.streamUrl?.takeIf { it.startsWith("http") }
    val shareText = buildString {
        append("${track.title} — ${track.artist}")
        if (!shareLink.isNullOrBlank()) {
            append("\n$shareLink")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, track.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooserTitle = if (isIndonesian) "Bagikan Lagu" else "Share Track"
    runCatching {
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
