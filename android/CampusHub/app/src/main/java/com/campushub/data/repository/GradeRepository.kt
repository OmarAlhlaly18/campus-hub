package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class GradeRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getGrades(courseId: Int? = null): Result<GradesResponse> {
        val params = mutableMapOf<String, String>()
        courseId?.let { params["courseId"] = it.toString() }
        return safeApiCall { api.getGrades(params) }
    }

    suspend fun createGrade(request: CreateGradeRequest): Result<GradeDto> =
        safeApiCall { api.createGrade(request) }

    suspend fun updateGrade(id: Int, request: CreateGradeRequest): Result<GradeDto> =
        safeApiCall { api.updateGrade(id, request) }
    suspend fun updateGradeFields(id: Int, request: UpdateGradeRequest): Result<GradeDto> =
        safeApiCall { api.updateGradeFields(id, request) }

    suspend fun deleteGrade(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteGrade(id) }

}
