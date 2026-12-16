package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class ExamRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getExams(courseId: Int? = null): Result<ExamsResponse> {
        val params = mutableMapOf<String, String>()
        courseId?.let { params["courseId"] = it.toString() }
        return safeApiCall { api.getExams(params) }
    }

    suspend fun createExam(request: CreateExamRequest): Result<ExamDto> =
        safeApiCall { api.createExam(request) }
}