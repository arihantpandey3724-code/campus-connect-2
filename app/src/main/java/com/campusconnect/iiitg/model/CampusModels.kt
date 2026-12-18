package com.campusconnect.iiitg.model

import com.google.firebase.Timestamp

object IIITGConstants {
    val programmes = listOf("B.Tech", "M.Tech", "Ph.D")
    val departments = listOf("CSE", "ECE", "HSS", "Mathematics", "Science")
    val hostels = listOf(
        "Annex-1",
        "Annex-2A",
        "Annex-2B",
        "Old Boy's Hostel",
        "Girl's Hostel",
        "Day Scholar"
    )
    val genders = listOf("Male", "Female", "Other")
    val messPlans = listOf("Regular", "Special", "Non-Mess")
    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    val parentRelations = listOf("Father", "Mother", "Guardian")
    val queryTopics = listOf(
        "General",
        "Parent Contact",
        "Dates / Duration",
        "Hostel / Room No.",
        "Reason / Supporting Info",
        "Location / Details"
    )
}

data class StudentProfile(
    val email: String = "",
    val rollNumber: String = "",
    val fullName: String = "",
    val programme: String = "B.Tech",
    val department: String = "CSE",
    val batchYear: String = "",
    val semester: String = "",
    val gender: String = "",
    val hostel: String = "Annex-1",
    val roomNumber: String = "",
    val messPlan: String = "Regular",
    val studentPhone: String = "",
    val parentName: String = "",
    val parentRelation: String = "Father",
    val parentPhone: String = "",
    val emergencyContact: String = "",
    val bloodGroup: String = "",
    val homeAddress: String = "",
    val isVerified: Boolean = false,
    val verifiedBy: String = "",
    val isActive: Boolean = true,
    val updatedAt: Timestamp = Timestamp.now()
) {
    val displayLabel: String
        get() = fullName.ifBlank { email.substringBefore("@") }

    val shortAcademicLine: String
        get() = listOfNotNull(
            rollNumber.takeIf { it.isNotBlank() },
            programme.takeIf { it.isNotBlank() },
            department.takeIf { it.isNotBlank() },
            batchYear.takeIf { it.isNotBlank() }?.let { "Batch $it" }
        ).joinToString(" • ")

    val hostelLine: String
        get() = if (roomNumber.isNotBlank()) "$hostel, Room $roomNumber" else hostel
}

data class PortalControls(
    val leavesFormEnabled: Boolean = true,
    val leavesClosedMessage: String = "Online Outstation Leave submissions are currently paused by Administration. Existing requests and query replies remain active.",
    val rebatesFormEnabled: Boolean = true,
    val rebatesClosedMessage: String = "Online Mess Rebate submissions are currently paused by Administration. Existing requests and query replies remain active.",
    val grievancesFormEnabled: Boolean = true,
    val grievancesClosedMessage: String = "Online Grievance submissions are currently paused by Administration. Existing tickets and query replies remain active.",
    val updatedBy: String = "",
    val updatedAt: Timestamp = Timestamp.now()
)

data class RequestQueryMessage(
    val id: String = "",
    val senderEmail: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val isFromAdmin: Boolean = false,
    val fieldRef: String = "General",
    val message: String = "",
    val timestamp: Timestamp = Timestamp.now()
)
