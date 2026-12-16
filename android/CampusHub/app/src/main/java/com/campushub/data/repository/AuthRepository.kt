package com.campushub.data.repository

import com.campushub.CampusHubApp
import com.campushub.data.remote.ApiClient
import com.campushub.data.remote.ApiService
import com.campushub.data.remote.dto.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepository(
    private val api: ApiService = ApiClient.apiService
) {
    private val prefs = CampusHubApp.instance.preferencesManager

    suspend fun login(email: String, password: String): Result<AuthResponse> =
        safeApiCall { api.login(LoginRequest(email.trim(), password)) }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        role: String,
        studentId: String?
    ): Result<AuthResponse> =
        safeApiCall {
            api.register(
                RegisterRequest(
                    fullName = fullName.trim(),
                    email = email.trim(),
                    password = password,
                    role = role,
                    studentId = studentId?.takeIf { it.isNotBlank() }
                )
            )
        }

    suspend fun getProfile(): Result<UserDto> = safeApiCall { api.getProfile() }

    suspend fun updateProfile(fullName: String, phone: String?, studentId: String?): Result<UserDto> {
        val result = safeApiCall {
            api.updateProfile(UpdateProfileRequest(fullName.trim(), phone?.takeIf { it.isNotBlank() }, studentId?.takeIf { it.isNotBlank() }))
        }
        result.onSuccess { prefs.updateUserInfo(it) }
        return result
    }
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        safeUnitApiCall { api.changePassword(ChangePasswordRequest(currentPassword, newPassword)) }

    suspend fun saveSession(token: String, user: UserDto) = prefs.saveSession(token, user)
    suspend fun clearSession() = prefs.clearSession()

    fun getToken(): Flow<String?> = prefs.authToken
    fun isLoggedIn(): Flow<Boolean> = prefs.authToken.map { !it.isNullOrBlank() }
    fun getUserRole(): Flow<String> = prefs.userRole
    fun getUserName(): Flow<String> = prefs.userName
    fun getThemePreference(): Flow<String> = prefs.themePreference
    suspend fun setThemePreference(theme: String) = prefs.setThemePreference(theme)
}
