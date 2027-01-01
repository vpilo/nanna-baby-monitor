package org.vpilo.babymonitor.network.model.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository

class IsConnectionAvailableFlowUseCase(
    private val networkControlRepository: NetworkControlRepository,
) {
    operator fun invoke(): Flow<Boolean> = networkControlRepository.serverStateFlow.map { it.isAvailable }
}
