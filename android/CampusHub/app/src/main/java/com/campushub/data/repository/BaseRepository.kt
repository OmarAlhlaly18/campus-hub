package com.campushub.data.repository

import com.campushub.data.remote.dto.ApiResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException

private val errorJson = Json { ignoreUnknownKeys = true }

suspend fun <T> safeApiCall(call: suspend () -> ApiResponse<T>): Result<T> {
    return withContext(Dispatchers.IO) {
        try {
            val response = call()
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Request failed"))
            }
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            val message = try {
                if (!errorBody.isNullOrBlank()) {
                    errorJson.decodeFromString<ApiResponse<Unit>>(errorBody).message
                } else null
            } catch (_: Exception) {
                null
            }
            Result.failure(Exception(message ?: "Server error (${e.code()})"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }
}

suspend fun safeUnitApiCall(call: suspend () -> ApiResponse<Unit>): Result<Unit> {
    return withContext(Dispatchers.IO) {
        try {
            val response = call()
            if (response.success) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.message ?: "Request failed"))
            }
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            val message = try {
                if (!errorBody.isNullOrBlank()) {
                    errorJson.decodeFromString<ApiResponse<Unit>>(errorBody).message
                } else null
            } catch (_: Exception) {
                null
            }
            Result.failure(Exception(message ?: "Server error (${e.code()})"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }
}
