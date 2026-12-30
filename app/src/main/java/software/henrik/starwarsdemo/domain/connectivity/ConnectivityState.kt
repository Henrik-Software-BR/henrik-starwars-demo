package software.henrik.starwarsdemo.domain.connectivity

sealed interface ConnectivityState {
    data object Unknown : ConnectivityState
    data object Online : ConnectivityState
    data object Offline : ConnectivityState
}