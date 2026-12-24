package org.vpilo.babymonitor.network.client

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.vpilo.babymonitor.network.model.ClientControlRequest
import org.vpilo.babymonitor.network.model.ServerState

internal class NetworkControlDataSource {
    private val collector: MutableStateFlow<ServerState> =
        MutableStateFlow(ServerState())

    val serverState: StateFlow<ServerState> = collector.asStateFlow()

    val outgoingRequestChannel: Channel<ClientControlRequest> =
        Channel(capacity = REQUEST_CHANNEL_CAPACITY, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    internal fun onServerStateReceived(state: ServerState) {
        collector.value =
            collector.value.copy(
                isAvailableOnLocalNetwork = state.isAvailableOnLocalNetwork,
                isAvailableOnRelay = state.isAvailableOnRelay,
                captureMode = state.captureMode,
                batteryLevel = state.batteryLevel,
                signalQuality = state.signalQuality,
                lowLightBoost = state.lowLightBoost,
            )
    }

    internal suspend fun enableLowLightBoost(enabled: Boolean) {
        if (serverState.value.lowLightBoost == enabled) return
        outgoingRequestChannel.send(ClientControlRequest.LowLightBoost(enabled))
    }

    internal fun clear() {
        collector.value = ServerState()
        while (outgoingRequestChannel.tryReceive().isSuccess) {
            // Drain the channel.
        }
    }

    private companion object {
        private const val REQUEST_CHANNEL_CAPACITY = 10
    }
}
