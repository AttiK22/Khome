package com.kiptv.home.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class NetworkKind { WIFI, WIRED, OFFLINE }

/**
 * How the TV is connected, for the icon in the top bar. Told by the system when it changes
 * (a callback, registered only while the Home is on screen): nothing is polled.
 */
class NetworkStatus(context: Context) {
    private val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val state = MutableStateFlow(read())
    val kind: StateFlow<NetworkKind> = state
    private var listening = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { state.value = read() }
        override fun onLost(network: Network) { state.value = read() }
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { state.value = read() }
    }

    fun onShown() {
        state.value = read()
        if (!listening) {
            listening = runCatching { manager.registerDefaultNetworkCallback(callback) }.isSuccess
        }
    }

    fun onHidden() {
        if (listening) {
            listening = false
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
    }

    private fun read(): NetworkKind = try {
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
        when {
            capabilities == null -> NetworkKind.OFFLINE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.WIRED
            else -> NetworkKind.WIFI
        }
    } catch (_: Exception) {
        NetworkKind.OFFLINE
    }
}
