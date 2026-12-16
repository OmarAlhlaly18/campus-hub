package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class MaterialRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getCourseMaterials(courseId: Int): Result<MaterialsResponse> =
        safeApiCall { api.getCourseMaterials(courseId) }

    suspend fun uploadMaterial(
        file: File,
        courseId: Int,
        title: String,
        description: String?
    ): Result<MaterialDto> {
        val reqFile = file.asRequestBody(mimeTypeFor(file.name).toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", file.name, reqFile)
        val courseIdBody = courseId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val titleBody = title.toRequestBody("text/plain".toMediaTypeOrNull())
        val descBody = description?.toRequestBody("text/plain".toMediaTypeOrNull())
        return safeApiCall { api.uploadMaterial(part, courseIdBody, titleBody, descBody) }
    }

    suspend fun createMaterialLink(request: CreateMaterialLinkRequest): Result<MaterialDto> =
        safeApiCall { api.createMaterialLink(request) }

    suspend fun deleteMaterial(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteMaterial(id) }
}
private fun mimeTypeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "pdf" -> "application/pdf"
    "doc" -> "application/msword"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "ppt" -> "application/vnd.ms-powerpoint"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    "xls" -> "application/vnd.ms-excel"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "txt" -> "text/plain"
    "zip" -> "application/zip"
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    else -> "application/octet-stream"
}