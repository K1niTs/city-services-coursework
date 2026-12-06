package ru.course.cityservices.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.domain.RequestSubmissionSource

data class ServiceDetailState(
    val comment: String = "",
    val address: String = "",
    val commentError: String? = null,
    val addressError: String? = null,
    val error: String? = null,
    val sending: Boolean = false,
    val created: Boolean = false,
)

class ServiceDetailViewModel(private val submission: RequestSubmissionSource) : ViewModel() {
    var state by mutableStateOf(ServiceDetailState())
        private set
    private var generation: Long? = null

    fun isCurrentForm(formGeneration: Long): Boolean = generation == formGeneration

    fun prepare(formGeneration: Long) {
        if (generation == formGeneration) return
        generation = formGeneration
        state = ServiceDetailState()
    }

    fun changeComment(value: String) { state = state.copy(comment = value, commentError = null) }
    fun changeAddress(value: String) { state = state.copy(address = value, addressError = null) }

    fun submit(serviceId: Long) {
        if (state.sending || state.created) return
        val currentGeneration = generation ?: return
        val comment = state.comment
        val address = state.address
        state = state.copy(sending = true, error = null, commentError = null, addressError = null)
        viewModelScope.launch {
            try {
                val result = submission.submitRequest(serviceId, comment, address)
                if (generation != currentGeneration) return@launch
                state = when (result) {
                    RequestSubmissionResult.Created -> state.copy(created = true)
                    is RequestSubmissionResult.Invalid -> state.copy(commentError = result.commentError, addressError = result.addressError)
                    RequestSubmissionResult.Unconfirmed -> state.copy(error = "Ответ не получен. Заявка сохранена на устройстве; проверьте историю перед повторной отправкой.")
                    RequestSubmissionResult.SessionChanged -> state.copy(error = "Сеанс изменился. Войдите снова и проверьте историю заявок.")
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (generation == currentGeneration) state = state.copy(error = "Не удалось завершить создание заявки. Проверьте историю заявок.")
            } finally {
                if (generation == currentGeneration) state = state.copy(sending = false)
            }
        }
    }
}
