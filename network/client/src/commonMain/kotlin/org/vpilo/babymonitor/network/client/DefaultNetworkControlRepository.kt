package org.vpilo.babymonitor.network.client

import kotlinx.coroutines.flow.Flow
import org.vpilo.babymonitor.network.model.ServerState
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository

internal class DefaultNetworkControlRepository(
    private val networkControlDataSource: NetworkControlDataSource,
) : NetworkControlRepository {
    override val serverStateFlow: Flow<ServerState> = networkControlDataSource.serverState

    override suspend fun setLowLightBoostEnabled(enabled: Boolean) = networkControlDataSource.enableLowLightBoost(enabled)

    override suspend fun setSilenceDetectionThreshold(value: Int) = networkControlDataSource.setSilenceDetectionThreshold(value)
}
