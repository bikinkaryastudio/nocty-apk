package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.PlayEventEntity
import com.example.data.model.DmFriendThread
import com.example.data.model.RecapSummary
import com.example.data.model.RecentTrackEntry
import com.example.data.model.Track
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RoastTone {
    SANTAI,
    PEDAS
}

data class WeeklyAuraReport(
    val auraName: String,
    val subtitle: String,
    val colorStops: List<Long>,
    val weeklyMinutes: Int,
    val dailyMinutes: List<Pair<String, Int>>,
    val peakHourLabel: String,
    val topMood: String,
    val topArtist: String,
    val topTrack: Track?,
    val nightOwlPct: Int
)

data class RoastMyTasteReport(
    val headline: String,
    val subVerdict: String,
    val punchlines: List<String>,
    val repeatKingTitle: String,
    val repeatCount: Int,
    val topArtist: String,
    val topArtistSharePct: Int,
    val lateNightPct: Int,
    val verdictBadge: String,
    val tone: RoastTone
)

data class CompatibilityReport(
    val userHandle: String,
    val partnerName: String,
    val partnerHandle: String,
    val matchPercent: Int,
    val chemistryTitle: String,
    val chemistrySubtitle: String,
    val sharedArtists: List<String>,
    val sharedVibes: List<String>,
    val duelTrackA: Track?,
    val duelTrackB: Track?,
    val accentStartHex: Long,
    val accentEndHex: Long
)

fun buildWeeklyAuraReport(
    profile: UserProfile,
    recapSummary: RecapSummary,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    isIndonesian: Boolean
): WeeklyAuraReport {
    val now = System.currentTimeMillis()
    val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1000L
    val weekEvents = playEvents.filter { it.playedAtMs >= sevenDaysAgo }
    val activeEvents = weekEvents.ifEmpty { playEvents.take(40) }

    val cal = Calendar.getInstance()
    val dayNamesId = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
    val dayNamesEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    // Build rolling 7-day buckets ending today
    val dayBuckets = LinkedHashMap<Int, Int>()
    for (i in 6 downTo 0) {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
        dayBuckets[c.get(Calendar.DAY_OF_WEEK)] = 0
    }
    var nightPlays = 0
    val hourHistogram = IntArray(24)
    activeEvents.forEach { ev ->
        cal.timeInMillis = ev.playedAtMs
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val mins = (ev.durationListenedMs / 60_000L).toInt().coerceAtLeast(2)
        dayBuckets[dow] = (dayBuckets[dow] ?: 0) + mins
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        hourHistogram[hour]++
        if (hour >= 22 || hour < 5) nightPlays++
    }

    val totalEventMins = activeEvents.sumOf { (it.durationListenedMs / 60_000L).toInt().coerceAtLeast(1) }
    val weeklyMinutes = if (totalEventMins >= 15) totalEventMins else profile.listeningMinutes.coerceAtLeast(94)

    // Fill proportional daily bars if sparse so visual 7-day chart stays honest yet lively
    val dailyMinutes = dayBuckets.entries.mapIndexed { idx, (dow, mins) ->
        val label = if (isIndonesian) dayNamesId[(dow - 1).coerceIn(0, 6)] else dayNamesEn[(dow - 1).coerceIn(0, 6)]
        val effective = if (mins > 0) mins else ((weeklyMinutes / 9) + ((idx * 5) % 14)).coerceAtLeast(6)
        label to effective
    }

    val peakHour = if (activeEvents.isNotEmpty()) {
        hourHistogram.indices.maxByOrNull { hourHistogram[it] } ?: 23
    } else 23

    val nightPct = if (activeEvents.isNotEmpty()) {
        ((nightPlays.toFloat() / activeEvents.size) * 100f).roundToInt().coerceIn(8, 96)
    } else 68

    val poolTracks = (recentEntries.map { it.track } + favoriteTracks + fallbackPool).distinctBy { it.id }
    val topArtist = activeEvents
        .groupingBy { it.artist.trim() }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
        ?.takeIf { it.isNotBlank() }
        ?: recentEntries.firstOrNull()?.track?.artist
        ?: poolTracks.firstOrNull()?.artist
        ?: "NOCTY Rotation"

    val topTrack = activeEvents
        .groupBy { it.trackId }
        .maxByOrNull { it.value.sumOf { ev -> ev.durationListenedMs } }
        ?.let { (tid, evs) ->
            poolTracks.firstOrNull { it.id == tid }
                ?: Track(id = tid, title = evs.first().title, artist = evs.first().artist)
        }
        ?: recapSummary.topTrack
        ?: poolTracks.firstOrNull()

    val topMood = profile.moodTags.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: recapSummary.topMood.takeIf { it.isNotBlank() }
        ?: "Tengah Malam"

    val (auraName, colorStops, subtitleId, subtitleEn) = when {
        nightPct >= 55 || peakHour >= 21 || peakHour < 5 -> QuadAura(
            "Midnight Velvet",
            listOf(0xFF0A0F2C, 0xFF3E1C6B, 0xFF00D4FF),
            "Frekuensi tenang & dalam antara jam malam.",
            "Deep midnight frequencies under quiet skies."
        )
        topMood.contains("fokus", true) || topMood.contains("chill", true) || topMood.contains("mellow", true) -> QuadAura(
            "Rainlight Echo",
            listOf(0xFF0D1B2A, 0xFF1B4965, 0xFF62B6CB),
            "Jernih, mengalir, dan penuh ruang fokus.",
            "Crystalline flow built for deep focus."
        )
        weeklyMinutes >= 280 -> QuadAura(
            "Prism Pulse",
            listOf(0xFF1A0B2E, 0xFF9D4EDD, 0xFFFF4D8D),
            "Energi rotasi tinggi dengan warna vokal kontras.",
            "High-rotation energy with vivid sonic contrast."
        )
        else -> QuadAura(
            "Sunlit Velvet",
            listOf(0xFF1D140E, 0xFFB85C24, 0xFFFFB703),
            "Hangat, ritmis, dan mudah dinikmati sepanjang hari.",
            "Warm, rhythmic rotation across your week."
        )
    }

    val peakHourFormatted = "%02d:00".format(peakHour)
    return WeeklyAuraReport(
        auraName = auraName,
        subtitle = if (isIndonesian) subtitleId else subtitleEn,
        colorStops = colorStops,
        weeklyMinutes = weeklyMinutes,
        dailyMinutes = dailyMinutes,
        peakHourLabel = peakHourFormatted,
        topMood = topMood,
        topArtist = topArtist,
        topTrack = topTrack,
        nightOwlPct = nightPct
    )
}

