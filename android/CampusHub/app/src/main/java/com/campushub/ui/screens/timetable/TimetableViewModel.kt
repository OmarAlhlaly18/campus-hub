package com.campushub.ui.screens.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.TimetableSlotDto
import com.campushub.data.repository.TimetableRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
data class TimetableUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val slots: List<TimetableSlotDto> = emptyList(),
    val selectedDay: Int = LocalDate.now().dayOfWeek.value % 7, // 0 = Sunday ... 6 = Saturday, opens on today
    val weekOffset: Int = 0,
    val isOffline: Boolean = false
)

class TimetableViewModel : ViewModel() {
    private val repo = TimetableRepository()

    private val _uiState = MutableStateFlow(TimetableUiState())
    val uiState: StateFlow<TimetableUiState> = _uiState.asStateFlow()

    init {
        loadTimetable()
    }

    fun selectDay(day: Int) {
        _uiState.update { it.copy(selectedDay = day) }
    }

    fun changeWeek(delta: Int) {
        _uiState.update { it.copy(weekOffset = it.weekOffset + delta) }
    }

    fun loadTimetable() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.fetchTimetable().fold(
                onSuccess = { res ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            slots = res.slots,
                            isOffline = res.isFromCache
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Unable to load timetable"
                        )
                    }
                }
            )
        }
    }
}
