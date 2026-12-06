package com.scet.garagex_application.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.ui.theme.*
import com.scet.garagex_application.ui.utils.findActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: (role: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val activity = context.findActivity()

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
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepBurgundyPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "GX",
                        color = DeepBurgundyOnPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "GarejX Workshop",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepBurgundyPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Sign in with Password, Email OTP, or Mobile OTP",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = WarmCreamSurface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // --- 3-Way Login Mode Selector ---
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmCreamSurfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                LoginMode.PASSWORD to "Password",
                                LoginMode.EMAIL_OTP to "Email OTP",
                                LoginMode.MOBILE_OTP to "Mobile OTP"
                            ).forEach { (mode, label) ->
                                val selected = uiState.loginMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) DeepBurgundyPrimary else Color.Transparent)
                                        .clickable { viewModel.setLoginMode(mode) }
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

                        Spacer(modifier = Modifier.height(18.dp))

                        if (uiState.errorMessage != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = StatusErrorRed.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: "",
                                    color = StatusErrorRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (uiState.infoMessage != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = BadgeContainerGreen
                            ) {
                                Text(
                                    text = uiState.infoMessage ?: "",
                                    color = EmeraldBadgeGreen,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        when (uiState.loginMode) {
                            LoginMode.PASSWORD -> {
                                OutlinedTextField(
                                    value = uiState.email,
                                    onValueChange = { viewModel.onEmailChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Email Address") },
                                    placeholder = { Text("customer@garejx.com", color = TextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Default.Email, "Email", tint = DeepBurgundyPrimary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next,
                                        autoCorrectEnabled = false
                                    ),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    colors = fieldColors
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = uiState.password,
                                    onValueChange = { viewModel.onPasswordChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Password") },
                                    leadingIcon = { Icon(Icons.Default.Lock, "Lock", tint = DeepBurgundyPrimary) },
                                    trailingIcon = {
                                        IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                                            Icon(
                                                imageVector = if (uiState.isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle Password",
                                                tint = DeepBurgundyPrimary
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    visualTransformation = if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                        autoCorrectEnabled = false
                                    ),
                                    keyboardActions = KeyboardActions(onDone = {
                                        focusManager.clearFocus()
                                        viewModel.performLogin(onLoginSuccess)
                                    }),
                                    colors = fieldColors
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                PrimaryLoginButton(
                                    label = "Sign In",
                                    isLoading = uiState.isLoading,
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.performLogin(onLoginSuccess)
                                    }
                                )
                            }

                            LoginMode.EMAIL_OTP -> {
                                OutlinedTextField(
                                    value = uiState.email,
                                    onValueChange = { viewModel.onEmailChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Registered Email Address") },
                                    placeholder = { Text("customer@garejx.com", color = TextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Default.Email, "Email", tint = DeepBurgundyPrimary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
                                    colors = fieldColors
                                )

                                if (uiState.otpSent) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OutlinedTextField(
                                        value = uiState.otpCode,
                                        onValueChange = { viewModel.onOtpChange(it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("6-Digit Email OTP") },
                                        leadingIcon = { Icon(Icons.Default.Pin, "OTP", tint = DeepBurgundyPrimary) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = fieldColors
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                if (!uiState.otpSent) {
                                    PrimaryLoginButton(
                                        label = "Send Email OTP",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.sendEmailOtp()
                                        }
                                    )
                                } else {
                                    PrimaryLoginButton(
                                        label = "Verify & Sign In",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.verifyEmailOtp(onLoginSuccess)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        enabled = uiState.resendCooldownSec == 0 && !uiState.isLoading,
                                        onClick = { viewModel.sendEmailOtp() }
                                    ) {
                                        Text(
                                            text = if (uiState.resendCooldownSec > 0) "Resend OTP in ${uiState.resendCooldownSec}s" else "Resend Email OTP",
                                            color = DeepBurgundyPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            LoginMode.MOBILE_OTP -> {
                                OutlinedTextField(
                                    value = uiState.phone,
                                    onValueChange = { viewModel.onPhoneChange(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Mobile Number (+91)") },
                                    placeholder = { Text("9876543210", color = TextSecondary.copy(alpha = 0.5f)) },
                                    leadingIcon = { Icon(Icons.Default.Phone, "Phone", tint = DeepBurgundyPrimary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = fieldColors
                                )

                                if (uiState.otpSent) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OutlinedTextField(
                                        value = uiState.otpCode,
                                        onValueChange = { viewModel.onOtpChange(it) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("6-Digit SMS OTP") },
                                        leadingIcon = { Icon(Icons.Default.Pin, "OTP", tint = DeepBurgundyPrimary) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = fieldColors
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                if (!uiState.otpSent) {
                                    PrimaryLoginButton(
                                        label = "Send SMS OTP",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (activity != null) {
                                                viewModel.sendMobileOtp(activity, onLoginSuccess)
                                            }
                                        }
                                    )
                                } else {
                                    PrimaryLoginButton(
                                        label = "Verify SMS OTP",
                                        isLoading = uiState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.verifyMobileOtp(onLoginSuccess)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        enabled = uiState.resendCooldownSec == 0 && !uiState.isLoading && activity != null,
                                        onClick = { if (activity != null) viewModel.sendMobileOtp(activity, onLoginSuccess) }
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

                Spacer(modifier = Modifier.height(22.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Don't have an account?", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    TextButton(onClick = onNavigateToRegister) {
                        Text(
                            text = "Register",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = DeepBurgundyPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryLoginButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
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
                color = DeepBurgundyOnPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