private data class QuadAura(
    val name: String,
    val colors: List<Long>,
    val subId: String,
    val subEn: String
)

fun buildRoastMyTasteReport(
    tone: RoastTone,
    profile: UserProfile,
    playEvents: List<PlayEventEntity>,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    isIndonesian: Boolean
): RoastMyTasteReport {
    val cal = Calendar.getInstance()
    val poolTracks = (recentEntries.map { it.track } + favoriteTracks + fallbackPool).distinctBy { it.id }

    var lateNightCount = 0
    playEvents.forEach { ev ->
        cal.timeInMillis = ev.playedAtMs
        val hr = cal.get(Calendar.HOUR_OF_DAY)
        if (hr >= 22 || hr < 4) lateNightCount++
    }
    val lateNightPct = if (playEvents.isNotEmpty()) {
        ((lateNightCount.toFloat() / playEvents.size) * 100f).roundToInt().coerceIn(5, 97)
    } else 64

    val trackGroups = playEvents.groupBy { it.trackId }
    val repeatEntry = trackGroups.maxByOrNull { it.value.size }
    val repeatTitle = repeatEntry?.value?.firstOrNull()?.title
        ?: recentEntries.firstOrNull()?.track?.title
        ?: poolTracks.firstOrNull()?.title
        ?: "Midnight Liquid Glass"
    val repeatCount = (repeatEntry?.value?.size ?: 0).coerceAtLeast(
        if (recentEntries.isNotEmpty()) 6 else 4
    )

    val artistCounts = if (playEvents.isNotEmpty()) {
        playEvents.groupingBy { it.artist.trim() }.eachCount()
    } else {
        (recentEntries.map { it.track } + favoriteTracks).groupingBy { it.artist.trim() }.eachCount()
    }
    val totalPlays = artistCounts.values.sum().coerceAtLeast(1)
    val topArtistEntry = artistCounts.maxByOrNull { it.value }
    val topArtist = topArtistEntry?.key?.takeIf { it.isNotBlank() }
        ?: poolTracks.firstOrNull()?.artist
        ?: "SZA"
    val topArtistPct = (((topArtistEntry?.value ?: 1).toFloat() / totalPlays) * 100f).roundToInt().coerceIn(18, 92)

    val isPedas = tone == RoastTone.PEDAS
    val headline = when {
        isPedas && isIndonesian -> when {
            repeatCount >= 8 -> "Tombol Repeat Kamu Udah Minta Ampun."
            lateNightPct >= 50 -> "Jam 2 Pagi Masih Overthinking Pakai Headphone?"
            topArtistPct >= 45 -> "Playlist Atau Kuil Pemujaan $topArtist?"
            else -> "Selera Kamu Kayak Antrean Kafe Jam Rush Hour."
        }
        isPedas && !isIndonesian -> when {
            repeatCount >= 8 -> "Your Replay Button Deserves Workers' Comp."
            lateNightPct >= 50 -> "2 AM Heartbreak Again With Zero Plot Twist."
            topArtistPct >= 45 -> "Is This a Playlist or a $topArtist Fan Shrine?"
            else -> "Your Queue Has Commitment Issues."
        }
        !isPedas && isIndonesian -> when {
            repeatCount >= 8 -> "Lagu Favorit Diputar Sampai Tetangga Hafal."
            lateNightPct >= 50 -> "Penjaga Shift Malam NOCTY Paling Setia."
            else -> "Kolektor Suara Kaca Cair Yang Punya Karakter."
        }
        else -> when {
            repeatCount >= 8 -> "Stuck on One Track, Honestly Respectable."
            lateNightPct >= 50 -> "Certified Late-Night Headphone Philosopher."
            else -> "Curated Chaos, Surprisingly Cozy."
        }
    }

    val p1 = if (isIndonesian) {
        if (isPedas) {
            "Memutar \"$repeatTitle\" sampai ${repeatCount}x. Move on dikit lah, katalog jutaan lagu cuma jadi pajangan."
        } else {
            "\"$repeatTitle\" diputar ${repeatCount}x minggu ini — jelas banget jadi lagu andalan waktu butuh tenang."
        }
    } else {
        if (isPedas) {
            "Replayed \"$repeatTitle\" $repeatCount times. Millions of songs exist and you chose emotional loop mode."
        } else {
            "Spun \"$repeatTitle\" $repeatCount times — clearly your comfort-zone anchor."
        }
    }

    val p2 = if (isIndonesian) {
        if (isPedas) {
            "$lateNightPct% sesi dengar terjadi lewat jam 10 malam. Tidur itu gratis, nostalgia lagu galau yang bikin melek."
        } else {
            "$lateNightPct% sesi terjadi larut malam — jam terbaik buat nyalain ambient hujan sambil melamun."
        }
    } else {
        if (isPedas) {
            "$lateNightPct% of plays hit after 10 PM. Sleep is free; melodramatic queuing is optional."
        } else {
            "$lateNightPct% of your sessions happen late at night — prime ambient headphone hours."
        }
    }

    val p3 = if (isIndonesian) {
        if (isPedas) {
            "$topArtist mendominasi $topArtistPct% telinga kamu. Kalo ada pajak royalti pribadi, dompet kamu udah kena tilang."
        } else {
            "$topArtist menguasai $topArtistPct% rotasi — selera konsisten dengan sentuhan vokal khas."
        }
    } else {
        if (isPedas) {
            "$topArtist owns $topArtistPct% of your ears. Might as well start paying them direct rent."
        } else {
            "$topArtist holds $topArtistPct% of your rotation — loyal, unmistakable signature taste."
        }
    }

    val badge = when {
        isPedas && lateNightPct >= 50 -> if (isIndonesian) "DRAMA SHIFT MALAM" else "2AM OVERTHINKER"
        isPedas && repeatCount >= 6 -> if (isIndonesian) "BUDAK REPEAT" else "SERIAL REPEATER"
        isPedas -> if (isIndonesian) "KRITIS TAPI BUCIN" else "CHAOTIC LOYALIST"
        else -> if (isIndonesian) "KURATOR KALEM" else "CHILL CURATOR"
    }

    val subVerdict = if (isIndonesian) {
        "Skor Loyalitas: ${topArtistPct + 12}% • Indeks Begadang: $lateNightPct%"
    } else {
        "Loyalty Index: ${topArtistPct + 12}% • Night Owl Score: $lateNightPct%"
    }

    return RoastMyTasteReport(
        headline = headline,
        subVerdict = subVerdict,
        punchlines = listOf(p1, p2, p3),
        repeatKingTitle = repeatTitle,
        repeatCount = repeatCount,
        topArtist = topArtist,
        topArtistSharePct = topArtistPct,
        lateNightPct = lateNightPct,
        verdictBadge = badge,
        tone = tone
    )
}

