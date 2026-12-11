package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import java.util.concurrent.atomic.AtomicBoolean

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ServiceWebAuthDialog(
    service: ConnectedMusicService,
    onSessionCaptured: (cookieOrToken: String, accountLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    var isLoadingPage by remember { mutableStateOf(true) }
    var currentHost by remember { mutableStateOf(if (service == ConnectedMusicService.SPOTIFY) "accounts.spotify.com" else "music.youtube.com") }
    var capturedDone by remember { mutableStateOf(false) }
    val captureGuard = remember { AtomicBoolean(false) }
    val bearerTokenHint = remember { mutableStateOf<String?>(null) }

    val startUrl = remember(service) {
        when (service) {
            ConnectedMusicService.SPOTIFY ->
                "https://accounts.spotify.com/en/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
            ConnectedMusicService.YOUTUBE_MUSIC ->
                "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F"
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
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0C0E14)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Surface(
                    color = Color(0xFF141722),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (capturedDone) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (capturedDone) Color(0xFF34C759) else Color(0xFF1DB954),
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (isIndo) "Masuk ${service.title}" else "Sign in to ${service.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (capturedDone) {
                                        if (isIndo) "Sesi terdeteksi, kembali ke NOCTY..." else "Session detected, returning to NOCTY..."
                                    } else {
                                        if (isIndo) "Otomatis kembali ke NOCTY setelah masuk • $currentHost" else "Auto-returns to NOCTY after login • $currentHost"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("service_web_auth_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                if (isLoadingPage || capturedDone) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = if (service == ConnectedMusicService.SPOTIFY) Color(0xFF1DB954) else Color(0xFFFF3B5C),
                        trackColor = Color.White.copy(alpha = 0.08f)
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            WebView(ctx).apply {
                                cm.setAcceptThirdPartyCookies(this, true)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    userAgentString =
                                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isLoadingPage = true
                                        url?.let {
                                            runCatching { android.net.Uri.parse(it).host }.getOrNull()?.let { h ->
                                                currentHost = h
                                            }
                                        }
                                    }

                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val auth = request?.requestHeaders?.entries
                                            ?.firstOrNull { it.key.equals("Authorization", ignoreCase = true) }
                                            ?.value
                                        val reqHost = request?.url?.host.orEmpty()
                                        if (service == ConnectedMusicService.SPOTIFY &&
                                            !auth.isNullOrBlank() &&
                                            auth.startsWith("Bearer ", ignoreCase = true) &&
                                            (reqHost.contains("spotify.com") || reqHost.contains("api-partner.spotify.com"))
                                        ) {
                                            val rawBearer = auth.removePrefix("Bearer ").removePrefix("bearer ").trim()
                                            if (rawBearer.length > 30) {
                                                bearerTokenHint.value = rawBearer
                                            }
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isLoadingPage = false
                                        val currentUrl = url.orEmpty()
                                        cm.flush()

                                        if (service == ConnectedMusicService.SPOTIFY) {
                                            val openCookies = cm.getCookie("https://open.spotify.com").orEmpty()
                                            val accountsCookies = cm.getCookie("https://accounts.spotify.com").orEmpty()
                                            val mergedCookies = listOf(openCookies, accountsCookies)
                                                .filter { it.isNotBlank() }
                                                .joinToString("; ")
                                            val hasSpDc = mergedCookies.contains("sp_dc=", ignoreCase = true)
                                            val onOpenSpotify = currentUrl.startsWith("https://open.spotify.com")
                                            val capturedBearer = bearerTokenHint.value

                                            if ((hasSpDc && onOpenSpotify) || (onOpenSpotify && !capturedBearer.isNullOrBlank())) {
                                                if (captureGuard.compareAndSet(false, true)) {
                                                    capturedDone = true
                                                    val credential = if (hasSpDc) mergedCookies else "bearer:$capturedBearer"
                                                    post {
                                                        onSessionCaptured(credential, "Spotify")
                                                    }
                                                }
                                            }
                                        } else if (service == ConnectedMusicService.YOUTUBE_MUSIC) {
                                            val ytmCookies = cm.getCookie("https://music.youtube.com").orEmpty()
                                            val hasAuthCookie = ytmCookies.contains("SAPISID=", ignoreCase = true) ||
                                                ytmCookies.contains("__Secure-3PAPISID=", ignoreCase = true)
                                            if (hasAuthCookie && currentUrl.startsWith("https://music.youtube.com")) {
                                                if (captureGuard.compareAndSet(false, true)) {
                                                    capturedDone = true
                                                    post {
                                                        onSessionCaptured(ytmCookies, "YouTube Music")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                loadUrl(startUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (capturedDone) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color(0xEE181B24),
                                border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.4.dp,
                                        color = Color(0xFF1DB954)
                                    )
                                    Text(
                                        text = if (isIndo) "Menyinkronkan playlist ke NOCTY..." else "Syncing playlists to NOCTY...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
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
