package ru.course.cityservices.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.data.RequestHistoryRepository
import ru.course.cityservices.data.RequestSubmitter
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.AuthResponse
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.state.AppState
import ru.course.cityservices.storage.RequestDao
import ru.course.cityservices.storage.RequestEntity
import kotlin.time.Instant

class RequestControllerTest {
    private val state = AppState()
    private val gate = CompletableDeferred<Unit>()
    private val entered = CompletableDeferred<Unit>()
    private val dao = FakeDao()
    private val analytics = AnalyticsTracker { _, _ -> }
    private val api = DelayedApi(gate, entered)
    private val controller = RequestController(
        RequestSubmitter(api, dao, analytics, localId = { -1L }),
        RequestHistoryRepository(api, dao, analytics),
        state,
    )

    @After
    fun clearState() = state.reset()

    @Test
    fun `old session refresh does not notify new session`() = runTest {
        state.reset()
        state.login(1L, "First")
        dao.insert(request("Создана"))
        val running = async { controller.refreshRequests() }
        entered.await()
        state.reset()
        state.login(2L, "Second")
        gate.complete(Unit)

        assertNull(running.await())
        assertTrue(state.notifications.isEmpty())
        assertNull(state.lastError)
        assertEquals("Принята", dao.forUser(1L).single().status)
    }

    @Test
    fun `current session receives status notification`() = runTest {
        state.reset()
        state.login(1L, "First")
        dao.insert(request("Создана"))
        gate.complete(Unit)

        assertNull(controller.refreshRequests())
        assertEquals(1, state.notifications.size)
        assertEquals(10L, state.notifications.single().requestId)
    }

    @Test
    fun `submission without session does not call api`() = runTest {
        assertEquals(RequestSubmissionResult.SessionChanged, controller.submitRequest(1, "Road needs repair", "Main street 12"))
        assertEquals(0, api.createCalls)
    }

    @Test
    fun `submission from previous session does not report success to new user`() = runTest {
        state.login(1, "First")
        val running = async { controller.submitRequest(1, "Road needs repair", "Main street 12") }
        entered.await()
        state.reset()
        state.login(2, "Second")
        gate.complete(Unit)

        assertEquals(RequestSubmissionResult.SessionChanged, running.await())
        assertEquals(1, dao.forUser(1).size)
        assertTrue(dao.forUser(2).isEmpty())
    }

    private fun request(status: String) = RequestEntity(
        10L, 1L, 1L, status, "Road needs repair", "Main street, 12",
        Instant.parse("2026-01-01T10:00:00Z"),
    )

    private class FakeDao : RequestDao {
        private val records = mutableMapOf<Long, RequestEntity>()
        override suspend fun insert(request: RequestEntity) { records[request.id] = request }
        override suspend fun forUser(userId: Long): List<RequestEntity> = records.values.filter { it.userId == userId }
        override suspend fun findById(id: Long): RequestEntity? = records[id]
        override suspend fun deleteUnconfirmed(localId: Long, userId: Long, clientRequestId: String): Int {
            val item = records[localId] ?: return 0
            if (item.userId != userId || item.clientRequestId != clientRequestId || item.submissionState != RequestSubmissionState.UNCONFIRMED) return 0
            records.remove(localId)
            return 1
        }
    }

    private class DelayedApi(
        private val gate: CompletableDeferred<Unit>,
        private val entered: CompletableDeferred<Unit>,
    ) : CityApi {
        var createCalls = 0
        override suspend fun getRequests(userId: Long): List<RequestResponse> {
            entered.complete(Unit)
            gate.await()
            return listOf(RequestResponse(10L, userId, 1L, "Принята", "Road needs repair", "Main street, 12", Instant.parse("2026-01-01T10:00:00Z")))
        }
        override suspend fun login(username: String, password: String): AuthResponse = error("Not used")
        override suspend fun getServices(): List<ServiceResponse> = error("Not used")
        override suspend fun createRequest(userId: Long, serviceId: Long, comment: String, address: String, clientRequestId: String?): RequestResponse {
            createCalls++
            entered.complete(Unit)
            gate.await()
            return RequestResponse(100L, userId, serviceId, "Создана", comment, address, Instant.parse("2026-01-01T10:00:00Z"), clientRequestId)
        }
    }
}
