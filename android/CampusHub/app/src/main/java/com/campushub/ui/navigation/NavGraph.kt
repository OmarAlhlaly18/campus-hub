package com.campushub.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campushub.ui.screens.enrollments.RegisterCoursesScreen
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.campushub.ui.screens.admin.*
import com.campushub.ui.screens.announcements.*
import com.campushub.ui.screens.exams.ExamsScreen
import com.campushub.ui.screens.auth.*
import com.campushub.ui.screens.chatbot.ChatbotScreen
import com.campushub.ui.screens.courses.*
import com.campushub.ui.screens.events.*
import com.campushub.ui.screens.grades.*
import com.campushub.ui.screens.home.HomeScreen
import com.campushub.ui.screens.materials.MaterialsScreen
import com.campushub.ui.screens.notifications.NotificationsScreen
import com.campushub.ui.screens.profile.*
import com.campushub.ui.screens.search.SearchScreen
import com.campushub.ui.screens.timetable.TimetableScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) { SplashScreen(navController) }
        composable(Screen.Login.route) { LoginScreen(navController) }
        composable(Screen.Register.route) { RegisterScreen(navController) }

        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.Search.route) { SearchScreen(navController) }
        composable(Screen.Notifications.route) { NotificationsScreen(navController) }

        composable(Screen.Announcements.route) { AnnouncementsScreen(navController) }
        composable(
            route = Screen.AnnouncementDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            AnnouncementDetailScreen(announcementId = id, navController = navController)
        }
        composable(Screen.CreateAnnouncement.route) { CreateAnnouncementScreen(navController) }

        composable(Screen.Timetable.route) { TimetableScreen() }

        composable(Screen.MyCourses.route) { CoursesScreen(navController) }
        composable(
            route = Screen.CourseDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            CourseDetailScreen(courseId = id, navController = navController)
        }
        composable(
            route = Screen.CourseMaterials.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            MaterialsScreen(courseId = id, navController = navController)
        }

        composable(Screen.Grades.route) { GradesScreen(navController) }
        composable(Screen.GradeEntry.route) { GradeEntryScreen(navController) }
        composable(Screen.Exams.route) { ExamsScreen(navController) }
        composable(Screen.RegisterCourses.route) { RegisterCoursesScreen(navController) }
        composable(Screen.Chatbot.route) { ChatbotScreen(navController) }

        composable(Screen.Events.route) { EventsScreen(navController) }
        composable(
            route = Screen.EventDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            EventDetailScreen(eventId = id, navController = navController)
        }
        composable(Screen.CreateEvent.route) { CreateEventScreen(navController) }

        composable(Screen.Profile.route) { ProfileScreen(navController) }
        composable(Screen.EditProfile.route) { EditProfileScreen(navController) }

        composable(Screen.AdminDashboard.route) { AdminDashboardScreen(navController) }
        composable(Screen.AdminUsers.route) { AdminUsersScreen(navController) }
        composable(Screen.AdminCourses.route) { AdminCoursesScreen(navController) }
        composable(Screen.AdminEnrollments.route) { AdminEnrollmentsScreen(navController) }
    }
}
