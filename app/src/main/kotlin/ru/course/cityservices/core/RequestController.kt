package ru.course.cityservices.core

import kotlinx.coroutines.CancellationException
import ru.course.cityservices.data.RequestHistoryRepository
import ru.course.cityservices.data.RequestHistorySource
import ru.course.cityservices.data.RequestSubmitter
import ru.course.cityservices.domain.RequestSubmissionSource
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.model.NotificationItem
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.state.AppState
import kotlin.time.Clock

class RequestController(
    private val submitter: RequestSubmitter,
    private val history: RequestHistoryRepository,
    private val state: AppState,
) : RequestHistorySource, RequestSubmissionSource {
    private var notificationId = 1L

    override suspend fun submitRequest(serviceId: Long, comment: String, address: String): RequestSubmissionResult {
        if (!state.isLoggedIn) return RequestSubmissionResult.SessionChanged
        val generation = state.sessionGeneration
        val result = submitter.submit(state.userId, serviceId, comment, address)
        return if (generation == state.sessionGeneration) result else RequestSubmissionResult.SessionChanged
    }

    override suspend fun loadLocalRequests(): List<RequestItem> = history.loadForUser(state.userId)

    override suspend fun refreshRequests(): String? {
        if (!state.isLoggedIn) return null
        val userId = state.userId
        val generation = state.sessionGeneration

        return try {
            val changes = history.refresh(userId)
            if (generation != state.sessionGeneration) return null
            changes.forEach { change ->
                state.notifications.add(
                    index = 0,
                    element = NotificationItem(
                        id = notificationId++,
                        requestId = change.requestId,
                        text = "Статус заявки №${change.requestId}: ${change.previous} → ${change.current}",
                        createdAt = Clock.System.now(),
                    ),
                )
            }
            state.lastError = null
            null
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            if (generation != state.sessionGeneration) return null
            state.lastError = "Не удалось обновить заявки"
            "Не удалось обновить заявки"
        }
    }
}
