package org.vpilo.babymonitor.camera.data

import com.github.sarxos.webcam.Webcam
import org.vpilo.babymonitor.camera.data.ktx.getWebcamOrNull
import org.vpilo.babymonitor.common.Logger

internal actual class CameraInfoDataSource(
    webcamGetter: () -> Webcam?,
) {
    actual constructor() : this(::getWebcamOrNull)

    private val webcam: Webcam? = webcamGetter()

    actual suspend fun isCameraAvailable(): Boolean =
        (webcam != null)
            .also {
                Logger.i(TAG) { "Camera is ${if (it) "available" else "unavailable"}" }
            }

    private companion object {
        private const val TAG = "CameraInfoDataSource"
    }
}
