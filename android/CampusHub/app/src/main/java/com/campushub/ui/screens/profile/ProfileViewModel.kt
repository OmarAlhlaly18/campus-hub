package com.campushub.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.UserDto
import com.campushub.data.repository.AuthRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val user: UserDto? = null,
    val themePreference: String = "system",
    val isLoggedOut: Boolean = false,
    val isChangingPassword: Boolean = false,
    val passwordError: String? = null,
    val passwordChanged: Boolean = false
)

class ProfileViewModel : ViewModel() {
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
        viewModelScope.launch {
            authRepo.getThemePreference().collect { theme ->
                _uiState.update { it.copy(themePreference = theme) }
            }
        }
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepo.getProfile().fold(
                onSuccess = { user -> _uiState.update { it.copy(isLoading = false, user = user) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load profile") } }
            )
        }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch {
            authRepo.setThemePreference(theme)
        }
    }
    fun clearPasswordState() {
        _uiState.update { it.copy(isChangingPassword = false, passwordError = null, passwordChanged = false) }
    }

    fun changePassword(current: String, newPassword: String, confirm: String) {
        if (current.isBlank()) {
            _uiState.update { it.copy(passwordError = "Enter your current password") }
            return
        }
        if (newPassword.length < 6) {
            _uiState.update { it.copy(passwordError = "New password must be at least 6 characters") }
            return
        }
        if (newPassword != confirm) {
            _uiState.update { it.copy(passwordError = "New passwords do not match") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, passwordError = null) }
            authRepo.changePassword(current, newPassword).fold(
                onSuccess = { _uiState.update { it.copy(isChangingPassword = false, passwordChanged = true) } },
                onFailure = { err -> _uiState.update { it.copy(isChangingPassword = false, passwordError = err.message ?: "Could not change password") } }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepo.clearSession()
            _uiState.update { it.copy(isLoggedOut = true) }
        }
    }
}

data class EditProfileUiState(
    val fullName: String = "",
    val phone: String = "",
    val studentId: String = "",
    val email: String = "",
    val role: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false
)

class EditProfileViewModel : ViewModel() {
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepo.getProfile().fold(
                onSuccess = { u ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            fullName = u.fullName,
                            phone = u.phone ?: "",
                            studentId = u.studentId ?: "",
                            email = u.email,
                            role = u.role
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
            )
        }
    }

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, error = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, error = null) }
    fun onStudentIdChange(v: String) = _uiState.update { it.copy(studentId = v, error = null) }

    fun save() {
        val s = _uiState.value
        if (s.fullName.trim().length < 2) {
            _uiState.update { it.copy(error = "Full name must be at least 2 characters") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            authRepo.updateProfile(s.fullName, s.phone, s.studentId).fold(
                onSuccess = { _uiState.update { it.copy(isSaving = false, isSaved = true) } },
                onFailure = { err -> _uiState.update { it.copy(isSaving = false, error = err.message ?: "Update failed") } }
            )
        }
    }
}
