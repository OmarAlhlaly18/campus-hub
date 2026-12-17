package com.campushub.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.AdminRepository
import com.campushub.data.repository.EnrollmentRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val stats: AdminStatsDto? = null
)

class AdminDashboardViewModel : ViewModel() {
    private val repo = AdminRepository()
    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getStats().fold(
                onSuccess = { stats -> _uiState.update { it.copy(isLoading = false, stats = stats) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load stats") } }
            )
        }
    }
}

data class AdminUsersUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val users: List<UserDto> = emptyList(),
    val roleFilter: String? = null,
    val searchQuery: String = "",
    val faculties: List<FacultyDto> = emptyList()
)

class AdminUsersViewModel : ViewModel() {
    private val repo = AdminRepository()
    private val _uiState = MutableStateFlow(AdminUsersUiState())
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    init { load() }

    fun onRoleFilter(role: String?) {
        _uiState.update { it.copy(roleFilter = role) }
        load()
    }

    fun onSearchChange(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
        load()
    }

    init { loadFaculties() }

    fun loadFaculties() {
        viewModelScope.launch {
            repo.getFaculties().onSuccess { resp ->
                _uiState.update { it.copy(faculties = resp.faculties) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val s = _uiState.value
            repo.getUsers(role = s.roleFilter, search = s.searchQuery).fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, users = resp.users) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load users") } }
            )
        }
    }

    fun createUser(
        fullName: String,
        email: String,
        password: String,
        role: String,
        studentId: String?,
        facultyId: Int? = null,
        departmentId: Int? = null
    ) {
        viewModelScope.launch {
            repo.createUser(
                CreateUserRequest(
                    fullName = fullName,
                    email = email,
                    password = password,
                    role = role,
                    studentId = studentId?.takeIf { it.isNotBlank() },
                    facultyId = facultyId,
                    departmentId = departmentId
                )
            )
                .onSuccess { load() }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }

    fun updateUserFaculty(id: Int, facultyId: Int?, departmentId: Int?) {
        viewModelScope.launch {
            repo.updateUser(id, UpdateUserRequest(facultyId = facultyId, departmentId = departmentId))
                .onSuccess { load() }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }

    fun deleteUser(id: Int) {
        viewModelScope.launch {
            repo.deleteUser(id).onSuccess { load() }
        }
    }
}

data class AdminCoursesUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val courses: List<CourseDto> = emptyList(),
    val instructors: List<UserDto> = emptyList(),
    val searchQuery: String = ""
)

class AdminCoursesViewModel : ViewModel() {
    private val repo = AdminRepository()
    private val _uiState = MutableStateFlow(AdminCoursesUiState())
    val uiState: StateFlow<AdminCoursesUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            repo.getUsers(role = "instructor").onSuccess { resp ->
                _uiState.update { it.copy(instructors = resp.users) }
            }
        }
    }

    fun onSearchChange(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getCourses(_uiState.value.searchQuery).fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, courses = resp.courses) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load courses") } }
            )
        }
    }

    fun createCourse(code: String, name: String, description: String, creditHours: Int, instructorId: Int) {
        viewModelScope.launch {
            repo.createCourse(
                CreateCourseRequest(
                    code = code,
                    name = name,
                    description = description.takeIf { it.isNotBlank() },
                    creditHours = creditHours,
                    instructorId = instructorId
                )
            ).onSuccess { load() }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }

    fun deleteCourse(id: Int) {
        viewModelScope.launch {
            repo.deleteCourse(id).onSuccess { load() }
        }
    }
}

data class AdminEnrollmentsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val enrollments: List<EnrollmentDto> = emptyList(),
    val students: List<UserDto> = emptyList(),
    val courses: List<CourseDto> = emptyList()
)

class AdminEnrollmentsViewModel : ViewModel() {
    private val enrollRepo = EnrollmentRepository()
    private val adminRepo = AdminRepository()
    private val _uiState = MutableStateFlow(AdminEnrollmentsUiState())
    val uiState: StateFlow<AdminEnrollmentsUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            adminRepo.getUsers(role = "student").onSuccess { r -> _uiState.update { it.copy(students = r.users) } }
            adminRepo.getCourses().onSuccess { r -> _uiState.update { it.copy(courses = r.courses) } }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            enrollRepo.getEnrollments().fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, enrollments = resp.enrollments) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load enrollments") } }
            )
        }
    }

    fun createEnrollment(studentId: Int, courseId: Int) {
        viewModelScope.launch {
            enrollRepo.createEnrollment(studentId, courseId)
                .onSuccess { load() }
                .onFailure { err -> _uiState.update { it.copy(error = err.message) } }
        }
    }

    fun deleteEnrollment(id: Int) {
        viewModelScope.launch {
            enrollRepo.deleteEnrollment(id).onSuccess { load() }
        }
    }
}
