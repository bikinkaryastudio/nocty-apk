package com.example.data.local

import com.example.data.model.AudioStreamTier
import com.example.data.model.Track
import com.example.data.remote.ResolvedStream
import kotlinx.coroutines.flow.Flow

sealed interface VerifiedTrackLookupResult {
    data class FreshHit(
        val entry: VerifiedTrackIndexEntity,
        val resolvedStream: ResolvedStream
    ) : VerifiedTrackLookupResult

    data class NeedsUrlRefresh(
        val entry: VerifiedTrackIndexEntity
    ) : VerifiedTrackLookupResult
}

/**
 * Persistent Room-backed index storing verified permanent stream IDs (after Strict Track Matching)
 * plus a rolling 45-minute stream URL cache for instant playback (< 0.4s) across Koleksi,
 * Putar Cepat, Riwayat, Playlist, and Play Queue.
 */
class VerifiedTrackIndexStore(
    private val dao: NoctyVerifiedTrackIndexDao
) {
    val indexedCountFlow: Flow<Int> = dao.observeIndexedCount()

    fun buildStrictKey(track: Track): String {
        val artistNorm = track.artist.lowercase().trim()
        val titleNorm = track.title.lowercase().trim()
        val durSec = track.durationMs / 1000L
        return "v2_strict::${artistNorm}::${titleNorm}::${durSec}"
    }

    suspend fun lookup(
        track: Track,
        bypassCachedUrl: Boolean = false
    ): VerifiedTrackLookupResult? {
        val key = buildStrictKey(track)
        val entry = dao.getByKey(key)
            ?: dao.getByTrackId(track.id)?.takeIf {
                it.title.equals(track.title, ignoreCase = true) &&
                    it.artist.equals(track.artist, ignoreCase = true)
            }
            ?: return null

        if (entry.permanentMediaId.isBlank()) return null

        val url = entry.cachedStreamUrl?.trim()?.takeIf { it.startsWith("https://") }
        val ageMs = System.currentTimeMillis() - entry.urlCachedAtMs
        val isFresh = !bypassCachedUrl && url != null && entry.urlCachedAtMs > 0L && ageMs in 0L..STREAM_URL_TTL_MS

        return if (isFresh && url != null) {
            VerifiedTrackLookupResult.FreshHit(
                entry = entry,
                resolvedStream = ResolvedStream(
                    url = url,
                    isFullStream = true,
                    durationMs = entry.resolvedDurationMs.takeIf { it > 30_000L } ?: track.durationMs,
                    tier = AudioStreamTier.TIER3_FULL_STREAM,
                    bitrateKbps = entry.bitrateKbps.takeIf { it > 0 } ?: 192,
                    codec = entry.codec.ifBlank { "AAC" },
                    sampleRateHz = entry.sampleRateHz.takeIf { it > 0 } ?: 44100,
                    userAgent = entry.resolvedUserAgent,
                    useBrowserReferer = entry.useBrowserReferer,
                    permanentMediaId = entry.permanentMediaId,
                    permanentSourceType = entry.sourceType
                )
            )
        } else {
            VerifiedTrackLookupResult.NeedsUrlRefresh(entry = entry)
        }
    }

    suspend fun hasFreshIndexedHit(track: Track): Boolean {
        return lookup(track, bypassCachedUrl = false) is VerifiedTrackLookupResult.FreshHit
    }

    suspend fun saveVerifiedIndex(
        track: Track,
        permanentMediaId: String,
        sourceType: String,
        resolved: ResolvedStream
    ) {
        val cleanId = permanentMediaId.trim()
        val cleanUrl = resolved.url?.trim()?.takeIf { it.startsWith("https://") } ?: return
        if (cleanId.isBlank()) return
        val now = System.currentTimeMillis()
        dao.upsert(
            VerifiedTrackIndexEntity(
                indexKey = buildStrictKey(track),
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                durationMs = track.durationMs,
                sourceType = sourceType.uppercase(),
                permanentMediaId = cleanId,
                cachedStreamUrl = cleanUrl,
                resolvedUserAgent = resolved.resolvedUserAgent,
                useBrowserReferer = resolved.useBrowserReferer,
                bitrateKbps = resolved.bitrateKbps.takeIf { it > 0 } ?: 192,
                codec = resolved.codec.ifBlank { "AAC" },
                sampleRateHz = resolved.sampleRateHz.takeIf { it > 0 } ?: 44100,
                resolvedDurationMs = resolved.durationMs.takeIf { it > 30_000L } ?: track.durationMs,
                urlCachedAtMs = now,
                indexedAtMs = now
            )
        )
    }

    suspend fun updateRefreshedStream(
        entry: VerifiedTrackIndexEntity,
        track: Track,
        resolved: ResolvedStream
    ) {
        val cleanUrl = resolved.url?.trim()?.takeIf { it.startsWith("https://") } ?: return
        val now = System.currentTimeMillis()
        dao.updateCachedStream(
            indexKey = entry.indexKey,
            streamUrl = cleanUrl,
            userAgent = resolved.resolvedUserAgent,
            useBrowserReferer = resolved.useBrowserReferer,
            bitrateKbps = resolved.bitrateKbps.takeIf { it > 0 } ?: entry.bitrateKbps,
            codec = resolved.codec.ifBlank { entry.codec },
            sampleRateHz = resolved.sampleRateHz.takeIf { it > 0 } ?: entry.sampleRateHz,
            resolvedDurationMs = resolved.durationMs.takeIf { it > 30_000L } ?: entry.resolvedDurationMs.takeIf { it > 30_000L } ?: track.durationMs,
            cachedAtMs = now
        )
    }

    suspend fun invalidateCachedStreamUrl(track: Track) {
        dao.invalidateStreamUrl(indexKey = buildStrictKey(track), trackId = track.id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    companion object {
        const val STREAM_URL_TTL_MS = 45L * 60L * 1000L
    }
}
