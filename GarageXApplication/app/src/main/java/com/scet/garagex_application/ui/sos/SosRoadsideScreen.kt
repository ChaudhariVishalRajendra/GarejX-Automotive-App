package com.scet.garagex_application.ui.sos

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.CreateSosRequest
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.theme.*
import com.scet.garagex_application.ui.utils.FormValidators
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SosRoadsideScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedIssue by remember { mutableStateOf("TOWING") }
    var userPhone by remember { mutableStateOf("9876543210") }
    var notes by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf(21.1702) }
    var longitude by remember { mutableStateOf(72.8311) }
    var detectedLocationLabel by remember { mutableStateOf("Detecting GPS location...") }
    var isDispatched by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    @SuppressLint("MissingPermission")
    fun captureGpsLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            detectedLocationLabel = "Location permission denied (using fallback city GPS)"
            return
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
        if (loc != null) {
            latitude = loc.latitude
            longitude = loc.longitude
            val addr = runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
                    ?.firstOrNull()?.getAddressLine(0)
            }.getOrNull()
            detectedLocationLabel = addr ?: String.format(Locale.US, "GPS %.4f, %.4f", loc.latitude, loc.longitude)
        } else {
            detectedLocationLabel = String.format(Locale.US, "GPS unavailable (%.4f, %.4f)", latitude, longitude)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        captureGpsLocation()
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            captureGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "24/7 Emergency SOS",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepBurgundyPrimary
                )
            )
        },
        containerColor = WarmCreamBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmCreamSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(if (LocalDarkTheme.current) Color(0xFF3E181B) else Color(0xFFFFEBEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Emergency,
                            contentDescription = "SOS",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Roadside Breakdown Assistance",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Average response time: 20-30 minutes",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Select Breakdown Issue",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SosIssueTile(
                    title = "Towing Service",
                    icon = Icons.Default.RvHookup,
                    isSelected = selectedIssue == "TOWING",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedIssue = "TOWING" }
                )
                SosIssueTile(
                    title = "Flat Tyre",
                    icon = Icons.Default.TireRepair,
                    isSelected = selectedIssue == "FLAT_TYRE",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedIssue = "FLAT_TYRE" }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SosIssueTile(
                    title = "Jumpstart",
                    icon = Icons.Default.BatteryChargingFull,
                    isSelected = selectedIssue == "BATTERY_JUMPSTART",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedIssue = "BATTERY_JUMPSTART" }
                )
                SosIssueTile(
                    title = "Emergency Fuel",
                    icon = Icons.Default.LocalGasStation,
                    isSelected = selectedIssue == "EMERGENCY_FUEL",
                    modifier = Modifier.weight(1f),
                    onClick = { selectedIssue = "EMERGENCY_FUEL" }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = userPhone,
                onValueChange = {
                    userPhone = it.filter { c -> c.isDigit() || c == '+' }.take(13)
                    errorMessage = null
                },
                label = { Text("Emergency Contact Number") },
                placeholder = { Text("e.g. 9876543210", color = TextSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                isError = errorMessage != null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = WarmCreamSurface,
                    unfocusedContainerColor = WarmCreamSurface,
                    focusedBorderColor = DeepBurgundyPrimary,
                    unfocusedBorderColor = WarmCreamOutline,
                    cursorColor = DeepBurgundyPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500); errorMessage = null },
                label = { Text("Landmark / Car Problem Details (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = WarmCreamSurface,
                    unfocusedContainerColor = WarmCreamSurface,
                    focusedBorderColor = DeepBurgundyPrimary,
                    unfocusedBorderColor = WarmCreamOutline,
                    cursorColor = DeepBurgundyPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = WarmCreamSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "GPS",
                            tint = DeepBurgundyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = detectedLocationLabel,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            maxLines = 2
                        )
                    }
                    TextButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) captureGpsLocation()
                            else locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    ) {
                        Text("Refresh GPS", fontSize = 11.sp, color = DeepBurgundyPrimary)
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isDispatched) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = BadgeContainerGreen)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "✓ Towing Van Dispatched!",
                            fontWeight = FontWeight.Bold,
                            color = EmeraldBadgeGreen,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Technician Assigned: Ramesh (GJ-05-9988)\nExpected arrival: 18 mins",
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
            } else {
                Button(
                    onClick = {
                        val cleanPhone = userPhone.trim()
                        if (!FormValidators.isValidIndianPhone(cleanPhone)) {
                            errorMessage = "Please enter a valid 10-digit Indian phone number."
                            return@Button
                        }
                        coroutineScope.launch {
                            try {
                                isSubmitting = true
                                errorMessage = null
                                val res = RetrofitClient.apiService.createSos(
                                    CreateSosRequest(
                                        phone = cleanPhone,
                                        latitude = latitude,
                                        longitude = longitude,
                                        locationName = detectedLocationLabel.take(180),
                                        issueType = selectedIssue,
                                        notes = notes.trim()
                                    )
                                )
                                if (res.isSuccessful) {
                                    isDispatched = true
                                    GarejXNotificationHelper.syncAndNotify(context)
                                } else {
                                    val msg = try {
                                        val s = res.errorBody()?.string()
                                        if (!s.isNullOrEmpty()) JSONObject(s).optString("message", "Unable to dispatch SOS")
                                        else "Unable to dispatch SOS"
                                    } catch (_: Exception) {
                                        "Unable to dispatch SOS"
                                    }
                                    errorMessage = msg
                                }
                            } catch (e: Exception) {
                                errorMessage = "Network error: Unable to reach emergency dispatch server."
                            } finally {
                                isSubmitting = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    enabled = !isSubmitting
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = "DISPATCH EMERGENCY ASSISTANCE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SosIssueTile(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(84.dp)
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFFD32F2F) else WarmCreamOutline,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                if (LocalDarkTheme.current) Color(0xFF3E181B) else Color(0xFFFFEBEE)
            } else WarmCreamSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) Color(0xFFD32F2F) else DeepBurgundyPrimary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color(0xFFD32F2F) else TextPrimary
            )
        }
    }
}
