package ru.course.cityservices.data

import ru.course.cityservices.model.RequestItem

interface RequestHistorySource {
    suspend fun loadLocalRequests(): List<RequestItem>
    suspend fun refreshRequests(): String?
}
