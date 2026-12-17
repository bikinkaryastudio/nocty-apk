package com.example.ui.screens

import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.ConnectedMusicService
import com.example.data.model.PlaylistImportProgress
import com.example.data.model.ServiceConnectionState
import com.example.data.model.ServicePlaylist
import com.example.data.model.Track
import com.example.data.model.UnmatchedSyncTrack
import com.example.data.model.UserPlaylist
import com.example.data.remote.SpotifyImportManager
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import kotlinx.coroutines.launch

@Composable
fun ServiceConnectionPairCards(
    spotifyConnection: ServiceConnectionState,
    ytMusicConnection: ServiceConnectionState,
    onRequestLogin: (ConnectedMusicService) -> Unit,
    onManageService: (ConnectedMusicService) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ServiceMiniGlassCard(
            service = ConnectedMusicService.SPOTIFY,
            state = spotifyConnection,
            accentColor = Color(0xFF1DB954),
            isIndonesian = isIndo,
            onClick = {
                if (spotifyConnection.isConnected) {
                    onManageService(ConnectedMusicService.SPOTIFY)
                } else {
                    onRequestLogin(ConnectedMusicService.SPOTIFY)
                }
            },
            modifier = Modifier
                .weight(1f)
                .testTag("service_card_spotify")
        )
        ServiceMiniGlassCard(
            service = ConnectedMusicService.YOUTUBE_MUSIC,
            state = ytMusicConnection,
            accentColor = Color(0xFFFF3B5C),
            isIndonesian = isIndo,
            onClick = {
                if (ytMusicConnection.isConnected) {
                    onManageService(ConnectedMusicService.YOUTUBE_MUSIC)
                } else {
                    onRequestLogin(ConnectedMusicService.YOUTUBE_MUSIC)
                }
            },
            modifier = Modifier
                .weight(1f)
                .testTag("service_card_ytmusic")
        )
    }
}

