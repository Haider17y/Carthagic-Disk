package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class VisualizerAudioProcessor : AudioProcessor {
    private var inputFormat = AudioFormat.NOT_SET
    private var outputFormat = AudioFormat.NOT_SET
    private var buffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    // Historical samples for frequency analysis
    private val historyBuffer = FloatArray(256)
    private var historyIndex = 0
    private var sampleCounter = 0

    // FFT/DFT target frequencies for 16 equal-spaced logarithmic bands
    private val targetFrequencies = floatArrayOf(
        45f, 75f, 110f,      // Sub-bass / Heavy beating
        160f, 250f, 380f,    // Basslines
        550f, 800f, 1150f,   // Low-mids & vocals body
        1600f, 2200f, 3100f, // Mids crispiness
        4200f, 6000f, 8500f, // Treble presence / high melody
        13000f               // Sparkle air
    )

    private var cosTable: Array<FloatArray>? = null
    private var sinTable: Array<FloatArray>? = null
    private val lastMagnitudes = FloatArray(16) { 0.05f }

    interface OnVisualizerDataListener {
        fun onVisualizerUpdate(amplitudes: List<Float>)
    }

    var onVisualizerDataListener: OnVisualizerDataListener? = null

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        inputFormat = inputAudioFormat
        outputFormat = inputAudioFormat // Passive pass-through

        // Precalculate DFT tables of cos and sin for maximum performance and 0% CPU overhead
        val sampleRate = inputAudioFormat.sampleRate.toFloat()
        val cTable = Array(16) { FloatArray(256) }
        val sTable = Array(16) { FloatArray(256) }

        for (band in 0 until 16) {
            val freq = targetFrequencies[band]
            for (n in 0 until 256) {
                val theta = (2.0 * Math.PI * freq * n.toDouble() / sampleRate).toFloat()
                cTable[band][n] = kotlin.math.cos(theta)
                sTable[band][n] = kotlin.math.sin(theta)
            }
        }
        cosTable = cTable
        sinTable = sTable

        return outputFormat
    }

    override fun isActive(): Boolean {
        return inputFormat != AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        // 1. Passive duplicate of ByteBuffer to analyze samples without affecting position/states
        val dup = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        val shortBuffer = dup.asShortBuffer()
        val channels = inputFormat.channelCount

        while (shortBuffer.hasRemaining()) {
            val sampleVal = shortBuffer.get()
            // Skip additional channels for simple standard mono/stereo analysis
            for (c in 1 until channels) {
                if (shortBuffer.hasRemaining()) {
                    shortBuffer.get()
                }
            }
            // Normalize standard 16-bit PCM audio output to float space of -1.0 to 1.0
            historyBuffer[historyIndex] = sampleVal / 32768.125f
            historyIndex = (historyIndex + 1) % 256

            sampleCounter++
            if (sampleCounter >= 380) { // Update every 380 samples (~8.6ms at 44.1kHz, offering superb ultra-highly responsive ~115 FPS)
                sampleCounter = 0
                runDftAnalysis()
            }
        }

        // 2. Standard direct pass-through copy of the buffer bytes
        val remaining = inputBuffer.remaining()
        if (buffer == AudioProcessor.EMPTY_BUFFER || buffer.capacity() < remaining) {
            buffer = ByteBuffer.allocateDirect(remaining).order(ByteOrder.nativeOrder())
        } else {
            buffer.clear()
        }
        buffer.put(inputBuffer)
        buffer.flip()
        outputBuffer = buffer
    }

    private fun runDftAnalysis() {
        val cTable = cosTable ?: return
        val sTable = sinTable ?: return

        // Chronologically extract the last 256 sliding samples starting from circular history tracker
        val localHistory = FloatArray(256)
        val currentIndex = historyIndex
        for (i in 0 until 256) {
            localHistory[i] = historyBuffer[(currentIndex + i) % 256]
        }

        val magnitudes = FloatArray(16)
        for (band in 0 until 16) {
            var real = 0.0f
            var imag = 0.0f
            val cosBand = cTable[band]
            val sinBand = sTable[band]

            for (n in 0 until 256) {
                val sampleValue = localHistory[n]
                real += sampleValue * cosBand[n]
                imag += sampleValue * sinBand[n]
            }

            // Magnitude spectrum of DFT component
            val mag = kotlin.math.sqrt(real * real + imag * imag)

            // Equal Loudness / Pink & Brown noise spectral scaling boost factor for beautiful, dynamic representation
            val freqScaling = when (band) {
                0 -> 0.15f      // Deep Sub-Bass
                1 -> 0.18f      // Sub-Bass thud
                2 -> 0.22f      // Mid-Bass kick
                3 -> 0.28f      // Lower-Mids depth
                4, 5 -> 0.35f   // Vocal and lead synth bodies
                6, 7 -> 0.45f   // Melodic elements midrange highlight
                8, 9 -> 0.60f   // High voice/percussions presence
                10, 11 -> 0.85f // Upper presence sparkle
                12, 13 -> 1.15f // Brilliance air
                else -> 1.50f   // Extreme airy registers
            }

            // Scale raw magnitude to 0.0 to 1.0 range
            val rawScaled = (mag * freqScaling).coerceIn(0.0f, 1.0f)

            // Attack & Decay smoothing for liquid/organic motion (instant impact rise, steady graceful fall)
            val previous = lastMagnitudes[band]
            val smoothFactor = if (rawScaled > previous) 0.50f else 0.15f
            val smoothed = previous + smoothFactor * (rawScaled - previous)
            lastMagnitudes[band] = smoothed
            
            // Add slight aesthetic minimum flutter bounce and set base range bounds
            magnitudes[band] = (smoothed * 0.95f).coerceIn(0.04f, 1.0f)
        }

        onVisualizerDataListener?.onVisualizerUpdate(magnitudes.toList())
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val out = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return out
    }

    override fun isEnded(): Boolean {
        return inputEnded && outputBuffer == AudioProcessor.EMPTY_BUFFER
    }

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
        historyIndex = 0
        sampleCounter = 0
        java.util.Arrays.fill(historyBuffer, 0f)
        java.util.Arrays.fill(lastMagnitudes, 0.05f)
    }

    override fun reset() {
        flush()
        buffer = AudioProcessor.EMPTY_BUFFER
        inputFormat = AudioFormat.NOT_SET
        outputFormat = AudioFormat.NOT_SET
        cosTable = null
        sinTable = null
    }
}
