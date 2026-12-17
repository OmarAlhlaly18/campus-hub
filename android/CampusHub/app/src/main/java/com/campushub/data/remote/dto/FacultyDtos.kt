package com.campushub.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DepartmentDto(
    val id: Int,
    val name: String,
    val code: String = "",
    @SerialName("faculty_id") val facultyId: Int = 0
)

@Serializable
data class FacultyDto(
    val id: Int,
    val name: String,
    val code: String = "",
    val description: String? = null,
    val departments: List<DepartmentDto> = emptyList()
)

@Serializable
data class FacultiesResponse(
    val faculties: List<FacultyDto> = emptyList()
)
