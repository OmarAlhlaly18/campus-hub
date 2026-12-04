package com.campushub.ui.screens.grades

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.*
import com.campushub.data.repository.CourseRepository
import com.campushub.data.repository.GradeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class GradesUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val grades: List<GradeDto> = emptyList(),
    val averagePercentage: Double = 0.0
)

class GradesViewModel : ViewModel() {
    private val repo = GradeRepository()

    private val _uiState = MutableStateFlow(GradesUiState())
    val uiState: StateFlow<GradesUiState> = _uiState.asStateFlow()

    init { loadGrades() }

    fun loadGrades() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getGrades().fold(
                onSuccess = { resp ->
                    val avg = if (resp.grades.isNotEmpty()) {
                        resp.grades.map { (it.grade / it.maxGrade) * 100.0 }.average()
                    } else 0.0
                    _uiState.update { it.copy(isLoading = false, grades = resp.grades, averagePercentage = avg) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load grades") }
                }
            )
        }
    }
}

data class GradeEntryUiState(
    val courses: List<CourseDto> = emptyList(),
    val enrollments: List<EnrollmentDto> = emptyList(),
    val selectedCourseId: Int? = null,
    val selectedStudentId: Int? = null,
    val assessmentName: String = "",
    val gradeText: String = "",
    val maxGradeText: String = "100",
    val semester: String = "Fall",
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

class GradeEntryViewModel : ViewModel() {
    private val courseRepo = CourseRepository()
    private val gradeRepo = GradeRepository()

    private val _uiState = MutableStateFlow(GradeEntryUiState())
    val uiState: StateFlow<GradeEntryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            courseRepo.getMyCourses().onSuccess { resp ->
                _uiState.update { it.copy(courses = resp.courses) }
            }
        }
    }

    fun selectCourse(courseId: Int) {
        _uiState.update { it.copy(selectedCourseId = courseId, selectedStudentId = null, enrollments = emptyList(), error = null) }
        viewModelScope.launch {
            courseRepo.getCourseEnrollments(courseId).onSuccess { resp ->
                _uiState.update { it.copy(enrollments = resp.enrollments) }
            }
        }
    }

    fun selectStudent(studentId: Int) = _uiState.update { it.copy(selectedStudentId = studentId, error = null) }
    fun onAssessmentChange(v: String) = _uiState.update { it.copy(assessmentName = v, error = null) }
    fun onGradeChange(v: String) = _uiState.update { it.copy(gradeText = v, error = null) }
    fun onMaxGradeChange(v: String) = _uiState.update { it.copy(maxGradeText = v, error = null) }
    fun clearSuccess() = _uiState.update { it.copy(successMessage = null) }

    fun submitGrade() {
        val s = _uiState.value
        val courseId = s.selectedCourseId
        val studentId = s.selectedStudentId
        val grade = s.gradeText.toDoubleOrNull()
        val maxGrade = s.maxGradeText.toDoubleOrNull()

        if (courseId == null || studentId == null) {
            _uiState.update { it.copy(error = "Please select a course and student") }
            return
        }
        if (s.assessmentName.isBlank()) {
            _uiState.update { it.copy(error = "Assessment name is required") }
            return
        }
        if (grade == null || maxGrade == null || maxGrade <= 0 || grade < 0 || grade > maxGrade) {
            _uiState.update { it.copy(error = "Grade must be between 0 and max grade") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            gradeRepo.createGrade(
                CreateGradeRequest(
                    studentId = studentId,
                    courseId = courseId,
                    assessmentName = s.assessmentName.trim(),
                    grade = grade,
                    maxGrade = maxGrade,
                    semester = s.semester
                )
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            assessmentName = "",
                            gradeText = "",
                            successMessage = "Grade saved successfully!"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to save grade") }
                }
            )
        }
    }
}
