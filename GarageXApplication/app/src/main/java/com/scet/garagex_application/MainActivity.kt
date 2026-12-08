package com.scet.garagex_application

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.scet.garagex_application.ui.appointments.AppointmentDetailScreen
import com.scet.garagex_application.ui.appointments.AppointmentsScreen
import com.scet.garagex_application.ui.appointments.AppointmentsViewModel
import com.scet.garagex_application.ui.auth.LoginScreen
import com.scet.garagex_application.ui.auth.LoginViewModel
import com.scet.garagex_application.ui.auth.RegisterScreen
import com.scet.garagex_application.ui.bills.BillDetailScreen
import com.scet.garagex_application.ui.bills.BillsScreen
import com.scet.garagex_application.ui.bills.BillsViewModel
import com.scet.garagex_application.ui.booking.BookingViewModel
import com.scet.garagex_application.ui.booking.BookingWizardScreen
import com.scet.garagex_application.ui.home.CustomerHomeScreen
import com.scet.garagex_application.ui.mechanic.MechanicHomeScreen
import com.scet.garagex_application.ui.mechanic.MechanicViewModel
import com.scet.garagex_application.ui.services.ServicesScreen
import com.scet.garagex_application.ui.services.ServicesViewModel
import com.scet.garagex_application.ui.splash.SplashScreen
import com.scet.garagex_application.ui.theme.GarejXTheme
import com.scet.garagex_application.ui.vehicles.VehicleViewModel
import com.scet.garagex_application.ui.vehicles.VehiclesScreen

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.ui.navigation.MainAppShell
import com.scet.garagex_application.ui.catalog.SelectBrandScreen
import com.scet.garagex_application.ui.catalog.SelectModelBottomSheet
import com.scet.garagex_application.ui.catalog.VehicleSpecsScreen
import com.scet.garagex_application.ui.sos.SosRoadsideScreen
import com.scet.garagex_application.data.remote.dto.BrandDto
import com.scet.garagex_application.data.remote.dto.VehicleModelDto

import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.notifications.NotificationSyncScheduler
import com.scet.garagex_application.ui.utils.RazorpayPaymentBridge

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        com.scet.garagex_application.data.remote.RetrofitClient.initialize(applicationContext)
        GarejXNotificationHelper.ensureChannel(applicationContext)
        Checkout.preload(applicationContext)

        enableEdgeToEdge()

        setContent {
            val tokenManager = remember { TokenManager(applicationContext) }
            val isDarkMode by tokenManager.isDarkMode().collectAsState(initial = false)
            GarejXTheme(darkTheme = isDarkMode) {
                GarejXAppNavigation()
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.handlePaymentSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.handlePaymentError(code, response)
    }
}

