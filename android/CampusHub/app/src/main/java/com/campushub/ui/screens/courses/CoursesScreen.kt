package com.campushub.ui.screens.courses

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*
import com.campushub.ui.navigation.Screen

@Composable
fun CoursesScreen(
    navController: NavController,
    viewModel: CoursesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val filteredCourses = remember(state.courses, state.searchQuery) {
        if (state.searchQuery.isBlank()) state.courses
        else state.courses.filter {
            it.name.contains(state.searchQuery, ignoreCase = true) ||
                it.code.contains(state.searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = if (state.userRole == "instructor") "Assigned Courses" else "My Courses"
            )
        },
        floatingActionButton = {
            if (state.userRole == "student") {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Screen.RegisterCourses.route) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Register Courses") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            SearchInputBar(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchChange,
                placeholder = "Search courses by name or code..."
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> LoadingIndicator()
                state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::loadCourses)
                filteredCourses.isEmpty() -> EmptyState(
                    title = "No courses found",
                    subtitle = "You don't have any courses matching your search.",
                    icon = Icons.Filled.MenuBook
                )
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredCourses) { course ->
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        navController.navigate(Screen.CourseDetail.createRoute(course.id))
                                    }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatusBadge(text = course.code)
                                        Text(
                                            text = "${course.creditHours} Credits",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = course.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Instructor: ${course.instructorName ?: "TBA"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!course.description.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = course.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
