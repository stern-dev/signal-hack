package com.example.game

import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class GameMode {
    CLASSIC,
    DAILY,
}

enum class DailyModifier(
    val title: String,
    val ruleSummary: String,
    val maxIntegrity: Int = MAX_INTEGRITY,
    val empCharges: Int = 1,
    val phaseCharges: Int = 1,
    val extraSentinels: Int = 0,
    val firewallCount: Int? = null,
    val wallCount: Int? = null,
    val laserBias: Float = 0.35f,
) {
    GLASS_KERNEL(
        title = "GLASS KERNEL",
        ruleSummary = "2/2 Integrity only — route with zero margin.",
        maxIntegrity = 2,
    ),
    EMP_BLACKOUT(
        title = "EMP BLACKOUT",
        ruleSummary = "EMP Freeze offline — rely on Phase Shift.",
        empCharges = 0,
    ),
    PHASE_LOCK(
        title = "PHASE LOCK",
        ruleSummary = "Phase Shift offline — rely on EMP Freeze.",
        phaseCharges = 0,
    ),
    SENTINEL_SURGE(
        title = "SENTINEL SURGE",
        ruleSummary = "4 Sentinels patrol the network today.",
        extraSentinels = 1,
    ),
    FIREWALL_STORM(
        title = "FIREWALL STORM",
        ruleSummary = "6 hidden Firewalls & 7 hardened walls.",
        firewallCount = 6,
        wallCount = 7,
    ),
    UNPLUGGED(
        title = "UNPLUGGED",
        ruleSummary = "No Overclock abilities — pure deduction.",
        empCharges = 0,
        phaseCharges = 0,
    ),
    OVERCHARGED_OPTICS(
        title = "OVERCHARGED OPTICS",
        ruleSummary = "Sentinels heavily favor 2-tile laser scans.",
        laserBias = 0.80f,
    ),
}

@Immutable
data class DailyChallengeInfo(
    val epochDay: Long,
    val isoDate: String,
    val shortDateLabel: String,
    val seed: Long,
    val seedCode: String,
    val modifier: DailyModifier,
) {
    fun toLevelConfig(): LevelConfig {
        val base = LevelConfig.forLevel(3) // Balanced mid-tier daily baseline (3 sentinels, 5 FW, 6 walls)
        return LevelConfig(
            level = 0,
            wallCount = (modifier.wallCount ?: base.wallCount).coerceAtMost(9),
            firewallCount = (modifier.firewallCount ?: base.firewallCount).coerceIn(4, 6),
            sentinelCount = (base.sentinelCount + modifier.extraSentinels).coerceIn(2, 4),
        )
    }
}

@Immutable
data class DailyStatsSummary(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalDaysCleared: Int = 0,
    val lastCompletedEpochDay: Long? = null,
    val todayBestTurns: Int? = null,
    val todayBestIntegrity: Int? = null,
    val todayCleared: Boolean = false,
)

data class DailyRecordResult(
    val summary: DailyStatsSummary,
    val isNewBest: Boolean,
)

object DailyChallengeProvider {

    private val MONTH_ABBR = arrayOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC",
    )

    fun currentUtcEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = nowMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis / MILLIS_PER_DAY
    }

    fun forEpochDay(epochDay: Long): DailyChallengeInfo {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * MILLIS_PER_DAY
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val isoDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
        val shortLabel = "${MONTH_ABBR[month.coerceIn(0, 11)]} ${day.toString().padStart(2, '0')}"

        // Deterministic avalanche hash so consecutive days produce completely distinct seeds
        var h = epochDay * -0x61C8864680B583EBL
        h = (h xor (h ushr 30)) * -0x40A7B892E31B1A47L
        h = (h xor (h ushr 27)) * -0x6B2FB644EC671AA1L
        h = h xor (h ushr 31)
        val seed = (h and 0xFFFFL).let { if (it < 0x1000L) it + 0x1000L else it }
        val seedCode = LevelGenerator.formatSeedCode(seed)

        val modifiers = DailyModifier.entries
        val modIndex = ((epochDay % modifiers.size) + modifiers.size).toInt() % modifiers.size
        val modifier = modifiers[modIndex]

        return DailyChallengeInfo(
            epochDay = epochDay,
            isoDate = isoDate,
            shortDateLabel = shortLabel,
            seed = seed,
            seedCode = seedCode,
            modifier = modifier,
        )
    }

    fun buildShareText(
        info: DailyChallengeInfo,
        turns: Int?,
        integrity: Int?,
        maxIntegrity: Int,
        streak: Int,
    ): String = buildString {
        appendLine("SIGNAL HACK // DAILY ${info.isoDate}")
        appendLine("Seed: #${info.seedCode} | Mod: ${info.modifier.title}")
        if (turns != null && integrity != null) {
            append("Cleared in $turns turns • Integrity $integrity/$maxIntegrity")
            if (streak > 0) append(" • Streak: $streak")
        } else {
            append("Try today's shared 6x6 tactical breach!")
        }
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}

