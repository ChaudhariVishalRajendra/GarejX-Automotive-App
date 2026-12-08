package com.scet.garagex_application.ui.mechanic

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.BillItemDto
import com.scet.garagex_application.data.remote.dto.CreateBillRequest
import com.scet.garagex_application.data.remote.dto.InspectionItemDto
import com.scet.garagex_application.data.remote.dto.MechanicStats
import com.scet.garagex_application.data.remote.dto.UpdateAppointmentRequest
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class MechanicUiState(
    val isLoading: Boolean = false,
    val stats: MechanicStats = MechanicStats(),
    val jobs: List<AppointmentDto> = emptyList(),
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null
)

class MechanicViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MechanicUiState())
    val uiState: StateFlow<MechanicUiState> = _uiState.asStateFlow()

    fun loadWorkshopData(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val dashboardResp = api.getMechanicDashboard()
                val jobsResp = api.getMyJobs()

                val stats = if (dashboardResp.isSuccessful) {
                    dashboardResp.body()?.stats ?: MechanicStats()
                } else MechanicStats()

                val jobs = if (jobsResp.isSuccessful) {
                    jobsResp.body()?.jobs ?: emptyList()
                } else emptyList()

                val apiError = when {
                    !dashboardResp.isSuccessful -> "Dashboard error (${dashboardResp.code()})"
                    !jobsResp.isSuccessful -> "Jobs error (${jobsResp.code()})"
                    else -> null
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        stats = stats,
                        jobs = jobs,
                        errorMessage = apiError
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = friendlyNetworkError(e, "Failed to connect to workshop server")
                    )
                }
            }
        }
    }

    private fun friendlyNetworkError(e: Exception, fallback: String): String {
        return when (e) {
            is UnknownHostException, is ConnectException, is SocketTimeoutException ->
                "Unable to connect to server. Please check your internet connection."
            else -> e.localizedMessage ?: fallback
        }
    }

    private fun parseError(rawBody: String?, fallback: String): String {
        return try {
            if (!rawBody.isNullOrBlank()) JSONObject(rawBody).optString("message", fallback) else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun acceptJob(context: Context, appointmentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(status = "ACCEPTED")
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Job accepted!") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Failed to accept job (${resp.code()})")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    fun rejectJob(context: Context, appointmentId: String, reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(
                        status = "REJECTED",
                        mechanicNotes = reason.trim().ifBlank { "Rejected by mechanic" }
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Job rejected") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Failed to reject job (${resp.code()})")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    fun startServicing(context: Context, appointmentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(status = "IN_PROGRESS")
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Job set to IN PROGRESS") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Cannot start servicing (${resp.code()})")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    fun completeServicing(
        context: Context,
        appointmentId: String,
        notes: String,
        finalCost: Double
    ) {
        if (notes.isBlank() || finalCost <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Notes and a positive final cost are required.") }
            return
        }
        viewModelScope.launch {
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(
                        status = "COMPLETED",
                        mechanicNotes = notes.trim(),
                        finalCost = finalCost
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Job marked as COMPLETED!") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Failed to complete job (${resp.code()})")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = friendlyNetworkError(e, "Failed to complete job")) }
            }
        }
    }

    fun saveInspectionChecklist(
        context: Context,
        appointmentId: String,
        checklist: List<InspectionItemDto>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(inspectionChecklist = checklist)
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Inspection checklist saved!") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Failed to save inspection report")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = friendlyNetworkError(e, "Network error")) }
            }
        }
    }

    fun handOverVehicle(context: Context, appointmentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val resp = api.updateAppointment(
                    appointmentId,
                    UpdateAppointmentRequest(status = "HANDED_OVER")
                )
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Car marked as Handed Over to Customer!") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadWorkshopData(context)
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Failed to mark car handover (${resp.code()})")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Network error: Please check your internet connection.") }
            }
        }
    }

    fun createInBayBill(
        context: Context,
        appointmentId: String,
        items: List<BillItemDto>,
        tax: Double,
        discount: Double,
        onSuccess: () -> Unit
    ) {
        if (items.isEmpty() || items.any { it.name.isBlank() || it.quantity < 1 || it.price < 0.0 } || tax < 0.0 || discount < 0.0) {
            _uiState.update { it.copy(errorMessage = "Invalid bill items or totals.") }
            return
        }
        viewModelScope.launch {
            try {
                val api = RetrofitClient.getApiService(context)
                val request = CreateBillRequest(
                    appointment = appointmentId,
                    items = items,
                    tax = tax,
                    discount = discount,
                    paymentMethod = "CASH"
                )
                val resp = api.createBill(request)
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(actionSuccessMessage = "Bill generated successfully!") }
                    GarejXNotificationHelper.syncAndNotify(context)
                    onSuccess()
                } else {
                    val msg = parseError(resp.errorBody()?.string(), "Bill creation failed: ${resp.code()}")
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = friendlyNetworkError(e, "Failed to generate bill")) }
            }
        }
    }
}
