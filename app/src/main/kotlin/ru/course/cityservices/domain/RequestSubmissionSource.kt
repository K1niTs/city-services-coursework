package ru.course.cityservices.domain

interface RequestSubmissionSource {
    suspend fun submitRequest(serviceId: Long, comment: String, address: String): RequestSubmissionResult
}

sealed interface RequestSubmissionResult {
    data object Created : RequestSubmissionResult
    data class Invalid(val commentError: String?, val addressError: String?) : RequestSubmissionResult
    data object Unconfirmed : RequestSubmissionResult
    data object SessionChanged : RequestSubmissionResult
}
