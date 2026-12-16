package org.vpilo.babymonitor.app.menu.items

import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.network.model.usecase.IsConnectionAvailableFlowUseCase
import org.vpilo.babymonitor.settings.presentation.composables.BooleanMenuItemViewModel

@Stable
class SilenceDetectionThresholdMenuItemViewModel(
    private val cameraInfoRepository: CameraInfoRepository,
    appRoleRepository: AppRoleRepository,
    isConnectionAvailableFlowUseCase: IsConnectionAvailableFlowUseCase,
) : BooleanMenuItemViewModel(tag = "SilenceDetectionThresholdMenuItemViewModel") {

    override val isAvailable: Flow<Boolean> =
        combine(
            appRoleRepository.appRole,
            isConnectionAvailableFlowUseCase(),
        ) { appRole, isConnected ->
            appRole == AppRole.SERVER || isConnected
        }

    override suspend fun readValue(): Boolean =
        cameraInfoRepository.isLowLightBoostEnabled.value

    override suspend fun writeValue(new: Boolean): Boolean {
        cameraInfoRepository.setLowLightBoostEnabled(new)
        return true
    }
}
