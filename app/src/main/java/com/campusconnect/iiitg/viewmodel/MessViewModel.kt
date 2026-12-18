package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.MessDayMenu
import com.campusconnect.iiitg.data.repository.MessRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MessUiState(
    val breakfast: String = "",
    val lunch: String = "",
    val dinner: String = "",
    val rebateHistory: List<Map<String, Any>> = emptyList(),
    val errorMessage: String? = null
)

class MessViewModel(
    private val repository: MessRepository = MessRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MessUiState())
    val uiState: StateFlow<MessUiState> = _uiState.asStateFlow()

    private var rebatesJob: Job? = null

    fun loadMenu(day: String) {
        viewModelScope.launch {
            repository.getMenu(day).onSuccess { menu ->
                _uiState.value = _uiState.value.copy(
                    breakfast = menu.breakfast,
                    lunch = menu.lunch,
                    dinner = menu.dinner
                )
            }
        }
    }

    fun updateMenuFields(breakfast: String, lunch: String, dinner: String) {
        _uiState.value = _uiState.value.copy(
            breakfast = breakfast,
            lunch = lunch,
            dinner = dinner
        )
    }

    fun saveMenu(day: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            repository.updateMenu(
                day,
                MessDayMenu(state.breakfast, state.lunch, state.dinner)
            ).onSuccess { onSuccess() }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = err.localizedMessage ?: "Failed to save menu"
                    )
                }
        }
    }

    fun startObservingRebates(isAdmin: Boolean, userEmail: String) {
        rebatesJob?.cancel()
        rebatesJob = viewModelScope.launch {
            repository.observeRebates(isAdmin, userEmail).collect { result ->
                result.onSuccess { list ->
                    _uiState.value = _uiState.value.copy(rebateHistory = list, errorMessage = null)
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = err.localizedMessage ?: "Failed to load rebate history"
                    )
                }
            }
        }
    }

    fun stopObservingRebates() {
        rebatesJob?.cancel()
        rebatesJob = null
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun submitRebate(
        from: String,
        to: String,
        reason: String,
        userEmail: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = { msg -> _uiState.value = _uiState.value.copy(errorMessage = msg) }
    ) {
        viewModelScope.launch {
            repository.submitRebate(from, to, reason, userEmail)
                .onSuccess { onSuccess() }
                .onFailure { err -> onError(err.localizedMessage ?: "Failed to submit rebate") }
        }
    }

    fun updateRebateStatus(docId: String, status: String) {
        viewModelScope.launch {
            repository.updateRebateStatus(docId, status)
        }
    }

    fun cancelRebate(docId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.cancelRebate(docId)
                .onSuccess { onSuccess() }
                .onFailure { err -> onError(err.localizedMessage ?: "Failed to cancel rebate") }
        }
    }
}
