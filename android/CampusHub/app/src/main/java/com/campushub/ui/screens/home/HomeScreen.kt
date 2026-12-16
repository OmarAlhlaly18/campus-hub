package com.campushub.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.LoadingIndicator
import com.campushub.ui.components.SectionHeader
import com.campushub.ui.components.StatusBadge
import com.campushub.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Campus Hub", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Search.route) }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = { navController.navigate(Screen.Notifications.route) }) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationCount > 0) {
                                    Badge { Text("${state.unreadNotificationCount}") }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            LoadingIndicator(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Welcome Banner
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Welcome back, ${state.userName.ifBlank { "User" }}!",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(text = state.userRole.uppercase())
                            }
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }

                // Quick Actions based on role
                item {
                    SectionHeader(title = "Quick Actions")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (state.userRole) {
                            "instructor" -> {
                                QuickActionCard("My Courses", Icons.Filled.MenuBook, Modifier.weight(1f)) {
                                    navController.navigate(Screen.MyCourses.route)
                                }
                                QuickActionCard("Grade Entry", Icons.Filled.Grade, Modifier.weight(1f)) {
                                    navController.navigate(Screen.GradeEntry.route)
                                }
                                QuickActionCard("Announce", Icons.Filled.Campaign, Modifier.weight(1f)) {
                                    navController.navigate(Screen.CreateAnnouncement.route)
                                }
                            }
                            "admin" -> {
                                QuickActionCard("Users", Icons.Filled.People, Modifier.weight(1f)) {
                                    navController.navigate(Screen.AdminUsers.route)
                                }
                                QuickActionCard("Courses", Icons.Filled.MenuBook, Modifier.weight(1f)) {
                                    navController.navigate(Screen.AdminCourses.route)
                                }
                                QuickActionCard("Enrollments", Icons.Filled.AssignmentInd, Modifier.weight(1f)) {
                                    navController.navigate(Screen.AdminEnrollments.route)
                                }
                            }
                            else -> {
                                QuickActionCard("My Courses", Icons.Filled.MenuBook, Modifier.weight(1f)) {
                                    navController.navigate(Screen.MyCourses.route)
                                }
                                QuickActionCard("My Grades", Icons.Filled.Grade, Modifier.weight(1f)) {
                                    navController.navigate(Screen.Grades.route)
                                }
                                QuickActionCard("Timetable", Icons.Filled.Schedule, Modifier.weight(1f)) {
                                    navController.navigate(Screen.Timetable.route)
                                }
                            }
                        }
                    }
                }

                // Campus AI entry
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate(Screen.Chatbot.route) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Campus AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "اسأل عن جدولك ودرجاتك وامتحاناتك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Admin Stats Overview
                if (state.userRole == "admin" && state.adminStats != null) {
                    item {
                        val stats = state.adminStats!!
                        SectionHeader(
                            title = "System Overview",
                            actionText = "Dashboard",
                            onActionClick = { navController.navigate(Screen.AdminDashboard.route) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatMiniCard("Users", stats.totalUsers.toString(), Modifier.weight(1f))
                            StatMiniCard("Courses", stats.totalCourses.toString(), Modifier.weight(1f))
                            StatMiniCard("Enrollments", stats.totalEnrollments.toString(), Modifier.weight(1f))
                        }
                    }
                }

                // Upcoming Classes (Student / Instructor)
                if (state.userRole != "admin" && state.upcomingClasses.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Upcoming Classes",
                            actionText = "See All",
                            onActionClick = { navController.navigate(Screen.Timetable.route) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.upcomingClasses) { slot ->
                                ElevatedCard(
                                    modifier = Modifier
                                        .width(210.dp)
                                        .clickable { navController.navigate(Screen.Timetable.route) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        StatusBadge(text = slot.courseCode)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = slot.courseName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${slot.startTime} - ${slot.endTime}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Room: ${slot.room}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Latest Announcements
                item {
                    SectionHeader(
                        title = "Latest Announcements",
                        actionText = "See All",
                        onActionClick = { navController.navigate(Screen.Announcements.route) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.recentAnnouncements.isEmpty()) {
                        Text(
                            "No recent announcements",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.recentAnnouncements.forEach { item ->
                                ElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate(Screen.AnnouncementDetail.createRoute(item.id))
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (item.courseCode != null) {
                                                StatusBadge(text = item.courseCode)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.content,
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

                // Upcoming Events
                item {
                    SectionHeader(
                        title = "Upcoming Events",
                        actionText = "See All",
                        onActionClick = { navController.navigate(Screen.Events.route) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.upcomingEvents.isEmpty()) {
                        Text(
                            "No upcoming events",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.upcomingEvents.forEach { ev ->
                                ElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate(Screen.EventDetail.createRoute(ev.id))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Event,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${ev.eventDate} • ${ev.location}",
                                                style = MaterialTheme.typography.bodyMedium,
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
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
