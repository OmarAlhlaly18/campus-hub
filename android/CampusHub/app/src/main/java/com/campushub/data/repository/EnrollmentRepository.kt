package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class EnrollmentRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getEnrollments(): Result<EnrollmentsResponse> =
        safeApiCall { api.getEnrollments() }

    suspend fun createEnrollment(studentId: Int, courseId: Int): Result<EnrollmentDto> =
        safeApiCall { api.createEnrollment(CreateEnrollmentRequest(studentId, courseId)) }

    suspend fun deleteEnrollment(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteEnrollment(id) }
    suspend fun getAvailableCourses(): Result<AvailableCoursesResponse> =
        safeApiCall { api.getAvailableCourses() }

    suspend fun enrollSelf(courseId: Int, sectionId: Int?): Result<EnrollmentDto> =
        safeApiCall { api.enrollSelf(EnrollSelfRequest(courseId, sectionId)) }
}
