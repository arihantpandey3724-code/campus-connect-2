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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.campusconnect.iiitg.utils.safeDial
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@Composable
fun AdminLeavesTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("Pending") }
    var searchQuery by remember { mutableStateOf("") }

    var pendingDecisionDoc by remember { mutableStateOf<Pair<String, String>?>(null) } // docId to status
    var remarkText by remember { mutableStateOf("") }

    val filtered = uiState.leaves.filter { leave ->
        val status = leave["status"]?.toString() ?: "Pending"
        val matchesStatus = statusFilter == "All" || status == statusFilter
        val textMatch = searchQuery.isBlank() ||
            leave["userEmail"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
            leave["destination"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true)
        matchesStatus && textMatch
    }

    if (pendingDecisionDoc != null) {
        val (docId, targetStatus) = pendingDecisionDoc!!
        val isReject = targetStatus == "Rejected"
        AlertDialog(
            onDismissRequest = { pendingDecisionDoc = null },
            title = { Text("${if (isReject) "Reject" else "Approve"} Leave Request") },
            text = {
                Column {
                    Text(
                        text = if (isReject) "Please enter a rejection reason for the student:" else "Optional remark for student:",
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
                Button(
                    onClick = {
                        if (isReject && remarkText.isBlank()) {
                            Toast.makeText(context, "Enter a reason for rejection", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        adminViewModel.decideLeave(docId, targetStatus, remarkText, profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        pendingDecisionDoc = null
                        remarkText = ""
                    }
                ) { Text("Confirm $targetStatus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDecisionDoc = null; remarkText = "" }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by student email or destination...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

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

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No $statusFilter leave requests found.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered) { leave ->
                    val status = leave["status"]?.toString() ?: "Pending"
                    val docId = leave["docId"]?.toString().orEmpty()
                    val parentPhone = leave["parentContact"]?.toString().orEmpty()
                    val remark = leave["adminRemark"]?.toString().orEmpty()
                    val reviewedBy = leave["reviewedBy"]?.toString().orEmpty()
                    val statusColor = when (status) {
                        "Approved" -> Color(0xFF4CAF50)
                        "Rejected" -> Color(0xFFF44336)
                        else -> Color(0xFFFFA500)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(2.dp),
                        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.05f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(leave["destination"]?.toString() ?: "Unknown", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = status.uppercase(),
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text("Student: ${leave["userEmail"]}", fontSize = 12.sp, color = Color.DarkGray)
                            Text("Departure: ${leave["departureDate"]}", fontSize = 13.sp)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Parent Contact: $parentPhone", fontSize = 13.sp, modifier = Modifier.weight(1f))
                                if (parentPhone.isNotBlank()) {
                                    IconButton(onClick = { safeDial(context, parentPhone) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Call, contentDescription = "Call Parent", tint = Color(0xFF4CAF50))
                                    }
                                }
                            }

                            if (remark.isNotBlank()) {
                                Text("Remark: $remark", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (reviewedBy.isNotBlank()) {
                                Text("Reviewed by: $reviewedBy", fontSize = 11.sp, color = Color.Gray)
                            }

                            if (status == "Pending" && docId.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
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
    }
}
