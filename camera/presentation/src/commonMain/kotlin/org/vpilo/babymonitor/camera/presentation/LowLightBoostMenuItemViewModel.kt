package org.vpilo.babymonitor.camera.presentation

import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.camera.model.VideoCaptureRepository
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItemViewModel
import org.vpilo.babymonitor.settings.presentation.composables.TypedMenuItemViewModel

class LowLightBoostMenuItemViewModel(
private val cameraInfoRepository: CameraInfoRepository,
) : BooleanMenuItemViewModel(tag = "LowLightBoostMenuItemViewModel") {
    override fun readValue(): Boolean = cameraInfoRepository.isLowLightBoostEnabled()

}
