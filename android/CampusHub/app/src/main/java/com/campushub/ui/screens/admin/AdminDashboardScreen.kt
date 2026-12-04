package com.campushub.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.CampusHubTopBar
import com.campushub.ui.components.ErrorMessage
import com.campushub.ui.components.LoadingIndicator
import com.campushub.ui.navigation.Screen

@Composable
fun AdminDashboardScreen(
    navController: NavController,
    viewModel: AdminDashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = { CampusHubTopBar(title = "Admin Dashboard") }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.stats != null -> {
                val stats = state.stats!!
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text("University Statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AdminStatCard("Students", stats.totalStudents.toString(), Icons.Filled.Person, Modifier.weight(1f))
                            AdminStatCard("Instructors", stats.totalInstructors.toString(), Icons.Filled.School, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AdminStatCard("Courses", stats.totalCourses.toString(), Icons.Filled.MenuBook, Modifier.weight(1f))
                            AdminStatCard("Enrollments", stats.totalEnrollments.toString(), Icons.Filled.Assignment, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AdminStatCard("Announcements", stats.totalAnnouncements.toString(), Icons.Filled.Campaign, Modifier.weight(1f))
                            AdminStatCard("Upcoming Events", stats.upcomingEvents.toString(), Icons.Filled.Event, Modifier.weight(1f))
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Administration", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    item {
                        AdminActionCard("Manage Users", "Create, filter, and remove accounts", Icons.Filled.People) {
                            navController.navigate(Screen.AdminUsers.route)
                        }
                    }
                    item {
                        AdminActionCard("Manage Courses", "Add and configure university courses", Icons.Filled.MenuBook) {
                            navController.navigate(Screen.AdminCourses.route)
                        }
                    }
                    item {
                        AdminActionCard("Manage Enrollments", "Assign students to courses", Icons.Filled.AssignmentInd) {
                            navController.navigate(Screen.AdminEnrollments.route)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminActionCard(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}
