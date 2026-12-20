package com.wheelsofsteel.jukebox.HostHome

import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HostHomeViewModelTest {
    private var ip: String? = "192.168.1.20"
    private val manager = SessionManager(newCode = { "AB3K" })
    private lateinit var viewModel: HostHomeViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = HostHomeViewModel(manager) { ip }
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun idleScreenHasNoCode() {
        assertFalse(viewModel.state.value.isHosting)
    }

    @Test fun startShowsCodeUrlAndShortAddress() {
        viewModel.startJukebox()
        val state = viewModel.state.value
        assertEquals("AB3K", state.roomCode)
        assertEquals("http://192.168.1.20:8080/?code=AB3K", state.joinUrl)
        assertEquals("192.168.1.20:8080", state.joinAddress)
        assertFalse(state.needsNetwork)
    }

    @Test fun noNetworkNeedsGuidanceThenRefreshFindsHotspot() {
        ip = null
        viewModel.startJukebox()
        assertTrue(viewModel.state.value.needsNetwork)
        assertNull(viewModel.state.value.joinUrl)
        ip = "192.168.43.1" // host turned the hotspot on
        viewModel.refreshNetwork()
        assertFalse(viewModel.state.value.needsNetwork)
        assertEquals("192.168.43.1:8080", viewModel.state.value.joinAddress)
    }

    @Test fun endingClearsTheCode() {
        viewModel.startJukebox()
        viewModel.endSession()
        assertFalse(viewModel.state.value.isHosting)
    }
}
