package ru.course.cityservices.model

import kotlin.time.Instant

data class ServiceResponse(
    val id: Long,
    val title: String,
    val description: String,
    val category: String
)

data class ServiceItem(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
)

data class RequestResponse(
    val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    val clientRequestId: String? = null,
)

data class RequestItem(
    val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    val submissionState: String = RequestSubmissionState.CONFIRMED,
)

object RequestSubmissionState {
    const val CONFIRMED = "CONFIRMED"
    const val UNCONFIRMED = "UNCONFIRMED"
    const val LEGACY = "LEGACY"
}

data class NotificationItem(
    val id: Long,
    val requestId: Long,
    val text: String,
    val createdAt: Instant,
    val isRead: Boolean = false,
)
