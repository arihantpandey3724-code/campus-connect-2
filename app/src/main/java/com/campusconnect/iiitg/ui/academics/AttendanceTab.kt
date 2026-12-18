package com.campusconnect.iiitg.ui.academics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.ceil

@Composable
fun AttendanceTab() {
    val db = FirebaseFirestore.getInstance()
    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Unknown"

    var courseList by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var attendanceData by remember { mutableStateOf<Map<String, Map<String, Any>>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }

    DisposableEffect(userEmail) {
        val coursesListener = db.collection("user_courses").whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    courseList = snap.documents.map { it.data?.plus("docId" to it.id) ?: emptyMap() }
                }
            }

        val attendanceListener = db.collection("attendance").whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val map = mutableMapOf<String, Map<String, Any>>()
                    snap.documents.forEach { doc ->
                        val data = doc.data ?: emptyMap()
                        val courseId = data["courseId"].toString()
                        map[courseId] = data.plus("attDocId" to doc.id)
                    }
                    attendanceData = map
                }
                isLoading = false
            }

        onDispose {
            coursesListener.remove()
            attendanceListener.remove()
        }
    }

    if (isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(40.dp))
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(courseList) { course ->
                val courseId = course["docId"].toString()
                val data = attendanceData[courseId] ?: emptyMap()

                val attended = (data["attended"] as? Long)?.toInt() ?: 0
                val total = (data["total"] as? Long)?.toInt() ?: 0
                val percentage = if (total > 0) (attended.toFloat() / total.toFloat()) else 0f

                // PREDICTIVE LOGIC
                val neededToReach75 = if (percentage < 0.75f) {
                    ceil((0.75 * total - attended) / 0.25).toInt()
                } else 0

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(course["courseName"].toString(), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(course["courseCode"].toString(), color = Color.Gray, fontSize = 12.sp)

                        Spacer(Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { percentage },
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                            color = if (percentage < 0.75f) Color.Red else Color(0xFF4CAF50),
                            trackColor = Color.LightGray.copy(0.3f)
                        )

                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${(percentage * 100).toInt()}% Attendance", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = when {
                                    percentage < 0.75f -> "⚠️ Need $neededToReach75 more"
                                    percentage > 0.75f -> "Attendance over 75 percent"
                                    else -> "On the margin"
                                },
                                fontSize = 12.sp,
                                color = if (percentage < 0.75f) Color.Red else Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            AttendanceCounter(
                                label = "Attended",
                                count = attended,
                                onUpdate = { newAttended ->
                                    if (newAttended <= total) {
                                        updateAttendance(db, userEmail, courseId, data["attDocId"]?.toString(), newAttended, total)
                                    }
                                }
                            )

                            AttendanceCounter(
                                label = "Held",
                                count = total,
                                onUpdate = { newTotal ->
                                    val adjustedAttended = if (attended > newTotal) newTotal else attended
                                    updateAttendance(db, userEmail, courseId, data["attDocId"]?.toString(), adjustedAttended, newTotal)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceCounter(label: String, count: Int, onUpdate: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (count > 0) onUpdate(count - 1) }) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(32.dp))
            }
            Text("$count", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            IconButton(onClick = { onUpdate(count + 1) }) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(32.dp))
            }
        }
    }
}

fun updateAttendance(db: FirebaseFirestore, email: String, courseId: String, docId: String?, attended: Int, total: Int) {
    val data = hashMapOf(
        "userEmail" to email,
        "courseId" to courseId,
        "attended" to attended,
        "total" to total,
        "lastUpdated" to Timestamp.now()
    )

    if (docId != null) {
        // Update existing record
        db.collection("attendance").document(docId).set(data)
    } else {
        // Create first-time record
        db.collection("attendance").add(data)
    }
}
