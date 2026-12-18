package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.CalendarRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarUiState(
    val globalEvents: List<Map<String, Any>> = emptyList(),
    val personalEvents: List<Map<String, Any>> = emptyList()
)

class CalendarViewModel(
    private val repository: CalendarRepository = CalendarRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var globalJob: Job? = null
    private var personalJob: Job? = null

    fun startObserving(userEmail: String) {
        globalJob?.cancel()
        personalJob?.cancel()
        globalJob = viewModelScope.launch {
            repository.observeGlobalEvents().collect { events ->
                _uiState.value = _uiState.value.copy(globalEvents = events)
            }
        }
        personalJob = viewModelScope.launch {
            repository.observePersonalEvents(userEmail).collect { events ->
                _uiState.value = _uiState.value.copy(personalEvents = events)
            }
        }
    }

    fun stopObserving() {
        globalJob?.cancel()
        personalJob?.cancel()
        globalJob = null
        personalJob = null
    }

    fun addEvent(isGlobalHoliday: Boolean, title: String, date: String, userEmail: String) {
        viewModelScope.launch {
            repository.addEvent(isGlobalHoliday, title, date, userEmail)
        }
    }

    fun deleteEvent(collection: String, docId: String) {
        viewModelScope.launch {
            repository.deleteEvent(collection, docId)
        }
    }
}
