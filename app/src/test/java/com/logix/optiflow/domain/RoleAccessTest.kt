package com.logix.optiflow.domain

import com.logix.optiflow.domain.model.searchbooking.PatientSession
import com.logix.optiflow.domain.model.searchbooking.StaffRole
import com.logix.optiflow.presentation.staff.StaffFeature
import com.logix.optiflow.presentation.staff.can
import com.logix.optiflow.presentation.staff.features
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cada rol del personal ve solo las secciones que el backend le permite usar. */
class RoleAccessTest {
    @Test
    fun `optometrist works with agenda, patients and clinical care`() {
        assertEquals(setOf(StaffFeature.AGENDA, StaffFeature.PATIENTS, StaffFeature.CLINICAL), StaffRole.OPTOMETRIST.features)
    }

    @Test
    fun `sales advisor sells but does not see clinical care or reports`() {
        val role = StaffRole.SALES_ADVISOR
        assertTrue(role.can(StaffFeature.QUOTES))
        assertTrue(role.can(StaffFeature.SALES))
        assertTrue(role.can(StaffFeature.STOCK))
        assertFalse(role.can(StaffFeature.CLINICAL))
        assertFalse(role.can(StaffFeature.REPORTS))
    }

    @Test
    fun `technician only sees production`() {
        assertEquals(setOf(StaffFeature.PRODUCTION), StaffRole.TECHNICIAN.features)
    }

    @Test
    fun `only the admin manages staff and opens reports`() {
        assertEquals(StaffFeature.entries.toSet(), StaffRole.ADMIN.features)
        StaffRole.entries.filter { it != StaffRole.ADMIN }.forEach { role ->
            assertFalse(role.can(StaffFeature.MANAGEMENT))
            assertFalse(role.can(StaffFeature.REPORTS))
        }
    }

    @Test
    fun `without a staff role there is no staff section`() {
        val role: StaffRole? = null
        assertTrue(role.features.isEmpty())
    }

    @Test
    fun `the role from the sign in response is recognized`() {
        assertEquals(StaffRole.SALES_ADVISOR, StaffRole.from("SALES_ADVISOR"))
        assertNull(StaffRole.from("PATIENT"))
        assertNull(StaffRole.from(null))
    }

    @Test
    fun `a session knows if it belongs to a patient or to staff`() {
        val id = UUID.randomUUID()
        val patient = PatientSession(id, "jwt", "Valeria", "patient@optiflow.test")
        val admin = PatientSession(id, "jwt", "Ana", "admin@optiflow.test", role = "ADMIN")

        assertTrue(patient.isPatient)
        assertNull(patient.staffRole)
        assertFalse(admin.isPatient)
        assertEquals(StaffRole.ADMIN, admin.staffRole)
    }
}
