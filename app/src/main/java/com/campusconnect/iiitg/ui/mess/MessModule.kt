package com.campusconnect.iiitg.ui.mess

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ScrollableTabRow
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
import com.campusconnect.iiitg.viewmodel.MessViewModel
import java.time.Instant.ofEpochMilli
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessModule(
    isAdmin: Boolean,
    userEmail: String,
    onBack: () -> Unit,
    messViewModel: MessViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    var selectedDay by remember { mutableStateOf("Monday") }

    val context = LocalContext.current
    val uiState by messViewModel.uiState.collectAsState()

    var rebateFrom by remember { mutableStateOf("") }
    var rebateTo by remember { mutableStateOf("") }
    var rebateReason by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var activeDateField by remember { mutableStateOf("from") }
    val datePickerState = rememberDatePickerState()

    LaunchedEffect(selectedDay) {
        messViewModel.loadMenu(selectedDay)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            messViewModel.clearError()
        }
    }

    DisposableEffect(selectedTab, isAdmin, userEmail) {
        if (selectedTab == 2) {
            messViewModel.startObservingRebates(isAdmin, userEmail)
        }
        onDispose { messViewModel.stopObservingRebates() }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate().toString()
                        if (activeDateField == "from") rebateFrom = date else rebateTo = date
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("IIITG Mess Portal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        TabRow(selectedTabIndex = selectedTab, modifier = Modifier.padding(vertical = 16.dp)) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Menu") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Apply") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History") })
        }

        when (selectedTab) {
            0 -> {
                ScrollableTabRow(selectedTabIndex = days.indexOf(selectedDay), edgePadding = 0.dp) {
                    days.forEach { d -> Tab(selected = selectedDay == d, onClick = { selectedDay = d }, text = { Text(d) }) }
                }
                Spacer(Modifier.height(24.dp))
                Text(text = if (isAdmin) "Admin Mode: Editing $selectedDay" else "$selectedDay's Menu", style = MaterialTheme.typography.titleLarge)
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = uiState.breakfast,
                        onValueChange = { if (isAdmin) messViewModel.updateMenuFields(it, uiState.lunch, uiState.dinner) },
                        label = { Text("Breakfast") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        readOnly = !isAdmin
                    )
                    OutlinedTextField(
                        value = uiState.lunch,
                        onValueChange = { if (isAdmin) messViewModel.updateMenuFields(uiState.breakfast, it, uiState.dinner) },
                        label = { Text("Lunch") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        readOnly = !isAdmin
                    )
                    OutlinedTextField(
                        value = uiState.dinner,
                        onValueChange = { if (isAdmin) messViewModel.updateMenuFields(uiState.breakfast, uiState.lunch, it) },
                        label = { Text("Dinner") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        readOnly = !isAdmin
                    )
                    if (isAdmin) {
                        Button(
                            onClick = {
                                messViewModel.saveMenu(selectedDay) {
                                    Toast.makeText(context, "Menu updated!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) { Text("Save Changes") }
                    }
                }
            }
            1 -> {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Apply for Mess Rebate", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = rebateFrom,
                            onValueChange = { },
                            label = { Text("From Date") },
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { activeDateField = "from"; showDatePicker = true }) {
                                    Icon(Icons.Default.DateRange, "Select From Date")
                                }
                            }
                        )
                        Box(
                            modifier = Modifier.matchParentSize().clickable {
                                activeDateField = "from"
                                showDatePicker = true
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = rebateTo,
                            onValueChange = { },
                            label = { Text("To Date") },
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { activeDateField = "to"; showDatePicker = true }) {
                                    Icon(Icons.Default.DateRange, "Select To Date")
                                }
                            }
                        )
                        Box(
                            modifier = Modifier.matchParentSize().clickable {
                                activeDateField = "to"
                                showDatePicker = true
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = rebateReason, onValueChange = { rebateReason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())

                    Button(onClick = {
                        if (rebateFrom.isEmpty() || rebateTo.isEmpty()) {
                            Toast.makeText(context, "Select dates", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (rebateFrom > rebateTo) {
                            Toast.makeText(context, "Error: 'From' date cannot be after 'To' date", Toast.LENGTH_LONG).show()
                            return@Button
                        }

                        messViewModel.submitRebate(rebateFrom, rebateTo, rebateReason, userEmail) {
                            Toast.makeText(context, "Submitted!", Toast.LENGTH_SHORT).show()
                            rebateFrom = ""; rebateTo = ""; rebateReason = ""
                        }
                    }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(56.dp)) { Text("Submit Rebate Request") }
                }
            }
            2 -> {
                if (uiState.rebateHistory.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No history found") }
                } else {
                    LazyColumn {
                        items(uiState.rebateHistory) { rebate ->
                            RebateHistoryCard(rebate, isAdmin, messViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RebateHistoryCard(rebate: Map<String, Any>, isAdmin: Boolean, messViewModel: MessViewModel) {
    val context = LocalContext.current
    val status = rebate["status"]?.toString() ?: "Pending"
    val docId = rebate["docId"]?.toString() ?: ""
    val color = when (status) {
        "Approved" -> Color(0xFF4CAF50)
        "Rejected" -> Color.Red
        else -> Color(0xFFFFA500)
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${rebate["from"]} to ${rebate["to"]}", fontWeight = FontWeight.Bold)
                Text(status.uppercase(), color = color, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
            Text("Reason: ${rebate["reason"]}", fontSize = 12.sp)
            val remark = rebate["adminRemark"]?.toString().orEmpty()
            if (remark.isNotBlank()) {
                Text("Remark: $remark", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
            if (isAdmin) Text("By: ${rebate["userEmail"]}", fontSize = 10.sp, color = Color.Gray)

            if (isAdmin && status == "Pending") {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (docId.isNotEmpty()) messViewModel.updateRebateStatus(docId, "Approved") }, modifier = Modifier.weight(1f)) { Text("Approve") }
                    OutlinedButton(onClick = { if (docId.isNotEmpty()) messViewModel.updateRebateStatus(docId, "Rejected") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                }
            } else if (!isAdmin && status == "Pending") {
                TextButton(onClick = {
                    if (docId.isNotEmpty()) {
                        messViewModel.cancelRebate(
                            docId = docId,
                            onSuccess = { Toast.makeText(context, "Rebate Cancelled", Toast.LENGTH_SHORT).show() },
                            onError = { err -> Toast.makeText(context, "Error: $err", Toast.LENGTH_SHORT).show() }
                        )
                    }
                }) {
                    Text("Cancel Request", color = Color.Red)
                }
            }
        }
    }
}
