package ru.course.cityservices.data

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import kotlin.time.Instant

class RequestMappersTest {
    @Test
    fun `request keeps all fields when mapped to storage and back`() {
        val original = RequestResponse(
            id = 12L,
            userId = 7L,
            serviceId = 3L,
            status = "Unknown status",
            comment = "Road needs repair",
            address = "Main street, 12",
            createdAt = Instant.parse("2026-01-01T10:00:00Z"),
            submissionState = RequestSubmissionState.UNCONFIRMED,
        )

        val entity = original.toEntity()
        assertEquals(original, entity.toResponse())
        assertEquals(original.submissionState, entity.toItem().submissionState)
        assertEquals(original.id, entity.toItem().id)
        assertEquals(original.status, entity.toItem().status)
    }
}
