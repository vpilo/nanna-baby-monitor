package org.vpilo.babymonitor.codec

import android.media.MediaCodec
import android.media.MediaFormat
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.AudioFrameFlow
import org.vpilo.babymonitor.model.EncodedAudioStreamChunk
import org.vpilo.babymonitor.model.MediaFormats
import org.vpilo.babymonitor.model.MutableStreamingAudioFlow
import java.nio.ByteBuffer

/**
 * Encodes audio to Opus with the platform's [MediaCodec].
 */
@Suppress("LoopWithTooManyJumpStatements")
internal class MediaCodecAudioEncoder(
    private val input: AudioFrameFlow,
    private val output: MutableStreamingAudioFlow,
) {
    private var presentationTimeUs = 0L

    /**
     * Encodes until cancelled. Throws if the device has no usable Opus encoder, or if the encoder fails.
     */
    suspend fun encode() {
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS)
        try {
            codec.startEncoding()
            Logger.d(TAG) { "Audio encoder started" }
            input.collect { pcmChunk -> encodeAudioChunk(codec, pcmChunk) }
        } finally {
            releaseCodec(codec)
        }
    }

    private fun MediaCodec.startEncoding() {
        val format =
            MediaFormat
                .createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_OPUS,
                    MediaFormats.Audio.SAMPLE_RATE,
                    MediaFormats.Audio.CHANNELS,
                ).apply {
                    setInteger(MediaFormat.KEY_BIT_RATE, MediaFormats.Audio.BIT_RATE)
                }
        configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        start()
    }

    private fun encodeAudioChunk(
        codec: MediaCodec,
        pcmData: ByteArray,
    ) {
        val bytesPerSample = MediaFormats.Audio.SAMPLE_SIZE_BITS / 8 * MediaFormats.Audio.CHANNELS
        var offset = 0
        while (offset < pcmData.size) {
            val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
            if (inputIndex < 0) break

            val inputBuffer = codec.getInputBuffer(inputIndex) ?: break
            inputBuffer.clear()
            val size = minOf(pcmData.size - offset, inputBuffer.remaining())
            inputBuffer.put(pcmData, offset, size)

            codec.queueInputBuffer(inputIndex, 0, size, presentationTimeUs, 0)

            // Advance PTS by the duration of the samples queued
            val samplesQueued = size / bytesPerSample
            presentationTimeUs += samplesQueued * 1_000_000L / MediaFormats.Audio.SAMPLE_RATE

            offset += size
        }

        drainEncoder(codec)
    }

    private fun drainEncoder(codec: MediaCodec) {
        val bufferInfo = MediaCodec.BufferInfo()
        while (true) {
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
            if (outputIndex < 0) break

            val outputBuffer: ByteBuffer =
                codec.getOutputBuffer(outputIndex) ?: run {
                    codec.releaseOutputBuffer(outputIndex, false)
                    continue
                }

            if (bufferInfo.size > 0) {
                val data = ByteArray(bufferInfo.size)
                outputBuffer.position(bufferInfo.offset)
                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                outputBuffer.get(data)

                output.tryEmit(
                    EncodedAudioStreamChunk(data = data),
                )
            }

            codec.releaseOutputBuffer(outputIndex, false)
        }
    }

    private fun releaseCodec(codec: MediaCodec) {
        try {
            codec.stop()
        } catch (ex: IllegalStateException) {
            Logger.w(TAG, ex) { "Error stopping codec" }
        } finally {
            codec.release()
        }
    }

    private companion object {
        private const val TAG = "MediaCodecAudioEncoder"

        private const val CODEC_TIMEOUT_US = 10_000L
    }
}
