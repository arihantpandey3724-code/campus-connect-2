package com.campusconnect.iiitg.ui.hostel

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.data.repository.PortalConfigRepository
import com.campusconnect.iiitg.data.repository.RequestDetailRepository
import com.campusconnect.iiitg.data.repository.StudentRepository
import com.campusconnect.iiitg.model.PortalControls
import com.campusconnect.iiitg.model.StudentProfile
import com.campusconnect.iiitg.ui.components.DirectorySection
import com.campusconnect.iiitg.ui.components.LiveRequestDetailModal
import com.campusconnect.iiitg.ui.components.PortalPausedBanner
import com.campusconnect.iiitg.ui.components.RequestKind
import com.campusconnect.iiitg.ui.components.RequestSummaryCard
import com.campusconnect.iiitg.viewmodel.HostelViewModel
import kotlinx.coroutines.launch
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
    val scope = rememberCoroutineScope()
    val uiState by hostelViewModel.uiState.collectAsState()

    val portalRepo = remember { PortalConfigRepository() }
    val studentRepo = remember { StudentRepository() }
    val detailRepo = remember { RequestDetailRepository() }

    val portalControls by produceState(initialValue = PortalControls()) {
        portalRepo.observePortalControls().collect { value = it }
    }
    val studentProfile by produceState<StudentProfile?>(initialValue = null, key1 = userEmail) {
        studentRepo.observeStudentProfile(userEmail).collect { value = it }
    }

    var destination by remember { mutableStateOf("") }
    var departureDate by remember { mutableStateOf("") }
    var returnDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var parentContact by remember { mutableStateOf("") }
    var prefilledParent by remember { mutableStateOf(false) }

    var activeDateField by remember { mutableStateOf("departure") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    var selectedLeaveDocId by remember { mutableStateOf<String?>(null) }
    var isActionBusy by remember { mutableStateOf(false) }

    LaunchedEffect(studentProfile) {
        val defaultParent = studentProfile?.parentPhone.orEmpty()
        if (!prefilledParent && parentContact.isBlank() && defaultParent.isNotBlank()) {
            parentContact = defaultParent
            prefilledParent = true
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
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
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        val picked = ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                        if (activeDateField == "departure") departureDate = picked else returnDate = picked
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }

    val selectedLeave = selectedLeaveDocId?.let { id ->
        uiState.leaves.firstOrNull { it["docId"]?.toString() == id }
    }
    if (selectedLeave != null) {
        val docId = selectedLeave["docId"]?.toString().orEmpty()
        LiveRequestDetailModal(
            kind = RequestKind.LEAVE,
            requestData = selectedLeave,
            studentProfile = studentProfile,
            isAdminView = false,
            isBusy = isActionBusy,
            onDismiss = { selectedLeaveDocId = null },
            onStudentReply = { reply ->
                isActionBusy = true
                scope.launch {
                    detailRepo.replyToQueryAsStudent(
                        collectionName = "leaves",
                        docId = docId,
                        studentEmail = userEmail,
                        studentName = studentProfile?.displayLabel ?: userEmail.substringBefore("@"),
                        replyMessage = reply
                    ).onSuccess {
                        isActionBusy = false
                        Toast.makeText(context, "Reply sent to administration", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        isActionBusy = false
                        Toast.makeText(context, err.localizedMessage ?: "Failed to send reply", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onStudentWithdrawOrCancel = {
                if (docId.isNotEmpty()) {
                    hostelViewModel.withdrawLeave(docId)
                    selectedLeaveDocId = null
                    Toast.makeText(context, "Leave request withdrawn", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Hostel Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        TabRow(selectedTabIndex = selectedTab, modifier = Modifier.padding(vertical = 16.dp)) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Leave") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dir.") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History") })
        }

        when (selectedTab) {
            0 -> {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (!portalControls.leavesFormEnabled) {
                        PortalPausedBanner("Outstation Leave Form Paused", portalControls.leavesClosedMessage)
                    } else {
                        Text("Apply for Outstation Leave", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = destination,
                            onValueChange = { destination = it },
                            label = { Text("Destination *") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = departureDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Departure Date *") },
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { activeDateField = "departure"; showDatePicker = true }) {
                                        Icon(Icons.Default.DateRange, "Select Departure Date")
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier.matchParentSize().clickable {
                                    activeDateField = "departure"
                                    showDatePicker = true
                                }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = returnDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Expected Return Date (Optional)") },
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { activeDateField = "return"; showDatePicker = true }) {
                                        Icon(Icons.Default.DateRange, "Select Return Date")
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier.matchParentSize().clickable {
                                    activeDateField = "return"
                                    showDatePicker = true
                                }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = parentContact,
                            onValueChange = { parentContact = it },
                            label = { Text("Parent's Contact") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason for Leave (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                if (destination.isBlank() || departureDate.isBlank()) {
                                    Toast.makeText(context, "Destination and Departure Date are required", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (returnDate.isNotBlank() && returnDate < departureDate) {
                                    Toast.makeText(context, "Return date cannot be before departure date", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                hostelViewModel.submitLeave(
                                    destination = destination,
                                    departureDate = departureDate,
                                    returnDate = returnDate,
                                    reason = reason,
                                    parentContact = parentContact,
                                    userEmail = userEmail,
                                    onSuccess = {
                                        Toast.makeText(context, "Submitted Successfully!", Toast.LENGTH_SHORT).show()
                                        destination = ""; departureDate = ""; returnDate = ""; reason = ""
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Submit for Approval") }
                    }
                }
            }

            1 -> {
                HostelDirectory(isAdmin = isAdminUser)
            }

            2 -> {
                if (uiState.leaves.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No records found") }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.leaves, key = { it["docId"]?.toString() ?: it.hashCode().toString() }) { leave ->
                            val status = leave["status"]?.toString() ?: "Pending"
                            val docId = leave["docId"]?.toString().orEmpty()
                            val dep = leave["departureDate"]?.toString().orEmpty()
                            val ret = leave["returnDate"]?.toString().orEmpty()
                            val subtitle = if (ret.isNotBlank()) "Departure: $dep → Return: $ret" else "Departure: $dep"
                            val promptHint = if (status == "Query Raised") {
                                "Official query raised — tap to view & reply"
                            } else {
                                "Tap for full details, remarks & queries"
                            }

                            RequestSummaryCard(
                                title = leave["destination"]?.toString() ?: "Leave Request",
                                subtitle = subtitle,
                                metaLine = promptHint,
                                status = status,
                                isVerified = leave["isVerified"] as? Boolean ?: false,
                                hasOpenQuery = leave["hasOpenQuery"] as? Boolean ?: false,
                                onClick = { selectedLeaveDocId = docId }
                            )
                        }
                    }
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
