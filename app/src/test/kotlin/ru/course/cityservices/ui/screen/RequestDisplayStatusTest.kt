package ru.course.cityservices.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.RequestSubmissionState
import kotlin.time.Instant

class RequestDisplayStatusTest {
    private val request = RequestResponse(
        id = 1L,
        userId = 7L,
        serviceId = 3L,
        status = "Создана",
        comment = "Road needs repair",
        address = "Main street, 12",
        createdAt = Instant.parse("2026-01-01T10:00:00Z"),
    )

    @Test
    fun `confirmed request displays its server status`() {
        assertEquals("Создана", request.displayStatus())
    }

    @Test
    fun `local or legacy request is not presented as confirmed`() {
        assertEquals("Не подтверждена", request.copy(submissionState = RequestSubmissionState.UNCONFIRMED).displayStatus())
        assertEquals("Не подтверждена", request.copy(submissionState = RequestSubmissionState.LEGACY).displayStatus())
    }
}
