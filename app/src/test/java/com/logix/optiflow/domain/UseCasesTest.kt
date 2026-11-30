package com.logix.optiflow.domain

import com.logix.optiflow.domain.model.inventory.FrameModel
import com.logix.optiflow.domain.model.inventory.StockItem
import com.logix.optiflow.domain.model.inventory.StockMovement
import com.logix.optiflow.domain.model.inventory.Supplier
import com.logix.optiflow.domain.model.searchbooking.Appointment
import com.logix.optiflow.domain.model.searchbooking.StaffMember
import com.logix.optiflow.domain.model.searchbooking.TimeSlot
import com.logix.optiflow.domain.repository.inventory.FrameModelRepository
import com.logix.optiflow.domain.repository.inventory.InventoryRepository
import com.logix.optiflow.domain.repository.searchbooking.AppointmentRepository
import com.logix.optiflow.domain.repository.searchbooking.StaffMemberRepository
import com.logix.optiflow.domain.usecase.inventory.AddFrameModelUseCase
import com.logix.optiflow.domain.usecase.inventory.InitialStock
import com.logix.optiflow.domain.usecase.inventory.InitialStockFailed
import com.logix.optiflow.domain.usecase.searchbooking.GetFirstAvailableSlotsUseCase
import com.logix.optiflow.domain.usecase.searchbooking.GetStaffMembersUseCase
import com.logix.optiflow.domain.usecase.searchbooking.GetStoreTimeSlotsUseCase
import com.logix.optiflow.domain.usecase.searchbooking.PublishTimeSlotsUseCase
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class UseCasesTest {
    private val storeA = UUID.randomUUID()
    private val storeB = UUID.randomUUID()
    private val storeC = UUID.randomUUID()
    private val now = Instant.now()

    private fun slot(store: UUID, start: Instant, status: String = "AVAILABLE") =
        TimeSlot(UUID.randomUUID(), store, start, start.plus(30, ChronoUnit.MINUTES), status)

    /** Turnos por óptica; solo implementa lo que usan los casos de uso probados. */
    private class FakeAppointments(private val slots: Map<UUID, List<TimeSlot>>) : AppointmentRepository {
        var published: List<Pair<Instant, Instant>>? = null

        override suspend fun getAvailability(opticalStoreId: UUID) =
            slots[opticalStoreId]?.let { Result.success(it) } ?: Result.failure(IOException("offline"))

        override suspend fun getTimeSlots(opticalStoreId: UUID) = getAvailability(opticalStoreId)

        override suspend fun publishTimeSlots(opticalStoreId: UUID, slots: List<Pair<Instant, Instant>>): Result<List<TimeSlot>> {
            published = slots
            return Result.success(slots.map { (start, end) -> TimeSlot(UUID.randomUUID(), opticalStoreId, start, end, "AVAILABLE") })
        }

        override suspend fun bookAppointment(opticalStoreId: UUID, timeSlotId: UUID, patientId: UUID?): Result<Appointment> = TODO()

        override suspend fun getPatientAppointments(patientId: UUID): Result<List<Appointment>> = TODO()

        override suspend fun getStoreAgenda(opticalStoreId: UUID, date: LocalDate): Result<List<Appointment>> = TODO()

        override suspend fun cancelAppointment(appointmentId: UUID): Result<Unit> = TODO()

        override suspend fun completeAppointment(appointmentId: UUID): Result<Unit> = TODO()
    }

    @Test
    fun `the first available slot skips past slots and stores without slots`() = runTest {
        val soon = now.plus(1, ChronoUnit.HOURS)
        val later = now.plus(1, ChronoUnit.DAYS)
        val repository =
            FakeAppointments(
                mapOf(
                    storeA to listOf(slot(storeA, later), slot(storeA, now.minus(1, ChronoUnit.HOURS)), slot(storeA, soon)),
                    storeB to listOf(slot(storeB, now.minus(2, ChronoUnit.HOURS))),
                ),
            )

        val first = GetFirstAvailableSlotsUseCase(repository)(listOf(storeA, storeB, storeC, storeA))

        assertEquals(mapOf(storeA to soon), first)
    }

    @Test
    fun `store slots are shown in time order`() = runTest {
        val times = listOf(3L, 1L, 2L).map { now.plus(it, ChronoUnit.HOURS) }
        val repository = FakeAppointments(mapOf(storeA to times.map { slot(storeA, it) }))

        val slots = GetStoreTimeSlotsUseCase(repository)(storeA).getOrThrow()

        assertEquals(times.sorted(), slots.map { it.startDateTime })
    }

    @Test
    fun `publishing a day sends every slot together`() = runTest {
        val repository = FakeAppointments(emptyMap())

        val result = PublishTimeSlotsUseCase(repository)(storeA, LocalDate.of(2026, 12, 1), LocalTime.of(9, 0), LocalTime.of(10, 0), 20, ZoneId.of("America/Lima"))

        assertEquals(3, result.getOrThrow().size)
        assertEquals(3, repository.published?.size)
    }

    @Test
    fun `staff members are sorted by name ignoring case`() = runTest {
        val repository =
            object : StaffMemberRepository {
                override suspend fun getStaffMembers(opticalStoreId: UUID?) =
                    Result.success(listOf("lucía", "Ana", "Jorge").map { StaffMember(UUID.randomUUID(), storeA, it, "$it@optiflow.test", "OPTOMETRIST") })

                override suspend fun getStaffMember(id: UUID): Result<StaffMember> = TODO()

                override suspend fun register(name: String, email: String, password: String, opticalStoreId: UUID, role: String): Result<StaffMember> = TODO()

                override suspend fun assignRole(id: UUID, role: String): Result<StaffMember> = TODO()

                override suspend fun updateStatus(id: UUID, active: Boolean): Result<StaffMember> = TODO()
            }

        val names = GetStaffMembersUseCase(repository)(storeA).getOrThrow().map { it.name }

        assertEquals(listOf("Ana", "Jorge", "lucía"), names)
    }

    private val frame = FrameModel(UUID.randomUUID(), "OAK-001", "Oakley Pitchman", "Metal", "RECTANGULAR", "Negro", 450.0, "PEN", null, null)

    private class FakeFrames(private val result: Result<FrameModel>) : FrameModelRepository {
        override suspend fun addFrame(sku: String, name: String, material: String?, shape: String?, color: String?, price: Double) = result

        override suspend fun getFrameCatalog(): Result<List<FrameModel>> = TODO()

        override suspend fun getFrame(sku: String, opticalStoreId: UUID?): Result<FrameModel> = TODO()

        override suspend fun getStoreStock(opticalStoreId: UUID): Result<Map<String, Int>> = TODO()

        override suspend fun updatePrice(sku: String, price: Double): Result<FrameModel> = TODO()
    }

    private class FakeInventory(private val result: Result<StockMovement>) : InventoryRepository {
        var replenished: Triple<String, Int, Int?>? = null

        override suspend fun replenish(opticalStoreId: UUID, sku: String, supplierId: UUID, quantity: Int, minimumStock: Int?): Result<StockMovement> {
            replenished = Triple(sku, quantity, minimumStock)
            return result
        }

        override suspend fun getStock(opticalStoreId: UUID): Result<List<StockItem>> = TODO()

        override suspend fun getMovements(opticalStoreId: UUID, from: LocalDate, to: LocalDate, sku: String?): Result<List<StockMovement>> = TODO()

        override suspend fun getLowStockAlerts(opticalStoreId: UUID): Result<List<StockItem>> = TODO()

        override suspend fun getSuppliers(): Result<List<Supplier>> = TODO()

        override suspend fun registerSupplier(name: String, contact: String?): Result<Supplier> = TODO()
    }

    private val movement = StockMovement(UUID.randomUUID(), now, "OAK-001", "Oakley Pitchman", true, null, 5)
    private val initialStock = InitialStock(storeA, UUID.randomUUID(), 5, 2)

    private suspend fun addFrame(frames: FakeFrames, inventory: FakeInventory, stock: InitialStock?) =
        AddFrameModelUseCase(frames, inventory)("OAK-001", "Oakley Pitchman", "Metal", "RECTANGULAR", "Negro", 450.0, stock)

    @Test
    fun `a new frame enters the store stock with its initial units`() = runTest {
        val inventory = FakeInventory(Result.success(movement))

        val result = addFrame(FakeFrames(Result.success(frame)), inventory, initialStock)

        assertSame(frame, result.getOrThrow())
        assertEquals(Triple("OAK-001", 5, 2), inventory.replenished)
    }

    @Test
    fun `without initial stock the frame is only added to the catalog`() = runTest {
        val inventory = FakeInventory(Result.success(movement))

        addFrame(FakeFrames(Result.success(frame)), inventory, null)

        assertNull(inventory.replenished)
    }

    @Test
    fun `if the catalog rejects the frame the stock is not touched`() = runTest {
        val inventory = FakeInventory(Result.success(movement))

        val result = addFrame(FakeFrames(Result.failure(IOException("409"))), inventory, initialStock)

        assertTrue(result.exceptionOrNull() is IOException)
        assertNull(inventory.replenished)
    }

    @Test
    fun `if the initial stock fails the created frame is still reported`() = runTest {
        val result = addFrame(FakeFrames(Result.success(frame)), FakeInventory(Result.failure(IOException("offline"))), initialStock)

        val error = result.exceptionOrNull()
        assertTrue(error is InitialStockFailed)
        assertSame(frame, (error as InitialStockFailed).frame)
    }
}
