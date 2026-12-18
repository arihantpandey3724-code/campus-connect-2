package com.campusconnect.iiitg.ui.dashboard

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DashboardScreen(
    userEmail: String,
    onNavigate: (String) -> Unit,
    onLock: () -> Unit,
    onLogout: () -> Unit,
    onReturnToAdminConsole: (() -> Unit)? = null
) {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Welcome,", style = MaterialTheme.typography.bodyLarge)
                Text(userEmail.substringBefore("@"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onLogout) { Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.Red) }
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
