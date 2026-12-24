package org.vpilo.babymonitor.camera.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface CameraInfoRepository {
    suspend fun isCameraAvailable(): Boolean

    val isLowLightBoostEnabled: Flow<Boolean>

    suspend fun setLowLightBoostEnabled(enabled: Boolean)
}
