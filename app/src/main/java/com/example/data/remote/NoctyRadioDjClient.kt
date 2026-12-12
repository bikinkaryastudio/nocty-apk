package com.example.data.remote

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.PlayEventEntity
import com.example.data.model.RadioDjVoiceStyle
import com.example.data.model.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLDecoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class RadioDjBroadcastAsset(
    val audioFile: File,
    val subtitleText: String,
    val category: String,
    val isMiniPodcast: Boolean,
    val sourceLabel: String,
    val workerCallsUsedToday: Int
)

/**
 * NOCTY AI Radio DJ Split Routing Engine (Smart Token Saver 5 Lapis):
 * - Layer 1: Local preset MP3 cache (`cacheDir/radio_dj_preset/<category>_<clipIndex>.mp3`)
 * - Layer 2: Daily Worker Quota Cap (`SharedPreferences`, max 3 Cloudflare Worker calls/day)
 * - Layer 3: Route A — Cloudflare Worker ElevenLabs shared preset cache (`X-App-Secret` via BuildConfig)
 * - Layer 4: Route B — Microsoft Edge Neural Voice (`id-ID-ArdiNeural` / `id-ID-GadisNeural`)
 *            for unique personal callouts (<= 85 chars), 25-40s Mini-Podcast Recaps (0 ElevenLabs quota),
 *            and automatic fallback when Worker returns 429 or daily cap is reached
 * - Layer 5: On-device Android TextToSpeech synthesis fallback so voice playback never silently fails
 */
class NoctyRadioDjClient(private val context: Context) {

