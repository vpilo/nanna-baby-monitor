package org.vpilo.babymonitor.app.menu.items

import androidx.compose.runtime.Stable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.camera.model.settings.SilenceDetectionThreshold
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository
import org.vpilo.babymonitor.network.model.usecase.IsConnectionAvailableFlowUseCase
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.presentation.composables.MenuItemViewModel

@Stable
class SilenceDetectionThresholdMenuItemViewModel(
    private val cameraInfoRepository: CameraInfoRepository,
    private val appRoleRepository: AppRoleRepository,
    private val networkControlRepository: NetworkControlRepository,
    isConnectionAvailableFlowUseCase: IsConnectionAvailableFlowUseCase,
) : MenuItemViewModel<Int>(tag = "SilenceDetectionThresholdMenuItemViewModel", initialValue = Setting.SilenceDetectionThreshold.default) {
    override val isAvailable: Flow<Boolean> =
        combine(
            appRoleRepository.appRole,
            isConnectionAvailableFlowUseCase(),
        ) { appRole, isConnected ->
            appRole == AppRole.SERVER || isConnected
        }

    override val value: Flow<Int> =
        @OptIn(ExperimentalCoroutinesApi::class)
        appRoleRepository.appRole.flatMapLatest { role ->
            if (role == AppRole.SERVER) {
                cameraInfoRepository.silenceDetectionThreshold
            } else {
                networkControlRepository.serverStateFlow.map { it.silenceDetectionThreshold }
            }
        }

    override suspend fun writeValue(new: Int): Boolean {
        if (appRoleRepository.appRole.first() == AppRole.SERVER) {
            return cameraInfoRepository.setSilenceDetectionThreshold(new)
        }
        networkControlRepository.setSilenceDetectionThreshold(new)
        return false // the server's broadcast updates the control
    }
}
