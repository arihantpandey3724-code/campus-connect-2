package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.model.CampusScopes
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTeamAndLogsTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    val showTeam = profile.canManageAdmins
    val showLogs = profile.canViewAuditLogs

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var isEditingExisting by remember { mutableStateOf(false) }

    var editEmail by remember { mutableStateOf("") }
    var editName by remember { mutableStateOf("") }
    var editRole by remember { mutableStateOf(AdminRole.WARDEN) }
    var editScope by remember { mutableStateOf("ALL") }
    var editDesignation by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editActive by remember { mutableStateOf(true) }

    var roleDropdownOpen by remember { mutableStateOf(false) }
    var scopeDropdownOpen by remember { mutableStateOf(false) }
    var officialToDelete by remember { mutableStateOf<AdminProfile?>(null) }

    fun openAddOfficial() {
        isEditingExisting = false
        editEmail = ""
        editName = ""
        editRole = AdminRole.WARDEN
        editScope = "Annex-2A"
        editDesignation = ""
        editPhone = ""
        editActive = true
        showEditorDialog = true
    }

    fun openEditOfficial(target: AdminProfile) {
        isEditingExisting = true
        editEmail = target.email
        editName = target.name
        editRole = target.role
        editScope = target.scope
        editDesignation = target.designation
        editPhone = target.phone
        editActive = target.isActive
        showEditorDialog = true
    }

    if (showEditorDialog) {
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (isEditingExisting) "Edit Official" else "Add Official to Admin Roster") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { if (!isEditingExisting) editEmail = it.trim().lowercase() },
                        label = { Text("Official Email") },
                        readOnly = isEditingExisting,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = roleDropdownOpen,
                        onExpandedChange = { roleDropdownOpen = !roleDropdownOpen }
                    ) {
                        OutlinedTextField(
                            value = editRole.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Role") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleDropdownOpen) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = roleDropdownOpen,
                            onDismissRequest = { roleDropdownOpen = false }
                        ) {
                            AdminRole.entries.forEach { role ->
                                DropdownMenuItem(
                                    text = { Text(role.displayName) },
                                    onClick = { editRole = role; roleDropdownOpen = false }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = scopeDropdownOpen,
                        onExpandedChange = { scopeDropdownOpen = !scopeDropdownOpen }
                    ) {
                        OutlinedTextField(
                            value = editScope,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Hostel / Domain Scope") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = scopeDropdownOpen) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = scopeDropdownOpen,
                            onDismissRequest = { scopeDropdownOpen = false }
                        ) {
                            CampusScopes.allScopes.forEach { scopeOption ->
                                DropdownMenuItem(
                                    text = { Text(scopeOption) },
                                    onClick = { editScope = scopeOption; scopeDropdownOpen = false }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editDesignation,
                        onValueChange = { editDesignation = it },
                        label = { Text("Designation (e.g. Warden - Annex 2A)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Phone (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Official")
                        Switch(checked = editActive, onCheckedChange = { editActive = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editEmail.isBlank() || editName.isBlank()) {
                        Toast.makeText(context, "Email and Name are required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val updated = AdminProfile(
                        email = editEmail.trim().lowercase(),
                        name = editName.trim(),
                        role = editRole,
                        designation = editDesignation.trim().ifBlank { editRole.displayName },
                        scope = editScope,
                        phone = editPhone.trim(),
                        isActive = editActive
                    )
                    adminViewModel.saveOfficial(updated, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    showEditorDialog = false
                }) { Text("Save Official") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (officialToDelete != null) {
        val target = officialToDelete!!
        AlertDialog(
            onDismissRequest = { officialToDelete = null },
            title = { Text("Remove Official?") },
            text = { Text("Revoke administrative access for ${target.displayLabel} (${target.email})?") },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.deleteOfficial(target.email, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    officialToDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { officialToDelete = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showTeam && showLogs) {
            TabRow(selectedTabIndex = selectedSubTab, modifier = Modifier.padding(bottom = 12.dp)) {
                Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("Officials Roster") })
                Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("Audit Logs") })
            }
        }

        val showingTeam = showTeam && (!showLogs || selectedSubTab == 0)

        if (showingTeam) {
            Button(
                onClick = { openAddOfficial() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Add / Assign Official Role")
            }

            if (uiState.officials.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No officials found.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.officials) { official ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (official.isActive) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                } else {
                                    Color.LightGray.copy(alpha = 0.25f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(official.displayLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = if (official.isActive) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color.Red.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = if (official.isActive) official.role.shortLabel else "INACTIVE",
                                                color = if (official.isActive) Color(0xFF2E7D32) else Color.Red,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text("${official.designation} • Scope: ${official.scope}", fontSize = 12.sp, color = Color.DarkGray)
                                    Text(official.email, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                }

                                IconButton(onClick = { openEditOfficial(official) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                if (official.email != profile.email) {
                                    IconButton(onClick = { officialToDelete = official }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }
            if (uiState.auditLogs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No admin actions logged yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.auditLogs) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.action, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    Text(dateFmt.format(entry.timestamp.toDate()), fontSize = 11.sp, color = Color.Gray)
                                }
                                Text("${entry.actorName} (${entry.actorRole}) • ${entry.actorEmail}", fontSize = 11.sp, color = Color.DarkGray)
                                if (entry.details.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(entry.details, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
