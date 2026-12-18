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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.ui.components.DirectorySection
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel
import java.time.Instant.ofEpochMilli
import java.time.ZoneId

private enum class CampusDataSection(val label: String) {
    CALENDAR("Calendar"),
    CAMPUS_DIR("Campus Dir."),
    HOSTEL_DIR("Hostel Dir.")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCampusDataTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    val sections = remember(profile) {
        buildList {
            if (profile.canManageCalendar) add(CampusDataSection.CALENDAR)
            if (profile.canManageCampusDirectory) add(CampusDataSection.CAMPUS_DIR)
            if (profile.canManageHostelDirectory) add(CampusDataSection.HOSTEL_DIR)
        }
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0))

    var showAddHolidayDialog by remember { mutableStateOf(false) }
    var holidayTitle by remember { mutableStateOf("") }
    var holidayDate by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        holidayDate = ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showAddHolidayDialog) {
        AlertDialog(
            onDismissRequest = { showAddHolidayDialog = false },
            title = { Text("Add Institute Holiday / Event") },
            text = {
                Column {
                    OutlinedTextField(
                        value = holidayTitle,
                        onValueChange = { holidayTitle = it },
                        label = { Text("Event / Holiday Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = holidayDate,
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.DateRange, "Pick Date")
                            }
                        }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (holidayTitle.isBlank() || holidayDate.isBlank()) {
                        Toast.makeText(context, "Fill title and date", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    adminViewModel.addHoliday(holidayTitle.trim(), holidayDate, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    showAddHolidayDialog = false
                    holidayTitle = ""
                    holidayDate = ""
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddHolidayDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (sections.isEmpty()) return

    Column(modifier = Modifier.fillMaxSize()) {
        if (sections.size > 1) {
            TabRow(selectedTabIndex = safeIndex, modifier = Modifier.padding(bottom = 12.dp)) {
                sections.forEachIndexed { index, sec ->
                    Tab(selected = safeIndex == index, onClick = { selectedIndex = index }, text = { Text(sec.label) })
                }
            }
        }

        when (sections[safeIndex]) {
            CampusDataSection.CALENDAR -> {
                Button(
                    onClick = { showAddHolidayDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Global Calendar Holiday / Event")
                }

                if (uiState.calendarEvents.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No global calendar events added.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.calendarEvents) { event ->
                            val title = event["title"]?.toString() ?: "Event"
                            val date = event["date"]?.toString().orEmpty()
                            val docId = event["docId"]?.toString().orEmpty()
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, fontWeight = FontWeight.Bold)
                                        Text(date, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                    IconButton(onClick = {
                                        if (docId.isNotEmpty()) {
                                            adminViewModel.deleteHoliday(docId, title, profile) { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CampusDataSection.CAMPUS_DIR -> {
                DirectorySection(
                    collectionName = "directory",
                    isAdmin = true,
                    addTitle = "Admin: Add Campus Contact",
                    addButtonLabel = "Save to Directory",
                    searchPlaceholder = "Search campus directory...",
                    saveToast = "Saved!",
                    deleteToast = "Deleted",
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                )
            }

            CampusDataSection.HOSTEL_DIR -> {
                DirectorySection(
                    collectionName = "hostel_directory",
                    isAdmin = true,
                    addTitle = "Admin: Add Hostel Staff",
                    addButtonLabel = "Add Staff",
                    searchPlaceholder = "Search hostel staff...",
                    saveToast = "Saved to Hostel List!",
                    deleteToast = "Removed",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                )
            }
        }
    }
}
