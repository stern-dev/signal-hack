package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure Kotlin 44.1 kHz multi-layer sci-fi PCM synthesizer (zero Android framework dependencies).
 * Supports harmonic sweeps, sub-bass punches, low-pass filtered noise crackle, stuttering EMP
 * arcs, shimmering chord arpeggios, polyphonic delayed mixing, and tanh soft-clip limiting.
 */
object SynthDsp {
    const val SAMPLE_RATE = 44100

    enum class Wave { SINE, TRIANGLE, SQUARE, SAWTOOTH }

    private data class Layer(val offsetMs: Int, val samples: FloatArray)

    fun button(): ShortArray = finalize(
        mix(
            Layer(0, sweep(540.0, 820.0, 48, 0.24f, Wave.TRIANGLE, decay = 5.5)),
            Layer(0, sweep(1080.0, 1640.0, 42, 0.10f, Wave.SINE, decay = 6.8)),
        )
    )

    fun move(): ShortArray = finalize(
        mix(
            // Warm rising triangle fundamental
            Layer(0, sweep(380.0, 660.0, 86, 0.30f, Wave.TRIANGLE, decay = 4.2)),
            // Subtle glassy fifth harmonic shimmer
            Layer(0, sweep(570.0, 990.0, 74, 0.14f, Wave.SINE, decay = 5.4)),
            // Soft cyan micro-click transient
            Layer(0, filteredNoise(durationMs = 18, volume = 0.08f, cutoffStart = 0.55f, cutoffEnd = 0.22f, decay = 9.0, seed = 11L)),
        )
    )

    fun invalid(): ShortArray = finalize(
        mix(
            Layer(0, sweep(185.0, 128.0, 80, 0.24f, Wave.SQUARE, decay = 4.5, lpfAlpha = 0.25f)),
            Layer(55, sweep(145.0, 92.0, 95, 0.22f, Wave.SQUARE, decay = 4.2, lpfAlpha = 0.20f)),
        )
    )

    fun cluePing(): ShortArray = finalize(
        mix(
            Layer(0, sweep(880.0, 885.0, 95, 0.14f, Wave.SINE, decay = 3.8)),
            Layer(42, sweep(1318.5, 1324.0, 120, 0.13f, Wave.SINE, decay = 3.6)),
            Layer(42, sweep(2637.0, 2637.0, 110, 0.05f, Wave.SINE, decay = 5.0)),
        )
    )

    fun phaseShift(): ShortArray = finalize(
        mix(
            // Dual-detuned sweeping synth warp
            Layer(0, sweep(260.0, 1480.0, 175, 0.28f, Wave.TRIANGLE, decay = 1.6)),
            Layer(0, sweep(264.0, 1492.0, 175, 0.18f, Wave.SINE, decay = 1.8)),
            Layer(145, sweep(1480.0, 520.0, 195, 0.24f, Wave.SINE, decay = 3.2)),
            Layer(145, sweep(740.0, 260.0, 195, 0.14f, Wave.TRIANGLE, decay = 3.4)),
            // Airy phase-leap noise rush
            Layer(0, filteredNoise(durationMs = 260, volume = 0.18f, cutoffStart = 0.12f, cutoffEnd = 0.62f, decay = 2.6, seed = 23L)),
        )
    )

    fun empArm(): ShortArray = finalize(
        mix(
            Layer(0, sweep(620.0, 1240.0, 95, 0.22f, Wave.TRIANGLE, decay = 3.0)),
            Layer(0, sweep(1240.0, 1860.0, 90, 0.12f, Wave.SINE, decay = 3.6)),
            Layer(30, filteredNoise(durationMs = 60, volume = 0.09f, cutoffStart = 0.65f, cutoffEnd = 0.30f, decay = 6.0, seed = 37L)),
        )
    )

    fun empFreeze(): ShortArray = finalize(
        mix(
            // Resonant descending power-down sweep
            Layer(0, sweep(1180.0, 120.0, 320, 0.34f, Wave.SAWTOOTH, decay = 2.3, lpfAlpha = 0.32f)),
            Layer(0, sweep(590.0, 62.0, 340, 0.28f, Wave.SINE, decay = 2.2)),
            // Low frost sub-bass hum
            Layer(0, sweep(96.0, 52.0, 380, 0.36f, Wave.SINE, decay = 2.4)),
            // Stuttering electric static crackle arcs
            Layer(10, electricCrackle(durationMs = 290, volume = 0.26f, seed = 41L)),
        )
    )

