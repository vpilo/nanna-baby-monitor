package org.vpilo.babymonitor.camera.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.camera.model.settings.LowLightBoost
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository
import kotlin.coroutines.CoroutineContext

class DefaultCameraInfoRepository(
    private val settingsRepository: SettingsRepository,
    coroutineContext: CoroutineContext,
) : CameraInfoRepository {
    private val dataSource = CameraInfoDataSource()

    override suspend fun isCameraAvailable(): Boolean = dataSource.isCameraAvailable()

    private val mutableIsLowLightBoostEnabled = MutableStateFlow(Setting.LowLightBoost.default)
    override val isLowLightBoostEnabled: StateFlow<Boolean> = mutableIsLowLightBoostEnabled.asStateFlow()

    override suspend fun setLowLightBoostEnabled(enabled: Boolean) {
        settingsRepository.save(Setting.LowLightBoost, enabled)
    }

    init {
        val scope = CoroutineScope(coroutineContext)

        settingsRepository
            .flowOf(Setting.LowLightBoost)
            .onEach { mutableIsLowLightBoostEnabled.value = it }
            .launchIn(scope)
    }

}
