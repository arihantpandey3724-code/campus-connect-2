package com.campusconnect.iiitg.ui.grievance

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

@Composable
fun GrievanceModule(isAdminUser: Boolean, userEmail: String, onBack: () -> Unit) {
    var activeSubTab by remember { mutableStateOf("Boy's Hostel") }
    val db = FirebaseFirestore.getInstance()

    BackHandler(enabled = activeSubTab != "Boy's Hostel") { activeSubTab = "Boy's Hostel" }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Grievance Portal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))
        val tabs = listOf("Boy's Hostel", "Girl's Hostel", "SAC", "Academic Block", "Others", "Status")
        ScrollableTabRow(selectedTabIndex = tabs.indexOf(activeSubTab), edgePadding = 0.dp, containerColor = Color.Transparent, divider = {}) {
            tabs.forEach { tab ->
                Tab(selected = activeSubTab == tab, onClick = { activeSubTab = tab }, text = { Text(tab, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(24.dp))

        if (activeSubTab == "Status") {
            GrievanceStatusList(db, userEmail, isAdminUser)
        } else {
            GrievanceForm(activeSubTab, db, userEmail)
        }
    }
}

@Composable
fun GrievanceStatusList(db: FirebaseFirestore, currentUserEmail: String, isAdmin: Boolean) {
    var grievanceList by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var isLoadingData by remember { mutableStateOf(true) }

    // Using both the email AND a hardcoded "trigger" to force a refresh
    LaunchedEffect(currentUserEmail) {
        if (currentUserEmail == "Unknown" || currentUserEmail.isEmpty()) {
            isLoadingData = false
            return@LaunchedEffect
        }

        isLoadingData = true

        // We use .get() first to force a fresh pull from the server,
        // then snapshotListener for real-time updates.
        db.collection("all_grievances")
            .get(Source.SERVER) // FORCE SERVER PULL
            .addOnCompleteListener { task ->
                db.collection("all_grievances")
                    .addSnapshotListener { snapshot, error ->
                        if (snapshot != null) {
                            val items = snapshot.documents.map { doc ->
                                val data = doc.data?.toMutableMap() ?: mutableMapOf()
                                data["docId"] = doc.id
                                data.toMap()
                            }
                            // Client-side sort to avoid Index errors
                            grievanceList = items.sortedByDescending {
                                it["timestamp"] as? Timestamp
                            }
                        }
                        isLoadingData = false
                    }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // DEBUG TEXT: This will tell us if the app even sees your email
        Text(
            text = "Filtering for: $currentUserEmail",
            fontSize = 10.sp,
            color = Color.LightGray,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        if (isLoadingData) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn {
                items(grievanceList) { data ->
                    // 1. Clean the email from the database document
                    val docEmail = data["userEmail"]?.toString()?.trim()?.lowercase() ?: ""

                    // 2. Clean the email of the person currently logged in
                    val currentLoginEmail = currentUserEmail.trim().lowercase()

                    // 3. The Logic: Show if Admin OR if emails match exactly after cleaning
                    if (isAdmin || (docEmail.isNotEmpty() && docEmail == currentLoginEmail)) {
                        GrievanceTicketCard(data, isAdmin, db)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrievanceForm(category: String, db: FirebaseFirestore, email: String) {
    val context = LocalContext.current
    var isSubmitting by remember { mutableStateOf(false) }
    var expandedProblem by remember { mutableStateOf(false) }
    var selectedProblem by remember { mutableStateOf("Select Problem Type") }
    var locationInput by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var expandedAnnex by remember { mutableStateOf(false) }
    var selectedAnnex by remember { mutableStateOf("Select Annex") }
    val annexOptions = listOf("Annex-1", "Annex-2A", "Annex-2B", "Old Boy's Hostel")

    var isUrgentManual by remember { mutableStateOf(false) }
    val isBoysHostel = category == "Boy's Hostel"
    val isHostel = category.contains("Hostel")
    val isOthers = category == "Others"
    val isSAC = category == "SAC"

    val problems = when (category) {
        "Boy's Hostel", "Girl's Hostel" -> listOf("Ragging", "Electrical", "Plumbing", "Carpentry", "Wifi/Internet", "Cleaning", "Others")
        "Academic Block", "SAC" -> listOf("Ragging", "Furniture", "AC/Fan", "Water Dispenser", "Cleanliness", "Equipments", "Others")
        else -> listOf("Ragging", "General Complaint", "Suggestion", "Security Issue", "Others")
    }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Report Issue for: $category", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))

        if (isBoysHostel) {
            ExposedDropdownMenuBox(expanded = expandedAnnex, onExpandedChange = { expandedAnnex = !expandedAnnex }) {
                OutlinedTextField(
                    value = selectedAnnex, onValueChange = {}, readOnly = true, label = { Text("Select Hostel Annex") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAnnex) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = expandedAnnex, onDismissRequest = { expandedAnnex = false }) {
                    annexOptions.forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { selectedAnnex = option; expandedAnnex = false })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        ExposedDropdownMenuBox(expanded = expandedProblem, onExpandedChange = { expandedProblem = !expandedProblem }) {
            OutlinedTextField(
                value = selectedProblem, onValueChange = {}, readOnly = true, label = { Text("Problem Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedProblem) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(expanded = expandedProblem, onDismissRequest = { expandedProblem = false }) {
                problems.forEach { problem ->
                    DropdownMenuItem(text = { Text(problem) }, onClick = { selectedProblem = problem; expandedProblem = false })
                }
            }
        }

        if (!isOthers) {
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = locationInput,
                onValueChange = { newValue ->
                    if (isHostel) { if (newValue.all { it.isDigit() }) locationInput = newValue }
                    else { locationInput = newValue }
                },
                label = { Text(if (isHostel) "Room Number" else if (isSAC) "Hall Name" else "Floor") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth().height(150.dp))

        Spacer(Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
        ) {
            Checkbox(
                checked = isUrgentManual,
                onCheckedChange = { isUrgentManual = it },
                colors = CheckboxDefaults.colors(checkedColor = Color.Red)
            )
            Text(
                "Mark as Urgent (Safety/Emergency)",
                color = if (isUrgentManual) Color.Red else Color.Gray,
                fontWeight = if (isUrgentManual) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp
            )
        }

        Button(
            onClick = {
                val isAnnexSelected = !isBoysHostel || (isBoysHostel && selectedAnnex != "Select Annex")
                if (selectedProblem == "Select Problem Type" || description.isBlank() || !isAnnexSelected) {
                    Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                isSubmitting = true

                // 1. IMPROVED STABLE COPIES
                val stableDescription = description
                val stableProblem = selectedProblem
                val stableLocation = locationInput

                // 2. FIXED ANNEX LOGIC: Now checks for both Boys and Girls Hostels
                val stableAnnex = when {
                    category.contains("Hostel") -> selectedAnnex
                    else -> "Campus"
                }

                val keywords = listOf("ragging", "fight", "bully", "emergency", "medical", "suicide", "theft", "harass")
                val hasKeyword = keywords.any { stableDescription.lowercase().contains(it) } || stableProblem == "Ragging"

                db.collection("all_grievances")
                    .whereEqualTo("category", category)
                    .whereEqualTo("problemType", stableProblem)
                    .whereEqualTo("status", "Pending")
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val isRepeatedIssue = snapshot.size() >= 2
                        val finalUrgentStatus = isUrgentManual || hasKeyword || isRepeatedIssue
                        val urgencyReason = when {
                            isUrgentManual -> "Student Flagged"
                            hasKeyword -> "Safety Keyword Detected"
                            isRepeatedIssue -> "High Frequency Issue"
                            else -> "Normal"
                        }

                        val report = hashMapOf(
                            "category" to category,
                            "annex" to stableAnnex,
                            "problemType" to stableProblem,
                            "location" to stableLocation,
                            "description" to stableDescription,
                            "userEmail" to email,
                            "status" to "Pending",
                            "isUrgent" to finalUrgentStatus,
                            "urgencyReason" to urgencyReason,
                            "timestamp" to Timestamp.now()
                        )

                        db.collection("all_grievances").add(report)
                            .addOnSuccessListener { docRef ->
                                if (finalUrgentStatus) {
                                    db.collection("urgent_alerts").document(docRef.id).set(report)

                                    db.collection("admins").get().addOnSuccessListener { adminDocs ->
                                        val allAdminEmails = adminDocs.documents.map { it.id }

                                        if (allAdminEmails.isNotEmpty()) {
                                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse("mailto:")
                                                putExtra(Intent.EXTRA_EMAIL, allAdminEmails.toTypedArray())
                                                putExtra(Intent.EXTRA_SUBJECT, "🚨 URGENT: $stableProblem")

                                                // 3. CLEANER EMAIL BODY
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "A high-priority issue has been reported via the portal.\n\n" +
                                                        "Problem: $stableProblem\n" +
                                                        "Category: $category\n" +
                                                        "Location: $stableLocation ($stableAnnex)\n" +
                                                        "Urgency Reason: $urgencyReason\n\n" +
                                                        "Details:\n$stableDescription" +
                                                        "\n\n\nReported by:$email\n\n"
                                                )
                                            }
                                            context.startActivity(intent)
                                        }
                                    }
                                }

                                isSubmitting = false
                                selectedProblem = "Select Problem Type"
                                description = ""
                                locationInput = ""
                                isUrgentManual = false
                                Toast.makeText(context, "Grievance Logged Successfully", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { isSubmitting = false }
                    }
                    .addOnFailureListener { isSubmitting = false }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = !isSubmitting
        ) {
            if (isSubmitting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            else Text("Submit Grievance")
        }
    }
}

@Composable
fun GrievanceTicketCard(data: Map<String, Any>, isAdmin: Boolean, db: FirebaseFirestore) {
    val docId = data["docId"] as? String ?: ""
    val currentStatus = data["status"] as? String ?: "Pending"

    // NEW: Get urgency data from the document
    val isUrgent = data["isUrgent"] as? Boolean ?: false
    val urgencyReason = data["urgencyReason"] as? String ?: ""

    var showStatusMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(if (isUrgent) 8.dp else 2.dp),
        // If it's urgent, we give it a red border
        border = if (isUrgent) BorderStroke(2.dp, Color.Red) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // 1. URGENT BADGE (Only shows if isUrgent is true)
            if (isUrgent) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${data["category"]} - ${data["problemType"]}", fontWeight = FontWeight.Bold)
                    Text("Loc: ${data["location"]} (${data["annex"]})", style = MaterialTheme.typography.bodySmall)
                }

                val badgeColor = when (currentStatus) {
                    "Resolved" -> Color(0xFF4CAF50)
                    "In Progress" -> Color(0xFF2196F3)
                    else -> Color(0xFFFFA500)
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.clickable(enabled = isAdmin) { showStatusMenu = true }
                ) {
                    Text(
                        text = currentStatus.uppercase(),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Text(
                text = data["description"].toString(),
                modifier = Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium
            )

            if (isAdmin) {
                Text("Filed by: ${data["userEmail"]}", fontSize = 10.sp, color = Color.Gray)

                // Add Dropdown logic same as before...
                DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                    listOf("Pending", "In Progress", "Resolved").forEach { status ->
                        DropdownMenuItem(
                            text = { Text(status) },
                            onClick = {
                                if (docId.isNotEmpty()) { db.collection("all_grievances").document(docId).update("status", status) }
                                showStatusMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}
