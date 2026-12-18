package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppSessionUiState(
    val currentUser: FirebaseUser? = null,
    val isUnlocked: Boolean = false,
    val isAdmin: Boolean = false,
    val currentScreen: String = "Dashboard"
)

class AppSessionViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppSessionUiState(currentUser = authRepository.currentVerifiedUser())
    )
    val uiState: StateFlow<AppSessionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val reloaded = authRepository.reloadVerifiedUser()
            if (reloaded != null) {
                val admin = authRepository.checkIsAdmin(reloaded.email)
                _uiState.value = _uiState.value.copy(currentUser = reloaded, isAdmin = admin)
            }
        }
    }

    fun onLoginSuccess() {
        val user = authRepository.currentVerifiedUser()
        _uiState.value = _uiState.value.copy(
            currentUser = user,
            isUnlocked = true
        )
        refreshAdminStatus(user?.email)
    }

    fun refreshAdminStatus(email: String?) {
        viewModelScope.launch {
            val admin = authRepository.checkIsAdmin(email)
            _uiState.value = _uiState.value.copy(isAdmin = admin)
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

    fun logout() {
        authRepository.signOut()
        _uiState.value = AppSessionUiState(
            currentUser = null,
            isUnlocked = false,
            isAdmin = false,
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
                    onLoginSuccess()
                    onSuccess()
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Login failed")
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
