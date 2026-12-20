package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.Direction
import com.example.game.SignalHackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TutorialFlowTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("signal_hack_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun firstLaunchShowsTutorialAndBlocksGameplayInput() {
        val vm = SignalHackViewModel(app)
        val initial = vm.uiState.value
        assertTrue("Tutorial must show on first launch / reset", initial.showTutorial)
        assertFalse(initial.isTutorialReplay)

        // Input must be ignored while tutorial is open
        vm.onDirectionInput(Direction.UP)
        vm.onDirectionInput(Direction.RIGHT)
        assertEquals(0, vm.uiState.value.turn)
        assertEquals(initial.playerPos, vm.uiState.value.playerPos)
    }

    @Test
    fun skipPersistsCompletionSoNextLaunchSkipsTutorial() {
        val vm = SignalHackViewModel(app)
        assertTrue(vm.uiState.value.showTutorial)

        vm.skipTutorial()
        assertFalse(vm.uiState.value.showTutorial)

        // Simulate app relaunch with persisted preferences
        val relaunched = SignalHackViewModel(app)
        assertFalse("Tutorial should remain hidden after skip", relaunched.uiState.value.showTutorial)
    }

    @Test
    fun replayFromGuidePreservesActiveGameState() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()
        val beforeReplay = vm.uiState.value

        vm.openTutorialReplay()
        assertTrue(vm.uiState.value.showTutorial)
        assertTrue(vm.uiState.value.isTutorialReplay)
        assertEquals(beforeReplay.seed, vm.uiState.value.seed)
        assertEquals(beforeReplay.turn, vm.uiState.value.turn)
        assertEquals(beforeReplay.playerPos, vm.uiState.value.playerPos)

        vm.completeTutorial()
        assertFalse(vm.uiState.value.showTutorial)
        assertFalse(vm.uiState.value.isTutorialReplay)
        assertEquals(beforeReplay.seed, vm.uiState.value.seed)
    }
}
