package ru.course.cityservices.data

import ru.course.cityservices.model.RequestResponse

interface RequestHistorySource {
    suspend fun loadLocalRequests(): List<RequestResponse>
    suspend fun refreshRequests(): String?
}
