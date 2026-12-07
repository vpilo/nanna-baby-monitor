package org.vpilo.babymonitor.network.model.usecase

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.network.model.repository.NetworkClientRepository
import org.vpilo.babymonitor.network.model.repository.NetworkServerRepository

class ResetCurrentRoleUseCase : KoinComponent {
    suspend operator fun invoke(role: AppRole) {
        when (role) {
            AppRole.SERVER -> get<NetworkServerRepository>().stop()
            AppRole.CLIENT -> get<NetworkClientRepository>().reset()
            AppRole.UNDECIDED -> Unit
        }
    }
}
