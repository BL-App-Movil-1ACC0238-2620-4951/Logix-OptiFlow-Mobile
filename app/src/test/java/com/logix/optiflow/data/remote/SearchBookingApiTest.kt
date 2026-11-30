package com.logix.optiflow.data.remote

import com.logix.optiflow.data.mapper.searchbooking.toDomain
import com.logix.optiflow.data.remote.api.searchbooking.SearchBookingApi
import com.logix.optiflow.data.remote.dto.searchbooking.BookAppointmentRequest
import com.logix.optiflow.data.remote.dto.searchbooking.LoginRequest
import com.logix.optiflow.data.remote.dto.searchbooking.RegisterPatientRequest
import com.logix.optiflow.data.remote.dto.searchbooking.UpdateAppointmentStatusRequest
import com.logix.optiflow.data.remote.dto.searchbooking.UpdatePatientProfileRequest
import com.logix.optiflow.domain.model.searchbooking.location
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** Contrato de búsqueda, registro, sesión y citas con `/api/v1`. */
class SearchBookingApiTest {
    private val backend = ApiTestServer()
    private lateinit var api: SearchBookingApi

    private val patientId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val storeId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    private val slotId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    private val appointmentId = UUID.fromString("44444444-4444-4444-4444-444444444444")

    private val appointmentJson =
        """{"id":"$appointmentId","patientId":"$patientId","opticalStoreId":"$storeId","timeSlotId":"$slotId",
           "status":"SCHEDULED","startDateTime":"2026-12-01T14:00:00Z","endDateTime":"2026-12-01T14:30:00Z",
           "createdAt":"2026-11-30T10:00:00Z","updatedAt":null}"""

    @Before
    fun setUp() {
        backend.start()
        api = backend.api(SearchBookingApi::class.java)
    }

    @After
    fun tearDown() = backend.shutdown()

    @Suppress("UNCHECKED_CAST")
    private fun RecordedRequest.json(): Map<String, Any?> =
        backend.moshi.adapter(Map::class.java).fromJson(body.readUtf8()) as Map<String, Any?>

    @Test
    fun `sign in posts the credentials and reads the session`() = runTest {
        backend.respond(body = """{"token":"jwt","expiresAt":"2026-12-01T00:00:00Z","userId":"$patientId","role":"PATIENT"}""")

        val session = api.login(LoginRequest("patient@optiflow.test", "secret-123"))

        val request = backend.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/auth/tokens", request.path)
        assertEquals(mapOf("email" to "patient@optiflow.test", "password" to "secret-123"), request.json())
        assertEquals("jwt", session.token)
        assertEquals(patientId, session.userId)
        assertEquals("PATIENT", session.role)
        assertEquals(Instant.parse("2026-12-01T00:00:00Z"), session.expiresAt)
    }

    @Test
    fun `wrong credentials arrive as an http error`() = runTest {
        backend.respond(code = 401, body = """{"message":"The credentials are invalid."}""")

        val error = runCatching { api.login(LoginRequest("patient@optiflow.test", "wrong")) }.exceptionOrNull()

        assertTrue(error is HttpException)
        assertEquals(401, (error as HttpException).code())
    }

    @Test
    fun `sign up sends the patient data`() = runTest {
        backend.respond(
            code = 201,
            body = """{"id":"$patientId","name":"Valeria","email":"v@optiflow.test","phone":"987654321","createdAt":"2026-11-30T10:00:00Z"}""",
        )

        val patient = api.registerPatient(RegisterPatientRequest("Valeria", "v@optiflow.test", "987654321", "secret-123", "1995-04-12")).toDomain()

        val request = backend.server.takeRequest()
        assertEquals("/api/v1/patients", request.path)
        assertEquals("1995-04-12", request.json()["birthDate"])
        assertEquals(patientId, patient.id)
        assertNull(patient.birthDate)
    }

    @Test
    fun `nearby search sends the location and radius`() = runTest {
        backend.respond(
            body = """[{"id":"$storeId","name":"OptiFlow Miraflores","address":"Av. Larco 345","phone":"014445566",
                       "rating":4.6,"status":"ACTIVE","latitude":-12.1211,"longitude":-77.0297},
                      {"id":"$slotId","name":"Sin mapa","address":"-","phone":"-","rating":null,"status":"ACTIVE"}]""",
        )

        val stores = api.listOpticalStores(latitude = -12.12, longitude = -77.03, radiusKm = 5.0).map { it.toDomain() }

        assertEquals("/api/v1/optical-stores?lat=-12.12&lng=-77.03&radiusKm=5.0", backend.server.takeRequest().path)
        assertEquals("OptiFlow Miraflores", stores[0].name)
        assertEquals(-12.1211, stores[0].location!!.latitude, 0.0)
        assertNull(stores[1].location)
    }

    @Test
    fun `booking sends patient, store and time slot`() = runTest {
        backend.respond(code = 201, body = appointmentJson)

        val appointment = api.bookAppointment(BookAppointmentRequest(patientId, storeId, slotId)).toDomain()

        val request = backend.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/appointments", request.path)
        assertEquals(
            mapOf("patientId" to "$patientId", "opticalStoreId" to "$storeId", "timeSlotId" to "$slotId"),
            request.json(),
        )
        assertEquals("SCHEDULED", appointment.status)
        assertEquals(Instant.parse("2026-12-01T14:00:00Z"), appointment.startDateTime)
    }

    @Test
    fun `a taken time slot arrives as a conflict`() = runTest {
        backend.respond(code = 409, body = """{"message":"The selected time slot is no longer available."}""")

        val error = runCatching { api.bookAppointment(BookAppointmentRequest(patientId, storeId, slotId)) }.exceptionOrNull()

        assertEquals(409, (error as HttpException).code())
    }

    @Test
    fun `cancelling patches the appointment status`() = runTest {
        backend.respond(body = appointmentJson.replace("SCHEDULED", "CANCELLED"))

        val appointment = api.updateAppointmentStatus(appointmentId, UpdateAppointmentStatusRequest("CANCELLED"))

        val request = backend.server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/appointments/$appointmentId/status", request.path)
        assertEquals(mapOf("status" to "CANCELLED"), request.json())
        assertEquals("CANCELLED", appointment.status)
    }

    @Test
    fun `the store agenda is read by day`() = runTest {
        backend.respond(body = "[$appointmentJson]")

        val agenda = api.getStoreAgenda(storeId, "2026-12-01")

        assertEquals("/api/v1/appointments?opticalStoreId=$storeId&date=2026-12-01", backend.server.takeRequest().path)
        assertEquals(1, agenda.size)
    }

    @Test
    fun `the profile update does not send email or password`() = runTest {
        backend.respond(
            body = """{"id":"$patientId","name":"Valeria M.","email":"v@optiflow.test","phone":"912345678","birthDate":"1995-04-12","createdAt":null}""",
        )

        val patient = api.updatePatientProfile(patientId, UpdatePatientProfileRequest("Valeria M.", "912345678", "1995-04-12")).toDomain()

        val request = backend.server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/patients/$patientId", request.path)
        val body = request.json()
        assertFalse(body.containsKey("email"))
        assertFalse(body.containsKey("password"))
        assertEquals("1995-04-12", patient.birthDate)
    }
}
