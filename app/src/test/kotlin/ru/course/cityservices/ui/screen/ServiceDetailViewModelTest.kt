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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.domain.RequestSubmissionSource

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceDetailViewModelTest {
    @After fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun `field errors are shown and cleared independently`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = StubSource(RequestSubmissionResult.Invalid("comment", "address"))
        val model = ServiceDetailViewModel(source)
        model.prepare(1)
        model.submit(7)
        advanceUntilIdle()
        assertEquals("comment", model.state.commentError)
        assertEquals("address", model.state.addressError)
        model.changeComment("fixed")
        assertNull(model.state.commentError)
        assertEquals("address", model.state.addressError)
    }

    @Test
    fun `repeated submit while sending calls source once`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = StubSource(RequestSubmissionResult.Created)
        source.release = CompletableDeferred()
        val model = ServiceDetailViewModel(source)
        model.prepare(1)
        model.submit(7)
        model.submit(7)
        runCurrent()
        assertEquals(1, source.calls)
        assertTrue(model.state.sending)
        source.release!!.complete(Unit)
        advanceUntilIdle()
        assertTrue(model.state.created)
        assertFalse(model.state.sending)
    }

    @Test
    fun `old result does not affect a newly opened form`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = StubSource(RequestSubmissionResult.Created)
        source.release = CompletableDeferred()
        val model = ServiceDetailViewModel(source)
        model.prepare(1)
        model.submit(7)
        runCurrent()
        model.prepare(2)
        model.changeComment("new form")
        source.release!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(model.state.created)
        assertEquals("new form", model.state.comment)
    }

    private class StubSource(private val result: RequestSubmissionResult) : RequestSubmissionSource {
        var calls = 0
        var release: CompletableDeferred<Unit>? = null
        override suspend fun submitRequest(serviceId: Long, comment: String, address: String): RequestSubmissionResult {
            calls++
            release?.await()
            return result
        }
    }
}
