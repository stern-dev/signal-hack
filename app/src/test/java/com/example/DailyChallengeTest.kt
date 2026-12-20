package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.game.CORE_POS
import com.example.game.DailyChallengeProvider
import com.example.game.DailyModifier
import com.example.game.DailyStatsRepository
import com.example.game.Direction
import com.example.game.GameMode
import com.example.game.GridPos
import com.example.game.HighScoreRepository
import com.example.game.LevelGenerator
import com.example.game.START_POS
import com.example.game.SentinelAction
import com.example.game.SignalHackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DailyChallengeTest {

    private lateinit var app: Application
    private lateinit var prefs: SharedPreferences
    private lateinit var dailyRepo: DailyStatsRepository
    private lateinit var highScoreRepo: HighScoreRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        prefs = app.getSharedPreferences("signal_hack_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        dailyRepo = DailyStatsRepository(prefs)
        highScoreRepo = HighScoreRepository(prefs)
    }

    @Test
    fun providerIsDeterministicAndRotatesThroughAllModifiers() {
        val baseDay = 20_807L
        val firstA = DailyChallengeProvider.forEpochDay(baseDay)
        val firstB = DailyChallengeProvider.forEpochDay(baseDay)
        val nextDay = DailyChallengeProvider.forEpochDay(baseDay + 1L)

        assertEquals(firstA, firstB)
        assertNotEquals(firstA.seed, nextDay.seed)
        assertNotEquals(firstA.isoDate, nextDay.isoDate)

        val seenModifiers = (0 until DailyModifier.entries.size)
            .map { offset -> DailyChallengeProvider.forEpochDay(baseDay + offset).modifier }
            .toSet()
        assertEquals(DailyModifier.entries.toSet(), seenModifiers)
    }

    @Test
    fun allSevenDailyModifiersGenerateSolvableFairLevels() {
        val baseDay = 20_800L
        for (offset in 0 until DailyModifier.entries.size) {
            val info = DailyChallengeProvider.forEpochDay(baseDay + offset)
            val config = info.toLevelConfig()
            val generated = LevelGenerator.generate(
                level = 0,
                seed = info.seed,
                configOverride = config,
                laserBias = info.modifier.laserBias,
            )

            assertEquals(config.firewallCount, generated.firewalls.size)
            assertEquals(config.wallCount, generated.walls.size)
            assertEquals(config.sentinelCount, generated.sentinels.size)
            assertTrue(
                "Expected solvable BFS path for ${info.modifier}",
                hasClearPath(generated.walls, generated.firewalls),
            )
            // Turn-0 fairness: no Sentinel laser starts aimed directly at START_POS
            val startHit = generated.sentinels.any { sentinel ->
                val action = sentinel.nextAction
                action is SentinelAction.Laser && START_POS in action.beamTiles
            }
            assertFalse("Start tile should be safe on turn 0 for ${info.modifier}", startHit)
        }
    }

    @Test
    fun dailyStreakIncrementsHoldsResetsAndStaysIsolatedFromClassic() {
        val day1 = 20_807L
        highScoreRepo.recordSectorClear(level = 2, turns = 14, integrity = 2, seedCode = "BEEF")

        // Day 1 first clear
        val r1 = dailyRepo.recordDailyClear(day1, turns = 12, integrity = 2)
        assertTrue(r1.isNewBest)
        assertEquals(1, r1.summary.currentStreak)
        assertEquals(1, r1.summary.longestStreak)
        assertEquals(1, r1.summary.totalDaysCleared)
        assertEquals(12, r1.summary.todayBestTurns)
        assertTrue(r1.summary.todayCleared)

        // Same day worse run keeps best turns and holds streak
        val r1Worse = dailyRepo.recordDailyClear(day1, turns = 15, integrity = 3)
        assertFalse(r1Worse.isNewBest)
        assertEquals(1, r1Worse.summary.currentStreak)
        assertEquals(1, r1Worse.summary.totalDaysCleared)
        assertEquals(12, r1Worse.summary.todayBestTurns)

        // Same day tied turns with better integrity improves today's best
        val r1Tie = dailyRepo.recordDailyClear(day1, turns = 12, integrity = 3)
        assertTrue(r1Tie.isNewBest)
        assertEquals(3, r1Tie.summary.todayBestIntegrity)

        // Consecutive day increments streak
        val r2 = dailyRepo.recordDailyClear(day1 + 1L, turns = 10, integrity = 3)
        assertEquals(2, r2.summary.currentStreak)
        assertEquals(2, r2.summary.longestStreak)
        assertEquals(2, r2.summary.totalDaysCleared)

        // Skipping a full UTC day resets active streak to 0 when queried, then 1 on next clear
        val afterGap = dailyRepo.getSummary(day1 + 3L)
        assertEquals(0, afterGap.currentStreak)
        assertEquals(2, afterGap.longestStreak)
        assertNull(afterGap.todayBestTurns)
        assertFalse(afterGap.todayCleared)

        val r4 = dailyRepo.recordDailyClear(day1 + 3L, turns = 11, integrity = 2)
        assertEquals(1, r4.summary.currentStreak)
        assertEquals(2, r4.summary.longestStreak)
        assertEquals(3, r4.summary.totalDaysCleared)

        // Classic scores remain completely untouched and clearing Classic leaves Daily intact
        val clearedClassic = highScoreRepo.clearAllScores()
        assertEquals(1, clearedClassic.bestLevel)
        assertTrue(clearedClassic.sectorRecords.isEmpty())
        val dailyAfterClassicClear = dailyRepo.getSummary(day1 + 3L)
        assertEquals(1, dailyAfterClassicClear.currentStreak)
        assertEquals(3, dailyAfterClassicClear.totalDaysCleared)
    }

    @Test
    fun shareTextIncludesDateSeedModifierAndOptionalStats() {
        val info = DailyChallengeProvider.forEpochDay(20_807L)
        val invite = DailyChallengeProvider.buildShareText(
            info = info,
            turns = null,
            integrity = null,
            maxIntegrity = info.modifier.maxIntegrity,
            streak = 0,
        )
        assertTrue(invite.contains(info.isoDate))
        assertTrue(invite.contains("#${info.seedCode}"))
        assertTrue(invite.contains(info.modifier.title))
        assertTrue(invite.contains("shared 6x6"))

        val victory = DailyChallengeProvider.buildShareText(
            info = info,
            turns = 9,
            integrity = 2,
            maxIntegrity = info.modifier.maxIntegrity,
            streak = 4,
        )
        assertTrue(victory.contains("9 turns"))
        assertTrue(victory.contains("2/${info.modifier.maxIntegrity}"))
        assertTrue(victory.contains("Streak: 4"))
    }

    @Test
    fun viewModelSwitchToDailyAppliesModifierAndRestoresClassicState() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()
        val classicBefore = vm.uiState.value
        assertEquals(GameMode.CLASSIC, classicBefore.gameMode)

        vm.switchGameMode(GameMode.DAILY)
        val dailyState = vm.uiState.value
        val expectedInfo = DailyChallengeProvider.forEpochDay(DailyChallengeProvider.currentUtcEpochDay())
        val expectedMod = expectedInfo.modifier
        val expectedCfg = expectedInfo.toLevelConfig()

        assertEquals(GameMode.DAILY, dailyState.gameMode)
        assertEquals(expectedInfo.seed, dailyState.seed)
        assertEquals(expectedMod.maxIntegrity, dailyState.maxIntegrity)
        assertEquals(expectedMod.maxIntegrity, dailyState.integrity)
        assertEquals(expectedMod.empCharges, dailyState.empCharges)
        assertEquals(expectedMod.phaseCharges, dailyState.phaseCharges)
        assertEquals(expectedCfg.sentinelCount, dailyState.sentinelCount)
        assertEquals(expectedCfg.firewallCount, dailyState.firewallsTotal)
        assertEquals(expectedCfg.wallCount, dailyState.wallCount)

        // Ensure toggling back restores exact Classic state
        vm.switchGameMode(GameMode.CLASSIC)
        val classicAfter = vm.uiState.value
        assertEquals(GameMode.CLASSIC, classicAfter.gameMode)
        assertEquals(classicBefore.seed, classicAfter.seed)
        assertEquals(classicBefore.level, classicAfter.level)
        assertEquals(classicBefore.turn, classicAfter.turn)
        assertEquals(classicBefore.playerPos, classicAfter.playerPos)
        assertEquals(classicBefore.walls, classicAfter.walls)
        assertEquals(classicBefore.hiddenFirewalls, classicAfter.hiddenFirewalls)
    }

    @Test
    fun dailyRestartKeepsDailySeedAndModifiers() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()
        vm.switchGameMode(GameMode.DAILY)
        val initialDaily = vm.uiState.value

        val validDir = Direction.entries.first { dir ->
            val target = initialDaily.playerPos + dir
            target in initialDaily.validMoveTargets
        }
        vm.onDirectionInput(validDir)
        vm.restartCurrentSeed()

        val restarted = vm.uiState.value
        assertEquals(GameMode.DAILY, restarted.gameMode)
        assertEquals(initialDaily.seed, restarted.seed)
        assertEquals(0, restarted.turn)
        assertEquals(initialDaily.maxIntegrity, restarted.integrity)
        assertEquals(initialDaily.empCharges, restarted.empCharges)
        assertEquals(initialDaily.phaseCharges, restarted.phaseCharges)
    }

    private fun hasClearPath(walls: Set<GridPos>, firewalls: Set<GridPos>): Boolean {
        val blocked = walls + firewalls
        val queue = ArrayDeque<GridPos>()
        val visited = mutableSetOf<GridPos>()
        queue.add(START_POS)
        visited.add(START_POS)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == CORE_POS) return true
            for (next in current.orthogonalNeighbors()) {
                if (next !in blocked && visited.add(next)) {
                    queue.add(next)
                }
            }
        }
        return false
    }
}
