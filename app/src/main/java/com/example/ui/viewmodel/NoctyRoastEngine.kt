package com.example.ui.viewmodel

import com.example.data.model.DynamicIslandRoastReaction
import com.example.data.model.RadioDjRoastCard
import com.example.data.model.RoastTriggerType
import com.example.data.model.Track
import java.util.UUID

/**
 * Pure heuristic & copywriting engine for NOCTY Spontaneous Taste Roast:
 * - Nocty Radio DJ ("Siaran Malam • Nocty AI")
 * - Dynamic Island Live Reaction (4s horizontal elastic stretch)
 * - Nocty Snitch DM / Twin Lounge callouts
 */
object NoctyRoastEngine {

    private val sadKeywords = listOf(
        "satu bulan", "sialnya", "multo", "untungnya", "hampa", "sepi", "luka",
        "tangis", "pamit", "rindu", "selamat tinggal", "heartbreak", "cry", "sad",
        "alone", "midnight", "ghost", "blue", "sorry", "goodbye", "tear", "glimpse",
        "until i found", "everything u are", "membasuh", "secukupnya", "evaluasi"
    )

    fun isSadOrMellowTrack(track: Track): Boolean {
        val hay = "${track.title} ${track.album} ${track.moodTag}".lowercase()
        return sadKeywords.any { hay.contains(it) } || track.durationMs >= 225_000L
    }

    fun isLateNightHour(hour24: Int): Boolean = hour24 >= 22 || hour24 < 5

    fun buildRadioDjCard(
        track: Track,
        triggerType: RoastTriggerType,
        repeatCount: Int,
        username: String
    ): RadioDjRoastCard {
        val cleanUser = username.trim().removePrefix("@").ifBlank { "nocty_user" }
        return when (triggerType) {
            RoastTriggerType.ARTIST_MONOPOLY -> RadioDjRoastCard(
                id = "dj_${UUID.randomUUID().toString().take(8)}",
                triggerType = triggerType,
                headlineId = "Siaran Malam • Dominasi ${track.artist}",
                headlineEn = "Late Night Broadcast • ${track.artist} Monopoly",
                commentaryId = "Halo @$cleanUser, malam ini studio kayaknya disewa penuh sama ${track.artist}. Ada lagu lain di antrean atau lagi fase obsesi?",
                commentaryEn = "Hey @$cleanUser, looks like ${track.artist} owns your entire session tonight. Obsession phase or stuck on loop?",
                spicyCommentaryId = "Plot twist buat @$cleanUser: ${track.artist} bukan satu-satunya musisi di bumi, tapi oke, silakan teruskan mode ter-hipnotisnya.",
                spicyCommentaryEn = "Hot take for @$cleanUser: ${track.artist} isn't paying you rent for living in your queue all night, just saying.",
                emoji = "📻",
                track = track,
                repeatCount = repeatCount.coerceAtLeast(3)
            )
            RoastTriggerType.MIDNIGHT_SAD_REPEAT -> RadioDjRoastCard(
                id = "dj_${UUID.randomUUID().toString().take(8)}",
                triggerType = triggerType,
                headlineId = "Siaran Malam • Zona Galau Tengah Malam",
                headlineEn = "Midnight Broadcast • Sad Hours Active",
                commentaryId = "\"${track.title}\" diputar lagi malam-malam. Kalau butuh tisu atau ganti tempo biar nggak terlalu larut, bilang aja ke DJ.",
                commentaryEn = "Spinning \"${track.title}\" on repeat after hours. Need tissues or a BPM rescue?",
                spicyCommentaryId = "Jam segini muter \"${track.title}\" ${repeatCount}x berturut-turut? Itu bukan dengerin musik, itu lagi bikin film sedih di kepala sendiri.",
                spicyCommentaryEn = "Repeating \"${track.title}\" ${repeatCount}x past bedtime? You aren't listening anymore, you're directing a whole tragic movie.",
                emoji = "😭",
                track = track,
                repeatCount = repeatCount.coerceAtLeast(3)
            )
            else -> RadioDjRoastCard(
                id = "dj_${UUID.randomUUID().toString().take(8)}",
                triggerType = RoastTriggerType.REPEAT_TRACK,
                headlineId = "Siaran Malam • Tombol Repeat Jebol",
                headlineEn = "Late Night Broadcast • Repeat Button Locked",
                commentaryId = "\"${track.title}\" udah keputar ${repeatCount}x nonstop. Enak sih emang, tapi yakin belum hapal tiap ketukan bass-nya?",
                commentaryEn = "\"${track.title}\" hit $repeatCount consecutive plays. Certified banger, or did you forget how to hit Next?",
                spicyCommentaryId = "${repeatCount}x muter \"${track.title}\" terus-terusan — server audio aja sampai hapal kord-nya. Minimal kasih napas satu lagu lain!",
                spicyCommentaryEn = "$repeatCount straight plays of \"${track.title}\" — even our stream buffer knows the bridge by heart now. Give the track a breather!",
                emoji = "🔥",
                track = track,
                repeatCount = repeatCount.coerceAtLeast(3)
            )
        }
    }

