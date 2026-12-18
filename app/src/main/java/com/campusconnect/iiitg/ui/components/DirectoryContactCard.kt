package com.campusconnect.iiitg.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.Contact
import com.campusconnect.iiitg.utils.safeDial
import com.campusconnect.iiitg.utils.safeEmail

@Composable
fun DirectoryContactCard(contact: Contact, isAdmin: Boolean = false, onDelete: () -> Unit = {}) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = contact.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = contact.role, fontSize = 13.sp, color = Color.Gray)
                if (contact.email.isNotEmpty()) {
                    Text(text = contact.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (contact.email.isNotEmpty()) {
                    IconButton(onClick = { safeEmail(context, contact.email) }) {
                        Icon(Icons.Default.Email, "Email", tint = Color(0xFF2196F3))
                    }
                }

                if (contact.phone.isNotEmpty()) {
                    IconButton(onClick = { safeDial(context, contact.phone) }) {
                        Icon(Icons.Default.Call, "Call", tint = Color(0xFF4CAF50))
                    }
                }

                if (isAdmin) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, "Delete", tint = Color.Red.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}
