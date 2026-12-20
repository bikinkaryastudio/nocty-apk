package com.example.data.local

import com.example.data.model.CoupleStreakState
import com.example.data.model.NoctyStreakState
import com.example.data.model.PersistedStreakMetadata
import com.example.data.model.SocialUserProfile
import com.example.data.model.StreakMilestoneStatus
import com.example.data.model.StreakTier
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object StreakEngine {

    const val MONTHLY_FREEZE_QUOTA = 3

    data class EvaluationResult(
        val state: NoctyStreakState,
        val updatedMetadata: PersistedStreakMetadata?,
        val coupleState: CoupleStreakState,
        val updatedCoupleState: CoupleStreakState?
    )

    fun evaluate(
        events: List<PlayEventEntity>,
        metadata: PersistedStreakMetadata,
        couple: CoupleStreakState,
        socialUsers: List<SocialUserProfile>,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ): EvaluationResult {
        val zone = now.zone
        val today = now.toLocalDate()
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)
        val currentMonthKey = YearMonth.from(today).toString()

        val activeDates: Set<LocalDate> = events
            .asSequence()
            .map { Instant.ofEpochMilli(it.playedAtMs).atZone(zone).toLocalDate() }
            .toSet()

        // Reset monthly freeze quota on the 1st of every new month
        var recoveriesLeft = if (metadata.recoveryMonthKey != currentMonthKey) {
            MONTHLY_FREEZE_QUOTA
        } else {
            metadata.recoveriesLeft.coerceIn(0, MONTHLY_FREEZE_QUOTA)
        }
        val frozenDates = metadata.frozenDates.toMutableSet()
        var metadataDirty = metadata.recoveryMonthKey != currentMonthKey

        val litToday = today in activeDates
        val yesterdayStr = yesterday.toString()
        val twoDaysAgoStr = twoDaysAgo.toString()

        val hadYesterdayCovered = yesterday in activeDates || yesterdayStr in frozenDates
        val hadTwoDaysAgoCovered = twoDaysAgo in activeDates || twoDaysAgoStr in frozenDates

        // Auto-consume 1 Freeze Token if yesterday was missed right after an active day
        if (!hadYesterdayCovered && hadTwoDaysAgoCovered && recoveriesLeft > 0) {
            frozenDates.add(yesterdayStr)
            recoveriesLeft = (recoveriesLeft - 1).coerceAtLeast(0)
            metadataDirty = true
        }

        // Prune very old frozen dates (> 90 days) to keep DataStore compact
        val pruneCutoff = today.minusDays(90)
        val prunedFrozen = frozenDates.filter { raw ->
            val parsed = runCatching { LocalDate.parse(raw) }.getOrNull()
            parsed != null && !parsed.isBefore(pruneCutoff)
        }.toSet()
        if (prunedFrozen.size != frozenDates.size) {
            metadataDirty = true
        }

        val parsedFrozenDates: Set<LocalDate> = prunedFrozen
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .toSet()
        val coveredDates: Set<LocalDate> = activeDates + parsedFrozenDates

        val startCursor = when {
            today in coveredDates -> today
            yesterday in coveredDates -> yesterday
            else -> null
        }

        var streakCount = 0
        if (startCursor != null) {
            var cursor: LocalDate = startCursor
            while (cursor in coveredDates) {
                streakCount += 1
                cursor = cursor.minusDays(1)
            }
        }

        val longest = maxOf(metadata.longest, streakCount)
        val latestActiveStr = activeDates.maxOrNull()?.toString() ?: metadata.lastActiveDate
        if (longest != metadata.longest || latestActiveStr != metadata.lastActiveDate) {
            metadataDirty = true
        }

        val recoveredToday = !litToday && (yesterday in parsedFrozenDates || today in parsedFrozenDates)
        val endedNoRecovery = streakCount == 0 && (longest > 0 || activeDates.isNotEmpty())

        val nextMidnight = today.plusDays(1).atStartOfDay(zone)
        val hoursLeftToday = Duration.between(now, nextMidnight).toHours().toInt().coerceIn(0, 23)
        val isAtRisk = !litToday && streakCount > 0 && !recoveredToday && hoursLeftToday < 4

        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekDaysActive = List(7) { idx ->
            monday.plusDays(idx.toLong()) in activeDates
        }
        val weekDaysFrozen = List(7) { idx ->
            val d = monday.plusDays(idx.toLong())
            d in parsedFrozenDates && d !in activeDates
        }

        val tier = StreakTier.forStreak(streakCount)
        val nextTier = tier.nextTier()
        val (nextMilestone, daysToNext, progress, status) = when {
            streakCount <= 0 -> Quad(1, 1, 0f, StreakMilestoneStatus.NO_STREAK)
            nextTier == null -> Quad(null, 0, 1f, StreakMilestoneStatus.TOP)
            else -> {
                val span = (nextTier.minDays - tier.minDays).coerceAtLeast(1)
                val pct = ((streakCount - tier.minDays).toFloat() / span).coerceIn(0f, 1f)
                val rem = (nextTier.minDays - streakCount).coerceAtLeast(0)
                Quad(nextTier.minDays, rem, pct, StreakMilestoneStatus.TO_NEXT)
            }
        }

        val soloState = NoctyStreakState(
            count = streakCount,
            longest = longest,
            totalDays = activeDates.size,
            litToday = litToday,
            lastActiveDate = latestActiveStr,
            showStreakOnHome = metadata.showStreakOnHome,
            recoveriesLeft = recoveriesLeft,
            recoveryMonthKey = currentMonthKey,
            recoveredToday = recoveredToday,
            endedNoRecovery = endedNoRecovery,
            isAtRisk = isAtRisk,
            hoursLeftToday = hoursLeftToday,
            weekDaysActive = weekDaysActive,
            weekDaysFrozen = weekDaysFrozen,
            level = tier.tierNumber,
            tier = tier,
            nextMilestone = nextMilestone,
            progress = progress,
            daysToNext = daysToNext,
            status = status
        )

        val updatedMetadata = if (metadataDirty) {
            metadata.copy(
                longest = longest,
                lastActiveDate = latestActiveStr,
                recoveriesLeft = recoveriesLeft,
                recoveryMonthKey = currentMonthKey,
                frozenDates = prunedFrozen
            )
        } else null

        val (evaluatedCouple, coupleChanged) = evaluateCouple(
            couple = couple,
            myLitToday = litToday,
            socialUsers = socialUsers,
            today = today,
            yesterday = yesterday
        )

        return EvaluationResult(
            state = soloState,
            updatedMetadata = updatedMetadata,
            coupleState = evaluatedCouple,
            updatedCoupleState = if (coupleChanged) evaluatedCouple else null
        )
    }

    private fun evaluateCouple(
        couple: CoupleStreakState,
        myLitToday: Boolean,
        socialUsers: List<SocialUserProfile>,
        today: LocalDate,
        yesterday: LocalDate
    ): Pair<CoupleStreakState, Boolean> {
        if (!couple.isPaired) {
            return if (couple.myLitToday != myLitToday) {
                couple.copy(myLitToday = myLitToday) to true
            } else {
                couple to false
            }
        }

        val todayStr = today.toString()
        val yesterdayStr = yesterday.toString()
        val matchedPartner = socialUsers.firstOrNull {
            (!couple.partnerUserId.isNullOrBlank() && it.id == couple.partnerUserId) ||
                (couple.partnerUsername.isNotBlank() && it.username.equals(couple.partnerUsername, ignoreCase = true))
        }

        // Preserve partnerLitToday if already recorded today, or derive from live social activity
        val partnerLitFromSocial = matchedPartner?.let { partner ->
            val updatedToday = partner.noteUpdatedAtMs > 0L &&
                Instant.ofEpochMilli(partner.noteUpdatedAtMs).atZone(ZoneId.systemDefault()).toLocalDate() == today
            partner.currentTrack != null || updatedToday
        } ?: false

        val partnerLitToday = when {
            couple.lastActiveDate == todayStr -> true
            couple.pairedAtDate == todayStr && couple.partnerLitToday -> true
            else -> partnerLitFromSocial || (couple.lastActiveDate != todayStr && couple.partnerLitToday && couple.pairedAtDate == todayStr)
        }

        // Reset missed couple streak if lastActiveDate is older than yesterday and not newly paired today
        val broken = !couple.lastActiveDate.isNullOrBlank() &&
            couple.lastActiveDate != todayStr &&
            couple.lastActiveDate != yesterdayStr &&
            couple.pairedAtDate != todayStr

        var nextCount = if (broken) 0 else couple.count
        var nextLastActive = couple.lastActiveDate
        if (myLitToday && partnerLitToday && nextLastActive != todayStr) {
            nextCount = if (nextLastActive == yesterdayStr) nextCount + 1 else maxOf(1, nextCount + 1)
            nextLastActive = todayStr
        }
        val nextLongest = maxOf(couple.longest, nextCount)
        val nextName = matchedPartner?.displayName ?: couple.partnerName
        val nextAvatar = matchedPartner?.avatarUrl ?: couple.partnerAvatarUrl
        val nextCritter = matchedPartner?.critterId ?: couple.partnerCritterId

        val updated = couple.copy(
            partnerName = nextName,
            partnerAvatarUrl = nextAvatar,
            partnerCritterId = nextCritter,
            count = nextCount,
            longest = nextLongest,
            myLitToday = myLitToday,
            partnerLitToday = partnerLitToday,
            lastActiveDate = nextLastActive
        )
        return updated to (updated != couple)
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
