package ru.course.cityservices

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.course.cityservices.core.ServiceLocator
import ru.course.cityservices.state.AppState
import ru.course.cityservices.ui.screen.LoginScreen
import ru.course.cityservices.ui.screen.NotificationsScreen
import ru.course.cityservices.ui.screen.RequestsScreen
import ru.course.cityservices.ui.screen.ServiceDetailScreen
import ru.course.cityservices.ui.screen.ServicesScreen
import kotlin.time.Duration.Companion.seconds

@Composable
fun CityServicesApp() {
    var screen by remember { mutableStateOf("splash") }
    var restoreAttempt by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    // Восстановление сохраненной сессии
    LaunchedEffect(restoreAttempt) {
        screen = "splash"
        try {
            val restored = ServiceLocator.restoreSession()
            screen = if (restored) "services" else "login"
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            screen = "session_error"
        }
    }

    // Опрос сервера живет прямо в корневой композиции.
    // Каждое обновление пишет в глобальное состояние - и экраны, читающие его, перерисовываются целиком
    LaunchedEffect(Unit) {
        while (true) {
            delay(duration = 30.seconds)

            if (AppState.isLoggedIn) {
                ServiceLocator.refreshRequests()
            }
        }
    }

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(paddingValues = innerPadding)) {
            when (screen) {
                "splash" -> SplashScreen()

                "session_error" -> SessionRestoreErrorScreen(onRetry = { restoreAttempt++ })

                "login" -> LoginScreen(source = ServiceLocator, onLoggedIn = { screen = "services" })

                "services" -> ServicesScreen(
                    catalog = ServiceLocator.catalog,
                    username = AppState.username,
                    unreadCount = AppState.notifications.count { !it.isRead },
                    syncError = AppState.lastError,
                    onOpen = { service ->
                        // Параметры перехода кладутся в глобальное состояние
                        AppState.selectedService = service
                        screen = "service"
                    },
                    onRequests = { screen = "requests" },
                    onNotifications = { screen = "notifications" },
                    onLogout = {
                        screen = "splash"
                        scope.launch {
                            try {
                                ServiceLocator.logout()
                                screen = "login"
                            } catch (exception: CancellationException) {
                                throw exception
                            } catch (exception: Exception) {
                                if (AppState.isLoggedIn) {
                                    AppState.lastError = "Не удалось завершить сеанс"
                                    screen = "services"
                                } else {
                                    screen = "login"
                                }
                            }
                        }
                    }
                )

                "service" -> {
                    val service = AppState.selectedService

                    if (service != null) {
                        ServiceDetailScreen(
                            service = service,
                            submission = ServiceLocator,
                            onBack = { screen = "services" },
                            onCreated = { screen = "requests" }
                        )
                    } else {
                        // Запись состояния во время композиции
                        screen = "services"
                    }
                }

                "requests" -> RequestsScreen(
                    source = ServiceLocator,
                    sessionGeneration = AppState.sessionGeneration,
                    onBack = { screen = "services" },
                )

                "notifications" -> NotificationsScreen(onBack = { screen = "services" })
            }
        }
    }
}

@Composable
private fun SessionRestoreErrorScreen(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Не удалось восстановить сеанс. Попробуйте ещё раз.")
        Button(onClick = onRetry) { Text("Повторить") }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}
