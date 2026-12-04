package com.campushub.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.UserDto
import com.campushub.data.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ── Splash ────────────────────────────────────────────────────────────────────

sealed interface SplashAuthState {
    data object Checking : SplashAuthState
    data object Authenticated : SplashAuthState
    data object Unauthenticated : SplashAuthState
}

class SplashViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    private val _authState = MutableStateFlow<SplashAuthState>(SplashAuthState.Checking)
    val authState: StateFlow<SplashAuthState> = _authState.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1200)
            val loggedIn = authRepository.isLoggedIn().firstOrNull() ?: false
            _authState.value = if (loggedIn) {
                SplashAuthState.Authenticated
            } else {
                SplashAuthState.Unauthenticated
            }
        }
    }
}

// ── Login ─────────────────────────────────────────────────────────────────────

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoginSuccessful: Boolean = false,
    val user: UserDto? = null
)

class LoginViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }
    fun togglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun login() {
        val state = _uiState.value
        if (state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(error = "Please enter both email and password") }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()) {
            _uiState.update { it.copy(error = "Please enter a valid email address") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.login(state.email, state.password).fold(
                onSuccess = { auth ->
                    authRepository.saveSession(auth.token, auth.user)
                    _uiState.update { it.copy(isLoading = false, isLoginSuccessful = true, user = auth.user) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Login failed") }
                }
            )
        }
    }
}

// ── Register ──────────────────────────────────────────────────────────────────

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val role: String = "student",
    val studentId: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRegistrationSuccessful: Boolean = false
)

class RegisterViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, error = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, error = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, error = null) }
    fun onConfirmPasswordChange(v: String) = _uiState.update { it.copy(confirmPassword = v, error = null) }
    fun onRoleChange(v: String) = _uiState.update { it.copy(role = v, error = null) }
    fun onStudentIdChange(v: String) = _uiState.update { it.copy(studentId = v, error = null) }
    fun togglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun register() {
        val s = _uiState.value
        if (s.fullName.trim().length < 2) {
            _uiState.update { it.copy(error = "Full name must be at least 2 characters") }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches()) {
            _uiState.update { it.copy(error = "Please enter a valid email address") }
            return
        }
        if (s.password.length < 6) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters") }
            return
        }
        if (s.password != s.confirmPassword) {
            _uiState.update { it.copy(error = "Passwords do not match") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.register(
                fullName = s.fullName,
                email = s.email,
                password = s.password,
                role = s.role,
                studentId = if (s.role == "student") s.studentId else null
            ).fold(
                onSuccess = { auth ->
                    authRepository.saveSession(auth.token, auth.user)
                    _uiState.update { it.copy(isLoading = false, isRegistrationSuccessful = true) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Registration failed") }
                }
            )
        }
    }
}
