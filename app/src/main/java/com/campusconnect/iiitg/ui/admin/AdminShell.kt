package com.campusconnect.iiitg.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.viewmodel.AdminViewModel

enum class AdminSectionTab(val title: String) {
    OVERVIEW("Overview"),
    LEAVES("Leaves"),
    MESS("Mess"),
    GRIEVANCES("Grievances"),
    STUDENTS("Students"),
    NOTICES("Notices"),
    CAMPUS_DATA("Campus Data"),
    TEAM_LOGS("Team & Logs")
}

@Composable
fun AdminShell(
    adminProfile: AdminProfile,
    onLock: () -> Unit,
    onSwitchToStudentView: () -> Unit,
    onLogout: () -> Unit,
    adminViewModel: AdminViewModel = viewModel()
) {
    val uiState by adminViewModel.uiState.collectAsState()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val availableTabs = remember(adminProfile) {
        buildList {
            add(AdminSectionTab.OVERVIEW)
            if (adminProfile.canManageLeaves) add(AdminSectionTab.LEAVES)
            if (adminProfile.canManageMess) add(AdminSectionTab.MESS)
            if (adminProfile.canManageGrievances) add(AdminSectionTab.GRIEVANCES)
            if (adminProfile.canViewStudents) add(AdminSectionTab.STUDENTS)
            if (adminProfile.canManageNotices) add(AdminSectionTab.NOTICES)
            if (adminProfile.canManageCampusData) add(AdminSectionTab.CAMPUS_DATA)
            if (adminProfile.canManageAdmins || adminProfile.canViewAuditLogs) add(AdminSectionTab.TEAM_LOGS)
        }
    }

    var activeTab by remember { mutableStateOf(AdminSectionTab.OVERVIEW) }
    if (activeTab !in availableTabs) {
        activeTab = AdminSectionTab.OVERVIEW
    }

    DisposableEffect(adminProfile) {
        adminViewModel.startObserving(adminProfile)
        onDispose { adminViewModel.stopObserving() }
    }

    BackHandler(enabled = activeTab != AdminSectionTab.OVERVIEW) {
        activeTab = AdminSectionTab.OVERVIEW
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Sign Out of Admin Console?") },
            text = { Text("You will be signed out of ${adminProfile.email}.") },
            confirmButton = {
                Button(onClick = {
                    showLogoutConfirm = false
                    onLogout()
                }) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IIITG Admin Console",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${adminProfile.displayLabel} • ${adminProfile.role.shortLabel} (${adminProfile.scope})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                IconButton(onClick = onSwitchToStudentView) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Student Preview")
                }
                IconButton(onClick = onLock) {
                    Icon(Icons.Default.Lock, contentDescription = "Lock Session")
                }
                IconButton(onClick = { showLogoutConfirm = true }) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.Red)
                }
            }
        }

        val selectedIndex = availableTabs.indexOf(activeTab).coerceAtLeast(0)
        ScrollableTabRow(
            selectedTabIndex = selectedIndex,
            edgePadding = 12.dp
        ) {
            availableTabs.forEach { tab ->
                val badgeSuffix = when (tab) {
                    AdminSectionTab.LEAVES -> if (uiState.pendingLeavesCount > 0) " (${uiState.pendingLeavesCount})" else ""
                    AdminSectionTab.MESS -> if (uiState.pendingRebatesCount > 0) " (${uiState.pendingRebatesCount})" else ""
                    AdminSectionTab.GRIEVANCES -> if (uiState.openGrievancesCount > 0) " (${uiState.openGrievancesCount})" else ""
                    else -> ""
                }
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = {
                        Text(
                            text = "${tab.title}$badgeSuffix",
                            fontSize = 13.sp,
                            fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Spacer(Modifier.width(4.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp)) {
            when (activeTab) {
                AdminSectionTab.OVERVIEW -> AdminDashboardTab(
                    profile = adminProfile,
                    uiState = uiState,
                    adminViewModel = adminViewModel,
                    onNavigateTab = { target ->
                        if (target in availableTabs) activeTab = target
                    }
                )
                AdminSectionTab.LEAVES -> AdminLeavesTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.MESS -> AdminMessTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.GRIEVANCES -> AdminGrievancesTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.STUDENTS -> AdminStudentsTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.NOTICES -> AdminNoticesTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.CAMPUS_DATA -> AdminCampusDataTab(adminProfile, uiState, adminViewModel)
                AdminSectionTab.TEAM_LOGS -> AdminTeamAndLogsTab(adminProfile, uiState, adminViewModel)
            }
        }
    }
}
