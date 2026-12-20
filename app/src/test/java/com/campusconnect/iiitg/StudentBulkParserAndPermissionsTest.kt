package com.campusconnect.iiitg

import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.model.StudentProfile
import com.campusconnect.iiitg.utils.StudentBulkParser
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StudentBulkParserAndPermissionsTest {

    @Test
    fun parseCsv_handlesAliasesQuotedValuesAndInvalidRows() {
        val csv = """
            email,roll_no,full_name,branch,hostel,room,mobile,homeAddress
            Aarav23B@iiitg.ac.in,230101045,Aarav Sharma,CSE,Annex-1,"B-204, Floor 2",9876543210,"Guwahati, Assam"
            bad-email,230101046,Invalid User,ECE,Annex-2A,101,9999999999,Delhi
            
            diya24m@iiitg.ac.in,240202011,Diya Sen,ECE,Girl's Hostel,G-12,9123456789,Kolkata
        """.trimIndent()

        val result = StudentBulkParser.parseCsv(csv)
        assertEquals(2, result.students.size)
        assertEquals(1, result.errors.size)

        val first = result.students[0]
        assertEquals("aarav23b@iiitg.ac.in", first.email)
        assertEquals("230101045", first.rollNumber)
        assertEquals("Aarav Sharma", first.fullName)
        assertEquals("CSE", first.department)
        assertEquals("B-204, Floor 2", first.roomNumber)
        assertEquals("Guwahati, Assam", first.homeAddress)
        assertTrue(first.isVerified)
    }

    @Test
    fun parseXml_supportsElementAndAttributeFormats() {
        val xml = """
            <students>
              <student>
                <email>Rohan23@iiitg.ac.in</email>
                <rollNumber>230101010</rollNumber>
                <fullName>Rohan Verma</fullName>
                <department>CSE</department>
                <hostel>Annex-2A</hostel>
                <roomNumber>C-102</roomNumber>
                <isVerified>false</isVerified>
              </student>
              <student email="neha23@iiitg.ac.in" rollNumber="230102020" fullName="Neha Roy" hostel="Girl's Hostel" roomNumber="G-09" />
            </students>
        """.trimIndent()

        val result = StudentBulkParser.parseByExtension(xml, "roll_list.xml")
        assertTrue(result.errors.isEmpty())
        assertEquals(2, result.students.size)
        assertEquals("rohan23@iiitg.ac.in", result.students[0].email)
        assertFalse(result.students[0].isVerified)
        assertEquals("neha23@iiitg.ac.in", result.students[1].email)
        assertEquals("Girl's Hostel", result.students[1].hostel)
        assertTrue(result.students[1].isVerified)
    }

    @Test
    fun parseXml_handlesMalformedXmlSafely() {
        val badXml = "<students><student><email>broken@iiitg.ac.in</email></students>"
        val result = StudentBulkParser.parseXml(badXml)
        assertTrue(result.students.isEmpty())
        assertFalse(result.errors.isEmpty())
    }

    @Test
    fun studentAndPortalControls_restrictedStrictlyToItCellSuperAdmin() {
        AdminRole.entries.forEach { role ->
            val profile = AdminProfile(email = "user@iiitg.ac.in", role = role, isActive = true)
            assertTrue(profile.canViewStudents)
            if (role == AdminRole.SUPER_ADMIN) {
                assertTrue(profile.canManageStudents)
                assertTrue(profile.canManagePortalControls)
            } else {
                assertFalse("Role $role must NOT manage students", profile.canManageStudents)
                assertFalse("Role $role must NOT manage portal controls", profile.canManagePortalControls)
            }
        }
    }

    @Test
    fun filterLeavesForProfile_usesJoinedStudentProfileHostel_andActiveQueueCountsQueries() {
        val warden = AdminProfile(email = "w2a@iiitg.ac.in", role = AdminRole.WARDEN, scope = "Annex-2A")
        val students = mapOf(
            "s1@iiitg.ac.in" to StudentProfile(email = "s1@iiitg.ac.in", hostel = "Annex-2A"),
            "s2@iiitg.ac.in" to StudentProfile(email = "s2@iiitg.ac.in", hostel = "Annex-1")
        )
        val leaves = listOf(
            mapOf("docId" to "l1", "userEmail" to "s1@iiitg.ac.in", "status" to "Query Raised"),
            mapOf("docId" to "l2", "userEmail" to "s2@iiitg.ac.in", "status" to "Pending"),
            mapOf("docId" to "l3", "userEmail" to "unknown@iiitg.ac.in", "status" to "Query Replied"),
            mapOf("docId" to "l4", "userEmail" to "s1@iiitg.ac.in", "status" to "Approved")
        )
        val filtered = AdminViewModel.filterLeavesForProfile(leaves, warden, students)
        assertEquals(listOf("l1", "l3", "l4"), filtered.map { it["docId"] })

        val uiState = AdminDashboardUiState(leaves = filtered)
        assertEquals(2, uiState.pendingLeavesCount) // Query Raised + Query Replied
    }

    @Test
    fun parseBytes_readsRealExcelXlsxWorkbook_withSharedStringsAndNumericRollNo() {
        val sharedStrings = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="6" uniqueCount="6">
              <si><t>email</t></si>
              <si><t>rollNumber</t></si>
              <si><t>fullName</t></si>
              <si><t>hostel</t></si>
              <si><t>aarav23@iiitg.ac.in</t></si>
              <si><t>Aarav Sharma</t></si>
            </sst>
        """.trimIndent()

        val sheet1 = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="B1" t="s"><v>1</v></c>
                  <c r="C1" t="s"><v>2</v></c>
                  <c r="D1" t="s"><v>3</v></c>
                </row>
                <row r="2">
                  <c r="A2" t="s"><v>4</v></c>
                  <c r="B2"><v>230101045.0</v></c>
                  <c r="C2" t="s"><v>5</v></c>
                  <c r="D2" t="inlineStr"><is><t>Annex-2A</t></is></c>
                </row>
              </sheetData>
            </worksheet>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zos.write(sharedStrings.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zos.write(sheet1.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val result = StudentBulkParser.parseBytes(baos.toByteArray(), "iiitg_students.xlsx")
        assertTrue(result.errors.isEmpty())
        assertEquals(1, result.students.size)
        val student = result.students.first()
        assertEquals("aarav23@iiitg.ac.in", student.email)
        assertEquals("230101045", student.rollNumber)
        assertEquals("Aarav Sharma", student.fullName)
        assertEquals("Annex-2A", student.hostel)
        assertTrue(student.isVerified)
    }

    @Test
    fun parseBytes_givesHelpfulMessageOnLegacyBinaryXls() {
        val fakeOle2Header = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(), 0x00, 0x00)
        val result = StudentBulkParser.parseBytes(fakeOle2Header, "old_sheet.xls")
        assertTrue(result.students.isEmpty())
        assertTrue(result.errors.first().contains(".xlsx"))
    }
}
