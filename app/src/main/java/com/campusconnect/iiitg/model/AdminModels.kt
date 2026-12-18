package com.campusconnect.iiitg.model

import com.google.firebase.Timestamp

enum class AdminRole(
    val key: String,
    val displayName: String,
    val shortLabel: String
) {
    DEAN("DEAN", "Dean (Academic / Student Affairs)", "Dean"),
    REGISTRAR("REGISTRAR", "Registrar / Academic Office", "Registrar"),
    CHIEF_WARDEN("CHIEF_WARDEN", "Chief Warden", "Chief Warden"),
    WARDEN("WARDEN", "Hostel Warden / Assoc. Warden", "Warden"),
    CARETAKER("CARETAKER", "Hostel Caretaker", "Caretaker"),
    MESS_ADMIN("MESS_ADMIN", "Mess Committee / Manager", "Mess Admin"),
    GRIEVANCE_CELL("GRIEVANCE_CELL", "Grievance & Maintenance Cell", "Grievance Cell"),
    SAC("SAC", "SAC / Student Activities Office", "SAC"),
    SUPER_ADMIN("SUPER_ADMIN", "IT Cell / Super Admin", "Super Admin");

    companion object {
        fun fromKey(raw: String?): AdminRole {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == normalized } ?: SUPER_ADMIN
        }
    }
}

object CampusScopes {
    val allScopes = listOf(
        "ALL",
        "Annex-1",
        "Annex-2A",
        "Annex-2B",
        "Old Boy's Hostel",
        "Girl's Hostel",
        "SAC",
        "Academic Block",
        "Campus"
    )
}

data class AdminProfile(
    val email: String = "",
    val name: String = "",
    val role: AdminRole = AdminRole.SUPER_ADMIN,
    val designation: String = "",
    val scope: String = "ALL",
    val phone: String = "",
    val isActive: Boolean = true,
    val isLegacyDoc: Boolean = false
) {
    val displayLabel: String
        get() = name.ifBlank { email.substringBefore("@") }

    val canManageLeaves: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.CHIEF_WARDEN,
            AdminRole.WARDEN,
            AdminRole.CARETAKER
        )

    val canManageMess: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.MESS_ADMIN
        )

    val canManageGrievances: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.CHIEF_WARDEN,
            AdminRole.WARDEN,
            AdminRole.CARETAKER,
            AdminRole.GRIEVANCE_CELL,
            AdminRole.SAC
        )

    val canManageNotices: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.REGISTRAR,
            AdminRole.CHIEF_WARDEN,
            AdminRole.SAC
        )

    val canManageCalendar: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.REGISTRAR,
            AdminRole.SAC
        )

    val canManageCampusDirectory: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.REGISTRAR
        )

    val canManageHostelDirectory: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.CHIEF_WARDEN,
            AdminRole.WARDEN,
            AdminRole.CARETAKER
        )

    val canManageAdmins: Boolean
        get() = role == AdminRole.SUPER_ADMIN

    val canManageStudents: Boolean
        get() = role == AdminRole.SUPER_ADMIN

    val canViewStudents: Boolean
        get() = isActive

    val canManagePortalControls: Boolean
        get() = role == AdminRole.SUPER_ADMIN

    val canViewAuditLogs: Boolean
        get() = role in setOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.DEAN,
            AdminRole.REGISTRAR
        )

    val canManageCampusData: Boolean
        get() = canManageCalendar || canManageCampusDirectory || canManageHostelDirectory
}

data class AuditLogEntry(
    val id: String = "",
    val actorEmail: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    val timestamp: Timestamp = Timestamp.now()
)
