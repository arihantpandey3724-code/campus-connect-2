package com.campusconnect.iiitg.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusconnect.iiitg.data.repository.DirectoryRepository
import com.campusconnect.iiitg.model.Contact
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DirectoryUiState(
    val contacts: List<Contact> = emptyList(),
    val isLoading: Boolean = true
)

class DirectoryViewModel(
    private val repository: DirectoryRepository = DirectoryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DirectoryUiState())
    val uiState: StateFlow<DirectoryUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun startObserving(collectionName: String) {
        observeJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true)
        observeJob = viewModelScope.launch {
            repository.observeContacts(collectionName).collect { result ->
                _uiState.value = DirectoryUiState(
                    contacts = result.getOrDefault(emptyList()),
                    isLoading = false
                )
            }
        }
    }

    fun stopObserving() {
        observeJob?.cancel()
        observeJob = null
    }

    fun addContact(collectionName: String, contact: Contact, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addContact(collectionName, contact).onSuccess { onSuccess() }
        }
    }

    fun deleteContact(collectionName: String, contactId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.deleteContact(collectionName, contactId).onSuccess { onSuccess() }
        }
    }
}
