package com.campushub.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminEnrollmentsScreen(
    navController: NavController,
    viewModel: AdminEnrollmentsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Manage Enrollments",
                onBackClick = { navController.popBackStack() }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Enroll Student")
            }
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.enrollments.isEmpty() -> EmptyState("No enrollments", "Enroll students in courses.", Icons.Filled.AssignmentInd, Modifier.padding(padding))
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.enrollments) { enr ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(enr.studentName ?: "Student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${enr.courseCode ?: ""} - ${enr.courseName ?: ""}", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusBadge(text = enr.status.uppercase())
                                }
                                IconButton(onClick = { viewModel.deleteEnrollment(enr.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var selectedStudentId by remember { mutableStateOf(state.students.firstOrNull()?.id ?: 0) }
        var selectedCourseId by remember { mutableStateOf(state.courses.firstOrNull()?.id ?: 0) }
        var studentExp by remember { mutableStateOf(false) }
        var courseExp by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Enroll Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(expanded = studentExp, onExpandedChange = { studentExp = !studentExp }) {
                        val sName = state.students.find { it.id == selectedStudentId }?.fullName ?: "Select Student"
                        OutlinedTextField(
                            value = sName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentExp) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = studentExp, onDismissRequest = { studentExp = false }) {
                            state.students.forEach { st ->
                                DropdownMenuItem(text = { Text(st.fullName) }, onClick = { selectedStudentId = st.id; studentExp = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = courseExp, onExpandedChange = { courseExp = !courseExp }) {
                        val cName = state.courses.find { it.id == selectedCourseId }?.let { "${it.code} - ${it.name}" } ?: "Select Course"
                        OutlinedTextField(
                            value = cName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Course") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExp) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = courseExp, onDismissRequest = { courseExp = false }) {
                            state.courses.forEach { c ->
                                DropdownMenuItem(text = { Text("${c.code} - ${c.name}") }, onClick = { selectedCourseId = c.id; courseExp = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedStudentId > 0 && selectedCourseId > 0) {
                            viewModel.createEnrollment(selectedStudentId, selectedCourseId)
                            showAddDialog = false
                        }
                    }
                ) { Text("Enroll") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
