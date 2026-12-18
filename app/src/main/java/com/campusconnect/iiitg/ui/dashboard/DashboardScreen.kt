package com.campusconnect.iiitg.ui.dashboard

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun DashboardScreen(
    userEmail: String,
    onNavigate: (String) -> Unit,
    onLock: () -> Unit,
    onLogout: () -> Unit,
    onReturnToAdminConsole: (() -> Unit)? = null
) {
    val studentRepo = remember { StudentRepository() }
    val studentProfile by produceState<StudentProfile?>(initialValue = null, key1 = userEmail) {
        studentRepo.observeStudentProfile(userEmail).collect { value = it }
    }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Welcome,", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = studentProfile?.displayLabel ?: userEmail.substringBefore("@"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onLogout) { Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.Red) }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigate("Profile") },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (studentProfile?.isVerified == true) Icons.Default.Verified else Icons.Default.Person,
                    contentDescription = null,
                    tint = if (studentProfile?.isVerified == true) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (studentProfile == null) "Complete Your IIITG Profile" else "My IIITG Profile",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = studentProfile?.let { "${it.shortAcademicLine} • ${it.hostelLine}" }
                            ?: "Add roll number, hostel, and parent contact details",
                        fontSize = 11.sp,
                        color = Color.DarkGray
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open Profile", tint = Color.Gray)
            }
        }

        if (onReturnToAdminConsole != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onReturnToAdminConsole,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Return to Admin Console")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Campus Services", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

        val modules = listOf(
            Triple("Grievance", "📢", MaterialTheme.colorScheme.primaryContainer),
            Triple("Academics", "📚", MaterialTheme.colorScheme.secondaryContainer),
            Triple("Hostel", "🏠", MaterialTheme.colorScheme.tertiaryContainer),
            Triple("Mess", "🍱", Color(0xFFFFE0B2)),
            Triple("Calendar", "📅", Color(0xFFC8E6C9)),
            Triple("Notice", "📌", Color(0xFFB3E5FC)),
            Triple("Links", "🔗", Color(0xFFE1BEE7)),
            Triple("Future", "🚀", Color(0xFFFFD1DC))
        )

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            modules.chunked(2).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (title, emoji, color) ->
                        Card(
                            onClick = { onNavigate(title) },
                            modifier = Modifier.weight(1f).height(140.dp).padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = color)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(emoji, fontSize = 40.sp)
                                    Text(title, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            OutlinedButton(onClick = onLock, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock session")
                Spacer(Modifier.width(8.dp))
                Text("Secure App Session")
            }
        }
    }
}
