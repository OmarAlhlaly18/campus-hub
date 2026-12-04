package com.campushub.ui.screens.announcements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*
import com.campushub.ui.navigation.Screen
import com.campushub.ui.theme.*

@Composable
fun AnnouncementsScreen(
    navController: NavController,
    viewModel: AnnouncementsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Announcements",
                onBackClick = { navController.popBackStack() }
            )
        },
        floatingActionButton = {
            if (state.userRole in listOf("instructor", "admin")) {
                FloatingActionButton(onClick = { navController.navigate(Screen.CreateAnnouncement.route) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Announcement")
                }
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
                placeholder = "Search announcements..."
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedCourseId == null,
                        onClick = { viewModel.onCourseFilter(null) },
                        label = { Text("All") }
                    )
                }
                items(state.courses) { course ->
                    FilterChip(
                        selected = state.selectedCourseId == course.id,
                        onClick = { viewModel.onCourseFilter(course.id) },
                        label = { Text(course.code) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> LoadingIndicator()
                state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::loadAnnouncements)
                state.announcements.isEmpty() -> EmptyState(
                    title = "No announcements",
                    subtitle = "Check back later for university updates.",
                    icon = Icons.Filled.Campaign
                )
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.announcements) { ann ->
                            val priorityColor = when (ann.priority) {
                                "urgent" -> ErrorRed
                                "high" -> Warning
                                else -> MaterialTheme.colorScheme.primary
                            }
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        navController.navigate(Screen.AnnouncementDetail.createRoute(ann.id))
                                    }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ann.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusBadge(
                                            text = ann.priority.uppercase(),
                                            containerColor = priorityColor.copy(alpha = 0.15f),
                                            contentColor = priorityColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = ann.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "By ${ann.authorName ?: "Staff"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = ann.courseCode ?: ann.facultyName ?: "General",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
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