    companion object {
        private const val TAG = "NoctyRadioDjClient"
        private const val WORKER_URL = "https://noctypodcast.bikinkaryastudio.workers.dev"
        private const val DEFAULT_MODEL_ID = "eleven_v3"
        private const val DEFAULT_VOICE_ID = "pNInz6obpgDQGcFmaJgB"
        private const val QUOTA_PREFS_NAME = "nocty_dj_quota_prefs"
        private const val KEY_QUOTA_DATE = "quota_date"
        private const val KEY_WORKER_CALLS_TODAY = "worker_calls_today"
        const val DAILY_WORKER_LIMIT = 3

        private const val EDGE_TRUSTED_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
        private const val EDGE_WSS_BASE =
            "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1"
        private const val EDGE_CHROMIUM_VERSION = "130.0.2849.68"

        val PRESET_CATEGORIES = listOf(
            "repeat_roast",
            "late_night",
            "focus_mode",
            "up_next",
            "streak_milestone",
            "podcast_segment"
        )
        private val EXPRESSION_TAG_REGEX = Regex("\\[[^\\]]+\\]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val quotaPrefs = context.getSharedPreferences(QUOTA_PREFS_NAME, Context.MODE_PRIVATE)
    private val presetCacheDir: File by lazy {
        File(context.cacheDir, "radio_dj_preset").apply { mkdirs() }
    }
    private val ttsCacheDir: File by lazy {
        File(context.cacheDir, "radio_dj_tts").apply { mkdirs() }
    }
    private val quotaMutex = Mutex()

    fun getWorkerCallsUsedToday(): Int {
        val today = todayDateKey()
        val storedDate = quotaPrefs.getString(KEY_QUOTA_DATE, null)
        return if (storedDate == today) {
            quotaPrefs.getInt(KEY_WORKER_CALLS_TODAY, 0).coerceAtLeast(0)
        } else {
            quotaPrefs.edit()
                .putString(KEY_QUOTA_DATE, today)
                .putInt(KEY_WORKER_CALLS_TODAY, 0)
                .apply()
            0
        }
    }

    private suspend fun canConsumeWorkerQuota(): Boolean = quotaMutex.withLock {
        getWorkerCallsUsedToday() < DAILY_WORKER_LIMIT
    }

    private suspend fun incrementWorkerCallsToday(): Int = quotaMutex.withLock {
        val today = todayDateKey()
        val storedDate = quotaPrefs.getString(KEY_QUOTA_DATE, null)
        val current = if (storedDate == today) {
            quotaPrefs.getInt(KEY_WORKER_CALLS_TODAY, 0).coerceAtLeast(0)
        } else 0
        val next = current + 1
        quotaPrefs.edit()
            .putString(KEY_QUOTA_DATE, today)
            .putInt(KEY_WORKER_CALLS_TODAY, next)
            .apply()
        next
    }

    /**
     * Generates a short transition broadcast (4-7 seconds):
     * - If personal track/user callout is selected (<= 85 chars) -> Route B (Edge Neural, 0 Worker quota)
     * - Otherwise tries Local Preset Cache -> Route A (Cloudflare Worker ElevenLabs within 3/day cap) -> Route B fallback
     */
    suspend fun prepareTransitionBroadcast(
        displayName: String,
        currentTrack: Track,
        nextTrack: Track?,
        repeatCount: Int,
        dailyStreak: Int,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean,
        preferPersonalizedCallout: Boolean
    ): RadioDjBroadcastAsset? = withContext(Dispatchers.IO) {
        val safeName = cleanFirstName(displayName)
        val hour24 = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val category = selectPresetCategory(
            repeatCount = repeatCount,
            hour24 = hour24,
            dailyStreak = dailyStreak,
            hasNextTrack = nextTrack != null
        )

        if (preferPersonalizedCallout) {
            val shortScript = buildPersonalShortCallout(
                firstName = safeName,
                currentTrack = currentTrack,
                nextTrack = nextTrack,
                repeatCount = repeatCount,
                voiceStyle = voiceStyle,
                isIndonesian = isIndonesian
            )
            return@withContext synthesizeViaRouteB(
                script = shortScript,
                subtitle = shortScript,
                category = category,
                isMiniPodcast = false,
                voiceStyle = voiceStyle,
                isIndonesian = isIndonesian
            )
        }

        val clipIndex = selectClipIndexForCategory(category, voiceStyle)
        // Layer 1: Check local device preset cache first (0 network, 0 quota)
        getCachedPresetAsset(category, clipIndex, isMiniPodcast = false)?.let { cached ->
            return@withContext cached
        }

        // Layer 2 & 3: Route A — Cloudflare Worker ElevenLabs if secret configured & quota < 3/day
        val workerAsset = if (canConsumeWorkerQuota()) {
            fetchPresetFromWorker(
                category = category,
                clipIndex = clipIndex,
                voiceStyle = voiceStyle,
                isMiniPodcast = false,
                fallbackSubtitle = buildGenericPresetSubtitle(
                    category = category,
                    nextTrack = nextTrack,
                    isIndonesian = isIndonesian
                )
            )
        } else null

        if (workerAsset != null) {
            return@withContext workerAsset
        }

        // Reuse any cached clip of the same category before hitting Edge Neural if quota reached
        findAnyCachedClipForCategory(category, isMiniPodcast = false)?.let { cached ->
            return@withContext cached
        }

        // Layer 4/5: Automatic fallback to Route B (Edge Neural + TTS safety)
        val fallbackScript = buildPersonalShortCallout(
            firstName = safeName,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            repeatCount = repeatCount,
            voiceStyle = voiceStyle,
            isIndonesian = isIndonesian
        )
        synthesizeViaRouteB(
            script = fallbackScript,
            subtitle = fallbackScript,
            category = category,
            isMiniPodcast = false,
            voiceStyle = voiceStyle,
            isIndonesian = isIndonesian
        )
    }

    /**
     * Generates a 20-40 second Mini-Podcast Recap (~350-500 chars) summarizing user name,
     * top artist this week, and listening habit. Routed strictly to Edge Neural (0 ElevenLabs quota).
     */
    suspend fun prepareMiniPodcastRecap(
        displayName: String,
        currentTrack: Track?,
        playEvents: List<PlayEventEntity>,
        totalListeningMinutes: Int,
        dailyStreak: Int,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean
    ): RadioDjBroadcastAsset? = withContext(Dispatchers.IO) {
        val safeName = cleanFirstName(displayName)
        val script = buildPersonalMiniPodcastScript(
            firstName = safeName,
            currentTrack = currentTrack,
            playEvents = playEvents,
            totalListeningMinutes = totalListeningMinutes,
            dailyStreak = dailyStreak,
            voiceStyle = voiceStyle,
            isIndonesian = isIndonesian
        )

        synthesizeViaRouteB(
            script = script,
            subtitle = script,
            category = "podcast_segment",
            isMiniPodcast = true,
            voiceStyle = voiceStyle,
            isIndonesian = isIndonesian
        )
    }

    private fun getCachedPresetAsset(
        category: String,
        clipIndex: Int,
        isMiniPodcast: Boolean
    ): RadioDjBroadcastAsset? {
        val mp3File = File(presetCacheDir, "${category}_${clipIndex}.mp3")
        if (!mp3File.exists() || mp3File.length() < 1_024L) return null
        val subFile = File(presetCacheDir, "${category}_${clipIndex}.sub.txt")
        val sub = subFile.takeIf { it.exists() }?.readText()?.trim().orEmpty()
            .ifBlank { buildGenericPresetSubtitle(category, null, isIndonesian = true) }
        return RadioDjBroadcastAsset(
            audioFile = mp3File,
            subtitleText = cleanSubtitleText(sub),
            category = category,
            isMiniPodcast = isMiniPodcast,
            sourceLabel = "ElevenLabs Preset Cache",
            workerCallsUsedToday = getWorkerCallsUsedToday()
        )
    }

    private fun findAnyCachedClipForCategory(
        category: String,
        isMiniPodcast: Boolean
    ): RadioDjBroadcastAsset? {
        val match = presetCacheDir.listFiles { file ->
            file.name.startsWith("${category}_") && file.name.endsWith(".mp3") && file.length() >= 1_024L
        }?.randomOrNull() ?: return null
        val idxStr = match.name.removePrefix("${category}_").removeSuffix(".mp3")
        val idx = idxStr.toIntOrNull() ?: 0
        return getCachedPresetAsset(category, idx, isMiniPodcast)
    }

    private suspend fun fetchPresetFromWorker(
        category: String,
        clipIndex: Int,
        voiceStyle: RadioDjVoiceStyle,
        isMiniPodcast: Boolean,
        fallbackSubtitle: String
    ): RadioDjBroadcastAsset? {
        val secret = readAppSecret()
        if (secret.isBlank() || secret.startsWith("YOUR_")) {
            Log.w(TAG, "NOCTY_APP_SECRET missing/placeholder; skipping Cloudflare Worker and routing to Edge Neural.")
            return null
        }

        return runCatching {
            val payload = JSONObject().apply {
                put("category", category)
                put("clipIndex", clipIndex)
                put("voiceId", voiceStyle.elevenLabsVoiceId.ifBlank { DEFAULT_VOICE_ID })
                put("modelId", DEFAULT_MODEL_ID)
            }.toString()

            val request = Request.Builder()
                .url(WORKER_URL)
                .header("X-App-Secret", secret)
                .header("Accept", "audio/mpeg, audio/*")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code == 429) {
                    Log.w(TAG, "Cloudflare Worker returned 429 (ALL_ELEVENLABS_QUOTA_EXHAUSTED); falling back to Edge Neural.")
                    return@use null
                }
                if (!response.isSuccessful) {
                    Log.w(TAG, "Cloudflare Worker HTTP ${response.code}; falling back to Edge Neural.")
                    return@use null
                }

                val bytes = response.body?.bytes()
                if (bytes == null || bytes.size < 1_024) {
                    return@use null
                }

                val rawHeaderSub = response.header("X-Subtitle-Text").orEmpty()
                val decodedSub = runCatching {
                    if (rawHeaderSub.isNotBlank()) URLDecoder.decode(rawHeaderSub, "UTF-8") else ""
                }.getOrDefault(rawHeaderSub)
                val cleanSub = cleanSubtitleText(decodedSub).ifBlank { cleanSubtitleText(fallbackSubtitle) }

                val outMp3 = File(presetCacheDir, "${category}_${clipIndex}.mp3")
                outMp3.writeBytes(bytes)
                File(presetCacheDir, "${category}_${clipIndex}.sub.txt").writeText(cleanSub)

                val used = incrementWorkerCallsToday()
                RadioDjBroadcastAsset(
                    audioFile = outMp3,
                    subtitleText = cleanSub,
                    category = category,
                    isMiniPodcast = isMiniPodcast,
                    sourceLabel = "ElevenLabs Shared Cache",
                    workerCallsUsedToday = used
                )
            }
        }.onFailure {
            Log.w(TAG, "Cloudflare Worker request failed: ${it.message}")
        }.getOrNull()
    }

