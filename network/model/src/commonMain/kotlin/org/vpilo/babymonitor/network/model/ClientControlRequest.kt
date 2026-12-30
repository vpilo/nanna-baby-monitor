package org.vpilo.babymonitor.network.model

sealed interface ClientControlRequest {
    data class LowLightBoost(
        val enabled: Boolean,
    ) : ClientControlRequest

    data class SilenceDetectionThreshold(
        val value: Int,
    ) : ClientControlRequest
}
