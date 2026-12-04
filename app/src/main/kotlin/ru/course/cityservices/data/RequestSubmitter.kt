package ru.course.cityservices.data

import kotlinx.coroutines.CancellationException
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.RequestDao
import kotlin.time.Clock
import kotlin.time.Instant

class RequestSubmitter(
    private val api: CityApi,
    private val requests: RequestDao,
    private val analytics: AnalyticsTracker,
    private val localId: () -> Long = System::currentTimeMillis,
    private val now: () -> Instant = { Clock.System.now() },
) {
    suspend fun submit(userId: Long, serviceId: Long, comment: String, address: String): String? {
        val error = RequestValidator.validate(comment, address).firstOrNull()
        if (error != null) return error

        return try {
            val created = api.createRequest(userId, serviceId, comment, address)
            requests.insert(created)
            analytics.track("request_created", mapOf("serviceId" to serviceId.toString()))
            null
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            val local = RequestResponse(
                id = localId(),
                userId = userId,
                serviceId = serviceId,
                status = "Создана",
                comment = comment,
                address = address,
                createdAt = now(),
            )
            requests.insert(local)
            analytics.track("request_saved_locally")
            "Не удалось отправить заявку. Заявка сохранена локально."
        }
    }
}
