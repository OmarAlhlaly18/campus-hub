package com.campushub.ui.screens.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.AuthRepository
import com.campushub.data.repository.CourseRepository
import com.campushub.data.repository.GradeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CoursesUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val courses: List<CourseDto> = emptyList(),
    val searchQuery: String = "",
    val userRole: String = "student"
)

class CoursesViewModel : ViewModel() {
    private val repo = CourseRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(CoursesUiState())
    val uiState: StateFlow<CoursesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            _uiState.update { it.copy(userRole = role) }
            loadCourses()
        }
    }

    fun onSearchChange(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun loadCourses() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getMyCourses().fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, courses = resp.courses) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load courses") } }
            )
        }
    }
}

data class CourseDetailUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val course: CourseDto? = null,
    val materials: List<MaterialDto> = emptyList(),
    val enrollments: List<EnrollmentDto> = emptyList(),
    val grades: List<GradeDto> = emptyList(),
    val userRole: String = "student"
)

class CourseDetailViewModel : ViewModel() {
    private val repo = CourseRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(CourseDetailUiState())
    val uiState: StateFlow<CourseDetailUiState> = _uiState.asStateFlow()

    fun load(courseId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            _uiState.update { it.copy(userRole = role) }

            repo.getCourse(courseId).fold(
                onSuccess = { course ->
                    _uiState.update { it.copy(isLoading = false, course = course) }
                    launch {
                        repo.getCourseMaterials(courseId).onSuccess { r ->
                            _uiState.update { it.copy(materials = r.materials) }
                        }
                    }
                    launch {
                        repo.getCourseGrades(courseId).onSuccess { r ->
                            _uiState.update { it.copy(grades = r.grades) }
                        }
                    }
                    if (role in listOf("instructor", "admin")) {
                        launch {
                            repo.getCourseEnrollments(courseId).onSuccess { r ->
                                _uiState.update { it.copy(enrollments = r.enrollments) }
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load course") }
                }
            )
        }
    }

    fun updateGrade(gradeId: Int, courseId: Int, assessmentName: String, grade: Double, maxGrade: Double) {
        viewModelScope.launch {
            GradeRepository().updateGradeFields(
                gradeId,
                UpdateGradeRequest(assessmentName, grade, maxGrade)
            ).onSuccess { load(courseId) }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }

    fun deleteGrade(gradeId: Int, courseId: Int) {
        viewModelScope.launch {
            GradeRepository().deleteGrade(gradeId)
                .onSuccess { load(courseId) }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }
}
