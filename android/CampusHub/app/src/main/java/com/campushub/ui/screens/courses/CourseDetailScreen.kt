package com.campushub.ui.screens.courses

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*
import com.campushub.ui.navigation.Screen

@Composable
fun CourseDetailScreen(
    courseId: Int,
    navController: NavController,
    viewModel: CourseDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(courseId) {
        viewModel.load(courseId)
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = state.course?.code ?: "Course Details",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = { viewModel.load(courseId) }, modifier = Modifier.padding(padding))
            state.course != null -> {
                val course = state.course!!
                val tabs = buildList {
                    add("Materials")
                    add("Grades")
                    if (state.userRole in listOf("instructor", "admin")) add("Students")
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(text = course.code)
                            StatusBadge(text = "${course.semester} ${course.year}")
                            StatusBadge(text = "${course.creditHours} Credits")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(course.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Instructor: ${course.instructorName ?: "TBA"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!course.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(course.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { navController.navigate(Screen.CourseMaterials.createRoute(courseId)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Materials Manager")
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) }
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (tabs.getOrNull(selectedTab)) {
                            "Materials" -> {
                                if (state.materials.isEmpty()) {
                                    item { Text("No materials uploaded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    items(state.materials) { mat ->
                                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(mat.title, style = MaterialTheme.typography.titleMedium)
                                                    StatusBadge(text = mat.fileType.uppercase())
                                                }
                                                if (!mat.description.isNullOrBlank()) {
                                                    Text(mat.description, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "Grades" -> {
                                if (state.grades.isEmpty()) {
                                    item { Text("No grades recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    items(state.grades) { g ->
                                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(g.assessmentName, style = MaterialTheme.typography.titleMedium)
                                                    g.studentName?.let {
                                                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                                Text(
                                                    "${g.grade} / ${g.maxGrade}",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            "Students" -> {
                                if (state.enrollments.isEmpty()) {
                                    item { Text("No enrolled students.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    items(state.enrollments) { enr ->
                                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(modifier = Modifier.padding(14.dp)) {
                                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(enr.studentName ?: "Student", style = MaterialTheme.typography.titleMedium)
                                                    Text(enr.studentCode ?: enr.studentEmail ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