    fun firewallHit(): ShortArray = finalize(
        mix(
            // Punchy sub-bass impact thump
            Layer(0, sweep(122.0, 42.0, 290, 0.56f, Wave.SINE, decay = 3.1)),
            // Gritty low-pass warning sawtooth drone
            Layer(0, sweep(280.0, 86.0, 280, 0.32f, Wave.SAWTOOTH, decay = 2.4, lpfAlpha = 0.28f)),
            Layer(0, sweep(420.0, 118.0, 190, 0.18f, Wave.SQUARE, decay = 3.2, lpfAlpha = 0.22f)),
            // Filtered ember noise crackle burst
            Layer(0, filteredNoise(durationMs = 310, volume = 0.34f, cutoffStart = 0.55f, cutoffEnd = 0.08f, decay = 3.0, seed = 53L)),
        )
    )

    fun laserHit(): ShortArray = finalize(
        mix(
            // Sharp plasma zap sweep
            Layer(0, sweep(1280.0, 130.0, 230, 0.34f, Wave.SAWTOOTH, decay = 2.8, lpfAlpha = 0.42f)),
            // Sub-bass body thud
            Layer(0, sweep(148.0, 48.0, 210, 0.46f, Wave.SINE, decay = 3.4)),
            // Brief static fizz tail
            Layer(15, filteredNoise(durationMs = 190, volume = 0.24f, cutoffStart = 0.62f, cutoffEnd = 0.14f, decay = 4.2, seed = 67L)),
        )
    )

    fun victory(isNewRecord: Boolean = false): ShortArray {
        val layers = mutableListOf(
            // Ascending C-major-9 sci-fi arpeggio with detuned chorus warmth
            Layer(0, chordNote(523.25, 190, 0.22f)),      // C5
            Layer(75, chordNote(659.25, 200, 0.24f)),     // E5
            Layer(150, chordNote(783.99, 220, 0.26f)),    // G5
            Layer(225, chordNote(987.77, 250, 0.22f)),    // B5
            Layer(300, chordNote(1174.66, 290, 0.20f)),   // D6
            Layer(370, chordNote(1046.50, 560, 0.28f)),   // C6 landing
            // Warm supportive sub chord swell
            Layer(0, sweep(130.81, 130.81, 680, 0.20f, Wave.SINE, decay = 1.6)),
            Layer(150, sweep(196.00, 196.00, 560, 0.14f, Wave.SINE, decay = 1.8)),
            // Glassy high-octave shimmer tail
            Layer(370, sweep(2093.00, 2098.00, 520, 0.11f, Wave.SINE, decay = 2.1)),
            Layer(390, sweep(2637.02, 2630.00, 480, 0.08f, Wave.SINE, decay = 2.3)),
            Layer(370, filteredNoise(durationMs = 260, volume = 0.06f, cutoffStart = 0.72f, cutoffEnd = 0.36f, decay = 2.6, seed = 89L)),
        )
        if (isNewRecord) {
            layers.add(Layer(480, chordNote(1567.98, 420, 0.16f))) // G6 sparkle
            layers.add(Layer(555, chordNote(2093.00, 460, 0.18f))) // C7 triumph ping
        }
        return finalize(mix(*layers.toTypedArray()))
    }

    fun gameOver(): ShortArray = finalize(
        mix(
            Layer(0, sweep(293.66, 286.0, 220, 0.24f, Wave.SAWTOOTH, decay = 2.4, lpfAlpha = 0.26f)),
            Layer(160, sweep(246.94, 238.0, 240, 0.24f, Wave.SAWTOOTH, decay = 2.4, lpfAlpha = 0.24f)),
            Layer(320, sweep(220.0, 82.0, 480, 0.28f, Wave.SAWTOOTH, decay = 2.0, lpfAlpha = 0.20f)),
            Layer(320, sweep(92.0, 40.0, 500, 0.36f, Wave.SINE, decay = 2.0)),
            Layer(280, filteredNoise(durationMs = 360, volume = 0.16f, cutoffStart = 0.28f, cutoffEnd = 0.05f, decay = 2.5, seed = 97L)),
        )
    )

