package ru.course.cityservices.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.course.cityservices.domain.LoginSource

data class LoginUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val authenticated: Boolean = false,
)

class LoginViewModel(private val source: LoginSource) : ViewModel() {
    var state by mutableStateOf(LoginUiState())
        private set

    fun login(username: String, password: String) {
        if (state.loading) return
        if (username.isBlank() || password.isBlank()) {
            state = LoginUiState(error = "Заполните имя пользователя и пароль")
            return
        }
        state = LoginUiState(loading = true)
        viewModelScope.launch {
            try {
                val error = source.login(username, password)
                state = if (error == null) LoginUiState(authenticated = true) else LoginUiState(error = error)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                state = LoginUiState(error = "Не удалось выполнить вход. Попробуйте ещё раз.")
            }
        }
    }

    fun consumeAuthentication() {
        state = state.copy(authenticated = false)
    }
}
