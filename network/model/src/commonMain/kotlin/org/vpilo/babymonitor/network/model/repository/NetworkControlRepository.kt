package org.vpilo.babymonitor.network.model.repository

import kotlinx.coroutines.flow.Flow
import org.vpilo.babymonitor.model.Device
import org.vpilo.babymonitor.model.repository.ConnectionState
import org.vpilo.babymonitor.network.model.ServerState

/**
 * Repository to manage the control connection from the client side.
 */
interface NetworkControlRepository {
    val serverStateFlow: Flow<ServerState>
}
