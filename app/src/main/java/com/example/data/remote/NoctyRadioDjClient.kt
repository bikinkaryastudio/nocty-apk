package com.example.data.remote

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.PlayEventEntity
import com.example.data.model.DetectedEmotionType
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

enum class NoctyRadioMood(
    val code: String,
    val cowokFolder: String,
    val cowokPrefix: String,
    val cewekFolder: String?,
    val cewekPrefix: String?,
    val labelId: String,
    val labelEn: String
) {
    CHILL(
        code = "chill",
        cowokFolder = "chil",
        cowokPrefix = "chill_m",
        cewekFolder = "chill",
        cewekPrefix = "chill_f",
        labelId = "Santai",
        labelEn = "Chill"
    ),
    NIGHT(
        code = "night",
        cowokFolder = "night",
        cowokPrefix = "night_m",
        cewekFolder = "night",
        cewekPrefix = "night_f",
        labelId = "Larut Malam",
        labelEn = "Late Night"
    ),
    BOOST(
        code = "boost",
        cowokFolder = "boost",
        cowokPrefix = "boost_m",
        cewekFolder = null,
        cewekPrefix = null,
        labelId = "Energi",
        labelEn = "Boost"
    ),
    FOCUS(
        code = "focus",
        cowokFolder = "focus",
        cowokPrefix = "focus_m",
        cewekFolder = null,
        cewekPrefix = null,
        labelId = "Fokus",
        labelEn = "Focus"
    ),
    UMUM(
        code = "umum",
        cowokFolder = "umum",
        cowokPrefix = "trans_m",
        cewekFolder = null,
        cewekPrefix = null,
        labelId = "Transisi",
        labelEn = "Transition"
    )
}

private data class SupabaseRadioClipTarget(
    val effectiveVoice: RadioDjVoiceStyle,
    val mood: NoctyRadioMood,
    val folder: String,
    val prefix: String,
    val clipNumber: Int,
    val primaryRelativePath: String,
    val fallbackRelativePath: String,
    val cacheFileName: String
)

/**
 * NOCTY Radio Voiceover Client:
 * - Primary: Supabase Storage public bucket `nocty-radio`
 *   Base URL: https://bcilgwrhhyafgszbdrco.supabase.co/storage/v1/object/public/nocty-radio/
 *   - Cowok: `cowok/chil/chill_m_{01..10}.mp3.mp3`, `cowok/night/night_m_{01..10}.mp3.mp3`,
 *            `cowok/boost/boost_m_{01..10}.mp3.mp3`, `cowok/focus/focus_m_{01..10}.mp3.mp3`,
 *            `cowok/umum/trans_m_{01..10}.mp3.mp3`
 *   - Cewek: `cewek/chill/chill_f_{01..10}.mp3.mp3`, `cewek/night/night_f_{01..10}.mp3.mp3`
 *            (mood boost/focus/umum otomatis fallback ke `cowok` pada mood yang sama)
 *   - Fallback otomatis dari `.mp3.mp3` ke `.mp3` jika HTTP 404.
 *   - Cache lokal persisten di `cacheDir/nocty_radio/`.
 *   - Non-repeating shuffle (`01`..`10`) per bucket suara & mood.
 * - Mini-Podcast Recap & emergency offline fallback: Edge Neural / Android TTS.
 */
class NoctyRadioDjClient(private val context: Context) {

