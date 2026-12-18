package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.AdminRepository
import com.campusconnect.iiitg.data.repository.AuthRepository
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppSessionUiState(
    val currentUser: FirebaseUser? = null,
    val isUnlocked: Boolean = false,
    val adminProfile: AdminProfile? = null,
    val isAdminMode: Boolean = false,
    val currentScreen: String = "Dashboard"
) {
    val isAdmin: Boolean
        get() = adminProfile != null && adminProfile.isActive
}

class AppSessionViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val adminRepository: AdminRepository = AdminRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppSessionUiState(currentUser = authRepository.currentVerifiedUser())
    )
    val uiState: StateFlow<AppSessionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val reloaded = authRepository.reloadVerifiedUser()
            if (reloaded != null) {
                val profile = authRepository.getAdminProfile(reloaded.email)
                val activeProfile = profile?.takeIf { it.isActive }
                _uiState.value = _uiState.value.copy(
                    currentUser = reloaded,
                    adminProfile = activeProfile,
                    isAdminMode = activeProfile != null
                )
            }
        }
    }

    fun onStudentLoginSuccess() {
        val user = authRepository.currentVerifiedUser()
        _uiState.value = _uiState.value.copy(
            currentUser = user,
            isUnlocked = true,
            isAdminMode = false
        )
        viewModelScope.launch {
            val profile = authRepository.getAdminProfile(user?.email)?.takeIf { it.isActive }
            _uiState.value = _uiState.value.copy(adminProfile = profile)
        }
    }

    fun unlockSession() {
        _uiState.value = _uiState.value.copy(isUnlocked = true)
    }

    fun lockSession() {
        _uiState.value = _uiState.value.copy(isUnlocked = false)
    }

    fun navigateTo(screen: String) {
        _uiState.value = _uiState.value.copy(currentScreen = screen)
    }

    fun switchToStudentView() {
        _uiState.value = _uiState.value.copy(
            isAdminMode = false,
            currentScreen = "Dashboard"
        )
    }

    fun switchToAdminConsole() {
        if (_uiState.value.isAdmin) {
            _uiState.value = _uiState.value.copy(isAdminMode = true)
        }
    }

    fun logout() {
        authRepository.signOut()
        _uiState.value = AppSessionUiState(
            currentUser = null,
            isUnlocked = false,
            adminProfile = null,
            isAdminMode = false,
            currentScreen = "Dashboard"
        )
    }

    fun loginWithEmail(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            authRepository.login(email, password)
                .onSuccess {
                    onStudentLoginSuccess()
                    onSuccess()
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Login failed")
                }
        }
    }

    fun fetchOfficialsForRole(
        role: AdminRole,
        onResult: (Result<List<AdminProfile>>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(adminRepository.fetchOfficialsByRole(role))
        }
    }

    fun loginAsAdmin(
        email: String,
        password: String,
        expectedRole: AdminRole?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            authRepository.loginAsAdmin(email, password, expectedRole)
                .onSuccess { profile ->
                    _uiState.value = _uiState.value.copy(
                        currentUser = authRepository.currentVerifiedUser(),
                        isUnlocked = true,
                        adminProfile = profile,
                        isAdminMode = true,
                        currentScreen = "Dashboard"
                    )
                    onSuccess()
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Admin authentication failed")
                }
        }
    }

    fun registerWithEmail(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            authRepository.register(email, password)
                .onSuccess { onSuccess() }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Registration failed")
                }
        }
    }

    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            authRepository.sendPasswordReset(email)
                .onSuccess { onSuccess() }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Failed to send reset link")
                }
        }
    }
}
