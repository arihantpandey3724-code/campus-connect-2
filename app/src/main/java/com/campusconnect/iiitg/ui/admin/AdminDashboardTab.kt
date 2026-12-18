package com.campusconnect.iiitg.ui.admin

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
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState

@Composable
fun AdminDashboardTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    onNavigateTab: (AdminSectionTab) -> Unit
) {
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
                        "Pending Leaves",
                        uiState.pendingLeavesCount.toString(),
                        Pair(Icons.Default.Hotel, AdminSectionTab.LEAVES)
                    )
                )
            }
            if (profile.canManageMess) {
                add(
                    Triple(
                        "Pending Rebates",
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
                        Pair(Icons.Default.Announcement, AdminSectionTab.GRIEVANCES)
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

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Role Permissions Summary",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PermissionRow("Outstation Leaves", profile.canManageLeaves)
                PermissionRow("Mess Menu & Rebates", profile.canManageMess)
                PermissionRow("Grievance Redressal", profile.canManageGrievances)
                PermissionRow("Official Notice Board", profile.canManageNotices)
                PermissionRow("Calendar & Directories", profile.canManageCampusData)
                PermissionRow("Manage Officials & Roles", profile.canManageAdmins)
                PermissionRow("View Audit Logs", profile.canViewAuditLogs)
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
        modifier = modifier.height(120.dp),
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
private fun PermissionRow(label: String, allowed: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp)
        Surface(
            color = if (allowed) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color.Gray.copy(alpha = 0.15f),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = if (allowed) "ENABLED" else "RESTRICTED",
                color = if (allowed) Color(0xFF2E7D32) else Color.Gray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
