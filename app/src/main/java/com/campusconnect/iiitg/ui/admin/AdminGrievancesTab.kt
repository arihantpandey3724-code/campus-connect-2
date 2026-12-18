package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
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

    var editingTicket by remember { mutableStateOf<Map<String, Any>?>(null) }
    var newStatus by remember { mutableStateOf("Pending") }
    var resolutionRemark by remember { mutableStateOf("") }
    var statusDropdownExpanded by remember { mutableStateOf(false) }

    if (editingTicket != null) {
        val docId = editingTicket!!["docId"]?.toString().orEmpty()
        AlertDialog(
            onDismissRequest = { editingTicket = null },
            title = { Text("Update Grievance Ticket") },
            text = {
                Column {
                    ExposedDropdownMenuBox(
                        expanded = statusDropdownExpanded,
                        onExpandedChange = { statusDropdownExpanded = !statusDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = newStatus,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = statusDropdownExpanded,
                            onDismissRequest = { statusDropdownExpanded = false }
                        ) {
                            listOf("Pending", "In Progress", "Resolved").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = { newStatus = option; statusDropdownExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = resolutionRemark,
                        onValueChange = { resolutionRemark = it },
                        label = { Text("Official Resolution Remark") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newStatus == "Resolved" && resolutionRemark.isBlank()) {
                        Toast.makeText(context, "Add a resolution remark before closing", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (docId.isNotEmpty()) {
                        adminViewModel.updateGrievance(docId, newStatus, resolutionRemark, profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    editingTicket = null
                }) { Text("Save Update") }
            },
            dismissButton = {
                TextButton(onClick = { editingTicket = null }) { Text("Cancel") }
            }
        )
    }

    val filtered = uiState.grievances.filter { data ->
        val status = data["status"]?.toString() ?: "Pending"
        val isUrgent = data["isUrgent"] as? Boolean ?: false
        val matchesStatus = statusFilter == "All" || status == statusFilter
        val matchesUrgent = !urgentOnly || isUrgent
        val textMatch = searchQuery.isBlank() ||
            data["problemType"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
            data["category"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
            data["annex"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
            data["description"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true) ||
            data["userEmail"]?.toString().orEmpty().contains(searchQuery, ignoreCase = true)
        matchesStatus && matchesUrgent && textMatch
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search ticket, annex, email, description...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = urgentOnly,
                onClick = { urgentOnly = !urgentOnly },
                label = { Text("Urgent Only", fontSize = 12.sp) }
            )
            listOf("All", "Pending", "In Progress", "Resolved").forEach { status ->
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
                Text("No matching grievances.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered) { data ->
                    val status = data["status"]?.toString() ?: "Pending"
                    val isUrgent = data["isUrgent"] as? Boolean ?: false
                    val urgencyReason = data["urgencyReason"]?.toString().orEmpty()
                    val remark = data["adminRemark"]?.toString().orEmpty()
                    val reviewedBy = data["reviewedBy"]?.toString().orEmpty()

                    val badgeColor = when (status) {
                        "Resolved" -> Color(0xFF4CAF50)
                        "In Progress" -> Color(0xFF2196F3)
                        else -> Color(0xFFFFA500)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(if (isUrgent) 6.dp else 2.dp),
                        border = if (isUrgent) BorderStroke(1.5.dp, Color.Red) else null
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (isUrgent) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "PRIORITY: $urgencyReason",
                                        color = Color.Red,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${data["category"]} - ${data["problemType"]}", fontWeight = FontWeight.Bold)
                                    Text("Loc: ${data["location"]} (${data["annex"]})", style = MaterialTheme.typography.bodySmall)
                                }
                                Surface(color = badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = status.uppercase(),
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            Text(
                                text = data["description"]?.toString().orEmpty(),
                                modifier = Modifier.padding(vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text("Filed by: ${data["userEmail"]}", fontSize = 11.sp, color = Color.Gray)

                            if (remark.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Official Remark: $remark", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (reviewedBy.isNotBlank()) {
                                Text("Updated by: $reviewedBy", fontSize = 11.sp, color = Color.Gray)
                            }

                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    editingTicket = data
                                    newStatus = status
                                    resolutionRemark = remark
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Update Status / Add Remark")
                            }
                        }
                    }
                }
            }
        }
    }
}
