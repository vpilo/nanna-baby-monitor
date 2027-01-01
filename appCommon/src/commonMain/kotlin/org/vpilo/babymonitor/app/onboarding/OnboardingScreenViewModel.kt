package org.vpilo.babymonitor.app.onboarding

import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.app.settings.IsFirstRun
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.errorreport.model.ErrorReportingRepository
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.model.repository.DeviceId
import org.vpilo.babymonitor.model.viewmodel.AppViewModel
import org.vpilo.babymonitor.network.model.usecase.IsSessionActiveFlowUseCase
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository
import org.vpilo.babymonitor.settings.model.settings.DeviceId
import org.vpilo.babymonitor.settings.model.settings.DeviceName

@Stable
class OnboardingScreenViewModel(
    private val appRoleRepository: AppRoleRepository,
    private val settingsRepository: SettingsRepository,
    private val errorReportingRepository: ErrorReportingRepository,
    private val isSessionActiveFlowUseCase: IsSessionActiveFlowUseCase,
    private val cameraInfoRepository: CameraInfoRepository,
) : AppViewModel<Unit, OnboardingScreenState, OnboardingScreenEffect>(
        TAG = "OnboardingScreenViewModel",
        initialState = OnboardingScreenState(),
    ) {
    override fun SubscriptionScope.onSubscribed() {
        vmScope.launch {
            combine(
                settingsRepository.flowOf(Setting.IsFirstRun),
                settingsRepository.flowOf(Setting.DeviceId),
                settingsRepository.flowOf(Setting.DeviceName),
                appRoleRepository.appRole,
            ) { isFirstRun, deviceId, deviceName, role ->
                state.copy(isFirstRun = isFirstRun).update()
                // Ensure that the device has a unique ID and a name, as it's required for the server to be discoverable by clients.
                deviceId.ifBlank {
                    settingsRepository.save(Setting.DeviceId, DeviceId.random().toString())
                }
                // The setting validates its value and will make a new name.
                deviceName.ifBlank {
                    settingsRepository.save(Setting.DeviceName, " ")
                }
                if (isFirstRun) {
                    settingsRepository.save(Setting.IsFirstRun, false)
                } else {
                    // When your phone gets maimed, or more rarely when your pc's camera is disconnected, and we suddenly see no camera,
                    // send to the role selection screen.
                    if (role == AppRole.SERVER) {
                        val hasCamera = cameraInfoRepository.isCameraAvailable()
                        if (!hasCamera) {
                            OnboardingScreenEffect.RoleSelected(AppRole.UNDECIDED).sendEffect()
                            return@combine
                        }
                    }
                    // Onboarding is not present yet, so just set the role anyway to trigger navigation.
                    OnboardingScreenEffect.RoleSelected(role).sendEffect()
                }
            }.collect()
        }

        errorReportingRepository.startNewSession()
        vmScope.launch {
            isSessionActiveFlowUseCase().collect {
                errorReportingRepository.markSessionActive(it)
            }
        }
    }
}
