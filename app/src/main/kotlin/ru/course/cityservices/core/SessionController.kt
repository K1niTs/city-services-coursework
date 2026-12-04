package ru.course.cityservices.core

import ru.course.cityservices.data.LoginResult
import ru.course.cityservices.data.SessionManager
import ru.course.cityservices.domain.LoginSource
import ru.course.cityservices.state.AppState

class SessionController(
    private val manager: SessionManager,
    private val state: AppState,
) : LoginSource {
    suspend fun restore(): Boolean {
        val session = manager.restore() ?: return false
        state.login(session.userId, session.displayName)
        return true
    }

    override suspend fun login(username: String, password: String): String? =
        when (val result = manager.login(username, password)) {
            is LoginResult.Success -> {
                state.login(result.session.userId, result.session.displayName)
                null
            }
            is LoginResult.Failure -> result.message
        }

    suspend fun logout() {
        manager.logout()
        state.reset()
    }
}
