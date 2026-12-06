package ru.course.cityservices.data

import kotlinx.coroutines.CancellationException
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.model.RequestSubmissionState
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.RequestDao
import ru.course.cityservices.storage.RequestEntity
import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Instant

class RequestSubmitter(
    private val api: CityApi,
    private val requests: RequestDao,
    private val analytics: AnalyticsTracker,
    private val localId: () -> Long = System::currentTimeMillis,
    private val now: () -> Instant = { Clock.System.now() },
    private val requestKey: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun submit(userId: Long, serviceId: Long, comment: String, address: String): String? {
        val error = RequestValidator.validate(comment, address).firstOrNull()
        if (error != null) return error

        val clientRequestId = requestKey()
        val created = try {
            api.createRequest(userId, serviceId, comment, address, clientRequestId)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            val local = RequestEntity(
                id = localId(),
                userId = userId,
                serviceId = serviceId,
                status = "Создана",
                comment = comment,
                address = address,
                createdAt = now(),
                submissionState = RequestSubmissionState.UNCONFIRMED,
                clientRequestId = clientRequestId,
            )
            requests.insert(local)
            analytics.track("request_saved_locally")
            return "Ответ не получен. Заявка сохранена на устройстве; проверьте историю перед повторной отправкой."
        }
        requests.insert(created.toEntity())
        analytics.track("request_created", mapOf("serviceId" to serviceId.toString()))
        return null
    }
}
