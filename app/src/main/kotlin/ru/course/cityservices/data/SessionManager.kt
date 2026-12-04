package ru.course.cityservices.data

import kotlinx.coroutines.CancellationException
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.SessionData
import ru.course.cityservices.domain.SessionStorage
import ru.course.cityservices.network.CityApi

sealed interface LoginResult {
    data class Success(val session: SessionData) : LoginResult
    data class Failure(val message: String) : LoginResult
}

class SessionManager(
    private val api: CityApi,
    private val sessions: SessionStorage,
    private val analytics: AnalyticsTracker,
) {
    suspend fun restore(): SessionData? = sessions.load()

    suspend fun login(username: String, password: String): LoginResult {
        val response = try {
            api.login(username, password)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            trackSafely("login_error", mapOf("type" to exception.javaClass.simpleName))
            return LoginResult.Failure("Не удалось выполнить вход. Проверьте соединение.")
        }

        if (!response.success) {
            trackSafely("login_failed", mapOf("reason" to (response.error ?: "unknown")))
            return LoginResult.Failure(response.error ?: "Неверное имя пользователя или пароль.")
        }

        val session = SessionData(username, response.userId, response.displayName)
        try {
            sessions.save(session.username, session.userId, session.displayName)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            return LoginResult.Failure("Не удалось сохранить данные сеанса.")
        }
        trackSafely("login_success", mapOf("user" to username))
        return LoginResult.Success(session)
    }

    suspend fun logout() {
        sessions.clear()
        trackSafely("logout")
    }

    private fun trackSafely(event: String, params: Map<String, String> = emptyMap()) {
        try {
            analytics.track(event, params)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Analytics must not change the result of a session operation.
        }
    }
}
