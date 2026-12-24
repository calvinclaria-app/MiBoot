package com.example.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo

data class WifiAdbServiceEndpoint(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val isPairingService: Boolean
)

/**
 * User-initiated Android 11+ Wireless Debugging mDNS discovery using official NsdManager.
 * Strictly separates pairing service (_adb-tls-pairing._tcp.) from connect service (_adb-tls-connect._tcp.).
 * Never assumes port 5555, never brute-forces ports, and never reports fake Connected state.
 */
class WifiAdbDiscovery(context: Context) {

    private val nsdManager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var pairingListener: NsdManager.DiscoveryListener? = null
    private var connectListener: NsdManager.DiscoveryListener? = null

    fun startDiscovery(
        onEndpointFound: (WifiAdbServiceEndpoint) -> Unit,
        onError: (String) -> Unit
    ) {
        val manager = nsdManager ?: run {
            onError("Bu cihazda NsdManager (mDNS keşfi) kullanılamıyor.")
            return
        }
        stopDiscovery()

        pairingListener = createListener(isPairing = true, manager = manager, onEndpointFound = onEndpointFound, onError = onError)
        connectListener = createListener(isPairing = false, manager = manager, onEndpointFound = onEndpointFound, onError = onError)

        runCatching {
            manager.discoverServices(SERVICE_PAIRING, NsdManager.PROTOCOL_DNS_SD, pairingListener)
            manager.discoverServices(SERVICE_CONNECT, NsdManager.PROTOCOL_DNS_SD, connectListener)
        }.onFailure { err ->
            onError("mDNS keşfi başlatılamadı: ${err.message}")
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager ?: return
        pairingListener?.let { listener -> runCatching { manager.stopServiceDiscovery(listener) } }
        connectListener?.let { listener -> runCatching { manager.stopServiceDiscovery(listener) } }
        pairingListener = null
        connectListener = null
    }

    private fun createListener(
        isPairing: Boolean,
        manager: NsdManager,
        onEndpointFound: (WifiAdbServiceEndpoint) -> Unit,
        onError: (String) -> Unit
    ): NsdManager.DiscoveryListener {
        return object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) {}
            override fun onServiceLost(service: NsdServiceInfo?) {}
            override fun onDiscoveryStopped(serviceType: String?) {}
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                onError("mDNS başlatma hatası (kod=$errorCode).")
            }
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
            override fun onServiceFound(service: NsdServiceInfo?) {
                if (service == null) return
                runCatching {
                    @Suppress("DEPRECATION")
                    manager.resolveService(
                        service,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo?) {
                                if (serviceInfo == null) return
                                @Suppress("DEPRECATION")
                                val host = serviceInfo.host?.hostAddress ?: return
                                onEndpointFound(
                                    WifiAdbServiceEndpoint(
                                        serviceName = serviceInfo.serviceName ?: "adb",
                                        hostAddress = host,
                                        port = serviceInfo.port,
                                        isPairingService = isPairing
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val SERVICE_PAIRING = "_adb-tls-pairing._tcp."
        const val SERVICE_CONNECT = "_adb-tls-connect._tcp."
    }
}
