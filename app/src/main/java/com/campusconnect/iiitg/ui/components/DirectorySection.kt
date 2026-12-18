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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.model.Contact
import com.campusconnect.iiitg.viewmodel.DirectoryViewModel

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
    containerColor: Color,
    directoryViewModel: DirectoryViewModel = viewModel(key = collectionName)
) {
    val context = LocalContext.current
    val uiState by directoryViewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    var nName by remember { mutableStateOf("") }
    var nRole by remember { mutableStateOf("") }
    var nPhone by remember { mutableStateOf("") }
    var nEmail by remember { mutableStateOf("") }

    DisposableEffect(collectionName) {
        directoryViewModel.startObserving(collectionName)
        onDispose { directoryViewModel.stopObserving() }
    }

    val filteredContacts = uiState.contacts.filter {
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
                                directoryViewModel.addContact(collectionName, newContact) {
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

        if (uiState.isLoading) {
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
                            directoryViewModel.deleteContact(collectionName, contact.id) {
                                Toast.makeText(context, deleteToast, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}
