package com.example.fixlag.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkTransport {
    NONE,
    WIFI,
    CELLULAR,
    ETHERNET,
    OTHER
}

data class NetworkChangeEvent(
    val transport: NetworkTransport,
    val isConnected: Boolean,
    val changedTransport: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Battery-friendly ConnectivityManager.NetworkCallback watcher that detects
 * Wi-Fi <-> Mobile Data handoffs and connectivity loss/recovery with zero polling.
 */
class NetworkConnectivityWatcher(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _networkState = MutableStateFlow(readCurrentState(changedTransport = false))
    val networkState: StateFlow<NetworkChangeEvent> = _networkState.asStateFlow()

    private var lastTransport: NetworkTransport = _networkState.value.transport
    private var isRegistered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            publishCurrent()
        }

        override fun onLost(network: Network) {
            val next = NetworkChangeEvent(
                transport = NetworkTransport.NONE,
                isConnected = false,
                changedTransport = lastTransport != NetworkTransport.NONE
            )
            lastTransport = NetworkTransport.NONE
            _networkState.value = next
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            publishCurrent()
        }
    }

    fun start() {
        if (isRegistered) return
        val cm = connectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            isRegistered = true
        }
    }

    fun stop() {
        if (!isRegistered) return
        val cm = connectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(callback) }
        isRegistered = false
    }

    private fun publishCurrent() {
        val current = readCurrentState(changedTransport = false)
        val changed = current.transport != lastTransport
        lastTransport = current.transport
        _networkState.value = current.copy(changedTransport = changed)
    }

    private fun readCurrentState(changedTransport: Boolean): NetworkChangeEvent {
        val cm = connectivityManager
            ?: return NetworkChangeEvent(NetworkTransport.NONE, isConnected = false, changedTransport = false)
        val active = cm.activeNetwork
            ?: return NetworkChangeEvent(NetworkTransport.NONE, isConnected = false, changedTransport = changedTransport)
        val caps = cm.getNetworkCapabilities(active)
            ?: return NetworkChangeEvent(NetworkTransport.NONE, isConnected = false, changedTransport = changedTransport)

        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            else -> NetworkTransport.OTHER
        }
        val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        return NetworkChangeEvent(
            transport = transport,
            isConnected = connected,
            changedTransport = changedTransport
        )
    }
}
