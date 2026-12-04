package com.campushub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.campushub.ui.navigation.BottomNavBar
import com.campushub.ui.navigation.NavGraph
import com.campushub.ui.navigation.Screen
import com.campushub.ui.theme.CampusHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusHubTheme {
                val navController = rememberNavController()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route
                val userRole by CampusHubApp.instance.preferencesManager.userRole
                    .collectAsState(initial = "student")

                val showBottomBar = currentRoute in listOf(
                    Screen.Home.route,
                    Screen.MyCourses.route,
                    Screen.Timetable.route,
                    Screen.Events.route,
                    Screen.Profile.route,
                    Screen.AdminDashboard.route
                )

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            BottomNavBar(
                                navController = navController,
                                currentRoute = currentRoute,
                                userRole = userRole
                            )
                        }
                    }
                ) { padding ->
                    NavGraph(
                        navController = navController,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }
}
