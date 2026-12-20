package com.example

import com.example.game.CORE_POS
import com.example.game.LevelGenerator
import com.example.game.START_POS
import com.example.game.SentinelAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    @Test
    fun generatedLevelsAreAlwaysSolvableAndFair() {
        for (level in 1..8) {
            for (seedOffset in 0L until 15L) {
                val seed = 1000L + level * 131L + seedOffset * 97L
                val generated = LevelGenerator.generate(level = level, seed = seed)

                // Guaranteed safe path from START to CORE avoiding walls and hidden firewalls
                assertTrue(
                    "Level $level seed $seed must have a guaranteed solvable path",
                    LevelGenerator.hasPath(generated.walls + generated.firewalls),
                )

                // Start and Core are always unobstructed
                assertFalse(START_POS in generated.walls)
                assertFalse(START_POS in generated.firewalls)
                assertFalse(CORE_POS in generated.walls)
                assertFalse(CORE_POS in generated.firewalls)

                // Firewalls match difficulty config (4..6)
                assertEquals(generated.config.firewallCount, generated.firewalls.size)
                assertTrue(generated.firewalls.size in 4..6)

                // Sentinels never overlap walls, firewalls, START, or CORE
                assertEquals(generated.config.sentinelCount, generated.sentinels.size)
                generated.sentinels.forEach { sentinel ->
                    assertFalse(sentinel.pos in generated.walls)
                    assertFalse(sentinel.pos in generated.firewalls)
                    assertTrue(sentinel.pos != START_POS)
                    assertTrue(sentinel.pos != CORE_POS)

                    // Turn 0 fairness: no laser aimed directly at START
                    val action = sentinel.nextAction
                    if (action is SentinelAction.Laser) {
                        assertFalse(
                            "Sentinel laser must not target START on turn 0",
                            START_POS in action.beamTiles,
                        )
                    }
                }

                // Initial clues match exact adjacent hidden firewall count
                generated.initialClues.forEach { (pos, count) ->
                    assertEquals(
                        LevelGenerator.countAdjacentFirewalls(pos, generated.firewalls),
                        count,
                    )
                }
                assertTrue(START_POS in generated.initialClues)
            }
        }
    }

    @Test
    fun sameSeedProducesDeterministicLayout() {
        val a = LevelGenerator.generate(level = 2, seed = 4242L)
        val b = LevelGenerator.generate(level = 2, seed = 4242L)
        assertEquals(a.walls, b.walls)
        assertEquals(a.firewalls, b.firewalls)
        assertEquals(a.sentinels.map { it.pos }, b.sentinels.map { it.pos })
    }
}
