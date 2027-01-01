package org.vpilo.babymonitor.network.internal.discovery

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.vpilo.babymonitor.model.Device
import org.vpilo.babymonitor.model.repository.DeviceId
import kotlin.coroutines.CoroutineContext

internal actual class LocalDiscoveryDataSource actual constructor(
    private val coroutineContext: CoroutineContext,
) {
    private var listener: DesktopDiscoveryListener? = null

    private val discoveryService =
        ReliableJmDns(coroutineContext) { dns ->
            listener?.let { dns.addServiceListener(DISCOVERY_DESKTOP_SERVICE_TYPE, it) }
        }

    actual fun startDiscovery(
        device: Device,
        discoveredDevices: MutableStateFlow<Map<DeviceId, Device>>,
    ) {
        discoveryService.withInstance { dns ->
            check(listener == null) { "Discovery already started" }
            discoveredDevices.update { emptyMap() }
            val newListener = DesktopDiscoveryListener(coroutineContext, device.id, discoveredDevices)
            listener = newListener
            dns.addServiceListener(DISCOVERY_DESKTOP_SERVICE_TYPE, newListener)
        }
    }

    actual fun stopDiscovery() {
        discoveryService.withInstance { dns ->
            val currentListener = checkNotNull(listener) { "Discovery not started" }
            dns.removeServiceListener(DISCOVERY_DESKTOP_SERVICE_TYPE, currentListener)
            currentListener.release()
            listener = null
        }
    }

    companion object {
        const val TAG = "LocalDiscoveryDataSource"
    }
}
