package ru.course.cityservices.data

import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.model.ServiceItem
import ru.course.cityservices.network.CityApi

interface CatalogRepository {
    suspend fun loadServices(): List<ServiceItem>
    fun recordServiceOpened(serviceId: Long)
}

class ApiCatalogRepository(
    private val api: CityApi,
    private val analytics: AnalyticsTracker,
) : CatalogRepository {
    override suspend fun loadServices(): List<ServiceItem> {
        val services = api.getServices().map { it.toItem() }
        analytics.track("catalog_loaded", mapOf("count" to services.size.toString()))
        return services
    }

    override fun recordServiceOpened(serviceId: Long) {
        analytics.track("service_opened", mapOf("id" to serviceId.toString()))
    }
}