@Composable
fun GarejXAppNavigation() {
    val navController = rememberNavController()

    var selectedBrand by remember { mutableStateOf<BrandDto?>(null) }
    var selectedModel by remember { mutableStateOf<VehicleModelDto?>(null) }
    var showModelBottomSheet by remember { mutableStateOf(false) }

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {

        composable("splash") {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("splash") { inclusive = true }
                    }
                },
                onNavigateToCustomerHome = {
                    navController.navigate("customer_home") {
                        popUpTo("splash") { inclusive = true }
                    }
                },
                onNavigateToMechanicHome = {
                    navController.navigate("mechanic_home") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            val loginViewModel: LoginViewModel = viewModel()
            LoginScreen(
                viewModel = loginViewModel,
                onNavigateToRegister = {
                    navController.navigate("register")
                },
                onLoginSuccess = { role ->
                    NotificationSyncScheduler.schedule(navController.context)
                    val destination = if (role == "MECHANIC") "mechanic_home" else "customer_home"
                    navController.navigate(destination) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                onNavigateBackToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    NotificationSyncScheduler.schedule(navController.context)
                    navController.navigate("customer_home") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("customer_home") {
            MainAppShell(
                onNavigateToSelectBrand = {
                    navController.navigate("select_brand")
                },
                onNavigateToBooking = { catCode ->
                    navController.navigate("booking?category=$catCode")
                },
                onNavigateToDirectPayment = { catCode ->
                    navController.navigate("booking?category=$catCode&directPayment=true")
                },
                onNavigateToOrders = {
                    navController.navigate("appointments")
                },
                onNavigateToBills = {
                    navController.navigate("bills")
                },
                onNavigateToVehicles = {
                    navController.navigate("vehicles")
                },
                onLogout = {
                    NotificationSyncScheduler.cancel(navController.context)
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("select_brand") {
            SelectBrandScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onBrandSelected = { brand ->
                    selectedBrand = brand
                    showModelBottomSheet = true
                }
            )

            if (showModelBottomSheet && selectedBrand != null) {
                SelectModelBottomSheet(
                    brand = selectedBrand!!,
                    onDismiss = { showModelBottomSheet = false },
                    onModelSelected = { model ->
                        selectedModel = model
                        showModelBottomSheet = false
                        navController.navigate("vehicle_specs")
                    }
                )
            }
        }

        composable("vehicle_specs") {
            if (selectedBrand != null && selectedModel != null) {
                VehicleSpecsScreen(
                    brand = selectedBrand!!,
                    model = selectedModel!!,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onVehicleSaved = {
                        navController.navigate("customer_home") {
                            popUpTo("customer_home") { inclusive = true }
                        }
                    }
                )
            }
        }

        composable("sos") {
            SosRoadsideScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("vehicles") {
            val vehicleViewModel: VehicleViewModel = viewModel()
            VehiclesScreen(
                viewModel = vehicleViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToAddVehicle = {
                    navController.navigate("select_brand")
                }
            )
        }

        composable("services") {
            val servicesViewModel: ServicesViewModel = viewModel()
            ServicesScreen(
                viewModel = servicesViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onBookService = { serviceId ->
                    navController.navigate("booking?serviceId=$serviceId")
                }
            )
        }

        composable(
            route = "booking?serviceId={serviceId}&category={category}&directPayment={directPayment}",
            arguments = listOf(
                navArgument("serviceId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("category") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("directPayment") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val preselectedServiceId = backStackEntry.arguments?.getString("serviceId")
            val category = backStackEntry.arguments?.getString("category")
            val directPayment = backStackEntry.arguments?.getBoolean("directPayment") ?: false
            val bookingViewModel: BookingViewModel = viewModel()
            BookingWizardScreen(
                viewModel = bookingViewModel,
                preselectedServiceId = preselectedServiceId,
                preselectedCategory = category,
                directPayment = directPayment,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToVehicles = {
                    navController.navigate("select_brand")
                },
                onBookingSuccess = { appointmentId ->
                    navController.navigate("appointment_detail/$appointmentId") {
                        popUpTo("customer_home") { inclusive = false }
                    }
                }
            )
        }

        composable("appointments") {
            val appointmentsViewModel: AppointmentsViewModel = viewModel()
            AppointmentsScreen(
                viewModel = appointmentsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToBooking = {
                    navController.navigate("booking")
                },
                onSelectAppointment = { appointmentId ->
                    navController.navigate("appointment_detail/$appointmentId")
                }
            )
        }

        composable(
            route = "appointment_detail/{appointmentId}",
            arguments = listOf(
                navArgument("appointmentId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val appointmentId = backStackEntry.arguments?.getString("appointmentId") ?: ""
            val appointmentsViewModel: AppointmentsViewModel = viewModel()
            AppointmentDetailScreen(
                appointmentId = appointmentId,
                viewModel = appointmentsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("bills") {
            val billsViewModel: BillsViewModel = viewModel()
            BillsScreen(
                viewModel = billsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSelectBill = { billId ->
                    navController.navigate("bill_detail/$billId")
                }
            )
        }

        composable(
            route = "bill_detail/{billId}",
            arguments = listOf(
                navArgument("billId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val billId = backStackEntry.arguments?.getString("billId") ?: ""
            val billsViewModel: BillsViewModel = viewModel()
            BillDetailScreen(
                billId = billId,
                viewModel = billsViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("mechanic_home") {
            val mechanicViewModel: MechanicViewModel = viewModel()
            MechanicHomeScreen(
                viewModel = mechanicViewModel,
                onLogoutClick = {
                    NotificationSyncScheduler.cancel(navController.context)
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