class DailyStatsRepository(private val prefs: SharedPreferences) {

    fun getSummary(todayEpochDay: Long): DailyStatsSummary {
        val lastDay = if (prefs.contains(KEY_LAST_DAY)) prefs.getLong(KEY_LAST_DAY, -1L) else null
        val savedStreak = prefs.getInt(KEY_CURRENT_STREAK, 0).coerceAtLeast(0)
        // If player missed more than 1 full UTC day, displayed streak resets to 0
        val activeStreak = if (lastDay != null && (todayEpochDay - lastDay) <= 1L) savedStreak else 0
        val longestStreak = prefs.getInt(KEY_LONGEST_STREAK, 0).coerceAtLeast(activeStreak)
        val totalDays = prefs.getInt(KEY_TOTAL_DAYS, 0).coerceAtLeast(0)

        val bestDay = prefs.getLong(KEY_TODAY_DAY, -1L)
        val clearedToday = lastDay == todayEpochDay
        val todayBestTurns = if (bestDay == todayEpochDay && prefs.contains(KEY_TODAY_BEST_TURNS)) {
            prefs.getInt(KEY_TODAY_BEST_TURNS, 0)
        } else {
            null
        }
        val todayBestIntegrity = if (bestDay == todayEpochDay && prefs.contains(KEY_TODAY_BEST_INT)) {
            prefs.getInt(KEY_TODAY_BEST_INT, 0)
        } else {
            null
        }

        return DailyStatsSummary(
            currentStreak = activeStreak,
            longestStreak = longestStreak,
            totalDaysCleared = totalDays,
            lastCompletedEpochDay = lastDay,
            todayBestTurns = todayBestTurns,
            todayBestIntegrity = todayBestIntegrity,
            todayCleared = clearedToday,
        )
    }

    fun recordDailyClear(
        todayEpochDay: Long,
        turns: Int,
        integrity: Int,
    ): DailyRecordResult {
        val prev = getSummary(todayEpochDay)
        val alreadyClearedToday = prev.lastCompletedEpochDay == todayEpochDay

        val newStreak = when {
            alreadyClearedToday -> prev.currentStreak.coerceAtLeast(1)
            prev.lastCompletedEpochDay == todayEpochDay - 1L -> prev.currentStreak + 1
            else -> 1
        }
        val newLongest = maxOf(prev.longestStreak, newStreak)
        val newTotalDays = if (alreadyClearedToday) prev.totalDaysCleared else prev.totalDaysCleared + 1

        val improvedToday = prev.todayBestTurns == null ||
            turns < prev.todayBestTurns ||
            (turns == prev.todayBestTurns && integrity > (prev.todayBestIntegrity ?: 0))

        val savedTurns = if (improvedToday) turns else (prev.todayBestTurns ?: turns)
        val savedIntegrity = if (improvedToday) integrity else (prev.todayBestIntegrity ?: integrity)

        prefs.edit()
            .putLong(KEY_LAST_DAY, todayEpochDay)
            .putInt(KEY_CURRENT_STREAK, newStreak)
            .putInt(KEY_LONGEST_STREAK, newLongest)
            .putInt(KEY_TOTAL_DAYS, newTotalDays)
            .putLong(KEY_TODAY_DAY, todayEpochDay)
            .putInt(KEY_TODAY_BEST_TURNS, savedTurns)
            .putInt(KEY_TODAY_BEST_INT, savedIntegrity)
            .apply()

        val updated = DailyStatsSummary(
            currentStreak = newStreak,
            longestStreak = newLongest,
            totalDaysCleared = newTotalDays,
            lastCompletedEpochDay = todayEpochDay,
            todayBestTurns = savedTurns,
            todayBestIntegrity = savedIntegrity,
            todayCleared = true,
        )
        return DailyRecordResult(summary = updated, isNewBest = improvedToday)
    }

    companion object {
        private const val KEY_LAST_DAY = "daily_last_completed_epoch_day"
        private const val KEY_CURRENT_STREAK = "daily_current_streak"
        private const val KEY_LONGEST_STREAK = "daily_longest_streak"
        private const val KEY_TOTAL_DAYS = "daily_total_days_cleared"
        private const val KEY_TODAY_DAY = "daily_today_epoch_day"
        private const val KEY_TODAY_BEST_TURNS = "daily_today_best_turns"
        private const val KEY_TODAY_BEST_INT = "daily_today_best_integrity"
    }
}
