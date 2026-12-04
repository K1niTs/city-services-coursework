package ru.course.cityservices.analytic

import android.util.Log

class AndroidAnalyticsLogger : AnalyticsLogger {
    override fun log(event: String, params: Map<String, String>) {
        Log.d("CityAnalytics", "$event $params")
    }
}
