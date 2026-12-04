package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class CourseRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getCourses(search: String? = null): Result<CoursesResponse> {
        val params = mutableMapOf<String, String>()
        search?.takeIf { it.isNotBlank() }?.let { params["search"] = it }
        return safeApiCall { api.getCourses(params) }
    }

    suspend fun getMyCourses(): Result<CoursesResponse> =
        safeApiCall { api.getMyCourses() }

    suspend fun getCourse(id: Int): Result<CourseDto> =
        safeApiCall { api.getCourse(id) }

    suspend fun getCourseMaterials(courseId: Int): Result<MaterialsResponse> =
        safeApiCall { api.getCourseMaterials(courseId) }

    suspend fun getCourseEnrollments(courseId: Int): Result<EnrollmentsResponse> =
        safeApiCall { api.getCourseEnrollments(courseId) }

    suspend fun getCourseGrades(courseId: Int): Result<GradesResponse> =
        safeApiCall { api.getCourseGrades(courseId) }
}
