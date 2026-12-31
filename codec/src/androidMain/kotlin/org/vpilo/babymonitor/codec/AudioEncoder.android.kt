package org.vpilo.babymonitor.codec

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.AudioFrameFlow
import org.vpilo.babymonitor.model.MutableStreamingAudioFlow
import kotlin.coroutines.CoroutineContext

actual class AudioEncoder actual constructor(
    private val input: AudioFrameFlow,
    private val output: MutableStreamingAudioFlow,
    coroutineContext: CoroutineContext,
) {
    private val coroutineScope = CoroutineScope(coroutineContext)

    private var audioEncodeJob: Job? = null

    actual fun start() {
        if (audioEncodeJob?.isActive == true) return

        audioEncodeJob =
            coroutineScope.launch {
                encodeOrLogFailure("Platform") { MediaCodecAudioEncoder(input, output).encode() }
                encodeOrLogFailure("Fallback") { FallbackAudioEncoder(input, output).encode() }
            }
    }

    actual fun stop() {
        audioEncodeJob?.cancel()
        audioEncodeJob = null
    }

    /**
     * Runs [encode], which only returns by throwing, and logs any failure except cancellation instead of crashing the app.
     */
    private suspend fun encodeOrLogFailure(
        name: String,
        encode: suspend () -> Unit,
    ) {
        try {
            encode()
        } catch (ex: CancellationException) {
            throw ex
        } catch (
            @Suppress("TooGenericExceptionCaught") ex: Exception,
        ) {
            Logger.e(TAG, ex) { "$name audio encoder failed" }
        }
    }

    private companion object {
        private const val TAG = "AudioEncoder"
    }
}