    private suspend fun synthesizeViaRouteB(
        script: String,
        subtitle: String,
        category: String,
        isMiniPodcast: Boolean,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean
    ): RadioDjBroadcastAsset? {
        val cleanSub = cleanSubtitleText(subtitle)
        val voiceName = when {
            !isIndonesian -> if (voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM) "en-US-JennyNeural" else "en-US-GuyNeural"
            else -> voiceStyle.edgeVoiceName
        }

        val edgeFile = synthesizeEdgeNeuralMp3(
            text = cleanSub,
            voiceName = voiceName,
            isCalmStyle = voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM
        )
        if (edgeFile != null && edgeFile.exists() && edgeFile.length() >= 512L) {
            return RadioDjBroadcastAsset(
                audioFile = edgeFile,
                subtitleText = cleanSub,
                category = category,
                isMiniPodcast = isMiniPodcast,
                sourceLabel = "Edge Neural (${voiceName.substringAfterLast('-')})",
                workerCallsUsedToday = getWorkerCallsUsedToday()
            )
        }

        // Layer 5: Android system TTS file synthesis fallback
        val ttsWav = synthesizeAndroidTtsFallback(
            text = cleanSub,
            isIndonesian = isIndonesian,
            isCalmStyle = voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM
        ) ?: return null

        return RadioDjBroadcastAsset(
            audioFile = ttsWav,
            subtitleText = cleanSub,
            category = category,
            isMiniPodcast = isMiniPodcast,
            sourceLabel = "Offline Neural Fallback",
            workerCallsUsedToday = getWorkerCallsUsedToday()
        )
    }

