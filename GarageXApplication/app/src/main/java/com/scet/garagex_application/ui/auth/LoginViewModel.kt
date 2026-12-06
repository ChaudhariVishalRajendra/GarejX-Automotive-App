package com.scet.garagex_application.ui.auth

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.FirebasePhoneLoginRequest
import com.scet.garagex_application.data.remote.dto.LoginRequest
import com.scet.garagex_application.data.remote.dto.SendOtpRequest
import com.scet.garagex_application.data.remote.dto.VerifyOtpRequest
import com.scet.garagex_application.ui.utils.FormValidators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class LoginMode { PASSWORD, EMAIL_OTP, MOBILE_OTP }

data class LoginUiState(
    val loginMode: LoginMode = LoginMode.PASSWORD,
    val email: String = "",
    val password: String = "",
    val phone: String = "",
    val otpCode: String = "",
    val otpSent: Boolean = false,
    val resendCooldownSec: Int = 0,
    val firebaseVerificationId: String? = null,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isSuccess: Boolean = false,
    val userRole: String? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application.applicationContext)
    private val apiService = RetrofitClient.getApiService(application.applicationContext)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun setLoginMode(mode: LoginMode) {
        _uiState.value = _uiState.value.copy(
            loginMode = mode,
            otpCode = "",
            otpSent = false,
            firebaseVerificationId = null,
            errorMessage = null,
            infoMessage = null
        )
    }

    fun onEmailChange(newEmail: String) {
        _uiState.value = _uiState.value.copy(email = newEmail, errorMessage = null, infoMessage = null)
    }

    fun onPasswordChange(newPassword: String) {
        _uiState.value = _uiState.value.copy(password = newPassword, errorMessage = null)
    }

    fun onPhoneChange(newPhone: String) {
        val filtered = newPhone.filter { it.isDigit() || it == '+' }.take(13)
        _uiState.value = _uiState.value.copy(phone = filtered, errorMessage = null, infoMessage = null)
    }

    fun onOtpChange(newOtp: String) {
        val digits = newOtp.filter { it.isDigit() }.take(6)
        _uiState.value = _uiState.value.copy(otpCode = digits, errorMessage = null)
    }

    fun togglePasswordVisibility() {
        val current = _uiState.value.isPasswordVisible
        _uiState.value = _uiState.value.copy(isPasswordVisible = !current)
    }

    private fun startResendTimer() {
        viewModelScope.launch {
            var sec = 30
            while (sec > 0) {
                _uiState.value = _uiState.value.copy(resendCooldownSec = sec)
                delay(1000L)
                sec--
            }
            _uiState.value = _uiState.value.copy(resendCooldownSec = 0)
        }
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

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)

        viewModelScope.launch {
            try {
                val response = apiService.login(LoginRequest(email = email, password = password))
                handleAuthResponse(response, onSuccess)
            } catch (e: Exception) {
                val detail = e.localizedMessage ?: e.message ?: "Unable to reach server"
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: $detail")
            }
        }
    }

    fun sendEmailOtp() {
        val email = _uiState.value.email.trim()
        if (!FormValidators.isValidEmail(email)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a valid email address")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                val res = apiService.sendEmailOtp(SendOtpRequest(email = email))
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        otpSent = true,
                        infoMessage = res.body()?.message ?: "OTP sent to $email"
                    )
                    startResendTimer()
                } else {
                    val msg = extractError(res.errorBody()?.string(), "Failed to send OTP")
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = msg)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: ${e.localizedMessage}")
            }
        }
    }

    fun verifyEmailOtp(onSuccess: (role: String) -> Unit) {
        val email = _uiState.value.email.trim()
        val otp = _uiState.value.otpCode.trim()
        if (!FormValidators.isValidEmail(email)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a valid email address")
            return
        }
        if (otp.length != 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter the 6-digit OTP")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val res = apiService.verifyEmailOtp(VerifyOtpRequest(email = email, otp = otp))
                handleAuthResponse(res, onSuccess)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: ${e.localizedMessage}")
            }
        }
    }

    fun sendMobileOtp(activity: Activity, onSuccess: (role: String) -> Unit) {
        val rawPhone = _uiState.value.phone.trim()
        if (!FormValidators.isValidIndianPhone(rawPhone)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Enter a valid 10-digit Indian mobile number")
            return
        }
        val digits10 = rawPhone.filter { it.isDigit() }.takeLast(10)
        val e164Phone = "+91$digits10"

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithFirebaseCredential(credential, onSuccess)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Firebase SMS verification failed. Ensure Phone Auth & SHA-1 are enabled in Firebase."
                )
            }

            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    otpSent = true,
                    firebaseVerificationId = verificationId,
                    infoMessage = "SMS OTP sent to $e164Phone"
                )
                startResendTimer()
            }
        }

        val options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyMobileOtp(onSuccess: (role: String) -> Unit) {
        val verificationId = _uiState.value.firebaseVerificationId
        val otp = _uiState.value.otpCode.trim()
        if (verificationId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please request SMS OTP first")
            return
        }
        if (otp.length != 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter the 6-digit SMS OTP")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        val credential = PhoneAuthProvider.getCredential(verificationId, otp)
        signInWithFirebaseCredential(credential, onSuccess)
    }

    private fun signInWithFirebaseCredential(credential: PhoneAuthCredential, onSuccess: (role: String) -> Unit) {
        FirebaseAuth.getInstance().signInWithCredential(credential)
            .addOnCompleteListener { authTask ->
                if (authTask.isSuccessful) {
                    val firebaseUser = authTask.result?.user
                    if (firebaseUser == null) {
                        _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Firebase user missing")
                        return@addOnCompleteListener
                    }
                    firebaseUser.getIdToken(true).addOnCompleteListener { tokenTask ->
                        val idToken = tokenTask.result?.token
                        if (tokenTask.isSuccessful && !idToken.isNullOrBlank()) {
                            viewModelScope.launch {
                                try {
                                    val res = apiService.firebasePhoneLogin(FirebasePhoneLoginRequest(idToken = idToken))
                                    handleAuthResponse(res, onSuccess)
                                } catch (e: Exception) {
                                    _uiState.value = _uiState.value.copy(
                                        isLoading = false,
                                        errorMessage = "Server error: ${e.localizedMessage}"
                                    )
                                }
                            }
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = tokenTask.exception?.localizedMessage ?: "Failed to retrieve Firebase token"
                            )
                        }
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = authTask.exception?.localizedMessage ?: "Invalid SMS OTP code"
                    )
                }
            }
    }

    private suspend fun handleAuthResponse(
        response: retrofit2.Response<com.scet.garagex_application.data.remote.dto.AuthResponse>,
        onSuccess: (role: String) -> Unit
    ) {
        if (response.isSuccessful && response.body() != null) {
            val authBody = response.body()!!
            if (authBody.success && authBody.token != null && authBody.user != null) {
                val role = authBody.user.role
                tokenManager.saveAuthSession(
                    token = authBody.token,
                    role = role,
                    name = authBody.user.name
                )
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true, userRole = role)
                onSuccess(role)
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = authBody.message)
            }
        } else {
            val msg = extractError(response.errorBody()?.string(), "Login failed (${response.code()})")
            _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = msg)
        }
    }

    private fun extractError(rawBody: String?, fallback: String): String {
        return try {
            if (!rawBody.isNullOrEmpty()) JSONObject(rawBody).optString("message", fallback) else fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
