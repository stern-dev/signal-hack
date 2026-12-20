package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.ParticleBurstKind
import com.example.game.SignalHackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ParticleBurstEventsTest {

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
    fun empFreezeEmitsFrostBurstAtSentinelTile() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()

        val sentinel = vm.uiState.value.sentinels.first()
        vm.toggleEmpFreeze()
        vm.onTileTapped(sentinel.pos)

        val bursts = vm.uiState.value.pendingBursts
        assertTrue("EMP stun must emit a burst event", bursts.isNotEmpty())
        assertEquals(ParticleBurstKind.EMP, bursts.last().kind)
        assertEquals(sentinel.pos, bursts.last().pos)
    }

    @Test
    fun validMoveEmitsMoveOrFirewallBurstAndRestartClearsBursts() {
        val vm = SignalHackViewModel(app)
        vm.completeTutorial()

        val target = vm.uiState.value.validMoveTargets.first()
        val wasHiddenFirewall = target in vm.uiState.value.hiddenFirewalls
        vm.onTileTapped(target)

        val bursts = vm.uiState.value.pendingBursts
        assertTrue("Tapping a valid move target must emit a particle burst", bursts.isNotEmpty())
        val expectedKind = if (wasHiddenFirewall) ParticleBurstKind.FIREWALL else ParticleBurstKind.MOVE
        assertEquals(expectedKind, bursts.first().kind)
        assertEquals(target, bursts.first().pos)

        vm.restartCurrentSeed()
        assertTrue("Restarting sector must clear pending particle bursts", vm.uiState.value.pendingBursts.isEmpty())
    }
}
