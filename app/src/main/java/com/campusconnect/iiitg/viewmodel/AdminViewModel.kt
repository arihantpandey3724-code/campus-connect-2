package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.AdminRepository
import com.campusconnect.iiitg.data.repository.CalendarRepository
import com.campusconnect.iiitg.data.repository.MessDayMenu
import com.campusconnect.iiitg.data.repository.MessRepository
import com.campusconnect.iiitg.data.repository.NoticeRepository
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.model.AuditLogEntry
import com.campusconnect.iiitg.model.Notice
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class AdminDashboardUiState(
    val leaves: List<Map<String, Any>> = emptyList(),
    val rebates: List<Map<String, Any>> = emptyList(),
    val grievances: List<Map<String, Any>> = emptyList(),
    val notices: List<Notice> = emptyList(),
    val calendarEvents: List<Map<String, Any>> = emptyList(),
    val officials: List<AdminProfile> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val messMenu: MessDayMenu = MessDayMenu(),
    val isActionRunning: Boolean = false
) {
    val pendingLeavesCount: Int
        get() = leaves.count { (it["status"]?.toString() ?: "Pending") == "Pending" }

    val pendingRebatesCount: Int
        get() = rebates.count { (it["status"]?.toString() ?: "Pending") == "Pending" }

    val openGrievancesCount: Int
        get() = grievances.count { (it["status"]?.toString() ?: "Pending") != "Resolved" }

    val urgentOpenGrievancesCount: Int
        get() = grievances.count {
            (it["isUrgent"] as? Boolean == true) && (it["status"]?.toString() ?: "Pending") != "Resolved"
        }
}

