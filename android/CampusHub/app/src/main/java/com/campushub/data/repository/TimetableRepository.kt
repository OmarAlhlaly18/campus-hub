package com.campushub.data.repository

import com.campushub.CampusHubApp
import com.campushub.data.local.entity.TimetableSlotEntity
import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.TimetableSlotDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class TimetableFetchResult(
    val slots: List<TimetableSlotDto>,
    val isFromCache: Boolean
)

class TimetableRepository(
    private val api: ApiService = ApiClient.apiService
) {
    private val dao = CampusHubApp.instance.database.timetableDao()

    fun observeCachedTimetable(): Flow<List<TimetableSlotDto>> =
        dao.getAllSlots().map { list -> list.map { it.toDto() } }

    suspend fun fetchTimetable(week: String? = null): Result<TimetableFetchResult> =
        withContext(Dispatchers.IO) {
            val remote = safeApiCall { api.getTimetable(week) }
            remote.fold(
                onSuccess = { response ->
                    val entities = response.slots.map { TimetableSlotEntity.fromDto(it) }
                    dao.replaceAll(entities)
                    Result.success(TimetableFetchResult(response.slots, isFromCache = false))
                },
                onFailure = { err ->
                    val cached = dao.getAllSlotsOnce().map { it.toDto() }
                    if (cached.isNotEmpty()) {
                        Result.success(TimetableFetchResult(cached, isFromCache = true))
                    } else {
                        Result.failure(err)
                    }
                }
            )
        }
}
