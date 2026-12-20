package com.example.data.remote

import android.content.Context
import com.example.data.model.SmartMoodContextState
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class MusicRegion {
    INDONESIA,
    WESTERN,
    KOREAN_JAPANESE,
    GLOBAL
}

@Serializable
data class RadioSessionTrackEntry(
    val trackId: String,
    val normalizedKey: String,
    val titleNormalized: String,
    val videoId: String? = null,
    val title: String,
    val artist: String,
    val primaryArtistNormalized: String,
    val genre: String? = null,
    val album: String = "",
    val region: String = MusicRegion.GLOBAL.name,
    val eraBucket: String? = null,
    val vibeTokens: List<String> = emptyList(),
    val positiveWeight: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class RadioArtistPenalty(
    val artistNormalized: String,
    val skipCount: Int,
    val lastSkippedAtMs: Long
)

@Serializable
data class RadioSessionLogSnapshot(
    val recentPlayed: List<RadioSessionTrackEntry> = emptyList(),
    val positiveTracks: List<RadioSessionTrackEntry> = emptyList(),
    val hardSkippedKeys: List<String> = emptyList(),
    val artistPenalties: List<RadioArtistPenalty> = emptyList(),
    val vibePenalties: Map<String, Int> = emptyMap(),
    val updatedAtMs: Long = 0L
)

data class RadioSessionContext(
    val primarySeed: Track,
    val seedRegion: MusicRegion,
    val seedEra: String?,
    val seedVibeTokens: Set<String>,
    val recentHistoryTracks: List<RadioSessionTrackEntry>,
    val positiveBoostSeeds: List<RadioSessionTrackEntry>,
    val positiveArtists: Map<String, Int>,
    val positiveVibeTokens: Map<String, Int>,
    val hardSkippedKeys: Set<String>,
    val penalizedArtists: Map<String, Int>,
    val penalizedVibeTokens: Map<String, Int>,
    val recentPlayedKeys: Set<String>,
    val recentPlayedTitleOnlyKeys: Set<String>,
    val recentPlayedVideoIds: Set<String>
)

/**
 * Lightweight persistent + in-memory ring buffer storing real-time listening signals
 * (recently played tracks, >70% full listens, replays, likes, and <20s hard skips).
 * Scoped exclusively to the Unlimited Radio / Autoplay Queue engine.
 */
class RadioSessionContextStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val lock = Any()
    @Volatile
    private var isLoaded = false
    private val recentPlayed = ArrayDeque<RadioSessionTrackEntry>()
    private val positiveTracks = ArrayDeque<RadioSessionTrackEntry>()
    private val hardSkippedKeys = ArrayDeque<String>()
    private val artistPenalties = mutableMapOf<String, RadioArtistPenalty>()
    private val vibePenalties = mutableMapOf<String, Int>()

    init {
        ioScope.launch {
            synchronized(lock) {
                ensureLoadedLocked()
            }
        }
    }

    fun recordTrackStart(track: Track) {
        val entry = toEntry(track)
        synchronized(lock) {
            ensureLoadedLocked()
            val isReplay = recentPlayed.any {
                it.normalizedKey == entry.normalizedKey ||
                    (!entry.videoId.isNullOrBlank() && it.videoId == entry.videoId)
            }
            recentPlayed.removeAll { it.normalizedKey == entry.normalizedKey }
            recentPlayed.addLast(entry)
            while (recentPlayed.size > MAX_RECENT_PLAYED) {
                recentPlayed.removeFirst()
            }
            if (isReplay) {
                addPositiveWeightLocked(entry, weightDelta = 2)
            }
            persistLocked()
        }
    }

    fun recordReplay(track: Track) {
        val entry = toEntry(track)
        synchronized(lock) {
            ensureLoadedLocked()
            addPositiveWeightLocked(entry, weightDelta = 2)
            persistLocked()
        }
    }

    fun recordPositiveListen70Percent(track: Track) {
        val entry = toEntry(track)
        synchronized(lock) {
            ensureLoadedLocked()
            addPositiveWeightLocked(entry, weightDelta = 2)
            // Soften penalty if user finishes >70% of a previously penalized artist
            val existingPenalty = artistPenalties[entry.primaryArtistNormalized]
            if (existingPenalty != null) {
                if (existingPenalty.skipCount <= 1) {
                    artistPenalties.remove(entry.primaryArtistNormalized)
                } else {
                    artistPenalties[entry.primaryArtistNormalized] = existingPenalty.copy(
                        skipCount = existingPenalty.skipCount - 1
                    )
                }
            }
            persistLocked()
        }
    }

    fun recordLiked(track: Track, isNowFavorite: Boolean) {
        if (!isNowFavorite) return
        val entry = toEntry(track)
        synchronized(lock) {
            ensureLoadedLocked()
            addPositiveWeightLocked(entry, weightDelta = 3)
            artistPenalties.remove(entry.primaryArtistNormalized)
            persistLocked()
        }
    }

    fun recordHardSkip(track: Track) {
        val entry = toEntry(track)
        val now = System.currentTimeMillis()
        synchronized(lock) {
            ensureLoadedLocked()
            hardSkippedKeys.removeAll { it == entry.normalizedKey }
            hardSkippedKeys.addLast(entry.normalizedKey)
            while (hardSkippedKeys.size > MAX_HARD_SKIPS) {
                hardSkippedKeys.removeFirst()
            }

            if (entry.primaryArtistNormalized.isNotBlank()) {
                val prev = artistPenalties[entry.primaryArtistNormalized]
                val nextCount = ((prev?.skipCount ?: 0) + 1).coerceAtMost(5)
                artistPenalties[entry.primaryArtistNormalized] = RadioArtistPenalty(
                    artistNormalized = entry.primaryArtistNormalized,
                    skipCount = nextCount,
                    lastSkippedAtMs = now
                )
            }

            for (token in entry.vibeTokens) {
                val next = ((vibePenalties[token] ?: 0) + 1).coerceAtMost(6)
                vibePenalties[token] = next
            }

            // Reduce any positive weight on hard-skipped track
            positiveTracks.removeAll { it.normalizedKey == entry.normalizedKey }
            persistLocked()
        }
    }

    fun wasRecentlyPlayed(track: Track): Boolean {
        val key = RadioTextNormalizer.normalizedTrackKey(track)
        val vid = RadioTextNormalizer.extractVideoId(track)
        synchronized(lock) {
            ensureLoadedLocked()
            return recentPlayed.any {
                it.normalizedKey == key || (!vid.isNullOrBlank() && it.videoId == vid)
            }
        }
    }

    fun buildSessionContext(
        primarySeed: Track,
        mood: SmartMoodContextState,
        extraCompletedTracks: List<Track> = emptyList(),
        extraSkippedTracks: List<Track> = emptyList(),
        likedTrackIds: Set<String> = emptySet()
    ): RadioSessionContext {
        val seedEntry = toEntry(primarySeed)
        val seedRegion = MusicRegion.valueOf(seedEntry.region)
        val seedTokens = buildSet {
            addAll(seedEntry.vibeTokens)
            mood.subgenreHints.forEach { hint ->
                hint.lowercase().split(" ").filter { it.length >= 3 }.forEach { add(it) }
            }
        }

        synchronized(lock) {
            ensureLoadedLocked()
            val now = System.currentTimeMillis()
            // Prune stale session entries older than 12 hours
            if (recentPlayed.isNotEmpty() && now - recentPlayed.last().timestampMs > SESSION_TTL_MS) {
                recentPlayed.clear()
                positiveTracks.clear()
                hardSkippedKeys.clear()
                artistPenalties.clear()
                vibePenalties.clear()
                persistLocked()
            }

            val recentTail = recentPlayed
                .filter { it.normalizedKey != seedEntry.normalizedKey }
                .takeLast(5)

            val combinedPositive = LinkedHashMap<String, RadioSessionTrackEntry>()
            for (pos in positiveTracks) {
                combinedPositive[pos.normalizedKey] = pos
            }
            for (tr in extraCompletedTracks) {
                val e = toEntry(tr)
                val bonus = if (tr.id in likedTrackIds || tr.isFavorite) 3 else 1
                val prev = combinedPositive[e.normalizedKey]
                combinedPositive[e.normalizedKey] = e.copy(
                    positiveWeight = ((prev?.positiveWeight ?: 0) + bonus).coerceAtMost(8)
                )
            }
            if (primarySeed.id in likedTrackIds || primarySeed.isFavorite) {
                val prev = combinedPositive[seedEntry.normalizedKey]
                combinedPositive[seedEntry.normalizedKey] = seedEntry.copy(
                    positiveWeight = ((prev?.positiveWeight ?: 0) + 2).coerceAtMost(8)
                )
            }

            val positiveList = combinedPositive.values
                .sortedByDescending { it.positiveWeight * 1_000_000L + (it.timestampMs / 1_000L) }
                .take(8)

            val posArtists = mutableMapOf<String, Int>()
            val posVibe = mutableMapOf<String, Int>()
            for (entry in positiveList) {
                if (entry.primaryArtistNormalized.isNotBlank()) {
                    posArtists[entry.primaryArtistNormalized] =
                        (posArtists[entry.primaryArtistNormalized] ?: 0) + entry.positiveWeight.coerceAtLeast(1)
                }
                for (tok in entry.vibeTokens) {
                    posVibe[tok] = (posVibe[tok] ?: 0) + entry.positiveWeight.coerceAtLeast(1)
                }
            }

            val skippedKeysSet = hardSkippedKeys.toMutableSet()
            val artistPenMap = artistPenalties.mapValues { it.value.skipCount }.toMutableMap()
            val vibePenMap = vibePenalties.toMutableMap()
            for (sk in extraSkippedTracks) {
                val se = toEntry(sk)
                skippedKeysSet += se.normalizedKey
                if (se.primaryArtistNormalized.isNotBlank()) {
                    artistPenMap[se.primaryArtistNormalized] =
                        ((artistPenMap[se.primaryArtistNormalized] ?: 0) + 1).coerceAtLeast(1)
                }
                for (tok in se.vibeTokens) {
                    vibePenMap[tok] = ((vibePenMap[tok] ?: 0) + 1).coerceAtLeast(1)
                }
            }

            return RadioSessionContext(
                primarySeed = primarySeed,
                seedRegion = seedRegion,
                seedEra = seedEntry.eraBucket,
                seedVibeTokens = seedTokens,
                recentHistoryTracks = recentTail,
                positiveBoostSeeds = positiveList,
                positiveArtists = posArtists,
                positiveVibeTokens = posVibe,
                hardSkippedKeys = skippedKeysSet,
                penalizedArtists = artistPenMap,
                penalizedVibeTokens = vibePenMap,
                recentPlayedKeys = recentPlayed.map { it.normalizedKey }.toSet(),
                recentPlayedTitleOnlyKeys = recentPlayed.map { it.titleNormalized }.filter { it.isNotBlank() }.toSet(),
                recentPlayedVideoIds = recentPlayed.mapNotNull { it.videoId?.takeIf(String::isNotBlank) }.toSet()
            )
        }
    }

    private fun addPositiveWeightLocked(entry: RadioSessionTrackEntry, weightDelta: Int) {
        val existing = positiveTracks.firstOrNull { it.normalizedKey == entry.normalizedKey }
        val newWeight = ((existing?.positiveWeight ?: 0) + weightDelta).coerceAtMost(8)
        positiveTracks.removeAll { it.normalizedKey == entry.normalizedKey }
        positiveTracks.addLast(
            entry.copy(
                positiveWeight = newWeight,
                timestampMs = System.currentTimeMillis()
            )
        )
        while (positiveTracks.size > MAX_POSITIVE_TRACKS) {
            positiveTracks.removeFirst()
        }
    }

    private fun ensureLoadedLocked() {
        if (isLoaded) return
        isLoaded = true
        val raw = prefs.getString(KEY_LOG_SNAPSHOT, null)?.takeIf { it.isNotBlank() } ?: return
        val snapshot = runCatching { json.decodeFromString<RadioSessionLogSnapshot>(raw) }.getOrNull() ?: return
        val now = System.currentTimeMillis()
        if (snapshot.updatedAtMs > 0L && now - snapshot.updatedAtMs > SESSION_TTL_MS) {
            return
        }
        recentPlayed.clear()
        recentPlayed.addAll(snapshot.recentPlayed.takeLast(MAX_RECENT_PLAYED))
        positiveTracks.clear()
        positiveTracks.addAll(snapshot.positiveTracks.takeLast(MAX_POSITIVE_TRACKS))
        hardSkippedKeys.clear()
        hardSkippedKeys.addAll(snapshot.hardSkippedKeys.takeLast(MAX_HARD_SKIPS))
        artistPenalties.clear()
        snapshot.artistPenalties.forEach { artistPenalties[it.artistNormalized] = it }
        vibePenalties.clear()
        vibePenalties.putAll(snapshot.vibePenalties)
    }

    private fun persistLocked() {
        val snapshot = RadioSessionLogSnapshot(
            recentPlayed = recentPlayed.toList(),
            positiveTracks = positiveTracks.toList(),
            hardSkippedKeys = hardSkippedKeys.toList(),
            artistPenalties = artistPenalties.values.toList(),
            vibePenalties = vibePenalties.toMap(),
            updatedAtMs = System.currentTimeMillis()
        )
        runCatching {
            prefs.edit().putString(KEY_LOG_SNAPSHOT, json.encodeToString(snapshot)).apply()
        }
    }

    private fun toEntry(track: Track): RadioSessionTrackEntry {
        return RadioSessionTrackEntry(
            trackId = track.id,
            normalizedKey = RadioTextNormalizer.normalizedTrackKey(track),
            titleNormalized = RadioTextNormalizer.normalizeTitle(track.title),
            videoId = RadioTextNormalizer.extractVideoId(track),
            title = track.title,
            artist = track.artist,
            primaryArtistNormalized = RadioTextNormalizer.primaryArtistNormalized(track.artist),
            genre = track.genre,
            album = track.album,
            region = RadioTextNormalizer.inferRegion(track).name,
            eraBucket = RadioTextNormalizer.inferEraBucket(track),
            vibeTokens = RadioTextNormalizer.extractVibeTokens(track),
            positiveWeight = if (track.isFavorite) 2 else 0,
            timestampMs = System.currentTimeMillis()
        )
    }

    companion object {
        private const val PREFS_NAME = "nocty_radio_session_log_v1"
        private const val KEY_LOG_SNAPSHOT = "snapshot_json"
        private const val MAX_RECENT_PLAYED = 60
        private const val MAX_POSITIVE_TRACKS = 30
        private const val MAX_HARD_SKIPS = 40
        private const val SESSION_TTL_MS = 12 * 60 * 60 * 1000L
    }
}

