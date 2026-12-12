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
import com.example.data.remote.SpotifyImportManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NoctyCoverArt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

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
                        if (isIndonesian) "Impor playlist & suka" else "Import playlists & likes"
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
                        if (isIndonesian) "Masuk" else "Sign In"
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

fun launchSpotifyAuthFlow(
    context: Context,
    onShowInstantLinkSyncGuide: () -> Unit
) {
    val manager = SpotifyImportManager()
    if (!manager.isOAuthPkceConfigured()) {
        onShowInstantLinkSyncGuide()
        return
    }
    val authUri = manager.buildAuthorizationUri(context)
    // If native Spotify app is installed and accepts the authorize intent directly, let it handle 1-tap approval
    if (SpotifyImportManager.isSpotifyAppInstalled(context)) {
        val nativeSpotifyIntent = Intent(Intent.ACTION_VIEW, authUri).apply {
            setPackage(SpotifyImportManager.SPOTIFY_PACKAGE_NAME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canHandleDirectly = runCatching {
            context.packageManager.queryIntentActivities(nativeSpotifyIntent, 0).isNotEmpty()
        }.getOrDefault(false)
        if (canHandleDirectly) {
            val launched = runCatching { context.startActivity(nativeSpotifyIntent) }.isSuccess
            if (launched) return
        }
    }
    launchCustomTabUri(context, authUri)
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
    onShowSpotifyInstantSyncGuide: () -> Unit = {}
) {
    when (service) {
        ConnectedMusicService.SPOTIFY -> launchSpotifyAuthFlow(context, onShowSpotifyInstantSyncGuide)
        ConnectedMusicService.YOUTUBE_MUSIC -> onRequestGoogleAccountPicker()
    }
}

fun launchServiceCustomTab(context: Context, service: ConnectedMusicService) {
    when (service) {
        ConnectedMusicService.SPOTIFY -> launchSpotifyAuthFlow(context) {}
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
    onDismiss: () -> Unit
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
                    Text(
                        text = state.service.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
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
                    Text(if (isIndo) "Buka Playlist & Impor" else "Open Playlists & Import")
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
    instantLinkGuideActive: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = NoctyTheme.colors
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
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
                    onDismiss()
                }
            }.onFailure {
                Toast.makeText(context, "Gagal membaca file JSON", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val detectedService = remember(linkDraft, initialService) {
        val lower = linkDraft.lowercase()
        when {
            lower.contains("open.spotify.com") || lower.contains("spotify.link") || lower.contains("spotify:") ->
                ConnectedMusicService.SPOTIFY
            lower.contains("music.youtube.com") || lower.contains("youtube.com") || lower.contains("youtu.be") ->
                ConnectedMusicService.YOUTUBE_MUSIC
            else -> initialService
        }
    }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (detectedService != null) {
                        Image(
                            painter = painterResource(
                                id = if (detectedService == ConnectedMusicService.SPOTIFY) {
                                    R.drawable.ic_spotify_squircle
                                } else {
                                    R.drawable.ic_yt_music_squircle
                                }
                            ),
                            contentDescription = detectedService.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(percent = 24))
                                .testTag("import_detected_service_squircle")
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    onClearProgress()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (instantLinkGuideActive || (initialService == ConnectedMusicService.SPOTIFY && !SpotifyImportManager().isOAuthPkceConfigured())) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    accentBorderColor = Color(0xFF1DB954).copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spotify_instant_link_guide_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isIndo) "Mode Sinkronisasi Link Instan Aktif" else "Instant Link Sync Mode Active",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1DB954)
                        )
                        Text(
                            text = if (isIndo) {
                                "SPOTIFY_CLIENT_ID belum disetel untuk OAuth 1-ketukan. Tempel Link Profil (open.spotify.com/user/...) atau Link Playlist (open.spotify.com/playlist/...) di bawah untuk langsung menyinkronkan semua playlist publik & 100+ lagu!"
                            } else {
                                "SPOTIFY_CLIENT_ID is not set for 1-tap OAuth. Paste your Profile Link (open.spotify.com/user/...) or Playlist Link below to sync all public playlists & 100+ tracks immediately!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }

            // Jalur Utama: Sinkronisasi Link Instan (Profil & Playlist 100+ Lagu tanpa Login)
            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                accentBorderColor = Color(0xFF40C8FF).copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (detectedService != null) {
                                Image(
                                    painter = painterResource(
                                        id = if (detectedService == ConnectedMusicService.SPOTIFY) {
                                            R.drawable.ic_spotify_squircle
                                        } else {
                                            R.drawable.ic_yt_music_squircle
                                        }
                                    ),
                                    contentDescription = detectedService.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(percent = 24))
                                )
                            } else {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF40C8FF), modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = if (isIndo) "Sinkronisasi Link Instan (Tanpa Login)" else "Instant Link Sync (No Login)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        TextButton(
                            onClick = {
                                val clipText = clipboard.getText()?.text?.trim().orEmpty()
                                if (clipText.isNotBlank()) {
                                    linkDraft = clipText
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFF40C8FF))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isIndo) "Tempel" else "Paste",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF40C8FF)
                            )
                        }
                    }

                    Text(
                        text = if (isIndo) {
                            "Tempel link Profil Spotify (open.spotify.com/user/...), Playlist Spotify (open.spotify.com/playlist/...), atau Playlist YouTube Music (music.youtube.com/playlist?list=...) untuk menarik 100+ lagu otomatis."
                        } else {
                            "Paste a Spotify Profile (open.spotify.com/user/...), Spotify Playlist, or YouTube Music Playlist link (music.youtube.com/playlist?list=...) to sync 100+ tracks automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    OutlinedTextField(
                        value = linkDraft,
                        onValueChange = { linkDraft = it },
                        placeholder = {
                            Text(
                                "open.spotify.com/user/... atau playlist/... atau music.youtube.com/playlist?list=...",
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
                        onClick = { onSubmitPlaylistLink(linkDraft.trim()) },
                        enabled = linkDraft.isNotBlank() && !importProgress.isImporting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF40C8FF), contentColor = Color(0xFF0A0D14)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_link_import_submit")
                    ) {
                        Text(
                            text = if (isIndo) "Sinkronkan Link (100+ Lagu)" else "Sync Link (100+ Tracks)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { jsonBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_import_json_backup_btn")
                    ) {
                        Text(
                            text = if (isIndo) "Impor File Backup NOCTY (.json)" else "Import NOCTY Backup File (.json)",
                            color = Color.White
                        )
                    }
                }
            }

            // Live Auto-Matcher Progress & Matched Result Actions
            if (importProgress.isImporting || importProgress.previewTracks.isNotEmpty() || !importProgress.errorMessage.isNullOrBlank()) {
                LiquidGlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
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
                            Text(
                                text = importProgress.title.ifBlank { "Playlist" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val progressFraction = if (importProgress.totalCount > 0) {
                                importProgress.matchedCount.toFloat() / importProgress.totalCount.toFloat()
                            } else 0f
                            val progressText = importProgress.statusMessage.ifBlank {
                                if (isIndo) {
                                    "Menarik daftar lagu: ${importProgress.matchedCount} / ${importProgress.totalCount} lagu"
                                } else {
                                    "Fetching tracks: ${importProgress.matchedCount} of ${importProgress.totalCount}"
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
                                    color = Color(0xFF1DB954),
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

                            if (importProgress.previewTracks.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (importProgress.previewTracks.size > 4) 180.dp else (importProgress.previewTracks.size * 44).dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(importProgress.previewTracks, key = { it.id + it.title }) { track ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            NoctyCoverArt(
                                                coverUrl = track.coverUrl,
                                                contentDescription = track.title,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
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
                                        }
                                    }
                                }
                            }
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
                                    Text(if (isIndo) "Simpan ke Koleksi" else "Save to Library")
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Direct App / Chrome Custom Tabs / Google Account Picker Shortcut
            if (initialService != null) {
                if (serviceConnection == null || !serviceConnection.isConnected) {
                    LiquidGlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (initialService) {
                                    ConnectedMusicService.SPOTIFY -> if (isIndo) {
                                        "Terhubung 1 ketukan via aplikasi Spotify atau Chrome Custom Tabs tanpa mengetik ulang sandi."
                                    } else {
                                        "1-tap connect via Spotify app or Chrome Custom Tabs without re-entering credentials."
                                    }
                                    ConnectedMusicService.YOUTUBE_MUSIC -> if (isIndo) {
                                        "Pilih akun Google bawaan HP dalam 1 ketukan, lalu sinkronkan YouTube Music melalui Chrome Custom Tabs."
                                    } else {
                                        "Choose your device's Google account in 1 tap, then sync YouTube Music via Chrome Custom Tabs."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            OutlinedButton(
                                onClick = { onRequestLogin(initialService) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("service_open_custom_tab_btn")
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (initialService) {
                                        ConnectedMusicService.SPOTIFY -> if (isIndo) "Hubungkan Spotify (1 Ketukan)" else "Connect Spotify (1-Tap)"
                                        ConnectedMusicService.YOUTUBE_MUSIC -> if (isIndo) "Pilih Akun Google & Sinkronkan" else "Pick Google Account & Sync"
                                    },
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(serviceConnection.playlists, key = { it.id }) { pl ->
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectServicePlaylist(pl) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (pl.isLikedCollection) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF4F2BFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    } else {
                                        NoctyCoverArt(
                                            coverUrl = pl.coverUrl,
                                            contentDescription = pl.name,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val countSubtitle = if (pl.totalTrackCount > 0) "${pl.totalTrackCount} lagu • ${initialService.title}" else pl.subtitle
                                        Text(countSubtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                    TextButton(onClick = { onSelectServicePlaylist(pl) }) {
                                        Text(if (isIndo) "Impor" else "Import", color = Color(0xFF40C8FF))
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
