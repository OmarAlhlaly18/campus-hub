package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.NotificationsResponse

class NotificationRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getNotifications(unreadOnly: Boolean = false): Result<NotificationsResponse> {
        val params = if (unreadOnly) mapOf("unread" to "true") else emptyMap()
        return safeApiCall { api.getNotifications(params) }
    }

    suspend fun markAsRead(id: Int): Result<Unit> =
        safeUnitApiCall { api.markNotificationRead(id) }

    suspend fun markAllAsRead(): Result<Unit> =
        safeUnitApiCall { api.markAllNotificationsRead() }
}
