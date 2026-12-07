package org.vpilo.babymonitor.app.approlechoice

import androidx.compose.runtime.Stable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.model.viewmodel.AppViewModel
import org.vpilo.babymonitor.network.model.Constants

@Stable
class AppRoleChoiceScreenViewModel(
    private val appRoleRepository: AppRoleRepository,
) : AppViewModel<AppRoleChoiceScreenAction, AppRoleChoiceScreenState, AppRoleChoiceScreenEffect>(
        TAG = "AppRoleChoiceScreenViewModel",
        initialState = AppRoleChoiceScreenState(),
    ) {
    override fun SubscriptionScope.onSubscribed() {
        vmScope.launch {
            appRoleRepository.chooseRole(AppRole.UNDECIDED)
            appRoleRepository.appRole.subscribe { role ->
                if (role == AppRole.UNDECIDED) return@subscribe
                AppRoleChoiceScreenEffect.RoleChosen(role).sendEffect()
            }
            // When changing role, this ensures that the old role is not re-selected before it has been reset.
            appRoleRepository.lastRole.subscribe { lastRole ->
                if (lastRole == AppRole.UNDECIDED) return@subscribe
                state.copy(disabledRole = lastRole).update()
                delay(Constants.SERVER_STOP_GRACE_PERIOD)
                state.copy(disabledRole = null).update()
            }
        }
    }

    override fun onAction(action: AppRoleChoiceScreenAction) {
        vmScope.launch {
            when (action) {
                is AppRoleChoiceScreenAction.RoleChosen -> {
                    appRoleRepository.chooseRole(action.appRole)
                }
            }
        }
    }
}
