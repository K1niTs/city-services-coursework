package ru.course.cityservices.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.model.ServiceItem

@OptIn(ExperimentalCoroutinesApi::class)
class AppNavigationViewModelTest {
    @After
    fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun `selected service remains available until leaving detail`() {
        val navigation = AppNavigationViewModel()
        val service = ServiceItem(1, "Lighting", "Broken lamp", "Yard")
        navigation.openService(service)
        assertEquals("service", navigation.screen)
        assertEquals(service, navigation.selectedService)
        navigation.leaveService("requests")
        assertEquals("requests", navigation.screen)
        assertNull(navigation.selectedService)
    }

    @Test
    fun `logout remains pending until session is cleared`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val navigation = AppNavigationViewModel()
        navigation.screen = "services"
        var calls = 0
        navigation.logout { calls++; gate.await() }
        runCurrent()
        navigation.logout { calls++ }
        assertTrue(navigation.logoutInProgress)
        assertEquals("splash", navigation.screen)
        assertEquals(1, calls)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(navigation.logoutInProgress)
        assertEquals("login", navigation.screen)
    }

    @Test
    fun `failed logout returns to services with error`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val navigation = AppNavigationViewModel()
        navigation.logout { error("storage unavailable") }
        advanceUntilIdle()
        assertFalse(navigation.logoutInProgress)
        assertEquals("services", navigation.screen)
        assertEquals("Не удалось завершить сеанс", navigation.logoutError)
    }

    @Test
    fun `refresh starts once and stops with lifecycle`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val navigation = AppNavigationViewModel()
        var refreshes = 0
        navigation.startRefreshing { refreshes++ }
        navigation.startRefreshing { refreshes++ }
        runCurrent()

        advanceTimeBy(30_000)
        runCurrent()
        assertEquals(1, refreshes)

        navigation.stopRefreshing()
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(1, refreshes)
    }
}
