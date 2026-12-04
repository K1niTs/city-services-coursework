package ru.course.cityservices.data

import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.storage.RequestEntity

fun RequestResponse.toEntity(): RequestEntity = RequestEntity(
    id = id,
    userId = userId,
    serviceId = serviceId,
    status = status,
    comment = comment,
    address = address,
    createdAt = createdAt,
    submissionState = submissionState,
)

fun RequestEntity.toResponse(): RequestResponse = RequestResponse(
    id = id,
    userId = userId,
    serviceId = serviceId,
    status = status,
    comment = comment,
    address = address,
    createdAt = createdAt,
    submissionState = submissionState,
)

fun RequestEntity.toItem(): RequestItem = RequestItem(
    id = id,
    userId = userId,
    serviceId = serviceId,
    status = status,
    comment = comment,
    address = address,
    createdAt = createdAt,
    submissionState = submissionState,
)
