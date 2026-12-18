package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Announcement
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.PortalControls
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@Composable
fun AdminDashboardTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel,
    onNavigateTab: (AdminSectionTab) -> Unit
) {
    val context = LocalContext.current
    val controls = uiState.portalControls

    var showMessagesDialog by remember { mutableStateOf(false) }
    var leaveClosedMsgDraft by remember { mutableStateOf("") }
    var rebateClosedMsgDraft by remember { mutableStateOf("") }
    var grievanceClosedMsgDraft by remember { mutableStateOf("") }

    if (showMessagesDialog && profile.canManagePortalControls) {
        AlertDialog(
            onDismissRequest = { showMessagesDialog = false },
            title = { Text("Online Form Pause Notices") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Shown to students when an online form is paused. Existing requests and query replies continue working.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    OutlinedTextField(
                        value = leaveClosedMsgDraft,
                        onValueChange = { leaveClosedMsgDraft = it },
                        label = { Text("Leave Form Paused Notice") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = rebateClosedMsgDraft,
                        onValueChange = { rebateClosedMsgDraft = it },
                        label = { Text("Mess Rebate Paused Notice") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = grievanceClosedMsgDraft,
                        onValueChange = { grievanceClosedMsgDraft = it },
                        label = { Text("Grievance Form Paused Notice") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.updatePortalControls(
                        controls = controls.copy(
                            leavesClosedMessage = leaveClosedMsgDraft,
                            rebatesClosedMessage = rebateClosedMsgDraft,
                            grievancesClosedMessage = grievanceClosedMsgDraft
                        ),
                        actor = profile
                    ) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    showMessagesDialog = false
                }) { Text("Save Notices") }
            },
            dismissButton = {
                TextButton(onClick = { showMessagesDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            text = "Operational Overview",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Signed in as ${profile.designation} • Scope: ${profile.scope}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        Spacer(Modifier.height(16.dp))

        if (profile.canManageGrievances && uiState.urgentOpenGrievancesCount > 0) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clickable { onNavigateTab(AdminSectionTab.GRIEVANCES) },
                border = BorderStroke(1.5.dp, Color.Red),
                colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.urgentOpenGrievancesCount} Urgent Grievance Alert(s)",
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Text(
                            text = "Tap to review high-priority or safety reports immediately.",
                            fontSize = 12.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }

        val kpiCards = buildList {
            if (profile.canManageLeaves) {
                add(
                    Triple(
                        "Active Leaves",
                        uiState.pendingLeavesCount.toString(),
                        Pair(Icons.Default.Hotel, AdminSectionTab.LEAVES)
                    )
                )
            }
            if (profile.canManageMess) {
                add(
                    Triple(
                        "Active Rebates",
                        uiState.pendingRebatesCount.toString(),
                        Pair(Icons.Default.Restaurant, AdminSectionTab.MESS)
                    )
                )
            }
            if (profile.canManageGrievances) {
                add(
                    Triple(
                        "Open Grievances",
                        uiState.openGrievancesCount.toString(),
                        Pair(Icons.AutoMirrored.Filled.Announcement, AdminSectionTab.GRIEVANCES)
                    )
                )
            }
            if (profile.canViewStudents) {
                add(
                    Triple(
                        "IIITG Students",
                        uiState.students.size.toString(),
                        Pair(Icons.Default.People, AdminSectionTab.STUDENTS)
                    )
                )
            }
            if (profile.canManageNotices) {
                add(
                    Triple(
                        "Published Notices",
                        uiState.notices.size.toString(),
                        Pair(Icons.Default.Campaign, AdminSectionTab.NOTICES)
                    )
                )
            }
        }

        kpiCards.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { (label, value, meta) ->
                    AdminKpiCard(
                        title = label,
                        countText = value,
                        icon = meta.first,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(meta.second) }
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(8.dp))

        // Online Form Portal Controls (Toggleable only by SUPER_ADMIN / IT Cell)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Online Student Form Portals",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (profile.canManagePortalControls) {
                IconButton(
                    onClick = {
                        leaveClosedMsgDraft = controls.leavesClosedMessage
                        rebateClosedMsgDraft = controls.rebatesClosedMessage
                        grievanceClosedMsgDraft = controls.grievancesClosedMessage
                        showMessagesDialog = true
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Pause Notices", modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PortalToggleRow(
                    title = "Outstation Leave Form",
                    enabled = controls.leavesFormEnabled,
                    canEdit = profile.canManagePortalControls,
                    onToggle = { next ->
                        adminViewModel.updatePortalControls(controls.copy(leavesFormEnabled = next), profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                PortalToggleRow(
                    title = "Mess Rebate Form",
                    enabled = controls.rebatesFormEnabled,
                    canEdit = profile.canManagePortalControls,
                    onToggle = { next ->
                        adminViewModel.updatePortalControls(controls.copy(rebatesFormEnabled = next), profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                PortalToggleRow(
                    title = "Grievance Submission Form",
                    enabled = controls.grievancesFormEnabled,
                    canEdit = profile.canManagePortalControls,
                    onToggle = { next ->
                        adminViewModel.updatePortalControls(controls.copy(grievancesFormEnabled = next), profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                Text(
                    text = if (profile.canManagePortalControls) {
                        "IT Cell / Super Admin can pause new submissions without affecting existing requests or query replies."
                    } else {
                        "Live portal availability (managed by IT Cell / Super Admin)."
                    },
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Role Permissions & Quick Jump",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PermissionRow("Outstation Leaves", profile.canManageLeaves) { onNavigateTab(AdminSectionTab.LEAVES) }
                PermissionRow("Mess Menu & Rebates", profile.canManageMess) { onNavigateTab(AdminSectionTab.MESS) }
                PermissionRow("Grievance Redressal", profile.canManageGrievances) { onNavigateTab(AdminSectionTab.GRIEVANCES) }
                PermissionRow("IIITG Student Directory (Edit/Import)", profile.canManageStudents) { onNavigateTab(AdminSectionTab.STUDENTS) }
                PermissionRow("Official Notice Board", profile.canManageNotices) { onNavigateTab(AdminSectionTab.NOTICES) }
                PermissionRow("Calendar & Directories", profile.canManageCampusData) { onNavigateTab(AdminSectionTab.CAMPUS_DATA) }
                PermissionRow("Manage Officials & Roles", profile.canManageAdmins) { onNavigateTab(AdminSectionTab.TEAM_LOGS) }
                PermissionRow("View Audit Logs", profile.canViewAuditLogs) { onNavigateTab(AdminSectionTab.TEAM_LOGS) }
            }
        }
    }
}

@Composable
private fun PortalToggleRow(
    title: String,
    enabled: Boolean,
    canEdit: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                text = if (enabled) "Accepting new online submissions" else "Paused — only existing requests active",
                fontSize = 11.sp,
                color = if (enabled) Color(0xFF2E7D32) else Color(0xFFC62828)
            )
        }
        if (canEdit) {
            Switch(checked = enabled, onCheckedChange = onToggle)
        } else {
            Surface(
                color = if (enabled) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color(0xFFF44336).copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = if (enabled) "OPEN" else "PAUSED",
                    color = if (enabled) Color(0xFF2E7D32) else Color(0xFFC62828),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    countText: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(114.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(countText, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text(title, style = MaterialTheme.typography.labelMedium, color = Color.DarkGray)
            }
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    allowed: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (allowed) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (allowed) MaterialTheme.colorScheme.onSurface else Color.Gray,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
                color = if (allowed) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color.Gray.copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = if (allowed) "OPEN TAB" else "RESTRICTED",
                    color = if (allowed) Color(0xFF2E7D32) else Color.Gray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            if (allowed) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open",
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
