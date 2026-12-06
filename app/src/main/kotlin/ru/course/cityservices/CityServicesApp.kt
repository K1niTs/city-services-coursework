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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import ru.course.cityservices.core.ServiceLocator
import ru.course.cityservices.ui.AppNavigationViewModel
import ru.course.cityservices.ui.screen.LoginScreen
import ru.course.cityservices.ui.screen.NotificationsScreen
import ru.course.cityservices.ui.screen.RequestsScreen
import ru.course.cityservices.ui.screen.ServiceDetailScreen
import ru.course.cityservices.ui.screen.ServicesScreen

@Composable
fun CityServicesApp() {
    val navigation: AppNavigationViewModel = viewModel()
    val appState = ServiceLocator.state
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLoggedIn = appState.isLoggedIn
    var restoreAttempt by remember { mutableIntStateOf(0) }

    // Восстановление сохраненной сессии
    LaunchedEffect(restoreAttempt) {
        if (appState.isLoggedIn) {
            if (navigation.screen == "splash" && !navigation.logoutInProgress) {
                navigation.screen = "services"
            }
            return@LaunchedEffect
        }
        navigation.screen = "splash"
        try {
            val restored = ServiceLocator.session.restore()
            navigation.screen = if (restored) "services" else "login"
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            navigation.screen = "session_error"
        }
    }

    DisposableEffect(lifecycleOwner, navigation, isLoggedIn) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (isLoggedIn) {
                    navigation.startRefreshing { ServiceLocator.requests.refreshRequests() }
                }
                Lifecycle.Event.ON_STOP -> navigation.stopRefreshing()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (isLoggedIn && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            navigation.startRefreshing { ServiceLocator.requests.refreshRequests() }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            navigation.stopRefreshing()
        }
    }

    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(paddingValues = innerPadding)) {
            when (navigation.screen) {
                "splash" -> SplashScreen()

                "session_error" -> SessionRestoreErrorScreen(onRetry = { restoreAttempt++ })

                "login" -> LoginScreen(source = ServiceLocator.session, onLoggedIn = { navigation.screen = "services" })

                "services" -> ServicesScreen(
                    catalog = ServiceLocator.catalog,
                    username = appState.username,
                    unreadCount = appState.notifications.count { !it.isRead },
                    syncError = navigation.logoutError ?: appState.lastError,
                    onOpen = { service ->
                        navigation.openService(service)
                    },
                    onRequests = { navigation.screen = "requests" },
                    onNotifications = { navigation.screen = "notifications" },
                    onLogout = {
                        navigation.logout(ServiceLocator.session::logout)
                    }
                )

                "service" -> {
                    val service = navigation.selectedService

                    if (service != null) {
                        ServiceDetailScreen(
                            service = service,
                            formGeneration = navigation.formGeneration,
                            submission = ServiceLocator.requests,
                            onBack = { navigation.leaveService("services") },
                            onCreated = { navigation.leaveService("requests") }
                        )
                    } else {
                        LaunchedEffect(Unit) { navigation.screen = "services" }
                    }
                }

                "requests" -> RequestsScreen(
                    source = ServiceLocator.requests,
                    sessionGeneration = appState.sessionGeneration,
                    onBack = { navigation.screen = "services" },
                )

                "notifications" -> NotificationsScreen(
                    notifications = appState.notifications,
                    onRead = appState::markNotificationRead,
                    onBack = { navigation.screen = "services" },
                )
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
