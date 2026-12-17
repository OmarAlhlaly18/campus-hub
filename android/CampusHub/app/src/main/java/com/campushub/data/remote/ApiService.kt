package com.campushub.data.remote

import com.campushub.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface ApiService {

    // Auth & Users
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>

    @GET("users/me")
    suspend fun getProfile(): ApiResponse<UserDto>

    @PUT("users/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): ApiResponse<UserDto>
    @PUT("users/me/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): ApiResponse<Unit>

    // Announcements
    @GET("announcements")
    suspend fun getAnnouncements(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<AnnouncementsResponse>

    @GET("announcements/{id}")
    suspend fun getAnnouncement(@Path("id") id: Int): ApiResponse<AnnouncementDto>

    @POST("announcements")
    suspend fun createAnnouncement(@Body request: CreateAnnouncementRequest): ApiResponse<AnnouncementDto>

    @PUT("announcements/{id}")
    suspend fun updateAnnouncement(@Path("id") id: Int, @Body request: CreateAnnouncementRequest): ApiResponse<AnnouncementDto>

    @DELETE("announcements/{id}")
    suspend fun deleteAnnouncement(@Path("id") id: Int): ApiResponse<Unit>

    @POST("announcements/{id}/read")
    suspend fun markAnnouncementRead(@Path("id") id: Int): ApiResponse<Unit>

    // Timetable
    @GET("timetable")
    suspend fun getTimetable(@Query("week") week: String? = null): ApiResponse<TimetableResponse>

    // Courses
    @GET("courses")
    suspend fun getCourses(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<CoursesResponse>

    @GET("courses/mine")
    suspend fun getMyCourses(): ApiResponse<CoursesResponse>

    @GET("courses/{id}")
    suspend fun getCourse(@Path("id") id: Int): ApiResponse<CourseDto>

    @GET("courses/{id}/materials")
    suspend fun getCourseMaterials(@Path("id") id: Int): ApiResponse<MaterialsResponse>

    @GET("courses/{id}/enrollments")
    suspend fun getCourseEnrollments(@Path("id") id: Int): ApiResponse<EnrollmentsResponse>

    @GET("courses/{id}/grades")
    suspend fun getCourseGrades(@Path("id") id: Int): ApiResponse<GradesResponse>

    // Materials
    @Multipart
    @POST("materials/upload")
    suspend fun uploadMaterial(
        @Part file: MultipartBody.Part,
        @Part("course_id") courseId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody?
    ): ApiResponse<MaterialDto>

    @POST("materials")
    suspend fun createMaterialLink(@Body request: CreateMaterialLinkRequest): ApiResponse<MaterialDto>

    @DELETE("materials/{id}")
    suspend fun deleteMaterial(@Path("id") id: Int): ApiResponse<Unit>

    // Grades
    @GET("grades")
    suspend fun getGrades(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<GradesResponse>

    @POST("grades")
    suspend fun createGrade(@Body request: CreateGradeRequest): ApiResponse<GradeDto>

    @PUT("grades/{id}")
    suspend fun updateGrade(@Path("id") id: Int, @Body request: CreateGradeRequest): ApiResponse<GradeDto>
    @PUT("grades/{id}")
    suspend fun updateGradeFields(@Path("id") id: Int, @Body request: UpdateGradeRequest): ApiResponse<GradeDto>

    @DELETE("grades/{id}")
    suspend fun deleteGrade(@Path("id") id: Int): ApiResponse<Unit>

    // Events
    @GET("events")
    suspend fun getEvents(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<EventsResponse>

    @GET("events/{id}")
    suspend fun getEvent(@Path("id") id: Int): ApiResponse<EventDto>

    @POST("events")
    suspend fun createEvent(@Body request: CreateEventRequest): ApiResponse<EventDto>

    @PUT("events/{id}")
    suspend fun updateEvent(@Path("id") id: Int, @Body request: CreateEventRequest): ApiResponse<EventDto>

    @DELETE("events/{id}")
    suspend fun deleteEvent(@Path("id") id: Int): ApiResponse<Unit>

    @POST("events/{id}/rsvp")
    suspend fun rsvpEvent(@Path("id") id: Int, @Body request: RsvpRequest): ApiResponse<RsvpDto>

    // Enrollments
    @GET("enrollments")
    suspend fun getEnrollments(): ApiResponse<EnrollmentsResponse>

    @POST("enrollments")
    suspend fun createEnrollment(@Body request: CreateEnrollmentRequest): ApiResponse<EnrollmentDto>

    @DELETE("enrollments/{id}")
    suspend fun deleteEnrollment(@Path("id") id: Int): ApiResponse<Unit>

    // Notifications
    @GET("notifications")
    suspend fun getNotifications(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<NotificationsResponse>

    @PUT("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Int): ApiResponse<Unit>

    @PUT("notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResponse<Unit>

    // Admin
    @GET("admin/users")
    suspend fun getAdminUsers(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<AdminUsersResponse>

    @POST("admin/users")
    suspend fun createUser(@Body request: CreateUserRequest): ApiResponse<UserDto>

    @PUT("admin/users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body request: UpdateUserRequest): ApiResponse<UserDto>

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): ApiResponse<Unit>

    @GET("admin/stats")
    suspend fun getAdminStats(): ApiResponse<AdminStatsDto>

    @GET("admin/courses")
    suspend fun getAdminCourses(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<CoursesResponse>

    @POST("admin/courses")
    suspend fun createAdminCourse(@Body request: CreateCourseRequest): ApiResponse<CourseDto>

    @PUT("admin/courses/{id}")
    suspend fun updateAdminCourse(@Path("id") id: Int, @Body request: CreateCourseRequest): ApiResponse<CourseDto>

    @DELETE("admin/courses/{id}")
    suspend fun deleteAdminCourse(@Path("id") id: Int): ApiResponse<Unit>
    // Faculties & departments
    @GET("faculties")
    suspend fun getFaculties(): ApiResponse<FacultiesResponse>

    // Chatbot (Campus AI)
    @GET("chatbot/history")
    suspend fun getChatHistory(): ApiResponse<ChatHistoryResponse>

    @POST("chatbot/ask")
    suspend fun askChatbot(@Body request: AskChatbotRequest): ApiResponse<AskChatbotResponse>

    @DELETE("chatbot/history")
    suspend fun clearChatHistory(): ApiResponse<Unit>

    // Exams
    @GET("exams")
    suspend fun getExams(@QueryMap filters: Map<String, String> = emptyMap()): ApiResponse<ExamsResponse>

    @POST("exams")
    suspend fun createExam(@Body request: CreateExamRequest): ApiResponse<ExamDto>
    // Course registration
    @GET("enrollments/available")
    suspend fun getAvailableCourses(): ApiResponse<AvailableCoursesResponse>

    @POST("enrollments/self")
    suspend fun enrollSelf(@Body request: EnrollSelfRequest): ApiResponse<EnrollmentDto>
}
