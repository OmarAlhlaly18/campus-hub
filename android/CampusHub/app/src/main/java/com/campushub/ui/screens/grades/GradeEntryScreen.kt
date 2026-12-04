package com.campushub.ui.screens.grades

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.CampusHubButton
import com.campushub.ui.components.CampusHubTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeEntryScreen(
    navController: NavController,
    viewModel: GradeEntryViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var courseExpanded by remember { mutableStateOf(false) }
    var studentExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Enter Student Grades",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = courseExpanded,
                onExpandedChange = { courseExpanded = !courseExpanded }
            ) {
                val selectedCourse = state.courses.find { it.id == state.selectedCourseId }
                OutlinedTextField(
                    value = selectedCourse?.let { "${it.code} - ${it.name}" } ?: "Select Course",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Course") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = courseExpanded, onDismissRequest = { courseExpanded = false }) {
                    state.courses.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.code} - ${c.name}") },
                            onClick = { viewModel.selectCourse(c.id); courseExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = studentExpanded,
                onExpandedChange = { studentExpanded = !studentExpanded }
            ) {
                val selectedStudent = state.enrollments.find { it.studentId == state.selectedStudentId }
                OutlinedTextField(
                    value = selectedStudent?.studentName ?: "Select Enrolled Student",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Student") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = studentExpanded, onDismissRequest = { studentExpanded = false }) {
                    state.enrollments.forEach { enr ->
                        DropdownMenuItem(
                            text = { Text("${enr.studentName ?: "Student"} (${enr.studentCode ?: ""})") },
                            onClick = { viewModel.selectStudent(enr.studentId); studentExpanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.assessmentName,
                onValueChange = viewModel::onAssessmentChange,
                label = { Text("Assessment Name (e.g. Midterm Exam)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.gradeText,
                    onValueChange = viewModel::onGradeChange,
                    label = { Text("Grade") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.maxGradeText,
                    onValueChange = viewModel::onMaxGradeChange,
                    label = { Text("Max Grade") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
            }
            if (state.successMessage != null) {
                Text(state.successMessage!!, color = MaterialTheme.colorScheme.primary)
            }

            CampusHubButton(
                text = "Save Grade",
                onClick = viewModel::submitGrade,
                isLoading = state.isLoading
            )
        }
    }
}
