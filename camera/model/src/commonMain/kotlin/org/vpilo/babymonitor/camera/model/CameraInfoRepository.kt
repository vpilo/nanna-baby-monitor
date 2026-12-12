package org.vpilo.babymonitor.camera.model

interface CameraInfoRepository {
    suspend fun isCameraAvailable(): Boolean
}
