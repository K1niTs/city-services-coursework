package ru.course.cityservices.data

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.model.ServiceItem
import ru.course.cityservices.model.ServiceResponse

class ServiceMappersTest {
    @Test
    fun `catalog response maps to service item`() {
        val response = ServiceResponse(7L, "Lighting", "Broken lamp", "Yard")
        assertEquals(ServiceItem(7L, "Lighting", "Broken lamp", "Yard"), response.toItem())
    }
}
