package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM sound synthesizer for crisp tabletop Ludo audio effects.
 * Plays short, non-blocking effects without requiring external audio assets.
 */
class SoundEffects(initialEnabled: Boolean = true) {

    @Volatile
    var isEnabled: Boolean = initialEnabled

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    fun playDiceRoll() {
        if (!isEnabled) return
        scope.launch {
            val durationSec = 0.28
            val samples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(samples)
            val hits = listOf(0.01, 0.055, 0.11, 0.165, 0.215)
            for (i in 0 until samples) {
                val t = i.toDouble() / sampleRate
                var value = 0.0
                for ((idx, hit) in hits.withIndex()) {
                    val dt = t - hit
                    if (dt >= 0.0 && dt < 0.045) {
                        val env = exp(-dt * 95.0)
                        val freq = 340.0 + idx * 55.0
                        val clack = sin(2.0 * PI * freq * dt) * 0.55 +
                            (Random.nextDouble(-1.0, 1.0)) * 0.25
                        value += clack * env
                    }
                }
                pcm[i] = (value * 14000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
            }
            playPcm(pcm)
        }
    }

    fun playTokenHop(stepIndex: Int = 0) {
        if (!isEnabled) return
        scope.launch {
            val durationSec = 0.065
            val samples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(samples)
            val baseFreq = 420.0 + (stepIndex % 6) * 42.0
            for (i in 0 until samples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 48.0)
                val tone = sin(2.0 * PI * baseFreq * t) + 0.25 * sin(4.0 * PI * baseFreq * t)
                pcm[i] = (tone * env * 11500.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
            }
            playPcm(pcm)
        }
    }

    fun playSixBonus() {
        if (!isEnabled) return
        playArpeggio(listOf(523.25, 659.25, 783.99), noteDuration = 0.075, volume = 0.52)
    }

    fun playSafeZone() {
        if (!isEnabled) return
        playArpeggio(listOf(587.33, 880.0), noteDuration = 0.08, volume = 0.40)
    }

    fun playCapture() {
        if (!isEnabled) return
        scope.launch {
            val durationSec = 0.26
            val samples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(samples)
            for (i in 0 until samples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 14.0)
                val sweepFreq = 620.0 * exp(-t * 6.5) + 120.0
                val pop = sin(2.0 * PI * sweepFreq * t) * 0.8 + sin(2.0 * PI * 180.0 * t) * 0.25
                pcm[i] = (pop * env * 17000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
            }
            playPcm(pcm)
        }
    }

    fun playHomeArrival() {
        if (!isEnabled) return
        playArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteDuration = 0.09, volume = 0.56)
    }

    fun playVictory() {
        if (!isEnabled) return
        playArpeggio(
            listOf(523.25, 659.25, 783.99, 1046.50, 987.77, 1046.50),
            noteDuration = 0.115,
            volume = 0.62,
        )
    }

    fun playUiTap() {
        if (!isEnabled) return
        scope.launch {
            val durationSec = 0.032
            val samples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(samples)
            for (i in 0 until samples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 120.0)
                pcm[i] = (sin(2.0 * PI * 680.0 * t) * env * 7500.0).toInt().toShort()
            }
            playPcm(pcm)
        }
    }

    private fun playArpeggio(freqs: List<Double>, noteDuration: Double, volume: Double) {
        scope.launch {
            val totalSec = freqs.size * noteDuration + 0.16
            val totalSamples = (sampleRate * totalSec).toInt()
            val pcm = ShortArray(totalSamples)
            for ((idx, freq) in freqs.withIndex()) {
                val startSample = (idx * noteDuration * sampleRate).toInt()
                val noteSamples = ((noteDuration + 0.15) * sampleRate).toInt()
                for (j in 0 until noteSamples) {
                    val pos = startSample + j
                    if (pos >= totalSamples) break
                    val t = j.toDouble() / sampleRate
                    val env = exp(-t * 11.5)
                    val tone = sin(2.0 * PI * freq * t) * 0.72 + sin(4.0 * PI * freq * t) * 0.18
                    val existing = pcm[pos].toInt()
                    val added = (tone * env * volume * 18000.0).toInt()
                    pcm[pos] = (existing + added).coerceIn(-32767, 32767).toShort()
                }
            }
            playPcm(pcm)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        runCatching {
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size.toDouble() / sampleRate) * 1000.0).toLong() + 60L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        }
    }
}
