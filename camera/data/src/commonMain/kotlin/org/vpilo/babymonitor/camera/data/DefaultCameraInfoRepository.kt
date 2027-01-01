package org.vpilo.babymonitor.camera.data

import org.vpilo.babymonitor.camera.model.CameraInfoRepository

class DefaultCameraInfoRepository : CameraInfoRepository {
    private val dataSource = CameraInfoDataSource()

    override suspend fun isCameraAvailable(): Boolean = dataSource.isCameraAvailable()
}
