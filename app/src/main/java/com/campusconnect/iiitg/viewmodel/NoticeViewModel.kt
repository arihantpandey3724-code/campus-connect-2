package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.NoticeRepository
import com.campusconnect.iiitg.model.Notice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NoticeUiState(
    val notices: List<Notice> = emptyList(),
    val isLoading: Boolean = true
)

class NoticeViewModel(
    private val repository: NoticeRepository = NoticeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoticeUiState())
    val uiState: StateFlow<NoticeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeNotices().collect { result ->
                _uiState.value = NoticeUiState(
                    notices = result.getOrDefault(emptyList()),
                    isLoading = false
                )
            }
        }
    }

    fun addNotice(title: String, content: String) {
        viewModelScope.launch {
            repository.addNotice(title, content)
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            repository.deleteNotice(noticeId)
        }
    }
}
