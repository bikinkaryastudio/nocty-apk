package com.example.player

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.AudioQuality
import com.example.data.remote.NoctyHttp
import com.example.data.remote.StreamCandidate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Tier 3 Last-Resort Audio Bridge:
 * When InnerTube & all Piped/Invidious mirrors fail or return 403/429 for a locked [videoId],
 * runs an offscreen headless [WebView] on that exact [videoId] to intercept direct
 * googlevideo audio chunks (`mime=audio`) or extract `ytInitialPlayerResponse` audio formats
 * without ever switching to a different artist or song.
 */
object NoctyWebViewAudioBridge {

    private const val TAG = "NoctyWebViewBridge"
    private const val BRIDGE_TIMEOUT_MS = 8_000L
    private const val MOBILE_BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun extractAudioStreamByVideoId(
        context: Context,
        videoId: String,
        quality: AudioQuality,
        fallbackDurationMs: Long = 0L
    ): StreamCandidate? = withContext(Dispatchers.Main.immediate) {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return@withContext null

        val resultDeferred = CompletableDeferred<StreamCandidate?>()
        val isDestroyed = AtomicBoolean(false)
        var webView: WebView? = null

        fun destroyWebView(rendererGone: Boolean) {
            if (!isDestroyed.compareAndSet(false, true)) return
            val wv = webView ?: return
            webView = null
            runCatching {
                if (!rendererGone) {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                }
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.removeAllViews()
                wv.destroy()
            }.onFailure { err ->
                Log.w(TAG, "Error destroying WebView for videoId=$cleanId: ${err.message}")
            }
        }

        try {
            val result = withTimeoutOrNull(BRIDGE_TIMEOUT_MS) {
                val appContext = context.applicationContext
                CookieManager.getInstance().setAcceptCookie(true)

                val wv = WebView(appContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString = MOBILE_BROWSER_UA
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                }
                webView = wv

                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        if (isDestroyed.get() || resultDeferred.isCompleted) return null
                        val url = request?.url?.toString() ?: return null
                        if (isDirectAudioStreamUrl(url)) {
                            val parsed = Uri.parse(url)
                            val mime = parsed.getQueryParameter("mime").orEmpty().lowercase()
                            val itag = parsed.getQueryParameter("itag")?.toIntOrNull() ?: 0
                            val codec = if (mime.contains("webm") || mime.contains("opus") || itag in listOf(249, 250, 251)) {
                                "OPUS"
                            } else {
                                "AAC"
                            }
                            val kbps = when (itag) {
                                141 -> 256
                                140 -> 128
                                251 -> 160
                                250 -> 70
                                else -> quality.targetKbps.coerceIn(96, 256)
                            }
                            Log.i(TAG, "Captured audio stream via WebView intercept for videoId=$cleanId itag=$itag")
                            resultDeferred.complete(
                                StreamCandidate(
                                    url = url,
                                    userAgent = MOBILE_BROWSER_UA,
                                    useBrowserReferer = true,
                                    bitrateKbps = kbps,
                                    codec = codec,
                                    sampleRateHz = if (codec == "OPUS") 48000 else 44100,
                                    durationMs = fallbackDurationMs,
                                    sourceLabel = "WebViewBridge",
                                    permanentMediaId = cleanId,
                                    permanentSourceType = "YOUTUBE"
                                )
                            )
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (isDestroyed.get() || resultDeferred.isCompleted || view == null) return
                        val js = """
                            (function() {
                              try {
                                var pr = window.ytInitialPlayerResponse;
                                if (pr && pr.streamingData && pr.streamingData.adaptiveFormats) {
                                  var formats = pr.streamingData.adaptiveFormats.filter(function(f) {
                                    return f && f.mimeType && f.mimeType.indexOf('audio/') === 0 && f.url;
                                  });
                                  if (formats.length > 0) {
                                    return JSON.stringify(formats.map(function(f) {
                                      return { url: f.url, mimeType: f.mimeType, bitrate: f.bitrate || 128000, itag: f.itag || 0 };
                                    }));
                                  }
                                }
                                var btn = document.querySelector('.ytp-large-play-button, button[aria-label*="Play"], video');
                                if (btn && btn.click) btn.click();
                                var vid = document.querySelector('video');
                                if (vid && vid.play) vid.play();
                              } catch(e) {}
                              return null;
                            })();
                        """.trimIndent()
                        runCatching {
                            view.evaluateJavascript(js) { raw ->
                                if (isDestroyed.get() || resultDeferred.isCompleted) return@evaluateJavascript
                                val parsed = parseAdaptiveFormatsFromJs(raw, cleanId, quality, fallbackDurationMs)
                                if (parsed != null) {
                                    Log.i(TAG, "Extracted audio format from WebView DOM for videoId=$cleanId")
                                    resultDeferred.complete(parsed)
                                }
                            }
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            detail?.didCrash() ?: false
                        } else {
                            false
                        }
                        val priority = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            detail?.rendererPriorityAtExit() ?: -1
                        } else {
                            -1
                        }
                        Log.e(
                            TAG,
                            "WebView render process gone for videoId=$cleanId (didCrash=$didCrash, priority=$priority)"
                        )
                        if (webView == null && view != null) {
                            webView = view
                        }
                        destroyWebView(rendererGone = true)
                        if (!resultDeferred.isCompleted) {
                            resultDeferred.complete(null)
                        }
                        return true
                    }
                }

                wv.loadUrl("https://m.youtube.com/watch?v=$cleanId")
                resultDeferred.await()
            }
            if (result == null && !resultDeferred.isCompleted) {
                Log.w(TAG, "WebView audio bridge timed out after ${BRIDGE_TIMEOUT_MS}ms for videoId=$cleanId")
                resultDeferred.complete(null)
            }
            result
        } catch (ce: CancellationException) {
            if (!resultDeferred.isCompleted) resultDeferred.cancel(ce)
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "WebView audio bridge failed for videoId=$cleanId: ${t.message}")
            if (!resultDeferred.isCompleted) resultDeferred.complete(null)
            null
        } finally {
            destroyWebView(rendererGone = false)
        }
    }

    private fun isDirectAudioStreamUrl(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        if (!url.contains("googlevideo.com/videoplayback", ignoreCase = true)) return false
        val lower = url.lowercase()
        val hasAudioMime = lower.contains("mime=audio") || lower.contains("mime%3daudio")
        val hasAudioItag = listOf("itag=140", "itag=141", "itag=251", "itag=250", "itag=249")
            .any { lower.contains(it) }
        return hasAudioMime || hasAudioItag
    }

    private fun parseAdaptiveFormatsFromJs(
        rawJsResult: String?,
        videoId: String,
        quality: AudioQuality,
        fallbackDurationMs: Long
    ): StreamCandidate? {
        if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return null
        val unescaped = runCatching {
            val elem = NoctyHttp.json.parseToJsonElement(rawJsResult)
            (elem as? JsonPrimitive)?.contentOrNull ?: rawJsResult
        }.getOrDefault(rawJsResult)

        val arr = runCatching { NoctyHttp.json.parseToJsonElement(unescaped) as? JsonArray }.getOrNull()
            ?: return null

        val candidates = arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val url = (obj["url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.startsWith("https://") }
                ?: return@mapNotNull null
            val mime = (obj["mimeType"] as? JsonPrimitive)?.contentOrNull.orEmpty().lowercase()
            val bitrate = (obj["bitrate"] as? JsonPrimitive)?.intOrNull ?: 128_000
            val itag = (obj["itag"] as? JsonPrimitive)?.intOrNull ?: 0
            val codec = if (mime.contains("opus") || mime.contains("webm")) "OPUS" else "AAC"
            StreamCandidate(
                url = url,
                userAgent = MOBILE_BROWSER_UA,
                useBrowserReferer = true,
                bitrateKbps = (bitrate / 1000).coerceIn(48, 320),
                codec = codec,
                sampleRateHz = if (codec == "OPUS") 48000 else 44100,
                durationMs = fallbackDurationMs,
                sourceLabel = "WebViewBridge",
                permanentMediaId = videoId,
                permanentSourceType = "YOUTUBE"
            )
        }
        return when (quality) {
            AudioQuality.STANDARD -> candidates.minByOrNull { it.bitrateKbps }
            AudioQuality.HIGH -> candidates.firstOrNull { it.codec == "AAC" } ?: candidates.firstOrNull()
            AudioQuality.LOSSLESS -> candidates.maxByOrNull {
                it.bitrateKbps + if (it.codec == "AAC") 64 else 0
            }
        }
    }
}
