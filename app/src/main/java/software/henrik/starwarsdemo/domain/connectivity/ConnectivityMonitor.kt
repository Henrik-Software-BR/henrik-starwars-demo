package software.henrik.starwarsdemo.domain.connectivity

import kotlinx.coroutines.flow.Flow

interface ConnectivityMonitor {
    val states: Flow<ConnectivityState>
}