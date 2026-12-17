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
 * Upgraded Unlimited Radio / Autoplay Queue Engine:
 * 1) Multi-Signal Session Context Vector (primary seed + 3-5 recent history + >70%/replay/like + <20s hard skips).
 * 2) Rich 15-25+ candidate pool combining YTM Related Mix, related artists' top tracks, & era/genre/region searches.
 * 3) Weighted scoring engine (regional/language alignment, vibe/era fit, official quality, repetition/skip penalties).
 * 4) Hard diversity sequencer: artist cooldown >= 3-4 tracks (never consecutive), strict title/version dedup, 60/40 safe-vs-explore.
 * 5) Strict quality gate (blocks karaoke/sped up/slowed/reverb/nightcore/8D/remix/koplo/AI cover/kids/parody/reaction/podcast/tutorial/live concert and <1:20 or >8:00).
 * 6) Multi-tier fallbacks so queue refill never returns silent/empty and preserves >= 5 verified upcoming tracks.
 */
class MoodRadioEngine(
    private val musicCatalogApi: MusicCatalogApi,
    private val sessionStore: RadioSessionContextStore
) {

    private enum class CandidateOrigin {
        YTM_RELATED,
        RELATED_ARTIST,
        GENRE_ERA_SEARCH,
        FALLBACK
    }

    private enum class CandidateBucket {
        SAFE,
        EXPLORE
    }

    private data class TaggedCandidate(
        val track: Track,
        val origin: CandidateOrigin
    )

    private data class ScoredCandidate(
        val track: Track,
        val origin: CandidateOrigin,
        val score: Int,
        val bucket: CandidateBucket,
        val normalizedKey: String,
        val normalizedTitle: String,
        val primaryArtist: String
    )

    suspend fun buildQueueFromSeed(
        seedSong: Track,
        mood: SmartMoodContextState,
        excludeTracks: List<Track> = emptyList(),
        likedTrackIds: Set<String> = emptySet(),
        targetCount: Int = 15
    ): List<Track> = withContext(Dispatchers.IO) {
        val ctx = sessionStore.buildSessionContext(
            primarySeed = seedSong,
            mood = mood,
            likedTrackIds = likedTrackIds
        )
        val excludedKeys = buildExclusionKeys(excludeTracks + seedSong)
        val excludedTitleKeys = buildTitleExclusionKeys(excludeTracks + seedSong)
        val excludedVideoIds = buildExcludedVideoIds(excludeTracks + seedSong)

        val pool = collectCandidatePool(
            ctx = ctx,
            mood = mood,
            preferFreshShift = false
        )

        buildVerifiedQueueWithFallback(
            initialPool = pool,
            ctx = ctx,
            mood = mood,
            excludedKeys = excludedKeys,
            excludedTitleKeys = excludedTitleKeys,
            excludedVideoIds = excludedVideoIds,
            tailArtists = listOf(RadioTextNormalizer.primaryArtistNormalized(seedSong.artist)) +
                ctx.recentHistoryTracks.takeLast(3).map { it.primaryArtistNormalized },
            targetCount = targetCount.coerceAtLeast(MIN_VERIFIED_AHEAD)
        )
    }

    suspend fun extendQueueFromCompletedSeeds(
        completedSeeds: List<Track>,
        fallbackSeed: Track,
        mood: SmartMoodContextState,
        excludeTracks: List<Track>,
        queueTailTracks: List<Track> = emptyList(),
        likedTrackIds: Set<String> = emptySet(),
        targetCount: Int = 10
    ): List<Track> = withContext(Dispatchers.IO) {
        val activeSeeds = completedSeeds
            .distinctBy { RadioTextNormalizer.normalizedTrackKey(it) }
            .takeLast(4)
            .ifEmpty { listOf(fallbackSeed) }
        val primarySeed = activeSeeds.last()

        val ctx = sessionStore.buildSessionContext(
            primarySeed = primarySeed,
            mood = mood,
            extraCompletedTracks = activeSeeds,
            likedTrackIds = likedTrackIds
        )

        val allExcluded = excludeTracks + activeSeeds + fallbackSeed
        val excludedKeys = buildExclusionKeys(allExcluded)
        val excludedTitleKeys = buildTitleExclusionKeys(allExcluded)
        val excludedVideoIds = buildExcludedVideoIds(allExcluded)

        val pool = collectCandidatePool(
            ctx = ctx,
            mood = mood,
            preferFreshShift = false
        )

        val tailArtists = (queueTailTracks.takeLast(4) + fallbackSeed)
            .map { RadioTextNormalizer.primaryArtistNormalized(it.artist) }
            .filter { it.isNotBlank() }

        buildVerifiedQueueWithFallback(
            initialPool = pool,
            ctx = ctx,
            mood = mood,
            excludedKeys = excludedKeys,
            excludedTitleKeys = excludedTitleKeys,
            excludedVideoIds = excludedVideoIds,
            tailArtists = tailArtists,
            targetCount = targetCount.coerceAtLeast(MIN_VERIFIED_AHEAD)
        )
    }

    suspend fun refreshQueueForContextOrSkipPivot(
        currentTrack: Track,
        skippedTracks: List<Track>,
        mood: SmartMoodContextState,
        excludeTracks: List<Track>,
        likedTrackIds: Set<String> = emptySet(),
        isSkipPivot: Boolean,
        targetCount: Int = 15
    ): List<Track> = withContext(Dispatchers.IO) {
        val ctx = sessionStore.buildSessionContext(
            primarySeed = currentTrack,
            mood = mood,
            extraSkippedTracks = skippedTracks,
            likedTrackIds = likedTrackIds
        )
        val allExcluded = excludeTracks + skippedTracks + currentTrack
        val excludedKeys = buildExclusionKeys(allExcluded)
        val excludedTitleKeys = buildTitleExclusionKeys(allExcluded)
        val excludedVideoIds = buildExcludedVideoIds(allExcluded)

        val pool = collectCandidatePool(
            ctx = ctx,
            mood = mood,
            preferFreshShift = isSkipPivot
        )

        val tailArtists = listOf(RadioTextNormalizer.primaryArtistNormalized(currentTrack.artist)) +
            ctx.recentHistoryTracks.takeLast(2).map { it.primaryArtistNormalized }

        buildVerifiedQueueWithFallback(
            initialPool = pool,
            ctx = ctx,
            mood = mood,
            excludedKeys = excludedKeys,
            excludedTitleKeys = excludedTitleKeys,
            excludedVideoIds = excludedVideoIds,
            tailArtists = tailArtists,
            targetCount = targetCount.coerceAtLeast(MIN_VERIFIED_AHEAD)
        )
    }

    private suspend fun collectCandidatePool(
        ctx: RadioSessionContext,
        mood: SmartMoodContextState,
        preferFreshShift: Boolean
    ): List<TaggedCandidate> = coroutineScope {
        val primarySeed = ctx.primarySeed
        val seedArtist = RadioTextNormalizer.primaryArtistClean(primarySeed.artist)
        val seedArtistNorm = RadioTextNormalizer.primaryArtistNormalized(primarySeed.artist)
        val seedGenre = primarySeed.genre?.takeIf {
            it.isNotBlank() && !it.equals("Music", ignoreCase = true)
        }.orEmpty()

        // Combine primary seed + recent positive / completed history seeds for YTM RDAMVM graph
        val ytmSeeds = buildList {
            add(primarySeed)
            for (pos in ctx.positiveBoostSeeds) {
                if (size >= 3) break
                if (pos.primaryArtistNormalized != seedArtistNorm &&
                    pos.primaryArtistNormalized !in ctx.penalizedArtists
                ) {
                    add(
                        Track(
                            id = pos.trackId,
                            title = pos.title,
                            artist = pos.artist,
                            album = pos.album,
                            coverUrl = null,
                            previewUrl = null,
                            videoId = pos.videoId,
                            genre = pos.genre
                        )
                    )
                }
            }
        }

        val ytmRelatedJobs = ytmSeeds.map { seed ->
            async {
                withTimeoutOrNull(4_500L) {
                    musicCatalogApi.fetchYouTubeMusicRelatedRadioTracks(seed, limit = 22)
                }.orEmpty().map { TaggedCandidate(it, CandidateOrigin.YTM_RELATED) }
            }
        }

        val regionQueryHint = regionQuerySuffix(ctx.seedRegion)
        val eraQueryHint = ctx.seedEra.orEmpty()
        val moodHintA = mood.subgenreHints.firstOrNull().orEmpty()
        val moodHintB = mood.subgenreHints.getOrNull(1).orEmpty()

        val discoveryQueryA = when {
            preferFreshShift -> listOfNotNull(
                seedGenre.takeIf { it.isNotBlank() },
                moodHintA.takeIf { it.isNotBlank() },
                regionQueryHint.takeIf { it.isNotBlank() },
                "fresh hits"
            ).joinToString(" ")
            seedGenre.isNotBlank() -> listOfNotNull(
                seedGenre,
                regionQueryHint.takeIf { it.isNotBlank() },
                eraQueryHint.takeIf { it.isNotBlank() },
                moodHintA.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            else -> listOfNotNull(
                moodHintA.ifBlank { "indie pop" },
                regionQueryHint.takeIf { it.isNotBlank() },
                eraQueryHint.takeIf { it.isNotBlank() }
            ).joinToString(" ")
        }.trim()

        val discoveryQueryB = when {
            seedArtist.isNotBlank() && !preferFreshShift && seedArtistNorm !in ctx.penalizedArtists ->
                listOfNotNull(seedArtist, moodHintB.ifBlank { seedGenre }).joinToString(" ").trim()
            else ->
                listOfNotNull(moodHintB.ifBlank { "chill hits" }, regionQueryHint).joinToString(" ").trim()
        }

        val ytmSearchDeferredA = async {
            withTimeoutOrNull(4_200L) {
                musicCatalogApi.searchLiveCatalogTracks(discoveryQueryA)
            }.orEmpty().map { TaggedCandidate(it, CandidateOrigin.GENRE_ERA_SEARCH) }
        }
        val ytmSearchDeferredB = async {
            withTimeoutOrNull(4_000L) {
                musicCatalogApi.searchLiveCatalogTracks(discoveryQueryB)
            }.orEmpty().map { TaggedCandidate(it, CandidateOrigin.RELATED_ARTIST) }
        }
        val itunesDualDeferred = async {
            val dualQuery = listOfNotNull(
                if (preferFreshShift || seedArtistNorm in ctx.penalizedArtists) null else seedArtist.takeIf { it.isNotBlank() },
                seedGenre.takeIf { it.isNotBlank() },
                regionQueryHint.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { discoveryQueryA }
            withTimeoutOrNull(3_800L) {
                musicCatalogApi.searchDualMarket(dualQuery, limitPerMarket = 14)
            }.orEmpty().map { TaggedCandidate(it, CandidateOrigin.GENRE_ERA_SEARCH) }
        }

        val ytmRelatedResults = ytmRelatedJobs.flatMap { it.await() }

        // Extract top 2 related non-seed, non-penalized artists from YTM related graph and fetch their popular tracks
        val relatedArtistNames = ytmRelatedResults
            .asSequence()
            .map { RadioTextNormalizer.primaryArtistClean(it.track.artist) }
            .filter { art ->
                val norm = RadioTextNormalizer.primaryArtistNormalized(art)
                norm.isNotBlank() &&
                    norm != seedArtistNorm &&
                    norm !in ctx.penalizedArtists &&
                    norm != "unknown artist"
            }
            .distinctBy { RadioTextNormalizer.primaryArtistNormalized(it) }
            .take(2)
            .toList()

        val relatedArtistTopJobs = relatedArtistNames.map { artistName ->
            async {
                withTimeoutOrNull(3_500L) {
                    musicCatalogApi.searchLiveCatalogTracks(artistName)
                        .filter { cand ->
                            RadioTextNormalizer.primaryArtistNormalized(cand.artist) ==
                                RadioTextNormalizer.primaryArtistNormalized(artistName)
                        }
                        .take(5)
                }.orEmpty().map { TaggedCandidate(it, CandidateOrigin.RELATED_ARTIST) }
            }
        }

        buildList {
            addAll(ytmRelatedResults)
            relatedArtistTopJobs.forEach { addAll(it.await()) }
            addAll(ytmSearchDeferredA.await())
            addAll(ytmSearchDeferredB.await())
            addAll(itunesDualDeferred.await())
        }
    }

    private suspend fun buildVerifiedQueueWithFallback(
        initialPool: List<TaggedCandidate>,
        ctx: RadioSessionContext,
        mood: SmartMoodContextState,
        excludedKeys: Set<String>,
        excludedTitleKeys: Set<String>,
        excludedVideoIds: Set<String>,
        tailArtists: List<String>,
        targetCount: Int
    ): List<Track> = coroutineScope {
        val workingKeys = excludedKeys.toMutableSet()
        val workingTitleKeys = excludedTitleKeys.toMutableSet()
        val workingVids = excludedVideoIds.toMutableSet()

        val primaryVerified = scoreSequenceAndVerify(
            pool = initialPool,
            ctx = ctx,
            mood = mood,
            excludedKeys = workingKeys,
            excludedTitleKeys = workingTitleKeys,
            excludedVideoIds = workingVids,
            tailArtists = tailArtists,
            targetCount = targetCount,
            allowSessionRepeats = false
        ).toMutableList()

        // Track already picked keys/artists so fallbacks extend cleanly without duplicates or consecutive artists
        primaryVerified.forEach { tr ->
            workingKeys += RadioTextNormalizer.normalizedTrackKey(tr)
            workingTitleKeys += RadioTextNormalizer.normalizeTitle(tr.title)
            RadioTextNormalizer.extractVideoId(tr)?.let { workingVids += it }
        }

        // Multi-tier fallback if pool returned fewer than minimum threshold
        val minNeeded = targetCount.coerceAtLeast(MIN_VERIFIED_AHEAD)
        if (primaryVerified.size < minNeeded) {
            val remainingNeed = minNeeded - primaryVerified.size
            val fallbackPool = fetchFallbackPool(ctx = ctx, mood = mood, tier = 1)
            val fallbackTracks = scoreSequenceAndVerify(
                pool = fallbackPool,
                ctx = ctx,
                mood = mood,
                excludedKeys = workingKeys,
                excludedTitleKeys = workingTitleKeys,
                excludedVideoIds = workingVids,
                tailArtists = tailArtists + primaryVerified.takeLast(4).map {
                    RadioTextNormalizer.primaryArtistNormalized(it.artist)
                },
                targetCount = remainingNeed,
                allowSessionRepeats = false
            )
            fallbackTracks.forEach { tr ->
                workingKeys += RadioTextNormalizer.normalizedTrackKey(tr)
                workingTitleKeys += RadioTextNormalizer.normalizeTitle(tr.title)
                RadioTextNormalizer.extractVideoId(tr)?.let { workingVids += it }
            }
            primaryVerified += fallbackTracks
        }

        // Tier 2 / Tier 3 emergency fallback: never go silent, only avoid hard-skipped tracks & immediate queue duplicates
        if (primaryVerified.size < MIN_VERIFIED_AHEAD) {
            val emergencyNeed = MIN_VERIFIED_AHEAD - primaryVerified.size
            val emergencyPool = fetchFallbackPool(ctx = ctx, mood = mood, tier = 2)
            val emergencyTracks = scoreSequenceAndVerify(
                pool = emergencyPool,
                ctx = ctx,
                mood = mood,
                excludedKeys = workingKeys,
                excludedTitleKeys = workingTitleKeys,
                excludedVideoIds = workingVids,
                tailArtists = tailArtists + primaryVerified.takeLast(4).map {
                    RadioTextNormalizer.primaryArtistNormalized(it.artist)
                },
                targetCount = emergencyNeed,
                allowSessionRepeats = true
            )
            primaryVerified += emergencyTracks
        }

        primaryVerified
            .distinctBy { RadioTextNormalizer.extractVideoId(it) ?: RadioTextNormalizer.normalizedTrackKey(it) }
            .take(targetCount)
    }

    private suspend fun fetchFallbackPool(
        ctx: RadioSessionContext,
        mood: SmartMoodContextState,
        tier: Int
    ): List<TaggedCandidate> = coroutineScope {
        val regionLabel = regionQuerySuffix(ctx.seedRegion).ifBlank { "indonesia" }
        val queries = when (tier) {
            1 -> buildList {
                val positiveArtist = ctx.positiveBoostSeeds
                    .firstOrNull { it.primaryArtistNormalized !in ctx.penalizedArtists }
                    ?.let { RadioTextNormalizer.primaryArtistClean(it.artist) }
                if (!positiveArtist.isNullOrBlank()) {
                    add("$positiveArtist hits")
                }
                val genreHint = ctx.primarySeed.genre?.takeIf {
                    it.isNotBlank() && !it.equals("Music", ignoreCase = true)
                }
                if (!genreHint.isNullOrBlank()) {
                    add("$genreHint $regionLabel")
                }
                add("${mood.subgenreHints.firstOrNull() ?: "pop chill"} $regionLabel".trim())
            }
            else -> listOf(
                when (ctx.seedRegion) {
                    MusicRegion.INDONESIA -> "top lagu pop indie indonesia terbaik"
                    MusicRegion.KOREAN_JAPANESE -> "top kpop jpop chill hits"
                    MusicRegion.WESTERN -> "top chill pop r&b hits"
                    MusicRegion.GLOBAL -> "chill pop acoustic hits"
                },
                "acoustic indie chill hits"
            )
        }

        queries.distinct().map { q ->
            async {
                val live = withTimeoutOrNull(4_000L) {
                    musicCatalogApi.searchLiveCatalogTracks(q)
                }.orEmpty()
                val dual = if (live.size < 6) {
                    withTimeoutOrNull(3_500L) {
                        musicCatalogApi.searchDualMarket(q, limitPerMarket = 12)
                    }.orEmpty()
                } else emptyList()
                (live + dual).map { TaggedCandidate(it, CandidateOrigin.FALLBACK) }
            }
        }.flatMap { it.await() }
    }

    private suspend fun scoreSequenceAndVerify(
        pool: List<TaggedCandidate>,
        ctx: RadioSessionContext,
        mood: SmartMoodContextState,
        excludedKeys: Set<String>,
        excludedTitleKeys: Set<String>,
        excludedVideoIds: Set<String>,
        tailArtists: List<String>,
        targetCount: Int,
        allowSessionRepeats: Boolean
    ): List<Track> = coroutineScope {
        val seenKeys = excludedKeys.toMutableSet()
        val seenTitleKeys = excludedTitleKeys.toMutableSet()
        val seenVideoIds = excludedVideoIds.toMutableSet()

        if (!allowSessionRepeats) {
            seenKeys += ctx.recentPlayedKeys
            seenTitleKeys += ctx.recentPlayedTitleOnlyKeys
            seenVideoIds += ctx.recentPlayedVideoIds
        }
        seenKeys += ctx.hardSkippedKeys

        val dedupedBestByKey = LinkedHashMap<String, ScoredCandidate>()

        for (tagged in pool) {
            val cand = tagged.track
            if (!isStrictRadioCandidate(cand, ctx.primarySeed)) continue

            val key = RadioTextNormalizer.normalizedTrackKey(cand)
            val normTitle = RadioTextNormalizer.normalizeTitle(cand.title)
            val vid = RadioTextNormalizer.extractVideoId(cand)
            val artistNorm = RadioTextNormalizer.primaryArtistNormalized(cand.artist)

            if (key in ctx.hardSkippedKeys) continue
            if (key in seenKeys) continue
            if (normTitle.isNotBlank() && normTitle in seenTitleKeys) continue
            if (vid != null && vid in seenVideoIds) continue

            // Skip heavily hard-skipped artists (>=2 skips in session) unless emergency fallback
            val artistSkipCount = ctx.penalizedArtists[artistNorm] ?: 0
            if (!allowSessionRepeats && artistSkipCount >= 2) continue

            val scored = scoreCandidate(
                candidate = cand,
                origin = tagged.origin,
                ctx = ctx,
                mood = mood,
                normalizedKey = key,
                normalizedTitle = normTitle,
                primaryArtist = artistNorm
            )

            // Reject severely negative candidates outside emergency pass
            if (!allowSessionRepeats && scored.score < -40) continue

            val existing = dedupedBestByKey[key]
            if (existing == null || scored.score > existing.score) {
                dedupedBestByKey[key] = scored
            }
        }

        // Deduplicate version-spam by normalized title when primary artist overlaps
        val ordered = dedupedBestByKey.values
            .sortedByDescending { it.score }
        val uniqueSongs = mutableListOf<ScoredCandidate>()
        for (item in ordered) {
            if (item.normalizedTitle.isNotBlank() && item.normalizedTitle in seenTitleKeys) continue
            if (item.vidOrNull() != null && item.vidOrNull() in seenVideoIds) continue
            seenKeys += item.normalizedKey
            if (item.normalizedTitle.isNotBlank()) seenTitleKeys += item.normalizedTitle
            item.vidOrNull()?.let { seenVideoIds += it }
            uniqueSongs += item
        }

        // Sequence using 60/40 Safe-vs-Explore balance + hard artist cooldown (>= 3-4 tracks)
        val sequenced = sequenceWithDiversityAndCooldown(
            scoredCandidates = uniqueSongs,
            initialTailArtists = tailArtists,
            desiredCount = (targetCount + 6).coerceAtMost(uniqueSongs.size)
        )

        // Verify 1 Lagu = 1 videoId & enforce strict post-verification duration bounds
        val semaphore = Semaphore(3)
        val verified = sequenced.map { scored ->
            async {
                val track = scored.track
                val existingVid = RadioTextNormalizer.extractVideoId(track)
                val finalTrack = if (!existingVid.isNullOrBlank()) {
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
                if (finalTrack != null && isStrictRadioCandidate(finalTrack, ctx.primarySeed)) {
                    finalTrack
                } else {
                    null
                }
            }
        }.mapNotNull { it.await() }

        // Final pass ensuring strict artist cooldown wasn't broken if any verification dropped out
        enforceFinalArtistCooldown(
            tracks = verified.distinctBy {
                RadioTextNormalizer.extractVideoId(it) ?: RadioTextNormalizer.normalizedTrackKey(it)
            },
            initialTailArtists = tailArtists,
            targetCount = targetCount
        )
    }

    private fun ScoredCandidate.vidOrNull(): String? = RadioTextNormalizer.extractVideoId(track)

    private fun scoreCandidate(
        candidate: Track,
        origin: CandidateOrigin,
        ctx: RadioSessionContext,
        mood: SmartMoodContextState,
        normalizedKey: String,
        normalizedTitle: String,
        primaryArtist: String
    ): ScoredCandidate {
        var score = 0

        val candRegion = RadioTextNormalizer.inferRegion(candidate)
        val candEra = RadioTextNormalizer.inferEraBucket(candidate)
        val candVibeTokens = RadioTextNormalizer.extractVibeTokens(candidate)
        val candText = "${candidate.title} ${candidate.artist} ${candidate.album} ${candidate.genre.orEmpty()}".lowercase()
        val seedArtist = RadioTextNormalizer.primaryArtistNormalized(ctx.primarySeed.artist)

        // 1. Regional & Language ecosystem alignment (prevents Indonesian indie drifting into Western pop & vice versa)
        val positiveRegions = ctx.positiveBoostSeeds.map { MusicRegion.valueOf(it.region) }.toSet()
        when {
            ctx.seedRegion != MusicRegion.GLOBAL && candRegion == ctx.seedRegion -> score += 45
            candRegion in positiveRegions && candRegion != MusicRegion.GLOBAL -> score += 26
            candRegion == MusicRegion.GLOBAL || ctx.seedRegion == MusicRegion.GLOBAL -> score += 10
            ctx.seedRegion == MusicRegion.INDONESIA && candRegion == MusicRegion.WESTERN -> score -= 34
            ctx.seedRegion == MusicRegion.WESTERN && candRegion == MusicRegion.INDONESIA -> score -= 34
            else -> score -= 14
        }

        // 2. Genre, Era, Vibe & Mood alignment
        val seedGenre = ctx.primarySeed.genre?.takeIf {
            it.isNotBlank() && !it.equals("Music", ignoreCase = true)
        }
        if (!seedGenre.isNullOrBlank() &&
            !candidate.genre.isNullOrBlank() &&
            (candidate.genre.equals(seedGenre, ignoreCase = true) ||
                candidate.genre.contains(seedGenre, ignoreCase = true) ||
                seedGenre.contains(candidate.genre, ignoreCase = true))
        ) {
            score += 24
        }

        if (ctx.seedEra != null && candEra != null && ctx.seedEra == candEra) {
            score += 16
        }

        val seedTokenHits = ctx.seedVibeTokens.count { tok ->
            tok in candVibeTokens || candText.contains(tok)
        }
        score += (seedTokenHits * 10).coerceAtMost(36)

        val positiveVibeScore = candVibeTokens.sumOf { tok -> ctx.positiveVibeTokens[tok] ?: 0 }
        score += (positiveVibeScore * 6).coerceAtMost(24)

        for (hint in mood.subgenreHints) {
            val words = hint.lowercase().split(" ").filter { it.length >= 3 }
            score += (words.count { candText.contains(it) } * 9).coerceAtMost(27)
        }

        when (mood.activityType) {
            DetectedActivityType.OFFICE_FOCUS -> {
                if (candText.contains("acoustic") || candText.contains("indie") || candText.contains("chill")) score += 14
            }
            DetectedActivityType.COMMUTE_WORKOUT -> {
                if (candText.contains("pop") || candText.contains("dance") || candText.contains("hits")) score += 14
            }
            DetectedActivityType.LATE_NIGHT_REST -> {
                if (candText.contains("night") || candText.contains("malam") || candText.contains("r&b") || candText.contains("slow")) score += 16
            }
            DetectedActivityType.DAILY_CHILL -> Unit
        }

        when (mood.emotionType) {
            DetectedEmotionType.MELANCHOLIC -> {
                if (candText.contains("rindu") || candText.contains("hujan") || candText.contains("sad") || candText.contains("galau")) score += 16
            }
            DetectedEmotionType.ENERGETIC_HAPPY -> {
                if (candText.contains("happy") || candText.contains("good") || candText.contains("sun")) score += 14
            }
            DetectedEmotionType.RESTLESS_NEED_REFRESH -> {
                if (primaryArtist != seedArtist) score += 20
            }
            else -> Unit
        }

        // 3. Popularity & Source Quality (prefer verified official YTM / clean album tracks)
        if (!RadioTextNormalizer.extractVideoId(candidate).isNullOrBlank()) score += 22
        when (origin) {
            CandidateOrigin.YTM_RELATED -> score += 22
            CandidateOrigin.RELATED_ARTIST -> score += 14
            CandidateOrigin.GENRE_ERA_SEARCH -> score += 8
            CandidateOrigin.FALLBACK -> score += 0
        }
        if (candidate.album.isNotBlank() && !candidate.album.contains("karaoke", ignoreCase = true)) {
            score += 10
        }

        // 4. Positive session signals (>70% listen, replay, liked)
        val posArtistWeight = ctx.positiveArtists[primaryArtist] ?: 0
        if (posArtistWeight > 0) {
            score += (posArtistWeight * 5).coerceAtMost(24)
        }
        if (seedArtist.isNotBlank() && primaryArtist == seedArtist) {
            score += 10
        }

        // 5. Negative & Repetition Penalties
        val artistPenaltyCount = ctx.penalizedArtists[primaryArtist] ?: 0
        if (artistPenaltyCount > 0) {
            score -= artistPenaltyCount * 65
        }
        val vibePenaltyWeight = candVibeTokens.sumOf { tok -> ctx.penalizedVibeTokens[tok] ?: 0 }
        if (vibePenaltyWeight > 0) {
            score -= (vibePenaltyWeight * 10).coerceAtMost(40)
        }
        if (normalizedKey in ctx.recentPlayedKeys || normalizedTitle in ctx.recentPlayedTitleOnlyKeys) {
            score -= 160
        }
        if (ctx.recentHistoryTracks.takeLast(3).any { it.primaryArtistNormalized == primaryArtist }) {
            score -= 22
        }

        // Classify SAFE (60%) vs EXPLORE (40%)
        val isSafeMatch = (candRegion == ctx.seedRegion || candRegion == MusicRegion.GLOBAL) && (
            origin == CandidateOrigin.YTM_RELATED ||
                primaryArtist == seedArtist ||
                posArtistWeight > 0 ||
                seedTokenHits >= 1
            ) && mood.emotionType != DetectedEmotionType.RESTLESS_NEED_REFRESH

        return ScoredCandidate(
            track = candidate,
            origin = origin,
            score = score,
            bucket = if (isSafeMatch) CandidateBucket.SAFE else CandidateBucket.EXPLORE,
            normalizedKey = normalizedKey,
            normalizedTitle = normalizedTitle,
            primaryArtist = primaryArtist
        )
    }

    /**
     * Arranges queue in ~60% SAFE / ~40% EXPLORE cadence (`SAFE, SAFE, EXPLORE, SAFE, EXPLORE`)
     * while enforcing strict artist cooldown >= 3-4 tracks (never consecutive same primary artist).
     */
    private fun sequenceWithDiversityAndCooldown(
        scoredCandidates: List<ScoredCandidate>,
        initialTailArtists: List<String>,
        desiredCount: Int
    ): List<ScoredCandidate> {
        if (scoredCandidates.isEmpty() || desiredCount <= 0) return emptyList()

        val safePool = scoredCandidates.filter { it.bucket == CandidateBucket.SAFE }.toMutableList()
        val explorePool = scoredCandidates.filter { it.bucket == CandidateBucket.EXPLORE }.toMutableList()

        val selected = mutableListOf<ScoredCandidate>()
        val recentArtists = ArrayDeque<String>()
        initialTailArtists.filter { it.isNotBlank() }.takeLast(4).forEach { recentArtists.addLast(it) }

        // 5-step repeating 60/40 cadence: Safe, Safe, Explore, Safe, Explore
        val cadence = listOf(
            CandidateBucket.SAFE,
            CandidateBucket.SAFE,
            CandidateBucket.EXPLORE,
            CandidateBucket.SAFE,
            CandidateBucket.EXPLORE
        )

        fun pickCandidateFrom(pool: MutableList<ScoredCandidate>, cooldownGap: Int): ScoredCandidate? {
            val blocked = recentArtists.takeLast(cooldownGap).toSet()
            val idx = pool.indexOfFirst { cand ->
                cand.primaryArtist.isBlank() || cand.primaryArtist !in blocked
            }
            return if (idx >= 0) pool.removeAt(idx) else null
        }

        var slot = 0
        while (selected.size < desiredCount && (safePool.isNotEmpty() || explorePool.isNotEmpty())) {
            val desiredBucket = cadence[slot % cadence.size]
            val primaryPool = if (desiredBucket == CandidateBucket.SAFE) safePool else explorePool
            val secondaryPool = if (desiredBucket == CandidateBucket.SAFE) explorePool else safePool

            val picked =
                // Prefer strict >= 4-track cooldown in target bucket, then >= 3, then secondary bucket
                pickCandidateFrom(primaryPool, 4)
                    ?: pickCandidateFrom(primaryPool, 3)
                    ?: pickCandidateFrom(secondaryPool, 4)
                    ?: pickCandidateFrom(secondaryPool, 3)
                    // Only relax below 3 if pool is nearly depleted, still forbidding consecutive (=1)
                    ?: pickCandidateFrom(primaryPool, 1)
                    ?: pickCandidateFrom(secondaryPool, 1)
                    // Absolute last resort if every remaining track has the same single artist
                    ?: primaryPool.removeFirstOrNull()
                    ?: secondaryPool.removeFirstOrNull()

            if (picked == null) break
            selected += picked
            if (picked.primaryArtist.isNotBlank()) {
                recentArtists.addLast(picked.primaryArtist)
                while (recentArtists.size > 6) recentArtists.removeFirst()
            }
            slot++
        }

        return selected
    }

    private fun enforceFinalArtistCooldown(
        tracks: List<Track>,
        initialTailArtists: List<String>,
        targetCount: Int
    ): List<Track> {
        if (tracks.size <= 1) return tracks
        val remaining = tracks.toMutableList()
        val result = mutableListOf<Track>()
        val recentArtists = ArrayDeque<String>()
        initialTailArtists.filter { it.isNotBlank() }.takeLast(4).forEach { recentArtists.addLast(it) }

        while (remaining.isNotEmpty() && result.size < targetCount) {
            val pickedIdx = listOf(4, 3, 1, 0).firstNotNullOfOrNull { gap ->
                val blocked = if (gap == 0) emptySet() else recentArtists.takeLast(gap).toSet()
                remaining.indexOfFirst { tr ->
                    val art = RadioTextNormalizer.primaryArtistNormalized(tr.artist)
                    art.isBlank() || art !in blocked
                }.takeIf { it >= 0 }
            } ?: 0

            val chosen = remaining.removeAt(pickedIdx)
            result += chosen
            val art = RadioTextNormalizer.primaryArtistNormalized(chosen.artist)
            if (art.isNotBlank()) {
                recentArtists.addLast(art)
                while (recentArtists.size > 6) recentArtists.removeFirst()
            }
        }
        return result
    }

    /**
     * Strict radio quality gate:
     * - Rejects duration < 1:20 (80s) or > 8:00 (480s).
     * - Rejects karaoke, minus one, instrumental, sped up, slowed, reverb, nightcore, 8D audio,
     *   remix, koplo, AI cover, kids/nursery rhyme, parody, reaction, podcast, tutorial, live concert
     *   unless explicitly present in the user's seed track metadata.
     */
    fun isStrictRadioCandidate(candidate: Track, seedTrack: Track): Boolean {
        if (candidate.title.isBlank() || candidate.artist.isBlank()) return false

        // Duration guard: strictly 1:20 (80_000ms) .. 8:00 (480_000ms) when duration is known
        if (candidate.durationMs > 0L && (candidate.durationMs < MIN_RADIO_DURATION_MS || candidate.durationMs > MAX_RADIO_DURATION_MS)) {
            return false
        }

        val seedAllowed = "${seedTrack.title} ${seedTrack.artist} ${seedTrack.album} ${seedTrack.genre.orEmpty()}".lowercase()
        val hay = "${candidate.title} ${candidate.artist} ${candidate.album} ${candidate.genre.orEmpty()}".lowercase()

        if (BLOCKED_PHRASES.any { phrase -> hay.contains(phrase) && !seedAllowed.contains(phrase) }) {
            return false
        }

        if (BLOCKED_WORD_REGEX.findAll(hay).any { match ->
                val word = match.value.lowercase()
                !seedAllowed.contains(word)
            }
        ) {
            return false
        }

        return musicCatalogApi.isCleanMusicTrack(candidate, queryHint = seedAllowed)
    }

    private fun regionQuerySuffix(region: MusicRegion): String = when (region) {
        MusicRegion.INDONESIA -> "indonesia"
        MusicRegion.KOREAN_JAPANESE -> "korean japanese"
        MusicRegion.WESTERN -> "english"
        MusicRegion.GLOBAL -> ""
    }

    private fun buildExclusionKeys(tracks: List<Track>): Set<String> =
        tracks.map { RadioTextNormalizer.normalizedTrackKey(it) }.toSet()

    private fun buildTitleExclusionKeys(tracks: List<Track>): Set<String> =
        tracks.map { RadioTextNormalizer.normalizeTitle(it.title) }.filter { it.isNotBlank() }.toSet()

    private fun buildExcludedVideoIds(tracks: List<Track>): Set<String> =
        tracks.mapNotNull { RadioTextNormalizer.extractVideoId(it) }.toSet()

    companion object {
        private const val MIN_VERIFIED_AHEAD = 5
        private const val MIN_RADIO_DURATION_MS = 80_000L // 1:20
        private const val MAX_RADIO_DURATION_MS = 480_000L // 8:00

        private val BLOCKED_PHRASES = listOf(
            "minus one",
            "sped up",
            "sped-up",
            "slowed",
            "reverb",
            "8d audio",
            "ai cover",
            "ai voice",
            "lagu anak",
            "nursery rhyme",
            "live concert",
            "full album",
            "1 hour",
            "youtube shorts",
            "#shorts",
            "no vocal",
            "without vocal",
            "tribute to",
            "organ tunggal",
            "guided meditation"
        )

        private val BLOCKED_WORD_REGEX = Regex(
            "\\b(karaoke|instrumental|nightcore|8d|remix|koplo|dangdut|parody|parodi|reaction|podcast|tutorial|asmr|ringtone|compilation|mashup|jedag|jedug|shorts)\\b",
            RegexOption.IGNORE_CASE
        )
    }
}
