package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ConnectedMusicService
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import kotlinx.coroutines.delay

private val SPOTIFY_LOGIN_ALLOWED_HOST_SUFFIXES = listOf(
    "spotify.com",
    "scdn.co",
    "accounts.google.com",
    "facebook.com",
    "appleid.apple.com",
    "apple.com",
    "hcaptcha.com",
    "recaptcha.net",
    "gstatic.com",
    "googleapis.com"
)

private fun isAllowedSpotifyLoginUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase()?.trim() ?: return false
    return SPOTIFY_LOGIN_ALLOWED_HOST_SUFFIXES.any { suffix ->
        host == suffix || host.endsWith(".$suffix")
    }
}

private fun extractSpotifySessionCookie(): String? {
    val cm = CookieManager.getInstance()
    val candidates = listOf(
        cm.getCookie("https://open.spotify.com").orEmpty(),
        cm.getCookie("https://accounts.spotify.com").orEmpty(),
        cm.getCookie("https://spotify.com").orEmpty()
    ).filter { it.isNotBlank() }

    for (raw in candidates) {
        val parts = raw.split(";").map { it.trim() }
        val spDc = parts.firstOrNull { it.startsWith("sp_dc=") }
            ?.substringAfter("sp_dc=")
            ?.trim()
        if (!spDc.isNullOrBlank() &&
            !spDc.equals("deleted", ignoreCase = true) &&
            spDc.length >= 16
        ) {
            return raw
        }
    }
    return null
}

/**
 * In-app Zero-Paste Spotify Account Login dialog.
 * Captures the authenticated Spotify web session cookie securely into NOCTY's AES-256-GCM vault
 * without requiring users to copy/paste URLs or configure Developer Mode quotas.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyWebLoginDialog(
    onSessionCaptured: (cookieHeader: String) -> Unit,
    onFallbackManualLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    var isLoading by remember { mutableStateOf(true) }
    var capturedOnce by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val spotifyGreen = Color(0xFF1DB954)
    val loginStartUrl = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

    fun tryCompleteWithCookie() {
        if (capturedOnce) return
        val cookie = extractSpotifySessionCookie() ?: return
        capturedOnce = true
        runCatching {
            webViewRef?.clearFormData()
            webViewRef?.clearHistory()
        }
        onSessionCaptured(cookie)
    }

    LaunchedEffect(Unit) {
        while (!capturedOnce) {
            delay(1_100L)
            tryCompleteWithCookie()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.clearFormData()
                webViewRef?.clearHistory()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = Color(0xFF0C0E14),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("spotify_web_login_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF12151E))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(spotifyGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = spotifyGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isIndo) "Hubungkan Akun Spotify" else "Connect Spotify Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isIndo) {
                                    "Sesi tersimpan terenkripsi AES-256-GCM • Semua playlist & Liked Songs"
                                } else {
                                    "AES-256-GCM encrypted session • All playlists & Liked Songs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("spotify_webview_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = spotifyGreen,
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

                                val cm = CookieManager.getInstance()
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUrl = request?.url?.toString()
                                        return !isAllowedSpotifyLoginUrl(targetUrl)
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        tryCompleteWithCookie()
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        CookieManager.getInstance().flush()
                                        tryCompleteWithCookie()
                                    }
                                }
                                loadUrl(loginStartUrl)
                                webViewRef = this
                            }
                        }
                    )

                    if (capturedOnce) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xD90C0E14)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = spotifyGreen)
                                Text(
                                    text = if (isIndo) "Mengambil seluruh playlist Spotify kamu..." else "Loading your Spotify playlists...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Subtle optional footer for users who only want to paste someone else's link
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF12151E))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndo) "Login aman langsung di Spotify" else "Secure direct Spotify login",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    TextButton(
                        onClick = {
                            onDismiss()
                            onFallbackManualLink()
                        },
                        modifier = Modifier.testTag("spotify_webview_manual_link_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFF40C8FF)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isIndo) "Tempel Link Manual" else "Paste Link Manually",
                            color = Color(0xFF40C8FF),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Non-WebView guidance dialog displayed if a user chooses manual link sync directly.
 */
@Composable
fun ServiceInstantSyncGuideDialog(
    service: ConnectedMusicService,
    onActivateInstantLinkSync: () -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val accent = if (service == ConnectedMusicService.SPOTIFY) Color(0xFF1DB954) else Color(0xFFFF3B5C)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF5131620),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("service_instant_sync_guide_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isIndo) "Mode Sinkronisasi Link Instan" else "Instant Link Sync Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Text(
                    text = if (isIndo) {
                        "Kamu juga bisa mengimpor playlist publik milik siapa saja lewat tautan:"
                    } else {
                        "You can also import anyone's public playlist using a direct link:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = if (isIndo) {
                            "• Tempel link Profil (open.spotify.com/user/...) untuk menarik semua playlist publik\n• Atau tempel link Playlist (open.spotify.com/playlist/...) untuk menarik lagu otomatis"
                        } else {
                            "• Paste a Profile link (open.spotify.com/user/...) to fetch all public playlists\n• Or paste a Playlist link (open.spotify.com/playlist/...) to import tracks"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = onActivateInstantLinkSync,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF0A0D14)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("activate_instant_link_sync_btn")
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isIndo) "Buka Tempel Link Manual" else "Open Manual Link Import",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