    private suspend fun synthesizeEdgeNeuralMp3(
        text: String,
        voiceName: String,
        isCalmStyle: Boolean
    ): File? {
        val keyHash = sha256Hex("${voiceName}_${isCalmStyle}_$text").take(24)
        val cachedFile = File(ttsCacheDir, "edge_$keyHash.mp3")
        if (cachedFile.exists() && cachedFile.length() >= 512L) {
            return cachedFile
        }

        return withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine<File?> { cont ->
                val connectionId = UUID.randomUUID().toString().replace("-", "")
                val gecToken = generateSecMsGecToken()
                val wsUrl = "$EDGE_WSS_BASE?TrustedClientToken=$EDGE_TRUSTED_TOKEN" +
                    "&Sec-MS-GEC=$gecToken&Sec-MS-GEC-Version=1-$EDGE_CHROMIUM_VERSION" +
                    "&ConnectionId=$connectionId"

                val req = Request.Builder()
                    .url(wsUrl)
                    .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"
                    )
                    .build()

                val audioBuffer = ByteArrayOutputStream()
                var settled = false
                var wsRef: WebSocket? = null

                fun finishWith(file: File?) {
                    if (settled) return
                    settled = true
                    runCatching { wsRef?.close(1000, "done") }
                    if (cont.isActive) cont.resume(file)
                }

                wsRef = httpClient.newWebSocket(req, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val timestamp = formatEdgeTimestamp()
                        val configMsg =
                            "X-Timestamp:$timestamp\r\n" +
                                "Content-Type:application/json; charset=utf-8\r\n" +
                                "Path:speech.config\r\n\r\n" +
                                """{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}"""
                        webSocket.send(configMsg)

                        val requestId = UUID.randomUUID().toString().replace("-", "")
                        val rate = if (isCalmStyle) "-4%" else "+3%"
                        val pitch = if (isCalmStyle) "-2Hz" else "+1Hz"
                        val escaped = escapeXml(text)
                        val langTag = if (voiceName.startsWith("en-")) "en-US" else "id-ID"
                        val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='$langTag'>" +
                            "<voice name='$voiceName'><prosody pitch='$pitch' rate='$rate' volume='+0%'>$escaped</prosody></voice></speak>"
                        val ssmlMsg =
                            "X-RequestId:$requestId\r\n" +
                                "Content-Type:application/ssml+xml\r\n" +
                                "X-Timestamp:${timestamp}Z\r\n" +
                                "Path:ssml\r\n\r\n$ssml"
                        webSocket.send(ssmlMsg)
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        val arr = bytes.toByteArray()
                        if (arr.size < 2) return
                        val headerLen = ((arr[0].toInt() and 0xFF) shl 8) or (arr[1].toInt() and 0xFF)
                        val audioStart = 2 + headerLen
                        if (audioStart >= arr.size) return
                        val header = String(arr, 2, headerLen, Charsets.UTF_8)
                        if (header.contains("Path:audio", ignoreCase = true)) {
                            audioBuffer.write(arr, audioStart, arr.size - audioStart)
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        if (text.contains("Path:turn.end", ignoreCase = true)) {
                            val bytesOut = audioBuffer.toByteArray()
                            if (bytesOut.size >= 512) {
                                runCatching { cachedFile.writeBytes(bytesOut) }
                                finishWith(cachedFile)
                            } else {
                                finishWith(null)
                            }
                        }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        Log.w(TAG, "Edge Neural WS failed (${response?.code}): ${t.message}")
                        finishWith(null)
                    }

                    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                        val bytesOut = audioBuffer.toByteArray()
                        if (!settled) {
                            if (bytesOut.size >= 512) {
                                runCatching { cachedFile.writeBytes(bytesOut) }
                                finishWith(cachedFile)
                            } else {
                                finishWith(null)
                            }
                        }
                    }
                })

                cont.invokeOnCancellation {
                    settled = true
                    runCatching { wsRef?.cancel() }
                }
            }
        }
    }

    private suspend fun synthesizeAndroidTtsFallback(
        text: String,
        isIndonesian: Boolean,
        isCalmStyle: Boolean
    ): File? {
        val keyHash = sha256Hex("tts_${isIndonesian}_${isCalmStyle}_$text").take(24)
        val outFile = File(ttsCacheDir, "tts_$keyHash.wav")
        if (outFile.exists() && outFile.length() >= 1_024L) {
            return outFile
        }

        return withTimeoutOrNull(14_000L) {
            val initDeferred = CompletableDeferred<Boolean>()
            var tts: TextToSpeech? = null
            tts = TextToSpeech(context.applicationContext) { status ->
                initDeferred.complete(status == TextToSpeech.SUCCESS)
            }
            val ready = initDeferred.await()
            if (!ready) {
                runCatching { tts.shutdown() }
                return@withTimeoutOrNull null
            }

            val doneDeferred = CompletableDeferred<Boolean>()
            runCatching {
                val targetLocale = if (isIndonesian) Locale("id", "ID") else Locale.US
                val langSupport = tts.isLanguageAvailable(targetLocale)
                if (langSupport >= TextToSpeech.LANG_AVAILABLE) {
                    tts.language = targetLocale
                } else {
                    tts.language = Locale.US
                }
                tts.setSpeechRate(if (isCalmStyle) 0.94f else 1.03f)
                tts.setPitch(if (isCalmStyle) 0.96f else 1.02f)

                val utteranceId = "nocty_dj_${UUID.randomUUID()}"
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId) doneDeferred.complete(true)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId) doneDeferred.complete(false)
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId) doneDeferred.complete(false)
                    }
                })
                val res = tts.synthesizeToFile(text, Bundle.EMPTY, outFile, utteranceId)
                if (res != TextToSpeech.SUCCESS) {
                    doneDeferred.complete(false)
                }
            }.onFailure {
                doneDeferred.complete(false)
            }

            val success = doneDeferred.await()
            runCatching { tts.shutdown() }
            if (success && outFile.exists() && outFile.length() >= 1_024L) outFile else null
        }
    }

    private fun readAppSecret(): String {
        return runCatching { BuildConfig.NOCTY_APP_SECRET.trim() }.getOrDefault("")
    }

    private fun selectPresetCategory(
        repeatCount: Int,
        hour24: Int,
        dailyStreak: Int,
        hasNextTrack: Boolean
    ): String = when {
        repeatCount >= 3 -> "repeat_roast"
        hour24 >= 22 || hour24 < 5 -> "late_night"
        dailyStreak >= 5 && (hour24 % 3 == 0) -> "streak_milestone"
        hour24 in 9..17 -> "focus_mode"
        hasNextTrack -> "up_next"
        else -> "late_night"
    }

    private fun selectClipIndexForCategory(category: String, voiceStyle: RadioDjVoiceStyle): Int {
        val base = when (voiceStyle) {
            RadioDjVoiceStyle.ROAST_CASUAL -> 0
            RadioDjVoiceStyle.LATE_NIGHT_CALM -> 1
        }
        val hourBucket = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) % 3
        return (base + hourBucket + kotlin.math.abs(category.hashCode())) % 3
    }

    private fun buildPersonalShortCallout(
        firstName: String,
        currentTrack: Track,
        nextTrack: Track?,
        repeatCount: Int,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean
    ): String {
        val shortTitle = currentTrack.title.take(22).trim()
        val shortArtist = currentTrack.artist.substringBefore(",").take(16).trim()
        val raw = if (isIndonesian) {
            when {
                repeatCount >= 3 ->
                    "Hei $firstName, lagu '$shortTitle' udah diputar $repeatCount kali. Belum move on ya?"
                voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM && nextTrack != null ->
                    "Malam $firstName, habis $shortTitle kita lanjut ke ${nextTrack.title.take(20)}."
                nextTrack != null ->
                    "Yo $firstName, siapin telinga! Habis $shortArtist kita gas ke ${nextTrack.title.take(18)}."
                else ->
                    "Hei $firstName, nikmatin $shortTitle bareng radio pribadi NOCTY malam ini."
            }
        } else {
            when {
                repeatCount >= 3 ->
                    "Hey $firstName, '$shortTitle' is on repeat ${repeatCount}x today. Stuck in your feels?"
                voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM && nextTrack != null ->
                    "Evening $firstName, fading from $shortTitle right into ${nextTrack.title.take(20)}."
                nextTrack != null ->
                    "Hey $firstName, up next after $shortArtist is ${nextTrack.title.take(20)}."
                else ->
                    "Hey $firstName, vibing to $shortTitle on your personal NOCTY radio."
            }
        }
        // Strictly enforce <= 85 characters for short personalized callouts
        return if (raw.length <= 85) raw else raw.take(82).trimEnd() + "..."
    }

    private fun buildPersonalMiniPodcastScript(
        firstName: String,
        currentTrack: Track?,
        playEvents: List<PlayEventEntity>,
        totalListeningMinutes: Int,
        dailyStreak: Int,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean
    ): String {
        val oneWeekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        val weeklyEvents = playEvents.filter { it.playedAtMs >= oneWeekAgo }.ifEmpty { playEvents }
        val topArtist = weeklyEvents
            .groupingBy { it.artist.substringBefore(",").trim() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.ifBlank { null }
            ?: currentTrack?.artist?.substringBefore(",")?.trim()
            ?: "LANY"

        val avgHour = if (weeklyEvents.isNotEmpty()) {
            val cal = Calendar.getInstance()
            val hours = weeklyEvents.map { ev ->
                cal.timeInMillis = ev.playedAtMs
                cal.get(Calendar.HOUR_OF_DAY)
            }
            val nightShare = hours.count { it >= 21 || it < 5 }.toFloat() / hours.size.toFloat()
            when {
                nightShare >= 0.45f -> if (isIndonesian) "jam malam penuh nostalgia" else "late-night glow hours"
                hours.average() in 8.0..17.0 -> if (isIndonesian) "jam produktif siang hari" else "daytime focus sessions"
                else -> if (isIndonesian) "sore menuju malam yang santai" else "golden evening hours"
            }
        } else {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (h >= 21 || h < 5) {
                if (isIndonesian) "jam malam yang tenang" else "quiet late-night hours"
            } else {
                if (isIndonesian) "momen santai hari ini" else "your daily rotation"
            }
        }

        val hoursDisplay = (totalListeningMinutes / 60).coerceAtLeast(1)
        val nowTitle = currentTrack?.title?.take(28) ?: "trek pilihanmu"

        return if (isIndonesian) {
            if (voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM) {
                "Selamat datang di segmen mini podcast NOCTY, $firstName. Minggu ini telinga kamu paling sering " +
                    "singgah ke lagu-lagu dari $topArtist, terutama saat $avgHour. Dengan total $hoursDisplay jam " +
                    "mendengarkan dan streak $dailyStreak hari, selera musik kamu terasa makin hangat dan terarah. " +
                    "Tarik napas pelan, biarkan nada $nowTitle menemani langkah kamu sebentar sebelum kita lanjut ke lagu berikutnya."
            } else {
                "Halo $firstName, balik lagi di NOCTY Mini Podcast! Catatan minggu ini jujur banget nih: " +
                    "$topArtist resmi jadi artis paling mendominasi playlist kamu, apalagi pas masuk $avgHour. " +
                    "Total udah sekitar $hoursDisplay jam kamu nongkrong di sini dengan streak $dailyStreak hari tanpa putus. " +
                    "Gokil sih konsistensinya. Oke, sambil nikmatin $nowTitle di latar belakang, kita lanjutin lagi perjalanan musik kamu!"
            }
        } else {
            if (voiceStyle == RadioDjVoiceStyle.LATE_NIGHT_CALM) {
                "Welcome to your NOCTY late-night mini podcast, $firstName. This week your headphones kept coming " +
                    "back to $topArtist, especially during your $avgHour. With $hoursDisplay hours logged and a " +
                    "$dailyStreak day streak, your soundtrack feels effortlessly personal. Take a slow breath and let " +
                    "$nowTitle carry the room before we ease into the next record."
            } else {
                "Hey $firstName, welcome back to your NOCTY Mini Podcast recap! Your stats this week don't lie: " +
                    "$topArtist completely owned your rotation, especially around your $avgHour. You've clocked around " +
                    "$hoursDisplay hours of listening on a $dailyStreak day streak. Respect the dedication! " +
                    "Keep $nowTitle rolling in the background as we glide straight into the next track."
            }
        }
    }

    private fun buildGenericPresetSubtitle(
        category: String,
        nextTrack: Track?,
        isIndonesian: Boolean
    ): String {
        val nextTitle = nextTrack?.title?.take(24)
        return if (isIndonesian) {
            when (category) {
                "repeat_roast" -> "Lagu ini lagi diputar terus ya? Kita nikmatin aja bareng NOCTY Radio."
                "focus_mode" -> "Mode fokus aktif. Biar ritme musik ini jaga konsentrasi kamu tetap stabil."
                "streak_milestone" -> "Mantap! Streak mendengarkan kamu makin panjang hari ini."
                "up_next" -> if (nextTitle != null) "Siap-siap, sebentar lagi kita lanjut ke $nextTitle." else "Transisi mulus menuju trek berikutnya di NOCTY."
                "podcast_segment" -> "Segmen spesial NOCTY Radio menemani waktu mendengarkan kamu."
                else -> "Malam makin larut, biar NOCTY Radio nemenin vibe tenang kamu sekarang."
            }
        } else {
            when (category) {
                "repeat_roast" -> "Running this track back again? NOCTY Radio is right here with you."
                "focus_mode" -> "Focus mode locked in. Let the steady groove keep your flow moving."
                "streak_milestone" -> "Nice work keeping your daily listening streak alive on NOCTY."
                "up_next" -> if (nextTitle != null) "Up next, gliding smoothly into $nextTitle." else "Easing smoothly into the next record on NOCTY."
                "podcast_segment" -> "Special NOCTY Radio host segment for your listening session."
                else -> "Late hours are here. Let NOCTY Radio keep the midnight glow steady."
            }
        }
    }

    fun cleanSubtitleText(raw: String): String {
        return raw
            .replace(EXPRESSION_TAG_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun cleanFirstName(displayName: String): String {
        val first = displayName.replace("\n", " ").trim().substringBefore(" ").trim()
        return first.ifBlank { "Sobat" }
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun generateSecMsGecToken(): String {
        val windowsEpochOffsetSec = 11644473600L
        val currentSec = (System.currentTimeMillis() / 1000L) + windowsEpochOffsetSec
        val roundedSec = currentSec - (currentSec % 300L)
        val winTicks = roundedSec * 10_000_000L
        return sha256Hex("${winTicks}$EDGE_TRUSTED_TOKEN").uppercase(Locale.US)
    }

    private fun formatEdgeTimestamp(): String {
        val fmt = SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun escapeXml(input: String): String =
        input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
