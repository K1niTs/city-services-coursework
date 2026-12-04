package ru.course.cityservices.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.course.cityservices.data.RequestHistorySource
import ru.course.cityservices.model.RequestResponse

class RequestsViewModel(private val source: RequestHistorySource) : ViewModel() {
    var requests by mutableStateOf<List<RequestResponse>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var activeSession by mutableStateOf<Long?>(null)
    private var loadVersion = 0L
    private var loadJob: Job? = null

    fun isCurrentSession(sessionGeneration: Long): Boolean = activeSession == sessionGeneration

    fun requestsForSession(sessionGeneration: Long): List<RequestResponse> =
        if (isCurrentSession(sessionGeneration)) requests else emptyList()

    fun load(sessionGeneration: Long) {
        loadJob?.cancel()
        if (activeSession != sessionGeneration) requests = emptyList()
        activeSession = sessionGeneration
        val version = ++loadVersion
        loading = true
        error = null

        loadJob = viewModelScope.launch {
            try {
                val cached = source.loadLocalRequests()
                if (version != loadVersion) return@launch
                requests = cached
                val refreshError = source.refreshRequests()
                val updated = source.loadLocalRequests()
                if (version != loadVersion) return@launch
                requests = updated
                error = refreshError
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (version == loadVersion) error = "Не удалось загрузить заявки"
            } finally {
                if (version == loadVersion) loading = false
            }
        }
    }
}
