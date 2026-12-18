package com.campusconnect.iiitg.ui.hostel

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.ui.components.DirectorySection
import com.campusconnect.iiitg.viewmodel.HostelViewModel
import java.time.Instant.ofEpochMilli
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostelModule(
    isAdminUser: Boolean,
    userEmail: String,
    onBack: () -> Unit,
    hostelViewModel: HostelViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val uiState by hostelViewModel.uiState.collectAsState()

    var destination by remember { mutableStateOf("") }
    var departureDate by remember { mutableStateOf("") }
    var parentContact by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            hostelViewModel.clearError()
        }
    }

    DisposableEffect(selectedTab, isAdminUser, userEmail) {
        if (selectedTab == 2) {
            hostelViewModel.startObservingLeaves(isAdminUser, userEmail)
        }
        onDispose { hostelViewModel.stopObservingLeaves() }
    }

    if (showDatePicker) {
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let {
                    departureDate = ofEpochMilli(it)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate().toString()
                }
                showDatePicker = false
            }) { Text("OK") }
        }) { DatePicker(state = datePickerState) }
    }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Hostel Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        TabRow(selectedTabIndex = selectedTab, modifier = Modifier.padding(vertical = 16.dp)) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Leave") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dir.") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(if (isAdminUser) "All Requests" else "History") })
        }

        when (selectedTab) {
            0 -> {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Apply for Outstation Leave", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(value = destination, onValueChange = { destination = it }, label = { Text("Destination") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = departureDate, onValueChange = { }, readOnly = true, label = { Text("Departure Date") }, modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { showDatePicker = true }) { Icon(Icons.Default.DateRange, "Select Date") } }
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = parentContact, onValueChange = { parentContact = it }, label = { Text("Parent's Contact") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (destination.isNotBlank() && departureDate.isNotBlank()) {
                                hostelViewModel.submitLeave(destination, departureDate, parentContact, userEmail) {
                                    Toast.makeText(context, "Submitted Successfully!", Toast.LENGTH_SHORT).show()
                                    destination = ""; departureDate = ""; parentContact = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)
                    ) { Text("Submit for Approval") }
                }
            }

            1 -> {
                HostelDirectory(isAdmin = isAdminUser)
            }

            2 -> {
                if (uiState.leaves.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No records found") }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(uiState.leaves) { leave ->
                            AdminLeaveCard(leave, isAdminUser, hostelViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLeaveCard(leave: Map<String, Any>, isAdmin: Boolean, hostelViewModel: HostelViewModel) {
    val status = leave["status"]?.toString() ?: "Pending"
    val docId = leave["docId"]?.toString() ?: ""
    val statusColor = when (status) {
        "Approved" -> Color(0xFF4CAF50)
        "Rejected" -> Color(0xFFF44336)
        else -> Color(0xFFFFA500)
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(leave["destination"]?.toString() ?: "Unknown", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                    Text(status.uppercase(), color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("Applied by: ${leave["userEmail"]}", fontSize = 11.sp, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            Text("Departure: ${leave["departureDate"]}")
            Text("Parent: ${leave["parentContact"]}")
            val remark = leave["adminRemark"]?.toString().orEmpty()
            if (remark.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("Remark: $remark", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }

            if (isAdmin && status == "Pending") {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (docId.isNotEmpty()) hostelViewModel.updateLeaveStatus(docId, "Approved") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) { Text("Approve") }
                    OutlinedButton(
                        onClick = { if (docId.isNotEmpty()) hostelViewModel.updateLeaveStatus(docId, "Rejected") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                    ) { Text("Reject") }
                }
            } else if (!isAdmin && status == "Pending") {
                TextButton(onClick = { if (docId.isNotEmpty()) hostelViewModel.withdrawLeave(docId) }) {
                    Text("Withdraw Request", color = Color.Red)
                }
            }
        }
    }
}

@Composable
fun HostelDirectory(isAdmin: Boolean = false) {
    DirectorySection(
        collectionName = "hostel_directory",
        isAdmin = isAdmin,
        addTitle = "Admin: Add Staff",
        addButtonLabel = "Add Staff",
        searchPlaceholder = "Search staff...",
        saveToast = "Saved to Hostel List!",
        deleteToast = "Removed",
        accentColor = MaterialTheme.colorScheme.tertiary,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
    )
}
