package org.vpilo.babymonitor.camera.data

internal expect class CameraInfoDataSource() {
    suspend fun isCameraAvailable(): Boolean
}
