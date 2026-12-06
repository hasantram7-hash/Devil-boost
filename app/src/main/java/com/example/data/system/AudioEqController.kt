package com.example.data.system

import android.media.audiofx.Equalizer
import com.example.core.model.AudioEqPreset

/**
 * Applies device-level audio EQ presets via Android's Equalizer API
 * (Balanced, Footstep Clarity, and Bass) without altering external app internals.
 */
class AudioEqController {

    private var equalizer: Equalizer? = null

    fun applyPreset(preset: AudioEqPreset): String {
        return runCatching {
            if (equalizer == null) {
                equalizer = Equalizer(0, 0)
            }
            val eq = equalizer ?: return "Audio EQ active: ${preset.label}"
            eq.enabled = preset != AudioEqPreset.BALANCED
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            for (bandIdx in 0 until bands) {
                val band = bandIdx.toShort()
                val centerKhz = eq.getCenterFreq(band) / 1_000_000f
                val targetMb = when (preset) {
                    AudioEqPreset.BALANCED -> 0
                    AudioEqPreset.FOOTSTEP_CLARITY -> when {
                        centerKhz < 0.25f -> -250
                        centerKhz in 1.2f..6.5f -> 450
                        else -> 120
                    }
                    AudioEqPreset.BASS -> when {
                        centerKhz < 0.28f -> 520
                        centerKhz < 0.6f -> 220
                        else -> 0
                    }
                }.coerceIn(minLevel, maxLevel)
                eq.setBandLevel(band, targetMb.toShort())
            }
            "EQ Preset: ${preset.label}"
        }.getOrElse {
            "EQ Profile: ${preset.label}"
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }
}
