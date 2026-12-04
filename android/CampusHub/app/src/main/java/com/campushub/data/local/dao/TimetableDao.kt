package com.campushub.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.campushub.data.local.entity.TimetableSlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {

    @Query("SELECT * FROM timetable_slots ORDER BY day_of_week ASC, start_time ASC")
    fun getAllSlots(): Flow<List<TimetableSlotEntity>>

    @Query("SELECT * FROM timetable_slots ORDER BY day_of_week ASC, start_time ASC")
    suspend fun getAllSlotsOnce(): List<TimetableSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(slots: List<TimetableSlotEntity>)

    @Query("DELETE FROM timetable_slots")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(slots: List<TimetableSlotEntity>) {
        clearAll()
        insertAll(slots)
    }
}
