package org.vpilo.babymonitor.app.rolereset

import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.model.viewmodel.AppViewModel
import org.vpilo.babymonitor.network.model.usecase.ResetCurrentRoleUseCase
import kotlin.coroutines.CoroutineContext

@Stable
class RoleResetScreenViewModel(
    private val appRoleRepository: AppRoleRepository,
    private val resetCurrentRoleUseCase: ResetCurrentRoleUseCase,
    private val appCoroutineContext: CoroutineContext,
) : AppViewModel<Unit, Unit, RoleResetScreenEffect>(
        TAG = "RoleResetScreenViewModel",
        initialState = Unit,
    ) {
    override fun SubscriptionScope.onSubscribed() {
        vmScope.launch {
            val role = appRoleRepository.appRole.first()
            appRoleRepository.chooseRole(AppRole.UNDECIDED)

            CoroutineScope(appCoroutineContext).launch {
                resetCurrentRoleUseCase(role)
                Logger.d(TAG) { "Stopped role $role" }
            }
            RoleResetScreenEffect.Reset.sendEffect()
        }
    }
}
