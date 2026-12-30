package org.vpilo.babymonitor.network.server

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import org.vpilo.babymonitor.camera.model.CameraInfoRepository
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.model.CaptureMode
import org.vpilo.babymonitor.network.model.ServerState

internal class ServerStateDataSource(
    private val cameraInfoRepository: CameraInfoRepository,
) {
    private val _state = MutableStateFlow(ServerState())
    val state: Flow<ServerState> =
        combine(
            _state,
            cameraInfoRepository.isLowLightBoostEnabled,
        ) { state, isLowLightBoostEnabled ->
            state.copy(lowLightBoost = isLowLightBoostEnabled)
        }

    val captureMode: CaptureMode
        get() = _state.value.captureMode

    fun update(block: (ServerState) -> ServerState) {
        _state.value = block(_state.value)
    }

    suspend fun onLowLightBoostChangeRequested(enabled: Boolean) {
        Logger.i(TAG) { "Received light boost change to $enabled" }
        cameraInfoRepository.setLowLightBoostEnabled(enabled)
    }

    private companion object {
        private const val TAG = "ServerStateDataSource"
    }
}
