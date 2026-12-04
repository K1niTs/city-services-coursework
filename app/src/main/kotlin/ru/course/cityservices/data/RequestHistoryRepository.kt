package ru.course.cityservices.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.RequestDao

data class RequestStatusChange(val requestId: Long, val previous: String, val current: String)

class RequestHistoryRepository(
    private val api: CityApi,
    private val requests: RequestDao,
    private val analytics: AnalyticsTracker,
) {
    private val refreshMutex = Mutex()

    suspend fun loadForUser(userId: Long): List<RequestResponse> = requests.forUser(userId).map { it.toResponse() }

    suspend fun refresh(userId: Long): List<RequestStatusChange> = refreshMutex.withLock {
        val fromServer = api.getRequests(userId)
        val localById = requests.forUser(userId).associateBy { it.id }
        val changes = mutableListOf<RequestStatusChange>()

        for (server in fromServer) {
            if (server.userId != userId) continue
            val previous = localById[server.id]
            when {
                previous == null -> requests.insert(server.toEntity())
                previous.status != server.status -> {
                    requests.insert(server.toEntity())
                    changes += RequestStatusChange(server.id, previous.status, server.status)
                    analytics.track("request_status_changed", mapOf("requestId" to server.id.toString()))
                }
                previous.submissionState != RequestSubmissionState.CONFIRMED -> requests.insert(server.toEntity())
            }
        }
        changes
    }
}
