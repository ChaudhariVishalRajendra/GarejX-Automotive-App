package com.scet.garagex_application.ui.appointments

import com.scet.garagex_application.ui.theme.WarmCreamSurface
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.ui.components.LicensePlateBadge
import com.scet.garagex_application.ui.theme.DeepBurgundy
import com.scet.garagex_application.ui.theme.MutedSageGrey
import com.scet.garagex_application.ui.theme.StatusCompleted
import com.scet.garagex_application.ui.theme.StatusInProgress
import com.scet.garagex_application.ui.theme.WarmCreamBeige

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentDetailScreen(
    appointmentId: String,
    viewModel: AppointmentsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    var showCancelDialog by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var selectedRating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

    LaunchedEffect(appointmentId, lifecycleOwner) {
        viewModel.loadAppointmentDetail(context, appointmentId, silent = false)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(20_000L)
                viewModel.loadAppointmentDetail(context, appointmentId, silent = true)
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }

    val appt = uiState.currentDetail

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Booking Details",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadAppointmentDetail(context, appointmentId) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Progress",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepBurgundy
                )
            )
        },
        containerColor = WarmCreamBeige
    ) { innerPadding ->
        if (uiState.isDetailLoading || appt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DeepBurgundy)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${appt.vehicle?.brand} ${appt.vehicle?.model}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepBurgundy
                                )
                                AppointmentStatusBadge(status = appt.getEffectiveStatus())
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            appt.vehicle?.vehicleNumber?.let { plate ->
                                LicensePlateBadge(vehicleNumber = plate)
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Package: ${appt.service?.name ?: "Custom Service"}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Schedule: ${appt.appointmentDate?.take(10) ?: ""} (${appt.timeSlot ?: "09:00 AM - 11:00 AM"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageGrey
                            )
                            if (appt.estimatedCost != null) {
                                Text(
                                    text = "Estimated: ₹${appt.estimatedCost.toInt()}${if (!appt.couponCode.isNullOrBlank()) " (Coupon ${appt.couponCode} applied)" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DeepBurgundy,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Live Workshop Status",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepBurgundy
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            VerticalStatusStepper(currentStatus = appt.getEffectiveStatus())
                        }
                    }
                }

                if (appt.mechanic != null) {
                    item {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MutedSageGrey.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = DeepBurgundy
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Assigned Mechanic",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSageGrey
                                        )
                                        Text(
                                            text = appt.mechanic.name ?: "Technician",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepBurgundy
                                        )
                                        if (!appt.mechanic.phone.isNullOrBlank()) {
                                            Text(
                                                text = "Contact: ${appt.mechanic.phone}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = DeepBurgundy
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(onClick = { showChatSheet = true }) {
                                        Icon(
                                            imageVector = Icons.Default.Chat,
                                            contentDescription = "Chat with Mechanic",
                                            tint = DeepBurgundy
                                        )
                                    }
                                    if (!appt.mechanic.phone.isNullOrBlank()) {
                                        Button(
                                            onClick = {
                                                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                                    data = Uri.parse("tel:${appt.mechanic.phone}")
                                                }
                                                context.startActivity(dialIntent)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DeepBurgundy,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = "Call",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Call")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!appt.inspectionChecklist.isNullOrEmpty()) {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Digital Car Inspection Report",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepBurgundy
                                )
                                appt.inspectionChecklist.forEach { chk ->
                                    val statusColor = when (chk.status) {
                                        "GOOD" -> StatusCompleted
                                        "FAIR" -> StatusInProgress
                                        else -> MaterialTheme.colorScheme.error
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(chk.item, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Surface(
                                            color = statusColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = chk.status.replace("_", " "),
                                                color = statusColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!appt.mechanicNotes.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Mechanic Inspection Notes:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepBurgundy
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = appt.mechanicNotes,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                val status = appt.getEffectiveStatus()
                val canCancel = appt.mechanic == null && (status == "PENDING" || status == "CONFIRMED")
                if (canCancel) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Cancel, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cancel Appointment")
                        }
                    }
                } else if (status == "HANDED_OVER") {
                    item {
                        Surface(
                            color = StatusCompleted.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusCompleted
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Car Handed Over to Customer",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusCompleted
                                    )
                                    Text(
                                        text = "Delivered${if (!appt.handedOverAt.isNullOrBlank()) " on ${appt.handedOverAt.take(10)}" else ""}. Thank you for servicing with GarejX!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                } else if (status == "ASSIGNED" || status == "ACCEPTED" || status == "IN_PROGRESS") {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Mechanic is assigned — cancellation is no longer available.",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageGrey
                            )
                        }
                    }
                }

                if (status == "COMPLETED" || status == "HANDED_OVER") {
                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (appt.rating != null) "Your Service Rating" else "Rate Your Service Experience",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepBurgundy
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (appt.rating != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        repeat(5) { i ->
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (i < appt.rating) Color(0xFFFFB300) else MutedSageGrey.copy(alpha = 0.4f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("${appt.rating}/5", fontWeight = FontWeight.Bold, color = DeepBurgundy)
                                    }
                                    if (!appt.reviewComment.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(appt.reviewComment, style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        (1..5).forEach { star ->
                                            IconButton(onClick = { selectedRating = star }) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = "$star star",
                                                    tint = if (star <= selectedRating) Color(0xFFFFB300) else MutedSageGrey.copy(alpha = 0.4f)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = reviewText,
                                        onValueChange = { reviewText = it.take(400) },
                                        label = { Text("Share feedback (optional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = WarmCreamSurface,
                                            unfocusedContainerColor = WarmCreamSurface
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { viewModel.submitReview(context, appointmentId, selectedRating, reviewText) },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundy)
                                    ) {
                                        Text("Submit Review", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChatSheet && appt != null) {
        BookingChatSheet(
            appointmentId = appointmentId,
            currentUserRole = "USER",
            partnerTitle = appt.mechanic?.name ?: "Mechanic",
            onDismiss = { showChatSheet = false }
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Appointment?") },
            text = { Text("Are you sure you want to cancel this service appointment?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelAppointment(context, appointmentId) {
                            onNavigateBack()
                        }
                    }
                ) {
                    Text("Yes, Cancel", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep Appointment")
                }
            }
        )
    }
}

@Composable
fun VerticalStatusStepper(currentStatus: String) {
    val steps = listOf(
        "PENDING" to "Booking Placed",
        "CONFIRMED" to "Confirmed by Garage",
        "ASSIGNED" to "Mechanic Assigned",
        "ACCEPTED" to "Accepted by Mechanic",
        "IN_PROGRESS" to "Vehicle Under Repair in Bay",
        "COMPLETED" to "Repairs Completed / Ready for Pickup",
        "HANDED_OVER" to "Car Handed Over to Customer"
    )

    val currentStepIndex = when (currentStatus) {
        "PENDING" -> 0
        "CONFIRMED" -> 1
        "ASSIGNED" -> 2
        "ACCEPTED" -> 3
        "IN_PROGRESS" -> 4
        "COMPLETED" -> 5
        "HANDED_OVER" -> 6
        "CANCELLED", "REJECTED" -> -1
        else -> 0
    }

    if (currentStatus == "CANCELLED" || currentStatus == "REJECTED") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Red),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (currentStatus == "REJECTED") {
                    "Service request was rejected by the assigned mechanic."
                } else {
                    "Appointment has been cancelled."
                },
                color = Color.Red,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }

    Column {
        steps.forEachIndexed { index, (stepKey, stepTitle) ->
            val isDone = index < currentStepIndex
            val isCurrent = index == currentStepIndex

            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDone -> StatusCompleted
                                    isCurrent -> StatusInProgress
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (index < steps.size - 1) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(32.dp)
                                .background(
                                    if (index < currentStepIndex) StatusCompleted else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isCurrent -> DeepBurgundy
                            isDone -> MaterialTheme.colorScheme.onSurface
                            else -> MutedSageGrey
                        }
                    )
                    if (isCurrent) {
                        Text(
                            text = "Currently in progress",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusInProgress,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
