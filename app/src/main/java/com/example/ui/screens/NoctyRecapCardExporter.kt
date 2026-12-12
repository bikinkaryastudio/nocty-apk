package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.R
import com.example.data.local.PlayEventEntity
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class RecapPeriod {
    THIS_YEAR,
    LAST_30_DAYS,
    ALL_TIME
}

enum class PassportPage(
    val index: Int,
    val code: String,
    val titleEn: String,
    val titleId: String,
    val shortTabLabel: String
) {
    COVER(0, "COVER", "PASSPORT COVER", "SAMPUL PASPOR", "Cover"),
    PAGE_01_IDENTITY(1, "01", "YOUR SOUND IDENTITY", "IDENTITAS SUARAMU", "01"),
    PAGE_02_TOP_TRACK(2, "02", "TOP TRACK & ARTIST", "LAGU & ARTIS TERATAS", "02"),
    PAGE_03_RHYTHM(3, "03", "YOUR RHYTHM & STREAK", "RITME & STREAK", "03"),
    PAGE_04_SUMMARY(4, "04", "MUSIC SUMMARY & SHARE", "RINGKASAN & BAGIKAN", "04")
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
    val recapPlaylist: List<Track>,
    // NOCTY Music Passport real-time metrics
    val daysListening: Int,
    val songsPlayedCount: Int,
    val topTrackPlayCount: Int,
    val topArtistName: String,
    val hdTopTrackCoverUrl: String?,
    val activeMonths: Set<Int>, // 0..11 (Calendar.JANUARY..DECEMBER)
    val dominantMood: String,
    val favoriteWindowEn: String,
    val favoriteWindowId: String,
    val mostActiveDayShort: String,
    val mostActiveDayIndex: Int, // 0=Mon .. 6=Sun
    val weeklyBarRatios: List<Float>, // 7 entries Mon..Sun (0f..1f)
    val totalLikedCount: Int
)

private val MZSTATIC_RES_REGEX = Regex("""(\d+x\d+bb)""")