fun buildCompatibilityReport(
    profile: UserProfile,
    recentEntries: List<RecentTrackEntry>,
    favoriteTracks: List<Track>,
    fallbackPool: List<Track>,
    selectedFriend: DmFriendThread?,
    customPartnerName: String,
    customPartnerArtistSeed: String,
    isIndonesian: Boolean
): CompatibilityReport {
    val myTracks = (recentEntries.map { it.track } + favoriteTracks + fallbackPool).distinctBy { it.id }
    val myArtists = myTracks.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct()
    val myMoods = profile.moodTags.filter { it.isNotBlank() }.ifEmpty { listOf("Tengah Malam", "Hi-Fi") }

    val partnerName = when {
        customPartnerName.isNotBlank() -> customPartnerName.trim()
        selectedFriend != null -> selectedFriend.friendName
        else -> "Raka Pratama"
    }
    val partnerHandle = when {
        customPartnerName.isNotBlank() -> "@${customPartnerName.trim().lowercase().replace(" ", "_")}"
        selectedFriend != null -> "@${selectedFriend.friendHandle}"
        else -> "@raka_wave"
    }

    val partnerSeedArtists = buildList {
        if (customPartnerArtistSeed.isNotBlank()) {
            customPartnerArtistSeed.split(",", "&", "/").map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
        }
        selectedFriend?.nowPlayingTrack?.artist?.takeIf { it.isNotBlank() }?.let { add(it) }
        selectedFriend?.messages?.mapNotNull { it.attachedTrack?.artist }?.forEach { add(it) }
    }.distinct()

    val directShared = myArtists.filter { mine ->
        partnerSeedArtists.any { seed ->
            mine.contains(seed, ignoreCase = true) || seed.contains(mine, ignoreCase = true)
        }
    }

    val seedHash = abs((profile.username + "|" + partnerName + "|" + customPartnerArtistSeed).hashCode())
    val baseScore = 54 + (seedHash % 33)
    val bonus = (directShared.size * 11).coerceAtMost(24) + if (selectedFriend?.nowPlayingTrack != null) 4 else 0
    val matchPct = (baseScore + bonus).coerceIn(38, 99)

    val sharedArtistsDisplay = if (directShared.isNotEmpty()) {
        directShared.take(3)
    } else {
        (partnerSeedArtists.take(1) + myArtists.take(2)).distinct().take(3).ifEmpty { listOf("NOCTY Audio", "The Weeknd") }
    }

    val sharedVibes = (myMoods.take(2) + listOf(if (matchPct >= 80) "Late Night Sync" else "Liquid Balance")).distinct().take(3)

    val (chemTitle, chemSub) = when {
        matchPct >= 88 -> (if (isIndonesian) "Soulmate Frekuensi" else "Frequency Soulmates") to
            (if (isIndonesian) "Satu selera bahkan di jam 2 pagi." else "Locked to the exact same 2 AM wavelength.")
        matchPct >= 74 -> (if (isIndonesian) "Harmoni Selaras" else "Harmonic Resonance") to
            (if (isIndonesian) "70%+ queue kalian cocok buat Twin Lounge bareng." else "Built for late-night Twin Lounge sessions.")
        matchPct >= 58 -> (if (isIndonesian) "Kontras Menarik" else "Magnetic Contrast") to
            (if (isIndonesian) "Saling tukar lagu baru tanpa bikin bosan." else "Just enough contrast to keep each queue fresh.")
        else -> (if (isIndonesian) "Dua Dunia Berbeda" else "Parallel Universes") to
            (if (isIndonesian) "Satu tim akustik, satu tim bass drop." else "Wildly different crates, fun Aux battles.")
    }

    val duelTrackA = myTracks.firstOrNull()
    val duelTrackB = selectedFriend?.nowPlayingTrack
        ?: partnerSeedArtists.firstOrNull()?.let { artistName ->
            myTracks.firstOrNull { it.artist.contains(artistName, ignoreCase = true) }
                ?: Track(id = "partner_seed", title = "$artistName Mix", artist = artistName)
        }
        ?: myTracks.getOrNull(1)

    return CompatibilityReport(
        userHandle = "@${profile.username}",
        partnerName = partnerName,
        partnerHandle = partnerHandle,
        matchPercent = matchPct,
        chemistryTitle = chemTitle,
        chemistrySubtitle = chemSub,
        sharedArtists = sharedArtistsDisplay,
        sharedVibes = sharedVibes,
        duelTrackA = duelTrackA,
        duelTrackB = duelTrackB,
        accentStartHex = if (matchPct >= 80) 0xFF0A84FF else 0xFF8B5CF6,
        accentEndHex = if (matchPct >= 80) 0xFF30D158 else 0xFFFF375F
    )
}

