package ru.course.cityservices.domain

interface RequestSubmissionSource {
    suspend fun submitRequest(serviceId: Long, comment: String, address: String): String?
}
