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
import ru.course.cityservices.domain.LoginSource

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @After
    fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun `blank credentials are rejected before login`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val source = FakeLogin()
        val viewModel = LoginViewModel(source)

        viewModel.login(" ", "password")

        assertEquals("Заполните имя пользователя и пароль", viewModel.state.error)
        assertEquals(0, source.calls)
    }

    @Test
    fun `successful login is consumed once`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = LoginViewModel(FakeLogin())

        viewModel.login("user", "password")
        assertTrue(viewModel.state.loading)
        advanceUntilIdle()
        assertTrue(viewModel.state.authenticated)
        viewModel.consumeAuthentication()
        assertFalse(viewModel.state.authenticated)
    }

    @Test
    fun `login error is shown without authentication`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = LoginViewModel(FakeLogin(error = "Incorrect password"))

        viewModel.login("user", "wrong")
        advanceUntilIdle()

        assertEquals("Incorrect password", viewModel.state.error)
        assertFalse(viewModel.state.authenticated)
        assertFalse(viewModel.state.loading)
    }

    @Test
    fun `second login is ignored while first is running`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val source = FakeLogin(gate = gate)
        val viewModel = LoginViewModel(source)
        viewModel.login("user", "password")
        runCurrent()
        viewModel.login("user", "password")
        assertEquals(1, source.calls)
        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.state.authenticated)
    }

    private class FakeLogin(
        val error: String? = null,
        val gate: CompletableDeferred<Unit>? = null,
    ) : LoginSource {
        var calls = 0
        override suspend fun login(username: String, password: String): String? {
            calls++
            gate?.await()
            return error
        }
    }
}
