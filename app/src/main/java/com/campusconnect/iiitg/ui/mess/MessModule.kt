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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.time.Instant.ofEpochMilli
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessModule(isAdmin: Boolean, onBack: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    var selectedDay by remember { mutableStateOf("Monday") }

    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Unknown"

    var breakfast by remember { mutableStateOf("") }
    var lunch by remember { mutableStateOf("") }
    var dinner by remember { mutableStateOf("") }

    var rebateFrom by remember { mutableStateOf("") }
    var rebateTo by remember { mutableStateOf("") }
    var rebateReason by remember { mutableStateOf("") }
    var rebateHistory by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var activeDateField by remember { mutableStateOf("from") }
    val datePickerState = rememberDatePickerState()

    LaunchedEffect(selectedDay) {
        db.collection("mess_menu").document(selectedDay).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    breakfast = doc.getString("breakfast") ?: ""
                    lunch = doc.getString("lunch") ?: ""
                    dinner = doc.getString("dinner") ?: ""
                }
            }
    }

    DisposableEffect(selectedTab, isAdmin, userEmail) {
        var listener: ListenerRegistration? = null
        if (selectedTab == 2) {
            val query = if (isAdmin) {
                db.collection("mess_rebates")
            } else {
                db.collection("mess_rebates").whereEqualTo("userEmail", userEmail)
            }

            listener = query.orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Toast.makeText(context, error.localizedMessage ?: "Failed to load rebate history", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        rebateHistory = snap.documents.map { doc ->
                            val data = doc.data ?: emptyMap<String, Any>()
                            data + ("docId" to doc.id)
                        }
                    }
                }
        }
        onDispose { listener?.remove() }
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
                    OutlinedTextField(value = breakfast, onValueChange = { if (isAdmin) breakfast = it }, label = { Text("Breakfast") }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), readOnly = !isAdmin)
                    OutlinedTextField(value = lunch, onValueChange = { if (isAdmin) lunch = it }, label = { Text("Lunch") }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), readOnly = !isAdmin)
                    OutlinedTextField(value = dinner, onValueChange = { if (isAdmin) dinner = it }, label = { Text("Dinner") }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), readOnly = !isAdmin)
                    if (isAdmin) {
                        Button(onClick = {
                            val updatedMenu = hashMapOf<String, Any>("breakfast" to breakfast, "lunch" to lunch, "dinner" to dinner)
                            db.collection("mess_menu").document(selectedDay).set(updatedMenu).addOnSuccessListener { Toast.makeText(context, "Menu updated!", Toast.LENGTH_SHORT).show() }
                        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("Save Changes") }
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

                        val reb = hashMapOf<String, Any>(
                            "from" to rebateFrom,
                            "to" to rebateTo,
                            "reason" to rebateReason,
                            "userEmail" to userEmail,
                            "status" to "Pending",
                            "timestamp" to Timestamp.now()
                        )
                        db.collection("mess_rebates").add(reb).addOnSuccessListener {
                            Toast.makeText(context, "Submitted!", Toast.LENGTH_SHORT).show()
                            rebateFrom = ""; rebateTo = ""; rebateReason = ""
                        }
                    }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(56.dp)) { Text("Submit Rebate Request") }
                }
            }
            2 -> {
                if (rebateHistory.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No history found") }
                } else {
                    LazyColumn {
                        items(rebateHistory) { rebate ->
                            RebateHistoryCard(rebate, isAdmin, db)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RebateHistoryCard(rebate: Map<String, Any>, isAdmin: Boolean, db: FirebaseFirestore) {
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
            if (isAdmin) Text("By: ${rebate["userEmail"]}", fontSize = 10.sp, color = Color.Gray)

            if (isAdmin && status == "Pending") {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { db.collection("mess_rebates").document(docId).update("status", "Approved") }, modifier = Modifier.weight(1f)) { Text("Approve") }
                    OutlinedButton(onClick = { db.collection("mess_rebates").document(docId).update("status", "Rejected") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                }
            } else if (!isAdmin && status == "Pending") {
                TextButton(onClick = {
                    if (docId.isNotEmpty()) {
                        db.collection("mess_rebates").document(docId).delete()
                            .addOnSuccessListener {
                                Toast.makeText(context, "Rebate Cancelled", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }) {
                    Text("Cancel Request", color = Color.Red)
                }
            }
        }
    }
}
