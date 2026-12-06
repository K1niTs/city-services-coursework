package ru.course.cityservices.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.SessionData
import ru.course.cityservices.domain.SessionStorage
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.AuthResponse
import ru.course.cityservices.network.CityApi
import java.io.IOException

class SessionManagerTest {
    private val storage = FakeStorage()
    private val api = StubApi()
    private val manager = SessionManager(api, storage, AnalyticsTracker { _, _ -> })

    @Test
    fun `successful login saves and restores session`() = runTest {
        val session = SessionData("user", 7L, "User")
        assertEquals(LoginResult.Success(session), manager.login("user", "password"))
        assertEquals(session, manager.restore())
        manager.logout()
        assertNull(manager.restore())
    }

    @Test
    fun `failed login without message returns a failure`() = runTest {
        api.response = AuthResponse(false, -1L, "", null)
        assertEquals(LoginResult.Failure("Неверное имя пользователя или пароль."), manager.login("user", "bad"))
        assertNull(storage.session)
    }

    @Test
    fun `storage failure does not report successful login`() = runTest {
        storage.failure = IOException("storage unavailable")
        assertEquals(LoginResult.Failure("Не удалось сохранить данные сеанса."), manager.login("user", "password"))
        assertNull(storage.session)
    }

    @Test
    fun `cancelled login propagates cancellation`() = runTest {
        val cancellation = CancellationException("cancel")
        api.failure = cancellation
        try {
            manager.login("user", "password")
            fail("Expected cancellation")
        } catch (actual: CancellationException) {
            assertSame(cancellation, actual)
        }
        assertNull(storage.session)
    }

    @Test
    fun `analytics failure does not undo a saved session`() = runTest {
        val managerWithFailingLogger = SessionManager(api, storage, AnalyticsTracker { _, _ -> error("logger") })
        assertEquals(LoginResult.Success(SessionData("user", 7L, "User")), managerWithFailingLogger.login("user", "password"))
        assertEquals(SessionData("user", 7L, "User"), storage.session)
    }

    private class FakeStorage : SessionStorage {
        var session: SessionData? = null
        var failure: Exception? = null
        override suspend fun save(username: String, userId: Long, displayName: String) {
            failure?.let { throw it }
            session = SessionData(username, userId, displayName)
        }
        override suspend fun load(): SessionData? = session
        override suspend fun clear() { session = null }
    }

    private class StubApi : CityApi {
        var response = AuthResponse(true, 7L, "User", null)
        var failure: Exception? = null
        override suspend fun login(username: String, password: String): AuthResponse {
            failure?.let { throw it }
            return response
        }
        override suspend fun getServices(): List<ServiceResponse> = error("Not used")
        override suspend fun getRequests(userId: Long): List<RequestResponse> = error("Not used")
        override suspend fun createRequest(userId: Long, serviceId: Long, comment: String, address: String, clientRequestId: String?): RequestResponse = error("Not used")
    }
}
