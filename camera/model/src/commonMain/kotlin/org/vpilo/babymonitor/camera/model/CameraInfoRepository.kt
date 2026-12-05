package org.vpilo.babymonitor.camera.model

import kotlinx.coroutines.flow.StateFlow

interface CameraInfoRepository {
    suspend fun isCameraAvailable(): Boolean

    val isLowLightBoostEnabled: StateFlow<Boolean>
    suspend fun setLowLightBoostEnabled(enabled: Boolean)
}
