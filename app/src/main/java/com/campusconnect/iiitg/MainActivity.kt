package com.campusconnect.iiitg

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// --- MAIN ACTIVITY ---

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
fun CampusSuperApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = FirebaseFirestore.getInstance()

    // 1. User State
    var currentUser by remember {
        mutableStateOf(if (auth.currentUser?.isEmailVerified == true) auth.currentUser else null)
    }

    // 2. Navigation & Admin States
    var isUnlocked by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf("Dashboard") }
    var isAdmin by remember { mutableStateOf(false) }

    // --- CRITICAL: THE BACK BUTTON LOGIC ---
    // If user is on any screen other than Dashboard, back button returns to Dashboard.
    // If user is ALREADY on Dashboard, BackHandler is disabled, so the app closes.
    BackHandler(enabled = currentScreen != "Dashboard" && isUnlocked && currentUser != null) {
        currentScreen = "Dashboard"
    }

    // 3. Sync verification state
    LaunchedEffect(Unit) {
        auth.currentUser?.let { user ->
            user.reload().addOnCompleteListener {
                if (user.isEmailVerified) {
                    currentUser = user
                }
            }
        }
    }

    // 4. Admin Whitelist Check
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            val email = currentUser!!.email?.lowercase() ?: ""
            db.collection("admins").document(email).get()
                .addOnSuccessListener { isAdmin = it.exists() }
        }
    }

    // --- UI ROUTING ---
    if (!isUnlocked) {
        AuthGate(onSuccess = { isUnlocked = true })
    } else if (currentUser == null) {
        ManualLoginScreen(onLoginSuccess = { currentUser = auth.currentUser })
    } else {
        when (currentScreen) {
            "Dashboard" -> DashboardScreen(
                userEmail = currentUser?.email ?: "Student",
                onNavigate = { currentScreen = it },
                onLock = { isUnlocked = false },
                onLogout = {
                    auth.signOut()
                    currentUser = null
                    isUnlocked = false
                    isAdmin = false
                    currentScreen = "Dashboard"
                }
            )
            "Grievance" -> GrievanceModule(
                isAdminUser = isAdmin,
                userEmail = currentUser?.email ?: "Unknown",
                onBack = { currentScreen = "Dashboard" }
            )
            "Academics" -> AcademicsModule(isAdminUser = isAdmin, onBack = { currentScreen = "Dashboard" })
            "Hostel" -> HostelModule(isAdminUser = isAdmin, onBack = { currentScreen = "Dashboard" })
            "Mess" -> MessModule(isAdmin = isAdmin, onBack = { currentScreen = "Dashboard" })
            "Calendar" -> CalendarModule(isAdminUser = isAdmin, onBack = { currentScreen = "Dashboard" })
            "Notice" -> NoticeBoardModule(isAdmin = isAdmin, onBack = { currentScreen = "Dashboard" })
            "Links" -> LinksModule(onBack = { currentScreen = "Dashboard" })
            "Future" -> FutureProjectsModule(onBack = { currentScreen = "Dashboard" })
        }
    }
}
