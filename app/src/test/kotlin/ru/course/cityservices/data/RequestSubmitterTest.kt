package ru.course.cityservices.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.AuthResponse
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.RequestDao
import ru.course.cityservices.storage.RequestEntity
import java.io.IOException
import kotlin.time.Instant

class RequestSubmitterTest {
    private val time = Instant.parse("2026-01-01T10:00:00Z")
    private val dao = FakeRequestDao()
    private val api = StubApi()
    private val events = mutableListOf<String>()
    private val analytics = AnalyticsTracker { event, _ -> events += event }
    private val submitter = RequestSubmitter(api, dao, analytics, localId = { 999L }, now = { time }, requestKey = { "request-key" })

    @Test
    fun `successful submission stores server response for current user`() = runTest {
        val error = submitter.submit(7L, 3L, "Road needs repair", "Main street, 12")

        assertEquals(RequestSubmissionResult.Created, error)
        assertEquals(7L, dao.items.single().userId)
        assertEquals(100L, dao.items.single().id)
        assertEquals("request-key", dao.items.single().clientRequestId)
        assertEquals(listOf("request_created"), events)
    }

    @Test
    fun `invalid address is rejected before contacting api`() = runTest {
        val error = submitter.submit(7L, 3L, "Road needs repair", " ")

        assertEquals(RequestSubmissionResult.Invalid(null, "Адрес не заполнен"), error)
        assertEquals(0, api.calls)
        assertTrue(dao.items.isEmpty())
    }

    @Test
    fun `both invalid fields are returned without contacting api`() = runTest {
        val result = submitter.submit(7L, 3L, "", "")

        assertEquals(RequestSubmissionResult.Invalid("Комментарий не заполнен", "Адрес не заполнен"), result)
        assertEquals(0, api.calls)
        assertTrue(dao.items.isEmpty())
    }

    @Test
    fun `failed request is saved locally and reported`() = runTest {
        api.failure = IOException("response lost")

        val error = submitter.submit(7L, 3L, "Road needs repair", "Main street, 12")

        assertEquals(RequestSubmissionResult.Unconfirmed, error)
        assertEquals(999L, dao.items.single().id)
        assertEquals(7L, dao.items.single().userId)
        assertEquals(time, dao.items.single().createdAt)
        assertEquals(RequestSubmissionState.UNCONFIRMED, dao.items.single().submissionState)
        assertEquals("request-key", dao.items.single().clientRequestId)
        assertEquals(listOf("request_saved_locally"), events)
    }

    @Test
    fun `cancelled request does not create local record`() = runTest {
        val cancellation = CancellationException("cancel")
        api.failure = cancellation

        try {
            submitter.submit(7L, 3L, "Road needs repair", "Main street, 12")
            fail("Expected cancellation")
        } catch (actual: CancellationException) {
            assertSame(cancellation, actual)
        }
        assertTrue(dao.items.isEmpty())
        assertTrue(events.isEmpty())
    }

    @Test
    fun `storage failure does not create a second local request`() = runTest {
        val failure = IllegalStateException("database unavailable")
        dao.failure = failure

        try {
            submitter.submit(7L, 3L, "Road needs repair", "Main street, 12")
            fail("Expected storage failure")
        } catch (actual: IllegalStateException) {
            assertSame(failure, actual)
        }

        assertEquals(1, dao.insertCalls)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `analytics failure does not create a second local request`() = runTest {
        val failure = IllegalStateException("logger unavailable")
        val failingAnalytics = AnalyticsTracker { _, _ -> throw failure }
        val requestSubmitter = RequestSubmitter(api, dao, failingAnalytics, localId = { 999L }, now = { time })

        try {
            requestSubmitter.submit(7L, 3L, "Road needs repair", "Main street, 12")
            fail("Expected analytics failure")
        } catch (actual: IllegalStateException) {
            assertSame(failure, actual)
        }

        assertEquals(1, dao.insertCalls)
        assertEquals(100L, dao.items.single().id)
    }

    private inner class StubApi : CityApi {
        var calls = 0
        var failure: Exception? = null
        override suspend fun createRequest(userId: Long, serviceId: Long, comment: String, address: String, clientRequestId: String?): RequestResponse {
            calls++
            failure?.let { throw it }
            return RequestResponse(100L, userId, serviceId, "Создана", comment, address, time, clientRequestId)
        }
        override suspend fun login(username: String, password: String): AuthResponse = error("Not used")
        override suspend fun getServices(): List<ServiceResponse> = error("Not used")
        override suspend fun getRequests(userId: Long): List<RequestResponse> = error("Not used")
    }

    private class FakeRequestDao : RequestDao {
        val items = mutableListOf<RequestEntity>()
        var failure: Exception? = null
        var insertCalls = 0
        override suspend fun insert(request: RequestEntity) {
            insertCalls++
            failure?.let { throw it }
            items += request
        }
        override suspend fun forUser(userId: Long): List<RequestEntity> = items.filter { it.userId == userId }
        override suspend fun findById(id: Long): RequestEntity? = items.find { it.id == id }
        override suspend fun deleteUnconfirmed(localId: Long, userId: Long, clientRequestId: String): Int =
            if (items.removeAll { it.id == localId && it.userId == userId && it.clientRequestId == clientRequestId && it.submissionState == RequestSubmissionState.UNCONFIRMED }) 1 else 0
    }
}
