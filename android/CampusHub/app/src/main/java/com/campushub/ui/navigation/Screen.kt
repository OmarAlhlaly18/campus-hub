package com.campushub.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object RegisterCourses : Screen("register_courses")
    data object Home : Screen("home")
    data object Announcements : Screen("announcements")
    data object AnnouncementDetail : Screen("announcement/{id}") {
        fun createRoute(id: Int) = "announcement/$id"
    }
    data object CreateAnnouncement : Screen("announcement/create")
    data object Timetable : Screen("timetable")
    data object MyCourses : Screen("my_courses")
    data object CourseDetail : Screen("course/{id}") {
        fun createRoute(id: Int) = "course/$id"
    }
    data object CourseMaterials : Screen("course/{id}/materials") {
        fun createRoute(id: Int) = "course/$id/materials"
    }
    data object Grades : Screen("grades")
    data object GradeEntry : Screen("grade_entry")
    data object Exams : Screen("exams")
    data object Chatbot : Screen("chatbot")
    data object Events : Screen("events")
    data object EventDetail : Screen("event/{id}") {
        fun createRoute(id: Int) = "event/$id"
    }
    data object CreateEvent : Screen("event/create")
    data object Search : Screen("search")
    data object Notifications : Screen("notifications")
    data object Profile : Screen("profile")
    data object EditProfile : Screen("edit_profile")
    data object AdminDashboard : Screen("admin")
    data object AdminUsers : Screen("admin/users")
    data object AdminCourses : Screen("admin/courses")
    data object AdminEnrollments : Screen("admin/enrollments")
}
