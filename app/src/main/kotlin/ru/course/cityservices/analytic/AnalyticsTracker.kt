package ru.course.cityservices.analytic

import kotlinx.coroutines.CancellationException

fun interface AnalyticsLogger {
    fun log(event: String, params: Map<String, String>)
}

class AnalyticsTracker(private val logger: AnalyticsLogger) {

    private val buffer = mutableListOf<Pair<String, Long>>()

    fun track(event: String, params: Map<String, String> = emptyMap()) {
        try {
            logger.log(event, params)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Analytics must not change the result of an application operation.
        }
        buffer += event to System.currentTimeMillis()
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()
}