object RadioTextNormalizer {

    private val parenTagsRegex = Regex(
        "\\s*[\\(\\[]" +
            "(?:official\\s*(?:music\\s*)?(?:video|audio|lyric(?:s)?\\s*video|visualizer)|" +
            "lyric(?:s)?\\s*(?:video)?|lirik|audio|music\\s*video|mv|hd|hq|4k|" +
            "(?:\\d{4}\\s*)?remaster(?:ed)?(?:\\s*\\d{4})?|" +
            "feat\\.?[^\\)\\]]*|ft\\.?[^\\)\\]]*|with\\s+[^\\)\\]]*|from\\s+[^\\)\\]]*|" +
            "live[^\\)\\]]*|acoustic[^\\)\\]]*|unplugged[^\\)\\]]*|session[^\\)\\]]*|" +
            "radio\\s*edit|single\\s*version|album\\s*version|explicit|clean|deluxe|bonus\\s*track)" +
            "[^\\)\\]]*[\\)\\]]",
        RegexOption.IGNORE_CASE
    )

    private val anyBracketFeatureRegex = Regex(
        "\\s*[\\(\\[](?:feat|ft|with|from)\\.?\\s+[^\\)\\]]+[\\)\\]]",
        RegexOption.IGNORE_CASE
    )

    private val dashSuffixRegex = Regex(
        "\\s*[-–—]\\s*(?:(?:\\d{4}\\s*)?remaster(?:ed)?(?:\\s*\\d{4})?|live.*|acoustic.*|unplugged.*|single(?:\\s*version)?|album(?:\\s*version)?|radio\\s*edit|official\\s*(?:audio|video)|topic|explicit|clean).*$",
        RegexOption.IGNORE_CASE
    )

