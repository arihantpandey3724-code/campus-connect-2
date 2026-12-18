package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.ui.components.LiveRequestDetailModal
import com.campusconnect.iiitg.ui.components.RequestKind
import com.campusconnect.iiitg.ui.components.RequestSummaryCard
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@Composable
fun AdminLeavesTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("Actionable") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLeaveDocId by remember { mutableStateOf<String?>(null) }

    val selectedLeave = selectedLeaveDocId?.let { id ->
        uiState.leaves.firstOrNull { it["docId"]?.toString() == id }
    }

    if (selectedLeave != null) {
        val docId = selectedLeave["docId"]?.toString().orEmpty()
        val email = selectedLeave["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
        LiveRequestDetailModal(
            kind = RequestKind.LEAVE,
            requestData = selectedLeave,
            studentProfile = uiState.studentByEmail[email],
            isAdminView = true,
            isBusy = uiState.isActionRunning,
            onDismiss = { selectedLeaveDocId = null },
            onVerify = { note ->
                adminViewModel.verifyRequest("leaves", docId, note, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onRaiseQuery = { topic, message ->
                adminViewModel.raiseRequestQuery("leaves", docId, topic, message, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDecision = { newStatus, reason ->
                adminViewModel.decideLeave(docId, newStatus, reason, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (msg.startsWith("Leave ")) selectedLeaveDocId = null
                }
            }
        )
    }

    val filtered = uiState.leaves.filter { leave ->
        val status = leave["status"]?.toString() ?: "Pending"
        val matchesStatus = when (statusFilter) {
            "Actionable" -> status in setOf("Pending", "Query Raised", "Query Replied")
            "All" -> true
            else -> status == statusFilter
        }
        val email = leave["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
        val student = uiState.studentByEmail[email]
        val q = searchQuery.trim()
        val textMatch = q.isBlank() ||
            email.contains(q, ignoreCase = true) ||
            leave["destination"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
            (student?.fullName?.contains(q, ignoreCase = true) == true) ||
            (student?.rollNumber?.contains(q, ignoreCase = true) == true)
        matchesStatus && textMatch
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, roll no, email, destination...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Actionable", "Pending", "Query Raised", "Query Replied", "Approved", "Rejected", "All")) { status ->
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { statusFilter = status },
                    label = { Text(status, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No $statusFilter leave requests found.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it["docId"]?.toString() ?: it.hashCode().toString() }) { leave ->
                    val status = leave["status"]?.toString() ?: "Pending"
                    val docId = leave["docId"]?.toString().orEmpty()
                    val email = leave["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
                    val student = uiState.studentByEmail[email]
                    val subtitle = if (student != null) {
                        "${student.displayLabel} (${student.rollNumber.ifBlank { email }}) • ${student.hostelLine}"
                    } else {
                        "Applicant: $email"
                    }
                    val dep = leave["departureDate"]?.toString().orEmpty()
                    val ret = leave["returnDate"]?.toString().orEmpty()
                    val dateLine = if (ret.isNotBlank()) "Departure: $dep → Return: $ret" else "Departure: $dep"

                    RequestSummaryCard(
                        title = leave["destination"]?.toString() ?: "Unknown Destination",
                        subtitle = subtitle,
                        metaLine = "$dateLine • Tap for details, verify & decide",
                        status = status,
                        isVerified = leave["isVerified"] as? Boolean ?: false,
                        hasOpenQuery = leave["hasOpenQuery"] as? Boolean ?: false,
                        onClick = { selectedLeaveDocId = docId }
                    )
                }
            }
        }
    }
}
