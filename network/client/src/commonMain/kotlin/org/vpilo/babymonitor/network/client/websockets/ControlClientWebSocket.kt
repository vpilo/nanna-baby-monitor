package org.vpilo.babymonitor.network.client.websockets

import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.Device
import org.vpilo.babymonitor.model.repository.DeviceId
import org.vpilo.babymonitor.network.client.NetworkControlDataSource
import org.vpilo.babymonitor.network.client.session.clientSessionHandshake
import org.vpilo.babymonitor.network.internal.protocol.ServerMessage
import org.vpilo.babymonitor.network.internal.repository.InternalActiveSessionsRepository
import org.vpilo.babymonitor.network.model.repository.PairingStorageRepository
import org.vpilo.babymonitor.network.security.protocol.StreamType
import org.vpilo.babymonitor.network.security.protocol.receiveServerStateMessage
import org.vpilo.babymonitor.network.security.protocol.sendControlRequestMessage

private const val TAG = "ControlClientWebSocket"

internal suspend fun DefaultClientWebSocketSession.controlClientWebSocket(
    localDevice: Device.Client,
    serverDeviceId: DeviceId,
    dataSource: NetworkControlDataSource,
    pairingStorageRepository: PairingStorageRepository,
    activeSessionsRepository: InternalActiveSessionsRepository,
    onConnected: () -> Unit,
) {
    val pairedDevice = pairingStorageRepository.find(serverDeviceId)
    val cipher = clientSessionHandshake(localDevice.id, serverDeviceId, pairedDevice, StreamType.CONTROL) ?: return

    activeSessionsRepository.register(serverDeviceId, this)

    dataSource.clear()
    val senderJob =
        launch {
            dataSource.outgoingRequestChannel.receiveAsFlow().collect {
                Logger.i(TAG) { "Sending command: $it" }
                sendControlRequestMessage(payload = it, cipher = cipher)
            }
        }

    try {
        onConnected()
        while (true) {
            when (val message = receiveServerStateMessage(cipher)) {
                is ServerMessage.State -> dataSource.onServerStateReceived(message.payload)
            }
        }
    } finally {
        dataSource.clear()
        senderJob.cancel()
        activeSessionsRepository.unregister(serverDeviceId, this)
    }
}