    private val featInlineRegex = Regex(
        "\\s+(?:feat\\.?|ft\\.)\\s+.*$",
        RegexOption.IGNORE_CASE
    )

    private val yearRegex = Regex("\\b(19[6-9]\\d|20[0-2]\\d)\\b")

    private val indonesianWords = setOf(
        "aku", "kamu", "kau", "kita", "kami", "dia", "mereka", "cinta", "rindu", "hati", "jiwa",
        "senja", "malam", "hujan", "luka", "pulang", "bintang", "rasa", "kasih", "sepi", "kenangan",
        "tak", "yang", "untuk", "selalu", "jangan", "pergi", "tentang", "langit", "bayang", "pelangi",
        "suara", "doa", "bersama", "bahagia", "sakit", "patah", "menunggu", "kembali", "monokrom",
        "jakarta", "bandung", "nusantara", "indonesia", "indo", "galau", "nyaman", "hilang", "jauh",
        "dekat", "meski", "bila", "saat", "nanti", "masih", "sudah", "belum", "ingin", "berdua",
        "sendiri", "waktu", "mimpi", "cahaya", "gelap", "terang", "tangis", "senyum", "janji",
        "percaya", "bertahan", "lepaskan", "mengerti", "peluk", "hangat", "dingin", "angin", "laut",
        "jalan", "cerita", "kisah", "lagu", "duka", "suka", "sayang", "selamat", "tinggal", "purnama",
        "asmara", "duhai", "kini", "esok", "terakhir", "pertama", "sempurna", "sebuah", "penjaga",
        "berakhir", "menghilang", "terluka", "sejauh", "merayakan", "membasuh", "secukupnya", "evaluasi"
    )

