package com.campushub.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val userName: String = "",
    val userRole: String = "student",
    val upcomingClasses: List<TimetableSlotDto> = emptyList(),
    val recentAnnouncements: List<AnnouncementDto> = emptyList(),
    val upcomingEvents: List<EventDto> = emptyList(),
    val myCourses: List<CourseDto> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val adminStats: AdminStatsDto? = null
)

class HomeViewModel : ViewModel() {
    private val authRepository = AuthRepository()
    private val announcementRepository = AnnouncementRepository()
    private val timetableRepository = TimetableRepository()
    private val courseRepository = CourseRepository()
    private val eventRepository = EventRepository()
    private val notificationRepository = NotificationRepository()
    private val adminRepository = AdminRepository()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val role = authRepository.getUserRole().firstOrNull() ?: "student"
            val name = authRepository.getUserName().firstOrNull() ?: "User"
            _uiState.update { it.copy(userName = name, userRole = role) }

            launch {
                announcementRepository.getAnnouncements().onSuccess { resp ->
                    _uiState.update { it.copy(recentAnnouncements = resp.announcements.take(3)) }
                }
            }
            launch {
                eventRepository.getEvents(upcoming = true).onSuccess { resp ->
                    _uiState.update { it.copy(upcomingEvents = resp.events.take(3)) }
                }
            }
            launch {
                notificationRepository.getNotifications(unreadOnly = true).onSuccess { resp ->
                    _uiState.update { it.copy(unreadNotificationCount = resp.unreadCount) }
                }
            }
            launch {
                courseRepository.getMyCourses().onSuccess { resp ->
                    _uiState.update { it.copy(myCourses = resp.courses) }
                }
            }
            if (role != "admin") {
                launch {
                    timetableRepository.fetchTimetable().onSuccess { res ->
                        _uiState.update { it.copy(upcomingClasses = res.slots.take(4)) }
                    }
                }
            } else {
                launch {
                    adminRepository.getStats().onSuccess { stats ->
                        _uiState.update { it.copy(adminStats = stats) }
                    }
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
