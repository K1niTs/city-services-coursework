package ru.course.cityservices.core

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CancellationException
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.analytic.AndroidAnalyticsLogger
import ru.course.cityservices.data.RequestSubmitter
import ru.course.cityservices.domain.RequestSubmissionSource
import ru.course.cityservices.domain.LoginSource
import ru.course.cityservices.data.RequestHistoryRepository
import ru.course.cityservices.data.RequestHistorySource
import ru.course.cityservices.data.ApiCatalogRepository
import ru.course.cityservices.data.CatalogRepository
import ru.course.cityservices.model.NotificationItem
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.network.FakeApi
import ru.course.cityservices.state.AppState
import ru.course.cityservices.storage.AppDatabase
import ru.course.cityservices.storage.FakeServerIdStore
import ru.course.cityservices.storage.SessionStore
import kotlin.time.Clock

// «Бог-объект». Один компонент держит сеть, базу, хранилище сессии и аналитику, выполняет
// бизнес-операции и при этом ещё и пишет в глобальное состояние.
object ServiceLocator : RequestHistorySource, RequestSubmissionSource, LoginSource {

    lateinit var api: CityApi
    lateinit var db: AppDatabase
    lateinit var sessions: SessionStore
    private lateinit var requestSubmitter: RequestSubmitter
    private lateinit var requestHistory: RequestHistoryRepository
    lateinit var catalog: CatalogRepository
        private set
    private var initialized = false

    val analytics = AnalyticsTracker(AndroidAnalyticsLogger())

    private var notificationId = 1L

    fun init(context: Context) {
        if (initialized) return
        val fakeServerIds = FakeServerIdStore(context.applicationContext)
        api = FakeApi(nextRequestId = fakeServerIds::nextId)
        db = Room.databaseBuilder(
            context = context.applicationContext,
            klass = AppDatabase::class.java,
            name = "city-services.db",
        ).addMigrations(AppDatabase.MIGRATION_1_2).build()
        sessions = SessionStore(context = context.applicationContext)
        requestSubmitter = RequestSubmitter(api, db.requestDao(), analytics)
        requestHistory = RequestHistoryRepository(api, db.requestDao(), analytics)
        catalog = ApiCatalogRepository(api, analytics)
        initialized = true
    }

    suspend fun restoreSession(): Boolean {
        val saved = sessions.load() ?: return false

        AppState.login(
            userId = saved.userId,
            username = saved.username,
            displayName = saved.displayName,
        )

        return true
    }

    override suspend fun login(username: String, password: String): String? =
        try {
            val response = api.login(username = username, password = password)

            if (response.success) {
                AppState.login(
                    username = username,
                    userId = response.userId,
                    displayName = response.displayName,
                )

                sessions.save(
                    username = username,
                    userId = response.userId,
                    displayName = response.displayName,
                )
                analytics.track(event = "login_success", params = mapOf("user" to username))

                null
            } else {
                analytics.track(
                    event = "login_failed",
                    params = mapOf("reason" to (response.error ?: "unknown"))
                )

                response.error
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            analytics.track(
                event = "login_error",
                params = mapOf("type" to exception.javaClass.simpleName)
            )

            "Не удалось выполнить вход. Проверьте соединение."
        }

    suspend fun logout() {
        sessions.clear()
        AppState.reset()

        analytics.track(event = "logout")
    }

    override suspend fun submitRequest(serviceId: Long, comment: String, address: String): String? =
        requestSubmitter.submit(AppState.userId, serviceId, comment, address)

    override suspend fun refreshRequests(): String? {
        if (!AppState.isLoggedIn) return null
        val userId = AppState.userId
        val generation = AppState.sessionGeneration

        return try {
            val changes = requestHistory.refresh(userId)
            if (generation != AppState.sessionGeneration) return null

            changes.forEach { change ->
                AppState.notifications.add(
                    index = 0,
                    element = NotificationItem(
                        id = notificationId++,
                        requestId = change.requestId,
                        text = "Статус заявки №${change.requestId}: ${change.previous} → ${change.current}",
                        createdAt = Clock.System.now(),
                    ),
                )
            }
            AppState.lastError = null
            null
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            if (generation != AppState.sessionGeneration) return null
            AppState.lastError = "Не удалось обновить заявки"
            "Не удалось обновить заявки"
        }
    }

    override suspend fun loadLocalRequests(): List<RequestItem> {
        return requestHistory.loadForUser(AppState.userId)
    }
}