fun upscaleCoverUrlTo1000(coverUrl: String?): String? {
    val clean = coverUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return if (MZSTATIC_RES_REGEX.containsMatchIn(clean)) {
        clean.replace(MZSTATIC_RES_REGEX, "1000x1000bb")
    } else {
        clean
    }
}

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

    val filteredRecent = when (period) {
        RecapPeriod.THIS_YEAR -> recentEntries.filter { entry ->
            cal.timeInMillis = entry.playedAtMs
            cal.get(Calendar.YEAR) == currentYear
        }
        RecapPeriod.LAST_30_DAYS -> recentEntries.filter { entry ->
            entry.playedAtMs >= now - 30L * 24L * 60L * 60L * 1000L
        }
        RecapPeriod.ALL_TIME -> recentEntries
    }

    val allCandidateTracks = (
        filteredRecent.map { it.track } + recentEntries.map { it.track } + favoriteTracks + fallbackPool
        ).distinctBy { it.id }

    val periodMinutesFromEvents = ((filteredEvents.sumOf { it.durationListenedMs }) / 60_000L).toInt()
    val baseProfileMins = profile.listeningMinutes.coerceAtLeast(1)
    val totalMinutes = when {
        periodMinutesFromEvents > 0 -> maxOf(periodMinutesFromEvents, if (period == RecapPeriod.THIS_YEAR) baseProfileMins else periodMinutesFromEvents)
        filteredRecent.isNotEmpty() -> maxOf(baseProfileMins, filteredRecent.size * 3)
        period == RecapPeriod.LAST_30_DAYS -> (baseProfileMins * 0.45f).toInt().coerceAtLeast(1)
        period == RecapPeriod.THIS_YEAR -> baseProfileMins
        else -> (baseProfileMins * 1.25f).toInt().coerceAtLeast(baseProfileMins)
    }

    val uniqueSongsFromEvents = filteredEvents.map { it.trackId }.distinct().size
    val uniqueRecentSongs = filteredRecent.map { it.track.id }.distinct().size
    val uniqueArtistsFromEvents = filteredEvents.map { it.artist }.filter { it.isNotBlank() }.distinct().size
    val uniqueArtistsFallback = (filteredRecent.map { it.track.artist } + favoriteTracks.map { it.artist })
        .filter { it.isNotBlank() }
        .distinct()
        .size

    val songCount = when {
        uniqueSongsFromEvents > 0 -> uniqueSongsFromEvents
        uniqueRecentSongs > 0 -> uniqueRecentSongs
        favoriteTracks.isNotEmpty() -> favoriteTracks.size
        else -> allCandidateTracks.size.coerceAtLeast(1)
    }

    val songsPlayedCount = when {
        filteredEvents.isNotEmpty() -> filteredEvents.size
        filteredRecent.isNotEmpty() -> filteredRecent.size
        else -> (totalMinutes / 3).coerceAtLeast(songCount)
    }

    val artistCount = when {
        uniqueArtistsFromEvents > 0 -> uniqueArtistsFromEvents
        uniqueArtistsFallback > 0 -> uniqueArtistsFallback
        else -> allCandidateTracks.map { it.artist }.filter { it.isNotBlank() }.distinct().size.coerceAtLeast(1)
    }

    val groupedByTrack = filteredEvents.groupBy { it.trackId }
    val topEntry = groupedByTrack.maxByOrNull { (_, evs) ->
        evs.size * 10_000L + evs.sumOf { it.durationListenedMs }
    }

    val rawTopTrack = topEntry?.let { (tid, evs) ->
        allCandidateTracks.firstOrNull { it.id == tid }
            ?: Track(
                id = tid,
                title = evs.first().title,
                artist = evs.first().artist,
                album = evs.first().album.ifBlank { "NOCTY Rotation" },
                coverUrl = evs.firstNotNullOfOrNull { it.coverUrl }
            )
    }
        ?: filteredRecent.firstOrNull()?.track
        ?: recentEntries.maxByOrNull { it.playedAtMs }?.track
        ?: favoriteTracks.firstOrNull()
        ?: fallbackPool.firstOrNull()
        ?: Track(id = "recap_fallback", title = "Midnight Liquid Glass", artist = "NOCTY Audio", album = "After Hours")

    val hdCover = upscaleCoverUrlTo1000(rawTopTrack.coverUrl)
        ?: upscaleCoverUrlTo1000(allCandidateTracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl)
    val topTrack = rawTopTrack.copy(coverUrl = hdCover ?: rawTopTrack.coverUrl)

    val topTrackPlayCount = when {
        topEntry != null -> topEntry.value.size
        filteredRecent.isNotEmpty() -> filteredRecent.count { it.track.id == topTrack.id }.coerceAtLeast(1)
        else -> (songsPlayedCount / 4).coerceAtLeast(1)
    }

    val topArtistName = filteredEvents
        .filter { it.artist.isNotBlank() }
        .groupBy { it.artist }
        .maxByOrNull { (_, evs) -> evs.size * 10_000L + evs.sumOf { it.durationListenedMs } }
        ?.key
        ?: topTrack.artist.ifBlank { "NOCTY Artist" }

    val recapPlaylist = (listOf(topTrack) + allCandidateTracks).distinctBy { it.id }.take(8)

    val moodFrequency = (
        allCandidateTracks.filter { it.id in filteredEvents.map { ev -> ev.trackId }.toSet() || filteredRecent.any { r -> r.track.id == it.id } }
            .map { it.moodTag } + profile.moodTags
        )
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
    val dominantMood = moodFrequency.maxByOrNull { it.value }?.key
        ?: profile.moodTags.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: if (isIndonesian) "Tengah Malam" else "Late Night"

    val topGenre = (allCandidateTracks.mapNotNull { it.genre?.takeIf { g -> g.isNotBlank() } }.firstOrNull())
        ?: dominantMood

    val topGenrePct = when {
        moodFrequency.values.sum() > 0 -> {
            val maxCount = moodFrequency.values.maxOrNull() ?: 1
            ((maxCount.toFloat() / moodFrequency.values.sum().toFloat()) * 100f).toInt().coerceIn(32, 86)
        }
        else -> 54
    }

    val timestamps = buildList {
        filteredEvents.forEach { add(it.playedAtMs) }
        if (isEmpty()) {
            filteredRecent.forEach { add(it.playedAtMs) }
        }
    }

    val activeMonthsSet = if (timestamps.isNotEmpty()) {
        timestamps.map { ts ->
            cal.timeInMillis = ts
            cal.get(Calendar.MONTH)
        }.toSet()
    } else {
        setOf(Calendar.getInstance().get(Calendar.MONTH))
    }

    val peakMonth = if (timestamps.isNotEmpty()) {
        val monthIdx = timestamps.groupBy { ts ->
            cal.timeInMillis = ts
            cal.get(Calendar.MONTH)
        }.maxByOrNull { it.value.size }?.key ?: Calendar.getInstance().get(Calendar.MONTH)
        cal.set(Calendar.MONTH, monthIdx)
        SimpleDateFormat("MMMM", if (isIndonesian) Locale("id", "ID") else Locale.ENGLISH).format(cal.time)
            .replaceFirstChar { it.uppercase() }
    } else {
        SimpleDateFormat("MMMM", if (isIndonesian) Locale("id", "ID") else Locale.ENGLISH).format(Calendar.getInstance().time)
            .replaceFirstChar { it.uppercase() }
    }

    val distinctDayKeys = timestamps.map { ts ->
        cal.timeInMillis = ts
        cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }.distinct().sorted()

    val computedStreakFromTimestamps = if (distinctDayKeys.isNotEmpty()) {
        var best = 1
        var cur = 1
        for (i in 1 until distinctDayKeys.size) {
            val prev = distinctDayKeys[i - 1]
            val curr = distinctDayKeys[i]
            if (curr == prev + 1) {
                cur++
                if (cur > best) best = cur
            } else {
                cur = 1
            }
        }
        best
    } else 1

    val longestStreak = maxOf(profile.dailyStreak.coerceAtLeast(1), computedStreakFromTimestamps)
    val daysListening = maxOf(distinctDayKeys.size, longestStreak, if (totalMinutes > 0) 1 else 0)

    // Weekly Mon..Sun counts (0=Mon .. 6=Sun)
    val dayCounts = IntArray(7)
    val hourCounts = IntArray(24)
    if (timestamps.isNotEmpty()) {
        timestamps.forEach { ts ->
            cal.timeInMillis = ts
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val monIdx = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            dayCounts[monIdx]++
            val hr = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourCounts[hr]++
        }
    } else {
        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val monIdx = when (todayDow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        dayCounts[monIdx] = 1
        hourCounts[21] = 1
    }

    val maxDayCount = dayCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val weeklyBarRatios = dayCounts.map { count ->
        if (count == 0) 0.14f else (0.28f + 0.72f * (count.toFloat() / maxDayCount.toFloat())).coerceIn(0.14f, 1f)
    }

    val mostActiveDayIndex = dayCounts.indices.maxByOrNull { dayCounts[it] } ?: 3
    val shortDaysEn = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
    val shortDaysId = listOf("SEN", "SEL", "RAB", "KAM", "JUM", "SAB", "MIN")
    val fullDaysEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val fullDaysId = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    val mostActiveDayShort = if (isIndonesian) shortDaysId[mostActiveDayIndex] else shortDaysEn[mostActiveDayIndex]
    val peakDayNameEn = fullDaysEn[mostActiveDayIndex]
    val peakDayNameId = fullDaysId[mostActiveDayIndex]

    // Find best 3-hour sliding window
    var bestStartHour = 20
    var bestWindowSum = -1
    for (startHr in 0..21) {
        val sum = hourCounts[startHr] + hourCounts[startHr + 1] + hourCounts[startHr + 2]
        if (sum > bestWindowSum) {
            bestWindowSum = sum
            bestStartHour = startHr
        }
    }
    val favoriteHourInt = hourCounts.indices.maxByOrNull { hourCounts[it] } ?: 21
    val favoriteHour = String.format(Locale.US, "%02d.00", favoriteHourInt)

    val endHr = (bestStartHour + 3) % 24
    val partOfDayEn = when (bestStartHour) {
        in 5..11 -> "mornings"
        in 12..16 -> "afternoons"
        in 17..20 -> "evenings"
        else -> "nights"
    }
    val partOfDayId = when (bestStartHour) {
        in 5..11 -> "pagi"
        in 12..16 -> "siang"
        in 17..20 -> "malam"
        else -> "larut malam"
    }
    fun fmt12(h: Int): String = when {
        h == 0 -> "12AM"
        h < 12 -> "${h}AM"
        h == 12 -> "12PM"
        else -> "${h - 12}PM"
    }
    val favoriteWindowEn = "You listen best on $peakDayNameEn $partOfDayEn • ${fmt12(bestStartHour)}–${fmt12(endHr)}"
    val favoriteWindowId = String.format(
        Locale.US,
        "Kamu paling aktif dengar musik hari %s %s • %02d.00–%02d.00",
        peakDayNameId,
        partOfDayId,
        bestStartHour,
        endHr
    )

    return ComputedRecapMetrics(
        totalMinutes = totalMinutes,
        songCount = songCount,
        artistCount = artistCount,
        topGenre = topGenre,
        topGenrePct = topGenrePct,
        peakMonth = peakMonth,
        favoriteHour = favoriteHour,
        longestStreak = longestStreak,
        topTrack = topTrack,
        recapPlaylist = recapPlaylist,
        daysListening = daysListening,
        songsPlayedCount = songsPlayedCount,
        topTrackPlayCount = topTrackPlayCount,
        topArtistName = topArtistName,
        hdTopTrackCoverUrl = hdCover,
        activeMonths = activeMonthsSet,
        dominantMood = dominantMood,
        favoriteWindowEn = favoriteWindowEn,
        favoriteWindowId = favoriteWindowId,
        mostActiveDayShort = mostActiveDayShort,
        mostActiveDayIndex = mostActiveDayIndex,
        weeklyBarRatios = weeklyBarRatios,
        totalLikedCount = favoriteTracks.size
    )
}