@Composable
private fun ServiceMiniGlassCard(
    service: ConnectedMusicService,
    state: ServiceConnectionState,
    accentColor: Color,
    isIndonesian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xBD171922),
        border = BorderStroke(
            width = 1.dp,
            color = if (state.isConnected) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(42.dp)) {
                    if (state.isConnected && !state.avatarUrl.isNullOrBlank()) {
                        coil3.compose.AsyncImage(
                            model = state.avatarUrl,
                            contentDescription = state.accountLabel.ifBlank { service.title },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(percent = 24))
                        )
                        Image(
                            painter = painterResource(
                                id = if (service == ConnectedMusicService.SPOTIFY) {
                                    R.drawable.ic_spotify_squircle
                                } else {
                                    R.drawable.ic_yt_music_squircle
                                }
                            ),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(percent = 28))
                        )
                    } else {
                        Image(
                            painter = painterResource(
                                id = if (service == ConnectedMusicService.SPOTIFY) {
                                    R.drawable.ic_spotify_squircle
                                } else {
                                    R.drawable.ic_yt_music_squircle
                                }
                            ),
                            contentDescription = service.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(percent = 24))
                        )
                    }
                }
                if (state.isConnected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Connected",
                        tint = Color(0xFF34C759),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.isConnected) {
                        state.accountLabel.ifBlank { if (isIndonesian) "Tersambung" else "Connected" }
                    } else {
                        if (isIndonesian) "Sync playlist otomatis" else "Auto-sync playlists"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = if (state.isConnected) Color.White.copy(alpha = 0.10f) else accentColor.copy(alpha = 0.20f),
                border = BorderStroke(
                    0.8.dp,
                    if (state.isConnected) Color.White.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.55f)
                )
            ) {
                Text(
                    text = if (state.isConnected) {
                        if (isIndonesian) "Kelola >" else "Manage >"
                    } else {
                        if (isIndonesian) "Hubungkan" else "Connect"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

fun createGoogleAccountPickerIntent(): Intent =
    AccountManager.newChooseAccountIntent(
        null,
        null,
        arrayOf("com.google"),
        null,
        null,
        null,
        null
    )

fun openSpotifyAppToCopyLink(context: Context) {
    val launchIntent = runCatching {
        context.packageManager.getLaunchIntentForPackage(SpotifyImportManager.SPOTIFY_PACKAGE_NAME)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    }.getOrNull()
    if (launchIntent != null) {
        val opened = runCatching { context.startActivity(launchIntent) }.isSuccess
        if (opened) return
    }
    launchCustomTabUri(context, Uri.parse("https://open.spotify.com/"))
}

fun launchSpotifyAuthFlow(
    context: Context,
    onShowInstantLinkSyncGuide: () -> Unit
) {
    onShowInstantLinkSyncGuide()
}

fun launchYtMusicCustomTab(context: Context, chosenEmail: String? = null) {
    val cleanEmail = chosenEmail?.trim().orEmpty()
    val targetUri = if (cleanEmail.isNotBlank()) {
        Uri.parse("https://accounts.google.com/AccountChooser").buildUpon()
            .appendQueryParameter("Email", cleanEmail)
            .appendQueryParameter("continue", "https://music.youtube.com/")
            .build()
    } else {
        Uri.parse("https://music.youtube.com")
    }
    launchCustomTabUri(context, targetUri)
}

fun launchServiceAuthFlow(
    context: Context,
    service: ConnectedMusicService,
    onRequestGoogleAccountPicker: () -> Unit = {},
    onShowSpotifyInstantSyncGuide: () -> Unit = {},
    onOpenSpotifyLogin: (() -> Unit)? = null
) {
    when (service) {
        ConnectedMusicService.SPOTIFY -> {
            if (onOpenSpotifyLogin != null) {
                onOpenSpotifyLogin()
            } else {
                onShowSpotifyInstantSyncGuide()
            }
        }
        ConnectedMusicService.YOUTUBE_MUSIC -> onRequestGoogleAccountPicker()
    }
}

fun launchServiceCustomTab(context: Context, service: ConnectedMusicService) {
    when (service) {
        ConnectedMusicService.SPOTIFY -> openSpotifyAppToCopyLink(context)
        ConnectedMusicService.YOUTUBE_MUSIC -> launchYtMusicCustomTab(context, null)
    }
}

private fun launchCustomTabUri(context: Context, uri: Uri) {
    val darkColorScheme = CustomTabColorSchemeParams.Builder()
        .setToolbarColor(0xFF101218.toInt())
        .setSecondaryToolbarColor(0xFF101218.toInt())
        .setNavigationBarColor(0xFF0E1016.toInt())
        .build()

    val customTabsIntent = CustomTabsIntent.Builder()
        .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
        .setDefaultColorSchemeParams(darkColorScheme)
        .setShowTitle(true)
        .setUrlBarHidingEnabled(true)
        .build()

    runCatching {
        customTabsIntent.launchUrl(context, uri)
    }.onFailure {
        runCatching {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}

@Composable
fun ServiceManageDialog(
    state: ServiceConnectionState,
    isHardwareVaultReady: Boolean,
    onOpenPlaylists: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
    onResync: () -> Unit = {}
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xEE181A22),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!state.avatarUrl.isNullOrBlank()) {
                            coil3.compose.AsyncImage(
                                model = state.avatarUrl,
                                contentDescription = state.accountLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = state.service.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF34C759), modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = if (isHardwareVaultReady) {
                                    if (isIndo) "Sesi Terenkripsi Android Keystore (AES-256)" else "Encrypted via Android Keystore (AES-256)"
                                } else {
                                    if (isIndo) "Sesi Lokal Aman" else "Local Secure Session"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = state.accountLabel.ifBlank { state.service.title } +
                                    " • ${state.playlists.size} playlist",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenPlaylists()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isIndo) "Pilih & Sinkronkan Playlist" else "Select & Sync Playlists")
                }

                OutlinedButton(
                    onClick = {
                        onResync()
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF40C8FF).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_manage_resync_btn")
                ) {
                    Text(
                        text = if (isIndo) "Sinkronkan Sekarang" else "Resync Now",
                        color = Color(0xFF40C8FF)
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDisconnect()
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NoctyPalette.ErrorRose.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isIndo) "Putuskan Koneksi" else "Disconnect",
                        color = NoctyPalette.ErrorRose
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceImportBottomSheet(
    title: String,
    initialService: ConnectedMusicService?,
    serviceConnection: ServiceConnectionState?,
    importProgress: PlaylistImportProgress,
    onRequestLogin: (ConnectedMusicService) -> Unit,
    onSelectServicePlaylist: (ServicePlaylist) -> Unit,
    onSubmitPlaylistLink: (String) -> Unit,
    onPlayMatched: (List<Track>) -> Unit,
    onSavePlaylistToLibrary: (String, List<Track>) -> Unit,
    onClearProgress: () -> Unit,
    onDismiss: () -> Unit,
    onImportBackupJson: (String) -> Unit = {},
    instantLinkGuideActive: Boolean = false,
    onResyncService: (ConnectedMusicService) -> Unit = {},
    spotifyConnection: ServiceConnectionState? = null,
    ytMusicConnection: ServiceConnectionState? = null,
    userPlaylists: List<UserPlaylist> = emptyList(),
    onSyncSelectedPlaylists: (service: ConnectedMusicService, playlists: List<ServicePlaylist>, keepSynced: Boolean) -> Unit = { _, _, _ -> },
    onSearchManualMatch: suspend (String) -> List<Track> = { emptyList() },
    onResolveUnmatchedTrack: (UnmatchedSyncTrack, Track) -> Unit = { _, _ -> },
    onOpenLibraryPlaylists: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = NoctyTheme.colors
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPlatform by remember(initialService) {
        mutableStateOf(initialService ?: ConnectedMusicService.SPOTIFY)
    }
    var showManualLinkDialog by remember(instantLinkGuideActive) {
        mutableStateOf(instantLinkGuideActive && initialService == null)
    }
    var rematchTarget by remember { mutableStateOf<UnmatchedSyncTrack?>(null) }

    val activeConnection = remember(selectedPlatform, serviceConnection, spotifyConnection, ytMusicConnection) {
        when (selectedPlatform) {
            ConnectedMusicService.SPOTIFY ->
                spotifyConnection ?: serviceConnection?.takeIf { it.service == ConnectedMusicService.SPOTIFY }
            ConnectedMusicService.YOUTUBE_MUSIC ->
                ytMusicConnection ?: serviceConnection?.takeIf { it.service == ConnectedMusicService.YOUTUBE_MUSIC }
        }
    }

    var selectedPlaylistIds by remember(selectedPlatform, activeConnection?.playlists) {
        mutableStateOf(emptySet<String>())
    }
    var keepSyncedEnabled by remember { mutableStateOf(true) }

    val syncedSourceKeySet = remember(userPlaylists) {
        userPlaylists.mapNotNull { pl ->
            val srcId = pl.sourcePlaylistId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val srcPlat = pl.sourcePlatform?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            "$srcPlat:$srcId"
        }.toSet()
    }

    val spotifyGreen = Color(0xFF1DB954)
    val ytRed = Color(0xFFFF3B5C)
    val activeAccent = if (selectedPlatform == ConnectedMusicService.SPOTIFY) spotifyGreen else ytRed

    ModalBottomSheet(
        onDismissRequest = {
            onClearProgress()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xF512141B),
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header with subtle corner "Tempel Link" secondary button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndo) "Sinkronisasi Playlist" else title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isIndo) "Pilih playlist langsung tanpa copy-paste link" else "Select playlists directly without copy-pasting links",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = { showManualLinkDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("service_manual_link_corner_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = Color(0xFF40C8FF),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isIndo) "Tempel Link" else "Paste Link",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF40C8FF),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    IconButton(
                        onClick = {
                            onClearProgress()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("service_import_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            // Platform Selector Tabs: Spotify | YouTube Music
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlatformSelectorChip(
                    service = ConnectedMusicService.SPOTIFY,
                    selected = selectedPlatform == ConnectedMusicService.SPOTIFY,
                    isConnected = spotifyConnection?.isConnected == true ||
                        (serviceConnection?.service == ConnectedMusicService.SPOTIFY && serviceConnection.isConnected),
                    accent = spotifyGreen,
                    onClick = { selectedPlatform = ConnectedMusicService.SPOTIFY },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sync_platform_tab_spotify")
                )
                PlatformSelectorChip(
                    service = ConnectedMusicService.YOUTUBE_MUSIC,
                    selected = selectedPlatform == ConnectedMusicService.YOUTUBE_MUSIC,
                    isConnected = ytMusicConnection?.isConnected == true ||
                        (serviceConnection?.service == ConnectedMusicService.YOUTUBE_MUSIC && serviceConnection.isConnected),
                    accent = ytRed,
                    onClick = { selectedPlatform = ConnectedMusicService.YOUTUBE_MUSIC },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sync_platform_tab_ytmusic")
                )
            }

            // Live Progress / Error / Unmatched Results Card
            if (importProgress.isImporting ||
                importProgress.previewTracks.isNotEmpty() ||
                importProgress.unmatchedTracks.isNotEmpty() ||
                !importProgress.errorMessage.isNullOrBlank()
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    accentBorderColor = activeAccent.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!importProgress.errorMessage.isNullOrBlank()) {
                            Text(
                                text = importProgress.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = NoctyPalette.ErrorRose
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = importProgress.title.ifBlank { selectedPlatform.title },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (importProgress.totalPlaylistsCount > 1) {
                                    Text(
                                        text = "${importProgress.syncedPlaylistsCount}/${importProgress.totalPlaylistsCount}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = activeAccent
                                    )
                                }
                            }
                            val progressFraction = if (importProgress.totalCount > 0) {
                                importProgress.matchedCount.toFloat() / importProgress.totalCount.toFloat()
                            } else 0f
                            val progressText = importProgress.statusMessage.ifBlank {
                                if (isIndo) {
                                    "Menyinkronkan ${importProgress.matchedCount} / ${importProgress.totalCount} lagu..."
                                } else {
                                    "Syncing ${importProgress.matchedCount} / ${importProgress.totalCount} tracks..."
                                }
                            }
                            Text(
                                text = progressText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF40C8FF)
                            )
                            if (importProgress.isImporting && importProgress.totalCount <= 0) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = activeAccent,
                                    trackColor = Color.White.copy(alpha = 0.14f)
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { progressFraction.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = Color(0xFF34C759),
                                    trackColor = Color.White.copy(alpha = 0.14f)
                                )
                            }

                            if (!importProgress.isImporting && importProgress.previewTracks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onPlayMatched(importProgress.previewTracks)
                                            onDismiss()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("imported_playlist_play_btn")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isIndo) "Putar" else "Play")
                                    }
                                    if (importProgress.lastSyncedUserPlaylistId.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                onSavePlaylistToLibrary(
                                                    importProgress.title.ifBlank { "Imported Playlist" },
                                                    importProgress.previewTracks
                                                )
                                                onDismiss()
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("imported_playlist_save_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isIndo) "Simpan" else "Save")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                onOpenLibraryPlaylists()
                                                onDismiss()
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("imported_playlist_open_library_btn")
                                        ) {
                                            Text(if (isIndo) "Buka Koleksi" else "Open Library", color = Color.White)
                                        }
                                    }
                                }
                            }

                            // Unmatched Tracks + Manual Rematch Fallback
                            if (importProgress.unmatchedTracks.isNotEmpty() && !importProgress.isImporting) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0x22FF9F0A),
                                    border = BorderStroke(0.9.dp, Color(0xFFFF9F0A).copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = Color(0xFFFFB84D),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isIndo) {
                                                    "${importProgress.unmatchedTracks.size} lagu tidak cocok otomatis"
                                                } else {
                                                    "${importProgress.unmatchedTracks.size} tracks failed auto-match"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFFFD180)
                                            )
                                        }
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 140.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(importProgress.unmatchedTracks, key = { it.id }) { failed ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = failed.sourceTitle,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = failed.sourceArtist,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    TextButton(
                                                        onClick = { rematchTarget = failed },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("rematch_manual_${failed.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Search,
                                                            contentDescription = null,
                                                            tint = Color(0xFF40C8FF),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = if (isIndo) "Cari Ulang Manual" else "Manual Search",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF40C8FF),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main Section: Either Zero-Paste Connect Card OR Connected Multi-Select Playlist Auto-List
            if (activeConnection == null || !activeConnection.isConnected) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentBorderColor = activeAccent.copy(alpha = 0.50f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                        R.drawable.ic_spotify_squircle
                                    } else {
                                        R.drawable.ic_yt_music_squircle
                                    }
                                ),
                                contentDescription = selectedPlatform.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(percent = 24))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                        if (isIndo) "Hubungkan Akun Spotify" else "Connect Spotify Account"
                                    } else {
                                        if (isIndo) "Hubungkan YouTube Music" else "Connect YouTube Music"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                        if (isIndo) {
                                            "Login sekali untuk memuat seluruh playlist pribadi, kolaboratif, & Lagu yang Disukai otomatis."
                                        } else {
                                            "Sign in once to auto-load all your personal, collaborative & Liked playlists."
                                        }
                                    } else {
                                        if (isIndo) {
                                            "Gunakan sesi Google-mu untuk langsung menarik Lagu yang Disukai & playlist privat."
                                        } else {
                                            "Use your Google session to immediately fetch Liked Music & private playlists."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Button(
                            onClick = { onRequestLogin(selectedPlatform) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = if (selectedPlatform == ConnectedMusicService.SPOTIFY) Color(0xFF07130B) else Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag(
                                    if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                        "connect_spotify_zero_paste_btn"
                                    } else {
                                        "connect_ytmusic_zero_paste_btn"
                                    }
                                )
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                    if (isIndo) "Hubungkan Akun Spotify" else "Connect Spotify Account"
                                } else {
                                    if (isIndo) "Hubungkan Akun Google / YT Music" else "Connect Google / YT Music"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                // Connected Account Banner
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    accentBorderColor = activeAccent.copy(alpha = 0.50f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_connected_profile_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!activeConnection.avatarUrl.isNullOrBlank()) {
                            coil3.compose.AsyncImage(
                                model = activeConnection.avatarUrl,
                                contentDescription = activeConnection.accountLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(
                                    id = if (selectedPlatform == ConnectedMusicService.SPOTIFY) {
                                        R.drawable.ic_spotify_squircle
                                    } else {
                                        R.drawable.ic_yt_music_squircle
                                    }
                                ),
                                contentDescription = selectedPlatform.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(percent = 24))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeConnection.accountLabel.ifBlank { selectedPlatform.title },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isIndo) {
                                    "${activeConnection.playlists.size} playlist ditemukan • ${selectedPlatform.title}"
                                } else {
                                    "${activeConnection.playlists.size} playlists found • ${selectedPlatform.title}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34C759),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onResyncService(selectedPlatform) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("service_sheet_resync_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = if (isIndo) "Muat Ulang Playlist" else "Refresh Playlists",
                                tint = Color(0xFF40C8FF)
                            )
                        }
                        TextButton(
                            onClick = { onRequestLogin(selectedPlatform) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = if (isIndo) "Ganti" else "Switch",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                // Auto-List Header + Pilih Semua / Batal
                val allSelected = activeConnection.playlists.isNotEmpty() &&
                    selectedPlaylistIds.size == activeConnection.playlists.size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndo) {
                            "Pilih Playlist (${activeConnection.playlists.size})"
                        } else {
                            "Select Playlists (${activeConnection.playlists.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (activeConnection.playlists.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                selectedPlaylistIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    activeConnection.playlists.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_select_all_playlists_btn")
                        ) {
                            Text(
                                text = if (allSelected) {
                                    if (isIndo) "Batal Pilih" else "Deselect All"
                                } else {
                                    if (isIndo) "Pilih Semua" else "Select All"
                                },
                                color = activeAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (activeConnection.playlists.isEmpty()) {
                    LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isIndo) {
                                    "Belum ada playlist yang termuat dari akun ini. Ketuk muat ulang atau hubungkan ulang akun."
                                } else {
                                    "No playlists loaded yet from this account. Tap refresh or reconnect."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            OutlinedButton(
                                onClick = { onResyncService(selectedPlatform) },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isIndo) "Muat Ulang Playlist" else "Reload Playlists")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        items(activeConnection.playlists, key = { it.id }) { pl ->
                            val isSelected = pl.id in selectedPlaylistIds
                            val alreadySynced = "${pl.serviceCode}:${pl.id}" in syncedSourceKeySet
                            val toggleRow = {
                                selectedPlaylistIds = if (isSelected) {
                                    selectedPlaylistIds - pl.id
                                } else {
                                    selectedPlaylistIds + pl.id
                                }
                            }
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                accentBorderColor = if (isSelected) activeAccent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleRow() }
                                    .testTag("service_playlist_select_${pl.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (pl.isLikedCollection) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF4F2BFF), Color(0xFF9C6BFF))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Favorite,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        NoctyCoverArt(
                                            coverUrl = pl.coverUrl,
                                            contentDescription = pl.name,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = activeAccent.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (selectedPlatform == ConnectedMusicService.SPOTIFY) "Spotify" else "YT Music",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = activeAccent,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            val countText = if (pl.totalTrackCount > 0) {
                                                "${pl.totalTrackCount} lagu"
                                            } else if (pl.isLikedCollection) {
                                                if (isIndo) "Koleksi Suka" else "Liked"
                                            } else {
                                                "Playlist"
                                            }
                                            Text(
                                                text = countText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                maxLines = 1
                                            )
                                            if (!pl.privacyLabel.isNullOrBlank()) {
                                                Text(
                                                    text = "• ${pl.privacyLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            if (alreadySynced) {
                                                Text(
                                                    text = if (isIndo) "• Tersinkron" else "• Synced",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF34C759),
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { toggleRow() },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = activeAccent,
                                            checkmarkColor = Color(0xFF07100A),
                                            uncheckedColor = Color.White.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }

                    // Sticky Bottom Bar: Keep Synced Toggle + Primary "Sync Playlist Terpilih (N)"
                    val selectedList = remember(activeConnection.playlists, selectedPlaylistIds) {
                        activeConnection.playlists.filter { it.id in selectedPlaylistIds }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable { keepSyncedEnabled = !keepSyncedEnabled }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndo) "Sinkronisasi Otomatis Harian" else "Daily Auto-Sync",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isIndo) {
                                        "Tambahkan lagu baru otomatis tanpa duplikasi"
                                    } else {
                                        "Auto-append new tracks without duplicates"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Switch(
                                checked = keepSyncedEnabled,
                                onCheckedChange = { keepSyncedEnabled = it },
                                modifier = Modifier.testTag("sync_keep_synced_toggle")
                            )
                        }

                        Button(
                            onClick = {
                                if (selectedList.size == 1 && !keepSyncedEnabled) {
                                    onSyncSelectedPlaylists(selectedPlatform, selectedList, false)
                                } else {
                                    onSyncSelectedPlaylists(selectedPlatform, selectedList, keepSyncedEnabled)
                                }
                            },
                            enabled = selectedList.isNotEmpty() && !importProgress.isImporting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = if (selectedPlatform == ConnectedMusicService.SPOTIFY) Color(0xFF07130B) else Color.White,
                                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                                disabledContentColor = Color.White.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("sync_selected_playlists_btn")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIndo) {
                                    if (selectedList.isEmpty()) {
                                        "Sync Playlist Terpilih"
                                    } else {
                                        "Sync Playlist Terpilih (${selectedList.size})"
                                    }
                                } else {
                                    if (selectedList.isEmpty()) {
                                        "Sync Selected Playlists"
                                    } else {
                                        "Sync Selected (${selectedList.size})"
                                    }
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManualLinkDialog) {
        ManualLinkImportDialog(
            initialPlatform = selectedPlatform,
            isBusy = importProgress.isImporting,
            onSubmitLink = { url ->
                onSubmitPlaylistLink(url)
                showManualLinkDialog = false
            },
            onImportBackupJson = { rawJson ->
                onImportBackupJson(rawJson)
                showManualLinkDialog = false
                onDismiss()
            },
            onDismiss = { showManualLinkDialog = false }
        )
    }

    rematchTarget?.let { target ->
        ManualTrackRematchDialog(
            unmatched = target,
            onSearchCandidates = onSearchManualMatch,
            onSelectTrack = { chosen ->
                onResolveUnmatchedTrack(target, chosen)
                rematchTarget = null
            },
            onDismiss = { rematchTarget = null }
        )
    }
}

@Composable
private fun PlatformSelectorChip(
    service: ConnectedMusicService,
    selected: Boolean,
    isConnected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(
                    id = if (service == ConnectedMusicService.SPOTIFY) {
                        R.drawable.ic_spotify_squircle
                    } else {
                        R.drawable.ic_yt_music_squircle
                    }
                ),
                contentDescription = service.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(percent = 26))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = service.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isConnected) {
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF34C759),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ManualLinkImportDialog(
    initialPlatform: ConnectedMusicService,
    isBusy: Boolean,
    onSubmitLink: (String) -> Unit,
    onImportBackupJson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    var linkDraft by remember { mutableStateOf("") }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { rawJson ->
                if (rawJson.isNotBlank()) {
                    onImportBackupJson(rawJson)
                }
            }.onFailure {
                Toast.makeText(context, "Gagal membaca file JSON", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF5141720),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.testTag("manual_link_import_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndo) "Tempel Link Manual" else "Paste Link Manually",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Text(
                    text = if (isIndo) {
                        "Opsional: tempel tautan playlist publik milik orang lain (Spotify atau YouTube Music)."
                    } else {
                        "Optional: paste someone else's public playlist link (Spotify or YouTube Music)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboard.getText()?.text?.trim().orEmpty()
                            if (clipText.isNotBlank()) {
                                linkDraft = clipText
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isIndo) "Clipboard kosong" else "Clipboard is empty",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("spotify_paste_clipboard_btn")
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isIndo) "Tempel" else "Paste", maxLines = 1)
                    }
                    if (initialPlatform == ConnectedMusicService.SPOTIFY) {
                        OutlinedButton(
                            onClick = { openSpotifyAppToCopyLink(context) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_spotify_copy_profile_btn")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFF1DB954))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Spotify", color = Color(0xFF1DB954), maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = linkDraft,
                    onValueChange = { linkDraft = it },
                    placeholder = {
                        Text(
                            "https://open.spotify.com/playlist/...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_link_input")
                )
                Button(
                    onClick = { onSubmitLink(linkDraft.trim()) },
                    enabled = linkDraft.isNotBlank() && !isBusy,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("playlist_link_import_submit")
                ) {
                    Text(if (isIndo) "Impor dari Tautan" else "Import from Link", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { jsonBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_import_json_backup_btn")
                ) {
                    Text(
                        text = if (isIndo) "Impor Backup NOCTY (.json)" else "Import NOCTY Backup (.json)",
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualTrackRematchDialog(
    unmatched: UnmatchedSyncTrack,
    onSearchCandidates: suspend (String) -> List<Track>,
    onSelectTrack: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val scope = rememberCoroutineScope()
    var query by remember(unmatched.id) {
        mutableStateOf("${unmatched.sourceTitle} ${unmatched.sourceArtist}".trim())
    }
    var loading by remember(unmatched.id) { mutableStateOf(true) }
    var results by remember(unmatched.id) { mutableStateOf<List<Track>>(emptyList()) }

    LaunchedEffect(unmatched.id) {
        loading = true
        results = runCatching { onSearchCandidates(query) }.getOrDefault(emptyList())
        loading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF5141720),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.testTag("manual_track_rematch_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIndo) "Cari Ulang Manual" else "Manual Track Search",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${unmatched.sourceTitle} — ${unmatched.sourceArtist}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF40C8FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(if (isIndo) "Judul & artis..." else "Title & artist...") }
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                results = runCatching { onSearchCandidates(query) }.getOrDefault(emptyList())
                                loading = false
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    }
                }

                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF40C8FF))
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = if (isIndo) {
                            "Tidak ada hasil yang cocok. Coba persingkat judul atau hapus nama fitur."
                        } else {
                            "No results found. Try shortening the title."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id + (it.videoId ?: "") }) { cand ->
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTrack(cand) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NoctyCoverArt(
                                        coverUrl = cand.coverUrl,
                                        contentDescription = cand.title,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cand.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cand.artist} • ${PlaylistExportHelper.formatDurationMmSs(cand.durationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.68f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        contentDescription = "Add to playlist",
                                        tint = Color(0xFF34C759)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
