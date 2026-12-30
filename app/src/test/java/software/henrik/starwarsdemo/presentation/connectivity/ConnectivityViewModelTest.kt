package software.henrik.starwarsdemo.presentation.connectivity

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectivityViewModelTest {
    @Test
    fun `offline online transitions are observed without initiating requests`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val monitor = FakeConnectivityMonitor(ConnectivityState.Unknown)
            val viewModel = ConnectivityViewModel(monitor)

            viewModel.state.test {
                assertEquals(ConnectivityState.Unknown, awaitItem())
                monitor.emit(ConnectivityState.Offline)
                assertEquals(ConnectivityState.Offline, awaitItem())
                monitor.emit(ConnectivityState.Online)
                assertEquals(ConnectivityState.Online, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `monitor failure remains unknown rather than online`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val monitor = object : ConnectivityMonitor {
                override val states: Flow<ConnectivityState> = flow {
                    throw IllegalStateException("Connectivity detector failed")
                }
            }
            val viewModel = ConnectivityViewModel(monitor)

            viewModel.state.test {
                assertEquals(ConnectivityState.Unknown, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeConnectivityMonitor(initial: ConnectivityState) : ConnectivityMonitor {
        private val mutableStates = MutableStateFlow(initial)
        override val states: Flow<ConnectivityState> = mutableStates.asStateFlow()

        fun emit(state: ConnectivityState) {
            mutableStates.value = state
        }
    }
}