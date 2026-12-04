package ru.course.cityservices.analytic

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsTrackerTest {

    @Test
    fun `records event and sends its parameters to logger`() {
        val logged = mutableListOf<Pair<String, Map<String, String>>>()
        val tracker = AnalyticsTracker { event, params -> logged += event to params }

        tracker.track("service_opened", mapOf("id" to "42"))

        assertEquals(listOf("service_opened" to mapOf("id" to "42")), logged)
        assertEquals(listOf("service_opened"), tracker.recentEvents().map { it.first })
    }
}
