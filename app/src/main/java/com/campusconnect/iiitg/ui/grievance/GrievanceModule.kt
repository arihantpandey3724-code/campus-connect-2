package com.campusconnect.iiitg.ui.grievance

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.data.repository.PortalConfigRepository
import com.campusconnect.iiitg.data.repository.RequestDetailRepository
import com.campusconnect.iiitg.data.repository.StudentRepository
import com.campusconnect.iiitg.model.PortalControls
import com.campusconnect.iiitg.model.StudentProfile
import com.campusconnect.iiitg.ui.components.LiveRequestDetailModal
import com.campusconnect.iiitg.ui.components.PortalPausedBanner
import com.campusconnect.iiitg.ui.components.RequestKind
import com.campusconnect.iiitg.ui.components.RequestSummaryCard
import com.campusconnect.iiitg.utils.safeEmailMultiple
import com.campusconnect.iiitg.viewmodel.GrievanceViewModel
import kotlinx.coroutines.launch

@Composable
fun GrievanceModule(
    isAdminUser: Boolean,
    userEmail: String,
    onBack: () -> Unit,
    grievanceViewModel: GrievanceViewModel = viewModel()
) {
    var activeSubTab by remember { mutableStateOf("Boy's Hostel") }
    val portalRepo = remember { PortalConfigRepository() }
    val portalControls by produceState(initialValue = PortalControls()) {
        portalRepo.observePortalControls().collect { value = it }
    }

    androidx.activity.compose.BackHandler(enabled = activeSubTab != "Boy's Hostel") { activeSubTab = "Boy's Hostel" }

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
            GrievanceStatusList(grievanceViewModel, userEmail, isAdminUser)
        } else if (!portalControls.grievancesFormEnabled) {
            PortalPausedBanner("Grievance Form Paused", portalControls.grievancesClosedMessage)
        } else {
            GrievanceForm(activeSubTab, grievanceViewModel, userEmail)
        }
    }
}

@Composable
fun GrievanceStatusList(grievanceViewModel: GrievanceViewModel, currentUserEmail: String, isAdmin: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by grievanceViewModel.uiState.collectAsState()
    val studentRepo = remember { StudentRepository() }
    val detailRepo = remember { RequestDetailRepository() }

    val studentProfile by produceState<StudentProfile?>(initialValue = null, key1 = currentUserEmail) {
        studentRepo.observeStudentProfile(currentUserEmail).collect { value = it }
    }
    var selectedTicketDocId by remember { mutableStateOf<String?>(null) }
    var isActionBusy by remember { mutableStateOf(false) }

    DisposableEffect(currentUserEmail, isAdmin) {
        grievanceViewModel.startObserving(isAdmin, currentUserEmail)
        onDispose { grievanceViewModel.stopObserving() }
    }

    val selectedTicket = selectedTicketDocId?.let { id ->
        uiState.grievances.firstOrNull { it["docId"]?.toString() == id }
    }
    if (selectedTicket != null) {
        val docId = selectedTicket["docId"]?.toString().orEmpty()
        LiveRequestDetailModal(
            kind = RequestKind.GRIEVANCE,
            requestData = selectedTicket,
            studentProfile = studentProfile,
            isAdminView = false,
            isBusy = isActionBusy,
            onDismiss = { selectedTicketDocId = null },
            onStudentReply = { reply ->
                isActionBusy = true
                scope.launch {
                    detailRepo.replyToQueryAsStudent(
                        collectionName = "all_grievances",
                        docId = docId,
                        studentEmail = currentUserEmail,
                        studentName = studentProfile?.displayLabel ?: currentUserEmail.substringBefore("@"),
                        replyMessage = reply
                    ).onSuccess {
                        isActionBusy = false
                        Toast.makeText(context, "Reply sent to Grievance Cell", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        isActionBusy = false
                        Toast.makeText(context, err.localizedMessage ?: "Failed to send reply", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.loadError != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(uiState.loadError!!, color = Color.Red)
            }
        } else if (uiState.grievances.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No grievances submitted yet.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.grievances, key = { it["docId"]?.toString() ?: it.hashCode().toString() }) { data ->
                    val docId = data["docId"]?.toString().orEmpty()
                    val status = data["status"]?.toString() ?: "Pending"
                    val isUrgent = data["isUrgent"] as? Boolean ?: false
                    val meta = if (status == "Query Raised") {
                        "Official query raised — tap to view & reply"
                    } else {
                        "Tap for full details, remarks & queries"
                    }
                    RequestSummaryCard(
                        title = "${data["category"]} - ${data["problemType"]}",
                        subtitle = "${data["location"]} (${data["annex"]})",
                        metaLine = meta,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrievanceForm(category: String, grievanceViewModel: GrievanceViewModel, email: String) {
    val context = LocalContext.current
    val uiState by grievanceViewModel.uiState.collectAsState()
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
                    value = selectedAnnex,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select Hostel Annex") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAnnex) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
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
                value = selectedProblem,
                onValueChange = {},
                readOnly = true,
                label = { Text("Problem Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedProblem) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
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
                    if (isHostel) {
                        if (newValue.all { it.isDigit() }) locationInput = newValue
                    } else {
                        locationInput = newValue
                    }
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

                val stableDescription = description
                val stableProblem = selectedProblem
                val stableLocation = locationInput
                val cleanEmail = email.trim().lowercase()
                val stableAnnex = when {
                    isBoysHostel -> selectedAnnex
                    category == "Girl's Hostel" -> "Girl's Hostel"
                    else -> "Campus"
                }

                grievanceViewModel.submitGrievance(
                    category = category,
                    annex = stableAnnex,
                    problemType = stableProblem,
                    location = stableLocation,
                    description = stableDescription,
                    userEmail = cleanEmail,
                    isUrgentManual = isUrgentManual,
                    onSuccess = { result ->
                        if (result.isUrgent && result.adminEmails.isNotEmpty()) {
                            safeEmailMultiple(
                                context = context,
                                recipients = result.adminEmails.toTypedArray(),
                                subject = "URGENT: $stableProblem",
                                body = "A high-priority issue has been reported via the portal.\n\n" +
                                    "Problem: $stableProblem\n" +
                                    "Category: $category\n" +
                                    "Location: $stableLocation ($stableAnnex)\n" +
                                    "Urgency Reason: ${result.urgencyReason}\n\n" +
                                    "Details:\n$stableDescription\n\n\n" +
                                    "Reported by: $cleanEmail\n\n"
                            )
                        }
                        selectedProblem = "Select Problem Type"
                        description = ""
                        locationInput = ""
                        isUrgentManual = false
                        Toast.makeText(context, "Grievance Logged Successfully", Toast.LENGTH_SHORT).show()
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                )
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = !uiState.isSubmitting
        ) {
            if (uiState.isSubmitting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            else Text("Submit Grievance")
        }
    }
}
