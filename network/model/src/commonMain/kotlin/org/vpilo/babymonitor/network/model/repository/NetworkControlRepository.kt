package org.vpilo.babymonitor.network.model.repository

import kotlinx.coroutines.flow.Flow
import org.vpilo.babymonitor.network.model.ServerState

/**
 * Repository to manage the control connection from the client side.
 */
interface NetworkControlRepository {
    val serverStateFlow: Flow<ServerState>

    suspend fun setLowLightBoostEnabled(enabled: Boolean)

    suspend fun setSilenceDetectionThreshold(value: Int)
}