    private val indonesianArtistTokens = setOf(
        "tulus", "hindia", "feast", "pamungkas", "fiersa", "nadin amizah", "sal priadi", "kunto aji",
        "raisa", "isyana", "sheila on 7", "dewa 19", "noah", "peterpan", "payung teduh", "fourtwnty",
        "barasuara", "reality club", "lomba sihir", "bernadya", "mahalini", "tiara andini", "lyodra",
        "rizky febian", "juicy luicy", "for revenge", "last child", "hivi", "maliq", "efek rumah kaca",
        "danilla", "ardhito pramono", "feby putri", "dere", "idgitaf", "ghea indrawari", "maudy ayunda",
        "afgan", "rossa", "judika", "budi doremi", "virgoun", "anji", "ungu", "slank", "iwan fals",
        "chrisye", "glenn fredly", "yura yunita", "nadhif basalamah", "perunggu", "the adams", "mocca",
        "keisya levronka", "raima laode", "fabio asher", "anggi marito", "coldiac", "eleventwelfth",
        "adrian khalif", "teddy adhitya", "gangga", "rendy pandugo", "petra sihombing", "kaleb j",
        "jaz", "isyana sarasvati", "vierratale", "nidji", "d masiv", "let's", "geisha", "kotak",
        "wali", "armada", "ada band", "padi", "gigi", "kahitna", "yovie", "andmesh", "denny caknan",
        "happy asmara", "ndarboy", "guyon waton", "aftershine"
    )

