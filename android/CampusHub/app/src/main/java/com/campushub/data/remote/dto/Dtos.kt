package com.campushub.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiResponse<T>(
    val success: Boolean = false,
    val data: T? = null,
    val message: String? = null
)

// ── Auth & Users ──────────────────────────────────────────────────────────────

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    @SerialName("full_name") val fullName: String,
    val email: String,
    val password: String,
    val role: String = "student",
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null
)

@Serializable
data class UpdateProfileRequest(
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    @SerialName("student_id") val studentId: String? = null
)
@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String
)

@Serializable
data class AuthResponse(
    val token: String,
    val user: UserDto
)

@Serializable
data class UserDto(
    val id: Int,
    val email: String,
    @SerialName("full_name") val fullName: String,
    val role: String,
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("faculty_id") val facultyId: Int? = null,
    @SerialName("department_id") val departmentId: Int? = null,
    @SerialName("faculty_name") val facultyName: String? = null,
    @SerialName("department_name") val departmentName: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminUsersResponse(
    val users: List<UserDto> = emptyList()
)

@Serializable
data class CreateUserRequest(
    @SerialName("full_name") val fullName: String,
    val email: String,
    val password: String,
    val role: String = "student",
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null,
    @SerialName("faculty_id") val facultyId: Int? = null,
    @SerialName("department_id") val departmentId: Int? = null
)

@Serializable
data class UpdateUserRequest(
    @SerialName("full_name") val fullName: String? = null,
    val email: String? = null,
    val role: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null,
    @SerialName("faculty_id") val facultyId: Int? = null,
    @SerialName("department_id") val departmentId: Int? = null
)

// ── Announcements ─────────────────────────────────────────────────────────────

@Serializable
data class AnnouncementDto(
    val id: Int,
    val title: String,
    val content: String,
    val priority: String = "normal",
    @SerialName("course_id") val courseId: Int? = null,
    @SerialName("faculty_id") val facultyId: Int? = null,
    @SerialName("faculty_name") val facultyName: String? = null,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("course_name") val courseName: String? = null,
    @SerialName("course_code") val courseCode: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class AnnouncementsResponse(
    val announcements: List<AnnouncementDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val totalPages: Int = 1
)

@Serializable
data class CreateAnnouncementRequest(
    val title: String,
    val content: String,
    @SerialName("course_id") val courseId: Int? = null,
    @SerialName("faculty_id") val facultyId: Int? = null,
    val priority: String = "normal"
)

// ── Timetable ─────────────────────────────────────────────────────────────────

@Serializable
data class TimetableSlotDto(
    val id: Int,
    @SerialName("course_id") val courseId: Int,
    @SerialName("instructor_id") val instructorId: Int,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String,
    @SerialName("slot_type") val slotType: String = "lecture",
    @SerialName("course_name") val courseName: String = "",
    @SerialName("course_code") val courseCode: String = "",
    @SerialName("instructor_name") val instructorName: String = ""
)

@Serializable
data class TimetableResponse(
    val slots: List<TimetableSlotDto> = emptyList()
)

// ── Courses ───────────────────────────────────────────────────────────────────

@Serializable
data class CourseDto(
    val id: Int,
    val code: String,
    val name: String,
    val description: String? = null,
    @SerialName("credit_hours") val creditHours: Int = 3,
    @SerialName("faculty_id") val facultyId: Int = 1,
    @SerialName("instructor_id") val instructorId: Int = 0,
    val semester: String = "Fall",
    val year: Int = 2026,
    @SerialName("instructor_name") val instructorName: String? = null,
    @SerialName("instructor_email") val instructorEmail: String? = null,
    @SerialName("faculty_name") val facultyName: String? = null,
    @SerialName("enrollment_count") val enrollmentCount: Int = 0
)

@Serializable
data class CoursesResponse(
    val courses: List<CourseDto> = emptyList(),
    val total: Int = 0
)

@Serializable
data class CreateCourseRequest(
    val code: String,
    val name: String,
    val description: String? = null,
    @SerialName("credit_hours") val creditHours: Int = 3,
    @SerialName("faculty_id") val facultyId: Int = 1,
    @SerialName("instructor_id") val instructorId: Int,
    val semester: String = "Fall",
    val year: Int = 2026
)

// ── Materials ─────────────────────────────────────────────────────────────────

@Serializable
data class MaterialDto(
    val id: Int,
    @SerialName("course_id") val courseId: Int,
    val title: String,
    val description: String? = null,
    @SerialName("file_url") val fileUrl: String,
    @SerialName("file_type") val fileType: String = "other",
    @SerialName("file_size") val fileSize: Long = 0,
    @SerialName("uploaded_by") val uploadedBy: Int = 0,
    @SerialName("uploader_name") val uploaderName: String? = null,
    @SerialName("course_name") val courseName: String? = null,
    @SerialName("course_code") val courseCode: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class MaterialsResponse(
    val materials: List<MaterialDto> = emptyList()
)

@Serializable
data class CreateMaterialLinkRequest(
    @SerialName("course_id") val courseId: Int,
    val title: String,
    val description: String? = null,
    @SerialName("file_url") val fileUrl: String,
    @SerialName("file_type") val fileType: String = "other"
)

// ── Enrollments ───────────────────────────────────────────────────────────────

@Serializable
data class EnrollmentDto(
    val id: Int,
    @SerialName("student_id") val studentId: Int,
    @SerialName("course_id") val courseId: Int,
    val status: String = "active",
    @SerialName("enrolled_at") val enrolledAt: String = "",
    @SerialName("student_name") val studentName: String? = null,
    @SerialName("student_email") val studentEmail: String? = null,
    @SerialName("student_code") val studentCode: String? = null,
    @SerialName("course_name") val courseName: String? = null,
    @SerialName("course_code") val courseCode: String? = null
)

@Serializable
data class EnrollmentsResponse(
    val enrollments: List<EnrollmentDto> = emptyList()
)

@Serializable
data class CreateEnrollmentRequest(
    @SerialName("student_id") val studentId: Int,
    @SerialName("course_id") val courseId: Int
)

// ── Grades ────────────────────────────────────────────────────────────────────

@Serializable
data class GradeDto(
    val id: Int,
    @SerialName("student_id") val studentId: Int,
    @SerialName("course_id") val courseId: Int,
    @SerialName("assessment_name") val assessmentName: String,
    val grade: Double,
    @SerialName("max_grade") val maxGrade: Double,
    @SerialName("graded_by") val gradedBy: Int = 0,
    val semester: String = "Fall",
    @SerialName("academic_year") val academicYear: String = "2026-2027",
    @SerialName("course_name") val courseName: String? = null,
    @SerialName("course_code") val courseCode: String? = null,
    @SerialName("student_name") val studentName: String? = null,
    @SerialName("student_code") val studentCode: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class GradesResponse(
    val grades: List<GradeDto> = emptyList()
)

@Serializable
data class CreateGradeRequest(
    @SerialName("student_id") val studentId: Int,
    @SerialName("course_id") val courseId: Int,
    @SerialName("assessment_name") val assessmentName: String,
    val grade: Double,
    @SerialName("max_grade") val maxGrade: Double,
    val semester: String = "Fall",
    @SerialName("academic_year") val academicYear: String = "2026-2027"
)

// ── Events & RSVPs ────────────────────────────────────────────────────────────

@Serializable
data class EventDto(
    val id: Int,
    val title: String,
    val description: String? = null,
    val location: String,
    @SerialName("event_date") val eventDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("organizer_id") val organizerId: Int = 0,
    @SerialName("organizer_name") val organizerName: String? = null,
    val category: String = "academic",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("going_count") val goingCount: Int = 0,
    @SerialName("user_rsvp_status") val userRsvpStatus: String? = null
)

@Serializable
data class EventsResponse(
    val events: List<EventDto> = emptyList()
)

@Serializable
data class CreateEventRequest(
    val title: String,
    val description: String? = null,
    val location: String,
    @SerialName("event_date") val eventDate: String,
    @SerialName("start_time") val startTime: String = "09:00",
    @SerialName("end_time") val endTime: String = "11:00",
    val category: String = "academic"
)

@Serializable
data class RsvpRequest(
    val status: String
)

@Serializable
data class RsvpDto(
    val id: Int = 0,
    @SerialName("event_id") val eventId: Int,
    @SerialName("user_id") val userId: Int,
    val status: String,
    @SerialName("going_count") val goingCount: Int = 0
)

// ── Notifications ─────────────────────────────────────────────────────────────

@Serializable
data class NotificationDto(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    val title: String,
    val message: String,
    val type: String = "info",
    @SerialName("reference_id") val referenceId: Int? = null,
    @SerialName("is_read") val isRead: Int = 0,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class NotificationsResponse(
    val notifications: List<NotificationDto> = emptyList(),
    @SerialName("unread_count") val unreadCount: Int = 0
)

// ── Admin Stats ───────────────────────────────────────────────────────────────

@Serializable
data class AdminStatsDto(
    val totalUsers: Int = 0,
    val totalStudents: Int = 0,
    val totalInstructors: Int = 0,
    val totalAdmins: Int = 0,
    val totalCourses: Int = 0,
    val totalEnrollments: Int = 0,
    val totalAnnouncements: Int = 0,
    val upcomingEvents: Int = 0,
    val totalMaterials: Int = 0
)
// ── Exams ─────────────────────────────────────

@Serializable
data class ExamDto(
    val id: Int,
    @SerialName("course_id") val courseId: Int,
    val title: String,
    @SerialName("exam_date") val examDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String? = null,
    val room: String? = null,
    @SerialName("exam_type") val examType: String = "final",
    @SerialName("course_name") val courseName: String? = null,
    @SerialName("course_code") val courseCode: String? = null
)

@Serializable
data class ExamsResponse(
    val exams: List<ExamDto> = emptyList()
)

@Serializable
data class CreateExamRequest(
    @SerialName("course_id") val courseId: Int,
    val title: String,
    @SerialName("exam_date") val examDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String? = null,
    val room: String? = null,
    @SerialName("exam_type") val examType: String = "final"
)
// ── Course registration ───────────────────────────────────────────────────────

@Serializable
data class AvailableCoursesResponse(
    val enrolled: List<CourseDto> = emptyList(),
    val available: List<CourseDto> = emptyList(),
    val sections: List<SectionDto> = emptyList(),
    val usedHours: Int = 0,
    val maxHours: Int = 18
)

@Serializable
data class SectionDto(
    val id: Int,
    @SerialName("course_id") val courseId: Int,
    @SerialName("group_code") val groupCode: String,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    @SerialName("seats_total") val seatsTotal: Int = 30,
    @SerialName("seats_taken") val seatsTaken: Int = 0,
    @SerialName("instructor_name") val instructorName: String? = null
)

@Serializable
data class EnrollSelfRequest(
    @SerialName("course_id") val courseId: Int,
    @SerialName("section_id") val sectionId: Int? = null
)
@Serializable
data class UpdateGradeRequest(
    @SerialName("assessment_name") val assessmentName: String,
    val grade: Double,
    @SerialName("max_grade") val maxGrade: Double
)