class AdminViewModel(
    private val adminRepository: AdminRepository = AdminRepository(),
    private val messRepository: MessRepository = MessRepository(),
    private val noticeRepository: NoticeRepository = NoticeRepository(),
    private val calendarRepository: CalendarRepository = CalendarRepository(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    private val jobs = mutableListOf<Job>()

    fun startObserving(profile: AdminProfile) {
        stopObserving()

        if (profile.canManageLeaves) {
            jobs += viewModelScope.launch {
                observeCollection("leaves").collect { all ->
                    _uiState.value = _uiState.value.copy(
                        leaves = filterLeavesForProfile(all, profile)
                    )
                }
            }
        }

        if (profile.canManageMess) {
            jobs += viewModelScope.launch {
                observeCollection("mess_rebates").collect { all ->
                    _uiState.value = _uiState.value.copy(rebates = all)
                }
            }
        }

        if (profile.canManageGrievances) {
            jobs += viewModelScope.launch {
                observeCollection("all_grievances").collect { all ->
                    _uiState.value = _uiState.value.copy(
                        grievances = filterGrievancesForProfile(all, profile)
                    )
                }
            }
        }

        if (profile.canManageNotices) {
            jobs += viewModelScope.launch {
                noticeRepository.observeNotices().collect { res ->
                    _uiState.value = _uiState.value.copy(
                        notices = res.getOrDefault(emptyList())
                    )
                }
            }
        }

        if (profile.canManageCalendar) {
            jobs += viewModelScope.launch {
                calendarRepository.observeGlobalEvents().collect { list ->
                    _uiState.value = _uiState.value.copy(calendarEvents = list)
                }
            }
        }

        if (profile.canManageAdmins) {
            jobs += viewModelScope.launch {
                adminRepository.observeAllAdmins().collect { res ->
                    _uiState.value = _uiState.value.copy(
                        officials = res.getOrDefault(emptyList())
                    )
                }
            }
        }

        if (profile.canViewAuditLogs) {
            jobs += viewModelScope.launch {
                adminRepository.observeAuditLogs().collect { res ->
                    _uiState.value = _uiState.value.copy(
                        auditLogs = res.getOrDefault(emptyList())
                    )
                }
            }
        }
    }

    fun stopObserving() {
        jobs.forEach { it.cancel() }
        jobs.clear()
    }

    private fun observeCollection(collectionName: String) = callbackFlow<List<Map<String, Any>>> {
        val listener = db.collection(collectionName)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val items = snap.documents.map { doc ->
                        val map = doc.data?.toMutableMap() ?: mutableMapOf()
                        map["docId"] = doc.id
                        map.toMap()
                    }.sortedByDescending { it["timestamp"] as? Timestamp }
                    trySend(items)
                }
            }
        awaitClose { listener.remove() }
    }

    fun decideLeave(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile,
        onDone: (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(isActionRunning = true)
        viewModelScope.launch {
            adminRepository.decideLeave(docId, newStatus, remark, actor)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone("Leave $newStatus")
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone(err.localizedMessage ?: "Failed to update leave")
                }
        }
    }

    fun loadMenu(day: String) {
        viewModelScope.launch {
            messRepository.getMenu(day).onSuccess { menu ->
                _uiState.value = _uiState.value.copy(messMenu = menu)
            }
        }
    }

    fun updateMenuDraft(breakfast: String, lunch: String, dinner: String) {
        _uiState.value = _uiState.value.copy(
            messMenu = MessDayMenu(breakfast, lunch, dinner)
        )
    }

    fun saveMenu(day: String, actor: AdminProfile, onDone: (String) -> Unit) {
        _uiState.value = _uiState.value.copy(isActionRunning = true)
        viewModelScope.launch {
            val menu = _uiState.value.messMenu
            messRepository.updateMenu(day, menu)
                .onSuccess {
                    adminRepository.logAction(
                        actor = actor,
                        action = "UPDATE_MESS_MENU",
                        targetCollection = "mess_menu",
                        targetId = day,
                        details = "Updated $day menu"
                    )
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone("$day menu updated!")
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone(err.localizedMessage ?: "Failed to update menu")
                }
        }
    }

    fun decideRebate(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile,
        onDone: (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(isActionRunning = true)
        viewModelScope.launch {
            adminRepository.decideRebate(docId, newStatus, remark, actor)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone("Rebate $newStatus")
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone(err.localizedMessage ?: "Failed to update rebate")
                }
        }
    }

    fun updateGrievance(
        docId: String,
        newStatus: String,
        remark: String,
        actor: AdminProfile,
        onDone: (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(isActionRunning = true)
        viewModelScope.launch {
            adminRepository.updateGrievance(docId, newStatus, remark, actor)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone("Ticket marked $newStatus")
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isActionRunning = false)
                    onDone(err.localizedMessage ?: "Failed to update ticket")
                }
        }
    }

    fun addNotice(title: String, content: String, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            noticeRepository.addNotice(title, content)
                .onSuccess {
                    adminRepository.logAction(
                        actor = actor,
                        action = "PUBLISH_NOTICE",
                        targetCollection = "notices",
                        targetId = title.take(40),
                        details = "Published: $title"
                    )
                    onDone("Notice published")
                }
                .onFailure { err -> onDone(err.localizedMessage ?: "Failed to publish notice") }
        }
    }

    fun deleteNotice(notice: Notice, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            noticeRepository.deleteNotice(notice.id)
                .onSuccess {
                    adminRepository.logAction(
                        actor = actor,
                        action = "DELETE_NOTICE",
                        targetCollection = "notices",
                        targetId = notice.id,
                        details = "Deleted: ${notice.title}"
                    )
                    onDone("Notice deleted")
                }
                .onFailure { err -> onDone(err.localizedMessage ?: "Failed to delete notice") }
        }
    }

    fun addHoliday(title: String, date: String, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            calendarRepository.addEvent(
                isGlobalHoliday = true,
                title = title,
                date = date,
                userEmail = actor.email
            ).onSuccess {
                adminRepository.logAction(
                    actor = actor,
                    action = "ADD_CALENDAR_EVENT",
                    targetCollection = "campus_calendar",
                    targetId = date,
                    details = "$title ($date)"
                )
                onDone("Holiday added")
            }.onFailure { err ->
                onDone(err.localizedMessage ?: "Failed to add event")
            }
        }
    }

    fun deleteHoliday(docId: String, title: String, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            calendarRepository.deleteEvent("campus_calendar", docId)
                .onSuccess {
                    adminRepository.logAction(
                        actor = actor,
                        action = "DELETE_CALENDAR_EVENT",
                        targetCollection = "campus_calendar",
                        targetId = docId,
                        details = "Removed: $title"
                    )
                    onDone("Removed event")
                }
                .onFailure { err -> onDone(err.localizedMessage ?: "Failed to remove event") }
        }
    }

    fun saveOfficial(official: AdminProfile, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            adminRepository.saveAdminOfficial(official, actor)
                .onSuccess { onDone("Saved ${official.displayLabel}") }
                .onFailure { err -> onDone(err.localizedMessage ?: "Failed to save official") }
        }
    }

    fun deleteOfficial(email: String, actor: AdminProfile, onDone: (String) -> Unit) {
        viewModelScope.launch {
            adminRepository.deleteAdminOfficial(email, actor)
                .onSuccess { onDone("Removed $email") }
                .onFailure { err -> onDone(err.localizedMessage ?: "Failed to remove official") }
        }
    }

    companion object {
        fun filterLeavesForProfile(leaves: List<Map<String, Any>>, profile: AdminProfile): List<Map<String, Any>> {
            val scope = profile.scope.trim()
            if (scope.equals("ALL", ignoreCase = true) ||
                profile.role in setOf(AdminRole.SUPER_ADMIN, AdminRole.DEAN, AdminRole.CHIEF_WARDEN)
            ) {
                return leaves
            }
            // Legacy leaves lack a hostel field; keep them visible until hostel is captured on student forms.
            return leaves.filter { item ->
                val leaveHostel = item["hostel"]?.toString()?.trim().orEmpty()
                leaveHostel.isEmpty() || leaveHostel.equals(scope, ignoreCase = true)
            }
        }

        fun filterGrievancesForProfile(grievances: List<Map<String, Any>>, profile: AdminProfile): List<Map<String, Any>> {
            val scope = profile.scope.trim()
            if (scope.equals("ALL", ignoreCase = true) ||
                profile.role in setOf(AdminRole.SUPER_ADMIN, AdminRole.DEAN, AdminRole.CHIEF_WARDEN, AdminRole.GRIEVANCE_CELL)
            ) {
                return grievances
            }
            return grievances.filter { item ->
                val annex = item["annex"]?.toString()?.trim().orEmpty()
                val category = item["category"]?.toString()?.trim().orEmpty()
                annex.equals(scope, ignoreCase = true) || category.equals(scope, ignoreCase = true)
            }
        }

        fun computeRebateDays(from: String, to: String): Long? {
            return runCatching {
                val start = LocalDate.parse(from.trim())
                val end = LocalDate.parse(to.trim())
                val days = ChronoUnit.DAYS.between(start, end) + 1
                if (days >= 1) days else null
            }.getOrNull()
        }

        fun buildApprovedRebatesCsv(rebates: List<Map<String, Any>>): String {
            val approved = rebates.filter { (it["status"]?.toString() ?: "") == "Approved" }
            val sb = StringBuilder("Student Email,From Date,To Date,Days,Reason,Reviewed By\n")
            approved.forEach { item ->
                val email = item["userEmail"]?.toString().orEmpty().replace(",", " ")
                val from = item["from"]?.toString().orEmpty()
                val to = item["to"]?.toString().orEmpty()
                val days = computeRebateDays(from, to)?.toString() ?: ""
                val reason = item["reason"]?.toString().orEmpty().replace(",", " ").replace("\n", " ")
                val reviewer = item["reviewedBy"]?.toString().orEmpty().replace(",", " ")
                sb.append("$email,$from,$to,$days,$reason,$reviewer\n")
            }
            return sb.toString()
        }
    }
}
