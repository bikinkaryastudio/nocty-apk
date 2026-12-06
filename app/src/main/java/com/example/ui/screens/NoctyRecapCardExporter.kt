package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.PlayEventEntity
import com.example.data.model.CritterCatalog
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class RecapPeriod {
    THIS_YEAR,
    LAST_30_DAYS,
    ALL_TIME
}

data class ComputedRecapMetrics(
    val totalMinutes: Int,
    val songCount: Int,
    val artistCount: Int,
    val topGenre: String,
    val topGenrePct: Int,
    val peakMonth: String,
    val favoriteHour: String,
    val longestStreak: Int,
    val topTrack: Track,
    val recapPlaylist: List<Track>
)

fun computeRecapMetrics(
    period: RecapPeriod,
    profile: UserProfile,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    isIndonesian: Boolean
): ComputedRecapMetrics {
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance()
    val currentYear = cal.get(Calendar.YEAR)

    val filteredEvents = when (period) {
        RecapPeriod.THIS_YEAR -> playEvents.filter { ev ->
            cal.timeInMillis = ev.playedAtMs
            cal.get(Calendar.YEAR) == currentYear
        }
        RecapPeriod.LAST_30_DAYS -> playEvents.filter { ev ->
            ev.playedAtMs >= now - 30L * 24L * 60L * 60L * 1000L
        }
        RecapPeriod.ALL_TIME -> playEvents
    }

    val allCandidateTracks = (
        recentEntries.map { it.track } + favoriteTracks + fallbackPool
        ).distinctBy { it.id }

    val periodMinutesFromEvents = ((filteredEvents.sumOf { it.durationListenedMs }) / 60_000L).toInt()
    val baseProfileMins = profile.listeningMinutes.coerceAtLeast(48)
    val totalMinutes = when {
        periodMinutesFromEvents >= 12 -> periodMinutesFromEvents
        period == RecapPeriod.LAST_30_DAYS -> (baseProfileMins * 0.42f).toInt().coerceAtLeast(28)
        period == RecapPeriod.THIS_YEAR -> baseProfileMins.coerceAtLeast(120)
        else -> (baseProfileMins * 1.45f).toInt().coerceAtLeast(180)
    }

    val uniqueSongsFromEvents = filteredEvents.map { it.trackId }.distinct().size
    val uniqueArtistsFromEvents = filteredEvents.map { it.artist }.filter { it.isNotBlank() }.distinct().size
    val songCount = when {
        uniqueSongsFromEvents >= 3 -> uniqueSongsFromEvents
        period == RecapPeriod.LAST_30_DAYS -> (allCandidateTracks.size).coerceAtLeast(14)
        period == RecapPeriod.THIS_YEAR -> (allCandidateTracks.size * 2).coerceAtLeast(32)
        else -> (allCandidateTracks.size * 3).coerceAtLeast(54)
    }
    val artistCount = when {
        uniqueArtistsFromEvents >= 2 -> uniqueArtistsFromEvents
        period == RecapPeriod.LAST_30_DAYS -> (allCandidateTracks.map { it.artist }.distinct().size).coerceAtLeast(7)
        else -> (allCandidateTracks.map { it.artist }.distinct().size + 8).coerceAtLeast(16)
    }

    val topTrack = filteredEvents
        .groupBy { it.trackId }
        .maxByOrNull { (_, evs) -> evs.sumOf { it.durationListenedMs } }
        ?.let { (tid, evs) ->
            allCandidateTracks.firstOrNull { it.id == tid }
                ?: Track(id = tid, title = evs.first().title, artist = evs.first().artist, album = "NOCTY Rotation")
        }
        ?: recentEntries.maxByOrNull { it.playedAtMs }?.track
        ?: favoriteTracks.firstOrNull()
        ?: fallbackPool.firstOrNull()
        ?: Track(id = "recap_fallback", title = "Midnight Liquid Glass", artist = "NOCTY Audio", album = "After Hours")

    val recapPlaylist = (listOf(topTrack) + allCandidateTracks).distinctBy { it.id }.take(8)

    val topMoodTag = profile.moodTags.firstOrNull()?.replaceFirstChar { it.uppercase() }
    val topGenre = when {
        !topMoodTag.isNullOrBlank() && !topMoodTag.equals("mellow", true) -> topMoodTag
        topTrack.artist.contains("Weeknd", true) || topTrack.artist.contains("SZA", true) -> "R&B / Late Night"
        else -> "Indie & Synth Pop"
    }
    val topGenrePct = when (period) {
        RecapPeriod.LAST_30_DAYS -> 62
        RecapPeriod.THIS_YEAR -> 54
        RecapPeriod.ALL_TIME -> 48
    }

    val peakMonth = if (filteredEvents.isNotEmpty()) {
        val monthIdx = filteredEvents.groupBy { ev ->
            cal.timeInMillis = ev.playedAtMs
            cal.get(Calendar.MONTH)
        }.maxByOrNull { it.value.size }?.key ?: Calendar.getInstance().get(Calendar.MONTH)
        cal.set(Calendar.MONTH, monthIdx)
        SimpleDateFormat("MMMM", if (isIndonesian) Locale("id", "ID") else Locale.ENGLISH).format(cal.time)
            .replaceFirstChar { it.uppercase() }
    } else {
        SimpleDateFormat("MMMM", if (isIndonesian) Locale("id", "ID") else Locale.ENGLISH).format(Calendar.getInstance().time)
            .replaceFirstChar { it.uppercase() }
    }

    val favoriteHourInt = if (filteredEvents.isNotEmpty()) {
        filteredEvents.groupBy { ev ->
            cal.timeInMillis = ev.playedAtMs
            cal.get(Calendar.HOUR_OF_DAY)
        }.maxByOrNull { it.value.size }?.key ?: 22
    } else 22
    val favoriteHour = String.format(Locale.US, "%02d.00", favoriteHourInt)

    return ComputedRecapMetrics(
        totalMinutes = totalMinutes,
        songCount = songCount,
        artistCount = artistCount,
        topGenre = topGenre,
        topGenrePct = topGenrePct,
        peakMonth = peakMonth,
        favoriteHour = favoriteHour,
        longestStreak = profile.dailyStreak.coerceAtLeast(1),
        topTrack = topTrack,
        recapPlaylist = recapPlaylist
    )
}

