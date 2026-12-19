package org.vpilo.babymonitor.network.server.websockets

import io.ktor.websocket.DefaultWebSocketSession
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.repository.DeviceId
import org.vpilo.babymonitor.network.internal.protocol.ClientMessage
import org.vpilo.babymonitor.network.internal.protocol.ServerMessage
import org.vpilo.babymonitor.network.internal.protocol.runWebSocketCatching
import org.vpilo.babymonitor.network.internal.repository.InternalActiveSessionsRepository
import org.vpilo.babymonitor.network.model.repository.PairingStorageRepository
import org.vpilo.babymonitor.network.security.protocol.StreamType
import org.vpilo.babymonitor.network.security.protocol.receiveControlRequestMessage
import org.vpilo.babymonitor.network.security.protocol.receiveServerStateMessage
import org.vpilo.babymonitor.network.security.protocol.sendServerStateMessage
import org.vpilo.babymonitor.network.server.ServerStateDataSource
import org.vpilo.babymonitor.network.server.session.serverSessionHandshake

internal suspend fun DefaultWebSocketSession.controlServerWebSocket(
    serverDeviceId: DeviceId,
    pairingStorageRepository: PairingStorageRepository,
    activeSessionsRepository: InternalActiveSessionsRepository,
    serverStateDataSource: ServerStateDataSource,
) {
    val handshake = serverSessionHandshake(serverDeviceId, pairingStorageRepository, StreamType.CONTROL) ?: return

    activeSessionsRepository.register(handshake.clientId, this)
    try {
        coroutineScope {
            val senderJob =
                launch {
                    runWebSocketCatching(TAG) {
                        serverStateDataSource.state.collect { state ->
                            sendServerStateMessage(state, handshake.cipher)
                        }
                    }
                }

            val readerJob =
                launch {
                    when (val message = receiveControlRequestMessage(handshake.cipher)) {
                        is ClientMessage.LowLightBoost -> dataSource.onServerStateReceived(message.payload)
                    }
                }

            senderJob.invokeOnCompletion { readerJob.cancel() }
            readerJob.invokeOnCompletion { senderJob.cancel() }
        }
    } finally {
        activeSessionsRepository.unregister(handshake.clientId, this)
    }
}

private const val TAG = "NetworkServer-Control"