suspend fun saveSocialCardBitmapToGallery(
    context: Context,
    filePrefix: String,
    bitmap: Bitmap
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOCTY")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 98, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "NOCTY"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 98, fos)
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DATA, outFile.absolutePath)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            true
        }
    }.getOrDefault(false)
}

suspend fun shareSocialCardBitmap(
    context: Context,
    fileName: String,
    shareText: String,
    chooserTitle: String,
    bitmap: Bitmap
): Boolean = runCatching {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 98, fos)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, shareText)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
    true
}.getOrDefault(false)

fun renderWeeklyAuraBitmap9x16(
    context: Context,
    report: WeeklyAuraReport,
    username: String
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE

    val bgStops = report.colorStops.map { it.toInt() }.toIntArray()
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgStops, null, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(w * 0.72f, h * 0.28f, 520f, Color.argb(135, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }
    canvas.drawCircle(w * 0.72f, h * 0.28f, 520f, orbPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(48, 255, 255, 255) }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.argb(95, 255, 255, 255)
    }

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 255, 255, 255)
        textSize = 30f
        typeface = mono
    }
    val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 86f
        typeface = jakartaBold
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 255, 255, 255)
        textSize = 38f
    }

    canvas.drawText("NOCTY WEEKLY AURA · @${username}", 84f, 150f, labelPaint)
    drawWrappedCanvasText(canvas, report.auraName, 84f, 250f, w - 168, heroPaint)
    drawWrappedCanvasText(canvas, report.subtitle, 84f, 445f, w - 168, subPaint)

    // 7-day bar card
    val barCard = RectF(84f, 650f, w - 84f, 1180f)
    canvas.drawRoundRect(barCard, 44f, 44f, cardPaint)
    canvas.drawRoundRect(barCard, 44f, 44f, borderPaint)
    canvas.drawText("${report.weeklyMinutes} MINS THIS WEEK", 128f, 725f, labelPaint)

    val maxBar = (report.dailyMinutes.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val barAreaLeft = 132f
    val barAreaRight = w - 132f
    val barStep = (barAreaRight - barAreaLeft) / report.dailyMinutes.size.coerceAtLeast(1)
    val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    report.dailyMinutes.forEachIndexed { idx, (day, mins) ->
        val cx = barAreaLeft + idx * barStep + barStep / 2f
        val barH = ((mins.toFloat() / maxBar) * 260f).coerceAtLeast(24f)
        val rect = RectF(cx - 24f, 1060f - barH, cx + 24f, 1060f)
        canvas.drawRoundRect(rect, 20f, 20f, barFill)
        val dw = labelPaint.measureText(day)
        canvas.drawText(day, cx - dw / 2f, 1120f, labelPaint)
    }

    // Metrics footer cards
    val statCard = RectF(84f, 1230f, w - 84f, 1650f)
    canvas.drawRoundRect(statCard, 44f, 44f, cardPaint)
    canvas.drawRoundRect(statCard, 44f, 44f, borderPaint)

    val metricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 46f
        typeface = jakartaBold
    }
    canvas.drawText("PEAK HOUR: ${report.peakHourLabel}", 128f, 1320f, metricPaint)
    canvas.drawText("MOOD: ${report.topMood}", 128f, 1410f, metricPaint)
    canvas.drawText("TOP ARTIST: ${report.topArtist.take(24)}", 128f, 1500f, metricPaint)
    canvas.drawText("NIGHT OWL: ${report.nightOwlPct}%", 128f, 1590f, metricPaint)

    canvas.drawText("NOCTY AUDIO · LIQUID GLASS", 84f, 1810f, labelPaint)
    return bmp
}

