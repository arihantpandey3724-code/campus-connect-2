package com.campusconnect.iiitg

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.ui.academics.AcademicsModule
import com.campusconnect.iiitg.ui.admin.AdminShell
import com.campusconnect.iiitg.ui.auth.AdminLoginScreen
import com.campusconnect.iiitg.ui.auth.AuthGate
import com.campusconnect.iiitg.ui.auth.ManualLoginScreen
import com.campusconnect.iiitg.ui.calendar.CalendarModule
import com.campusconnect.iiitg.ui.dashboard.DashboardScreen
import com.campusconnect.iiitg.ui.future.FutureProjectsModule
import com.campusconnect.iiitg.ui.grievance.GrievanceModule
import com.campusconnect.iiitg.ui.hostel.HostelModule
import com.campusconnect.iiitg.ui.links.LinksModule
import com.campusconnect.iiitg.ui.mess.MessModule
import com.campusconnect.iiitg.ui.notice.NoticeBoardModule
import com.campusconnect.iiitg.ui.profile.StudentProfileScreen
import com.campusconnect.iiitg.viewmodel.AppSessionViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        CampusSuperApp()
                    }
                }
            }
        }
    }
}

@Composable
fun CampusSuperApp(sessionViewModel: AppSessionViewModel = viewModel()) {
    val session by sessionViewModel.uiState.collectAsState()
    val userEmail = session.currentUser?.email ?: "Unknown"
    var showAdminLoginPortal by remember { mutableStateOf(false) }

    BackHandler(enabled = session.currentUser == null && showAdminLoginPortal) {
        showAdminLoginPortal = false
    }

    BackHandler(enabled = session.currentUser != null && session.isUnlocked && !session.isAdminMode && session.currentScreen != "Dashboard") {
        sessionViewModel.navigateTo("Dashboard")
    }

    if (session.currentUser == null) {
        if (showAdminLoginPortal) {
            AdminLoginScreen(
                sessionViewModel = sessionViewModel,
                onBackToStudentLogin = { showAdminLoginPortal = false }
            )
        } else {
            ManualLoginScreen(
                sessionViewModel = sessionViewModel,
                onOpenAdminPortal = { showAdminLoginPortal = true }
            )
        }
    } else if (!session.isUnlocked) {
        AuthGate(
            onSuccess = { sessionViewModel.unlockSession() },
            onLogout = {
                showAdminLoginPortal = false
                sessionViewModel.logout()
            }
        )
    } else if (session.isAdminMode && session.adminProfile != null) {
        AdminShell(
            adminProfile = session.adminProfile!!,
            onLock = { sessionViewModel.lockSession() },
            onSwitchToStudentView = { sessionViewModel.switchToStudentView() },
            onLogout = {
                showAdminLoginPortal = false
                sessionViewModel.logout()
            }
        )
    } else {
        // Student experience stays clean; admins previewing student mode don't get mixed admin controls here.
        val isPreviewingAsAdmin = session.isAdmin
        when (session.currentScreen) {
            "Dashboard" -> DashboardScreen(
                userEmail = session.currentUser?.email ?: "Student",
                onNavigate = { sessionViewModel.navigateTo(it) },
                onLock = { sessionViewModel.lockSession() },
                onLogout = {
                    showAdminLoginPortal = false
                    sessionViewModel.logout()
                },
                onReturnToAdminConsole = if (isPreviewingAsAdmin) {
                    { sessionViewModel.switchToAdminConsole() }
                } else {
                    null
                }
            )
            "Grievance" -> GrievanceModule(
                isAdminUser = false,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Academics" -> AcademicsModule(
                isAdminUser = false,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Hostel" -> HostelModule(
                isAdminUser = false,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Mess" -> MessModule(
                isAdmin = false,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Calendar" -> CalendarModule(
                isAdminUser = false,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Notice" -> NoticeBoardModule(
                isAdmin = false,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Links" -> LinksModule(onBack = { sessionViewModel.navigateTo("Dashboard") })
            "Future" -> FutureProjectsModule(onBack = { sessionViewModel.navigateTo("Dashboard") })
            "Profile" -> StudentProfileScreen(
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
        }
    }
}
