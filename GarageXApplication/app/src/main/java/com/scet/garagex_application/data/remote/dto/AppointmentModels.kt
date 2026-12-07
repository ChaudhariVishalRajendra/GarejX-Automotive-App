package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CreateAppointmentRequest(
    @SerializedName("vehicle")
    val vehicle: String,

    @SerializedName("service")
    val service: String,

    @SerializedName("appointmentDate")
    val appointmentDate: String,

    @SerializedName("problemDescription")
    val problemDescription: String?
)

data class UpdateAppointmentRequest(
    @SerializedName("status")
    val status: String? = null,

    @SerializedName("mechanicNotes")
    val mechanicNotes: String? = null,

    @SerializedName("finalCost")
    val finalCost: Double? = null
)

data class AppointmentDto(
    @SerializedName("_id")
    val id: String?,

    @SerializedName("appointmentDate")
    val appointmentDate: String?,

    @SerializedName("status")
    val status: String?,

    @SerializedName("problemDescription")
    val problemDescription: String?,

    @SerializedName("estimatedCost")
    val estimatedCost: Double?,

    @SerializedName("finalCost")
    val finalCost: Double?,

    @SerializedName("mechanicNotes")
    val mechanicNotes: String?,

    @SerializedName("customer")
    val customer: UserDto?,

    @SerializedName("vehicle")
    val vehicle: VehicleDto?,

    @SerializedName("service")
    val service: ServiceDto?,

    @SerializedName("mechanic")
    val mechanic: UserDto?,

    @SerializedName("createdAt")
    val createdAt: String?
) {
    fun getEffectiveId(): String = id ?: ""
    fun getEffectiveStatus(): String = status ?: "PENDING"
}

data class AppointmentsResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int,

    @SerializedName("appointments")
    val appointments: List<AppointmentDto>
)

data class AppointmentResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String?,

    @SerializedName("appointment")
    val appointment: AppointmentDto?
)