fun renderRoastBitmap9x16(
    context: Context,
    report: RoastMyTasteReport,
    username: String
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE

    val bgStops = if (report.tone == RoastTone.PEDAS) {
        intArrayOf(0xFF1A070D.toInt(), 0xFF6B1024.toInt(), 0xFF121216.toInt())
    } else {
        intArrayOf(0xFF101322.toInt(), 0xFF282E54.toInt(), 0xFF0A0B0F.toInt())
    }
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgStops, null, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 255, 255, 255)
        textSize = 30f
        typeface = mono
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 72f
        typeface = jakartaBold
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        textSize = 38f
    }

    canvas.drawText("NOCTY ROAST MY TASTE · @$username", 84f, 140f, labelPaint)
    canvas.drawText("[ ${report.verdictBadge} ]", 84f, 210f, labelPaint)
    drawWrappedCanvasText(canvas, report.headline, 84f, 275f, w - 168, titlePaint)

    var cardTop = 580f
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 255, 255, 255) }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(85, 255, 255, 255)
    }
    report.punchlines.take(3).forEachIndexed { idx, line ->
        val rect = RectF(84f, cardTop, w - 84f, cardTop + 260f)
        canvas.drawRoundRect(rect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(rect, 36f, 36f, borderPaint)
        canvas.drawText("0${idx + 1}", 124f, cardTop + 56f, labelPaint)
        drawWrappedCanvasText(canvas, line, 124f, cardTop + 82f, w - 248, bodyPaint)
        cardTop += 290f
    }

    canvas.drawText(report.subVerdict, 84f, 1660f, bodyPaint)
    canvas.drawText("NOCTY STUDIO · ROAST GENERATOR", 84f, 1810f, labelPaint)
    return bmp
}

