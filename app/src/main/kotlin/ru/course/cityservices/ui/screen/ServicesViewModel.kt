package ru.course.cityservices.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.course.cityservices.data.CatalogRepository
import ru.course.cityservices.model.ServiceResponse

data class ServicesUiState(
    val services: List<ServiceResponse> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

class ServicesViewModel(private val catalog: CatalogRepository) : ViewModel() {
    var state by mutableStateOf(ServicesUiState())
        private set

    fun load() {
        if (state.loading) return
        state = state.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                state = ServicesUiState(services = catalog.loadServices())
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                state = state.copy(loading = false, error = "Не удалось загрузить каталог услуг")
            }
        }
    }

    fun recordServiceOpened(serviceId: Long) {
        catalog.recordServiceOpened(serviceId)
    }
}
