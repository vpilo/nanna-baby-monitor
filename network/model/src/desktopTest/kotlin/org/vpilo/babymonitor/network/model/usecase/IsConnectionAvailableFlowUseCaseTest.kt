package org.vpilo.babymonitor.network.model.usecase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.vpilo.babymonitor.network.model.ServerState
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class IsConnectionAvailableFlowUseCaseTest {
    @Test
    fun availabilityFollowsTheServerState() =
        runTest {
            val states = MutableStateFlow(ServerState())
            val control =
                object : NetworkControlRepository {
                    override val serverStateFlow = states

                    override suspend fun setLowLightBoostEnabled(enabled: Boolean) = Unit

                    override suspend fun setSilenceDetectionThreshold(value: Int) = Unit
                }
            val available = IsConnectionAvailableFlowUseCase(control)()
            for ((state, expected) in listOf(
                ServerState() to false,
                ServerState(isAvailableOnLocalNetwork = true) to true,
                ServerState(isAvailableOnRelay = true) to true,
                ServerState(isAvailableOnLocalNetwork = true, isAvailableOnRelay = true) to true,
            )) {
                states.value = state
                assertEquals(expected, available.first())
            }
        }
}
