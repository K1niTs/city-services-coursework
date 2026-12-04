package ru.course.cityservices.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.network.FakeApi

class ApiCatalogRepositoryTest {
    @Test
    fun `catalog operations return services and record events`() = runTest {
        val events = mutableListOf<Pair<String, Map<String, String>>>()
        val analytics = AnalyticsTracker { event, params -> events += event to params }
        val catalog = ApiCatalogRepository(FakeApi(), analytics)

        val services = catalog.loadServices()
        catalog.recordServiceOpened(services.first().id)

        assertEquals(8, services.size)
        assertEquals(
            listOf("catalog_loaded" to mapOf("count" to "8"), "service_opened" to mapOf("id" to "1")),
            events,
        )
    }
}
