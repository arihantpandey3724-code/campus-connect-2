package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.HostelRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HostelUiState(
    val leaves: List<Map<String, Any>> = emptyList(),
    val errorMessage: String? = null
)

class HostelViewModel(
    private val repository: HostelRepository = HostelRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HostelUiState())
    val uiState: StateFlow<HostelUiState> = _uiState.asStateFlow()

    private var leavesJob: Job? = null

    fun startObservingLeaves(isAdmin: Boolean, userEmail: String) {
        leavesJob?.cancel()
        leavesJob = viewModelScope.launch {
            repository.observeLeaves(isAdmin, userEmail).collect { result ->
                result.onSuccess { list ->
                    _uiState.value = _uiState.value.copy(leaves = list, errorMessage = null)
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = err.localizedMessage ?: "Failed to load leave records"
                    )
                }
            }
        }
    }

    fun stopObservingLeaves() {
        leavesJob?.cancel()
        leavesJob = null
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun submitLeave(
        destination: String,
        departureDate: String,
        returnDate: String = "",
        reason: String = "",
        parentContact: String,
        userEmail: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = { msg -> _uiState.value = _uiState.value.copy(errorMessage = msg) }
    ) {
        viewModelScope.launch {
            repository.submitLeave(destination, departureDate, returnDate, reason, parentContact, userEmail)
                .onSuccess { onSuccess() }
                .onFailure { err -> onError(err.localizedMessage ?: "Failed to submit leave request") }
        }
    }

    fun updateLeaveStatus(docId: String, status: String) {
        viewModelScope.launch {
            repository.updateLeaveStatus(docId, status)
        }
    }

    fun withdrawLeave(docId: String) {
        viewModelScope.launch {
            repository.withdrawLeave(docId)
        }
    }
}
