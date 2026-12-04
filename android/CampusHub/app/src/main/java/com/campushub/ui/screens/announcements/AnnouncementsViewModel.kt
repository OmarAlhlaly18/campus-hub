package com.campushub.ui.screens.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.AnnouncementRepository
import com.campushub.data.repository.AuthRepository
import com.campushub.data.repository.CourseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AnnouncementsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val announcements: List<AnnouncementDto> = emptyList(),
    val courses: List<CourseDto> = emptyList(),
    val selectedCourseId: Int? = null,
    val searchQuery: String = "",
    val userRole: String = "student"
)

class AnnouncementsViewModel : ViewModel() {
    private val repo = AnnouncementRepository()
    private val courseRepo = CourseRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(AnnouncementsUiState())
    val uiState: StateFlow<AnnouncementsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            _uiState.update { it.copy(userRole = role) }
            courseRepo.getMyCourses().onSuccess { resp ->
                _uiState.update { it.copy(courses = resp.courses) }
            }
            loadAnnouncements()
        }
    }

    fun onSearchChange(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
        loadAnnouncements()
    }

    fun onCourseFilter(courseId: Int?) {
        _uiState.update { it.copy(selectedCourseId = courseId) }
        loadAnnouncements()
    }

    fun loadAnnouncements() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val s = _uiState.value
            repo.getAnnouncements(courseId = s.selectedCourseId, search = s.searchQuery).fold(
                onSuccess = { resp ->
                    _uiState.update { it.copy(isLoading = false, announcements = resp.announcements) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load announcements") }
                }
            )
        }
    }
}

data class AnnouncementDetailUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val announcement: AnnouncementDto? = null,
    val canDelete: Boolean = false,
    val isDeleted: Boolean = false
)

class AnnouncementDetailViewModel : ViewModel() {
    private val repo = AnnouncementRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(AnnouncementDetailUiState())
    val uiState: StateFlow<AnnouncementDetailUiState> = _uiState.asStateFlow()

    fun load(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            repo.getAnnouncement(id).fold(
                onSuccess = { ann ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            announcement = ann,
                            canDelete = role == "admin" || role == "instructor"
                        )
                    }
                    repo.markAsRead(id)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load announcement") }
                }
            )
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            repo.deleteAnnouncement(id).onSuccess {
                _uiState.update { it.copy(isDeleted = true) }
            }.onFailure { err ->
                _uiState.update { it.copy(error = err.message ?: "Failed to delete") }
            }
        }
    }
}

data class CreateAnnouncementUiState(
    val title: String = "",
    val content: String = "",
    val priority: String = "normal",
    val selectedCourseId: Int? = null,
    val courses: List<CourseDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCreated: Boolean = false
)

class CreateAnnouncementViewModel : ViewModel() {
    private val repo = AnnouncementRepository()
    private val courseRepo = CourseRepository()

    private val _uiState = MutableStateFlow(CreateAnnouncementUiState())
    val uiState: StateFlow<CreateAnnouncementUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            courseRepo.getMyCourses().onSuccess { resp ->
                _uiState.update { it.copy(courses = resp.courses) }
            }
        }
    }

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v, error = null) }
    fun onContentChange(v: String) = _uiState.update { it.copy(content = v, error = null) }
    fun onPriorityChange(v: String) = _uiState.update { it.copy(priority = v) }
    fun onCourseChange(id: Int?) = _uiState.update { it.copy(selectedCourseId = id) }

    fun submit() {
        val s = _uiState.value
        if (s.title.isBlank() || s.content.isBlank()) {
            _uiState.update { it.copy(error = "Title and content are required") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.createAnnouncement(
                CreateAnnouncementRequest(
                    title = s.title.trim(),
                    content = s.content.trim(),
                    courseId = s.selectedCourseId,
                    priority = s.priority
                )
            ).fold(
                onSuccess = { _uiState.update { it.copy(isLoading = false, isCreated = true) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to publish") } }
            )
        }
    }
}
