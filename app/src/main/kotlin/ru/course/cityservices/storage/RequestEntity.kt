package ru.course.cityservices.storage

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.course.cityservices.model.RequestSubmissionState
import kotlin.time.Instant

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    @ColumnInfo(defaultValue = "'LEGACY'")
    val submissionState: String = RequestSubmissionState.CONFIRMED,
    val clientRequestId: String? = null,
)
