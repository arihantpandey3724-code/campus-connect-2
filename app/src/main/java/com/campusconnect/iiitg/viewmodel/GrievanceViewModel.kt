package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.GrievanceRepository
import com.campusconnect.iiitg.data.repository.GrievanceSubmitResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GrievanceUiState(
    val grievances: List<Map<String, Any>> = emptyList(),
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val isSubmitting: Boolean = false
)

class GrievanceViewModel(
    private val repository: GrievanceRepository = GrievanceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GrievanceUiState())
    val uiState: StateFlow<GrievanceUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun startObserving(isAdmin: Boolean, userEmail: String) {
        val cleanEmail = userEmail.trim().lowercase()
        if (cleanEmail == "unknown" || cleanEmail.isEmpty()) {
            _uiState.value = _uiState.value.copy(isLoading = false)
            return
        }
        observeJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, loadError = null)
        observeJob = viewModelScope.launch {
            repository.observeGrievances(isAdmin, cleanEmail).collect { result ->
                result.onSuccess { list ->
                    _uiState.value = _uiState.value.copy(
                        grievances = list,
                        isLoading = false,
                        loadError = null
                    )
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        loadError = err.localizedMessage ?: "Failed to load grievances"
                    )
                }
            }
        }
    }

    fun stopObserving() {
        observeJob?.cancel()
        observeJob = null
    }

    fun submitGrievance(
        category: String,
        annex: String,
        problemType: String,
        location: String,
        description: String,
        userEmail: String,
        isUrgentManual: Boolean,
        onSuccess: (GrievanceSubmitResult) -> Unit,
        onError: (String) -> Unit
    ) {
        _uiState.value = _uiState.value.copy(isSubmitting = true)
        viewModelScope.launch {
            repository.submitGrievance(
                category = category,
                annex = annex,
                problemType = problemType,
                location = location,
                description = description,
                userEmail = userEmail,
                isUrgentManual = isUrgentManual
            ).onSuccess { result ->
                _uiState.value = _uiState.value.copy(isSubmitting = false)
                onSuccess(result)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isSubmitting = false)
                onError(err.localizedMessage ?: "Failed to submit grievance")
            }
        }
    }

    fun updateStatus(docId: String, status: String) {
        viewModelScope.launch {
            repository.updateStatus(docId, status)
        }
    }
}
