package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class AnnouncementRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getAnnouncements(
        courseId: Int? = null,
        facultyId: Int? = null,
        search: String? = null
    ): Result<AnnouncementsResponse> {
        val params = mutableMapOf<String, String>()
        courseId?.let { params["courseId"] = it.toString() }
        facultyId?.let { params["facultyId"] = it.toString() }
        search?.takeIf { it.isNotBlank() }?.let { params["search"] = it }
        return safeApiCall { api.getAnnouncements(params) }
    }

    suspend fun getAnnouncement(id: Int): Result<AnnouncementDto> =
        safeApiCall { api.getAnnouncement(id) }

    suspend fun createAnnouncement(request: CreateAnnouncementRequest): Result<AnnouncementDto> =
        safeApiCall { api.createAnnouncement(request) }

    suspend fun updateAnnouncement(id: Int, request: CreateAnnouncementRequest): Result<AnnouncementDto> =
        safeApiCall { api.updateAnnouncement(id, request) }

    suspend fun deleteAnnouncement(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteAnnouncement(id) }

    suspend fun markAsRead(id: Int): Result<Unit> =
        safeUnitApiCall { api.markAnnouncementRead(id) }
}
