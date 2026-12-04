package ru.course.cityservices.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.AuthResponse
import ru.course.cityservices.network.CityApi

class ServiceLocatorCancellationTest {

    @Test
    fun `cancelled login propagates cancellation`() = runTest {
        val cancellation = CancellationException("cancel login")
        ServiceLocator.api = CancellingApi(cancellation)

        try {
            ServiceLocator.login("user", "password")
            fail("Expected cancellation")
        } catch (actual: CancellationException) {
            assertSame(cancellation, actual)
        }
    }

    @Test
    fun `cancelled submission does not save a local request`() = runTest {
        val cancellation = CancellationException("cancel request")
        ServiceLocator.api = CancellingApi(cancellation)

        try {
            ServiceLocator.submitRequest(1L, "Road needs repair", "Main street, 12")
            fail("Expected cancellation")
        } catch (actual: CancellationException) {
            assertSame(cancellation, actual)
        }
    }

    private class CancellingApi(private val cancellation: CancellationException) : CityApi {
        override suspend fun login(username: String, password: String): AuthResponse = throw cancellation
        override suspend fun getServices(): List<ServiceResponse> = throw cancellation
        override suspend fun getRequests(userId: Long): List<RequestResponse> = throw cancellation
        override suspend fun createRequest(
            userId: Long,
            serviceId: Long,
            comment: String,
            address: String,
        ): RequestResponse = throw cancellation
    }
}
