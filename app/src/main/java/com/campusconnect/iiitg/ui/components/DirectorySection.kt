package com.campusconnect.iiitg.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusconnect.iiitg.model.Contact
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObject

@Composable
fun DirectorySection(
    collectionName: String,
    isAdmin: Boolean = false,
    addTitle: String,
    addButtonLabel: String,
    searchPlaceholder: String,
    saveToast: String,
    deleteToast: String,
    accentColor: Color,
    containerColor: Color
) {
    val context = LocalContext.current
    val db = Firebase.firestore
    val contacts = remember { mutableStateListOf<Contact>() }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    var nName by remember { mutableStateOf("") }
    var nRole by remember { mutableStateOf("") }
    var nPhone by remember { mutableStateOf("") }
    var nEmail by remember { mutableStateOf("") }

    DisposableEffect(collectionName) {
        val listener = db.collection(collectionName).orderBy("name")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    isLoading = false
                    return@addSnapshotListener
                }
                contacts.clear()
                snapshot?.documents?.forEach { doc ->
                    val contact = doc.toObject<Contact>()?.copy(id = doc.id)
                    if (contact != null) contacts.add(contact)
                }
                isLoading = false
            }
        onDispose { listener.remove() }
    }

    val filteredContacts = contacts.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.role.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = containerColor)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(addTitle, fontWeight = FontWeight.Bold, color = accentColor)
                    OutlinedTextField(value = nName, onValueChange = { nName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nRole, onValueChange = { nRole = it }, label = { Text("Role") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nPhone, onValueChange = { nPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nEmail, onValueChange = { nEmail = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (nName.isNotBlank()) {
                                val newContact = Contact(name = nName, role = nRole, phone = nPhone, email = nEmail)
                                db.collection(collectionName).add(newContact)
                                    .addOnSuccessListener {
                                        nName = ""; nRole = ""; nPhone = ""; nEmail = ""
                                        Toast.makeText(context, saveToast, Toast.LENGTH_SHORT).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) { Text(addButtonLabel) }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(searchPlaceholder) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(filteredContacts) { contact ->
                    DirectoryContactCard(
                        contact = contact,
                        isAdmin = isAdmin,
                        onDelete = {
                            db.collection(collectionName).document(contact.id).delete()
                                .addOnSuccessListener { Toast.makeText(context, deleteToast, Toast.LENGTH_SHORT).show() }
                        }
                    )
                }
            }
        }
    }
}
