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
    clientRequestId = clientRequestId,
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
