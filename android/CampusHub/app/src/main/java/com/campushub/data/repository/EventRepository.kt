package com.campushub.data.repository

import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*

class EventRepository(
    private val api: ApiService = ApiClient.apiService
) {
    suspend fun getEvents(upcoming: Boolean? = null, category: String? = null): Result<EventsResponse> {
        val params = mutableMapOf<String, String>()
        upcoming?.let { params["upcoming"] = it.toString() }
        category?.takeIf { it.isNotBlank() }?.let { params["category"] = it }
        return safeApiCall { api.getEvents(params) }
    }

    suspend fun getEvent(id: Int): Result<EventDto> =
        safeApiCall { api.getEvent(id) }

    suspend fun createEvent(request: CreateEventRequest): Result<EventDto> =
        safeApiCall { api.createEvent(request) }

    suspend fun deleteEvent(id: Int): Result<Unit> =
        safeUnitApiCall { api.deleteEvent(id) }

    suspend fun rsvpEvent(id: Int, status: String): Result<RsvpDto> =
        safeApiCall { api.rsvpEvent(id, RsvpRequest(status)) }
}
