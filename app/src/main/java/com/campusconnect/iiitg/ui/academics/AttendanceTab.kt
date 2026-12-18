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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.domain.AcademicCalculators
import com.campusconnect.iiitg.viewmodel.AcademicsViewModel

@Composable
fun AttendanceTab(userEmail: String, academicsViewModel: AcademicsViewModel) {
    val uiState by academicsViewModel.uiState.collectAsState()

    DisposableEffect(userEmail) {
        academicsViewModel.startObservingCourses(userEmail)
        academicsViewModel.startObservingAttendance(userEmail)
        onDispose {
            academicsViewModel.stopObservingCourses()
            academicsViewModel.stopObservingAttendance()
        }
    }

    if (uiState.isLoadingAttendance) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(40.dp))
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(uiState.courses) { course ->
                val courseId = course["docId"].toString()
                val data = uiState.attendance[courseId] ?: emptyMap()

                val attended = (data["attended"] as? Long)?.toInt() ?: 0
                val total = (data["total"] as? Long)?.toInt() ?: 0
                val percentage = if (total > 0) (attended.toFloat() / total.toFloat()) else 0f
                val neededToReach75 = AcademicCalculators.classesNeededFor75(attended, total)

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
                                        academicsViewModel.updateAttendance(
                                            userEmail = userEmail,
                                            courseId = courseId,
                                            docId = data["attDocId"]?.toString(),
                                            attended = newAttended,
                                            total = total
                                        )
                                    }
                                }
                            )

                            AttendanceCounter(
                                label = "Held",
                                count = total,
                                onUpdate = { newTotal ->
                                    val adjustedAttended = if (attended > newTotal) newTotal else attended
                                    academicsViewModel.updateAttendance(
                                        userEmail = userEmail,
                                        courseId = courseId,
                                        docId = data["attDocId"]?.toString(),
                                        attended = adjustedAttended,
                                        total = newTotal
                                    )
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
