package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class AdminRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getStats(): Result<AdminStatsDto> = safeApiCall { api.getAdminStats() }

    suspend fun getUsers(role: String? = null, search: String? = null): Result<AdminUsersResponse> {
        val params = mutableMapOf<String, String>()
        role?.takeIf { it.isNotBlank() }?.let { params["role"] = it }
        search?.takeIf { it.isNotBlank() }?.let { params["search"] = it }
        return safeApiCall { api.getAdminUsers(params) }
    }

    suspend fun getFaculties(): Result<FacultiesResponse> = safeApiCall { api.getFaculties() }

    suspend fun createUser(request: CreateUserRequest): Result<UserDto> =
        safeApiCall { api.createUser(request) }

    suspend fun updateUser(id: Int, request: UpdateUserRequest): Result<UserDto> =
        safeApiCall { api.updateUser(id, request) }

    suspend fun deleteUser(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteUser(id) }

    suspend fun getCourses(search: String? = null): Result<CoursesResponse> {
        val params = mutableMapOf<String, String>()
        search?.takeIf { it.isNotBlank() }?.let { params["search"] = it }
        return safeApiCall { api.getAdminCourses(params) }
    }

    suspend fun createCourse(request: CreateCourseRequest): Result<CourseDto> =
        safeApiCall { api.createAdminCourse(request) }

    suspend fun updateCourse(id: Int, request: CreateCourseRequest): Result<CourseDto> =
        safeApiCall { api.updateAdminCourse(id, request) }

    suspend fun deleteCourse(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteAdminCourse(id) }
}
