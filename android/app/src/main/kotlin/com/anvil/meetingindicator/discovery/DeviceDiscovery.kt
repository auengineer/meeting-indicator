package com.anvil.meetingindicator.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.anvil.meetingindicator.model.DiscoveredDevice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Browses the LAN for `_anvil-meeting._tcp` mDNS records and emits each
 * resolved device through a Flow. Resolution failures are silent — the
 * scan keeps running until cancelled (the caller is responsible for the
 * timeout). Exposed as an event stream rather than a single result so the
 * caller can show "found 1, looking for more…" if multiple devices appear.
 */
class DeviceDiscovery(private val appContext: Context) {

    fun discover(): Flow<ScanEvent> = callbackFlow {
        val nsdManager = appContext.getSystemService(NsdManager::class.java)
        if (nsdManager == null) {
            trySend(ScanEvent.Error("NsdManager unavailable on this device"))
            close()
            return@callbackFlow
        }

        val resolveListener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                // Silent — another resolve may succeed for the same name later.
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                val host = serviceInfo.host?.hostAddress ?: return
                trySend(
                    ScanEvent.Resolved(
                        DiscoveredDevice(
                            name = serviceInfo.serviceName ?: "anvil-meeting",
                            host = host,
                            port = serviceInfo.port.takeIf { it > 0 } ?: 80,
                        ),
                    ),
                )
            }
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onServiceLost(service: NsdServiceInfo) {}

            override fun onServiceFound(service: NsdServiceInfo) {
                // resolveService is deprecated in API 34 but still works on
                // all supported versions. The replacement
                // (registerServiceInfoCallback) is API 34+ only — keeping
                // the deprecated path covers min SDK 26..35 with one code
                // branch. Single-resolve is sufficient for our 1-device LAN;
                // parallel resolves throw, which we swallow.
                try {
                    @Suppress("DEPRECATION")
                    nsdManager.resolveService(service, resolveListener)
                } catch (_: IllegalArgumentException) {
                    // Another resolve in flight — skip this one; it'll be
                    // re-found if it's still on the network.
                }
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                trySend(ScanEvent.Error("mDNS browse failed (code $errorCode)"))
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }

        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            trySend(ScanEvent.Error(e.message ?: "discoverServices failed"))
            close()
            return@callbackFlow
        }

        awaitClose {
            try {
                nsdManager.stopServiceDiscovery(discoveryListener)
            } catch (_: Exception) {
                // already stopped
            }
        }
    }

    companion object {
        private const val SERVICE_TYPE = "_anvil-meeting._tcp"
    }
}

sealed interface ScanEvent {
    data class Resolved(val device: DiscoveredDevice) : ScanEvent
    data class Error(val message: String) : ScanEvent
}
