package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.AcademicsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AcademicsUiState(
    val courses: List<Map<String, Any>> = emptyList(),
    val attendance: Map<String, Map<String, Any>> = emptyMap(),
    val isLoadingCourses: Boolean = true,
    val isLoadingAttendance: Boolean = true,
    val aiResponse: String = "",
    val isGeneratingPlan: Boolean = false
)

class AcademicsViewModel(
    private val repository: AcademicsRepository = AcademicsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademicsUiState())
    val uiState: StateFlow<AcademicsUiState> = _uiState.asStateFlow()

    private var coursesJob: Job? = null
    private var attendanceJob: Job? = null

    fun startObservingCourses(userEmail: String) {
        coursesJob?.cancel()
        coursesJob = viewModelScope.launch {
            repository.observeCourses(userEmail).collect { result ->
                _uiState.value = _uiState.value.copy(
                    courses = result.getOrDefault(_uiState.value.courses),
                    isLoadingCourses = false
                )
            }
        }
    }

    fun stopObservingCourses() {
        coursesJob?.cancel()
        coursesJob = null
    }

    fun startObservingAttendance(userEmail: String) {
        attendanceJob?.cancel()
        attendanceJob = viewModelScope.launch {
            repository.observeAttendance(userEmail).collect { result ->
                _uiState.value = _uiState.value.copy(
                    attendance = result.getOrDefault(_uiState.value.attendance),
                    isLoadingAttendance = false
                )
            }
        }
    }

    fun stopObservingAttendance() {
        attendanceJob?.cancel()
        attendanceJob = null
    }

    fun generateStudyPlan(topicsOrExam: String) {
        if (topicsOrExam.isBlank()) return
        _uiState.value = _uiState.value.copy(isGeneratingPlan = true)
        viewModelScope.launch {
            val responseText = repository.generateStudyPlan(topicsOrExam)
                .getOrElse { err -> "Error: ${err.localizedMessage}" }
            _uiState.value = _uiState.value.copy(
                aiResponse = responseText,
                isGeneratingPlan = false
            )
        }
    }

    fun addCourse(
        courseCode: String,
        courseName: String,
        userEmail: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.addCourse(courseCode, courseName, userEmail)
                .onSuccess { onSuccess() }
                .onFailure { err -> onError(err.localizedMessage ?: "Failed to save course") }
        }
    }

    fun deleteCourse(docId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCourse(docId).onSuccess { onSuccess() }
        }
    }

    fun updateAttendance(
        userEmail: String,
        courseId: String,
        docId: String?,
        attended: Int,
        total: Int
    ) {
        viewModelScope.launch {
            repository.updateAttendance(userEmail, courseId, docId, attended, total)
        }
    }
}
