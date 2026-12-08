package com.scet.garagex_application.ui.vehicles

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.data.remote.dto.VehicleDto
import com.scet.garagex_application.ui.components.LicensePlateBadge
import com.scet.garagex_application.ui.components.drawLazyVerticalScrollbar
import com.scet.garagex_application.ui.components.drawVerticalScrollbar
import com.scet.garagex_application.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    viewModel: VehicleViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddVehicle: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var reminderTarget by remember { mutableStateOf<VehicleDto?>(null) }
    val listState = rememberLazyListState()

    val isFabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "My Vehicles",
                        color = DeepBurgundyPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = DeepBurgundyPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadVehicles() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = DeepBurgundyPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarmCreamSurface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddVehicle,
                expanded = isFabExpanded,
                icon = { Icon(Icons.Default.Add, contentDescription = "Add") },
                text = { Text("Add Vehicle", fontWeight = FontWeight.SemiBold) },
                containerColor = DeepBurgundyPrimary,
                contentColor = DeepBurgundyOnPrimary
            )
        },
        containerColor = WarmCreamBackground,
        contentWindowInsets = WindowInsets.systemBars
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DeepBurgundyPrimary)
                    }
                }

                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.errorMessage ?: "Failed to load",
                                color = StatusErrorRed,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.loadVehicles() },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                            ) {
                                Text("Try Again")
                            }
                        }
                    }
                }

                uiState.vehicles.isEmpty() -> {

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = "No vehicles",
                                modifier = Modifier.size(64.dp),
                                tint = MutedSageSecondary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Vehicles Registered",
                                style = MaterialTheme.typography.headlineMedium,
                                color = DeepBurgundyPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Add your car or motorcycle to quickly book services and track repairs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onNavigateToAddVehicle,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                            ) {
                                Text("Register First Vehicle")
                            }
                        }
                    }
                }

                else -> {

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawLazyVerticalScrollbar(listState),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(uiState.vehicles, key = { it.getEffectiveId() }) { vehicle ->
                            val isActive = uiState.activeVehicleId == vehicle.getEffectiveId()
                            VehicleCardItem(
                                vehicle = vehicle,
                                isActive = isActive,
                                onSetActive = { viewModel.setActiveVehicle(vehicle.getEffectiveId()) },
                                onOpenReminders = { reminderTarget = vehicle },
                                onDelete = { viewModel.deleteVehicle(vehicle.getEffectiveId()) }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.isAddDialogVisible) {
            AddVehicleDialog(
                uiState = uiState,
                viewModel = viewModel,
                onDismiss = { viewModel.closeAddDialog() }
            )
        }

        reminderTarget?.let { targetVehicle ->
            VehicleRemindersDialog(
                vehicle = targetVehicle,
                onDismiss = { reminderTarget = null },
                onSave = { ins, puc, svc ->
                    viewModel.updateVehicleReminders(
                        vehicleId = targetVehicle.getEffectiveId(),
                        insuranceDate = ins,
                        pucDate = puc,
                        nextServiceDate = svc
                    ) {
                        reminderTarget = null
                        Toast.makeText(context, "Reminders saved!", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

@Composable
fun VehicleCardItem(
    vehicle: VehicleDto,
    isActive: Boolean = false,
    onSetActive: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onDelete: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = WarmCreamSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(
            if (isActive) DeepBurgundyPrimary else WarmCreamOutline
        ))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                LicensePlateBadge(vehicleNumber = vehicle.vehicleNumber)

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Vehicle",
                        tint = StatusErrorRed.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "${vehicle.brand} ${vehicle.model}",
                style = MaterialTheme.typography.titleLarge,
                color = DeepBurgundyPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MutedSageContainer
                ) {
                    Text(
                        text = vehicle.fuelType,
                        color = MutedSageOnContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (vehicle.manufacturingYear != null && vehicle.manufacturingYear > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarmCreamSurfaceVariant
                    ) {
                        Text(
                            text = "Year ${vehicle.manufacturingYear}",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (vehicle.kilometers != null && vehicle.kilometers > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarmCreamSurfaceVariant
                    ) {
                        Text(
                            text = "${vehicle.kilometers} km",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!vehicle.insuranceExpiryDate.isNullOrBlank() ||
                !vehicle.pucExpiryDate.isNullOrBlank() ||
                !vehicle.nextServiceDate.isNullOrBlank()
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                val parts = buildList {
                    vehicle.insuranceExpiryDate?.take(10)?.let { add("Ins: $it") }
                    vehicle.pucExpiryDate?.take(10)?.let { add("PUC: $it") }
                    vehicle.nextServiceDate?.take(10)?.let { add("Svc: $it") }
                }
                Text(
                    text = parts.joinToString(" • "),
                    fontSize = 11.sp,
                    color = DeepBurgundyPrimary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeepBurgundyPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active",
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ACTIVE VEHICLE",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onSetActive,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepBurgundyPrimary)
                    ) {
                        Text(text = "Set as Active", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                TextButton(onClick = onOpenReminders) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Reminders",
                        tint = DeepBurgundyPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reminders", fontSize = 12.sp, color = DeepBurgundyPrimary)
                }
            }
        }
    }
}

@Composable
fun VehicleRemindersDialog(
    vehicle: VehicleDto,
    onDismiss: () -> Unit,
    onSave: (ins: String?, puc: String?, nextSvc: String?) -> Unit
) {
    var insuranceDate by remember { mutableStateOf(vehicle.insuranceExpiryDate?.take(10) ?: "") }
    var pucDate by remember { mutableStateOf(vehicle.pucExpiryDate?.take(10) ?: "") }
    var nextServiceDate by remember { mutableStateOf(vehicle.nextServiceDate?.take(10) ?: "") }
    var formError by remember { mutableStateOf<String?>(null) }

    fun isValidDateOrEmpty(value: String): Boolean {
        val v = value.trim()
        return v.isEmpty() || Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(v)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Car Reminders (${vehicle.vehicleNumber})",
                color = DeepBurgundyPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set YYYY-MM-DD dates for automatic phone alerts 7 days before expiry.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = insuranceDate,
                    onValueChange = { insuranceDate = it.take(10); formError = null },
                    label = { Text("Insurance Expiry (YYYY-MM-DD)") },
                    placeholder = { Text("2026-12-31") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pucDate,
                    onValueChange = { pucDate = it.take(10); formError = null },
                    label = { Text("PUC Expiry (YYYY-MM-DD)") },
                    placeholder = { Text("2026-12-20") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextServiceDate,
                    onValueChange = { nextServiceDate = it.take(10); formError = null },
                    label = { Text("Next Service Due (YYYY-MM-DD)") },
                    placeholder = { Text("2027-03-15") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (formError != null) {
                    Text(formError ?: "", color = StatusErrorRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isValidDateOrEmpty(insuranceDate) ||
                        !isValidDateOrEmpty(pucDate) ||
                        !isValidDateOrEmpty(nextServiceDate)
                    ) {
                        formError = "Please use YYYY-MM-DD format (e.g. 2026-12-31)"
                        return@Button
                    }
                    onSave(
                        insuranceDate.trim().ifBlank { null },
                        pucDate.trim().ifBlank { null },
                        nextServiceDate.trim().ifBlank { null }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
            ) {
                Text("Save Reminders")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        containerColor = WarmCreamSurface
    )
}

@Composable
fun AddVehicleDialog(
    uiState: VehicleUiState,
    viewModel: VehicleViewModel,
    onDismiss: () -> Unit
) {
    val fuelTypes = listOf("PETROL", "DIESEL", "CNG", "ELECTRIC", "HYBRID")
    val dialogScrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add New Vehicle",
                color = DeepBurgundyPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .drawVerticalScrollbar(dialogScrollState)
                    .verticalScroll(dialogScrollState)
                    .padding(end = 8.dp)
            ) {
                if (uiState.formError != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = StatusErrorRed.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = uiState.formError,
                            color = StatusErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.newPlate,
                    onValueChange = { viewModel.onPlateChange(it) },
                    label = { Text("Registration Plate") },
                    placeholder = { Text("MH12AB1234", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundyPrimary,
                        unfocusedBorderColor = WarmCreamOutline,
                        cursorColor = DeepBurgundyPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.newBrand,
                    onValueChange = { viewModel.onBrandChange(it) },
                    label = { Text("Brand / Make") },
                    placeholder = { Text("e.g. Maruti Suzuki, Hyundai, Tata", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundyPrimary,
                        unfocusedBorderColor = WarmCreamOutline,
                        cursorColor = DeepBurgundyPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.newModel,
                    onValueChange = { viewModel.onModelChange(it) },
                    label = { Text("Model") },
                    placeholder = { Text("e.g. Swift, Nexon, Creta", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundyPrimary,
                        unfocusedBorderColor = WarmCreamOutline,
                        cursorColor = DeepBurgundyPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Fuel Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(fuelTypes) { type ->
                        val isSelected = uiState.newFuelType == type
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) DeepBurgundyPrimary else WarmCreamSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.onFuelTypeChange(type) }
                        ) {
                            Text(
                                text = type,
                                color = if (isSelected) DeepBurgundyOnPrimary else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.newYear,
                        onValueChange = { viewModel.onYearChange(it) },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                            unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                            focusedBorderColor = DeepBurgundyPrimary,
                            unfocusedBorderColor = WarmCreamOutline,
                            cursorColor = DeepBurgundyPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = uiState.newKm,
                        onValueChange = { viewModel.onKmChange(it) },
                        label = { Text("Odometer (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                            unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                            focusedBorderColor = DeepBurgundyPrimary,
                            unfocusedBorderColor = WarmCreamOutline,
                            cursorColor = DeepBurgundyPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.submitNewVehicle() },
                enabled = !uiState.isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepBurgundyOnPrimary)
                } else {
                    Text("Save Vehicle")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = WarmCreamSurface
    )
}
