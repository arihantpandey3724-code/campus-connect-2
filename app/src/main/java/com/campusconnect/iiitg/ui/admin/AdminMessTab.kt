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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    var statusFilter by remember { mutableStateOf("Pending") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDecisionDoc by remember { mutableStateOf<Pair<String, String>?>(null) }
    var remarkText by remember { mutableStateOf("") }

    LaunchedEffect(selectedDay) {
        adminViewModel.loadMenu(selectedDay)
    }

    if (pendingDecisionDoc != null) {
        val (docId, targetStatus) = pendingDecisionDoc!!
        val isReject = targetStatus == "Rejected"
        AlertDialog(
            onDismissRequest = { pendingDecisionDoc = null },
            title = { Text("${if (isReject) "Reject" else "Approve"} Mess Rebate") },
            text = {
                Column {
                    Text(
                        text = if (isReject) "Enter reason for rejecting this rebate:" else "Optional remark for student:",
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = remarkText,
                        onValueChange = { remarkText = it },
                        label = { Text(if (isReject) "Reason (Required)" else "Remark (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (isReject && remarkText.isBlank()) {
                        Toast.makeText(context, "Enter a reason for rejection", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    adminViewModel.decideRebate(docId, targetStatus, remarkText, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    pendingDecisionDoc = null
                    remarkText = ""
                }) { Text("Confirm $targetStatus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDecisionDoc = null; remarkText = "" }) { Text("Cancel") }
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
                    placeholder = { Text("Search student email or reason...") },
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Pending", "Approved", "Rejected", "All").forEach { status ->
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
                val matchesStatus = statusFilter == "All" || status == statusFilter
                val textMatch = searchQuery.isBlank() ||
                    rebate["userEmail"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
                    rebate["reason"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true)
                matchesStatus && textMatch
            }

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No $statusFilter mess rebates found.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered) { rebate ->
                        val status = rebate["status"]?.toString() ?: "Pending"
                        val docId = rebate["docId"]?.toString().orEmpty()
                        val from = rebate["from"]?.toString().orEmpty()
                        val to = rebate["to"]?.toString().orEmpty()
                        val daysCount = AdminViewModel.computeRebateDays(from, to)
                        val remark = rebate["adminRemark"]?.toString().orEmpty()
                        val reviewedBy = rebate["reviewedBy"]?.toString().orEmpty()

                        val statusColor = when (status) {
                            "Approved" -> Color(0xFF4CAF50)
                            "Rejected" -> Color.Red
                            else -> Color(0xFFFFA500)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.05f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "$from to $to" + (if (daysCount != null) " ($daysCount days)" else ""),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = status.uppercase(),
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text("Student: ${rebate["userEmail"]}", fontSize = 12.sp, color = Color.DarkGray)
                                Text("Reason: ${rebate["reason"]}", fontSize = 12.sp)
                                if (remark.isNotBlank()) {
                                    Text("Remark: $remark", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                if (reviewedBy.isNotBlank()) {
                                    Text("Reviewed by: $reviewedBy", fontSize = 11.sp, color = Color.Gray)
                                }

                                if (status == "Pending" && docId.isNotEmpty()) {
                                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { pendingDecisionDoc = docId to "Approved" },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { pendingDecisionDoc = docId to "Rejected" },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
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
