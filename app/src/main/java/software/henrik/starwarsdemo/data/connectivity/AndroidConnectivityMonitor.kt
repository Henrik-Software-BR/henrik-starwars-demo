package software.henrik.starwarsdemo.data.connectivity

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState

class AndroidConnectivityMonitor(
    private val connectivityManager: ConnectivityManager?,
) : ConnectivityMonitor {

    override val states: Flow<ConnectivityState> = callbackFlow {
        val manager = connectivityManager
        if (manager == null) {
            trySend(ConnectivityState.Unknown)
            awaitClose {}
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(ConnectivityState.Unknown)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.toConnectivityState())
            }

            override fun onLost(network: Network) {
                trySend(manager.currentConnectivityState())
            }
        }

        try {
            manager.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
            trySend(ConnectivityState.Unknown)
            awaitClose {}
            return@callbackFlow
        }

        trySend(manager.currentConnectivityState())
        awaitClose {
            try {
                manager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()

    private fun ConnectivityManager.currentConnectivityState(): ConnectivityState = try {
        val network = activeNetwork ?: return ConnectivityState.Offline
        val capabilities = getNetworkCapabilities(network) ?: return ConnectivityState.Unknown
        capabilities.toConnectivityState()
    } catch (_: Exception) {
        ConnectivityState.Unknown
    }

    private fun NetworkCapabilities.toConnectivityState(): ConnectivityState = when {
        !hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ConnectivityState.Offline
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> ConnectivityState.Online
        else -> ConnectivityState.Unknown
    }
}