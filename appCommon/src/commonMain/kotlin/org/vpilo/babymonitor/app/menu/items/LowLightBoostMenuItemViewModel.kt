package org.vpilo.babymonitor.app.menu.items

import androidx.compose.runtime.Stable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository
import org.vpilo.babymonitor.network.model.usecase.IsConnectionAvailableFlowUseCase
import org.vpilo.babymonitor.settings.presentation.composables.MenuItemViewModel

@Stable
class LowLightBoostMenuItemViewModel(
    private val cameraInfoRepository: CameraInfoRepository,
    private val appRoleRepository: AppRoleRepository,
    private val networkControlRepository: NetworkControlRepository,
    isConnectionAvailableFlowUseCase: IsConnectionAvailableFlowUseCase,
) : MenuItemViewModel<Boolean>(tag = "LowLightBoostMenuItemViewModel", initialValue = false) {

    override val isAvailable: Flow<Boolean> =
        combine(
            appRoleRepository.appRole,
            isConnectionAvailableFlowUseCase(),
        ) { appRole, isConnected ->
            appRole == AppRole.SERVER || isConnected
        }

    override val value: Flow<Boolean> =
        @OptIn(ExperimentalCoroutinesApi::class)
        appRoleRepository.appRole.flatMapLatest { role ->
            if (role == AppRole.SERVER) {
                cameraInfoRepository.isLowLightBoostEnabled
            } else {
                networkControlRepository.serverStateFlow.map { it.lowLightBoost }
            }
        }

    override suspend fun writeValue(new: Boolean): Boolean {
        if (appRoleRepository.appRole.first() == AppRole.SERVER) {
            cameraInfoRepository.setLowLightBoostEnabled(new)
            return true
        }
        networkControlRepository.setLowLightBoostEnabled(new)
        return false // the server's broadcast updates the switch
    }
}
