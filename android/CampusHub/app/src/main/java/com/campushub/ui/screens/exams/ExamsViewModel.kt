package com.campushub.ui.screens.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.ExamDto
import com.campushub.data.repository.ExamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExamsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val exams: List<ExamDto> = emptyList()
)

class ExamsViewModel : ViewModel() {
    private val repo = ExamRepository()

    private val _uiState = MutableStateFlow(ExamsUiState())
    val uiState: StateFlow<ExamsUiState> = _uiState.asStateFlow()

    init { loadExams() }

    fun loadExams() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getExams().fold(
                onSuccess = { resp ->
                    _uiState.update { it.copy(isLoading = false, exams = resp.exams) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load exams") }
                }
            )
        }
    }
}