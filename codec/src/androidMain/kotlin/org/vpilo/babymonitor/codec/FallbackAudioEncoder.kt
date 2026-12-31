package org.vpilo.babymonitor.codec

import io.github.jaredmdobson.concentus.OpusApplication
import io.github.jaredmdobson.concentus.OpusEncoder
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.AudioFrameFlow
import org.vpilo.babymonitor.model.EncodedAudioStreamChunk
import org.vpilo.babymonitor.model.MediaFormats
import org.vpilo.babymonitor.model.MutableStreamingAudioFlow

/**
 * Encodes audio to Opus in software, for devices without a platform Opus encoder.
 *
 * Android only includes one since Android 10 (API 29). Android 8.0, 8.1 and 9 (API 26 to 28) need this fallback, unless the
 * manufacturer added its own encoder. It can be removed once `minSdk` is 29 or higher.
 */
internal class FallbackAudioEncoder(
    private val input: AudioFrameFlow,
    private val output: MutableStreamingAudioFlow,
) {
    private val encoder =
        OpusEncoder(
            MediaFormats.Audio.SAMPLE_RATE,
            MediaFormats.Audio.CHANNELS,
            OpusApplication.OPUS_APPLICATION_VOIP,
        ).apply {
            bitrate = MediaFormats.Audio.BIT_RATE
        }

    // Opus only accepts whole frames, while captured chunks can have any size.
    private val frame = ByteArray(FRAME_SIZE_BYTES)
    private var frameFill = 0

    private val packet = ByteArray(MAX_PACKET_SIZE_BYTES)

    /**
     * Encodes until cancelled.
     */
    suspend fun encode() {
        Logger.d(TAG) { "Audio encoder started" }
        input.collect(::encodeAudioChunk)
    }

    private fun encodeAudioChunk(pcmData: ByteArray) {
        var offset = 0
        while (offset < pcmData.size) {
            val size = minOf(pcmData.size - offset, frame.size - frameFill)
            pcmData.copyInto(frame, frameFill, offset, offset + size)
            offset += size
            frameFill += size

            if (frameFill == frame.size) {
                encodeFrame()
                frameFill = 0
            }
        }
    }

    private fun encodeFrame() {
        val packetSize = encoder.encode(frame, 0, SAMPLES_PER_FRAME, packet, 0, packet.size)
        output.tryEmit(EncodedAudioStreamChunk(data = packet.copyOf(packetSize)))
    }

    private companion object {
        private const val TAG = "FallbackAudioEncoder"

        private const val SAMPLES_PER_FRAME = MediaFormats.Audio.SAMPLE_RATE / 1_000 * MediaFormats.Audio.FRAME_DURATION_MS
        private const val FRAME_SIZE_BYTES =
            SAMPLES_PER_FRAME * MediaFormats.Audio.CHANNELS * MediaFormats.Audio.SAMPLE_SIZE_BITS / 8

        /** Largest size of a single-frame Opus packet: a TOC byte plus 1275 bytes of data. */
        private const val MAX_PACKET_SIZE_BYTES = 1_276
    }
}