    fun buildDynamicIslandReaction(
        triggerType: RoastTriggerType,
        track: Track?,
        repeatCount: Int = 3
    ): DynamicIslandRoastReaction {
        val songLabel = track?.title ?: "Lagu ini"
        return when (triggerType) {
            RoastTriggerType.RAPID_SKIP -> DynamicIslandRoastReaction(
                id = "di_${UUID.randomUUID().toString().take(8)}",
                triggerType = triggerType,
                emoji = "🙄",
                shortLineId = "Skip cepat banget, lagi nyari apa?",
                shortLineEn = "Skipping non-stop… what are you hunting?",
                fullRoastId = "Kamu baru saja melewati 4 lagu dalam 15 detik. Tombol Next-nya aman kan, atau seleramu lagi super pemilih?",
                fullRoastEn = "You just skipped 4 tracks in 15 seconds. Is your Next button okay, or is today just ultra-picky?",
                badgeId = "SKIP KILAT • 4x/15s",
                badgeEn = "RAPID SKIP • 4x/15s",
                track = track
            )
            RoastTriggerType.MIDNIGHT_SAD_REPEAT -> DynamicIslandRoastReaction(
                id = "di_${UUID.randomUUID().toString().take(8)}",
                triggerType = triggerType,
                emoji = "😭",
                shortLineId = "Jam rawan, masih aman kan?",
                shortLineEn = "Late night sad hours… you good?",
                fullRoastId = "Muter \"$songLabel\" di atas jam 22:00 itu tanda bahaya kangen. Minum air putih dulu sebelum tombol Repeat kepencet lagi.",
                fullRoastEn = "Looping \"$songLabel\" past 10 PM is peak yearning behavior. Hydrate before hitting replay again.",
                badgeId = "GALAU TENGAH MALAM",
                badgeEn = "LATE NIGHT FEELS",
                track = track
            )
            RoastTriggerType.MAX_VOLUME -> DynamicIslandRoastReaction(
                id = "di_${UUID.randomUUID().toString().take(8)}",
                triggerType = triggerType,
                emoji = "💀",
                shortLineId = "Volume mentok! Kuping aman?",
                shortLineEn = "Max volume alert! Ears still alive?",
                fullRoastId = "Volume media menyentuh 92%+ buat \"$songLabel\". Tetangga sebelah kayaknya ikut konser gratis malam ini.",
                fullRoastEn = "Media volume crossed 92% on \"$songLabel\". Your entire block is getting a free midnight concert.",
                badgeId = "VOLUME MAKSIMAL 92%+",
                badgeEn = "MAX VOLUME 92%+",
                track = track
            )
            else -> DynamicIslandRoastReaction(
                id = "di_${UUID.randomUUID().toString().take(8)}",
                triggerType = RoastTriggerType.REPEAT_TRACK,
                emoji = "🔥",
                shortLineId = "$songLabel ke-${repeatCount}x berturut!",
                shortLineEn = "$songLabel looped ${repeatCount}x straight!",
                fullRoastId = "\"$songLabel\" diputar ${repeatCount} kali beruntun tanpa jeda. Kayaknya lagu ini resmi jadi anthem wajib hari ini.",
                fullRoastEn = "\"$songLabel\" played $repeatCount times in a row. Officially crowned your main character anthem today.",
                badgeId = "REPEAT STREAK ${repeatCount}x",
                badgeEn = "REPEAT STREAK ${repeatCount}x",
                track = track
            )
        }
    }

    fun buildSnitchText(
        triggerType: RoastTriggerType,
        handle: String,
        track: Track,
        repeatCount: Int,
        isIndonesian: Boolean
    ): String {
        val cleanHandle = handle.trim().removePrefix("@").ifBlank { "nocty_listener" }
        return when (triggerType) {
            RoastTriggerType.MIDNIGHT_SAD_REPEAT -> if (isIndonesian) {
                "🚨 Lapor! @$cleanHandle ketahuan muter \"${track.title} — ${track.artist}\" ${repeatCount}x lewat jam 22:00. Tolong dicek keadaannya!"
            } else {
                "🚨 Snitch Alert! @$cleanHandle just looped \"${track.title} — ${track.artist}\" ${repeatCount}x after 10 PM. Someone check on them!"
            }
            RoastTriggerType.RAPID_SKIP -> if (isIndonesian) {
                "👀 Info cepat: @$cleanHandle baru aja nge-skip 4 lagu dalam 15 detik sebelum berhenti di \"${track.title}\". Lagi galau pilih mood?"
            } else {
                "👀 Live Snitch: @$cleanHandle just rapid-skipped 4 tracks in 15s before landing on \"${track.title}\"."
            }
            RoastTriggerType.MAX_VOLUME -> if (isIndonesian) {
                "🔊 Peringatan konser dadakan! @$cleanHandle lagi stel \"${track.title}\" di volume hampir 100%!"
            } else {
                "🔊 Concert alert! @$cleanHandle is blasting \"${track.title}\" near 100% volume right now!"
            }
            else -> if (isIndonesian) {
                "🎙️ @$cleanHandle lagi terobsesi muter \"${track.title} — ${track.artist}\" ke-${repeatCount} kalinya tanpa ganti lagu!"
            } else {
                "🎙️ @$cleanHandle is obsessed with \"${track.title} — ${track.artist}\" — on repeat #$repeatCount!"
            }
        }
    }
}
