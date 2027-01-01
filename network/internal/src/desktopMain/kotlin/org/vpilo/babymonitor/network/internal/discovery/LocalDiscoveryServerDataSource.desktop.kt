package org.vpilo.babymonitor.network.internal.discovery

import org.vpilo.babymonitor.model.Device
import org.vpilo.babymonitor.network.internal.discovery.ktx.toAttributes
import org.vpilo.babymonitor.network.model.Constants
import javax.jmdns.ServiceInfo
import kotlin.coroutines.CoroutineContext

internal actual class LocalDiscoveryServerDataSource actual constructor(
    coroutineContext: CoroutineContext,
) {
    private var registeredDevice: Device.Server? = null

    private val discoveryService =
        ReliableJmDns(coroutineContext) { replacement ->
            registeredDevice?.let { replacement.registerService(createServiceInfo(it)) }
        }

    actual fun registerService(device: Device.Server) {
        discoveryService.withInstance { dns ->
            dns.registerService(createServiceInfo(device))
            registeredDevice = device
        }
    }

    actual fun unregisterService() {
        discoveryService.withInstance { dns ->
            dns.unregisterAllServices()
            registeredDevice = null
        }
    }

    private fun createServiceInfo(device: Device): ServiceInfo =
        ServiceInfo.create(
            DISCOVERY_DESKTOP_SERVICE_TYPE,
            device.idString,
            Constants.SERVICE_PORT,
            0,
            0,
            device.toAttributes(),
        )
}
