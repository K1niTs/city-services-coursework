package ru.course.cityservices.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.model.RequestItem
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

    suspend fun loadForUser(userId: Long): List<RequestItem> = requests.forUser(userId).map { it.toItem() }

    suspend fun refresh(userId: Long): List<RequestStatusChange> = refreshMutex.withLock {
        val fromServer = api.getRequests(userId)
        val local = requests.forUser(userId)
        val localById = local.associateBy { it.id }
        val unconfirmedByKey = local.filter {
            it.submissionState == RequestSubmissionState.UNCONFIRMED && it.clientRequestId != null
        }.groupBy { it.clientRequestId }
        val changes = mutableListOf<RequestStatusChange>()

        for (server in fromServer) {
            if (server.userId != userId) continue
            val previous = localById[server.id]
            val candidates = server.clientRequestId?.let { unconfirmedByKey[it] }.orEmpty()
            if (candidates.isNotEmpty()) {
                check(candidates.size == 1) { "Multiple local requests have the same operation key" }
                val pending = candidates.single()
                check(pending.serviceId == server.serviceId && pending.comment == server.comment && pending.address == server.address) {
                    "Server request does not match the local operation"
                }
                if (previous != null && previous.id != pending.id) {
                    val oldStatus = RequestStatus.fromTitle(previous.status)
                    val newStatus = RequestStatus.fromTitle(server.status)
                    if (oldStatus != null && newStatus != null && oldStatus != newStatus && !isForwardTransition(oldStatus, newStatus)) continue
                }
                check(requests.reconcileUnconfirmed(pending.id, server.toEntity())) { "Local request could not be reconciled" }
                continue
            }
            when {
                previous == null -> requests.insert(server.toEntity())
                previous.status != server.status -> {
                    val oldStatus = RequestStatus.fromTitle(previous.status)
                    val newStatus = RequestStatus.fromTitle(server.status)
                    if (oldStatus != null && newStatus != null && !isForwardTransition(oldStatus, newStatus)) {
                        continue
                    }
                    requests.insert(server.toEntity())
                    changes += RequestStatusChange(server.id, previous.status, server.status)
                    analytics.track("request_status_changed", mapOf("requestId" to server.id.toString()))
                }
                previous.submissionState != RequestSubmissionState.CONFIRMED -> requests.insert(server.toEntity())
            }
        }
        changes
    }

    private fun isForwardTransition(from: RequestStatus, target: RequestStatus): Boolean {
        var current = from.next()
        while (current != null) {
            if (current == target) return true
            current = current.next()
        }
        return false
    }
}
