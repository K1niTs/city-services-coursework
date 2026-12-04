package ru.course.cityservices.ui.screen

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.data.RequestHistorySource
import ru.course.cityservices.model.RequestResponse
import java.io.IOException
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RequestsViewModelTest {
    @After
    fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun `loading displays cached requests and reports refresh error`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = FakeHistory(listOf(request(1)), refreshError = "Update failed")
        val viewModel = RequestsViewModel(source)

        viewModel.load(1)
        assertTrue(viewModel.loading)
        advanceUntilIdle()

        assertFalse(viewModel.loading)
        assertEquals(listOf(1L), viewModel.requests.map { it.id })
        assertEquals("Update failed", viewModel.error)
    }

    @Test
    fun `load failure clears loading and exposes error`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = FakeHistory(emptyList(), failure = IOException("database unavailable"))
        val viewModel = RequestsViewModel(source)

        viewModel.load(1)
        advanceUntilIdle()

        assertFalse(viewModel.loading)
        assertEquals("Не удалось загрузить заявки", viewModel.error)
    }

    @Test
    fun `new session clears cached data and cancels previous load`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = FakeHistory(listOf(request(1)))
        val viewModel = RequestsViewModel(source)
        viewModel.load(1)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.requestsForSession(1).map { it.id })
        assertTrue(viewModel.requestsForSession(2).isEmpty())

        val gate = CompletableDeferred<Unit>()
        source.beforeLoad = { gate.await() }
        viewModel.load(2)
        assertTrue(viewModel.requests.isEmpty())
        runCurrent()
        source.beforeLoad = {}
        source.items = listOf(request(2))
        viewModel.load(2)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(2L), viewModel.requests.map { it.id })
        assertFalse(viewModel.loading)
    }

    private fun request(id: Long) = RequestResponse(
        id, id, 1, "Создана", "Road needs repair", "Main street, 12",
        Instant.parse("2026-01-01T10:00:00Z"),
    )

    private class FakeHistory(
        var items: List<RequestResponse>,
        var refreshError: String? = null,
        var failure: Exception? = null,
    ) : RequestHistorySource {
        var beforeLoad: suspend () -> Unit = {}
        override suspend fun loadLocalRequests(): List<RequestResponse> {
            beforeLoad()
            failure?.let { throw it }
            return items
        }
        override suspend fun refreshRequests(): String? = refreshError
    }
}
