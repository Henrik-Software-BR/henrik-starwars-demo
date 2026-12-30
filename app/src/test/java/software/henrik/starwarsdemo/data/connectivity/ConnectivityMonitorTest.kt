package software.henrik.starwarsdemo.data.connectivity

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import io.mockk.Runs
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.just
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState

class ConnectivityMonitorTest {
    @org.junit.jupiter.api.Test
    fun `connectivity monitor cases run under Robolectric`() {
        val result = JUnitCore.runClasses(RobolectricConnectivityMonitorCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(6, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricConnectivityMonitorCases {

    @Test
    fun `missing active network is offline`() = runBlocking {
        val manager = connectivityManager(activeNetwork = null)

        assertEquals(ConnectivityState.Offline, AndroidConnectivityMonitor(manager).states.first())
    }

    @Test
    fun `missing connectivity manager is unknown`() = runBlocking {
        assertEquals(ConnectivityState.Unknown, AndroidConnectivityMonitor(null).states.first())
    }

    @Test
    fun `validated internet network is online`() = runBlocking {
        val network = mockk<Network>()
        val manager = connectivityManager(
            activeNetwork = network,
            capabilities = capabilities(internet = true, validated = true),
        )

        assertEquals(ConnectivityState.Online, AndroidConnectivityMonitor(manager).states.first())
    }

    @Test
    fun `unvalidated network is unknown`() = runBlocking {
        val network = mockk<Network>()
        val manager = connectivityManager(
            activeNetwork = network,
            capabilities = capabilities(internet = true, validated = false),
        )

        assertEquals(ConnectivityState.Unknown, AndroidConnectivityMonitor(manager).states.first())
    }

    @Test
    fun `connectivity callback reports offline online offline transitions`() = runBlocking {
        val network = mockk<Network>()
        val manager = connectivityManager(activeNetwork = null)
        val callbackSlot = slot<ConnectivityManager.NetworkCallback>()
        every { manager.registerDefaultNetworkCallback(capture(callbackSlot)) } just Runs
        val states = mutableListOf<ConnectivityState>()
        val job = launch(Dispatchers.Unconfined) {
            AndroidConnectivityMonitor(manager).states.take(3).toList(states)
        }

        callbackSlot.captured.onCapabilitiesChanged(
            network,
            capabilities(internet = true, validated = true),
        )
        callbackSlot.captured.onLost(network)
        job.join()

        assertEquals(
            listOf(ConnectivityState.Offline, ConnectivityState.Online, ConnectivityState.Offline),
            states,
        )
    }

    @Test
    fun `detector exception reports unknown`() = runBlocking {
        val manager = connectivityManager(activeNetwork = null)
        every { manager.activeNetwork } throws SecurityException("Connectivity unavailable")

        assertEquals(ConnectivityState.Unknown, AndroidConnectivityMonitor(manager).states.first())
    }

    private fun connectivityManager(
        activeNetwork: Network?,
        capabilities: NetworkCapabilities? = null,
    ): ConnectivityManager {
        val manager = mockk<ConnectivityManager>(relaxed = true)
        every { manager.activeNetwork } returns activeNetwork
        every { manager.getNetworkCapabilities(any()) } returns capabilities
        return manager
    }

    private fun capabilities(internet: Boolean, validated: Boolean): NetworkCapabilities {
        val capabilities = mockk<NetworkCapabilities>()
        every { capabilities.hasCapability(any()) } answers {
            when (firstArg<Int>()) {
                NetworkCapabilities.NET_CAPABILITY_INTERNET -> internet
                NetworkCapabilities.NET_CAPABILITY_VALIDATED -> validated
                else -> false
            }
        }
        return capabilities
    }
}