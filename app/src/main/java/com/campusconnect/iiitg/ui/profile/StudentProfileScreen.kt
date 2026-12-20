package com.campusconnect.iiitg.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.data.repository.StudentRepository
import com.campusconnect.iiitg.model.StudentProfile

@Composable
fun StudentProfileScreen(
    userEmail: String,
    onBack: () -> Unit
) {
    val repo = remember { StudentRepository() }
    val studentProfile by produceState<StudentProfile?>(initialValue = null, key1 = userEmail) {
        repo.observeStudentProfile(userEmail).collect { value = it }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("My IIITG Record", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))

        val isVerified = studentProfile?.isVerified == true
        Surface(
            color = if (isVerified) Color(0xFF2E7D32).copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
            border = if (isVerified) BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.35f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isVerified) Icons.Default.Verified else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isVerified) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Official student records are read-only and managed exclusively by IIITG IT Cell. Contact IT Cell if any correction is needed.",
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        val profile = studentProfile
        if (profile == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Text("Not Yet Registered by IT Cell", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = "Your account (${userEmail.trim().lowercase()}) does not have an official student directory entry yet. IT Cell will register your record either manually or via institute sheet.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(profile.displayLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(profile.shortAcademicLine.ifBlank { profile.email }, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                        Text(profile.email, fontSize = 12.sp, color = Color.DarkGray)
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Academic & Hostel Info", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        ReadOnlyField("Roll Number", profile.rollNumber)
                        ReadOnlyField("Programme", profile.programme)
                        ReadOnlyField("Department", profile.department)
                        ReadOnlyField("Batch Year / Semester", "${profile.batchYear.ifBlank { "-" }} / Sem ${profile.semester.ifBlank { "-" }}")
                        ReadOnlyField("Gender", profile.gender)
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.4f))
                        ReadOnlyField("Hostel & Room", profile.hostelLine)
                        ReadOnlyField("Mess Plan", profile.messPlan)
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Contacts & Emergency", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        ReadOnlyField("Student Mobile", profile.studentPhone)
                        ReadOnlyField("Parent / Guardian", "${profile.parentName.ifBlank { "-" }} (${profile.parentRelation})")
                        ReadOnlyField("Parent Contact", profile.parentPhone)
                        ReadOnlyField("Emergency Contact", profile.emergencyContact)
                        ReadOnlyField("Blood Group", profile.bloodGroup)
                        ReadOnlyField("Home Address", profile.homeAddress)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyField(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Text(value.ifBlank { "-" }, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
