package org.vpilo.babymonitor.camera.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.camera.model.VideoCaptureRepository
import org.vpilo.babymonitor.camera.model.settings.CameraResolution
import org.vpilo.babymonitor.model.OpaqueVideoStream
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository
import kotlin.coroutines.CoroutineContext

class CameraVideoCaptureRepository(
    settingsRepository: SettingsRepository,
    cameraInfoRepository: CameraInfoRepository,
    coroutineContext: CoroutineContext,
) : VideoCaptureRepository {
    private val dataSource: VideoCaptureDataSource = VideoCaptureDataSource()

    override val videoStream: OpaqueVideoStream = dataSource.videoStream

    init {
        val scope = CoroutineScope(coroutineContext)

        settingsRepository
            .flowOf(Setting.CameraResolution)
            .onEach { dataSource.setResolution(it) }
            .launchIn(scope)

        cameraInfoRepository.isLowLightBoostEnabled
            .onEach { dataSource.setLowLightBoostEnabled(it) }
            .launchIn(scope)
    }
}