    companion object {
        private const val TAG = "NoctyRadioDjClient"
        const val SUPABASE_RADIO_BASE_URL =
            "https://bcilgwrhhyafgszbdrco.supabase.co/storage/v1/object/public/nocty-radio/"
        private const val CLIPS_PER_MOOD = 10
        private const val LONG_CLIPS_PER_VOICE = 5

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

        private val EXPRESSION_TAG_REGEX = Regex("\\[[^\\]]+\\]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
    }

    private val appContext = context.applicationContext

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val quotaPrefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(QUOTA_PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val noctyRadioCacheDir: File by lazy {
        File(context.cacheDir, "nocty_radio").apply { mkdirs() }
    }
    private val ttsCacheDir: File by lazy {
        File(context.cacheDir, "radio_dj_tts").apply { mkdirs() }
    }
    private val quotaMutex = Mutex()
    private val shuffleMutex = Mutex()

    private val shuffledBags = mutableMapOf<String, ArrayDeque<Int>>()
    private val lastClipIndexPerBucket = mutableMapOf<String, Int>()
    private var hasPlayedSessionOpener: Boolean = false
    private var lastBroadcastWasLongText: Boolean = false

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
     * Prepares a voiceover broadcast from Supabase Storage `nocty-radio` with automatic mood
     * detection, local cache (`cacheDir/nocty_radio/`), non-repeating shuffle, and `.mp3.mp3` -> `.mp3`
     * + `cewek` -> `cowok` fallbacks.
     */
    suspend fun prepareTransitionBroadcast(
        displayName: String,
        currentTrack: Track,
        nextTrack: Track?,
        repeatCount: Int,
        dailyStreak: Int,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean,
        emotionType: DetectedEmotionType? = null
    ): RadioDjBroadcastAsset? = withContext(Dispatchers.IO) {
        val hour24 = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isOpenerTurn = !hasPlayedSessionOpener
        val detectedMood = detectRadioMood(
            track = currentTrack,
            emotionType = emotionType,
            hour24 = hour24,
            repeatCount = repeatCount
        )

        // Special-moment Long-Text (25-45s) on mid/end transitions (never on session opener, never back-to-back)
        if (!isOpenerTurn && !lastBroadcastWasLongText && shouldTriggerLongText(detectedMood, currentTrack, emotionType)) {
            prepareSupabaseLongTextVoiceover(
                voiceStyle = voiceStyle,
                mood = detectedMood,
                currentTrack = currentTrack,
                isIndonesian = isIndonesian
            )?.let { longAsset ->
                lastBroadcastWasLongText = true
                return@withContext longAsset
            }
        }

        // Primary: Supabase Storage `nocty-radio` + local cache `cacheDir/nocty_radio/`
        prepareSupabaseRadioVoiceover(
            voiceStyle = voiceStyle,
            mood = detectedMood,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            isIndonesian = isIndonesian,
            isOpener = isOpenerTurn
        )?.let { supabaseAsset ->
            if (isOpenerTurn) {
                hasPlayedSessionOpener = true
            }
            lastBroadcastWasLongText = false
            return@withContext supabaseAsset
        }

        if (isOpenerTurn) {
            hasPlayedSessionOpener = true
        }
        lastBroadcastWasLongText = false

        // Emergency offline fallback: Edge Neural / system TTS so playback never breaks
        val safeName = cleanFirstName(displayName)
        val fallbackScript = buildPersonalShortCallout(
            firstName = safeName,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            repeatCount = repeatCount,
            voiceStyle = voiceStyle,
            mood = detectedMood,
            isIndonesian = isIndonesian
        )
        synthesizeViaRouteB(
            script = fallbackScript,
            subtitle = fallbackScript,
            category = detectedMood.code,
            isMiniPodcast = false,
            voiceStyle = voiceStyle,
            isCalmMood = detectedMood == NoctyRadioMood.NIGHT || detectedMood == NoctyRadioMood.CHILL,
            isIndonesian = isIndonesian
        )
    }

    /**
     * Immediately prepares a short sample clip for the "Tes Suara" button in Settings.
     * Picks CHILL/NIGHT for Cewek so the authentic female voiceover plays instead of falling back to Cowok.
     */
    suspend fun prepareTestVoicePreview(
        displayName: String,
        currentTrack: Track?,
        voiceStyle: RadioDjVoiceStyle,
        isIndonesian: Boolean
    ): RadioDjBroadcastAsset? = withContext(Dispatchers.IO) {
        val hour24 = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val previewMood = if (voiceStyle == RadioDjVoiceStyle.CEWEK) {
            if (hour24 >= 20 || hour24 < 6) NoctyRadioMood.NIGHT else NoctyRadioMood.CHILL
        } else {
            detectRadioMood(
                track = currentTrack,
                emotionType = null,
                hour24 = hour24,
                repeatCount = 1
            )
        }

        prepareSupabaseRadioVoiceover(
            voiceStyle = voiceStyle,
            mood = previewMood,
            currentTrack = currentTrack,
            nextTrack = null,
            isIndonesian = isIndonesian,
            isOpener = false
        )?.let { return@withContext it }

        val safeName = cleanFirstName(displayName)
        val previewScript = if (isIndonesian) {
            "Halo $safeName, ini tes suara penyiar ${voiceStyle.labelId} NOCTY Radio. Selamat menikmati musik tanpa jeda!"
        } else {
            "Hey $safeName, this is a NOCTY Radio ${voiceStyle.labelEn} host voice check. Enjoy your music!"
        }
        synthesizeViaRouteB(
            script = previewScript,
            subtitle = previewScript,
            category = previewMood.code,
            isMiniPodcast = false,
            voiceStyle = voiceStyle,
            isCalmMood = voiceStyle == RadioDjVoiceStyle.CEWEK,
            isIndonesian = isIndonesian
        )
    }

    /**
     * Automatically detects the most fitting NOCTY Radio mood based on the currently playing track's
     * mood/genre/title metadata, smart context emotion, and time-of-day fallback.
     */
    fun detectRadioMood(
        track: Track?,
        emotionType: DetectedEmotionType?,
        hour24: Int,
        repeatCount: Int = 1
    ): NoctyRadioMood {
        val meta = buildString {
            if (track != null) {
                append(track.moodTag).append(' ')
                append(track.genre.orEmpty()).append(' ')
                append(track.title).append(' ')
                append(track.album)
            }
        }.lowercase(Locale.US)

        val nightKeywords = listOf(
            "night", "malam", "midnight", "larut", "sad", "galau", "melanchol",
            "ballad", "ambient", "slowed", "sleep", "dream", "heartbreak",
            "r&b", "soul", "lullaby", "nostalgia"
        )
        val chillKeywords = listOf(
            "chill", "santai", "acoustic", "akustik", "indie", "folk",
            "coffee", "cafe", "soft", "easy", "groove", "senja", "sunset", "warm"
        )
        val focusKeywords = listOf(
            "focus", "fokus", "study", "work", "instrumental", "lofi", "lo-fi",
            "piano", "classical", "jazz", "coding", "reading", "deep focus", "synthwave"
        )
        val boostKeywords = listOf(
            "boost", "workout", "gym", "fitness", "run", "energetic", "semangat",
            "upbeat", "party", "dance", "edm", "electronic", "hip-hop", "hip hop",
            "rap", "rock", "punk", "phonk", "sped up", "funk", "hype", "disco"
        )

        val hasSpecificSongMood = when {
            nightKeywords.any { meta.contains(it) } -> NoctyRadioMood.NIGHT
            focusKeywords.any { meta.contains(it) } -> NoctyRadioMood.FOCUS
            chillKeywords.any { meta.contains(it) } -> NoctyRadioMood.CHILL
            boostKeywords.any { meta.contains(it) } -> NoctyRadioMood.BOOST
            meta.contains("pop") -> NoctyRadioMood.BOOST
            else -> null
        }

        if (hasSpecificSongMood != null) {
            return hasSpecificSongMood
        }

        // Secondary signal from SmartContextMoodDetector emotion
        when (emotionType) {
            DetectedEmotionType.MELANCHOLIC -> return NoctyRadioMood.NIGHT
            DetectedEmotionType.FOCUSED -> return NoctyRadioMood.FOCUS
            DetectedEmotionType.ENERGETIC_HAPPY,
            DetectedEmotionType.RESTLESS_NEED_REFRESH -> return NoctyRadioMood.BOOST
            DetectedEmotionType.CALM -> if (hour24 in 15..20) return NoctyRadioMood.CHILL
            null -> Unit
        }

        // Time-of-day fallback when track metadata is generic / absent
        return when {
            hour24 >= 21 || hour24 < 5 -> NoctyRadioMood.NIGHT
            hour24 in 5..9 -> NoctyRadioMood.BOOST
            hour24 in 10..15 -> NoctyRadioMood.FOCUS
            else -> NoctyRadioMood.CHILL
        }
    }

    private fun isDeepNightOrEmotionalMoment(
        mood: NoctyRadioMood,
        track: Track,
        emotionType: DetectedEmotionType?
    ): Boolean {
        if (mood == NoctyRadioMood.NIGHT || emotionType == DetectedEmotionType.MELANCHOLIC) {
            return true
        }
        val meta = "${track.moodTag} ${track.genre.orEmpty()} ${track.title} ${track.album}"
            .lowercase(Locale.US)
        val deepKeywords = listOf(
            "galau", "sad", "overthink", "capek", "lelah", "tired", "lonely",
            "heartbreak", "midnight", "larut", "melanchol", "hurt", "miss", "rain"
        )
        return deepKeywords.any { meta.contains(it) }
    }

    private fun shouldTriggerLongText(
        mood: NoctyRadioMood,
        track: Track,
        emotionType: DetectedEmotionType?
    ): Boolean {
        val chance = if (isDeepNightOrEmotionalMoment(mood, track, emotionType)) 70 else 25
        return kotlin.random.Random.nextInt(100) < chance
    }

    private suspend fun prepareSupabaseLongTextVoiceover(
        voiceStyle: RadioDjVoiceStyle,
        mood: NoctyRadioMood,
        currentTrack: Track?,
        isIndonesian: Boolean
    ): RadioDjBroadcastAsset? {
        val voicesToTry = if (voiceStyle == RadioDjVoiceStyle.CEWEK) {
            listOf(RadioDjVoiceStyle.CEWEK, RadioDjVoiceStyle.COWOK)
        } else {
            listOf(RadioDjVoiceStyle.COWOK, RadioDjVoiceStyle.CEWEK)
        }

        val subtitle = buildLongTextSubtitle(mood, currentTrack, isIndonesian)
        val sourceLabel = if (isIndonesian) "NOCTY Radio • Cerita Malam" else "NOCTY Radio • Deep Story"

        for (candidateVoice in voicesToTry) {
            val folder = "long"
            val prefix = if (candidateVoice == RadioDjVoiceStyle.CEWEK) "long_f" else "long_m"
            val bucketKey = "${candidateVoice.supabaseFolder}_long"
            val clipNum = nextShuffledClipNumber(
                bucketKey = bucketKey,
                minClip = 1,
                maxClip = LONG_CLIPS_PER_VOICE
            )
            val idxStr = "%02d".format(Locale.US, clipNum)
            val baseRelative = "${candidateVoice.supabaseFolder}/$folder/${prefix}_${idxStr}"
            val target = SupabaseRadioClipTarget(
                effectiveVoice = candidateVoice,
                mood = mood,
                folder = folder,
                prefix = prefix,
                clipNumber = clipNum,
                primaryRelativePath = "$baseRelative.mp3.mp3",
                fallbackRelativePath = "$baseRelative.mp3",
                cacheFileName = "${candidateVoice.supabaseFolder}_${folder}_${prefix}_${idxStr}.mp3"
            )
            val cachedFile = File(noctyRadioCacheDir, target.cacheFileName)
            if (cachedFile.exists() && cachedFile.length() >= 1_024L) {
                return RadioDjBroadcastAsset(
                    audioFile = cachedFile,
                    subtitleText = subtitle,
                    category = "${mood.code}_long",
                    isMiniPodcast = false,
                    sourceLabel = sourceLabel,
                    workerCallsUsedToday = getWorkerCallsUsedToday()
                )
            }
            val downloaded = downloadClipToCache(target, cachedFile)
            if (downloaded != null && downloaded.exists() && downloaded.length() >= 1_024L) {
                return RadioDjBroadcastAsset(
                    audioFile = downloaded,
                    subtitleText = subtitle,
                    category = "${mood.code}_long",
                    isMiniPodcast = false,
                    sourceLabel = sourceLabel,
                    workerCallsUsedToday = getWorkerCallsUsedToday()
                )
            }
            findAnyCachedSupabaseClip(
                voiceFolder = candidateVoice.supabaseFolder,
                folder = folder,
                prefix = prefix,
                avoidClipNumber = clipNum
            )?.let { localCached ->
                return RadioDjBroadcastAsset(
                    audioFile = localCached,
                    subtitleText = subtitle,
                    category = "${mood.code}_long",
                    isMiniPodcast = false,
                    sourceLabel = sourceLabel,
                    workerCallsUsedToday = getWorkerCallsUsedToday()
                )
            }
        }
        return null
    }

    private suspend fun prepareSupabaseRadioVoiceover(
        voiceStyle: RadioDjVoiceStyle,
        mood: NoctyRadioMood,
        currentTrack: Track?,
        nextTrack: Track?,
        isIndonesian: Boolean,
        isOpener: Boolean = false
    ): RadioDjBroadcastAsset? {
        val target = buildClipTarget(voiceStyle = voiceStyle, mood = mood, isOpener = isOpener)
        val cachedFile = File(noctyRadioCacheDir, target.cacheFileName)
        val subtitle = buildSupabaseMoodSubtitle(
            mood = mood,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            isIndonesian = isIndonesian
        )
        val moodLabel = if (isIndonesian) mood.labelId else mood.labelEn
        val sourceLabel = "NOCTY Radio • $moodLabel"

        // 1. Direct local cache hit (zero network)
        if (cachedFile.exists() && cachedFile.length() >= 1_024L) {
            return RadioDjBroadcastAsset(
                audioFile = cachedFile,
                subtitleText = subtitle,
                category = mood.code,
                isMiniPodcast = false,
                sourceLabel = sourceLabel,
                workerCallsUsedToday = getWorkerCallsUsedToday()
            )
        }

        // 2. Download from Supabase Storage with automatic `.mp3.mp3` -> `.mp3` 404 fallback
        val downloaded = downloadClipToCache(target, cachedFile)
        if (downloaded != null && downloaded.exists() && downloaded.length() >= 1_024L) {
            return RadioDjBroadcastAsset(
                audioFile = downloaded,
                subtitleText = subtitle,
                category = mood.code,
                isMiniPodcast = false,
                sourceLabel = sourceLabel,
                workerCallsUsedToday = getWorkerCallsUsedToday()
            )
        }

        // 3. Offline cache fallback for same voice + mood in `cacheDir/nocty_radio/`
        //    (never pick opener *_01 during mid/end queue transitions)
        findAnyCachedSupabaseClip(
            voiceFolder = target.effectiveVoice.supabaseFolder,
            folder = target.folder,
            prefix = target.prefix,
            avoidClipNumber = target.clipNumber,
            excludeClipNumbers = if (isOpener) emptySet() else setOf(1)
        )?.let { localCached ->
            return RadioDjBroadcastAsset(
                audioFile = localCached,
                subtitleText = subtitle,
                category = mood.code,
                isMiniPodcast = false,
                sourceLabel = sourceLabel,
                workerCallsUsedToday = getWorkerCallsUsedToday()
            )
        }

        return null
    }

    private suspend fun buildClipTarget(
        voiceStyle: RadioDjVoiceStyle,
        mood: NoctyRadioMood,
        isOpener: Boolean
    ): SupabaseRadioClipTarget {
        val cewekFolder = mood.cewekFolder
        val cewekPrefix = mood.cewekPrefix
        val useCewek = voiceStyle == RadioDjVoiceStyle.CEWEK && cewekFolder != null && cewekPrefix != null

        val effectiveVoice = if (useCewek) RadioDjVoiceStyle.CEWEK else RadioDjVoiceStyle.COWOK
        val folder = if (useCewek && cewekFolder != null) cewekFolder else mood.cowokFolder
        val prefix = if (useCewek && cewekPrefix != null) cewekPrefix else mood.cowokPrefix
        val clipNum = if (isOpener) {
            1
        } else {
            val bucketKey = "${effectiveVoice.supabaseFolder}_${mood.code}_trans"
            nextShuffledClipNumber(bucketKey = bucketKey, minClip = 2, maxClip = CLIPS_PER_MOOD)
        }
        val idxStr = "%02d".format(Locale.US, clipNum)

        val baseRelative = "${effectiveVoice.supabaseFolder}/$folder/${prefix}_${idxStr}"
        return SupabaseRadioClipTarget(
            effectiveVoice = effectiveVoice,
            mood = mood,
            folder = folder,
            prefix = prefix,
            clipNumber = clipNum,
            primaryRelativePath = "$baseRelative.mp3.mp3",
            fallbackRelativePath = "$baseRelative.mp3",
            cacheFileName = "${effectiveVoice.supabaseFolder}_${folder}_${prefix}_${idxStr}.mp3"
        )
    }

    private suspend fun nextShuffledClipNumber(
        bucketKey: String,
        minClip: Int = 1,
        maxClip: Int = CLIPS_PER_MOOD
    ): Int = shuffleMutex.withLock {
        val bag = shuffledBags.getOrPut(bucketKey) { ArrayDeque() }
        val last = lastClipIndexPerBucket[bucketKey]
        if (bag.isEmpty()) {
            val fresh = (minClip..maxClip).shuffled().toMutableList()
            if (last != null && fresh.size > 1 && fresh.first() == last) {
                val swapIdx = (1 until fresh.size).random()
                val tmp = fresh[0]
                fresh[0] = fresh[swapIdx]
                fresh[swapIdx] = tmp
            }
            bag.addAll(fresh)
        }
        val picked = bag.removeFirst()
        lastClipIndexPerBucket[bucketKey] = picked
        picked
    }

    private fun downloadClipToCache(target: SupabaseRadioClipTarget, destFile: File): File? {
        val primaryUrl = "$SUPABASE_RADIO_BASE_URL${target.primaryRelativePath}"
        val fallbackUrl = "$SUPABASE_RADIO_BASE_URL${target.fallbackRelativePath}"

        val firstAttempt = fetchBytesFromUrl(primaryUrl)
        val bytes = when {
            firstAttempt.bytes != null -> firstAttempt.bytes
            firstAttempt.statusCode == 404 -> {
                Log.i(TAG, "Supabase 404 for ${target.primaryRelativePath}, falling back to ${target.fallbackRelativePath}")
                fetchBytesFromUrl(fallbackUrl).bytes
            }
            else -> null
        } ?: return null

        if (bytes.size < 1_024) return null

        return runCatching {
            val tempFile = File(noctyRadioCacheDir, "${destFile.name}.tmp")
            tempFile.writeBytes(bytes)
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                destFile.writeBytes(bytes)
                tempFile.delete()
            }
            destFile
        }.onFailure {
            Log.w(TAG, "Failed writing NOCTY Radio cache ${destFile.name}: ${it.message}")
        }.getOrNull()
    }

    private data class HttpBytesResult(val statusCode: Int, val bytes: ByteArray?)

    private fun fetchBytesFromUrl(url: String): HttpBytesResult {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "audio/mpeg, audio/*")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use HttpBytesResult(resp.code, null)
                }
                val data = resp.body?.bytes()
                HttpBytesResult(resp.code, data)
            }
        }.onFailure {
            Log.w(TAG, "Supabase Radio fetch failed ($url): ${it.message}")
        }.getOrDefault(HttpBytesResult(-1, null))
    }

    private fun findAnyCachedSupabaseClip(
        voiceFolder: String,
        folder: String,
        prefix: String,
        avoidClipNumber: Int,
        excludeClipNumbers: Set<Int> = emptySet()
    ): File? {
        val namePrefix = "${voiceFolder}_${folder}_${prefix}_"
        val excludedSuffixes = excludeClipNumbers.map { "%02d.mp3".format(Locale.US, it) }
        val files = noctyRadioCacheDir.listFiles { file ->
            file.name.startsWith(namePrefix) &&
                file.name.endsWith(".mp3") &&
                file.length() >= 1_024L &&
                excludedSuffixes.none { suffix -> file.name.endsWith(suffix) }
        }?.toList().orEmpty()
        if (files.isEmpty()) return null
        val avoidStr = "%02d.mp3".format(Locale.US, avoidClipNumber)
        val nonRepeat = files.filterNot { it.name.endsWith(avoidStr) }
        return (if (nonRepeat.isNotEmpty()) nonRepeat else files).randomOrNull()
    }

    /**
     * Generates a 20-40 second Mini-Podcast Recap (~350-500 chars) summarizing user name,
     * top artist this week, and listening habit. Routed to Edge Neural (0 ElevenLabs quota).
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
            isCalmMood = voiceStyle == RadioDjVoiceStyle.CEWEK,
            isIndonesian = isIndonesian
        )
    }

    private suspend fun synthesizeViaRouteB(
        script: String,
        subtitle: String,
        category: String,
        isMiniPodcast: Boolean,
        voiceStyle: RadioDjVoiceStyle,
        isCalmMood: Boolean,
        isIndonesian: Boolean
    ): RadioDjBroadcastAsset? {
        val cleanSub = cleanSubtitleText(subtitle)
        val voiceName = when {
            !isIndonesian -> if (voiceStyle == RadioDjVoiceStyle.CEWEK) "en-US-JennyNeural" else "en-US-GuyNeural"
            else -> voiceStyle.edgeVoiceName
        }

        val edgeFile = synthesizeEdgeNeuralMp3(
            text = cleanSub,
            voiceName = voiceName,
            isCalmStyle = isCalmMood || voiceStyle == RadioDjVoiceStyle.CEWEK
        )
        if (edgeFile != null && edgeFile.exists() && edgeFile.length() >= 512L) {
            return RadioDjBroadcastAsset(
                audioFile = edgeFile,
                subtitleText = cleanSub,
                category = category,
                isMiniPodcast = isMiniPodcast,
                sourceLabel = "NOCTY Radio (${voiceStyle.labelId})",
                workerCallsUsedToday = getWorkerCallsUsedToday()
            )
        }

        val ttsWav = synthesizeAndroidTtsFallback(
            text = cleanSub,
            isIndonesian = isIndonesian,
            isCalmStyle = isCalmMood || voiceStyle == RadioDjVoiceStyle.CEWEK
        ) ?: return null

        return RadioDjBroadcastAsset(
            audioFile = ttsWav,
            subtitleText = cleanSub,
            category = category,
            isMiniPodcast = isMiniPodcast,
            sourceLabel = "NOCTY Radio Offline",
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

    private fun buildSupabaseMoodSubtitle(
        mood: NoctyRadioMood,
        currentTrack: Track?,
        nextTrack: Track?,
        isIndonesian: Boolean
    ): String {
        val shortTitle = currentTrack?.title?.take(24)?.trim()?.takeIf { it.isNotBlank() } ?: "NOCTY Radio"
        val nextTitle = nextTrack?.title?.take(22)?.trim()
        return if (isIndonesian) {
            when (mood) {
                NoctyRadioMood.CHILL -> "Vibe santai mengiringi $shortTitle bersama penyiar NOCTY Radio."
                NoctyRadioMood.NIGHT -> "Sesi larut malam di NOCTY Radio, menikmati alunan $shortTitle."
                NoctyRadioMood.BOOST -> "Energi penuh menyala! Terus lanjut bareng $shortTitle di NOCTY Radio."
                NoctyRadioMood.FOCUS -> "Mode fokus aktif — menjaga ritme produktif kamu tetap tenang."
                NoctyRadioMood.UMUM -> if (nextTitle != null) {
                    "Transisi mulus dari $shortTitle menuju $nextTitle di NOCTY Radio."
                } else {
                    "Kamu lagi mendengarkan NOCTY Radio, musik tanpa jeda sesuai suasana."
                }
            }
        } else {
            when (mood) {
                NoctyRadioMood.CHILL -> "Easy chill flow with $shortTitle on NOCTY Radio."
                NoctyRadioMood.NIGHT -> "Late-night NOCTY Radio session with $shortTitle."
                NoctyRadioMood.BOOST -> "Keeping the energy high with $shortTitle on NOCTY Radio."
                NoctyRadioMood.FOCUS -> "Deep focus flow — keeping your listening rhythm steady."
                NoctyRadioMood.UMUM -> if (nextTitle != null) {
                    "Gliding smoothly from $shortTitle into $nextTitle on NOCTY Radio."
                } else {
                    "Tuned into NOCTY Radio, adapting seamlessly to your track."
                }
            }
        }
    }

    private fun buildLongTextSubtitle(
        mood: NoctyRadioMood,
        currentTrack: Track?,
        isIndonesian: Boolean
    ): String {
        val shortTitle = currentTrack?.title?.take(24)?.trim()?.takeIf { it.isNotBlank() } ?: "lagu ini"
        return if (isIndonesian) {
            when (mood) {
                NoctyRadioMood.NIGHT -> "Sesi cerita larut malam NOCTY Radio, menemani $shortTitle tanpa terburu-buru."
                else -> "Jeda sejenak di NOCTY Radio — ruang tenang menemani alunan $shortTitle."
            }
        } else {
            when (mood) {
                NoctyRadioMood.NIGHT -> "Late-night NOCTY Radio story, taking an unhurried moment with $shortTitle."
                else -> "Taking a quiet pause on NOCTY Radio alongside $shortTitle."
            }
        }
    }

    private fun buildPersonalShortCallout(
        firstName: String,
        currentTrack: Track,
        nextTrack: Track?,
        repeatCount: Int,
        voiceStyle: RadioDjVoiceStyle,
        mood: NoctyRadioMood,
        isIndonesian: Boolean
    ): String {
        val shortTitle = currentTrack.title.take(22).trim()
        val shortArtist = currentTrack.artist.substringBefore(",").take(16).trim()
        val raw = if (isIndonesian) {
            when {
                repeatCount >= 3 ->
                    "Hei $firstName, lagu '$shortTitle' udah diputar $repeatCount kali. Belum move on ya?"
                mood == NoctyRadioMood.NIGHT && nextTrack != null ->
                    "Malam $firstName, habis $shortTitle kita lanjut ke ${nextTrack.title.take(20)}."
                nextTrack != null ->
                    "Hai $firstName, habis $shortArtist kita lanjut ke ${nextTrack.title.take(18)} di NOCTY Radio."
                voiceStyle == RadioDjVoiceStyle.CEWEK ->
                    "Hai $firstName, nikmatin alunan $shortTitle bareng NOCTY Radio."
                else ->
                    "Hei $firstName, nikmatin $shortTitle bareng NOCTY Radio sekarang."
            }
        } else {
            when {
                repeatCount >= 3 ->
                    "Hey $firstName, '$shortTitle' is on repeat ${repeatCount}x today."
                mood == NoctyRadioMood.NIGHT && nextTrack != null ->
                    "Evening $firstName, fading from $shortTitle right into ${nextTrack.title.take(20)}."
                nextTrack != null ->
                    "Hey $firstName, up next after $shortArtist is ${nextTrack.title.take(20)}."
                else ->
                    "Hey $firstName, vibing to $shortTitle on NOCTY Radio."
            }
        }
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
            if (voiceStyle == RadioDjVoiceStyle.CEWEK) {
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
            if (voiceStyle == RadioDjVoiceStyle.CEWEK) {
                "Welcome to your NOCTY mini podcast, $firstName. This week your headphones kept coming " +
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
