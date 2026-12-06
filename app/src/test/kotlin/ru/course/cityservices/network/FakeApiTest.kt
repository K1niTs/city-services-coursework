package ru.course.cityservices.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class FakeApiTest {

    private val api = FakeApi()

    @Test
    fun `four requests are created successfully`() = runTest {
        repeat(4) { index ->
            val created = api.createRequest(
                userId = 1L,
                serviceId = 1L,
                comment = "Request ${index + 1}",
                address = "Main street, 12",
            )
            assertEquals("Создана", created.status)
        }
    }

    @Test
    fun `fifth request is accepted but its response times out`() = runTest {
        repeat(4) { index ->
            api.createRequest(1L, 1L, "Request ${index + 1}", "Main street, 12")
        }

        try {
            api.createRequest(1L, 1L, "Fifth request", "Main street, 12")
            fail("Expected a timeout")
        } catch (_: IOException) {
            // FakeApi accepts the request before simulating a lost response.
        }

        val requests = api.getRequests(userId = 1L)
        assertEquals(1, requests.count { it.comment == "Fifth request" })
    }

    @Test
    fun `catalog contains eight services`() = runTest {
        assertEquals(8, api.getServices().size)
    }

    @Test
    fun `request identifiers can be supplied across api instances`() = runTest {
        var nextId = 5000L
        val firstApi = FakeApi { nextId++ }
        val secondApi = FakeApi { nextId++ }

        val first = firstApi.createRequest(1L, 1L, "First request", "Main street, 12")
        val second = secondApi.createRequest(1L, 1L, "Second request", "Main street, 12")

        assertEquals(5000L, first.id)
        assertEquals(5001L, second.id)
    }

    @Test
    fun `retry with same client key returns accepted request without duplicate`() = runTest {
        repeat(4) { index ->
            api.createRequest(1L, 1L, "Request ${index + 1}", "Main street, 12")
        }
        try {
            api.createRequest(1L, 1L, "Fifth request", "Main street, 12", "client-key")
            fail("Expected a timeout")
        } catch (_: IOException) {
        }

        val retried = api.createRequest(1L, 1L, "Fifth request", "Main street, 12", "client-key")
        val matches = api.getRequests(1L).filter { it.clientRequestId == "client-key" }

        assertEquals(1, matches.size)
        assertEquals(retried.id, matches.single().id)
    }

    @Test
    fun `reusing a client key with different data is rejected`() = runTest {
        api.createRequest(1L, 1L, "First request", "Main street, 12", "client-key")
        try {
            api.createRequest(1L, 1L, "Different request", "Main street, 12", "client-key")
            fail("Expected conflicting request to be rejected")
        } catch (_: IllegalArgumentException) {
        }
        assertEquals(1, api.getRequests(1L).count { it.clientRequestId == "client-key" })
    }
}
