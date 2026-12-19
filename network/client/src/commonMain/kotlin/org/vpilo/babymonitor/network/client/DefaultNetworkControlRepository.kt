package org.vpilo.babymonitor.network.client

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.network.model.ServerState
import org.vpilo.babymonitor.network.model.repository.NetworkControlRepository
import kotlin.coroutines.CoroutineContext

internal class DefaultNetworkControlRepository(
    networkControlDataSource: NetworkControlDataSource,
    cameraInfoRepository: CameraInfoRepository,
    coroutineContext: CoroutineContext,
) : NetworkControlRepository {
    private val coroutineScope = CoroutineScope(coroutineContext)

    override val serverStateFlow: Flow<ServerState> = networkControlDataSource.serverState

    init {
        cameraInfoRepository.isLowLightBoostEnabled
            .onEach { networkControlDataSource.enableLowLightBoost(it) }
            .launchIn(coroutineScope)
    }
}
