package ru.course.cityservices.data

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.model.RequestSubmissionState
import kotlin.time.Instant

class RequestMappersTest {
    @Test
    fun `request keeps all fields when mapped through storage`() {
        val original = RequestResponse(
            id = 12L,
            userId = 7L,
            serviceId = 3L,
            status = "Unknown status",
            comment = "Road needs repair",
            address = "Main street, 12",
            createdAt = Instant.parse("2026-01-01T10:00:00Z"),
            clientRequestId = "client-key",
        )

        val entity = original.toEntity()
        assertEquals("client-key", entity.clientRequestId)
        assertEquals(
            RequestItem(
                original.id, original.userId, original.serviceId, original.status,
                original.comment, original.address, original.createdAt,
            ),
            entity.toItem(),
        )
        assertEquals(RequestSubmissionState.CONFIRMED, entity.toItem().submissionState)
        assertEquals(RequestSubmissionState.UNCONFIRMED, entity.copy(submissionState = RequestSubmissionState.UNCONFIRMED).toItem().submissionState)
        assertEquals(original.id, entity.toItem().id)
        assertEquals(original.status, entity.toItem().status)
    }
}
