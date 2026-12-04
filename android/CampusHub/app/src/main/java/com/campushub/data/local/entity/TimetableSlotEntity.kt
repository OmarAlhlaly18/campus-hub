package com.campushub.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.campushub.data.remote.dto.TimetableSlotDto

@Entity(tableName = "timetable_slots")
data class TimetableSlotEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "course_id") val courseId: Int,
    @ColumnInfo(name = "instructor_id") val instructorId: Int,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: Int,
    @ColumnInfo(name = "start_time") val startTime: String,
    @ColumnInfo(name = "end_time") val endTime: String,
    val room: String,
    @ColumnInfo(name = "slot_type") val slotType: String,
    @ColumnInfo(name = "course_name") val courseName: String,
    @ColumnInfo(name = "course_code") val courseCode: String,
    @ColumnInfo(name = "instructor_name") val instructorName: String
) {
    fun toDto(): TimetableSlotDto = TimetableSlotDto(
        id = id,
        courseId = courseId,
        instructorId = instructorId,
        dayOfWeek = dayOfWeek,
        startTime = startTime,
        endTime = endTime,
        room = room,
        slotType = slotType,
        courseName = courseName,
        courseCode = courseCode,
        instructorName = instructorName
    )

    companion object {
        fun fromDto(dto: TimetableSlotDto): TimetableSlotEntity = TimetableSlotEntity(
            id = dto.id,
            courseId = dto.courseId,
            instructorId = dto.instructorId,
            dayOfWeek = dto.dayOfWeek,
            startTime = dto.startTime,
            endTime = dto.endTime,
            room = dto.room,
            slotType = dto.slotType,
            courseName = dto.courseName,
            courseCode = dto.courseCode,
            instructorName = dto.instructorName
        )
    }
}
