package ru.course.cityservices.analytic

fun interface AnalyticsLogger {
    fun log(event: String, params: Map<String, String>)
}

class AnalyticsTracker(private val logger: AnalyticsLogger) {

    private val buffer = mutableListOf<Pair<String, Long>>()

    fun track(event: String, params: Map<String, String> = emptyMap()) {
        logger.log(event, params)
        buffer += event to System.currentTimeMillis()
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()
}
