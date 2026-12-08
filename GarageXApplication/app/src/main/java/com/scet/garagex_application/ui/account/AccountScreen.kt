package com.scet.garagex_application.ui.account

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.ApplyPartnerRequest
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderRequest
import com.scet.garagex_application.data.remote.dto.UserDto
import com.scet.garagex_application.data.remote.dto.VerifyPaymentRequest
import com.scet.garagex_application.data.remote.dto.WalletResponse
import com.scet.garagex_application.ui.components.drawVerticalScrollbar
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.notifications.NotificationSyncScheduler
import com.scet.garagex_application.ui.theme.*
import com.scet.garagex_application.ui.utils.FormValidators
import com.scet.garagex_application.ui.utils.RazorpayPaymentBridge
import com.scet.garagex_application.ui.utils.findActivity
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    onNavigateToOrders: () -> Unit,
    onNavigateToBills: () -> Unit = {},
    onNavigateToVehicles: () -> Unit,
    onNavigateToHelp: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tokenManager = remember { TokenManager(context.applicationContext) }

    var userProfile by remember { mutableStateOf<UserDto?>(null) }
    var orderCount by remember { mutableIntStateOf(0) }
    var vehicleCount by remember { mutableIntStateOf(0) }
    var walletData by remember { mutableStateOf(WalletResponse(success = true, balance = 1500.0)) }
    val notificationsEnabled by tokenManager.isNotificationsEnabled().collectAsState(initial = true)
    val darkModeEnabled by tokenManager.isDarkMode().collectAsState(initial = false)
    var isLoading by remember { mutableStateOf(true) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showPreferencesSheet by remember { mutableStateOf(false) }
    var showReferSheet by remember { mutableStateOf(false) }
    var showPartnerDialog by remember { mutableStateOf(false) }
    var showWalletLedger by remember { mutableStateOf(false) }
    var showWalletTopupDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    fun loadAccountData() {
        coroutineScope.launch {
            try {
                isLoading = true

                val profileRes = RetrofitClient.apiService.getProfile()
                if (profileRes.isSuccessful && profileRes.body()?.user != null) {
                    userProfile = profileRes.body()!!.user
                }

                val apptRes = RetrofitClient.apiService.getAppointments()
                if (apptRes.isSuccessful && apptRes.body()?.appointments != null) {
                    orderCount = apptRes.body()!!.appointments.size
                }

                val vehRes = RetrofitClient.apiService.getVehicles()
                if (vehRes.isSuccessful && vehRes.body()?.vehicles != null) {
                    vehicleCount = vehRes.body()!!.vehicles.size
                }

                val walletRes = RetrofitClient.apiService.getWallet()
                if (walletRes.isSuccessful && walletRes.body()?.success == true) {
                    walletData = walletRes.body()!!
                }
            } catch (e: Exception) {

            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadAccountData()
    }

    val scrollState = rememberScrollState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = WarmCreamBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .drawVerticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {

            val displayName = userProfile?.name?.ifBlank { "Customer" } ?: "Customer"
            val rawPhone = userProfile?.phone?.ifBlank { "9313611641" } ?: "9313611641"
            val formattedPhone = if (rawPhone.startsWith("+91")) rawPhone else "+91 $rawPhone"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, $displayName",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepBurgundyPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🇮🇳", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formattedPhone,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        if (userProfile?.email != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "• ${userProfile?.email}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                CircularActionItem(
                    icon = Icons.Default.Inventory2,
                    label = "Order History",
                    badge = if (orderCount > 0) orderCount.toString() else null,
                    onClick = onNavigateToOrders
                )
                CircularActionItem(
                    icon = Icons.Default.DirectionsCar,
                    label = "My Vehicles",
                    badge = if (vehicleCount > 0) vehicleCount.toString() else null,
                    onClick = onNavigateToVehicles
                )
                CircularActionItem(
                    icon = Icons.Default.Headphones,
                    label = "Help & Support",
                    onClick = onNavigateToHelp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            val currentBalance = userProfile?.walletBalance ?: walletData.balance
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showWalletLedger = true },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(GarejXGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "GarejX Money",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "₹ ${currentBalance.toInt()}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DeepBurgundyPrimary,
                            modifier = Modifier.clickable { showWalletTopupDialog = true }
                        ) {
                            Text(
                                text = "+ Add Money",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Details",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val isMember = userProfile?.isClubMember == true
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Toast.makeText(
                            context,
                            if (isMember) "You are an active Miles Club Member!" else "Miles Club offers 15% off all repairs and priority bay booking.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DeepBurgundyPrimary
                        ) {
                            Text(
                                text = "Miles",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isMember) "Miles Club Member (Save ₹19,900 Annually)" else "Save ₹19,900 Annually With GarejX Club",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                    if (isMember) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFF8E1)
                        ) {
                            Text(
                                text = "MEMBER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF57F17),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Details",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    val profileBadge = if (!userProfile?.name.isNullOrBlank() && !userProfile?.phone.isNullOrBlank()) "Verified" else "Incomplete"
                    val profileBadgeColor = if (profileBadge == "Verified") EmeraldBadgeGreen else Color(0xFFD32F2F)
                    val profileBadgeBg = if (profileBadge == "Verified") BadgeContainerGreen else Color(0xFFFFEBEE)

                    AccountListItem(
                        icon = Icons.Default.Person,
                        title = "Profile",
                        trailingBadge = profileBadge,
                        badgeColor = profileBadgeColor,
                        badgeBg = profileBadgeBg,
                        onClick = { showProfileSheet = true }
                    )
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    AccountListItem(
                        icon = Icons.Default.Tune,
                        title = "Set Preferences",
                        onClick = { showPreferencesSheet = true }
                    )
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    AccountListItem(
                        icon = Icons.Default.CardGiftcard,
                        title = "Refer and Earn",
                        trailingBadge = "₹500 Bonus",
                        badgeColor = EmeraldBadgeGreen,
                        badgeBg = BadgeContainerGreen,
                        onClick = { showReferSheet = true }
                    )
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    AccountListItem(
                        icon = Icons.Default.ReceiptLong,
                        title = "Invoices & Bills",
                        onClick = onNavigateToBills
                    )
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    AccountListItem(
                        icon = Icons.Default.Handshake,
                        title = "Register as Partner",
                        onClick = { showPartnerDialog = true }
                    )
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = DeepBurgundyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "App Notifications",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                coroutineScope.launch {
                                    tokenManager.setNotificationsEnabled(enabled)
                                    if (enabled) {
                                        NotificationSyncScheduler.schedule(context)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !GarejXNotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        Toast.makeText(context, "App notifications enabled", Toast.LENGTH_SHORT).show()
                                    } else {
                                        NotificationSyncScheduler.cancel(context)
                                        Toast.makeText(context, "App notifications turned off", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepBurgundyPrimary
                            )
                        )
                    }
                    HorizontalDivider(color = WarmCreamSurfaceVariant, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = DeepBurgundyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Dark Mode",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                        Switch(
                            checked = darkModeEnabled,
                            onCheckedChange = { enabled ->
                                coroutineScope.launch {
                                    tokenManager.setDarkMode(enabled)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepBurgundyPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = Color.White
                )
            ) {
                Icon(imageVector = Icons.Default.Logout, contentDescription = "Logout")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Out from GarejX",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    if (showProfileSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(DeepBurgundyPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = userProfile?.name?.split(" ")?.mapNotNull { it.firstOrNull() }?.take(2)?.joinToString("") ?: "GX"
                        Text(
                            text = initials.uppercase(),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = userProfile?.name?.ifBlank { "GarejX Customer" } ?: "GarejX Customer",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Account Role: ${userProfile?.role ?: "Customer"}",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = WarmCreamSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))

                ProfileInfoRow(label = "Email Address", value = userProfile?.email ?: "Not set")
                ProfileInfoRow(label = "Phone Number", value = userProfile?.phone ?: "Not set")
                ProfileInfoRow(label = "Location / Address", value = userProfile?.address?.ifBlank { "Surat, Gujarat, India" } ?: "Surat, Gujarat, India")
                ProfileInfoRow(label = "Miles Membership", value = if (userProfile?.isClubMember == true) "Active (Annual)" else "Standard Member")
                ProfileInfoRow(label = "My Vehicles", value = "$vehicleCount Registered")
                ProfileInfoRow(label = "Total Bookings", value = "$orderCount Completed/Active")

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { showProfileSheet = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                ) {
                    Text("Close Profile")
                }
            }
        }
    }

    if (showPreferencesSheet) {
        var preferredFuel by remember { mutableStateOf("PETROL") }
        var whatsappUpdates by remember { mutableStateOf(true) }
        var speedBayPriority by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showPreferencesSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Service Preferences",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Customize your workshop and booking defaults",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("Default Fuel Type", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("PETROL", "DIESEL", "CNG", "EV").forEach { fuel ->
                        FilterChip(
                            selected = preferredFuel == fuel,
                            onClick = { preferredFuel = fuel },
                            label = { Text(fuel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepBurgundyPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("WhatsApp Job Card Updates", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Get photo proofs directly on WhatsApp", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(checked = whatsappUpdates, onCheckedChange = { whatsappUpdates = it })
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Express Bay Priority", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Fast-track under 90 minutes", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(checked = speedBayPriority, onCheckedChange = { speedBayPriority = it })
                }

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        showPreferencesSheet = false
                        Toast.makeText(context, "Preferences saved successfully!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                ) {
                    Text("Save Preferences")
                }
            }
        }
    }

    if (showReferSheet) {
        val referralCode = userProfile?.referralCode?.takeIf { it.isNotBlank() }
            ?: ("GX-" + (userProfile?.getEffectiveId()?.takeLast(5)?.uppercase() ?: "PRO1"))
        ModalBottomSheet(
            onDismissRequest = { showReferSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(BadgeContainerGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = EmeraldBadgeGreen,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Refer Friends, Earn ₹500",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Give your friends ₹500 off their first car service, and you'll get ₹500 GarejX Money when they complete it!",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmCreamBackground,
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DeepBurgundyPrimary))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = referralCode,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepBurgundyPrimary,
                            letterSpacing = 2.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Hey! Use my referral code $referralCode on GarejX to get ₹500 off your first premium car service: https://garejx.com/app"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Referral Code"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Code with Friends")
                }
            }
        }
    }

    if (showPartnerDialog) {
        PartnerOnboardingDialog(
            initialName = userProfile?.name ?: "",
            initialPhone = userProfile?.phone ?: "",
            onDismiss = { showPartnerDialog = false }
        )
    }

    if (showWalletLedger) {
        ModalBottomSheet(
            onDismissRequest = { showWalletLedger = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "GarejX Money Ledger",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Current Balance: ₹ ${(userProfile?.walletBalance ?: walletData.balance).toInt()}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepBurgundyPrimary
                    )
                    Button(
                        onClick = {
                            showWalletLedger = false
                            showWalletTopupDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("+ Add Money", fontSize = 12.sp, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (walletData.transactions.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = WarmCreamBackground)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Welcome Bonus Credits",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Account activation promo",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "+ ₹ 1500",
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldBadgeGreen
                            )
                        }
                    }
                } else {
                    walletData.transactions.forEach { txn ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = WarmCreamBackground)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = txn.description,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = txn.type,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = "+ ₹ ${txn.amount.toInt()}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldBadgeGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out from GarejX?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to end your active session?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        coroutineScope.launch {
                            tokenManager.clearSession()
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showWalletTopupDialog) {
        WalletTopupDialog(
            userEmail = userProfile?.email,
            userPhone = userProfile?.phone,
            onDismiss = { showWalletTopupDialog = false },
            onTopupSuccess = { newBalanceMsg ->
                showWalletTopupDialog = false
                Toast.makeText(context, newBalanceMsg, Toast.LENGTH_LONG).show()
                loadAccountData()
            }
        )
    }
}

@Composable
fun WalletTopupDialog(
    userEmail: String?,
    userPhone: String?,
    onDismiss: () -> Unit,
    onTopupSuccess: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("500") }
    var isProcessing by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Add Money to GarejX Wallet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Top up safely via Razorpay (UPI, Cards, NetBanking).",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("500", "1000", "2000", "5000").forEach { preset ->
                        val selected = amountText == preset
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) DeepBurgundyPrimary else WarmCreamSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { amountText = preset; formError = null }
                        ) {
                            Text(
                                text = "₹$preset",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else TextPrimary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() }.take(5); formError = null },
                    label = { Text("Amount (₹1 - ₹50,000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = DeepBurgundyPrimary,
                        cursorColor = DeepBurgundyPrimary
                    )
                )
                if (formError != null) {
                    Text(text = formError ?: "", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary),
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    if (amt == null || amt < 1.0 || amt > 50000.0) {
                        formError = "Enter an amount between ₹1 and ₹50,000."
                        return@Button
                    }
                    if (activity == null) {
                        formError = "Unable to launch checkout window."
                        return@Button
                    }
                    scope.launch {
                        isProcessing = true
                        formError = null
                        try {
                            val res = RetrofitClient.apiService.createPaymentOrder(
                                CreatePaymentOrderRequest(purpose = "WALLET", amount = amt)
                            )
                            if (res.isSuccessful && res.body()?.success == true) {
                                val order = res.body()!!
                                RazorpayPaymentBridge.startCheckout(
                                    activity = activity,
                                    keyId = order.keyId.orEmpty(),
                                    orderId = order.orderId.orEmpty(),
                                    amountInPaise = order.amount,
                                    description = "GarejX Money Wallet Top-up",
                                    email = userEmail,
                                    phone = userPhone,
                                    onSuccess = { rzpOrderId, rzpPaymentId, rzpSig ->
                                        scope.launch {
                                            try {
                                                val vRes = RetrofitClient.apiService.verifyPayment(
                                                    VerifyPaymentRequest(
                                                        razorpayOrderId = rzpOrderId,
                                                        razorpayPaymentId = rzpPaymentId,
                                                        razorpaySignature = rzpSig,
                                                        paymentId = order.paymentId
                                                    )
                                                )
                                                if (vRes.isSuccessful && vRes.body()?.success == true) {
                                                    isProcessing = false
                                                    GarejXNotificationHelper.syncAndNotify(context)
                                                    onTopupSuccess("₹${amt.toInt()} added to GarejX Wallet!")
                                                } else {
                                                    isProcessing = false
                                                    formError = "Verification failed."
                                                }
                                            } catch (e: Exception) {
                                                isProcessing = false
                                                formError = e.localizedMessage ?: "Verification error"
                                            }
                                        }
                                    },
                                    onError = { err ->
                                        isProcessing = false
                                        formError = err
                                    }
                                )
                            } else {
                                isProcessing = false
                                val err = try {
                                    val s = res.errorBody()?.string()
                                    if (!s.isNullOrEmpty()) JSONObject(s).optString("message", "Unable to start top-up") else "Unable to start top-up"
                                } catch (_: Exception) {
                                    "Unable to start top-up"
                                }
                                formError = err
                            }
                        } catch (e: Exception) {
                            isProcessing = false
                            formError = e.localizedMessage ?: "Network error"
                        }
                    }
                }
            ) {
                Text(if (isProcessing) "Processing..." else "Pay via Razorpay", color = Color.White)
            }
        },
        dismissButton = {
            if (!isProcessing) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = TextSecondary)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    }
}

@Composable
fun CircularActionItem(
    icon: ImageVector,
    label: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(DeepBurgundyContainer.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = DeepBurgundyPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD32F2F)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
    }
}

@Composable
fun AccountListItem(
    icon: ImageVector,
    title: String,
    trailingBadge: String? = null,
    badgeColor: Color = Color(0xFFD32F2F),
    badgeBg: Color = Color(0xFFFFEBEE),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DeepBurgundyPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailingBadge != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = trailingBadge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun PartnerOnboardingDialog(
    initialName: String = "",
    initialPhone: String = "",
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var workshopName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var isSubmitted by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register as Garage Partner", fontWeight = FontWeight.Bold) },
        text = {
            if (isSubmitted) {
                Text(
                    text = "Application Submitted! Our partner relationship manager will call you within 24 hours.",
                    color = EmeraldBadgeGreen,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
                        focusedBorderColor = DeepBurgundyPrimary,
                        unfocusedBorderColor = WarmCreamOutline,
                        cursorColor = DeepBurgundyPrimary
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; formError = null },
                        label = { Text("Owner / Mechanic Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { c -> c.isDigit() || c == '+' }.take(13)
                            formError = null
                        },
                        label = { Text("Contact Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = workshopName,
                        onValueChange = { workshopName = it; formError = null },
                        label = { Text("Garage / Workshop Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it; formError = null },
                        label = { Text("City / Area") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors
                    )
                    if (formError != null) {
                        Text(
                            text = formError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isSubmitted) {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanPhone = phone.trim()
                        val cleanWorkshop = workshopName.trim()
                        val cleanCity = city.trim()

                        when {
                            cleanName.length < 2 -> formError = "Please enter owner/mechanic name (at least 2 chars)."
                            !FormValidators.isValidIndianPhone(cleanPhone) -> formError = "Enter a valid 10-digit Indian phone number."
                            cleanWorkshop.length < 2 -> formError = "Please enter garage/workshop name."
                            cleanCity.length < 2 -> formError = "Please enter city/area."
                            else -> {
                                coroutineScope.launch {
                                    isSubmitting = true
                                    formError = null
                                    try {
                                        val res = RetrofitClient.apiService.applyPartner(
                                            ApplyPartnerRequest(
                                                fullName = cleanName,
                                                phone = cleanPhone,
                                                workshopName = cleanWorkshop,
                                                city = cleanCity
                                            )
                                        )
                                        if (res.isSuccessful) {
                                            isSubmitted = true
                                        } else {
                                            val err = try {
                                                val s = res.errorBody()?.string()
                                                if (!s.isNullOrEmpty()) JSONObject(s).optString("message", "Unable to submit application")
                                                else "Unable to submit application"
                                            } catch (_: Exception) {
                                                "Unable to submit application"
                                            }
                                            formError = err
                                        }
                                    } catch (e: Exception) {
                                        formError = "Network error: Unable to submit application."
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                ) {
                    Text(if (isSubmitting) "Submitting..." else "Submit Application")
                }
            } else {
                Button(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (!isSubmitted) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
