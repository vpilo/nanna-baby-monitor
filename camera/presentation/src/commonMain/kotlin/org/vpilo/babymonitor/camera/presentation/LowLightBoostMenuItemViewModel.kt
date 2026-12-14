package org.vpilo.babymonitor.camera.presentation

import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItemViewModel

class LowLightBoostMenuItemViewModel(
private val cameraInfoRepository: CameraInfoRepository,
) : BooleanMenuItemViewModel(tag = "LowLightBoostMenuItemViewModel") {
    override suspend fun readValue(): Boolean =
        cameraInfoRepository.isLowLightBoostEnabled.value

    override suspend fun writeValue(new: Boolean): Boolean {
        cameraInfoRepository.setLowLightBoostEnabled(new)
        return true
    }
}
