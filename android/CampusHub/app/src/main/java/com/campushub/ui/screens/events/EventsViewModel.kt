package com.campushub.ui.screens.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.AuthRepository
import com.campushub.data.repository.EventRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class EventsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val events: List<EventDto> = emptyList(),
    val filter: String = "upcoming",
    val userRole: String = "student"
)

class EventsViewModel : ViewModel() {
    private val repo = EventRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            _uiState.update { it.copy(userRole = role) }
            loadEvents()
        }
    }

    fun onFilterChange(filter: String) {
        _uiState.update { it.copy(filter = filter) }
        loadEvents()
    }

    fun loadEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val upcomingParam = when (_uiState.value.filter) {
                "upcoming" -> true
                "past" -> false
                else -> null
            }
            repo.getEvents(upcoming = upcomingParam).fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, events = resp.events) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load events") } }
            )
        }
    }
}

data class EventDetailUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val event: EventDto? = null,
    val isUpdatingRsvp: Boolean = false
)

class EventDetailViewModel : ViewModel() {
    private val repo = EventRepository()

    private val _uiState = MutableStateFlow(EventDetailUiState())
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    fun load(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getEvent(id).fold(
                onSuccess = { ev -> _uiState.update { it.copy(isLoading = false, event = ev) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load event") } }
            )
        }
    }

    fun rsvp(id: Int, status: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingRsvp = true) }
            repo.rsvpEvent(id, status).onSuccess { rsvp ->
                _uiState.update { state ->
                    state.copy(
                        isUpdatingRsvp = false,
                        event = state.event?.copy(
                            userRsvpStatus = rsvp.status,
                            goingCount = rsvp.goingCount
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isUpdatingRsvp = false, error = err.message) }
            }
        }
    }
}

data class CreateEventUiState(
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val eventDate: String = "2026-12-10",
    val startTime: String = "10:00",
    val endTime: String = "12:00",
    val category: String = "academic",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCreated: Boolean = false
)

class CreateEventViewModel : ViewModel() {
    private val repo = EventRepository()

    private val _uiState = MutableStateFlow(CreateEventUiState())
    val uiState: StateFlow<CreateEventUiState> = _uiState.asStateFlow()

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v, error = null) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onLocationChange(v: String) = _uiState.update { it.copy(location = v, error = null) }
    fun onDateChange(v: String) = _uiState.update { it.copy(eventDate = v, error = null) }
    fun onStartTimeChange(v: String) = _uiState.update { it.copy(startTime = v) }
    fun onEndTimeChange(v: String) = _uiState.update { it.copy(endTime = v) }
    fun onCategoryChange(v: String) = _uiState.update { it.copy(category = v) }

    fun submit() {
        val s = _uiState.value
        if (s.title.isBlank() || s.location.isBlank() || s.eventDate.isBlank()) {
            _uiState.update { it.copy(error = "Title, location, and date are required") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.createEvent(
                CreateEventRequest(
                    title = s.title.trim(),
                    description = s.description.takeIf { it.isNotBlank() },
                    location = s.location.trim(),
                    eventDate = s.eventDate.trim(),
                    startTime = s.startTime.trim(),
                    endTime = s.endTime.trim(),
                    category = s.category
                )
            ).fold(
                onSuccess = { _uiState.update { it.copy(isLoading = false, isCreated = true) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to create event") } }
            )
        }
    }
}
