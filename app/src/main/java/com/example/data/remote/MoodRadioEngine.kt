package com.example.data.remote

import com.example.data.model.DetectedActivityType
import com.example.data.model.DetectedEmotionType
import com.example.data.model.SmartMoodContextState
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Infinite Mood Radio engine:
 * - Builds cohesive 15-track Up Next queues from any tapped seed track without falling back to Home.
 * - Extends with 10 fresh tracks based on unskipped, full-listened songs when <= 3 tracks remain.
 * - Adapts immediately on 2 consecutive early skips (<20s) or manual mood lock.
 * - Verifies every track placed in Up Next using `1 Lagu = 1 videoId` (`resolveOrLockVideoId`).
 */
class MoodRadioEngine(
    private val musicCatalogApi: MusicCatalogApi
) {

    suspend fun buildQueueFromSeed(
        seedSong: Track,
        mood: SmartMoodContextState,
        excludeTracks: List<Track> = emptyList(),
        targetCount: Int = 15
    ): List<Track> = withContext(Dispatchers.IO) {
        val excludedKeys = buildExclusionKeys(excludeTracks + seedSong)
        val excludedVideoIds = buildExcludedVideoIds(excludeTracks + seedSong)
        val pool = collectCandidatesForSeeds(
            seeds = listOf(seedSong),
            mood = mood,
            avoidArtists = emptySet(),
            preferFreshShift = false
        )
        selectAndVerifyRadioTracks(
            candidates = pool,
            seedTrack = seedSong,
            mood = mood,
            excludedKeys = excludedKeys,
            excludedVideoIds = excludedVideoIds,
            targetCount = targetCount
        )
    }

    suspend fun extendQueueFromCompletedSeeds(
        completedSeeds: List<Track>,
        fallbackSeed: Track,
        mood: SmartMoodContextState,
        excludeTracks: List<Track>,
        targetCount: Int = 10
    ): List<Track> = withContext(Dispatchers.IO) {
        val activeSeeds = completedSeeds
            .distinctBy { normalizedTrackKey(it) }
            .takeLast(3)
            .ifEmpty { listOf(fallbackSeed) }
        val excludedKeys = buildExclusionKeys(excludeTracks + activeSeeds + fallbackSeed)
        val excludedVideoIds = buildExcludedVideoIds(excludeTracks + activeSeeds + fallbackSeed)

        val pool = collectCandidatesForSeeds(
            seeds = activeSeeds,
            mood = mood,
            avoidArtists = emptySet(),
            preferFreshShift = false
        )
        selectAndVerifyRadioTracks(
            candidates = pool,
            seedTrack = activeSeeds.last(),
            mood = mood,
            excludedKeys = excludedKeys,
            excludedVideoIds = excludedVideoIds,
            targetCount = targetCount
        )
    }

    suspend fun refreshQueueForContextOrSkipPivot(
        currentTrack: Track,
        skippedTracks: List<Track>,
        mood: SmartMoodContextState,
        excludeTracks: List<Track>,
        isSkipPivot: Boolean,
        targetCount: Int = 15
    ): List<Track> = withContext(Dispatchers.IO) {
        val excludedKeys = buildExclusionKeys(excludeTracks + skippedTracks + currentTrack)
        val excludedVideoIds = buildExcludedVideoIds(excludeTracks + skippedTracks + currentTrack)
        val avoidArtists = if (isSkipPivot) {
            skippedTracks.map { primaryArtistNormalized(it.artist) }.filter { it.isNotBlank() }.toSet()
        } else {
            emptySet()
        }

        val pool = collectCandidatesForSeeds(
            seeds = listOf(currentTrack),
            mood = mood,
            avoidArtists = avoidArtists,
            preferFreshShift = isSkipPivot
        )
        selectAndVerifyRadioTracks(
            candidates = pool,
            seedTrack = currentTrack,
            mood = mood,
            excludedKeys = excludedKeys,
            excludedVideoIds = excludedVideoIds,
            targetCount = targetCount
        )
    }

    private suspend fun collectCandidatesForSeeds(
        seeds: List<Track>,
        mood: SmartMoodContextState,
        avoidArtists: Set<String>,
        preferFreshShift: Boolean
    ): List<Track> = coroutineScope {
        val primarySeed = seeds.last()
        val seedArtist = primaryArtistClean(primarySeed.artist)
        val seedGenre = primarySeed.genre?.takeIf {
            it.isNotBlank() && !it.equals("Music", ignoreCase = true)
        }.orEmpty()
        val moodHintA = mood.subgenreHints.firstOrNull().orEmpty()
        val moodHintB = mood.subgenreHints.getOrNull(1).orEmpty()

        val ytmRelatedJobs = seeds.takeLast(2).map { seed ->
            async {
                withTimeoutOrNull(4_200L) {
                    musicCatalogApi.fetchYouTubeMusicRelatedRadioTracks(seed, limit = 18)
                }.orEmpty()
            }
        }

        val itunesArtistQuery = if (preferFreshShift) {
            listOfNotNull(seedGenre.takeIf { it.isNotBlank() }, moodHintA, "fresh hits").joinToString(" ")
        } else {
            listOfNotNull(seedArtist, seedGenre.takeIf { it.isNotBlank() }, moodHintA).joinToString(" ")
        }.trim()

        val ytmMoodQuery = when {
            preferFreshShift -> "${mood.subgenreHints.firstOrNull() ?: "upbeat pop"} fresh music"
            seedArtist.isNotBlank() && moodHintB.isNotBlank() -> "$seedArtist $moodHintB"
            else -> moodHintA.ifBlank { "indie pop chill" }
        }.trim()

        val itunesDeferred = async {
            withTimeoutOrNull(3_800L) {
                musicCatalogApi.searchDualMarket(itunesArtistQuery, limitPerMarket = 16)
            }.orEmpty()
        }
        val ytmSearchDeferred = async {
            withTimeoutOrNull(4_200L) {
                musicCatalogApi.searchLiveCatalogTracks(ytmMoodQuery)
            }.orEmpty()
        }
        val moodCatalogDeferred = async {
            val moodQuery = mood.subgenreHints.take(2).joinToString(" ").ifBlank { "chill pop indonesia" }
            withTimeoutOrNull(3_800L) {
                musicCatalogApi.searchLiveCatalogTracks(moodQuery)
            }.orEmpty()
        }

        val combined = buildList {
            ytmRelatedJobs.forEach { addAll(it.await()) }
            addAll(ytmSearchDeferred.await())
            addAll(moodCatalogDeferred.await())
            addAll(itunesDeferred.await())
        }

        val seedHint = "${primarySeed.title} ${primarySeed.artist}"
        combined.filter { tr ->
            val artistKey = primaryArtistNormalized(tr.artist)
            musicCatalogApi.isCleanMusicTrack(tr, queryHint = seedHint) &&
                tr.durationMs !in 1L..55_000L &&
                tr.durationMs <= 900_000L &&
                (avoidArtists.isEmpty() || artistKey !in avoidArtists)
        }
    }

    private suspend fun selectAndVerifyRadioTracks(
        candidates: List<Track>,
        seedTrack: Track,
        mood: SmartMoodContextState,
        excludedKeys: Set<String>,
        excludedVideoIds: Set<String>,
        targetCount: Int
    ): List<Track> = coroutineScope {
        val seenKeys = excludedKeys.toMutableSet()
        val seenVids = excludedVideoIds.toMutableSet()
        val deduped = mutableListOf<Track>()

        val seedHint = "${seedTrack.title} ${seedTrack.artist}"
        val scoredCandidates = candidates
            .filter { musicCatalogApi.isCleanMusicTrack(it, queryHint = seedHint) }
            .sortedByDescending { scoreCandidateForMood(it, seedTrack, mood) }

        for (cand in scoredCandidates) {
            val key = normalizedTrackKey(cand)
            val vid = cand.videoId?.takeIf { it.isNotBlank() }
                ?: cand.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
            if (key in seenKeys) continue
            if (vid != null && vid in seenVids) continue
            seenKeys += key
            if (vid != null) seenVids += vid
            deduped += cand
        }

        // Balance artist variety: allow max 3 tracks from the exact same artist in one batch
        val artistCounts = mutableMapOf<String, Int>()
        val balanced = mutableListOf<Track>()
        val overflow = mutableListOf<Track>()
        for (cand in deduped) {
            val art = primaryArtistNormalized(cand.artist)
            val count = artistCounts[art] ?: 0
            if (count < 3 || art.isBlank()) {
                artistCounts[art] = count + 1
                balanced += cand
            } else {
                overflow += cand
            }
        }
        val orderedPool = (balanced + overflow).take(targetCount + 8)

        // Enforce 1 Lagu = 1 videoId verification (artist + duration verified) for any iTunes-only track
        val semaphore = Semaphore(3)
        val verified = orderedPool.map { track ->
            async {
                val existingVid = track.videoId?.takeIf { it.isNotBlank() }
                    ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                if (!existingVid.isNullOrBlank()) {
                    track.copy(videoId = existingVid, moodTag = mood.shortLabelId)
                } else {
                    semaphore.withPermit {
                        val lockedVid = withTimeoutOrNull(3_200L) {
                            musicCatalogApi.resolveOrLockVideoId(track)
                        }
                        if (!lockedVid.isNullOrBlank()) {
                            track.copy(videoId = lockedVid, moodTag = mood.shortLabelId)
                        } else {
                            null
                        }
                    }
                }
            }
        }.mapNotNull { it.await() }
            .distinctBy { it.videoId ?: normalizedTrackKey(it) }
            .take(targetCount)

        verified
    }

    private fun scoreCandidateForMood(
        candidate: Track,
        seedTrack: Track,
        mood: SmartMoodContextState
    ): Int {
        var score = 0
        if (!candidate.videoId.isNullOrBlank() || candidate.id.startsWith("yt_")) score += 28

        val candText = "${candidate.title} ${candidate.artist} ${candidate.genre.orEmpty()}".lowercase()
        val seedArtist = primaryArtistNormalized(seedTrack.artist)
        val candArtist = primaryArtistNormalized(candidate.artist)
        if (seedArtist.isNotBlank() && candArtist == seedArtist) {
            score += 18
        } else if (seedArtist.isNotBlank() && candText.contains(seedArtist)) {
            score += 10
        }

        if (!seedTrack.genre.isNullOrBlank() &&
            candidate.genre?.equals(seedTrack.genre, ignoreCase = true) == true
        ) {
            score += 22
        }

        for (hint in mood.subgenreHints) {
            val words = hint.lowercase().split(" ").filter { it.length >= 3 }
            score += words.count { candText.contains(it) } * 12
        }

        when (mood.activityType) {
            DetectedActivityType.OFFICE_FOCUS -> {
                if (candText.contains("acoustic") || candText.contains("indie") || candText.contains("chill")) score += 16
            }
            DetectedActivityType.COMMUTE_WORKOUT -> {
                if (candText.contains("pop") || candText.contains("dance") || candText.contains("hits")) score += 16
            }
            DetectedActivityType.LATE_NIGHT_REST -> {
                if (candText.contains("night") || candText.contains("malam") || candText.contains("r&b") || candText.contains("slow")) score += 18
            }
            DetectedActivityType.DAILY_CHILL -> Unit
        }

        when (mood.emotionType) {
            DetectedEmotionType.MELANCHOLIC -> {
                if (candText.contains("rindu") || candText.contains("hujan") || candText.contains("sad") || candText.contains("galau")) score += 18
            }
            DetectedEmotionType.ENERGETIC_HAPPY -> {
                if (candText.contains("happy") || candText.contains("good") || candText.contains("sun")) score += 16
            }
            DetectedEmotionType.RESTLESS_NEED_REFRESH -> {
                if (candArtist != seedArtist) score += 22
            }
            else -> Unit
        }

        return score
    }

    private fun buildExclusionKeys(tracks: List<Track>): Set<String> =
        tracks.map { normalizedTrackKey(it) }.toSet()

    private fun buildExcludedVideoIds(tracks: List<Track>): Set<String> =
        tracks.mapNotNull { tr ->
            tr.videoId?.takeIf { it.isNotBlank() }
                ?: tr.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
        }.toSet()

    private fun primaryArtistClean(raw: String): String =
        raw.split(",", "&", "feat.", "ft.", "x ").firstOrNull()?.trim().orEmpty()

    private fun primaryArtistNormalized(raw: String): String =
        primaryArtistClean(raw)
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun normalizedTrackKey(track: Track): String {
        val cleanTitle = track.title
            .replace(Regex("\\((feat|ft|with|from).*?\\)|\\[.*?]", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s*-\\s*(remaster|live|acoustic|single|version).*$", RegexOption.IGNORE_CASE), "")
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val artist = primaryArtistNormalized(track.artist)
        return "$cleanTitle|$artist"
    }
}
