package ru.course.cityservices.core

import android.content.Context
import androidx.room.Room
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.analytic.AndroidAnalyticsLogger
import ru.course.cityservices.data.ApiCatalogRepository
import ru.course.cityservices.data.CatalogRepository
import ru.course.cityservices.data.RequestHistoryRepository
import ru.course.cityservices.data.RequestSubmitter
import ru.course.cityservices.data.SessionManager
import ru.course.cityservices.network.FakeApi
import ru.course.cityservices.state.AppState
import ru.course.cityservices.storage.AppDatabase
import ru.course.cityservices.storage.FakeServerIdStore
import ru.course.cityservices.storage.LocalRequestIdStore
import ru.course.cityservices.storage.SessionStore

object ServiceLocator {
    lateinit var state: AppState
        private set
    lateinit var catalog: CatalogRepository
        private set
    lateinit var session: SessionController
        private set
    lateinit var requests: RequestController
        private set
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val appContext = context.applicationContext
        val ids = FakeServerIdStore(appContext)
        val api = FakeApi(nextRequestId = ids::nextId)
        val database = Room.databaseBuilder(appContext, AppDatabase::class.java, "city-services.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()
        val analytics = AnalyticsTracker(AndroidAnalyticsLogger())
        val sessionManager = SessionManager(api, SessionStore(appContext), analytics)
        val localIds = LocalRequestIdStore(appContext)
        val submitter = RequestSubmitter(api, database.requestDao(), analytics, localId = localIds::nextId)
        val history = RequestHistoryRepository(api, database.requestDao(), analytics)

        val appState = AppState()
        state = appState
        catalog = ApiCatalogRepository(api, analytics)
        session = SessionController(sessionManager, appState)
        requests = RequestController(submitter, history, appState)
        initialized = true
    }
}
