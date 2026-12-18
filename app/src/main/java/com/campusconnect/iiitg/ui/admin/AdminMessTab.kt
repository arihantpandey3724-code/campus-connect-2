package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.ui.components.LiveRequestDetailModal
import com.campusconnect.iiitg.ui.components.RequestKind
import com.campusconnect.iiitg.ui.components.RequestSummaryCard
import com.campusconnect.iiitg.utils.safeShareText
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@Composable
fun AdminMessTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    var selectedDay by remember { mutableStateOf("Monday") }

    var statusFilter by remember { mutableStateOf("Actionable") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRebateDocId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedDay) {
        adminViewModel.loadMenu(selectedDay)
    }

    val selectedRebate = selectedRebateDocId?.let { id ->
        uiState.rebates.firstOrNull { it["docId"]?.toString() == id }
    }

    if (selectedRebate != null) {
        val docId = selectedRebate["docId"]?.toString().orEmpty()
        val email = selectedRebate["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
        LiveRequestDetailModal(
            kind = RequestKind.MESS_REBATE,
            requestData = selectedRebate,
            studentProfile = uiState.studentByEmail[email],
            isAdminView = true,
            isBusy = uiState.isActionRunning,
            onDismiss = { selectedRebateDocId = null },
            onVerify = { note ->
                adminViewModel.verifyRequest("mess_rebates", docId, note, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onRaiseQuery = { topic, message ->
                adminViewModel.raiseRequestQuery("mess_rebates", docId, topic, message, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDecision = { newStatus, reason ->
                adminViewModel.decideRebate(docId, newStatus, reason, profile) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (msg.startsWith("Rebate ")) selectedRebateDocId = null
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, modifier = Modifier.padding(bottom = 12.dp)) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Rebate Queue") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Weekly Menu") })
        }

        if (subTab == 0) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, roll no, email, reason...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    val csv = AdminViewModel.buildApprovedRebatesCsv(uiState.rebates)
                    safeShareText(context, csv, "Export Approved Mess Rebates CSV")
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Export CSV")
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", fontSize = 12.sp)
                }
            }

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

            val filtered = uiState.rebates.filter { rebate ->
                val status = rebate["status"]?.toString() ?: "Pending"
                val matchesStatus = when (statusFilter) {
                    "Actionable" -> status in setOf("Pending", "Query Raised", "Query Replied")
                    "All" -> true
                    else -> status == statusFilter
                }
                val email = rebate["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
                val student = uiState.studentByEmail[email]
                val q = searchQuery.trim()
                val textMatch = q.isBlank() ||
                    email.contains(q, ignoreCase = true) ||
                    rebate["reason"]?.toString().orEmpty().contains(q, ignoreCase = true) ||
                    (student?.fullName?.contains(q, ignoreCase = true) == true) ||
                    (student?.rollNumber?.contains(q, ignoreCase = true) == true)
                matchesStatus && textMatch
            }

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No $statusFilter mess rebates found.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it["docId"]?.toString() ?: it.hashCode().toString() }) { rebate ->
                        val status = rebate["status"]?.toString() ?: "Pending"
                        val docId = rebate["docId"]?.toString().orEmpty()
                        val from = rebate["from"]?.toString().orEmpty()
                        val to = rebate["to"]?.toString().orEmpty()
                        val daysCount = AdminViewModel.computeRebateDays(from, to)
                        val email = rebate["userEmail"]?.toString()?.trim()?.lowercase().orEmpty()
                        val student = uiState.studentByEmail[email]
                        val title = "$from to $to" + (if (daysCount != null) " ($daysCount days)" else "")
                        val subtitle = if (student != null) {
                            "${student.displayLabel} (${student.rollNumber.ifBlank { email }}) • ${student.messPlan}"
                        } else {
                            "Applicant: $email"
                        }

                        RequestSummaryCard(
                            title = title,
                            subtitle = subtitle,
                            metaLine = "Reason: ${rebate["reason"]?.toString().orEmpty().ifBlank { "-" }} • Tap for details",
                            status = status,
                            isVerified = rebate["isVerified"] as? Boolean ?: false,
                            hasOpenQuery = rebate["hasOpenQuery"] as? Boolean ?: false,
                            onClick = { selectedRebateDocId = docId }
                        )
                    }
                }
            }
        } else {
            ScrollableTabRow(selectedTabIndex = days.indexOf(selectedDay), edgePadding = 0.dp) {
                days.forEach { d -> Tab(selected = selectedDay == d, onClick = { selectedDay = d }, text = { Text(d) }) }
            }
            Spacer(Modifier.height(16.dp))
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Editing $selectedDay Menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = uiState.messMenu.breakfast,
                    onValueChange = { adminViewModel.updateMenuDraft(it, uiState.messMenu.lunch, uiState.messMenu.dinner) },
                    label = { Text("Breakfast") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
                OutlinedTextField(
                    value = uiState.messMenu.lunch,
                    onValueChange = { adminViewModel.updateMenuDraft(uiState.messMenu.breakfast, it, uiState.messMenu.dinner) },
                    label = { Text("Lunch") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
                OutlinedTextField(
                    value = uiState.messMenu.dinner,
                    onValueChange = { adminViewModel.updateMenuDraft(uiState.messMenu.breakfast, uiState.messMenu.lunch, it) },
                    label = { Text("Dinner") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        adminViewModel.saveMenu(selectedDay, profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) { Text("Save $selectedDay Menu") }
            }
        }
    }
}
