package com.example.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class StreakTier(
    val tierNumber: Int,
    val minDays: Int,
    val title: String,
    val mainColor: Color,
    val coreColor: Color,
    val glowColor: Color,
    val secondaryGlowColor: Color? = null,
    val accessoryId: String,
    val accessoryLabelId: String,
    val accessoryLabelEn: String
) {
    EMBER(
        tierNumber = 1,
        minDays = 1,
        title = "Ember",
        mainColor = Color(0xFFFF7A18),
        coreColor = Color(0xFFFFD166),
        glowColor = Color(0xFFFF7A18),
        accessoryId = "plain",
        accessoryLabelId = "Wajah Polos Imut",
        accessoryLabelEn = "Cute Plain Face"
    ),
    WARM_SPARK(
        tierNumber = 2,
        minDays = 3,
        title = "Warm Spark",
        mainColor = Color(0xFFFF5E3A),
        coreColor = Color(0xFFFFE082),
        glowColor = Color(0xFFFF5E3A),
        accessoryId = "blush",
        accessoryLabelId = "Rona Pipi",
        accessoryLabelEn = "Blush Cheeks"
    ),
    NEON_MINT(
        tierNumber = 3,
        minDays = 7,
        title = "Neon Mint",
        mainColor = Color(0xFF10B981),
        coreColor = Color(0xFFA7F3D0),
        glowColor = Color(0xFF34D399),
        accessoryId = "hands",
        accessoryLabelId = "Tangan Kecil",
        accessoryLabelEn = "Little Hands"
    ),
    SKY_PULSE(
        tierNumber = 4,
        minDays = 14,
        title = "Sky Pulse",
        mainColor = Color(0xFF0EA5E9),
        coreColor = Color(0xFFBAE6FD),
        glowColor = Color(0xFF38BDF8),
        accessoryId = "headphones",
        accessoryLabelId = "Headphone Mini",
        accessoryLabelEn = "Mini Headphones"
    ),
    ELECTRIC_VIOLET(
        tierNumber = 5,
        minDays = 30,
        title = "Electric Violet",
        mainColor = Color(0xFF8B5CF6),
        coreColor = Color(0xFFDDD6FE),
        glowColor = Color(0xFFA78BFA),
        accessoryId = "orbit",
        accessoryLabelId = "Headphone + Cincin Orbit",
        accessoryLabelEn = "Headphones + Orbit Ring"
    ),
    CRIMSON_ECHO(
        tierNumber = 6,
        minDays = 50,
        title = "Crimson Echo",
        mainColor = Color(0xFFF43F5E),
        coreColor = Color(0xFFFECDD3),
        glowColor = Color(0xFFFB7185),
        accessoryId = "stars",
        accessoryLabelId = "Headphone + 2 Bintang",
        accessoryLabelEn = "Headphones + 2 Stars"
    ),
    CYBER_CYAN(
        tierNumber = 7,
        minDays = 75,
        title = "Cyber Cyan",
        mainColor = Color(0xFF06B6D4),
        coreColor = Color(0xFFCFFAFE),
        glowColor = Color(0xFF22D3EE),
        secondaryGlowColor = Color(0xFF0EA5E9),
        accessoryId = "visor",
        accessoryLabelId = "Kacamata Visor + Dual Aura",
        accessoryLabelEn = "Visor Glasses + Dual Aura"
    ),
    SOLAR_GOLD(
        tierNumber = 8,
        minDays = 100,
        title = "Solar Gold",
        mainColor = Color(0xFFF59E0B),
        coreColor = Color(0xFFFEF3C7),
        glowColor = Color(0xFFFBBF24),
        accessoryId = "crown",
        accessoryLabelId = "Mahkota Emas + Kilau",
        accessoryLabelEn = "Gold Crown + Sparkles"
    ),
    OBSIDIAN_NOVA(
        tierNumber = 9,
        minDays = 180,
        title = "Obsidian Nova",
        mainColor = Color(0xFFEC4899),
        coreColor = Color(0xFFFBCFE8),
        glowColor = Color(0xFFEC4899),
        secondaryGlowColor = Color(0xFF6366F1),
        accessoryId = "nova_crown",
        accessoryLabelId = "Mahkota + Aura Pink-Indigo",
        accessoryLabelEn = "Crown + Pink-Indigo Aura"
    ),
    NOCTY_AURORA(
        tierNumber = 10,
        minDays = 365,
        title = "Nocty Aurora",
        mainColor = Color(0xFF38BDF8),
        coreColor = Color(0xFFFFFFFF),
        glowColor = Color(0xFFA855F7),
        secondaryGlowColor = Color(0xFFFB7185),
        accessoryId = "aurora_crown",
        accessoryLabelId = "Mahkota Aurora + Partikel Orbit",
        accessoryLabelEn = "Aurora Crown + Orbital Sparkles"
    );

    fun nextTier(): StreakTier? = entries.getOrNull(ordinal + 1)

    companion object {
        fun forStreak(days: Int): StreakTier {
            if (days <= 1) return EMBER
            return entries.lastOrNull { days >= it.minDays } ?: EMBER
        }
    }
}

enum class StreakMilestoneStatus {
    TO_NEXT,
    TOP,
    NO_STREAK,
    NONE
}

enum class StreakVisualMood {
    NORMAL,
    AT_RISK,
    FROZEN,
    EXTINGUISHED
}

enum class StreakPreviewOverride(val labelId: String, val labelEn: String) {
    LIVE("Live", "Live"),
    NORMAL("Normal", "Normal"),
    AT_RISK("Hampir Padam", "At Risk"),
    FROZEN("Membeku", "Frozen"),
    EXTINGUISHED("Padam", "Extinguished")
}

