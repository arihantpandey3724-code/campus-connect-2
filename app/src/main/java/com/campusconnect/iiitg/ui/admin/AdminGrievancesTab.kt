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
fun AdminGrievancesTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("All") }
    var urgentOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTicketDocId by remember { mutableStateOf<String?>(null) }

    val selectedTicket = selectedTicketDocId?.let { id ->
        uiState.grievances.firstOrNull { it["docId"]?.toString() == id }
    }

    if (selectedTicket != null) {
        val docId = selectedTicket["docId"]?.toString().orEmpty()
        val email = selectedTicket["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
        LiveRequestDetailModal(
            kind = RequestKind.GRIEVANCE,
            requestData = selectedTicket,
            studentProfile = uiState.studentByEmail[email],
            isAdminView = true,
            isBusy = uiState.isActionRunning,
            onDismiss = { selectedTicketDocId = null },
            onVerify = { note ->
                adminViewModel.verifyRequest("all_grievances", docId, note, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onRaiseQuery = { topic, message ->
                adminViewModel.raiseRequestQuery("all_grievances", docId, topic, message, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDecision = { newStatus, reason ->
                adminViewModel.updateGrievance(docId, newStatus, reason, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (msg.startsWith("Ticket marked")) selectedTicketDocId = null
                }
            }
        )
    }

    val filtered = uiState.grievances.filter { data ->
        val status = data["status"]?.toString() ?: "Pending"
        val isUrgent = data["isUrgent"] as? Boolean ?: false
        val matchesStatus = statusFilter == "All" || status == statusFilter
        val matchesUrgent = !urgentOnly || isUrgent
        val email = data["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
        val student = uiState.studentByEmail[email]
        val q = searchQuery.trim()
        val textMatch = q.isBlank() ||
            data["problemType"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
            data["category"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
            data["annex"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
            data["description"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
            email.contains(q, ignoreCase = true) ||
            (student?.fullName?.contains(q, ignoreCase = true) == true) ||
            (student?.rollNumber?.contains(q, ignoreCase = true) == true)
        matchesStatus && matchesUrgent && textMatch
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search ticket, annex, student, roll no...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = urgentOnly,
                    onClick = { urgentOnly = !urgentOnly },
                    label = { Text("Urgent Only", fontSize = 12.sp) }
                )
            }
            items(listOf("All", "Pending", "Query Raised", "Query Replied", "In Progress", "Resolved")) { status ->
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
                Text("No grievances match this filter.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it["docId"]?.toString() ?: it.hashCode().toString() }) { data ->
                    val docId = data["docId"]?.toString().orEmpty()
                    val status = data["status"]?.toString() ?: "Pending"
                    val isUrgent = data["isUrgent"] as? Boolean ?: false
                    val email = data["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
                    val student = uiState.studentByEmail[email]
                    val title = "${data["category"]} - ${data["problemType"]}"
                    val loc = "${data["location"]} (${data["annex"]})"
                    val reporter = student?.let { "${it.displayLabel} (${it.rollNumber.ifBlank { email }})" } ?: email

                    RequestSummaryCard(
                        title = title,
                        subtitle = "$loc • $reporter",
                        metaLine = "Tap for full description, verify & actions",
                        status = status,
                        isVerified = data["isVerified"] as? Boolean ?: false,
                        hasOpenQuery = data["hasOpenQuery"] as? Boolean ?: false,
                        isUrgent = isUrgent,
                        onClick = { selectedTicketDocId = docId }
                    )
                }
            }
        }
    }
}
