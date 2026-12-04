package ru.course.cityservices.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.AuthResponse
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.RequestDao
import ru.course.cityservices.storage.RequestEntity
import kotlin.time.Instant

class RequestHistoryRepositoryTest {
    private val time = Instant.parse("2026-01-01T10:00:00Z")
    private val events = mutableListOf<String>()
    private val analytics = AnalyticsTracker { event, _ -> events += event }
    private val dao = FakeRequestDao()
    private val api = StubApi()
    private val repository = RequestHistoryRepository(api, dao, analytics)

    @Test
    fun `history contains only requests of current user`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity())
        dao.insert(request(2, 2, "Создана").toEntity())
        assertEquals(listOf(1L), repository.loadForUser(1).map { it.id })
    }

    @Test
    fun `refresh updates matching status and returns change`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity())
        api.requests = listOf(request(1, 1, "Принята"))

        val changes = repository.refresh(1)

        assertEquals(listOf(RequestStatusChange(1, "Создана", "Принята")), changes)
        assertEquals("Принята", dao.forUser(1).single().status)
        assertEquals(listOf("request_status_changed"), events)
    }

    @Test
    fun `older server status does not move request backwards`() = runTest {
        dao.insert(request(1, 1, "В работе").toEntity())
        api.requests = listOf(request(1, 1, "Принята"))

        assertTrue(repository.refresh(1).isEmpty())
        assertEquals("В работе", dao.forUser(1).single().status)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `refresh permits skipping intermediate statuses`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity())
        api.requests = listOf(request(1, 1, "Выполнена"))

        val changes = repository.refresh(1)

        assertEquals("Выполнена", dao.forUser(1).single().status)
        assertEquals(listOf(RequestStatusChange(1, "Создана", "Выполнена")), changes)
    }

    @Test
    fun `unknown server status is preserved`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity())
        api.requests = listOf(request(1, 1, "Отложена"))

        repository.refresh(1)

        assertEquals("Отложена", dao.forUser(1).single().status)
    }

    @Test
    fun `refresh ignores records for other users`() = runTest {
        api.requests = listOf(request(2, 2, "Создана"))

        assertTrue(repository.refresh(1).isEmpty())
        assertTrue(dao.all().isEmpty())
    }

    @Test
    fun `server match confirms legacy record without status notification`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity().copy(submissionState = RequestSubmissionState.LEGACY))
        api.requests = listOf(request(1, 1, "Создана"))

        assertTrue(repository.refresh(1).isEmpty())
        assertEquals(RequestSubmissionState.CONFIRMED, dao.forUser(1).single().submissionState)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `overlapping refreshes report a status change only once`() = runTest {
        dao.insert(request(1, 1, "Создана").toEntity())
        api.requests = listOf(request(1, 1, "Принята"))
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        api.beforeGet = {
            entered.complete(Unit)
            release.await()
        }

        val first = async { repository.refresh(1) }
        entered.await()
        val second = async { repository.refresh(1) }
        release.complete(Unit)

        assertEquals(1, first.await().size + second.await().size)
        assertEquals(listOf("request_status_changed"), events)
    }

    private fun request(id: Long, userId: Long, status: String) =
        RequestResponse(id, userId, 3L, status, "Road needs repair", "Main street, 12", time)

    private class StubApi : CityApi {
        var requests: List<RequestResponse> = emptyList()
        var beforeGet: suspend () -> Unit = {}
        override suspend fun getRequests(userId: Long): List<RequestResponse> {
            beforeGet()
            return requests
        }
        override suspend fun login(username: String, password: String): AuthResponse = error("Not used")
        override suspend fun getServices(): List<ServiceResponse> = error("Not used")
        override suspend fun createRequest(userId: Long, serviceId: Long, comment: String, address: String): RequestResponse = error("Not used")
    }

    private class FakeRequestDao : RequestDao {
        private val items = mutableMapOf<Long, RequestEntity>()
        override suspend fun insert(request: RequestEntity) { items[request.id] = request }
        override suspend fun all(): List<RequestEntity> = items.values.toList()
        override suspend fun forUser(userId: Long): List<RequestEntity> = items.values.filter { it.userId == userId }
        override suspend fun clear() { items.clear() }
    }
}