    private fun chordNote(hz: Double, durationMs: Int, volume: Float): FloatArray =
        mix(
            Layer(0, sweep(hz, hz * 1.002, durationMs, volume, Wave.TRIANGLE, decay = 2.4)),
            Layer(0, sweep(hz * 0.996, hz, durationMs, volume * 0.65f, Wave.SINE, decay = 2.2)),
            Layer(0, sweep(hz * 2.0, hz * 2.0, durationMs, volume * 0.22f, Wave.SINE, decay = 3.2)),
        )

    private fun sampleWave(phase: Double, wave: Wave): Double {
        val norm = (phase / (2.0 * PI)) % 1.0
        val p = if (norm < 0) norm + 1.0 else norm
        return when (wave) {
            Wave.SINE -> sin(phase)
            Wave.TRIANGLE -> if (p < 0.5) 4.0 * p - 1.0 else 3.0 - 4.0 * p
            Wave.SQUARE -> if (p < 0.5) 0.75 else -0.75
            Wave.SAWTOOTH -> 2.0 * p - 1.0
        }
    }

    private fun sweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Float,
        wave: Wave,
        decay: Double = 3.0,
        lpfAlpha: Float? = null,
    ): FloatArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = FloatArray(count)
        var phase = 0.0
        val attackCount = (SAMPLE_RATE * 0.004).toInt().coerceAtLeast(1)
        val releaseCount = (SAMPLE_RATE * 0.012).toInt().coerceAtLeast(1)
        var filtered = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val raw = sampleWave(phase, wave)
            val shaped = if (lpfAlpha != null) {
                filtered += lpfAlpha * (raw - filtered)
                filtered
            } else {
                raw
            }
            val attack = (i.toDouble() / attackCount).coerceAtMost(1.0)
            val release = ((count - 1 - i).toDouble() / releaseCount).coerceIn(0.0, 1.0)
            val env = attack * release * exp(-decay * t)
            out[i] = (shaped * env * volume).toFloat()
        }
        return out
    }

    private fun filteredNoise(
        durationMs: Int,
        volume: Float,
        cutoffStart: Float,
        cutoffEnd: Float,
        decay: Double,
        seed: Long,
    ): FloatArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = FloatArray(count)
        val rng = Random(seed)
        val attackCount = (SAMPLE_RATE * 0.003).toInt().coerceAtLeast(1)
        var filtered = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val white = rng.nextDouble(-1.0, 1.0)
            val alpha = cutoffStart + (cutoffEnd - cutoffStart) * t
            filtered += alpha * (white - filtered)
            val attack = (i.toDouble() / attackCount).coerceAtMost(1.0)
            val env = attack * exp(-decay * t)
            out[i] = (filtered * env * volume).toFloat()
        }
        return out
    }

    private fun electricCrackle(
        durationMs: Int,
        volume: Float,
        seed: Long,
    ): FloatArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = FloatArray(count)
        val rng = Random(seed)
        var filtered = 0.0
        var gate = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            // Sporadic sharp electric arc spikes
            if (rng.nextFloat() < 0.012f) {
                gate = 0.65 + rng.nextDouble() * 0.35
            }
            gate *= 0.992
            val white = rng.nextDouble(-1.0, 1.0)
            filtered += 0.38 * (white - filtered)
            val env = exp(-2.2 * t)
            out[i] = (filtered * gate * env * volume).toFloat()
        }
        return out
    }

    private fun mix(vararg layers: Layer): FloatArray {
        var totalSamples = 0
        for (layer in layers) {
            val start = (SAMPLE_RATE * layer.offsetMs) / 1000
            totalSamples = maxOf(totalSamples, start + layer.samples.size)
        }
        val out = FloatArray(totalSamples.coerceAtLeast(1))
        for (layer in layers) {
            val start = (SAMPLE_RATE * layer.offsetMs) / 1000
            val src = layer.samples
            for (i in src.indices) {
                out[start + i] += src[i]
            }
        }
        return out
    }

    private fun finalize(samples: FloatArray): ShortArray {
        val out = ShortArray(samples.size)
        for (i in samples.indices) {
            // Soft tanh limiter prevents digital clipping when sub-bass, saw, and noise sum together
            val limited = tanh(samples[i].toDouble() * 1.08) * 0.92
            out[i] = (limited.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
