package com.logix.optiflow.data.remote

import com.logix.optiflow.data.mapper.production.toDomain
import com.logix.optiflow.data.remote.api.production.ProductionApi
import com.logix.optiflow.data.remote.dto.production.NotifyDelayRequest
import com.logix.optiflow.data.remote.dto.production.UpdateWorkOrderStatusRequest
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Contrato del taller: orden de trabajo, cambio de estado y retrasos. */
class ProductionApiTest {
    private val backend = ApiTestServer()
    private lateinit var api: ProductionApi
    private val orderId = UUID.fromString("55555555-5555-5555-5555-555555555555")

    private val orderJson =
        """{"id":"$orderId","patientId":null,"status":"IN_WORKSHOP","estimatedDeliveryDate":"2026-12-05","delayed":false,
           "technician":{"id":"66666666-6666-6666-6666-666666666666","name":"Jorge"},
           "lenses":[{"id":"77777777-7777-7777-7777-777777777777","specifications":"OD -1.25","completed":true},
                     {"id":null,"specifications":"OI -1.00"}],
           "statusHistory":[{"status":"PENDING","changedAt":"2026-11-29T15:00:00Z"},{"status":"IN_WORKSHOP","changedAt":"2026-11-30T09:00:00Z"}],
           "updatedAt":"2026-11-30T09:00:00Z","createdAt":"2026-11-29T15:00:00Z"}"""

    @Before
    fun setUp() {
        backend.start()
        api = backend.api(ProductionApi::class.java)
    }

    @After
    fun tearDown() = backend.shutdown()

    @Test
    fun `reads the work order with lenses and history`() = runTest {
        backend.respond(body = orderJson)

        val order = api.getWorkOrder(orderId).toDomain()

        assertEquals("/api/v1/work-orders/$orderId", backend.server.takeRequest().path)
        assertEquals("IN_WORKSHOP", order.status)
        assertEquals("Jorge", order.technician?.name)
        assertNull(order.laboratory)
        assertEquals(listOf(true, false), order.lenses.map { it.completed })
        assertEquals(listOf("PENDING", "IN_WORKSHOP"), order.statusHistory.map { it.status })
    }

    @Test
    fun `moving a stage patches only the status`() = runTest {
        backend.respond(body = """{"id":"$orderId","status":"QUALITY_CONTROL","updatedAt":"2026-11-30T11:00:00Z"}""")

        val result = api.updateStatus(orderId, UpdateWorkOrderStatusRequest("QUALITY_CONTROL"))

        val request = backend.server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/work-orders/$orderId/status", request.path)
        assertEquals("""{"status":"QUALITY_CONTROL"}""", request.body.readUtf8())
        assertEquals("QUALITY_CONTROL", result.status)
    }

    @Test
    fun `a delay sends the reason and the new date`() = runTest {
        backend.respond(body = orderJson.replace("\"delayed\":false", "\"delayed\":true"))

        val order = api.notifyDelay(orderId, NotifyDelayRequest("Lente fuera de stock", "2026-12-08")).toDomain()

        val request = backend.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/work-orders/$orderId/delays", request.path)
        assertEquals("""{"reason":"Lente fuera de stock","newEstimatedDeliveryDate":"2026-12-08"}""", request.body.readUtf8())
        assertTrue(order.delayed)
    }
}
