package com.campusconnect.iiitg.ui.calendar

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

private fun formatIsoDate(year: Int, month: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

private fun matchesDisplayMonth(rawDate: String?, year: Int, month: Int): Boolean {
    if (rawDate.isNullOrBlank()) return false
    val paddedPrefix = String.format(Locale.US, "%04d-%02d-", year, month)
    val unpaddedPrefix = "$year-$month-"
    return rawDate.startsWith(paddedPrefix) || rawDate.startsWith(unpaddedPrefix)
}

private fun matchesDate(rawDate: String?, year: Int, month: Int, day: Int): Boolean {
    if (rawDate.isNullOrBlank()) return false
    return rawDate == formatIsoDate(year, month, day) || rawDate == "$year-$month-$day"
}

// --- NATIONAL HOLIDAY REGISTRY ---
fun getNationalHoliday(month: Int, day: Int): String? {
    return when ("$month-$day") {
        "1-26" -> "Republic Day"
        "8-15" -> "Independence Day"
        "10-2" -> "Gandhi Jayanti"
        "12-25" -> "Christmas"
        "1-1" -> "New Year's Day"
        "5-1" -> "Labour Day"
        "10-31" -> "Sardar Patel Jayanti"
        else -> null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarModule(isAdminUser: Boolean, onBack: () -> Unit) {
    val db = FirebaseFirestore.getInstance()
    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Unknown"

    var monthOffset by remember { mutableIntStateOf(0) }

    val displayCalendar = Calendar.getInstance().apply {
        add(Calendar.MONTH, monthOffset)
    }
    val displayMonth = displayCalendar.get(Calendar.MONTH) + 1
    val displayYear = displayCalendar.get(Calendar.YEAR)

    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val monthName = monthNames[displayMonth - 1]

    var globalEvents by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var personalEvents by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedDateForEvent by remember { mutableStateOf("") }
    var newEventTitle by remember { mutableStateOf("") }
    var isHolidayEntry by remember { mutableStateOf(false) }

    DisposableEffect(userEmail) {
        val globalListener = db.collection("campus_calendar").addSnapshotListener { snap, _ ->
            if (snap != null) globalEvents = snap.documents.map { it.data?.plus("docId" to it.id) ?: emptyMap() }
        }
        val personalListener = db.collection("user_events").whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, _ ->
                if (snap != null) personalEvents = snap.documents.map { it.data?.plus("docId" to it.id) ?: emptyMap() }
            }
        onDispose {
            globalListener.remove()
            personalListener.remove()
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Event for $selectedDateForEvent") },
            text = {
                Column {
                    OutlinedTextField(value = newEventTitle, onValueChange = { newEventTitle = it }, label = { Text("Event Title") })
                    if (isAdminUser) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                            Checkbox(checked = isHolidayEntry, onCheckedChange = { isHolidayEntry = it })
                            Text("Mark as Global Holiday")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val collection = if (isHolidayEntry && isAdminUser) "campus_calendar" else "user_events"
                    db.collection(collection).add(
                        hashMapOf(
                            "title" to newEventTitle,
                            "date" to selectedDateForEvent,
                            "type" to if (isHolidayEntry) "Holiday" else "Personal",
                            "userEmail" to userEmail
                        )
                    )
                    showAddDialog = false
                    newEventTitle = ""
                    isHolidayEntry = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Campus Calendar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))

            if (monthOffset != 0) {
                TextButton(onClick = { monthOffset = 0 }) {
                    Text("Today", fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { monthOffset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Prev") }
            Text("$monthName $displayYear", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = { monthOffset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next") }
        }

        Text("Long press dates to add events", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))

        CalendarGrid(
            displayMonth = displayMonth,
            displayYear = displayYear,
            globalEvents = globalEvents,
            personalEvents = personalEvents,
            monthOffset = monthOffset,
            onDateLongClick = { date ->
                selectedDateForEvent = date
                showAddDialog = true
            }
        )

        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(Color.Black, "Today")
            LegendItem(Color(0xFFF44336), "Holiday")
            LegendItem(Color(0xFF2196F3), "Event")
        }

        Spacer(Modifier.height(16.dp))
        Text("Events in $monthName", fontWeight = FontWeight.Bold)

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                for (day in 1..31) {
                    val holiday = getNationalHoliday(displayMonth, day)
                    if (holiday != null) {
                        EventItemRow(mapOf("title" to holiday, "date" to formatIsoDate(displayYear, displayMonth, day)), false, db, "")
                    }
                }
            }
            items(globalEvents.filter { matchesDisplayMonth(it["date"]?.toString(), displayYear, displayMonth) }) { event ->
                EventItemRow(event, isAdminUser, db, "campus_calendar")
            }
            items(personalEvents.filter { matchesDisplayMonth(it["date"]?.toString(), displayYear, displayMonth) }) { event ->
                EventItemRow(event, true, db, "user_events")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarGrid(
    displayMonth: Int,
    displayYear: Int,
    globalEvents: List<Map<String, Any>>,
    personalEvents: List<Map<String, Any>>,
    monthOffset: Int,
    onDateLongClick: (String) -> Unit
) {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, displayYear)
        set(Calendar.MONTH, displayMonth - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = calendar.get(Calendar.DAY_OF_WEEK) - 1
    val today = Calendar.getInstance()
    val todayYear = today.get(Calendar.YEAR)
    val todayMonth = today.get(Calendar.MONTH) + 1
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    Column(modifier = Modifier.background(Color.LightGray.copy(0.1f), RoundedCornerShape(12.dp)).padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        for (row in 0 until 6) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNum = (row * 7 + col) - firstDayOffset + 1
                    val dateString = if (dayNum in 1..daysInMonth) formatIsoDate(displayYear, displayMonth, dayNum) else ""

                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { if (dayNum in 1..daysInMonth) onDateLongClick(dateString) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNum in 1..daysInMonth) {
                            val isToday = monthOffset == 0 &&
                                displayYear == todayYear &&
                                displayMonth == todayMonth &&
                                dayNum == todayDay
                            val isNatHoliday = getNationalHoliday(displayMonth, dayNum) != null
                            val isDbHoliday = globalEvents.any { matchesDate(it["date"]?.toString(), displayYear, displayMonth, dayNum) }
                            val checkCal = Calendar.getInstance().apply { set(displayYear, displayMonth - 1, dayNum) }
                            val isWeekend = checkCal.get(Calendar.DAY_OF_WEEK).let { it == 1 || it == 7 }

                            val isRedDay = isNatHoliday || isDbHoliday || isWeekend
                            val hasPersonalEvent = personalEvents.any { matchesDate(it["date"]?.toString(), displayYear, displayMonth, dayNum) }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isToday -> Color.Black
                                        isRedDay -> Color(0xFFF44336)
                                        else -> Color.Transparent
                                    }
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        color = if (isToday || isRedDay) Color.White else Color.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 14.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                if (hasPersonalEvent) {
                                    Box(Modifier.size(4.dp).background(if (isRedDay || isToday) Color.Cyan else Color.Blue, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, color = Color.Gray)
    }
}

@Composable
fun EventItemRow(event: Map<String, Any>, canDelete: Boolean, db: FirebaseFirestore, collection: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(event["title"]?.toString() ?: "Event", fontWeight = FontWeight.Bold)
                Text(event["date"]?.toString() ?: "", style = MaterialTheme.typography.bodySmall)
            }
            if (canDelete && collection.isNotEmpty()) {
                IconButton(onClick = { db.collection(collection).document(event["docId"].toString()).delete() }) {
                    Icon(Icons.Default.Delete, "Delete", tint = Color.LightGray)
                }
            }
        }
    }
}
