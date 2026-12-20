package com.example

import com.example.audio.SynthDsp
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SynthDspTest {

    @Test
    fun allPresetsProduceCleanNonClippingAudibleWaveforms() {
        val presets = mapOf(
            "button" to SynthDsp.button(),
            "move" to SynthDsp.move(),
            "invalid" to SynthDsp.invalid(),
            "cluePing" to SynthDsp.cluePing(),
            "phaseShift" to SynthDsp.phaseShift(),
            "empArm" to SynthDsp.empArm(),
            "empFreeze" to SynthDsp.empFreeze(),
            "firewallHit" to SynthDsp.firewallHit(),
            "laserHit" to SynthDsp.laserHit(),
            "victory" to SynthDsp.victory(isNewRecord = false),
            "victoryRecord" to SynthDsp.victory(isNewRecord = true),
            "gameOver" to SynthDsp.gameOver(),
        )

        presets.forEach { (name, samples) ->
            assertTrue("$name buffer must be non-empty", samples.isNotEmpty())
            val maxPeak = samples.maxOf { abs(it.toInt()) }
            assertTrue("$name must be audible (peak=$maxPeak)", maxPeak > 1500)
            assertTrue("$name must not clip (peak=$maxPeak)", maxPeak < Short.MAX_VALUE)

            val rms = sqrt(samples.map { it.toDouble() * it.toDouble() }.average())
            assertTrue("$name RMS energy must be non-trivial (rms=$rms)", rms > 300.0)
        }
    }

    @Test
    fun victoryFanfareIsRicherAndLongerThanMoveBlip() {
        val moveSamples = SynthDsp.move()
        val victorySamples = SynthDsp.victory(isNewRecord = false)
        val recordVictorySamples = SynthDsp.victory(isNewRecord = true)

        assertTrue(victorySamples.size > moveSamples.size * 4)
        assertTrue(recordVictorySamples.size >= victorySamples.size)
    }
}