object NoctyRecapCardExporter {

    private suspend fun loadBitmapOrNull(context: Context, model: Any?): Bitmap? {
        if (model == null) return null
        return runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(model)
                .allowHardware(false)
                .size(1000)
                .build()
            val result = loader.execute(request)
            result.image?.toBitmap()
        }.getOrNull()
    }

    suspend fun saveAndShareRecapCard(
        context: Context,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        critterId: String,
        periodTitle: String,
        isIndonesian: Boolean
    ): Result<DepthCollageExportResult> = saveAndSharePassportStory(
        context = context,
        profile = profile,
        metrics = metrics,
        page = PassportPage.PAGE_04_SUMMARY,
        periodTitle = periodTitle,
        isIndonesian = isIndonesian
    )

    suspend fun saveAndSharePassportStory(
        context: Context,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        page: PassportPage,
        periodTitle: String,
        isIndonesian: Boolean
    ): Result<DepthCollageExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val reg = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular) }.getOrNull() ?: Typeface.SANS_SERIF
            val bold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_extrabold) }.getOrNull()
                ?: runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD
            val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE
            val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

            // 1. Architectural Cutting-Mat Desk Background (#0D261C -> #143728)
            drawCuttingMatStoryBackdrop(canvas, w, h)

            // Fetch album cover or avatar bitmap if needed
            val coverBmp = loadBitmapOrNull(context, metrics.hdTopTrackCoverUrl ?: metrics.topTrack.coverUrl)
            val avatarSource: Any? = profile.localAvatarUri?.takeIf { it.isNotBlank() }
                ?: profile.avatarUrl?.takeIf { it.isNotBlank() }
            val avatarBmp = loadBitmapOrNull(context, avatarSource)

            // Top editorial Story Header
            val topLabelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD9EBDF.toInt()
                typeface = mono
                textSize = 26f
                letterSpacing = 0.16f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("NOCTY MUSIC PASSPORT • $periodTitle", w / 2f, 126f, topLabelP)

            // 2. Render Selected Passport Page Card in center
            when (page) {
                PassportPage.COVER -> drawStoryCoverPassport(canvas, w, h, profile, metrics, bold, mono, serifBold)
                PassportPage.PAGE_01_IDENTITY -> drawStoryPage01(canvas, w, h, profile, metrics, avatarBmp, reg, bold, mono, serifBold, isIndonesian)
                PassportPage.PAGE_02_TOP_TRACK -> drawStoryPage02(canvas, w, h, metrics, coverBmp, reg, bold, mono, serifBold, isIndonesian)
                PassportPage.PAGE_03_RHYTHM -> drawStoryPage03(canvas, w, h, metrics, reg, bold, mono, serifBold, isIndonesian)
                PassportPage.PAGE_04_SUMMARY -> drawStoryPage04(canvas, w, h, profile, metrics, reg, bold, mono, serifBold, isIndonesian)
            }

            // Bottom Watermark
            val footerP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xB8E2EFE6.toInt()
                typeface = mono
                textSize = 26f
                letterSpacing = 0.1f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("@${profile.username} • ISSUED BY NOCTY AUDIO", w / 2f, 1825f, footerP)

            val fileName = "NOCTY_Passport_${page.code}_${System.currentTimeMillis()}.png"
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
            coverBmp?.recycle()
            avatarBmp?.recycle()
            bmp.recycle()

            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    if (isIndonesian) {
                        "NOCTY Music Passport saya (${metrics.totalMinutes} menit • Top: ${metrics.topTrack.title})"
                    } else {
                        "My NOCTY Music Passport (${metrics.totalMinutes} min • Top: ${metrics.topTrack.title})"
                    }
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(
                    Intent.createChooser(
                        share,
                        if (isIndonesian) "Bagikan NOCTY Music Passport" else "Share NOCTY Music Passport"
                    )
                )
            }

            DepthCollageExportResult(uri, "Pictures/NOCTY/$fileName", "image/png")
        }
    }

    private fun drawCuttingMatStoryBackdrop(canvas: Canvas, w: Int, h: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF0C2319.toInt(), 0xFF133628.toInt(), 0xFF0A1D15.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle architectural cutting mat grid
        val minorGrid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x16B8DFC6.toInt()
            strokeWidth = 1.5f
        }
        val majorGrid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x2DB8DFC6.toInt()
            strokeWidth = 2.5f
        }
        val step = 45f
        var x = 0f
        var idx = 0
        while (x <= w) {
            canvas.drawLine(x, 0f, x, h.toFloat(), if (idx % 4 == 0) majorGrid else minorGrid)
            x += step
            idx++
        }
        var y = 0f
        idx = 0
        while (y <= h) {
            canvas.drawLine(0f, y, w.toFloat(), y, if (idx % 4 == 0) majorGrid else minorGrid)
            y += step
            idx++
        }

        // Soft botanical leaf shadow overlay
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x3D040E09.toInt()
            style = Paint.Style.FILL
        }
        for (i in 0..4) {
            canvas.save()
            canvas.translate(-40f + i * 95f, 180f + i * 110f)
            canvas.rotate(-28f + i * 14f)
            val leaf = Path().apply {
                moveTo(0f, 0f)
                cubicTo(140f, -90f, 360f, -45f, 470f, 30f)
                cubicTo(320f, 110f, 120f, 85f, 0f, 0f)
                close()
            }
            canvas.drawPath(leaf, shadowPaint)
            canvas.restore()
        }
    }

    private fun drawCardShadowAndRoundedRect(canvas: Canvas, rect: RectF, radius: Float, fillColor: Int) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x66020806.toInt()
        }
        val shadowRect = RectF(rect.left + 12f, rect.top + 24f, rect.right + 12f, rect.bottom + 24f)
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)

        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
    }

    private fun drawStoryCoverPassport(
        canvas: Canvas,
        w: Int,
        h: Int,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        bold: Typeface,
        mono: Typeface,
        serifBold: Typeface
    ) {
        // Peeking sticky bookmarks on right side
        val tabs = listOf(0xFFE84D42.toInt() to 480f, 0xFFFFD426.toInt() to 660f, 0xFF1B4DFF.toInt() to 840f)
        tabs.forEach { (col, yPos) ->
            canvas.drawRoundRect(
                RectF(885f, yPos, 975f, yPos + 120f),
                18f, 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
            )
        }

        val card = RectF(130f, 220f, 950f, 1620f)
        val shadowRect = RectF(card.left + 16f, card.top + 32f, card.right + 16f, card.bottom + 32f)
        canvas.drawRoundRect(shadowRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x7A020806.toInt() })

        val leatherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                card.left, card.top, card.right, card.bottom,
                intArrayOf(0xFF0A1326.toInt(), 0xFF122140.toInt(), 0xFF091020.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(card, 48f, 48f, leatherPaint)

        // Gold foil stitched inner frame
        val foilColor = 0xFFE5C06B.toInt()
        val inner = RectF(card.left + 44f, card.top + 44f, card.right - 44f, card.bottom - 44f)
        val stitchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x80E5C06B.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        canvas.drawRoundRect(inner, 32f, 32f, stitchPaint)

        // Spine highlight on left
        canvas.drawRect(card.left + 26f, card.top + 28f, card.left + 36f, card.bottom - 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF })

        val foilHeaderP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foilColor
            typeface = mono
            textSize = 30f
            letterSpacing = 0.2f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NOCTY LISTENER", w / 2f, 390f, foilHeaderP)

        val foilTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foilColor
            typeface = serifBold
            textSize = 72f
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PASSPORT", w / 2f, 475f, foilTitleP)

        // Dot-matrix NOCTY emblem in middle
        drawDotMatrixNoctyCanvas(canvas, w / 2f, 890f, 14f, foilColor)

        // Passport biometric emblem icon at bottom
        val bioRect = RectF(w / 2f - 48f, 1340f, w / 2f + 48f, 1404f)
        val bioPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foilColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(bioRect, 8f, 8f, bioPaint)
        canvas.drawCircle(w / 2f, 1372f, 16f, bioPaint)

        val holderP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xD9E5C06B.toInt()
            typeface = mono
            textSize = 26f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText(profile.displayName.uppercase(), w / 2f, 1485f, holderP)
        canvas.drawText("${metrics.daysListening} DAYS • ${metrics.totalMinutes} MIN", w / 2f, 1530f, holderP)
    }

    private fun drawStoryPage01(
        canvas: Canvas,
        w: Int,
        h: Int,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        avatarBmp: Bitmap?,
        reg: Typeface,
        bold: Typeface,
        mono: Typeface,
        serifBold: Typeface,
        isIndonesian: Boolean
    ) {
        val card = RectF(90f, 195f, w - 90f, 1705f)
        drawCardShadowAndRoundedRect(canvas, card, 40f, 0xFFF5EFE2.toInt())

        val inkDark = 0xFF161A23.toInt()
        val inkMuted = 0xFF5D6575.toInt()

        val codeP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B4DFF.toInt(); typeface = mono; textSize = 28f; letterSpacing = 0.14f }
        canvas.drawText("01 YOUR SOUND IDENTITY", card.left + 56f, card.top + 86f, codeP)

        val headP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark; typeface = serifBold; textSize = 58f }
        canvas.drawText("YOUR YEAR, STAMPED", card.left + 56f, card.top + 162f, headP)

        // Passport Photo Frame (Soft Blue)
        val photoFrame = RectF(card.left + 56f, card.top + 210f, card.left + 370f, card.top + 590f)
        canvas.drawRoundRect(photoFrame, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCEE0FA.toInt() })
        if (avatarBmp != null) {
            canvas.save()
            val clip = Path().apply { addRoundRect(RectF(photoFrame.left + 14f, photoFrame.top + 14f, photoFrame.right - 14f, photoFrame.bottom - 14f), 18f, 18f, Path.Direction.CW) }
            canvas.clipPath(clip)
            val inner = RectF(photoFrame.left + 14f, photoFrame.top + 14f, photoFrame.right - 14f, photoFrame.bottom - 14f)
            canvas.drawBitmap(avatarBmp, null, inner, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            val initP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF10244E.toInt(); typeface = bold; textSize = 112f; textAlign = Paint.Align.CENTER }
            canvas.drawText(profile.displayName.take(1).uppercase(), photoFrame.centerX(), photoFrame.centerY() + 36f, initP)
        }

        // Right-side Passport Fields
        val fx = card.left + 410f
        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = inkMuted; typeface = mono; textSize = 22f; letterSpacing = 0.1f }
        val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark; typeface = bold; textSize = 38f }
        val bigStatP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark; typeface = bold; textSize = 68f }

        canvas.drawText(if (isIndonesian) "PEMEGANG" else "HOLDER", fx, card.top + 250f, lblP)
        canvas.drawText(TextUtils.ellipsize(profile.displayName, valP, 420f, TextUtils.TruncateAt.END).toString(), fx, card.top + 300f, valP)

        canvas.drawText("DAYS LISTENING", fx, card.top + 388f, lblP)
        canvas.drawText("${metrics.daysListening}", fx, card.top + 458f, bigStatP)

        canvas.drawText("SONGS PLAYED", fx, card.top + 528f, lblP)
        canvas.drawText("${metrics.songsPlayedCount}", fx, card.top + 598f, bigStatP)

        // Divider
        canvas.drawLine(card.left + 56f, card.top + 650f, card.right - 56f, card.top + 650f, Paint().apply { color = 0x26161A23; strokeWidth = 2f })

        // 12-Month Stamp Grid
        val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val stampBaseX = card.left + 64f
        val stampBaseY = card.top + 705f
        val cellW = 195f
        val cellH = 148f
        months.forEachIndexed { idx, m ->
            val col = idx % 4
            val row = idx / 4
            val cx = stampBaseX + col * cellW + cellW / 2f
            val cy = stampBaseY + row * cellH + cellH / 2f
            val isActive = idx in metrics.activeMonths
            canvas.save()
            canvas.rotate(if (idx % 2 == 0) -6f else 5f, cx, cy)
            val stampColor = if (isActive) {
                when (idx % 3) {
                    0 -> 0xFF1B4DFF.toInt()
                    1 -> 0xFFE84D42.toInt()
                    else -> 0xFF136F48.toInt()
                }
            } else {
                0x385D6575.toInt()
            }
            val r = RectF(cx - 76f, cy - 48f, cx + 76f, cy + 48f)
            canvas.drawRoundRect(r, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                style = Paint.Style.STROKE
                strokeWidth = if (isActive) 5f else 2.5f
            })
            val mP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                typeface = mono
                textSize = 32f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(m, cx, cy + 10f, mP)
            canvas.restore()
        }

        // Tilted Vibe Sticker
        canvas.save()
        canvas.rotate(-3.5f, w / 2f, card.top + 1295f)
        val sticker = RectF(card.left + 110f, card.top + 1210f, card.right - 110f, card.top + 1390f)
        canvas.drawRoundRect(sticker, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD426.toInt() })
        val stTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF12141A.toInt(); typeface = bold; textSize = 30f; textAlign = Paint.Align.CENTER }
        val stVal = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF12141A.toInt(); typeface = serifBold; textSize = 52f; textAlign = Paint.Align.CENTER }
        canvas.drawText("HELLO, my vibe is", w / 2f, sticker.top + 62f, stTitle)
        canvas.drawText(metrics.dominantMood, w / 2f, sticker.top + 132f, stVal)
        canvas.restore()
    }

    private fun drawStoryPage02(
        canvas: Canvas,
        w: Int,
        h: Int,
        metrics: ComputedRecapMetrics,
        coverBmp: Bitmap?,
        reg: Typeface,
        bold: Typeface,
        mono: Typeface,
        serifBold: Typeface,
        isIndonesian: Boolean
    ) {
        // Upper Coral Red half + Lower Cream Paper half
        val topCard = RectF(90f, 195f, w - 90f, 825f)
        drawCardShadowAndRoundedRect(canvas, topCard, 40f, 0xFFE84D42.toInt())

        val monoWhiteP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt(); typeface = mono; textSize = 28f; letterSpacing = 0.14f }
        canvas.drawText("02 TOP TRACK & ARTIST", topCard.left + 56f, topCard.top + 86f, monoWhiteP)

        val giantP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = 188f }
        canvas.drawText("${metrics.topTrackPlayCount}x", topCard.left + 52f, topCard.top + 325f, giantP)

        val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2FFFFFF.toInt(); typeface = serifBold; textSize = 46f }
        canvas.drawText(if (isIndonesian) "kali diputar tanpa henti" else "played on repeat", topCard.left + 56f, topCard.top + 395f, subP)

        val artistLabelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); typeface = mono; textSize = 24f }
        val artistValP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = bold; textSize = 44f }
        canvas.drawText(if (isIndonesian) "ARTIS TERATAS" else "TOP ARTIST", topCard.left + 56f, topCard.top + 495f, artistLabelP)
        canvas.drawText(TextUtils.ellipsize(metrics.topArtistName, artistValP, 760f, TextUtils.TruncateAt.END).toString(), topCard.left + 56f, topCard.top + 555f, artistValP)

        // Cream Paper Lower Card
        val botCard = RectF(90f, 855f, w - 90f, 1705f)
        drawCardShadowAndRoundedRect(canvas, botCard, 40f, 0xFFF5EFE2.toInt())

        val artSize = 570f
        val artRect = RectF(botCard.left + 56f, botCard.top + 56f, botCard.left + 56f + artSize, botCard.top + 56f + artSize)
        canvas.drawRoundRect(artRect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151923.toInt() })
        if (coverBmp != null) {
            canvas.save()
            val clip = Path().apply { addRoundRect(artRect, 28f, 28f, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(coverBmp, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }

        // Vertical barcode strip along outer right edge
        val bx = botCard.right - 138f
        val byStart = botCard.top + 64f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF171A21.toInt() }
        var curY = byStart
        var barStep = 0
        while (curY < botCard.top + 610f) {
            val thick = when (barStep % 4) {
                0 -> 10f
                1 -> 4f
                2 -> 14f
                else -> 6f
            }
            canvas.drawRect(bx, curY, bx + 74f, curY + thick, barPaint)
            curY += thick + if (barStep % 2 == 0) 8f else 12f
            barStep++
        }

        val trackTitleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF141820.toInt(); typeface = bold; textSize = 50f }
        val trackArtP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF535B6B.toInt(); typeface = reg; textSize = 36f }
        canvas.drawText(
            TextUtils.ellipsize(metrics.topTrack.title, trackTitleP, 760f, TextUtils.TruncateAt.END).toString(),
            botCard.left + 56f, botCard.top + 715f, trackTitleP
        )
        canvas.drawText(
            TextUtils.ellipsize(metrics.topTrack.artist, trackArtP, 760f, TextUtils.TruncateAt.END).toString(),
            botCard.left + 56f, botCard.top + 772f, trackArtP
        )
    }

    private fun drawStoryPage03(
        canvas: Canvas,
        w: Int,
        h: Int,
        metrics: ComputedRecapMetrics,
        reg: Typeface,
        bold: Typeface,
        mono: Typeface,
        serifBold: Typeface,
        isIndonesian: Boolean
    ) {
        // Upper Royal Blue card
        val topCard = RectF(90f, 195f, w - 90f, 755f)
        drawCardShadowAndRoundedRect(canvas, topCard, 40f, 0xFF1B4DFF.toInt())

        val monoWhite = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt(); typeface = mono; textSize = 28f; letterSpacing = 0.14f }
        canvas.drawText("03 YOUR RHYTHM & STREAK", topCard.left + 56f, topCard.top + 86f, monoWhite)

        val insight = if (isIndonesian) metrics.favoriteWindowId else metrics.favoriteWindowEn
        val insightP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = serifBold; textSize = 56f }
        val layout = StaticLayout.Builder.obtain(insight, 0, insight.length, insightP, (topCard.width() - 112f).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(topCard.left + 56f, topCard.top + 165f)
        layout.draw(canvas)
        canvas.restore()

        // Lower Cream Paper Streak & Weekly Bars
        val botCard = RectF(90f, 785f, w - 90f, 1705f)
        drawCardShadowAndRoundedRect(canvas, botCard, 40f, 0xFFF5EFE2.toInt())

        // Corner weekday ink stamp
        canvas.save()
        canvas.rotate(12f, botCard.right - 140f, botCard.top + 115f)
        val stRect = RectF(botCard.right - 235f, botCard.top + 62f, botCard.right - 45f, botCard.top + 168f)
        canvas.drawRoundRect(stRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE84D42.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        })
        val stP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE84D42.toInt(); typeface = mono; textSize = 44f; textAlign = Paint.Align.CENTER }
        canvas.drawText(metrics.mostActiveDayShort, stRect.centerX(), stRect.centerY() + 15f, stP)
        canvas.restore()

        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5D6575.toInt(); typeface = mono; textSize = 26f; letterSpacing = 0.12f }
        val bigStreakP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151923.toInt(); typeface = bold; textSize = 148f }
        canvas.drawText("LONGEST STREAK", botCard.left + 56f, botCard.top + 96f, lblP)
        canvas.drawText("${metrics.longestStreak}d", botCard.left + 52f, botCard.top + 245f, bigStreakP)

        // Glowing Yellow Streak Blocks
        val blockStart = botCard.left + 56f
        val blockY = botCard.top + 295f
        val blockSize = 68f
        val gap = 22f
        val daysToDraw = minOf(metrics.longestStreak.coerceAtLeast(3), 8)
        for (i in 0 until 8) {
            val bx = blockStart + i * (blockSize + gap)
            val lit = i < daysToDraw
            if (lit) {
                canvas.drawRoundRect(
                    RectF(bx - 4f, blockY - 4f, bx + blockSize + 4f, blockY + blockSize + 4f),
                    18f, 18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFD426.toInt() }
                )
            }
            canvas.drawRoundRect(
                RectF(bx, blockY, bx + blockSize, blockY + blockSize),
                14f, 14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (lit) 0xFFFFD426.toInt() else 0x26151923.toInt() }
            )
        }

        // 7-day Weekly Bar Chart
        val chartBottom = botCard.bottom - 110f
        val maxBarH = 310f
        val barW = 74f
        val barGap = 32f
        val chartLeft = botCard.left + 72f
        val dayLabels = if (isIndonesian) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dayLabelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF474E5E.toInt(); typeface = mono; textSize = 24f; textAlign = Paint.Align.CENTER }

        metrics.weeklyBarRatios.forEachIndexed { idx, ratio ->
            val bx = chartLeft + idx * (barW + barGap)
            val bh = maxBarH * ratio
            val isPeak = idx == metrics.mostActiveDayIndex
            canvas.drawRoundRect(
                RectF(bx, chartBottom - bh, bx + barW, chartBottom),
                18f, 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isPeak) 0xFF1B4DFF.toInt() else 0xFFD9D1C1.toInt()
                }
            )
            canvas.drawText(dayLabels[idx], bx + barW / 2f, chartBottom + 46f, dayLabelP)
        }
    }

    private fun drawStoryPage04(
        canvas: Canvas,
        w: Int,
        h: Int,
        profile: UserProfile,
        metrics: ComputedRecapMetrics,
        reg: Typeface,
        bold: Typeface,
        mono: Typeface,
        serifBold: Typeface,
        isIndonesian: Boolean
    ) {
        val card = RectF(90f, 195f, w - 90f, 1705f)
        drawCardShadowAndRoundedRect(canvas, card, 40f, 0xFFF5EFE2.toInt())

        val codeP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B4DFF.toInt(); typeface = mono; textSize = 28f; letterSpacing = 0.14f }
        canvas.drawText("04 MUSIC SUMMARY & SHARE", card.left + 56f, card.top + 86f, codeP)

        val headP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151923.toInt(); typeface = serifBold; textSize = 62f }
        canvas.drawText(if (isIndonesian) "PASPOR MUSIKMU" else "PASSPORT SUMMARY", card.left + 56f, card.top + 168f, headP)

        // Colorful Pill Badges
        data class StatPill(val value: String, val label: String, val bg: Int, val fg: Int)
        val pills = listOf(
            StatPill("${metrics.totalMinutes} min", if (isIndonesian) "Total Menit Dengar" else "Total Listening Minutes", 0xFF1B4DFF.toInt(), Color.WHITE),
            StatPill("${metrics.totalLikedCount}", if (isIndonesian) "Lagu Disukai" else "Total Liked Songs", 0xFFE84D42.toInt(), Color.WHITE),
            StatPill("${metrics.artistCount}", if (isIndonesian) "Artis Ditemukan" else "Artists Discovered", 0xFFFFD426.toInt(), 0xFF141820.toInt())
        )
        pills.forEachIndexed { idx, pill ->
            val topY = card.top + 235f + idx * 185f
            val r = RectF(card.left + 56f, topY, card.right - 56f, topY + 150f)
            canvas.drawRoundRect(r, 75f, 75f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pill.bg })
            val pv = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = pill.fg; typeface = bold; textSize = 62f }
            val pl = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = pill.fg; typeface = reg; textSize = 30f; alpha = 225 }
            canvas.drawText(pill.value, r.left + 56f, r.centerY() + 20f, pv)
            val labelWidth = pl.measureText(pill.label)
            canvas.drawText(pill.label, r.right - 56f - labelWidth, r.centerY() + 10f, pl)
        }

        // Divider
        canvas.drawLine(card.left + 56f, card.top + 840f, card.right - 56f, card.top + 840f, Paint().apply { color = 0x26161A23; strokeWidth = 2f })

        // KEEP LISTENING + Circular Stamp + Gold Wax Seal
        val keepP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151923.toInt(); typeface = serifBold; textSize = 96f; textAlign = Paint.Align.CENTER }
        canvas.drawText("KEEP", w / 2f, card.top + 995f, keepP)
        canvas.drawText("LISTENING", w / 2f, card.top + 1095f, keepP)

        // Circular Blue Ink Stamp "NOCTY PASSPORT"
        val stampCx = w / 2f - 140f
        val stampCy = card.top + 1295f
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1B4DFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(stampCx, stampCy, 118f, stampPaint)
        canvas.drawCircle(stampCx, stampCy, 102f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1B4DFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        })
        val stTxtP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC1B4DFF.toInt(); typeface = mono; textSize = 26f; textAlign = Paint.Align.CENTER }
        canvas.drawText("NOCTY", stampCx, stampCy - 8f, stTxtP)
        canvas.drawText("PASSPORT", stampCx, stampCy + 28f, stTxtP)

        // Circular Gold Foil Wax Seal
        val sealCx = w / 2f + 150f
        val sealCy = card.top + 1295f
        val sealPath = Path()
        val points = 16
        for (i in 0 until points * 2) {
            val angle = Math.PI * i / points
            val rad = if (i % 2 == 0) 108f else 94f
            val px = sealCx + (rad * cos(angle)).toFloat()
            val py = sealCy + (rad * sin(angle)).toFloat()
            if (i == 0) sealPath.moveTo(px, py) else sealPath.lineTo(px, py)
        }
        sealPath.close()
        val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sealCx - 24f, sealCy - 24f, 120f,
                intArrayOf(0xFFF6DF96.toInt(), 0xFFD9AC4B.toInt(), 0xFFA87B22.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sealPath, sealPaint)
        canvas.drawCircle(sealCx, sealCy, 72f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x80FFF4CE.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        val sealTxtP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5D4008.toInt(); typeface = mono; textSize = 22f; textAlign = Paint.Align.CENTER }
        canvas.drawText("VERIFIED", sealCx, sealCy - 4f, sealTxtP)
        canvas.drawText("HI-FI", sealCx, sealCy + 24f, sealTxtP)
    }

    private fun drawDotMatrixNoctyCanvas(canvas: Canvas, centerX: Float, centerY: Float, dotRadius: Float, color: Int) {
        val patterns = listOf(
            // N
            listOf("10001", "11001", "10101", "10011", "10001"),
            // O
            listOf("01110", "10001", "10001", "10001", "01110"),
            // C
            listOf("01111", "10000", "10000", "10000", "01111"),
            // T
            listOf("11111", "00100", "00100", "00100", "00100"),
            // Y
            listOf("10001", "01010", "00100", "00100", "00100")
        )
        val dotSpacing = dotRadius * 2.5f
        val letterWidth = 5 * dotSpacing
        val letterGap = dotSpacing * 1.1f
        val totalWidth = patterns.size * letterWidth + (patterns.size - 1) * letterGap
        val startX = centerX - totalWidth / 2f + dotSpacing / 2f
        val startY = centerY - (5 * dotSpacing) / 2f + dotSpacing / 2f

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        patterns.forEachIndexed { li, rows ->
            val lx = startX + li * (letterWidth + letterGap)
            rows.forEachIndexed { r, rowStr ->
                rowStr.forEachIndexed { c, ch ->
                    if (ch == '1') {
                        canvas.drawCircle(lx + c * dotSpacing, startY + r * dotSpacing, dotRadius, p)
                    }
                }
            }
        }
    }
}
