package org.vpilo.babymonitor.camera.model

import kotlinx.coroutines.flow.Flow

interface CameraInfoRepository {
    suspend fun isCameraAvailable(): Boolean

    val isLowLightBoostEnabled: Flow<Boolean>

    suspend fun setLowLightBoostEnabled(enabled: Boolean)

    val silenceDetectionThreshold: Flow<Int>

    suspend fun setSilenceDetectionThreshold(value: Int): Boolean
}