enum class StreakSheetTab {
    SOLO,
    COUPLE
}

data class NoctyStreakState(
    val count: Int = 0,
    val longest: Int = 0,
    val totalDays: Int = 0,
    val litToday: Boolean = false,
    val lastActiveDate: String? = null,
    val showStreakOnHome: Boolean = true,
    val recoveriesLeft: Int = 3,
    val recoveryMonthKey: String = "",
    val recoveredToday: Boolean = false,
    val endedNoRecovery: Boolean = false,
    val isAtRisk: Boolean = false,
    val hoursLeftToday: Int = 24,
    val weekDaysActive: List<Boolean> = List(7) { false },
    val weekDaysFrozen: List<Boolean> = List(7) { false },
    val level: Int = 1,
    val tier: StreakTier = StreakTier.EMBER,
    val nextMilestone: Int? = 3,
    val progress: Float = 0f,
    val daysToNext: Int = 0,
    val status: StreakMilestoneStatus = StreakMilestoneStatus.NO_STREAK
) {
    val visualMood: StreakVisualMood
        get() = when {
            endedNoRecovery || count <= 0 -> StreakVisualMood.EXTINGUISHED
            recoveredToday -> StreakVisualMood.FROZEN
            isAtRisk && !litToday -> StreakVisualMood.AT_RISK
            else -> StreakVisualMood.NORMAL
        }

    fun withPreviewOverride(overrideMode: StreakPreviewOverride): NoctyStreakState {
        return when (overrideMode) {
            StreakPreviewOverride.LIVE -> this
            StreakPreviewOverride.NORMAL -> {
                val previewCount = count.coerceAtLeast(14)
                val previewTier = StreakTier.forStreak(previewCount)
                val next = previewTier.nextTier()
                copy(
                    count = previewCount,
                    longest = maxOf(longest, previewCount),
                    totalDays = maxOf(totalDays, previewCount),
                    litToday = true,
                    recoveredToday = false,
                    endedNoRecovery = false,
                    isAtRisk = false,
                    level = previewTier.tierNumber,
                    tier = previewTier,
                    nextMilestone = next?.minDays,
                    progress = if (next == null) 1f else {
                        val span = (next.minDays - previewTier.minDays).coerceAtLeast(1)
                        ((previewCount - previewTier.minDays).toFloat() / span).coerceIn(0f, 1f)
                    },
                    daysToNext = next?.let { (it.minDays - previewCount).coerceAtLeast(0) } ?: 0,
                    status = if (next == null) StreakMilestoneStatus.TOP else StreakMilestoneStatus.TO_NEXT
                )
            }
            StreakPreviewOverride.AT_RISK -> {
                val previewCount = count.coerceAtLeast(7)
                val previewTier = StreakTier.forStreak(previewCount)
                copy(
                    count = previewCount,
                    litToday = false,
                    recoveredToday = false,
                    endedNoRecovery = false,
                    isAtRisk = true,
                    hoursLeftToday = 2,
                    level = previewTier.tierNumber,
                    tier = previewTier
                )
            }
            StreakPreviewOverride.FROZEN -> {
                val previewCount = count.coerceAtLeast(7)
                val previewTier = StreakTier.forStreak(previewCount)
                copy(
                    count = previewCount,
                    litToday = false,
                    recoveredToday = true,
                    endedNoRecovery = false,
                    isAtRisk = false,
                    recoveriesLeft = recoveriesLeft.coerceAtMost(2),
                    level = previewTier.tierNumber,
                    tier = previewTier
                )
            }
            StreakPreviewOverride.EXTINGUISHED -> {
                copy(
                    count = 0,
                    litToday = false,
                    recoveredToday = false,
                    endedNoRecovery = true,
                    isAtRisk = false,
                    level = 1,
                    tier = StreakTier.EMBER,
                    nextMilestone = 1,
                    progress = 0f,
                    daysToNext = 1,
                    status = StreakMilestoneStatus.NO_STREAK
                )
            }
        }
    }
}

@Serializable
data class PersistedStreakMetadata(
    val longest: Int = 0,
    val lastActiveDate: String? = null,
    val recoveriesLeft: Int = 3,
    val recoveryMonthKey: String = "",
    val frozenDates: Set<String> = emptySet(),
    val showStreakOnHome: Boolean = true
)

@Serializable
data class CoupleStreakState(
    val partnerUserId: String? = null,
    val partnerName: String = "",
    val partnerUsername: String = "",
    val partnerAvatarUrl: String? = null,
    val partnerCritterId: String = "kapibara",
    val partnerFriendCode: String = "",
    val inviteCode: String = "",
    val count: Int = 0,
    val longest: Int = 0,
    val myLitToday: Boolean = false,
    val partnerLitToday: Boolean = false,
    val lastActiveDate: String? = null,
    val pairedAtDate: String? = null,
    val lastPokedAtMs: Long = 0L
) {
    val isPaired: Boolean
        get() = !partnerUserId.isNullOrBlank() || partnerUsername.isNotBlank()

    val bothLitToday: Boolean
        get() = isPaired && myLitToday && partnerLitToday

    val waitingForPartner: Boolean
        get() = isPaired && myLitToday && !partnerLitToday

    val waitingForMe: Boolean
        get() = isPaired && !myLitToday && partnerLitToday

    val effectiveTier: StreakTier
        get() = StreakTier.forStreak(count)
}
