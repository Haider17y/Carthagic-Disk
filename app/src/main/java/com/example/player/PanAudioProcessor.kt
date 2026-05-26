package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
class PanAudioProcessor : AudioProcessor {
    private var inputFormat = AudioFormat.NOT_SET
    private var outputFormat = AudioFormat.NOT_SET
    private var buffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    // 8D settings
    @Volatile
    var is8dEnabled = false
    private var angle = 0.0f
    private val speed = 0.04f // Angular speed for nice panning oscillation

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        inputFormat = inputAudioFormat
        // Force output to 2 channels (stereo) so we can always pan left/right
        outputFormat = AudioFormat(inputAudioFormat.sampleRate, 2, C.ENCODING_PCM_16BIT)
        return outputFormat
    }

    override fun isActive(): Boolean {
        return inputFormat != AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        val remaining = inputBuffer.remaining()
        val inputChannels = inputFormat.channelCount

        // Allocate local buffer to process the PCM bytes
        val outputSize = if (inputChannels == 1) remaining * 2 else remaining
        if (buffer == AudioProcessor.EMPTY_BUFFER || buffer.capacity() < outputSize) {
            buffer = ByteBuffer.allocateDirect(outputSize).order(ByteOrder.nativeOrder())
        } else {
            buffer.clear()
        }

        if (inputChannels == 1) {
            // Mono -> Stereo (panned)
            while (inputBuffer.hasRemaining() && buffer.remaining() >= 4) {
                val sample = inputBuffer.short
                val (leftVol, rightVol) = getPanningVolumes()
                val leftSample = (sample * leftVol).toInt().coerceIn(-32768, 32767).toShort()
                val rightSample = (sample * rightVol).toInt().coerceIn(-32768, 32767).toShort()
                buffer.putShort(leftSample)
                buffer.putShort(rightSample)
            }
        } else if (inputChannels == 2) {
            // Stereo -> Stereo (panned)
            while (inputBuffer.hasRemaining() && buffer.remaining() >= 4) {
                val left = inputBuffer.short
                val right = inputBuffer.short
                val (leftVol, rightVol) = getPanningVolumes()
                val leftSample = (left * leftVol).toInt().coerceIn(-32768, 32767).toShort()
                val rightSample = (right * rightVol).toInt().coerceIn(-32768, 32767).toShort()
                buffer.putShort(leftSample)
                buffer.putShort(rightSample)
            }
        } else {
            // Safe fall-through if channel is weird (e.g. 5.1 surrounds)
            buffer.put(inputBuffer)
        }

        buffer.flip()
        outputBuffer = buffer
    }

    private fun getPanningVolumes(): Pair<Float, Float> {
        if (!is8dEnabled) return Pair(1.0f, 1.0f)
        
        // Compute stereo weights using circular orbit sine/cosine mapping
        val left = 0.55f + 0.45f * sin(angle)
        val right = 0.55f + 0.45f * cos(angle)
        
        // Micro increments (speed scaled to keep circular feeling slow and hypnotic)
        angle += speed
        if (angle > (2.0f * Math.PI.toFloat())) {
            angle -= (2.0f * Math.PI.toFloat())
        }
        return Pair(left, right)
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
        angle = 0.0f
    }

    override fun reset() {
        flush()
        buffer = AudioProcessor.EMPTY_BUFFER
        inputFormat = AudioFormat.NOT_SET
        outputFormat = AudioFormat.NOT_SET
    }
}
