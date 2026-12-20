package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.SignalHackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrtOverlayTest {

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
    fun crtOverlayDefaultsToEnabledAndPersistsToggle() {
        val vm = SignalHackViewModel(app)
        assertTrue("CRT overlay must be enabled by default", vm.uiState.value.crtEnabled)

        val seedBefore = vm.uiState.value.seed
        val turnBefore = vm.uiState.value.turn

        vm.toggleCrtOverlay()
        assertFalse(vm.uiState.value.crtEnabled)
        assertEquals(seedBefore, vm.uiState.value.seed)
        assertEquals(turnBefore, vm.uiState.value.turn)

        // Relaunch should keep CRT overlay disabled
        val relaunched = SignalHackViewModel(app)
        assertFalse("Disabled CRT preference must persist across relaunch", relaunched.uiState.value.crtEnabled)

        // Toggling back on should persist as well
        relaunched.toggleCrtOverlay()
        assertTrue(relaunched.uiState.value.crtEnabled)
        assertTrue(SignalHackViewModel(app).uiState.value.crtEnabled)
    }

    @Test
    fun crtPreferenceSurvivesRetryAndNewSeed() {
        val vm = SignalHackViewModel(app)
        vm.toggleCrtOverlay()
        assertFalse(vm.uiState.value.crtEnabled)

        vm.restartCurrentSeed()
        assertFalse(vm.uiState.value.crtEnabled)

        vm.startNewSeed()
        assertFalse(vm.uiState.value.crtEnabled)
    }
}
