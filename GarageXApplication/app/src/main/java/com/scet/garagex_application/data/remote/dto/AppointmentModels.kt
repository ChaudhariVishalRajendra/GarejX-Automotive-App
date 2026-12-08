package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CreateAppointmentRequest(
    @SerializedName("vehicle")
    val vehicle: String,

    @SerializedName("service")
    val service: String,

    @SerializedName("appointmentDate")
    val appointmentDate: String,

    @SerializedName("timeSlot")
    val timeSlot: String = "09:00 AM - 11:00 AM",

    @SerializedName("couponCode")
    val couponCode: String? = null,

    @SerializedName("problemDescription")
    val problemDescription: String?
)

data class InspectionItemDto(
    @SerializedName("item")
    val item: String = "",

    @SerializedName("status")
    val status: String = "GOOD",

    @SerializedName("notes")
    val notes: String = ""
)

data class UpdateAppointmentRequest(
    @SerializedName("status")
    val status: String? = null,

    @SerializedName("mechanicNotes")
    val mechanicNotes: String? = null,

    @SerializedName("finalCost")
    val finalCost: Double? = null,

    @SerializedName("inspectionChecklist")
    val inspectionChecklist: List<InspectionItemDto>? = null
)

data class SubmitReviewRequest(
    @SerializedName("rating")
    val rating: Int,

    @SerializedName("reviewComment")
    val reviewComment: String = ""
)

data class TimeSlotDto(
    @SerializedName("slot")
    val slot: String = "",

    @SerializedName("booked")
    val booked: Int = 0,

    @SerializedName("capacity")
    val capacity: Int = 4,

    @SerializedName("remaining")
    val remaining: Int = 4,

    @SerializedName("isAvailable")
    val isAvailable: Boolean = true
)

data class SlotsResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("date")
    val date: String = "",

    @SerializedName("slots")
    val slots: List<TimeSlotDto> = emptyList()
)

data class BookingMessageDto(
    @SerializedName("_id")
    val id: String = "",

    @SerializedName("appointment")
    val appointment: String = "",

    @SerializedName("sender")
    val sender: String = "",

    @SerializedName("senderName")
    val senderName: String = "",

    @SerializedName("senderRole")
    val senderRole: String = "USER",

    @SerializedName("text")
    val text: String = "",

    @SerializedName("createdAt")
    val createdAt: String? = null
)

data class MessagesResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("messages")
    val messages: List<BookingMessageDto> = emptyList()
)

data class SendMessageRequest(
    @SerializedName("text")
    val text: String
)

data class SendMessageResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: BookingMessageDto? = null
)

data class AppointmentDto(
    @SerializedName("_id")
    val id: String?,

    @SerializedName("appointmentDate")
    val appointmentDate: String?,

    @SerializedName("timeSlot")
    val timeSlot: String? = "09:00 AM - 11:00 AM",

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

    @SerializedName("inspectionChecklist")
    val inspectionChecklist: List<InspectionItemDto>? = null,

    @SerializedName("rating")
    val rating: Int? = null,

    @SerializedName("reviewComment")
    val reviewComment: String? = null,

    @SerializedName("discountAmount")
    val discountAmount: Double? = 0.0,

    @SerializedName("couponCode")
    val couponCode: String? = null,

    @SerializedName("handedOverAt")
    val handedOverAt: String? = null,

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
