package org.vpilo.babymonitor.network.internal.discovery

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.common.Logger
import java.io.IOException
import javax.jmdns.JmDNS
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.seconds

/**
 * Holds a [JmDNS] instance, replacing it whenever JmDNS gives up recovering from a network error.
 *
 * On macOS, multicast sends fail while the Local Network permission is denied or not yet granted, and JmDNS then shuts itself
 * down for good. Replacing the instance lets discovery resume once the permission is granted.
 *
 * [onCreated] is invoked with each successfully created instance, to restore its listeners and services.
 */
internal class ReliableJmDns(
    coroutineContext: CoroutineContext,
    private val onCreated: (JmDNS) -> Unit,
) {
    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob() + Dispatchers.IO)

    private val lock = Any()

    private var current: JmDNS = create()

    private var recreationJob: Job? = null

    /**
     * Runs [block] on the current instance, never concurrently with a replacement.
     */
    fun <T> withInstance(block: (JmDNS) -> T): T = synchronized(lock) { block(current) }

    private fun create(): JmDNS = JmDNS.create().apply { delegate = JmDNS.Delegate { dns, _ -> onUnrecoverable(dns) } }

    private fun onUnrecoverable(dns: JmDNS) {
        synchronized(lock) {
            if (dns !== current || recreationJob?.isActive == true) return
            Logger.w(TAG) { "mDNS is down, recreating it in $RECREATION_DELAY" }
            recreationJob =
                coroutineScope.launch {
                    dns.close()
                    val replacement = createWithRetries()
                    synchronized(lock) {
                        current = replacement
                        onCreated(replacement)
                    }
                    Logger.i(TAG) { "mDNS recreated" }
                }
        }
    }

    private suspend fun createWithRetries(): JmDNS {
        while (true) {
            delay(RECREATION_DELAY)
            try {
                return create()
            } catch (ex: IOException) {
                Logger.w(TAG, ex) { "Failed to recreate mDNS, retrying in $RECREATION_DELAY" }
            }
        }
    }

    private companion object {
        const val TAG = "SelfHealingJmDns"
        val RECREATION_DELAY = 10.seconds
    }
}
