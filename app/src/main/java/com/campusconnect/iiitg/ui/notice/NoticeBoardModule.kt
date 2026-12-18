package com.campusconnect.iiitg.ui.notice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.campusconnect.iiitg.model.Notice
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeBoardModule(isAdmin: Boolean, onBack: () -> Unit) {
    val db = FirebaseFirestore.getInstance()
    var notices by remember { mutableStateOf<List<Notice>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    // Form States for Admin
    var nTitle by remember { mutableStateOf("") }
    var nContent by remember { mutableStateOf("") }

    // Listen to Firestore
    DisposableEffect(Unit) {
        val listener = db.collection("notices").orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                notices = snap?.documents?.mapNotNull { doc ->
                    doc.toObject<Notice>()?.copy(id = doc.id)
                } ?: emptyList()
                isLoading = false
            }
        onDispose { listener.remove() }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Post Official Notice") },
            text = {
                Column {
                    OutlinedTextField(value = nTitle, onValueChange = { nTitle = it }, label = { Text("Notice Title") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.padding(top = 8.dp))
                    OutlinedTextField(value = nContent, onValueChange = { nContent = it }, label = { Text("Detailed Information") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (nTitle.isNotBlank()) {
                        val notice = Notice(
                            title = nTitle,
                            content = nContent,
                            date = LocalDate.now().toString()
                        )
                        db.collection("notices").add(notice)
                        showAddDialog = false
                        nTitle = ""; nContent = ""
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Campus Notice Board", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        // --- ADMIN ONLY BUTTON ---
        if (isAdmin) {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Add New Announcement")
            }
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (notices.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No active notices.", color = Color.Gray) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(notices) { notice ->
                    NoticeCard(notice, isAdmin) {
                        db.collection("notices").document(notice.id).delete()
                    }
                }
            }
        }
    }
}

@Composable
fun NoticeCard(notice: Notice, isAdmin: Boolean, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)) // Light Yellow Note Paper style
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(notice.date, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                if (isAdmin) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f))
                    }
                }
            }
            Text(notice.title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = Color.Black)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
            Text(notice.content, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
        }
    }
}
