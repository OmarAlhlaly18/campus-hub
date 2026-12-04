package com.campushub.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController

private data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun BottomNavBar(
    navController: NavController,
    currentRoute: String?,
    userRole: String
) {
    val items = buildList {
        add(BottomNavItem("Home", Icons.Filled.Home, Screen.Home.route))
        add(BottomNavItem("Courses", Icons.Filled.MenuBook, Screen.MyCourses.route))
        if (userRole == "admin") {
            add(BottomNavItem("Admin", Icons.Filled.AdminPanelSettings, Screen.AdminDashboard.route))
        } else {
            add(BottomNavItem("Timetable", Icons.Filled.Schedule, Screen.Timetable.route))
        }
        add(BottomNavItem("Events", Icons.Filled.Event, Screen.Events.route))
        add(BottomNavItem("Profile", Icons.Filled.Person, Screen.Profile.route))
    }

    NavigationBar {
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(item.route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) }
            )
        }
    }
}
