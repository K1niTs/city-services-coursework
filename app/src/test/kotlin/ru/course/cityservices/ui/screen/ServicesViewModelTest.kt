package ru.course.cityservices.ui.screen

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.data.CatalogRepository
import ru.course.cityservices.model.ServiceResponse
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ServicesViewModelTest {
    @After
    fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun `successful load exposes catalog and clears loading`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val service = ServiceResponse(1L, "Lighting", "Broken lamp", "Yard")
        val catalog = FakeCatalog(listOf(service))
        val viewModel = ServicesViewModel(catalog)

        viewModel.load()
        assertTrue(viewModel.state.loading)
        advanceUntilIdle()

        assertFalse(viewModel.state.loading)
        assertEquals(listOf(service), viewModel.state.services)
        assertNull(viewModel.state.error)
    }

    @Test
    fun `failed load exposes an error and allows retry`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val catalog = FakeCatalog(emptyList(), fail = true)
        val viewModel = ServicesViewModel(catalog)

        viewModel.load()
        advanceUntilIdle()
        assertFalse(viewModel.state.loading)
        assertEquals("Не удалось загрузить каталог услуг", viewModel.state.error)

        catalog.fail = false
        viewModel.load()
        advanceUntilIdle()
        assertNull(viewModel.state.error)
        assertEquals(2, catalog.calls)
    }

    private class FakeCatalog(
        private val services: List<ServiceResponse>,
        var fail: Boolean = false,
    ) : CatalogRepository {
        var calls = 0
        override suspend fun loadServices(): List<ServiceResponse> {
            calls++
            if (fail) throw IOException("unavailable")
            return services
        }
        override fun recordServiceOpened(serviceId: Long) = Unit
    }
}
