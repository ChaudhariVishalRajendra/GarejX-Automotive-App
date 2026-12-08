package com.scet.garagex_application.ui.mechanic

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import com.scet.garagex_application.ui.theme.TextPrimary
import com.scet.garagex_application.ui.utils.FormValidators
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import com.scet.garagex_application.data.remote.dto.InspectionItemDto
import com.scet.garagex_application.ui.appointments.BookingChatSheet
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.BillItemDto
import com.scet.garagex_application.ui.appointments.AppointmentStatusBadge
import com.scet.garagex_application.ui.components.LicensePlateBadge
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.notifications.NotificationBellButton
import com.scet.garagex_application.ui.notifications.NotificationSyncScheduler
import com.scet.garagex_application.ui.notifications.NotificationsModalSheet
import kotlinx.coroutines.delay
import com.scet.garagex_application.ui.theme.DeepBurgundy
import com.scet.garagex_application.ui.theme.MutedSageGrey
import com.scet.garagex_application.ui.theme.StatusCompleted
import com.scet.garagex_application.ui.theme.StatusInProgress
import com.scet.garagex_application.ui.theme.StatusPending
import com.scet.garagex_application.ui.theme.WarmCreamBeige

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MechanicHomeScreen(
    viewModel: MechanicViewModel,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val tokenManager = remember { TokenManager(context.applicationContext) }

    var showCompleteDialog by remember { mutableStateOf<AppointmentDto?>(null) }
    var showRejectDialog by remember { mutableStateOf<AppointmentDto?>(null) }
    var showHandoverDialog by remember { mutableStateOf<AppointmentDto?>(null) }
    var showChecklistDialog by remember { mutableStateOf<AppointmentDto?>(null) }
    var chatJob by remember { mutableStateOf<AppointmentDto?>(null) }
    var showBillDialog by remember { mutableStateOf<AppointmentDto?>(null) }
    var unreadNotificationsCount by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(lifecycleOwner) {
        viewModel.loadWorkshopData(context)
        GarejXNotificationHelper.ensureChannel(context)
        if (tokenManager.getNotificationsEnabledSync()) {
            NotificationSyncScheduler.schedule(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !GarejXNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                unreadNotificationsCount = GarejXNotificationHelper.syncAndNotify(context)
                delay(20_000L)
            }
        }
    }

    LaunchedEffect(uiState.actionSuccessMessage) {
        uiState.actionSuccessMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Workshop Bay",
                            fontWeight = FontWeight.Bold,
                            color = WarmCreamBeige
                        )
                        val ratingSuffix = if (uiState.stats.reviewCount > 0) " • ${uiState.stats.averageRating}★ (${uiState.stats.reviewCount})" else ""
                        Text(
                            text = "Technician Console$ratingSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmCreamBeige.copy(alpha = 0.8f)
                        )
                    }
                },
                actions = {
                    NotificationBellButton(
                        unreadCount = unreadNotificationsCount,
                        tint = WarmCreamBeige,
                        onClick = { showNotificationsSheet = true }
                    )
                    IconButton(onClick = { viewModel.loadWorkshopData(context) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = WarmCreamBeige
                        )
                    }
                    IconButton(onClick = onLogoutClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
                            tint = WarmCreamBeige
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
        if (uiState.isLoading) {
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

                if (uiState.errorMessage != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: "Unable to fetch workshop jobs",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.loadWorkshopData(context) }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Workshop Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepBurgundy
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = "Pending",
                            count = uiState.stats.pending,
                            icon = Icons.Default.HourglassTop,
                            color = StatusPending,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Assigned",
                            count = uiState.stats.assigned,
                            icon = Icons.Default.Assignment,
                            color = Color(0xFF1976D2),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = "In Progress",
                            count = uiState.stats.inProgress,
                            icon = Icons.Default.Build,
                            color = StatusInProgress,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Completed",
                            count = uiState.stats.completed + uiState.stats.handedOver,
                            icon = Icons.Default.CheckCircle,
                            color = StatusCompleted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "My Assigned Vehicle Bay Queue (${uiState.jobs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepBurgundy
                    )
                }

                if (uiState.jobs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No active repair jobs assigned to you right now.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(uiState.jobs, key = { it.getEffectiveId() }) { job ->
                        MechanicJobItemCard(
                            job = job,
                            onAcceptJob = { viewModel.acceptJob(context, job.getEffectiveId()) },
                            onOpenRejectDialog = { showRejectDialog = job },
                            onStartJob = { viewModel.startServicing(context, job.getEffectiveId()) },
                            onOpenChecklistDialog = { showChecklistDialog = job },
                            onOpenChat = { chatJob = job },
                            onOpenFinishDialog = { showCompleteDialog = job },
                            onOpenBillDialog = { showBillDialog = job },
                            onOpenHandoverDialog = { showHandoverDialog = job }
                        )
                    }
                }
            }
        }
    }

    showCompleteDialog?.let { job ->
        CompleteJobDialog(
            job = job,
            onDismiss = { showCompleteDialog = null },
            onConfirm = { notes, cost ->
                viewModel.completeServicing(context, job.getEffectiveId(), notes, cost)
                showCompleteDialog = null
            }
        )
    }

    showRejectDialog?.let { job ->
        RejectJobDialog(
            job = job,
            onDismiss = { showRejectDialog = null },
            onConfirm = { reason ->
                viewModel.rejectJob(context, job.getEffectiveId(), reason)
                showRejectDialog = null
            }
        )
    }

    showHandoverDialog?.let { job ->
        AlertDialog(
            onDismissRequest = { showHandoverDialog = null },
            title = { Text("Confirm Car Handover") },
            text = {
                Text(
                    "Confirm that ${job.vehicle?.brand ?: "car"} (${job.vehicle?.vehicleNumber ?: ""}) has been handed over to ${job.customer?.name ?: "the customer"}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.handOverVehicle(context, job.getEffectiveId())
                        showHandoverDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusCompleted,
                        contentColor = Color.White
                    )
                ) {
                    Text("Yes, Hand Over", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHandoverDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    showChecklistDialog?.let { job ->
        InspectionChecklistDialog(
            job = job,
            onDismiss = { showChecklistDialog = null },
            onSave = { checklist ->
                viewModel.saveInspectionChecklist(context, job.getEffectiveId(), checklist)
                showChecklistDialog = null
            }
        )
    }

    chatJob?.let { job ->
        BookingChatSheet(
            appointmentId = job.getEffectiveId(),
            currentUserRole = "MECHANIC",
            partnerTitle = job.customer?.name ?: "Customer",
            onDismiss = { chatJob = null }
        )
    }

    showBillDialog?.let { job ->
        InBayBillDialog(
            job = job,
            onDismiss = { showBillDialog = null },
            onConfirm = { items, tax, discount ->
                viewModel.createInBayBill(context, job.getEffectiveId(), items, tax, discount) {
                    showBillDialog = null
                    Toast.makeText(context, "Bill created!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showNotificationsSheet) {
        NotificationsModalSheet(
            onDismiss = { showNotificationsSheet = false },
            onUnreadCountChanged = { unreadNotificationsCount = it }
        )
    }
}

@Composable
fun StatMetricCard(
    title: String,
    count: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageGrey,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = DeepBurgundy
            )
        }
    }
}

private fun isAppointmentScheduledForToday(isoDate: String?): Boolean {
    if (isoDate.isNullOrBlank()) return false
    return try {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ist }
        val todayStr = dayFmt.format(Date())
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(isoDate)
        }.getOrNull()
        val apptDayStr = if (parsed != null) dayFmt.format(parsed) else isoDate.take(10)
        apptDayStr == todayStr
    } catch (_: Exception) {
        false
    }
}

@Composable
fun MechanicJobItemCard(
    job: AppointmentDto,
    onAcceptJob: () -> Unit,
    onOpenRejectDialog: () -> Unit,
    onStartJob: () -> Unit,
    onOpenChecklistDialog: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onOpenFinishDialog: () -> Unit,
    onOpenBillDialog: () -> Unit,
    onOpenHandoverDialog: () -> Unit
) {
    val context = LocalContext.current

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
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
                Text(
                    text = "${job.vehicle?.brand ?: "Car"} ${job.vehicle?.model ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepBurgundy
                )
                AppointmentStatusBadge(status = job.getEffectiveStatus())
            }

            Spacer(modifier = Modifier.height(8.dp))

            job.vehicle?.vehicleNumber?.let { plate ->
                LicensePlateBadge(vehicleNumber = plate)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customer: ${job.customer?.name ?: "Customer"}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenChat, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat Customer",
                            tint = DeepBurgundy
                        )
                    }
                    if (!job.customer?.phone.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${job.customer.phone}"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call Customer",
                                tint = DeepBurgundy
                            )
                        }
                    }
                }
            }

            if (!job.problemDescription.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reported: ${job.problemDescription}",
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Service: ${job.service?.name ?: "Car Service"} • Date: ${job.appointmentDate?.take(10) ?: "N/A"} (${job.timeSlot ?: "09:00 AM - 11:00 AM"})",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageGrey
            )

            Spacer(modifier = Modifier.height(14.dp))

            when (job.getEffectiveStatus()) {
                "ASSIGNED" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenRejectDialog,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reject", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onAcceptJob,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusCompleted,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Accept", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                "ACCEPTED" -> {
                    val isToday = isAppointmentScheduledForToday(job.appointmentDate)
                    Button(
                        onClick = onStartJob,
                        enabled = isToday,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepBurgundy,
                            contentColor = WarmCreamBeige
                        )
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Servicing in Bay", fontWeight = FontWeight.Bold)
                    }
                    if (!isToday) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Scheduled for ${job.appointmentDate?.take(10) ?: "future date"} — work starts on appointment date.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                "REJECTED" -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Declined${if (!job.mechanicNotes.isNullOrBlank()) ": ${job.mechanicNotes}" else ""}",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                "IN_PROGRESS" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenChecklistDialog,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Checklist, contentDescription = null, tint = DeepBurgundy)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Digital Inspection Checklist", color = DeepBurgundy, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenFinishDialog,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusCompleted,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Repairs Completed", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                "COMPLETED" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenBillDialog,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Receipt, contentDescription = null, tint = DeepBurgundy)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Itemized Bill", color = DeepBurgundy, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenHandoverDialog,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusCompleted,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Car Handed Over", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                "HANDED_OVER" -> {
                    Surface(
                        color = StatusCompleted.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusCompleted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Car Handed Over to Customer",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusCompleted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InspectionChecklistDialog(
    job: AppointmentDto,
    onDismiss: () -> Unit,
    onSave: (List<InspectionItemDto>) -> Unit
) {
    val defaultItems = remember(job.getEffectiveId()) {
        val existing = job.inspectionChecklist.orEmpty()
        if (existing.isNotEmpty()) existing
        else listOf(
            "Engine Oil & Filter",
            "Brake Pads & Fluid",
            "Battery Health",
            "Tyres & Wheel Alignment",
            "AC Cooling",
            "Lights & Wipers"
        ).map { InspectionItemDto(item = it, status = "GOOD") }
    }
    val statuses = remember { mutableStateMapOf<String, String>().apply {
        defaultItems.forEach { put(it.item, it.status) }
    } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vehicle Inspection Checklist") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(defaultItems.size) { idx ->
                    val name = defaultItems[idx].item
                    val cur = statuses[name] ?: "GOOD"
                    Column {
                        Text(name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DeepBurgundy)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("GOOD" to "Good", "FAIR" to "Fair", "NEEDS_ATTENTION" to "Replace").forEach { (code, label) ->
                                FilterChip(
                                    selected = cur == code,
                                    onClick = { statuses[name] = code },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepBurgundy,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = defaultItems.map {
                        InspectionItemDto(item = it.item, status = statuses[it.item] ?: "GOOD")
                    }
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundy)
            ) {
                Text("Save Report", color = WarmCreamBeige)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RejectJobDialog(
    job: AppointmentDto,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reject Service Request") },
        text = {
            Column {
                Text(
                    text = "Share a reason for declining ${job.vehicle?.brand ?: "car"} (${job.vehicle?.vehicleNumber ?: ""}).",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text("Reason (Optional)") },
                    placeholder = { Text("e.g. Bay full on selected slot") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = DeepBurgundy,
                        cursorColor = DeepBurgundy
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                )
            ) {
                Text("Reject Job", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CompleteJobDialog(
    job: AppointmentDto,
    onDismiss: () -> Unit,
    onConfirm: (notes: String, cost: Double) -> Unit
) {
    var notes by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("${job.estimatedCost?.toInt() ?: 2000}") }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete Service Bay Job") },
        text = {
            Column {
                Text(
                    text = "Enter repair notes and final cost for ${job.vehicle?.brand} ${job.vehicle?.model}.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it; formError = null },
                    label = { Text("Mechanic Diagnostic Notes") },
                    placeholder = { Text("e.g. Changed oil, replaced front brake pads") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundy,
                        cursorColor = DeepBurgundy
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = costText,
                    onValueChange = {
                        costText = FormValidators.filterDecimalInput(it)
                        formError = null
                    },
                    label = { Text("Final Labor & Parts Cost (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundy,
                        cursorColor = DeepBurgundy
                    )
                )

                if (formError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = formError ?: "", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanNotes = notes.trim()
                    val cost = costText.trim().toDoubleOrNull()
                    if (cleanNotes.length < 3) {
                        formError = "Please enter diagnostic notes (at least 3 characters)."
                        return@Button
                    }
                    if (cost == null || cost <= 0.0) {
                        formError = "Please enter a valid final cost greater than ₹0."
                        return@Button
                    }
                    onConfirm(cleanNotes, cost)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundy)
            ) {
                Text("Submit & Complete", color = WarmCreamBeige)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSageGrey)
            }
        }
    )
}

@Composable
fun InBayBillDialog(
    job: AppointmentDto,
    onDismiss: () -> Unit,
    onConfirm: (items: List<BillItemDto>, tax: Double, discount: Double) -> Unit
) {
    var itemName by remember { mutableStateOf("Engine Oil 5W30") }
    var itemQty by remember { mutableStateOf("1") }
    var itemPrice by remember { mutableStateOf("1500") }
    var laborPrice by remember { mutableStateOf("500") }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate Customer Invoice") },
        text = {
            Column {
                Text(
                    text = "Add primary spare parts and labor for ${job.vehicle?.vehicleNumber}.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                    focusedBorderColor = DeepBurgundy,
                    cursorColor = DeepBurgundy
                )

                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it; formError = null },
                    label = { Text("Primary Spare Part") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemQty,
                        onValueChange = {
                            itemQty = it.filter { c -> c.isDigit() }.take(4)
                            formError = null
                        },
                        label = { Text("Qty") },
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = itemPrice,
                        onValueChange = {
                            itemPrice = FormValidators.filterDecimalInput(it)
                            formError = null
                        },
                        label = { Text("Part Price (₹)") },
                        modifier = Modifier.weight(1.5f),
                        colors = fieldColors
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = laborPrice,
                    onValueChange = {
                        laborPrice = FormValidators.filterDecimalInput(it)
                        formError = null
                    },
                    label = { Text("Labor Charges (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )

                if (formError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = formError ?: "", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = itemName.trim()
                    val pQty = itemQty.trim().toIntOrNull()
                    val pPrice = itemPrice.trim().toDoubleOrNull()
                    val lPrice = laborPrice.trim().toDoubleOrNull()

                    if (cleanName.isEmpty()) {
                        formError = "Please enter the spare part or service item name."
                        return@Button
                    }
                    if (pQty == null || pQty < 1) {
                        formError = "Quantity must be at least 1."
                        return@Button
                    }
                    if (pPrice == null || pPrice < 0.0) {
                        formError = "Enter a valid spare part price (₹0 or more)."
                        return@Button
                    }
                    if (lPrice == null || lPrice < 0.0) {
                        formError = "Enter valid labor charges (₹0 or more)."
                        return@Button
                    }
                    val subtotal = (pQty * pPrice) + lPrice
                    if (subtotal <= 0.0) {
                        formError = "Total bill amount must be greater than ₹0."
                        return@Button
                    }

                    val tax = 100.0
                    val discount = if (subtotal + tax > 50.0) 50.0 else 0.0

                    val items = listOf(
                        BillItemDto(name = cleanName, quantity = pQty, price = pPrice),
                        BillItemDto(name = "Workshop Labor & Inspection", quantity = 1, price = lPrice)
                    )
                    onConfirm(items, tax, discount)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundy)
            ) {
                Text("Generate Bill", color = WarmCreamBeige)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSageGrey)
            }
        }
    )
}