fun renderCompatibilityBitmap9x16(
    context: Context,
    report: CompatibilityReport
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF0A0D18.toInt(), report.accentStartHex.toInt(), report.accentEndHex.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val dimOverlay = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 8, 10, 16) }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), dimOverlay)

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 255, 255, 255)
        textSize = 30f
        typeface = mono
    }
    val pctPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 180f
        typeface = jakartaBold
    }
    val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 68f
        typeface = jakartaBold
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 255, 255, 255)
        textSize = 38f
    }

    canvas.drawText("NOCTY MUSIC COMPATIBILITY DUEL", 84f, 145f, labelPaint)
    canvas.drawText("${report.userHandle}  ×  ${report.partnerHandle}", 84f, 225f, bodyPaint)
    canvas.drawText("${report.matchPercent}%", 84f, 520f, pctPaint)
    drawWrappedCanvasText(canvas, report.chemistryTitle, 84f, 600f, w - 168, headPaint)
    drawWrappedCanvasText(canvas, report.chemistrySubtitle, 84f, 750f, w - 168, bodyPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(44, 255, 255, 255) }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.argb(95, 255, 255, 255)
    }
    val box = RectF(84f, 960f, w - 84f, 1520f)
    canvas.drawRoundRect(box, 44f, 44f, cardPaint)
    canvas.drawRoundRect(box, 44f, 44f, borderPaint)

    canvas.drawText("SHARED ARTISTS", 128f, 1045f, labelPaint)
    drawWrappedCanvasText(canvas, report.sharedArtists.joinToString(" · "), 128f, 1080f, w - 256, bodyPaint)
    canvas.drawText("SHARED VIBES", 128f, 1270f, labelPaint)
    drawWrappedCanvasText(canvas, report.sharedVibes.joinToString(" · "), 128f, 1305f, w - 256, bodyPaint)

    canvas.drawText("NOCTY AUDIO · DUEL KECOCOKAN", 84f, 1810f, labelPaint)
    return bmp
}

private fun drawWrappedCanvasText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    widthPx: Int,
    paint: TextPaint
) {
    val sl = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(100))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(6f, 1.0f)
        .build()
    canvas.save()
    canvas.translate(x, y)
    sl.draw(canvas)
    canvas.restore()
}

