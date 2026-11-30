package com.logix.optiflow.domain

import com.logix.optiflow.domain.model.production.WorkOrderStatus
import com.logix.optiflow.domain.model.searchbooking.GeoPoint
import com.logix.optiflow.domain.usecase.searchbooking.PublishTimeSlotsUseCase
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRulesTest {
    private val lima = ZoneId.of("America/Lima")
    private val day = LocalDate.of(2026, 12, 1)

    @Test
    fun `work orders follow the workshop stages in order`() {
        assertEquals(WorkOrderStatus.IN_WORKSHOP, WorkOrderStatus.next(WorkOrderStatus.PENDING))
        assertEquals(WorkOrderStatus.QUALITY_CONTROL, WorkOrderStatus.next(WorkOrderStatus.IN_WORKSHOP))
        assertEquals(WorkOrderStatus.READY_FOR_DELIVERY, WorkOrderStatus.next(WorkOrderStatus.QUALITY_CONTROL))
        assertEquals(WorkOrderStatus.DELIVERED, WorkOrderStatus.next(WorkOrderStatus.READY_FOR_DELIVERY))
    }

    @Test
    fun `a delivered work order has no next stage`() {
        assertNull(WorkOrderStatus.next(WorkOrderStatus.DELIVERED))
    }

    @Test
    fun `the distance to the same point is zero`() {
        val point = GeoPoint(-12.1211, -77.0297)
        assertEquals(0.0, point.distanceKmTo(point), 0.0001)
    }

    @Test
    fun `the distance between Miraflores and San Isidro is about three kilometers`() {
        val miraflores = GeoPoint(-12.1211, -77.0297)
        val sanIsidro = GeoPoint(-12.0977, -77.0365)
        val km = miraflores.distanceKmTo(sanIsidro)
        assertTrue("$km km", km in 2.5..3.0)
        assertEquals(km, sanIsidro.distanceKmTo(miraflores), 0.0001)
    }

    @Test
    fun `a morning is split into thirty minute slots in Lima time`() {
        val slots = PublishTimeSlotsUseCase.slotsFor(day, LocalTime.of(9, 0), LocalTime.of(11, 0), 30, lima)

        assertEquals(4, slots.size)
        assertEquals(day.atTime(9, 0).atZone(lima).toInstant(), slots.first().first)
        assertEquals(day.atTime(11, 0).atZone(lima).toInstant(), slots.last().second)
        slots.forEach { (start, end) -> assertEquals(Duration.ofMinutes(30), Duration.between(start, end)) }
    }

    @Test
    fun `a slot that does not fit before the end is not published`() {
        val slots = PublishTimeSlotsUseCase.slotsFor(day, LocalTime.of(9, 0), LocalTime.of(10, 10), 30, lima)
        assertEquals(2, slots.size)
    }

    @Test
    fun `a range shorter than one slot gives no slots`() {
        val slots = PublishTimeSlotsUseCase.slotsFor(day, LocalTime.of(9, 0), LocalTime.of(9, 20), 30, lima)
        assertTrue(slots.isEmpty())
    }

    @Test
    fun `slots do not wrap past midnight`() {
        val slots = PublishTimeSlotsUseCase.slotsFor(day, LocalTime.of(23, 0), LocalTime.of(23, 59), 30, lima)
        assertEquals(1, slots.size)
    }
}
