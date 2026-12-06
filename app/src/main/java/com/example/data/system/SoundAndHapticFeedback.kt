package com.example.data.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates synthesized sub-bass audio cues and crisp haptic pulses without bundling heavy audio assets.
 */
class SoundAndHapticFeedback(private val context: Context) {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun triggerPulse(enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            val durationMs = if (strong) 48L else 20L
            val amplitude = if (strong) 210 else 110
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    fun triggerDevilEmergencePulse(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0L, 45L, 70L, 80L)
            val amplitudes = intArrayOf(0, 140, 0, 235)
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    /**
     * Synthesizes a deep 950ms crimson sub-bass impact boom (72Hz -> 28Hz sweep with warm harmonic).
     */
    suspend fun playSplashBoom(enabled: Boolean) = withContext(Dispatchers.Default) {
        if (!enabled) return@withContext
        runCatching {
            val sampleRate = 44100
            val durationSec = 0.95
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            var phase = 0.0
            var subPhase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / numSamples
                val freq = 74.0 * exp(-1.1 * progress) + 26.0
                phase += 2.0 * PI * freq / sampleRate
                subPhase += 2.0 * PI * (freq * 0.5) / sampleRate

                val attack = (t / 0.025).coerceAtMost(1.0)
                val decay = exp(-3.4 * progress)
                val env = attack * decay

                val wave = 0.72 * sin(phase) + 0.28 * sin(subPhase)
                val sample = (wave * env * Short.MAX_VALUE * 0.75).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }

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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            kotlinx.coroutines.delay(1000L)
            track.stop()
            track.release()
        }
    }
}
