package ru.course.cityservices.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.course.cityservices.model.ServiceItem

class AppNavigationViewModel : ViewModel() {
    var screen by mutableStateOf("splash")
    var selectedService by mutableStateOf<ServiceItem?>(null)
    var formGeneration by mutableStateOf(0L)
        private set
    var logoutError by mutableStateOf<String?>(null)
        private set
    var logoutInProgress by mutableStateOf(false)
        private set
    private var logoutJob: Job? = null
    private var refreshJob: Job? = null

    fun openService(service: ServiceItem) {
        formGeneration++
        selectedService = service
        screen = "service"
    }

    fun leaveService(destination: String) {
        selectedService = null
        screen = destination
    }

    fun startRefreshing(refresh: suspend () -> Unit) {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                refresh()
            }
        }
    }

    fun stopRefreshing() {
        refreshJob?.cancel()
        refreshJob = null
    }

    fun logout(action: suspend () -> Unit) {
        if (logoutJob?.isActive == true) return
        logoutError = null
        logoutInProgress = true
        screen = "splash"
        logoutJob = viewModelScope.launch {
            try {
                action()
                selectedService = null
                screen = "login"
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                logoutError = "Не удалось завершить сеанс"
                screen = "services"
            } finally {
                logoutInProgress = false
            }
        }
    }
}
