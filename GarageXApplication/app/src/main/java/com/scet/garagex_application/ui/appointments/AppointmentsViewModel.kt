package com.scet.garagex_application.ui.appointments

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.local.OfflineCache
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.AppointmentDto
import com.scet.garagex_application.data.remote.dto.SubmitReviewRequest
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

data class AppointmentsUiState(
    val isLoading: Boolean = false,
    val appointments: List<AppointmentDto> = emptyList(),
    val selectedTab: Int = 0,
    val currentDetail: AppointmentDto? = null,
    val isDetailLoading: Boolean = false,
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null
) {
    val activeAppointments: List<AppointmentDto>
        get() = appointments.filter {
            val status = it.getEffectiveStatus()
            status == "PENDING" || status == "CONFIRMED" || status == "ASSIGNED" || status == "ACCEPTED" || status == "IN_PROGRESS"
        }

    val historyAppointments: List<AppointmentDto>
        get() = appointments.filter {
            val status = it.getEffectiveStatus()
            status == "COMPLETED" || status == "HANDED_OVER" || status == "CANCELLED" || status == "REJECTED"
        }
}

class AppointmentsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentsUiState())
    val uiState: StateFlow<AppointmentsUiState> = _uiState.asStateFlow()

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex) }
    }

    fun loadAppointments(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.getAppointments()
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.appointments
                    OfflineCache.saveAppointments(context, list)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            appointments = list
                        )
                    }
                } else {
                    val cached = OfflineCache.loadAppointments(context)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            appointments = cached,
                            errorMessage = if (cached.isEmpty()) "Failed to load bookings: ${response.code()}" else null
                        )
                    }
                }
            } catch (e: Exception) {
                val cached = OfflineCache.loadAppointments(context)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        appointments = cached,
                        errorMessage = if (cached.isEmpty()) (e.localizedMessage ?: "Could not connect to server") else null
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

    fun loadAppointmentDetail(context: Context, appointmentId: String, silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isDetailLoading = true, errorMessage = null) }
            }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.getAppointment(appointmentId)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            currentDetail = response.body()!!.appointment
                        )
                    }
                } else if (!silent) {
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            errorMessage = "Failed to load appointment details"
                        )
                    }
                }
            } catch (e: Exception) {
                if (!silent) {
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            errorMessage = friendlyNetworkError(e, "Could not load detail")
                        )
                    }
                }
            }
        }
    }

    fun cancelAppointment(context: Context, appointmentId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.cancelAppointment(appointmentId)
                if (response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            actionSuccessMessage = "Appointment cancelled successfully"
                        )
                    }
                    GarejXNotificationHelper.syncAndNotify(context)
                    loadAppointments(context)
                    loadAppointmentDetail(context, appointmentId)
                    onSuccess()
                } else {
                    val serverMsg = try {
                        val raw = response.errorBody()?.string()
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "Could not cancel appointment")
                        else "Could not cancel appointment"
                    } catch (_: Exception) {
                        "Could not cancel appointment"
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = serverMsg
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = friendlyNetworkError(e, "Network error")
                    )
                }
            }
        }
    }

    fun submitReview(context: Context, appointmentId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            try {
                val api = RetrofitClient.getApiService(context)
                val res = api.submitAppointmentReview(
                    appointmentId,
                    SubmitReviewRequest(rating = rating, reviewComment = comment.trim())
                )
                if (res.isSuccessful && res.body()?.appointment != null) {
                    _uiState.update {
                        it.copy(
                            currentDetail = res.body()!!.appointment,
                            actionSuccessMessage = "Thank you for your $rating★ review!"
                        )
                    }
                    GarejXNotificationHelper.syncAndNotify(context)
                } else {
                    val raw = res.errorBody()?.string()
                    val msg = try {
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "Could not submit review") else "Could not submit review"
                    } catch (_: Exception) { "Could not submit review" }
                    _uiState.update { it.copy(errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = friendlyNetworkError(e, "Failed to submit review")) }
            }
        }
    }
}
