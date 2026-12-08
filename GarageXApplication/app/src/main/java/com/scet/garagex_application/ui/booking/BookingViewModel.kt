package com.scet.garagex_application.ui.booking

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.BookingPaymentPayload
import com.scet.garagex_application.data.remote.dto.CreateAppointmentRequest
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderRequest
import com.scet.garagex_application.data.remote.dto.ServiceDto
import com.scet.garagex_application.data.remote.dto.TimeSlotDto
import com.scet.garagex_application.data.remote.dto.VehicleDto
import com.scet.garagex_application.data.remote.dto.VerifyPaymentRequest
import com.scet.garagex_application.data.remote.dto.WalletPayRequest
import com.scet.garagex_application.ui.utils.FormValidators
import com.scet.garagex_application.ui.utils.RazorpayPaymentBridge
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class BookingUiState(
    val currentStep: Int = 1,
    val vehicles: List<VehicleDto> = emptyList(),
    val services: List<ServiceDto> = emptyList(),
    val existingAppointments: List<AppointmentDto> = emptyList(),
    val selectedVehicle: VehicleDto? = null,
    val selectedService: ServiceDto? = null,
    val appointmentDateMillis: Long? = null,
    val selectedTimeSlot: String = "09:00 AM - 11:00 AM",
    val availableSlots: List<TimeSlotDto> = emptyList(),
    val problemDescription: String = "",
    val couponInput: String = "",
    val appliedCouponCode: String? = null,
    val couponDiscount: Double = 0.0,
    val couponFeedback: String? = null,
    val isLoadingData: Boolean = false,
    val isSubmitting: Boolean = false,
    val isBookingSuccess: Boolean = false,
    val createdAppointmentId: String? = null,
    val errorMessage: String? = null
) {
    val formattedDate: String
        get() {
            if (appointmentDateMillis == null) return "Not selected"
            val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
            return sdf.format(Date(appointmentDateMillis))
        }

    val isoDateString: String
        get() {
            val millis = appointmentDateMillis ?: System.currentTimeMillis()
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'10:00:00.000'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date(millis))
        }
}

class BookingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BookingUiState())
    val uiState: StateFlow<BookingUiState> = _uiState.asStateFlow()

    fun loadInitialData(
        context: Context,
        preselectedServiceId: String? = null,
        preselectedCategory: String? = null,
        directPayment: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingData = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val profileRes = api.getProfile()
                val userActiveId = profileRes.body()?.user?.activeVehicle

                val vehiclesDeferred = api.getVehicles()
                val servicesDeferred = api.getServices()
                val apptsDeferred = api.getAppointments()

                val vehiclesList = if (vehiclesDeferred.isSuccessful) {
                    vehiclesDeferred.body()?.vehicles ?: emptyList()
                } else emptyList()

                val servicesList = if (servicesDeferred.isSuccessful) {
                    servicesDeferred.body()?.services?.filter { it.isActive != false } ?: emptyList()
                } else emptyList()

                val existingAppts = if (apptsDeferred.isSuccessful) {
                    apptsDeferred.body()?.appointments ?: emptyList()
                } else emptyList()

                val activeCar = vehiclesList.find { it.getEffectiveId() == userActiveId }
                    ?: vehiclesList.lastOrNull()

                val preselectedService = when {
                    !preselectedServiceId.isNullOrBlank() -> servicesList.find { it.getEffectiveId() == preselectedServiceId }
                    !preselectedCategory.isNullOrBlank() -> {
                        when (preselectedCategory.uppercase()) {
                            "MONSOON_SHIELD" -> servicesList.find { it.name.contains("Monsoon", true) }
                                ?: servicesList.find { it.name.contains("Periodic", true) || it.name.contains("Standard", true) }
                            "CAR_SERVICES" -> servicesList.find { it.name.contains("Full", true) || it.name.contains("Service", true) }
                            "CAR_SPA", "DETAILING" -> servicesList.find { it.name.contains("Wash", true) }
                            "TYRES_WHEELS", "SUSPENSION" -> servicesList.find { it.name.contains("Wheel", true) || it.name.contains("Alignment", true) }
                            "INSPECTIONS" -> servicesList.find { it.name.contains("Brake", true) || it.name.contains("Inspection", true) }
                            "AC_SERVICE" -> servicesList.find { it.name.contains("AC", true) }
                            else -> servicesList.firstOrNull()
                        }
                    }
                    else -> servicesList.firstOrNull()
                }

                val targetService = preselectedService ?: servicesList.firstOrNull()
                var autoDateMillis: Long? = null
                var initialStep = if (activeCar != null) 2 else 1

                if (directPayment && activeCar != null && targetService != null) {
                    val tempState = BookingUiState(
                        selectedVehicle = activeCar,
                        existingAppointments = existingAppts
                    )
                    val todayMillis = System.currentTimeMillis()
                    for (dayOffset in 0..14) {
                        val candidate = todayMillis + dayOffset * 86_400_000L
                        if (!hasActiveBookingForSelectedCarOnDate(tempState, candidate)) {
                            autoDateMillis = candidate
                            break
                        }
                    }
                    if (autoDateMillis != null) {
                        initialStep = 4
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoadingData = false,
                        vehicles = vehiclesList,
                        services = servicesList,
                        existingAppointments = existingAppts,
                        selectedVehicle = activeCar,
                        selectedService = targetService,
                        appointmentDateMillis = autoDateMillis,
                        currentStep = initialStep
                    )
                }

                if (autoDateMillis != null) {
                    loadTimeSlots(autoDateMillis)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingData = false,
                        errorMessage = e.localizedMessage ?: "Failed to load booking details"
                    )
                }
            }
        }
    }

    fun selectVehicle(vehicle: VehicleDto) {
        _uiState.update { it.copy(selectedVehicle = vehicle, errorMessage = null) }
    }

    fun selectService(service: ServiceDto) {
        _uiState.update {
            it.copy(
                selectedService = service,
                appliedCouponCode = null,
                couponDiscount = 0.0,
                couponFeedback = null,
                errorMessage = null
            )
        }
    }

    fun selectTimeSlot(slot: String) {
        _uiState.update { it.copy(selectedTimeSlot = slot, errorMessage = null) }
    }

    fun onCouponInputChange(v: String) {
        _uiState.update { it.copy(couponInput = v.uppercase().take(24), couponFeedback = null) }
    }

    fun applyCoupon(context: Context) {
        val state = _uiState.value
        val code = state.couponInput.trim()
        val price = state.selectedService?.price ?: 0.0
        if (code.isBlank()) {
            _uiState.update { it.copy(couponFeedback = "Enter a coupon code first") }
            return
        }
        viewModelScope.launch {
            try {
                val res = RetrofitClient.getApiService(context).validateCoupon(code, price)
                if (res.isSuccessful && res.body()?.success == true) {
                    val body = res.body()!!
                    _uiState.update {
                        it.copy(
                            appliedCouponCode = body.code,
                            couponDiscount = body.discount,
                            couponFeedback = body.message ?: "Coupon applied!"
                        )
                    }
                } else {
                    val raw = res.errorBody()?.string()
                    val msg = try {
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "Invalid coupon") else "Invalid coupon"
                    } catch (_: Exception) { "Invalid coupon" }
                    _uiState.update {
                        it.copy(appliedCouponCode = null, couponDiscount = 0.0, couponFeedback = msg)
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(couponFeedback = "Unable to validate coupon") }
            }
        }
    }

    private fun hasActiveBookingForSelectedCarOnDate(state: BookingUiState, millis: Long): Boolean {
        val vehicleId = state.selectedVehicle?.getEffectiveId() ?: return false
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ist }
        val utcParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val targetDay = SimpleDateFormat("yyyy-MM-dd'T'10:00:00.000'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(millis)).take(10)
        return state.existingAppointments.any { appt ->
            val st = appt.getEffectiveStatus()
            val isTerminal = st == "COMPLETED" || st == "CANCELLED" || st == "REJECTED"
            val sameVehicle = appt.vehicle?.getEffectiveId() == vehicleId
            val rawDate = appt.appointmentDate ?: ""
            val apptDay = runCatching {
                utcParser.parse(rawDate)?.let { dayFmt.format(it) }
            }.getOrNull() ?: rawDate.take(10)
            !isTerminal && sameVehicle && apptDay == targetDay
        }
    }

    fun setAppointmentDate(millis: Long) {
        if (!FormValidators.isTodayOrFuturePickerDate(millis)) {
            _uiState.update { it.copy(errorMessage = "Please choose today or a future date") }
            return
        }
        val state = _uiState.value
        if (hasActiveBookingForSelectedCarOnDate(state, millis)) {
            _uiState.update {
                it.copy(
                    appointmentDateMillis = millis,
                    errorMessage = "This vehicle already has a service booked on this date. Only one service per car per day is allowed."
                )
            }
            return
        }
        _uiState.update { it.copy(appointmentDateMillis = millis, errorMessage = null) }
        loadTimeSlots(millis)
    }

    private fun loadTimeSlots(millis: Long) {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'10:00:00.000'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateIso = sdf.format(Date(millis))
        viewModelScope.launch {
            runCatching {
                val res = RetrofitClient.apiService.getAvailableSlots(dateIso)
                if (res.isSuccessful && res.body()?.success == true) {
                    val slots = res.body()!!.slots
                    val firstOpen = slots.firstOrNull { it.isAvailable }?.slot ?: "09:00 AM - 11:00 AM"
                    _uiState.update {
                        it.copy(
                            availableSlots = slots,
                            selectedTimeSlot = if (slots.any { s -> s.slot == it.selectedTimeSlot && s.isAvailable }) it.selectedTimeSlot else firstOpen
                        )
                    }
                }
            }
        }
    }

    fun onProblemDescriptionChange(desc: String) {
        _uiState.update { it.copy(problemDescription = desc.take(500), errorMessage = null) }
    }

    fun nextStep() {
        val state = _uiState.value
        val current = state.currentStep
        if (current == 1 && state.selectedVehicle == null) {
            _uiState.update { it.copy(errorMessage = "Please select or add a vehicle first") }
            return
        }
        if (current == 2 && state.selectedService == null) {
            _uiState.update { it.copy(errorMessage = "Please select a service package") }
            return
        }
        if (current == 3) {
            val dateMillis = state.appointmentDateMillis
            if (dateMillis == null) {
                _uiState.update { it.copy(errorMessage = "Please choose an appointment date") }
                return
            }
            if (!FormValidators.isTodayOrFuturePickerDate(dateMillis)) {
                _uiState.update { it.copy(errorMessage = "Appointment date cannot be in the past") }
                return
            }
            if (hasActiveBookingForSelectedCarOnDate(state, dateMillis)) {
                _uiState.update {
                    it.copy(errorMessage = "This vehicle already has a service booked on this date. Only one service per car per day is allowed.")
                }
                return
            }
        }

        _uiState.update { it.copy(currentStep = (current + 1).coerceAtMost(4), errorMessage = null) }
    }

    fun previousStep() {
        _uiState.update {
            it.copy(
                currentStep = (it.currentStep - 1).coerceAtLeast(1),
                errorMessage = null
            )
        }
    }

    fun submitBooking(context: Context) {
        val state = _uiState.value
        val vehicleId = state.selectedVehicle?.getEffectiveId()
        val serviceId = state.selectedService?.getEffectiveId()
        val dateMillis = state.appointmentDateMillis

        if (vehicleId.isNullOrBlank() || serviceId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Incomplete booking details") }
            return
        }
        if (dateMillis == null || !FormValidators.isTodayOrFuturePickerDate(dateMillis)) {
            _uiState.update { it.copy(errorMessage = "Please select a valid appointment date (today or future)") }
            return
        }

        val dateString = state.isoDateString
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val request = CreateAppointmentRequest(
                    vehicle = vehicleId,
                    service = serviceId,
                    appointmentDate = dateString,
                    timeSlot = state.selectedTimeSlot,
                    couponCode = state.appliedCouponCode,
                    problemDescription = state.problemDescription.trim().ifBlank { null }
                )
                val response = api.createAppointment(request)
                if (response.isSuccessful && response.body() != null) {
                    val appt = response.body()!!.appointment
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isBookingSuccess = true,
                            createdAppointmentId = appt?.getEffectiveId()
                        )
                    }
                } else {
                    val serverMsg = try {
                        val rawErr = response.errorBody()?.string()
                        if (!rawErr.isNullOrEmpty()) JSONObject(rawErr).optString("message", "Booking failed (${response.code()})")
                        else "Booking failed: ${response.code()}"
                    } catch (_: Exception) {
                        "Booking failed: ${response.code()}"
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = serverMsg
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.localizedMessage ?: "Could not submit appointment"
                    )
                }
            }
        }
    }

    fun submitPaidBookingWithRazorpay(activity: Activity) {
        val state = _uiState.value
        val vehicleId = state.selectedVehicle?.getEffectiveId()
        val serviceId = state.selectedService?.getEffectiveId()
        val dateMillis = state.appointmentDateMillis

        if (vehicleId.isNullOrBlank() || serviceId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Incomplete booking details") }
            return
        }
        if (dateMillis == null || !FormValidators.isTodayOrFuturePickerDate(dateMillis)) {
            _uiState.update { it.copy(errorMessage = "Please select a valid appointment date (today or future)") }
            return
        }

        val bookingPayload = BookingPaymentPayload(
            vehicle = vehicleId,
            service = serviceId,
            appointmentDate = state.isoDateString,
            timeSlot = state.selectedTimeSlot,
            problemDescription = state.problemDescription.trim().ifBlank { null }
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(activity)
                val orderRes = api.createPaymentOrder(
                    CreatePaymentOrderRequest(
                        purpose = "BOOKING",
                        booking = bookingPayload,
                        couponCode = state.appliedCouponCode
                    )
                )
                if (orderRes.isSuccessful && orderRes.body()?.success == true) {
                    val order = orderRes.body()!!
                    RazorpayPaymentBridge.startCheckout(
                        activity = activity,
                        keyId = order.keyId.orEmpty(),
                        orderId = order.orderId.orEmpty(),
                        amountInPaise = order.amount,
                        description = "Service: ${state.selectedService.name}",
                        onSuccess = { rzpOrderId, rzpPaymentId, rzpSig ->
                            viewModelScope.launch {
                                try {
                                    val vRes = api.verifyPayment(
                                        VerifyPaymentRequest(
                                            razorpayOrderId = rzpOrderId,
                                            razorpayPaymentId = rzpPaymentId,
                                            razorpaySignature = rzpSig,
                                            paymentId = order.paymentId
                                        )
                                    )
                                    if (vRes.isSuccessful && vRes.body()?.success == true) {
                                        _uiState.update {
                                            it.copy(
                                                isSubmitting = false,
                                                isBookingSuccess = true,
                                                createdAppointmentId = vRes.body()?.appointmentId
                                            )
                                        }
                                    } else {
                                        _uiState.update {
                                            it.copy(isSubmitting = false, errorMessage = "Booking payment verification failed")
                                        }
                                    }
                                } catch (e: Exception) {
                                    _uiState.update {
                                        it.copy(isSubmitting = false, errorMessage = e.localizedMessage ?: "Verification error")
                                    }
                                }
                            }
                        },
                        onError = { err ->
                            _uiState.update { it.copy(isSubmitting = false, errorMessage = err) }
                        }
                    )
                } else {
                    val rawErr = orderRes.errorBody()?.string()
                    val serverMsg = try {
                        if (!rawErr.isNullOrEmpty()) JSONObject(rawErr).optString("message", "Payment order failed") else "Payment order failed"
                    } catch (_: Exception) { "Payment order failed" }
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = serverMsg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    fun submitBookingWithWallet(context: Context) {
        val state = _uiState.value
        val vehicleId = state.selectedVehicle?.getEffectiveId()
        val serviceId = state.selectedService?.getEffectiveId()
        val dateMillis = state.appointmentDateMillis

        if (vehicleId.isNullOrBlank() || serviceId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Incomplete booking details") }
            return
        }
        if (dateMillis == null || !FormValidators.isTodayOrFuturePickerDate(dateMillis)) {
            _uiState.update { it.copy(errorMessage = "Please select a valid appointment date (today or future)") }
            return
        }

        val bookingPayload = BookingPaymentPayload(
            vehicle = vehicleId,
            service = serviceId,
            appointmentDate = state.isoDateString,
            timeSlot = state.selectedTimeSlot,
            problemDescription = state.problemDescription.trim().ifBlank { null }
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val res = api.payWithWallet(
                    WalletPayRequest(
                        purpose = "BOOKING",
                        booking = bookingPayload,
                        couponCode = state.appliedCouponCode
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isBookingSuccess = true,
                            createdAppointmentId = res.body()?.appointmentId
                        )
                    }
                } else {
                    val rawErr = res.errorBody()?.string()
                    val serverMsg = try {
                        if (!rawErr.isNullOrEmpty()) JSONObject(rawErr).optString("message", "Wallet booking failed") else "Wallet booking failed"
                    } catch (_: Exception) { "Wallet booking failed" }
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = serverMsg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, errorMessage = e.localizedMessage ?: "Wallet payment error") }
            }
        }
    }
}