    private val westernGenreTokens = setOf(
        "r&b", "rnb", "soul", "hip hop", "hip-hop", "rap", "trap", "drill", "country", "rock",
        "metal", "punk", "synthwave", "dream pop", "bedroom pop", "shoegaze", "uk", "american"
    )

    private val canonicalVibeKeywords = listOf(
        "indie", "pop", "acoustic", "akustik", "ballad", "balada", "galau", "sad", "mellow",
        "chill", "lofi", "lo-fi", "r&b", "rnb", "soul", "jazz", "hip hop", "hip-hop", "rap",
        "rock", "alternative", "alt", "folk", "electronic", "synth", "dance", "upbeat", "happy",
        "late night", "malam", "ambient", "bedroom", "dangdut", "koplo", "jawa", "indo", "indonesia"
    )

    fun extractVideoId(track: Track): String? =
        track.videoId?.trim()?.takeIf { it.isNotBlank() }
            ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")?.takeIf { it.isNotBlank() }

    fun primaryArtistClean(raw: String): String =
        raw.split(",", "&", "feat.", "ft.", " x ", " X ", "×", ";")
            .firstOrNull()
            ?.replace(Regex("\\s*-\\s*topic$", RegexOption.IGNORE_CASE), "")
            ?.trim()
            .orEmpty()

