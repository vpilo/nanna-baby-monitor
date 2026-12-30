package org.vpilo.babymonitor.camera.data

import kotlinx.coroutines.flow.Flow
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository

class DefaultCameraInfoRepository(
    private val settingsRepository: SettingsRepository,
) : CameraInfoRepository {
    private val dataSource = CameraInfoDataSource()

    override suspend fun isCameraAvailable(): Boolean = dataSource.isCameraAvailable()

    override val isLowLightBoostEnabled: Flow<Boolean> = settingsRepository.flowOf(Setting.LowLightBoost)

    override suspend fun setLowLightBoostEnabled(enabled: Boolean) {
        settingsRepository.save(Setting.LowLightBoost, enabled)
    }
}
