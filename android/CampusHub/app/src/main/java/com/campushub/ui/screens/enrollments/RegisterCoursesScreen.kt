package com.campushub.ui.screens.enrollments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.data.remote.dto.CourseDto
import com.campushub.data.remote.dto.SectionDto
import com.campushub.data.repository.EnrollmentRepository
import com.campushub.ui.components.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

data class RegisterCoursesUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null,
    val available: List<CourseDto> = emptyList(),
    val sections: List<SectionDto> = emptyList(),
    val usedHours: Int = 0,
    val maxHours: Int = 18,
    val registeringId: Int? = null
)

class RegisterCoursesViewModel : ViewModel() {
    private val repo = EnrollmentRepository()

    private val _uiState = MutableStateFlow(RegisterCoursesUiState())
    val uiState: StateFlow<RegisterCoursesUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getAvailableCourses().fold(
                onSuccess = { resp ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            available = resp.available,
                            sections = resp.sections,
                            usedHours = resp.usedHours,
                            maxHours = resp.maxHours
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load courses") }
                }
            )
        }
    }

    fun register(course: CourseDto, section: SectionDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(registeringId = course.id, error = null, message = null) }
            repo.enrollSelf(course.id, section.id).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            registeringId = null,
                            message = "Registered for " + course.code + " - section " + section.groupCode
                        )
                    }
                    load()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(registeringId = null, error = err.message ?: "Registration failed") }
                }
            )
        }
    }
}

@Composable
fun RegisterCoursesScreen(
    navController: NavController,
    viewModel: RegisterCoursesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var picking by remember { mutableStateOf<CourseDto?>(null) }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Register Courses",
                onBackClick = { navController.popBackStack() }
            )
        }) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(
                state.error!!,
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Credit Hours", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = state.usedHours.toString() + " / " + state.maxHours,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (state.message != null) {
                        item {
                            Text(
                                text = state.message!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (state.available.isEmpty()) {
                        item {
                            EmptyState(
                                title = "Nothing left to register",
                                subtitle = "You are registered for every course on offer.",
                                icon = Icons.Filled.School
                            )
                        }
                    } else {
                        items(state.available) { course ->
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = course.code + " - " + course.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (course.instructorName != null) {
                                        Text(
                                            text = "Doctor: " + course.instructorName,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Text(
                                        text = course.creditHours.toString() + " credit hours",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { picking = course },
                                        enabled = state.registeringId == null &&state.usedHours + course.creditHours <= state.maxHours
                                    ) {
                                        Text("Choose Section")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val course = picking
    if (course != null) {
        val courseSections = state.sections.filter { it.courseId == course.id }
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(course.code + " sections") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (course.instructorName != null) {
                        Text(
                            text = "Doctor: " + course.instructorName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (courseSections.isEmpty()) {
                        Text("No sections published for this course yet.")
                    } else {
                        courseSections.forEach { section ->
                            val full = section.seatsTaken >= section.seatsTotal
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !full) {
                                        viewModel.register(course, section)
                                        picking = null
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = section.groupCode + "  -  " + section.seatsTaken + "/" + section.seatsTotal + " students",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = DAY_NAMES.getOrElse(section.dayOfWeek) { "?" } + "  " +
                                                section.startTime + " - " + section.endTime,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Room: " + (section.room ?: "-"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "TA: " + (section.instructorName ?: "-"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (full) {
                                        Text(
                                            text = "Full",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { picking = null }) { Text("Close") }
            }
        )
    }
}