    fun primaryArtistNormalized(raw: String): String =
        primaryArtistClean(raw)
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun normalizeTitle(rawTitle: String): String {
        var working = rawTitle.trim()
        // Iteratively strip trailing/nested official/version annotations
        repeat(3) {
            working = working
                .replace(parenTagsRegex, " ")
                .replace(anyBracketFeatureRegex, " ")
                .replace(dashSuffixRegex, "")
                .replace(featInlineRegex, "")
                .trim()
        }
        // Strip remaining generic brackets like [Explicit] or (2022)
        working = working
            .replace(Regex("\\s*\\([^)]*(?:video|audio|lyric|remaster|version|edit|topic|session|live)[^)]*\\)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s*\\[[^\\]]*(?:video|audio|lyric|remaster|version|edit|topic|session|live)[^\\]]*]", RegexOption.IGNORE_CASE), " ")
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return working
    }

    fun normalizedTrackKey(track: Track): String {
        val title = normalizeTitle(track.title)
        val artist = primaryArtistNormalized(track.artist)
        return "$title|$artist"
    }

    fun inferEraBucket(track: Track): String? {
        val text = "${track.album} ${track.title}"
        val year = yearRegex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
        val decade = (year / 10) * 10
        return "${decade}s"
    }

    fun inferRegion(track: Track): MusicRegion {
        val combinedRaw = "${track.title} ${track.artist} ${track.album} ${track.genre.orEmpty()} ${track.moodTag}"
        val hasCjkOrHangul = combinedRaw.any { ch ->
            ch in '\uAC00'..'\uD7AF' || ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF'
        }
        if (hasCjkOrHangul) return MusicRegion.KOREAN_JAPANESE

        val lower = combinedRaw.lowercase()
        val artistLower = track.artist.lowercase()
        if (indonesianArtistTokens.any { artistLower.contains(it) }) {
            return MusicRegion.INDONESIA
        }
        if (lower.contains("indonesia") || lower.contains("indo pop") || lower.contains("musik indo")) {
            return MusicRegion.INDONESIA
        }

        val tokens = lower.replace(Regex("[^a-z0-9\\s]"), " ").split(Regex("\\s+")).filter { it.isNotBlank() }
        val idWordHits = tokens.count { it in indonesianWords }
        if (idWordHits >= 2 || (idWordHits == 1 && tokens.size <= 5 && !westernGenreTokens.any { lower.contains(it) })) {
            return MusicRegion.INDONESIA
        }

        if (lower.contains("k-pop") || lower.contains("kpop") || lower.contains("j-pop") || lower.contains("jpop") || lower.contains("anime")) {
            return MusicRegion.KOREAN_JAPANESE
        }

        if (westernGenreTokens.any { lower.contains(it) } || tokens.any { it in setOf("the", "you", "my", "love", "night", "heart", "me", "your", "with", "without", "never", "always", "all", "time", "don", "ain") }) {
            return MusicRegion.WESTERN
        }

        return MusicRegion.GLOBAL
    }

    fun extractVibeTokens(track: Track): List<String> {
        val text = "${track.genre.orEmpty()} ${track.moodTag} ${track.title} ${track.album}".lowercase()
        val found = mutableSetOf<String>()
        for (kw in canonicalVibeKeywords) {
            if (text.contains(kw)) found += kw
        }
        track.genre
            ?.lowercase()
            ?.split("/", ",", "&", "-")
            ?.map { it.trim() }
            ?.filter { it.length >= 3 && it != "music" && it != "musik" }
            ?.forEach { found += it }
        return found.toList()
    }
}