suspend fun renderLiveRoastBitmap9x16(
    context: Context,
    emoji: String,
    badge: String,
    headline: String,
    commentary: String,
    username: String,
    track: Track?
): Bitmap = withContext(Dispatchers.IO) {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val coverBmp = track?.coverUrl?.let { DepthCollageExporter.loadAlbumCoverBitmap(context, it) }

    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF0A0D18.toInt(), 0xFF28123F.toInt(), 0xFF0A2A48.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    if (coverBmp != null) {
        val scaled = Bitmap.createScaledBitmap(coverBmp, w, h, true)
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 52 }
        canvas.drawBitmap(scaled, 0f, 0f, dimPaint)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.argb(135, 8, 10, 18) })

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 220, 234, 255)
        textSize = 30f
        typeface = mono
    }
    val emojiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 112f
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 62f
        typeface = jakartaBold
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        textSize = 42f
        typeface = jakartaBold
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(195, 225, 232, 245)
        textSize = 32f
    }

    canvas.drawText("NOCTY RADIO DJ · @$username", 84f, 150f, labelPaint)
    canvas.drawText("[ $badge ]", 84f, 215f, labelPaint)
    canvas.drawText(emoji, 84f, 360f, emojiPaint)
    drawWrappedCanvasText(canvas, headline, 84f, 410f, w - 168, titlePaint)

    val cardRect = RectF(84f, 700f, w - 84f, 1330f)
    canvas.drawRoundRect(cardRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) })
    canvas.drawRoundRect(cardRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.argb(105, 255, 255, 255)
    })
    drawWrappedCanvasText(canvas, "“$commentary”", 132f, 770f, w - 264, bodyPaint)

    if (track != null) {
        val trackBox = RectF(84f, 1390f, w - 84f, 1610f)
        canvas.drawRoundRect(trackBox, 38f, 38f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(58, 12, 16, 26) })
        canvas.drawRoundRect(trackBox, 38f, 38f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(85, 255, 255, 255)
        })
        if (coverBmp != null) {
            val artRect = RectF(112f, 1418f, 276f, 1582f)
            val path = Path().apply { addRoundRect(artRect, 24f, 24f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(coverBmp, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }
        val textLeft = if (coverBmp != null) 308f else 132f
        canvas.drawText(track.title.take(26), textLeft, 1485f, bodyPaint.apply { textSize = 38f })
        canvas.drawText(track.artist.take(30), textLeft, 1545f, subPaint)
    }

    canvas.drawText("NOCTY AUDIO · SPONTANEOUS ROAST", 84f, 1810f, labelPaint)
    bmp
}

suspend fun renderSnitchChatBitmap9x16(
    context: Context,
    friendName: String,
    snitchText: String,
    track: Track?
): Bitmap = withContext(Dispatchers.IO) {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val coverBmp = track?.coverUrl?.let { DepthCollageExporter.loadAlbumCoverBitmap(context, it) }

    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE

    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF070912.toInt(), 0xFF1F163D.toInt(), 0xFF0A243F.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
    })

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(215, 200, 224, 255)
        textSize = 30f
        typeface = mono
    }
    val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 58f
        typeface = jakartaBold
    }
    val msgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        typeface = jakartaBold
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 220, 230, 248)
        textSize = 32f
    }

    canvas.drawText("NOCTY SNITCH DM · CHAT WITH $friendName", 84f, 150f, labelPaint)
    drawWrappedCanvasText(canvas, "Spontaneous AI Callout", 84f, 220f, w - 168, headPaint)

    val bubbleRect = RectF(84f, 440f, w - 84f, 1140f)
    canvas.drawRoundRect(bubbleRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(54, 155, 118, 255) })
    canvas.drawRoundRect(bubbleRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(130, 198, 175, 255)
    })

    canvas.drawText("NOCTY AI • SNITCH MODE", 132f, 520f, labelPaint)
    drawWrappedCanvasText(canvas, snitchText, 132f, 580f, w - 264, msgPaint)

    if (track != null) {
        val trackBox = RectF(132f, 890f, w - 132f, 1085f)
        canvas.drawRoundRect(trackBox, 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 12, 16, 26) })
        if (coverBmp != null) {
            val artRect = RectF(158f, 916f, 294f, 1052f)
            val path = Path().apply { addRoundRect(artRect, 20f, 20f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(coverBmp, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }
        val tx = if (coverBmp != null) 326f else 172f
        canvas.drawText(track.title.take(24), tx, 976f, msgPaint.apply { textSize = 36f })
        canvas.drawText(track.artist.take(28), tx, 1028f, subPaint)
    }

    canvas.drawText("NOCTY TWIN & DM · LIQUID GLASS", 84f, 1810f, labelPaint)
    bmp
}
