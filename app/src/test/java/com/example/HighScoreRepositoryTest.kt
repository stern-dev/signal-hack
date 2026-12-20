package com.example

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.game.Direction
import com.example.game.HighScoreRepository
import com.example.game.SignalHackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HighScoreRepositoryTest {

    private lateinit var app: Application
    private lateinit var prefs: SharedPreferences
    private lateinit var repo: HighScoreRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        prefs = app.getSharedPreferences("signal_hack_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        repo = HighScoreRepository(prefs)
    }

    @Test
    fun emptyDefaultsAreClean() {
        val summary = repo.getSummary()
        assertEquals(1, summary.bestLevel)
        assertNull(summary.globalFewestTurns)
        assertEquals(0, summary.totalCleared)
        assertTrue(summary.sectorRecords.isEmpty())
    }

    @Test
    fun recordsBestTurnsWithIntegrityTieBreakAndPersistsAcrossRelaunch() {
        val first = repo.recordSectorClear(level = 1, turns = 12, integrity = 2, seedCode = "AAAA")
        assertTrue(first.isNewRecord)
        assertEquals(2, first.summary.bestLevel)
        assertEquals(12, first.summary.globalFewestTurns)
        assertEquals(1, first.summary.totalCleared)

        // Worse run does not overwrite best sector record or flag new record
        val worse = repo.recordSectorClear(level = 1, turns = 15, integrity = 3, seedCode = "BBBB")
        assertFalse(worse.isNewRecord)
        assertEquals(12, worse.summary.sectorRecords.first().fewestTurns)
        assertEquals(2, worse.summary.totalCleared)

        // Tied turns with higher integrity improves record
        val tieBetter = repo.recordSectorClear(level = 1, turns = 12, integrity = 3, seedCode = "CCCC")
        assertTrue(tieBetter.isNewRecord)
        assertEquals(3, tieBetter.summary.sectorRecords.first().bestIntegrity)
        assertEquals("CCCC", tieBetter.summary.sectorRecords.first().seedCode)

        // Faster run in Sector 2 lowers global fewest turns and raises bestLevel
        val sec2 = repo.recordSectorClear(level = 2, turns = 9, integrity = 3, seedCode = "DDDD")
        assertTrue(sec2.isNewRecord)
        assertEquals(3, sec2.summary.bestLevel)
        assertEquals(9, sec2.summary.globalFewestTurns)
        assertEquals(2, sec2.summary.sectorRecords.size)

        // Simulate fresh repo read
        val reloaded = HighScoreRepository(prefs).getSummary()
        assertEquals(3, reloaded.bestLevel)
        assertEquals(9, reloaded.globalFewestTurns)
        assertEquals(4, reloaded.totalCleared)
        assertEquals(listOf(1, 2), reloaded.sectorRecords.map { it.level })
    }

    @Test
    fun clearAllScoresPreservesOtherAppPreferences() {
        prefs.edit()
            .putBoolean(SignalHackViewModel.KEY_TUTORIAL_COMPLETED, true)
            .putBoolean(SignalHackViewModel.KEY_CRT_ENABLED, false)
            .commit()

        repo.recordSectorClear(level = 3, turns = 10, integrity = 2, seedCode = "F00D")
        val cleared = repo.clearAllScores()

        assertEquals(1, cleared.bestLevel)
        assertNull(cleared.globalFewestTurns)
        assertEquals(0, cleared.totalCleared)
        assertTrue(cleared.sectorRecords.isEmpty())

        // Other preferences remain untouched
        assertTrue(prefs.getBoolean(SignalHackViewModel.KEY_TUTORIAL_COMPLETED, false))
        assertFalse(prefs.getBoolean(SignalHackViewModel.KEY_CRT_ENABLED, true))
    }

    @Test
    fun highScoresModalBlocksGameplayInput() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()
        vm.openHighScores()
        assertTrue(vm.uiState.value.showHighScores)

        val beforePos = vm.uiState.value.playerPos
        vm.onDirectionInput(Direction.UP)
        assertEquals(0, vm.uiState.value.turn)
        assertEquals(beforePos, vm.uiState.value.playerPos)

        vm.closeHighScores()
        assertFalse(vm.uiState.value.showHighScores)
    }
}
