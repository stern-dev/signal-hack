package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight zero-dependency 44.1 kHz PCM sci-fi sound engine using Android AudioTrack.
 * Lazily caches synthesized buffers in memory for instant, low-latency playback.
 */
class SoundEngine(initialMuted: Boolean = false) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = ConcurrentHashMap<String, ShortArray>()

    @Volatile
    var isMuted: Boolean = initialMuted

    fun playButton() = trigger("button") { SynthDsp.button() }

    fun playMove() = trigger("move") { SynthDsp.move() }

    fun playInvalid() = trigger("invalid") { SynthDsp.invalid() }

    fun playCluePing() = trigger("clue_ping") { SynthDsp.cluePing() }

    fun playPhaseShift() = trigger("phase_shift") { SynthDsp.phaseShift() }

    fun playEmpArm() = trigger("emp_arm") { SynthDsp.empArm() }

    fun playEmpFreeze() = trigger("emp_freeze") { SynthDsp.empFreeze() }

    fun playFirewallHit() = trigger("firewall_hit") { SynthDsp.firewallHit() }

    fun playLaserHit() = trigger("laser_hit") { SynthDsp.laserHit() }

    fun playVictory(isNewRecord: Boolean = false) {
        val key = if (isNewRecord) "victory_record" else "victory"
        trigger(key) { SynthDsp.victory(isNewRecord = isNewRecord) }
    }

    fun playGameOver() = trigger("game_over") { SynthDsp.gameOver() }

    fun release() {
        scope.cancel()
        cache.clear()
    }

    private fun trigger(key: String, builder: () -> ShortArray) {
        if (isMuted) return
        scope.launch {
            try {
                val samples = cache.getOrPut(key, builder)
                if (samples.isEmpty()) return@launch
                val byteCount = samples.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SynthDsp.SAMPLE_RATE)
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
                val sleepMs = (samples.size * 1000L / SynthDsp.SAMPLE_RATE) + 120L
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
}
