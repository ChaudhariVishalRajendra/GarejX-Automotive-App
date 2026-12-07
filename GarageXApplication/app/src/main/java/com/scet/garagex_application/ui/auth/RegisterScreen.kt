package com.scet.garagex_application.ui.auth

import android.app.Activity
import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.FirebasePhoneLoginRequest
import com.scet.garagex_application.data.remote.dto.RegisterRequest
import com.scet.garagex_application.data.remote.dto.SendOtpRequest
import com.scet.garagex_application.data.remote.dto.VerifyOtpRequest
import com.scet.garagex_application.ui.theme.*
import com.scet.garagex_application.ui.utils.FormValidators
import com.scet.garagex_application.ui.utils.findActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class RegisterMode { PASSWORD, EMAIL_OTP, MOBILE_OTP }

data class RegisterUiState(
    val registerMode: RegisterMode = RegisterMode.PASSWORD,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val otpCode: String = "",
    val otpSent: Boolean = false,
    val resendCooldownSec: Int = 0,
    val firebaseVerificationId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class RegisterViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenManager = TokenManager(application.applicationContext)
    private val apiService = RetrofitClient.getApiService(application.applicationContext)

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun setRegisterMode(mode: RegisterMode) {
        _uiState.value = _uiState.value.copy(
            registerMode = mode,
            otpCode = "",
            otpSent = false,
            firebaseVerificationId = null,
            errorMessage = null,
            infoMessage = null
        )
    }

    fun onNameChange(v: String) { _uiState.value = _uiState.value.copy(name = v, errorMessage = null) }
    fun onEmailChange(v: String) { _uiState.value = _uiState.value.copy(email = v, errorMessage = null, infoMessage = null) }
    fun onPhoneChange(v: String) {
        val filtered = v.filter { it.isDigit() || it == '+' }.take(13)
        _uiState.value = _uiState.value.copy(phone = filtered, errorMessage = null, infoMessage = null)
    }
    fun onPasswordChange(v: String) { _uiState.value = _uiState.value.copy(password = v, errorMessage = null) }
    fun onConfirmPasswordChange(v: String) { _uiState.value = _uiState.value.copy(confirmPassword = v, errorMessage = null) }
    fun onOtpChange(v: String) { _uiState.value = _uiState.value.copy(otpCode = v.filter { it.isDigit() }.take(6), errorMessage = null) }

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

    fun register(onSuccess: () -> Unit) {
        val s = _uiState.value
        val cleanName = s.name.trim()
        val cleanEmail = s.email.trim()
        val cleanPhone = s.phone.trim()

        if (cleanName.length < 2) {
            _uiState.value = s.copy(errorMessage = "Please enter your full name (at least 2 characters)")
            return
        }
        if (!FormValidators.isValidEmail(cleanEmail)) {
            _uiState.value = s.copy(errorMessage = "Please enter a valid email address")
            return
        }
        if (!FormValidators.isValidIndianPhone(cleanPhone)) {
            _uiState.value = s.copy(errorMessage = "Please enter a valid 10-digit Indian mobile number")
            return
        }
        if (s.password.isBlank() || s.password.trim().length < 6) {
            _uiState.value = s.copy(errorMessage = "Password must be at least 6 non-whitespace characters")
            return
        }
        if (s.password != s.confirmPassword) {
            _uiState.value = s.copy(errorMessage = "Password and Confirm Password do not match")
            return
        }

        _uiState.value = s.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                val res = apiService.register(
                    RegisterRequest(name = cleanName, email = cleanEmail, phone = cleanPhone, password = s.password)
                )
                handleAuthResponse(res, cleanName, onSuccess)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: Unable to connect to server")
            }
        }
    }

    fun sendRegisterEmailOtp() {
        val s = _uiState.value
        val cleanName = s.name.trim()
        val cleanEmail = s.email.trim()
        val cleanPhone = s.phone.trim()

        if (cleanName.length < 2) {
            _uiState.value = s.copy(errorMessage = "Please enter your full name (at least 2 characters)")
            return
        }
        if (!FormValidators.isValidEmail(cleanEmail)) {
            _uiState.value = s.copy(errorMessage = "Please enter a valid email address")
            return
        }
        if (!FormValidators.isValidIndianPhone(cleanPhone)) {
            _uiState.value = s.copy(errorMessage = "Please enter a valid 10-digit Indian mobile number")
            return
        }

        _uiState.value = s.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            try {
                val res = apiService.sendEmailOtp(SendOtpRequest(email = cleanEmail, purpose = "REGISTER"))
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        otpSent = true,
                        infoMessage = res.body()?.message ?: "6-digit OTP sent to $cleanEmail"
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

    fun verifyRegisterEmailOtp(onSuccess: () -> Unit) {
        val s = _uiState.value
        val cleanName = s.name.trim()
        val cleanEmail = s.email.trim()
        val cleanPhone = s.phone.trim()
        val otp = s.otpCode.trim()

        if (otp.length != 6) {
            _uiState.value = s.copy(errorMessage = "Please enter the 6-digit Email OTP")
            return
        }

        _uiState.value = s.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val res = apiService.verifyEmailOtp(
                    VerifyOtpRequest(email = cleanEmail, otp = otp, name = cleanName, phone = cleanPhone)
                )
                handleAuthResponse(res, cleanName, onSuccess)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Network error: ${e.localizedMessage}")
            }
        }
    }

    fun sendRegisterMobileOtp(activity: Activity, onSuccess: () -> Unit) {
        val s = _uiState.value
        val cleanName = s.name.trim()
        val rawPhone = s.phone.trim()

        if (cleanName.length < 2) {
            _uiState.value = s.copy(errorMessage = "Please enter your full name (at least 2 characters)")
            return
        }
        if (!FormValidators.isValidIndianPhone(rawPhone)) {
            _uiState.value = s.copy(errorMessage = "Enter a valid 10-digit Indian mobile number")
            return
        }

        val digits10 = rawPhone.filter { it.isDigit() }.takeLast(10)
        val e164Phone = "+91$digits10"

        _uiState.value = s.copy(isLoading = true, errorMessage = null, infoMessage = null)

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithFirebaseCredential(credential, cleanName, onSuccess)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Firebase SMS verification failed"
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

    fun verifyRegisterMobileOtp(onSuccess: () -> Unit) {
        val s = _uiState.value
        val verificationId = s.firebaseVerificationId
        val otp = s.otpCode.trim()
        val cleanName = s.name.trim()

        if (verificationId.isNullOrBlank()) {
            _uiState.value = s.copy(errorMessage = "Please request SMS OTP first")
            return
        }
        if (otp.length != 6) {
            _uiState.value = s.copy(errorMessage = "Please enter the 6-digit SMS OTP")
            return
        }

        _uiState.value = s.copy(isLoading = true, errorMessage = null)
        val credential = PhoneAuthProvider.getCredential(verificationId, otp)
        signInWithFirebaseCredential(credential, cleanName, onSuccess)
    }

    private fun signInWithFirebaseCredential(credential: PhoneAuthCredential, cleanName: String, onSuccess: () -> Unit) {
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
                                    val res = apiService.firebasePhoneLogin(
                                        FirebasePhoneLoginRequest(idToken = idToken, name = cleanName)
                                    )
                                    handleAuthResponse(res, cleanName, onSuccess)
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
                                errorMessage = tokenTask.exception?.localizedMessage ?: "Failed to verify Firebase token"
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
        res: retrofit2.Response<com.scet.garagex_application.data.remote.dto.AuthResponse>,
        fallbackName: String,
        onSuccess: () -> Unit
    ) {
        if (res.isSuccessful && res.body()?.token != null) {
            val body = res.body()!!
            tokenManager.saveAuthSession(
                token = body.token!!,
                role = body.user?.role ?: "USER",
                name = body.user?.name ?: fallbackName
            )
            _uiState.value = _uiState.value.copy(isLoading = false)
            onSuccess()
        } else {
            val errorMsg = extractError(res.errorBody()?.string(), "Registration failed")
            _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = errorMsg)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onNavigateBackToLogin: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    val viewModel: RegisterViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context.findActivity()
    val focusManager = LocalFocusManager.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedBorderColor = DeepBurgundyPrimary,
        focusedLabelColor = DeepBurgundyPrimary,
        unfocusedBorderColor = WarmCreamOutline,
        unfocusedLabelColor = TextSecondary,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        cursorColor = DeepBurgundyPrimary
    )

    Scaffold(
        containerColor = WarmCreamBackground,
        contentWindowInsets = WindowInsets.systemBars
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Create Account",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepBurgundyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Register with Password, Email OTP, or Mobile OTP",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = WarmCreamSurface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // 3-Way Registration Mode Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmCreamSurfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                RegisterMode.PASSWORD to "Password",
                                RegisterMode.EMAIL_OTP to "Email OTP",
                                RegisterMode.MOBILE_OTP to "Mobile OTP"
                            ).forEach { (mode, label) ->
                                val selected = uiState.registerMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) DeepBurgundyPrimary else Color.Transparent)
                                        .clickable { viewModel.setRegisterMode(mode) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) DeepBurgundyOnPrimary else TextPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (uiState.errorMessage != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = StatusErrorRed.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: "",
                                    color = StatusErrorRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (uiState.infoMessage != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = BadgeContainerGreen
                            ) {
                                Text(
                                    text = uiState.infoMessage ?: "",
                                    color = EmeraldBadgeGreen,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.name,
                            onValueChange = { viewModel.onNameChange(it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, "Name", tint = DeepBurgundyPrimary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors
                        )

                        if (uiState.registerMode != RegisterMode.MOBILE_OTP) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = uiState.email,
                                onValueChange = { viewModel.onEmailChange(it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Email Address") },
                                leadingIcon = { Icon(Icons.Default.Email, "Email", tint = DeepBurgundyPrimary) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = uiState.phone,
                            onValueChange = { viewModel.onPhoneChange(it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Phone Number (+91)") },
                            leadingIcon = { Icon(Icons.Default.Phone, "Phone", tint = DeepBurgundyPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors
                        )

                        when (uiState.registerMode) {
                            RegisterMode.PASSWORD -> {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = uiState.password,
                                    onValueChange = { viewModel.onPasswordChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Password (min 6 chars)") },
                                    leadingIcon = { Icon(Icons.Default.Lock, "Password", tint = DeepBurgundyPrimary) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = uiState.confirmPassword,
                                    onValueChange = { viewModel.onConfirmPasswordChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Confirm Password") },
                                    leadingIcon = { Icon(Icons.Default.Lock, "Confirm Password", tint = DeepBurgundyPrimary) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors
                                )

                                Spacer(modifier = Modifier.height(20.dp))
                                RegisterSubmitButton(
                                    label = "Create Account",
                                    isLoading = uiState.isLoading,
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.register(onRegisterSuccess)
                                    }
                                )
                            }

                            RegisterMode.EMAIL_OTP -> {
                                if (uiState.otpSent) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = uiState.otpCode,
                                        onValueChange = { viewModel.onOtpChange(it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("6-Digit Email OTP") },
                                        leadingIcon = { Icon(Icons.Default.Pin, "OTP", tint = DeepBurgundyPrimary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))
                                if (!uiState.otpSent) {
                                    RegisterSubmitButton(
                                        label = "Send Email OTP",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.sendRegisterEmailOtp()
                                        }
                                    )
                                } else {
                                    RegisterSubmitButton(
                                        label = "Verify & Create Account",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.verifyRegisterEmailOtp(onRegisterSuccess)
                                        }
                                    )
                                    TextButton(
                                        enabled = uiState.resendCooldownSec == 0 && !uiState.isLoading,
                                        onClick = { viewModel.sendRegisterEmailOtp() },
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text(
                                            text = if (uiState.resendCooldownSec > 0) "Resend OTP in ${uiState.resendCooldownSec}s" else "Resend Email OTP",
                                            color = DeepBurgundyPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            RegisterMode.MOBILE_OTP -> {
                                if (uiState.otpSent) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = uiState.otpCode,
                                        onValueChange = { viewModel.onOtpChange(it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("6-Digit SMS OTP") },
                                        leadingIcon = { Icon(Icons.Default.Pin, "OTP", tint = DeepBurgundyPrimary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = fieldColors
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))
                                if (!uiState.otpSent) {
                                    RegisterSubmitButton(
                                        label = "Send SMS OTP",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (activity != null) {
                                                viewModel.sendRegisterMobileOtp(activity, onRegisterSuccess)
                                            }
                                        }
                                    )
                                } else {
                                    RegisterSubmitButton(
                                        label = "Verify & Create Account",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.verifyRegisterMobileOtp(onRegisterSuccess)
                                        }
                                    )
                                    TextButton(
                                        enabled = uiState.resendCooldownSec == 0 && !uiState.isLoading && activity != null,
                                        onClick = {
                                            if (activity != null) viewModel.sendRegisterMobileOtp(activity, onRegisterSuccess)
                                        },
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text(
                                            text = if (uiState.resendCooldownSec > 0) "Resend SMS in ${uiState.resendCooldownSec}s" else "Resend SMS OTP",
                                            color = DeepBurgundyPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onNavigateBackToLogin) {
                    Text(
                        text = "Already have an account? Sign In",
                        color = DeepBurgundyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RegisterSubmitButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepBurgundyPrimary,
            contentColor = DeepBurgundyOnPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = DeepBurgundyOnPrimary
            )
        } else {
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}
