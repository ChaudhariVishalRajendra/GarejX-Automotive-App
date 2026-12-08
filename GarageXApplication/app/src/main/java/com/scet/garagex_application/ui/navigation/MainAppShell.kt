package com.scet.garagex_application.ui.navigation

import com.scet.garagex_application.ui.theme.WarmCreamSurface
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.ui.account.AccountScreen
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.notifications.NotificationSyncScheduler
import com.scet.garagex_application.ui.notifications.NotificationsModalSheet
import com.scet.garagex_application.ui.sos.SosRoadsideScreen
import com.scet.garagex_application.ui.superapp.SuperAppHomeScreen
import com.scet.garagex_application.ui.theme.DeepBurgundyPrimary
import com.scet.garagex_application.ui.theme.TextSecondary
import com.scet.garagex_application.ui.theme.WarmCreamBackground
import kotlinx.coroutines.delay

enum class SuperAppTab(val title: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    HELP("Help", Icons.Default.HelpOutline),
    STORE("GoStore", Icons.Default.Storefront),
    SOS("SOS", Icons.Default.Emergency),
    ACCOUNT("Account", Icons.Default.Person)
}

@Composable
fun MainAppShell(
    initialTab: SuperAppTab = SuperAppTab.HOME,
    onNavigateToSelectBrand: () -> Unit,
    onNavigateToBooking: (String) -> Unit,
    onNavigateToDirectPayment: (String) -> Unit = { onNavigateToBooking(it) },
    onNavigateToOrders: () -> Unit,
    onNavigateToBills: () -> Unit = {},
    onNavigateToVehicles: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokenManager = remember { TokenManager(context.applicationContext) }
    var currentTab by remember { mutableStateOf(initialTab) }
    var unreadNotificationsCount by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(lifecycleOwner) {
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

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = WarmCreamSurface,
                contentColor = DeepBurgundyPrimary
            ) {
                SuperAppTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = if (isSelected) DeepBurgundyPrimary else TextSecondary
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) DeepBurgundyPrimary else TextSecondary
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = DeepBurgundyPrimary.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        },
        containerColor = WarmCreamBackground
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                SuperAppTab.HOME -> {
                    SuperAppHomeScreen(
                        onNavigateToSelectBrand = onNavigateToSelectBrand,
                        onNavigateToBooking = onNavigateToBooking,
                        onNavigateToDirectPayment = onNavigateToDirectPayment,
                        onNavigateToSos = { currentTab = SuperAppTab.SOS },
                        onNavigateToVehicles = onNavigateToVehicles,
                        unreadNotificationsCount = unreadNotificationsCount,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onLogout = onLogout
                    )
                }
                SuperAppTab.HELP -> {
                    HelpScreen()
                }
                SuperAppTab.STORE -> {
                    GoStoreScreen()
                }
                SuperAppTab.SOS -> {
                    SosRoadsideScreen(
                        onNavigateBack = { currentTab = SuperAppTab.HOME }
                    )
                }
                SuperAppTab.ACCOUNT -> {
                    AccountScreen(
                        onNavigateToOrders = onNavigateToOrders,
                        onNavigateToBills = onNavigateToBills,
                        onNavigateToVehicles = onNavigateToVehicles,
                        onNavigateToHelp = { currentTab = SuperAppTab.HELP },
                        onLogout = onLogout
                    )
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsModalSheet(
            onDismiss = { showNotificationsSheet = false },
            onUnreadCountChanged = { unreadNotificationsCount = it }
        )
    }
}
