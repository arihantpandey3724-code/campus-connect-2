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
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.campusconnect.iiitg.model.Contact
import com.campusconnect.iiitg.ui.components.DirectoryContactCard
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObject
import java.time.Instant.ofEpochMilli
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostelModule(isAdminUser: Boolean, onBack: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Unknown"

    // --- LEAVE FORM STATES ---
    var destination by remember { mutableStateOf("") }
    var departureDate by remember { mutableStateOf("") }
    var parentContact by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // --- DATA LIST FOR HISTORY ---
    var leaveData by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }

    // --- FETCH LEAVE HISTORY ---
    DisposableEffect(selectedTab, isAdminUser) {
        var listener: ListenerRegistration? = null
        if (selectedTab == 2) {
            val collectionRef = db.collection("leaves")
            val query = if (isAdminUser) collectionRef else collectionRef.whereEqualTo("userEmail", userEmail)

            listener = query.orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, error ->
                    if (snap != null) {
                        leaveData = snap.documents.map { doc ->
                            val m = doc.data?.toMutableMap() ?: mutableMapOf()
                            m["docId"] = doc.id
                            m.toMap()
                        }
                    }
                }
        }
        onDispose { listener?.remove() }
    }

    // --- DATE PICKER DIALOG ---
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
        // --- HEADER ---
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Hostel Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        // --- TABS ---
        TabRow(selectedTabIndex = selectedTab, modifier = Modifier.padding(vertical = 16.dp)) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Leave") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dir.") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(if (isAdminUser) "All Requests" else "History") })
        }

        when (selectedTab) {
            // --- TAB 0: LEAVE APPLICATION ---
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
                                val leave = hashMapOf(
                                    "destination" to destination, "departureDate" to departureDate, "parentContact" to parentContact,
                                    "userEmail" to userEmail, "status" to "Pending", "timestamp" to Timestamp.now()
                                )
                                db.collection("leaves").add(leave).addOnSuccessListener {
                                    Toast.makeText(context, "Submitted Successfully!", Toast.LENGTH_SHORT).show()
                                    destination = ""; departureDate = ""; parentContact = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)
                    ) { Text("Submit for Approval") }
                }
            }

            // --- TAB 1: HOSTEL DIRECTORY (NEW DYNAMIC VERSION) ---
            1 -> {
                HostelDirectory(isAdmin = isAdminUser)
            }

            // --- TAB 2: HISTORY / ADMIN APPROVAL ---
            2 -> {
                if (leaveData.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No records found") }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(leaveData) { leave ->
                            AdminLeaveCard(leave, isAdminUser, db)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLeaveCard(leave: Map<String, Any>, isAdmin: Boolean, db: FirebaseFirestore) {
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

            if (isAdmin && status == "Pending") {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (docId.isNotEmpty()) db.collection("leaves").document(docId).update("status", "Approved") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("Approve") }
                    OutlinedButton(onClick = { if (docId.isNotEmpty()) db.collection("leaves").document(docId).update("status", "Rejected") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)) { Text("Reject") }
                }
            } else if (!isAdmin && status == "Pending") {
                TextButton(onClick = { if (docId.isNotEmpty()) db.collection("leaves").document(docId).delete() }) { Text("Withdraw Request", color = Color.Red) }
            }
        }
    }
}

@Suppress("unused")
@Composable
fun ContactCard(role: String, name: String, phone: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        ListItem(
            headlineContent = { Text(role, fontWeight = FontWeight.Bold) },
            supportingContent = { Text("$name | $phone") },
            leadingContent = { Icon(Icons.Default.Phone, contentDescription = null) }
        )
    }
}

@Composable
fun HostelDirectory(isAdmin: Boolean = false) {
    val context = LocalContext.current
    val db = Firebase.firestore
    val contacts = remember { mutableStateListOf<Contact>() }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    var nName by remember { mutableStateOf("") }
    var nRole by remember { mutableStateOf("") }
    var nPhone by remember { mutableStateOf("") }
    var nEmail by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // Correct collection for listening
        db.collection("hostel_directory").orderBy("name")
            .addSnapshotListener { snapshot, _ ->
                contacts.clear()
                snapshot?.documents?.forEach { doc ->
                    val contact = doc.toObject<Contact>()?.copy(id = doc.id)
                    if (contact != null) contacts.add(contact)
                }
                isLoading = false
            }
    }

    val filteredContacts = contacts.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.role.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Admin: Add Staff", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                    OutlinedTextField(value = nName, onValueChange = { nName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nRole, onValueChange = { nRole = it }, label = { Text("Role") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nPhone, onValueChange = { nPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nEmail, onValueChange = { nEmail = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (nName.isNotBlank()) {
                                val newContact = Contact(name = nName, role = nRole, phone = nPhone, email = nEmail)
                                // FIXED: Changed "directory" to "hostel_directory"
                                db.collection("hostel_directory").add(newContact)
                                    .addOnSuccessListener {
                                        nName = ""; nRole = ""; nPhone = ""; nEmail = ""
                                        Toast.makeText(context, "Saved to Hostel List!", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) { Text("Add Staff") }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            placeholder = { Text("Search staff...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        if (isLoading) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(filteredContacts) { contact ->
                    DirectoryContactCard(
                        contact = contact,
                        isAdmin = isAdmin,
                        onDelete = {
                            // Correct collection for deleting
                            db.collection("hostel_directory").document(contact.id).delete()
                                .addOnSuccessListener { Toast.makeText(context, "Removed", Toast.LENGTH_SHORT).show() }
                        }
                    )
                }
            }
        }
    }
}
