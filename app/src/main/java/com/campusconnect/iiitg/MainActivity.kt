package com.campusconnect.iiitg

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusconnect.iiitg.ui.academics.AcademicsModule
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
import com.campusconnect.iiitg.viewmodel.AppSessionViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CampusSuperApp()
                }
            }
        }
    }
}

@Composable
fun CampusSuperApp(sessionViewModel: AppSessionViewModel = viewModel()) {
    val session by sessionViewModel.uiState.collectAsState()
    val userEmail = session.currentUser?.email ?: "Unknown"

    BackHandler(enabled = session.currentScreen != "Dashboard" && session.isUnlocked && session.currentUser != null) {
        sessionViewModel.navigateTo("Dashboard")
    }

    if (session.currentUser == null) {
        ManualLoginScreen(sessionViewModel = sessionViewModel)
    } else if (!session.isUnlocked) {
        AuthGate(
            onSuccess = { sessionViewModel.unlockSession() },
            onLogout = { sessionViewModel.logout() }
        )
    } else {
        when (session.currentScreen) {
            "Dashboard" -> DashboardScreen(
                userEmail = session.currentUser?.email ?: "Student",
                onNavigate = { sessionViewModel.navigateTo(it) },
                onLock = { sessionViewModel.lockSession() },
                onLogout = { sessionViewModel.logout() }
            )
            "Grievance" -> GrievanceModule(
                isAdminUser = session.isAdmin,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Academics" -> AcademicsModule(
                isAdminUser = session.isAdmin,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Hostel" -> HostelModule(
                isAdminUser = session.isAdmin,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Mess" -> MessModule(
                isAdmin = session.isAdmin,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Calendar" -> CalendarModule(
                isAdminUser = session.isAdmin,
                userEmail = userEmail,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Notice" -> NoticeBoardModule(
                isAdmin = session.isAdmin,
                onBack = { sessionViewModel.navigateTo("Dashboard") }
            )
            "Links" -> LinksModule(onBack = { sessionViewModel.navigateTo("Dashboard") })
            "Future" -> FutureProjectsModule(onBack = { sessionViewModel.navigateTo("Dashboard") })
        }
    }
}
