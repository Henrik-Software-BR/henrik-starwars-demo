package software.henrik.starwarsdemo.presentation.connectivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState

@HiltViewModel
class ConnectivityViewModel @Inject constructor(
    connectivityMonitor: ConnectivityMonitor,
) : ViewModel() {

    private val mutableState = MutableStateFlow<ConnectivityState>(ConnectivityState.Unknown)
    val state: StateFlow<ConnectivityState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            connectivityMonitor.states
                .catch { mutableState.value = ConnectivityState.Unknown }
                .collect { mutableState.value = it }
        }
    }
}