package com.campushub.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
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
fun SearchScreen(
    navController: NavController,
    viewModel: SearchViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Search",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            SearchInputBar(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                placeholder = "Search courses or announcements..."
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All", "courses" to "Courses", "announcements" to "Announcements").forEach { (key, label) ->
                    FilterChip(
                        selected = state.filter == key,
                        onClick = { viewModel.onFilterChange(key) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            val showCourses = state.filter in listOf("all", "courses")
            val showAnnouncements = state.filter in listOf("all", "announcements")
            val emptyResults = (!showCourses || state.courses.isEmpty()) && (!showAnnouncements || state.announcements.isEmpty())

            if (state.isLoading) {
                LoadingIndicator()
            } else if (emptyResults) {
                EmptyState(
                    title = "No results found",
                    subtitle = "Try a different keyword or filter.",
                    icon = Icons.Filled.SearchOff
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showCourses && state.courses.isNotEmpty()) {
                        item {
                            Text("Courses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(state.courses) { course ->
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { navController.navigate(Screen.CourseDetail.createRoute(course.id)) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    StatusBadge(text = course.code)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(course.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Instructor: ${course.instructorName ?: "TBA"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (showAnnouncements && state.announcements.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(state.announcements) { ann ->
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { navController.navigate(Screen.AnnouncementDetail.createRoute(ann.id)) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        ann.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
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
