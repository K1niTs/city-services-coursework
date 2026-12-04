package ru.course.cityservices.data

import ru.course.cityservices.model.ServiceItem
import ru.course.cityservices.model.ServiceResponse

fun ServiceResponse.toItem(): ServiceItem = ServiceItem(
    id = id,
    title = title,
    description = description,
    category = category,
)