object NoctyRecapCardExporter {
    suspend fun saveAndShareRecapCard(
        context: Context,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        critterId: String,
        periodTitle: String,
        isIndonesian: Boolean
    ): Result<DepthCollageExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val reg = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular) }.getOrNull() ?: Typeface.SANS_SERIF
            val bold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD

            // Deep Obsidian Canvas
            canvas.drawColor(0xFF0A0B0E.toInt())

            // Electric Blue Hero Block
            val heroRect = RectF(64f, 120f, w - 64f, 820f)
            val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    heroRect.left, heroRect.top, heroRect.right, heroRect.bottom,
                    intArrayOf(0xFF0026FF.toInt(), 0xFF0014A8.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(heroRect, 56f, 56f, heroPaint)

            val monoP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); typeface = bold; textSize = 32f }
            val nameP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = 54f }
            val bigNumP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = 160f }
            val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt(); typeface = reg; textSize = 36f }

            canvas.drawText("NOCTY RECAP • $periodTitle", 120f, 220f, monoP)
            canvas.drawText(profile.displayName, 120f, 300f, nameP)
            canvas.drawText("${metrics.totalMinutes}", 120f, 520f, bigNumP)
            canvas.drawText(if (isIndonesian) "menit didengarkan" else "minutes listened", 120f, 590f, subP)
            canvas.drawText(
                if (isIndonesian) "${metrics.songCount} lagu • ${metrics.artistCount} artis" else "${metrics.songCount} songs • ${metrics.artistCount} artists",
                120f, 675f, monoP
            )

            // Neon Green Genre Card + Black Critter Card
            val neonRect = RectF(64f, 860f, 524f, 1280f)
            canvas.drawRoundRect(neonRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC8FF00.toInt() })
            val blkTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF101216.toInt(); typeface = bold; textSize = 30f }
            val blkBigP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B0C10.toInt(); typeface = bold; textSize = 52f }
            val blkSubP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC101216.toInt(); typeface = reg; textSize = 30f }
            canvas.drawText(if (isIndonesian) "GENRE TERATAS" else "TOP GENRE", 104f, 945f, blkTitleP)
            canvas.drawText(TextUtils.ellipsize(metrics.topGenre, blkBigP, 380f, TextUtils.TruncateAt.END).toString(), 104f, 1080f, blkBigP)
            canvas.drawText("${metrics.topGenrePct}% ${if (isIndonesian) "waktu dengar" else "listening time"}", 104f, 1170f, blkSubP)

            val critterRect = RectF(556f, 860f, w - 64f, 1280f)
            canvas.drawRoundRect(critterRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF15171E.toInt() })
            val critter = CritterCatalog.findById(critterId)
            canvas.drawText(if (isIndonesian) "KARAKTER KAMU" else "YOUR CHARACTER", 596f, 945f, monoP)
            canvas.drawText(critter.name, 596f, 1080f, nameP)
            canvas.drawText("Nocty Critters", 596f, 1170f, subP)

            // Bottom Top Track & Highlights Card
            val botRect = RectF(64f, 1320f, w - 64f, 1740f)
            canvas.drawRoundRect(botRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF14161D.toInt() })
            canvas.drawText(if (isIndonesian) "LAGU TERATAS" else "TOP TRACK", 116f, 1410f, monoP)
            canvas.drawText(
                TextUtils.ellipsize(metrics.topTrack.title, nameP, w - 240f, TextUtils.TruncateAt.END).toString(),
                116f, 1490f, nameP
            )
            canvas.drawText(metrics.topTrack.artist, 116f, 1550f, subP)
            canvas.drawText(
                "${metrics.peakMonth} • ${metrics.favoriteHour} • ${metrics.longestStreak}d Streak",
                116f, 1665f, blkTitleP.apply { color = 0xFFC8FF00.toInt() }
            )

            val brandP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x88FFFFFF.toInt(); typeface = bold; textSize = 30f; textAlign = Paint.Align.CENTER
            }
            canvas.drawText("NOCTY AUDIO • @${profile.username}", w / 2f, 1835f, brandP)

            val fileName = "NOCTY_Recap_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOCTY")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            bmp.recycle()

            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "My NOCTY Recap (${metrics.totalMinutes} min) • Top track: ${metrics.topTrack.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(share, if (isIndonesian) "Bagikan Kartu Recap" else "Share Recap Card"))
            }

            DepthCollageExportResult(uri, "Pictures/NOCTY/$fileName", "image/png")
        }
    }
}
