package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.util.Log

class AudioEffectsController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null

    var isInitialized = false
        private set

    fun initialize(audioSessionId: Int) {
        if (audioSessionId == 0) return
        Log.d("AudioEffectsController", "Initializing with audioSessionId: $audioSessionId")
        try {
            // Equalizer
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }

            // Bass Boost
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = true
            }

            // Virtualizer
            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = true
            }

            // Preset Reverb
            presetReverb = PresetReverb(0, audioSessionId).apply {
                enabled = true
            }

            isInitialized = true
        } catch (e: Exception) {
            Log.e("AudioEffectsController", "Error initializing audio fx: ", e)
            release()
        }
    }

    fun release() {
        try { equalizer?.release() } catch (e: Exception) {}
        try { bassBoost?.release() } catch (e: Exception) {}
        try { virtualizer?.release() } catch (e: Exception) {}
        try { presetReverb?.release() } catch (e: Exception) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        isInitialized = false
    }

    // --- Equalizer APIs ---
    fun getBandCount(): Short = equalizer?.numberOfBands ?: 10

    fun getBandLevelRange(): Pair<Short, Short> {
        val range = equalizer?.bandLevelRange
        return if (range != null && range.size >= 2) {
            Pair(range[0], range[1])
        } else {
            Pair(-1500, 1500) // Default Android millibels range (-15dB to +15dB)
        }
    }

    fun getBandLevel(band: Short): Short {
        return try { equalizer?.getBandLevel(band) ?: 0 } catch (e: Exception) { 0 }
    }

    fun setBandLevel(band: Short, level: Short) {
        try {
            equalizer?.setBandLevel(band, level)
        } catch (e: Exception) {
            Log.e("AudioEffects", "Error setting band level: ", e)
        }
    }

    fun getCenterFreq(band: Short): Int {
        return try { equalizer?.getCenterFreq(band) ?: 0 } catch (e: Exception) { 0 }
    }

    fun applyPreset(presetIndex: Short) {
        try {
            equalizer?.usePreset(presetIndex)
        } catch (e: Exception) {
            Log.e("AudioEffects", "Error applying preset: ", e)
        }
    }

    fun getPresets(): List<String> {
        val list = mutableListOf<String>()
        val count = equalizer?.numberOfPresets ?: 0
        for (i in 0 until count) {
            try {
                list.add(equalizer?.getPresetName(i.toShort()) ?: "Preset $i")
            } catch (e: Exception) {
                list.add("Preset $i")
            }
        }
        if (list.isEmpty()) {
            list.addAll(listOf("Flat", "Bass Boost", "Rock", "Classical", "Pop", "Custom"))
        }
        return list
    }

    // --- Bass Boost APIs ---
    fun setBassBoostStrength(strength: Short) {
        try {
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(strength)
            }
        } catch (e: Exception) {
            Log.e("AudioEffects", "Error setting bass boost: ", e)
        }
    }

    fun getBassBoostStrength(): Short = try { bassBoost?.roundedStrength ?: 0 } catch (e: Exception) { 0 }

    // --- Virtualizer APIs ---
    fun setVirtualizerStrength(strength: Short) {
        try {
            if (virtualizer?.strengthSupported == true) {
                virtualizer?.setStrength(strength)
            }
        } catch (e: Exception) {
            Log.e("AudioEffects", "Error setting virtualizer: ", e)
        }
    }

    fun getVirtualizerStrength(): Short = try { virtualizer?.roundedStrength ?: 0 } catch (e: Exception) { 0 }

    // --- Preset Reverb APIs ---
    fun setReverbPreset(preset: Short) {
        try {
            presetReverb?.preset = preset
        } catch (e: Exception) {
            Log.e("AudioEffects", "Error setting reverb: ", e)
        }
    }

    fun getReverbPreset(): Short = try { presetReverb?.preset ?: 0 } catch (e: Exception) { 0 }
}
