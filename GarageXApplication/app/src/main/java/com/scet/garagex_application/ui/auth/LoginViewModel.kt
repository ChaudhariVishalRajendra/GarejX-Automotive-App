package com.scet.garagex_application.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.LoginRequest
import com.scet.garagex_application.ui.utils.FormValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val userRole: String? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application.applicationContext)
    private val apiService = RetrofitClient.getApiService(application.applicationContext)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(newEmail: String) {
        _uiState.value = _uiState.value.copy(email = newEmail, errorMessage = null)
    }

    fun onPasswordChange(newPassword: String) {
        _uiState.value = _uiState.value.copy(password = newPassword, errorMessage = null)
    }

    fun togglePasswordVisibility() {
        val current = _uiState.value.isPasswordVisible
        _uiState.value = _uiState.value.copy(isPasswordVisible = !current)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun performLogin(onSuccess: (role: String) -> Unit) {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (!FormValidators.isValidEmail(email)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a valid email address")
            return
        }
        if (password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter your password")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            try {
                val response = apiService.login(LoginRequest(email = email, password = password))

                if (response.isSuccessful && response.body() != null) {
                    val authBody = response.body()!!
                    if (authBody.success && authBody.token != null && authBody.user != null) {
                        val role = authBody.user.role
                        tokenManager.saveAuthSession(
                            token = authBody.token,
                            role = role,
                            name = authBody.user.name
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = true,
                            userRole = role
                        )
                        onSuccess(role)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = authBody.message
                        )
                    }
                } else {
                    val errorJsonString = response.errorBody()?.string()
                    val serverMessage = try {
                        if (!errorJsonString.isNullOrEmpty()) {
                            JSONObject(errorJsonString).getString("message")
                        } else {
                            "Login failed. Please check your credentials."
                        }
                    } catch (_: Exception) {
                        "Login failed with status code ${response.code()}"
                    }
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = serverMessage)
                }
            } catch (e: Exception) {
                val detail = e.localizedMessage ?: e.message ?: "Unable to reach server"
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: $detail")
            }
        }
    }
}
