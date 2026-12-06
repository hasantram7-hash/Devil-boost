package com.example.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.example.core.model.VoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SoundboardCue(val label: String, val freqStart: Double, val freqEnd: Double, val durationMs: Int) {
    ALERT_PING("Alert Ping", 1046.0, 1568.0, 180),
    HORN_HIT("Horn Hit", 220.0, 185.0, 340),
    COUNTDOWN("Ready Tone", 660.0, 880.0, 240)
}

/**
 * Local real-time Voice Modulator & Soundboard using Android AudioRecord + AudioTrack.
 * Processes microphone input locally for device preview, voice-clip saving, and soundboard playback.
 * Does not inject audio into third-party game voice chats.
 */
class VoiceChangerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var isMonitoring: Boolean = false
        private set

    @Volatile var isRecordingClip: Boolean = false
        private set

    @Volatile var currentPreset: VoicePreset = VoicePreset.NORMAL
    @Volatile var pitchMultiplier: Float = 1.0f

    private var monitorJob: Job? = null
    private var clipStream: ByteArrayOutputStream? = null

    private val clipsDir: File by lazy {
        File(context.filesDir, "voice_clips").apply { mkdirs() }
    }

    val lastClipFile: File
        get() = File(clipsDir, "last_voice_clip.pcm")

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun hasSavedClip(): Boolean = lastClipFile.exists() && lastClipFile.length() > 1024L

    fun startMonitor(onError: (String) -> Unit): Boolean {
        if (isMonitoring) return true
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            onError("Allow Microphone permission for local voice preview")
            return false
        }

        val sampleRate = 24_000
        val minRecBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)
        val minPlayBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minRecBuf * 2
            )
        } catch (_: SecurityException) {
            onError("Allow Microphone permission for local voice preview")
            return false
        } catch (_: IllegalArgumentException) {
            null
        }

        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            onError("Microphone hardware busy")
            audioRecord?.release()
            return false
        }

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minPlayBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull()

        if (audioTrack == null || audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            onError("Audio output unavailable")
            audioRecord.release()
            audioTrack?.release()
            return false
        }

        isMonitoring = true
        monitorJob = scope.launch {
            val chunkSize = 512
            val inBuf = ShortArray(chunkSize)
            val outBuf = ShortArray(chunkSize)

            // Circular buffers for granular dual-tap pitch shift and echo delay
            val grainBufSize = 4096
            val grainMask = grainBufSize - 1
            val ringBuf = FloatArray(grainBufSize)
            val echoDelaySamples = (sampleRate * 0.14f).toInt()
            val echoBuf = FloatArray(echoDelaySamples)
            var writeIdx = 0
            var echoIdx = 0
            var phaseA = 0f
            val windowSamples = 1024f
            var robotPhase = 0.0

            runCatching {
                audioRecord.startRecording()
                audioTrack.play()

                while (isActive && isMonitoring) {
                    val read = audioRecord.read(inBuf, 0, chunkSize)
                    if (read <= 0) continue

                    val preset = currentPreset
                    val pitch = (preset.pitchRatio * pitchMultiplier).coerceIn(0.55f, 1.95f)
                    val robotHz = preset.robotModHz
                    val echoMix = preset.echoMix

                    for (i in 0 until read) {
                        val rawSample = inBuf[i] / 32768f
                        ringBuf[writeIdx and grainMask] = rawSample

                        var shifted: Float
                        if (kotlin.math.abs(pitch - 1.0f) < 0.03f) {
                            shifted = rawSample
                        } else {
                            // Dual overlapping Hann-windowed delay taps for smooth pitch shift
                            val phaseB = (phaseA + 0.5f) % 1.0f
                            val delayA = phaseA * windowSamples
                            val delayB = phaseB * windowSamples

                            val readPosA = (writeIdx - delayA + grainBufSize) % grainBufSize
                            val readPosB = (writeIdx - delayB + grainBufSize) % grainBufSize

                            val sA = sampleLinear(ringBuf, readPosA, grainMask)
                            val sB = sampleLinear(ringBuf, readPosB, grainMask)

                            val wA = 0.5f * (1f - cos(2f * PI.toFloat() * phaseA))
                            val wB = 0.5f * (1f - cos(2f * PI.toFloat() * phaseB))
                            shifted = sA * wA + sB * wB

                            val deltaPhase = (1f - pitch) / windowSamples
                            phaseA = (phaseA + deltaPhase + 10f) % 1.0f
                        }

                        if (robotHz > 0f) {
                            val mod = sin(robotPhase).toFloat()
                            shifted *= (0.45f + 0.55f * mod)
                            robotPhase += 2.0 * PI * robotHz / sampleRate
                            if (robotPhase > 2.0 * PI) robotPhase -= 2.0 * PI
                        }

                        if (echoMix > 0f) {
                            val delayed = echoBuf[echoIdx]
                            val mixed = (shifted + delayed * echoMix).coerceIn(-0.98f, 0.98f)
                            echoBuf[echoIdx] = mixed * 0.72f
                            echoIdx = (echoIdx + 1) % echoDelaySamples
                            shifted = mixed
                        }

                        outBuf[i] = (shifted.coerceIn(-0.98f, 0.98f) * 32767f).roundToInt().toShort()
                        writeIdx++
                    }

                    if (isRecordingClip) {
                        val byteBuf = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until read) {
                            byteBuf.putShort(outBuf[i])
                        }
                        clipStream?.write(byteBuf.array())
                    }

                    audioTrack.write(outBuf, 0, read)
                }
            }

            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
        return true
    }

    private fun sampleLinear(buf: FloatArray, pos: Float, mask: Int): Float {
        val i0 = pos.toInt()
        val frac = pos - i0
        val v0 = buf[i0 and mask]
        val v1 = buf[(i0 + 1) and mask]
        return v0 + (v1 - v0) * frac
    }

    fun stopMonitor() {
        isMonitoring = false
        if (isRecordingClip) stopVoiceClipRecord()
        monitorJob?.cancel()
        monitorJob = null
    }

    fun startVoiceClipRecord(onError: (String) -> Unit): Boolean {
        if (!isMonitoring && !startMonitor(onError)) return false
        clipStream = ByteArrayOutputStream()
        isRecordingClip = true
        return true
    }

    fun stopVoiceClipRecord(): Boolean {
        isRecordingClip = false
        val data = clipStream?.toByteArray() ?: return false
        clipStream = null
        if (data.size < 1024) return false
        return runCatching {
            FileOutputStream(lastClipFile).use { it.write(data) }
            true
        }.getOrDefault(false)
    }

    fun playLastVoiceClip() {
        if (!hasSavedClip()) return
        scope.launch {
            val bytes = runCatching { lastClipFile.readBytes() }.getOrNull() ?: return@launch
            val sampleRate = 24_000
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bytes.size.coerceAtLeast(4096))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.write(bytes, 0, bytes.size)
                track.play()
                val durationMs = ((bytes.size / 2L) * 1000L / sampleRate).coerceAtLeast(250L)
                kotlinx.coroutines.delay(durationMs + 120L)
                track.stop()
            }
            runCatching { track.release() }
        }
    }

    fun playSoundboardCue(cue: SoundboardCue) {
        scope.launch {
            val sampleRate = 24_000
            val count = (sampleRate * cue.durationMs) / 1000
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count.toFloat()
                val freq = cue.freqStart + (cue.freqEnd - cue.freqStart) * t
                val env = sin(PI * t).toFloat()
                val wave = if (cue == SoundboardCue.HORN_HIT) {
                    (sin(phase) + 0.5 * sin(phase * 2.0)).toFloat() * 0.65f
                } else {
                    sin(phase).toFloat()
                }
                samples[i] = (wave * env * 0.42f * 32767f).roundToInt().toShort()
                phase += 2.0 * PI * freq / sampleRate
            }

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.write(samples, 0, samples.size)
                track.play()
                kotlinx.coroutines.delay(cue.durationMs.toLong() + 100L)
                track.stop()
            }
            runCatching { track.release() }
        }
    }
}
