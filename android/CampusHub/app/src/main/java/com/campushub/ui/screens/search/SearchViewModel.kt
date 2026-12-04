package com.campushub.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.AnnouncementDto
import com.campushub.data.remote.dto.CourseDto
import com.campushub.data.repository.AnnouncementRepository
import com.campushub.data.repository.CourseRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val filter: String = "all",
    val isLoading: Boolean = false,
    val courses: List<CourseDto> = emptyList(),
    val announcements: List<AnnouncementDto> = emptyList(),
    val error: String? = null
)

class SearchViewModel : ViewModel() {
    private val courseRepo = CourseRepository()
    private val announcementRepo = AnnouncementRepository()

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        performSearch("")
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            performSearch(query)
        }
    }

    fun onFilterChange(filter: String) {
        _uiState.update { it.copy(filter = filter) }
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val q = query.takeIf { it.isNotBlank() }
            val coursesRes = courseRepo.getCourses(search = q)
            val annRes = announcementRepo.getAnnouncements(search = q)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    courses = coursesRes.getOrNull()?.courses ?: emptyList(),
                    announcements = annRes.getOrNull()?.announcements ?: emptyList()
                )
            }
        }
    }
}
