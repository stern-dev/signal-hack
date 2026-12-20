package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-dependency PCM sci-fi sound synthesizer using Android AudioTrack.
 * Produces Web-Audio-style synth blips, laser hums, warbles, and chimes safely off the main thread.
 */
class SoundEngine(initialMuted: Boolean = false) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isMuted: Boolean = initialMuted

    fun playButton() {
        if (isMuted) return
        playAsync {
            synthesizeSweep(startHz = 520.0, endHz = 760.0, durationMs = 45, volume = 0.22f, wave = Wave.SINE)
        }
    }

    fun playMove() {
        if (isMuted) return
        playAsync {
            synthesizeSweep(startHz = 360.0, endHz = 620.0, durationMs = 68, volume = 0.28f, wave = Wave.TRIANGLE)
        }
    }

    fun playInvalid() {
        if (isMuted) return
        playAsync {
            synthesizeSweep(startHz = 180.0, endHz = 115.0, durationMs = 95, volume = 0.25f, wave = Wave.SQUARE)
        }
    }

    fun playCluePing() {
        if (isMuted) return
        playAsync {
            val partA = synthesizeTone(880.0, 50, 0.16f, Wave.SINE)
            val partB = synthesizeTone(1174.66, 65, 0.14f, Wave.SINE)
            combine(partA, partB)
        }
    }

    fun playPhaseShift() {
        if (isMuted) return
        playAsync {
            val warp = synthesizeSweep(startHz = 280.0, endHz = 1320.0, durationMs = 170, volume = 0.30f, wave = Wave.TRIANGLE)
            val tail = synthesizeSweep(startHz = 1320.0, endHz = 440.0, durationMs = 120, volume = 0.20f, wave = Wave.SINE)
            combine(warp, tail)
        }
    }

    fun playEmpArm() {
        if (isMuted) return
        playAsync {
            synthesizeSweep(startHz = 700.0, endHz = 1040.0, durationMs = 80, volume = 0.22f, wave = Wave.TRIANGLE)
        }
    }

    fun playEmpFreeze() {
        if (isMuted) return
        playAsync {
            val drop = synthesizeSweep(startHz = 1050.0, endHz = 150.0, durationMs = 240, volume = 0.34f, wave = Wave.SAWTOOTH)
            val pulse = synthesizeTone(240.0, 110, 0.18f, Wave.SQUARE)
            combine(drop, pulse)
        }
    }

    fun playFirewallHit() {
        if (isMuted) return
        playAsync {
            val buzz = synthesizeSweep(startHz = 260.0, endHz = 78.0, durationMs = 220, volume = 0.42f, wave = Wave.SAWTOOTH)
            val hit = synthesizeSweep(startHz = 440.0, endHz = 110.0, durationMs = 120, volume = 0.30f, wave = Wave.SQUARE)
            combine(buzz, hit)
        }
    }

    fun playLaserHit() {
        if (isMuted) return
        playAsync {
            val zap = synthesizeSweep(startHz = 980.0, endHz = 140.0, durationMs = 190, volume = 0.38f, wave = Wave.SAWTOOTH)
            val thud = synthesizeSweep(startHz = 160.0, endHz = 55.0, durationMs = 140, volume = 0.38f, wave = Wave.SQUARE)
            combine(zap, thud)
        }
    }

    fun playVictory() {
        if (isMuted) return
        playAsync {
            val n1 = synthesizeTone(523.25, 95, 0.26f, Wave.TRIANGLE)   // C5
            val n2 = synthesizeTone(659.25, 95, 0.28f, Wave.TRIANGLE)   // E5
            val n3 = synthesizeTone(783.99, 105, 0.30f, Wave.TRIANGLE)  // G5
            val n4 = synthesizeTone(1046.50, 260, 0.34f, Wave.SINE)     // C6
            combine(n1, n2, n3, n4)
        }
    }

    fun playGameOver() {
        if (isMuted) return
        playAsync {
            val n1 = synthesizeTone(293.66, 150, 0.28f, Wave.SAWTOOTH)  // D4
            val n2 = synthesizeTone(246.94, 150, 0.28f, Wave.SAWTOOTH)  // B3
            val n3 = synthesizeSweep(startHz = 220.0, endHz = 95.0, durationMs = 340, volume = 0.30f, wave = Wave.SAWTOOTH)
            combine(n1, n2, n3)
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun playAsync(builder: () -> ShortArray) {
        scope.launch {
            try {
                val samples = builder()
                if (samples.isEmpty()) return@launch
                val byteCount = samples.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.setNotificationMarkerPosition(samples.size)
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack?) {
                        runCatching {
                            t?.stop()
                            t?.release()
                        }
                    }
                    override fun onPeriodicNotification(t: AudioTrack?) = Unit
                })
                track.play()
                // Fallback cleanup in case callback is skipped by emulator audio sink
                val sleepMs = (samples.size * 1000L / sampleRate) + 120L
                Thread.sleep(sleepMs)
                runCatching {
                    if (track.state != AudioTrack.STATE_UNINITIALIZED) {
                        track.stop()
                        track.release()
                    }
                }
            } catch (_: Throwable) {
                // Safely ignore audio synthesis failures in headless/test environments
            }
        }
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE, SAWTOOTH }

    private fun sampleWave(phase: Double, wave: Wave): Double {
        val norm = (phase / (2.0 * PI)) % 1.0
        val p = if (norm < 0) norm + 1.0 else norm
        return when (wave) {
            Wave.SINE -> sin(phase)
            Wave.TRIANGLE -> if (p < 0.5) 4.0 * p - 1.0 else 3.0 - 4.0 * p
            Wave.SQUARE -> if (p < 0.5) 0.7 else -0.7
            Wave.SAWTOOTH -> 2.0 * p - 1.0
        }
    }

    private fun synthesizeTone(hz: Double, durationMs: Int, volume: Float, wave: Wave): ShortArray {
        return synthesizeSweep(hz, hz, durationMs, volume, wave)
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Float,
        wave: Wave,
    ): ShortArray {
        val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        val attackCount = (sampleRate * 0.005).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i.toDouble() / attackCount).coerceAtMost(1.0)
            val decay = exp(-3.2 * t)
            val sample = sampleWave(phase, wave) * attack * decay * volume
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun combine(vararg chunks: ShortArray): ShortArray {
        val total = chunks.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, offset)
            offset += chunk.size
        }
        return result
    }
}
