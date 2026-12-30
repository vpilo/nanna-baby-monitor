package org.vpilo.babymonitor.network.model

import org.vpilo.babymonitor.model.CaptureMode

data class ServerState(
    val captureMode: CaptureMode = CaptureMode.AUDIO_AND_VIDEO,
    val batteryLevel: Int = 100,
    val signalQuality: Int = 100,
    val lowLightBoost: Boolean = false,
    val silenceDetectionThreshold: Int = -1,
    // Properties not used in client network repository:
    val isAvailableOnLocalNetwork: Boolean = false,
    val isAvailableOnRelay: Boolean = false,
) {
    val isAvailable: Boolean
        get() = isAvailableOnLocalNetwork || isAvailableOnRelay
}
