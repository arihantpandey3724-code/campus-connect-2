package com.campusconnect.iiitg

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.viewmodel.AdminViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminModelsAndViewModelTest {

    @Test
    fun adminRole_fromKey_mapsKnownAndFallsBackToSuperAdmin() {
        assertEquals(AdminRole.WARDEN, AdminRole.fromKey("warden"))
        assertEquals(AdminRole.MESS_ADMIN, AdminRole.fromKey("MESS_ADMIN"))
        assertEquals(AdminRole.SUPER_ADMIN, AdminRole.fromKey(null))
        assertEquals(AdminRole.SUPER_ADMIN, AdminRole.fromKey("unknown"))
    }

    @Test
    fun adminProfile_permissionsMatchRoleBoundaries() {
        val messAdmin = AdminProfile(email = "mess@iiitg.ac.in", role = AdminRole.MESS_ADMIN, scope = "ALL")
        assertTrue(messAdmin.canManageMess)
        assertFalse(messAdmin.canManageLeaves)
        assertFalse(messAdmin.canManageGrievances)
        assertFalse(messAdmin.canManageAdmins)

        val warden = AdminProfile(email = "w1@iiitg.ac.in", role = AdminRole.WARDEN, scope = "Annex-2A")
        assertTrue(warden.canManageLeaves)
        assertTrue(warden.canManageGrievances)
        assertTrue(warden.canManageHostelDirectory)
        assertFalse(warden.canManageMess)
        assertFalse(warden.canManageAdmins)

        val superAdmin = AdminProfile(email = "it@iiitg.ac.in", role = AdminRole.SUPER_ADMIN, scope = "ALL")
        assertTrue(superAdmin.canManageAdmins)
        assertTrue(superAdmin.canViewAuditLogs)
        assertTrue(superAdmin.canManageMess)
    }

    @Test
    fun filterGrievancesForProfile_scopesWardenToOwnAnnex() {
        val warden = AdminProfile(email = "w1@iiitg.ac.in", role = AdminRole.WARDEN, scope = "Annex-2A")
        val items = listOf(
            mapOf("category" to "Boy's Hostel", "annex" to "Annex-2A"),
            mapOf("category" to "Boy's Hostel", "annex" to "Annex-1"),
            mapOf("category" to "SAC", "annex" to "Campus")
        )
        val filtered = AdminViewModel.filterGrievancesForProfile(items, warden)
        assertEquals(1, filtered.size)
        assertEquals("Annex-2A", filtered.first()["annex"])
    }

    @Test
    fun computeRebateDays_andCsvExport_workAccurately() {
        assertEquals(5L, AdminViewModel.computeRebateDays("2026-12-20", "2026-12-24"))
        assertEquals(1L, AdminViewModel.computeRebateDays("2026-12-20", "2026-12-20"))
        assertNull(AdminViewModel.computeRebateDays("2026-12-24", "2026-12-20"))

        val csv = AdminViewModel.buildApprovedRebatesCsv(
            listOf(
                mapOf(
                    "userEmail" to "s1@iiitg.ac.in",
                    "from" to "2026-12-20",
                    "to" to "2026-12-24",
                    "reason" to "Home visit",
                    "status" to "Approved",
                    "reviewedBy" to "mess@iiitg.ac.in"
                ),
                mapOf(
                    "userEmail" to "s2@iiitg.ac.in",
                    "from" to "2026-12-20",
                    "to" to "2026-12-22",
                    "reason" to "Trip",
                    "status" to "Pending"
                )
            )
        )
        assertTrue(csv.contains("s1@iiitg.ac.in,2026-12-20,2026-12-24,5,Home visit,mess@iiitg.ac.in"))
        assertFalse(csv.contains("s2@iiitg.ac.in"))
    }
}
