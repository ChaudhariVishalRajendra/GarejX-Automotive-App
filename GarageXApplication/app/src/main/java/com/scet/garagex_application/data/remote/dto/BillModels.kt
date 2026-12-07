package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BillItemDto(
    @SerializedName("name")
    val name: String,

    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("price")
    val price: Double,

    @SerializedName("total")
    val total: Double? = null
)

data class CreateBillRequest(
    @SerializedName("appointment")
    val appointment: String,

    @SerializedName("items")
    val items: List<BillItemDto>,

    @SerializedName("tax")
    val tax: Double = 0.0,

    @SerializedName("discount")
    val discount: Double = 0.0,

    @SerializedName("paymentMethod")
    val paymentMethod: String = "CASH"
)

data class BillDto(
    @SerializedName("_id")
    val id: String?,

    @SerializedName("appointment")
    val appointment: AppointmentDto?,

    @SerializedName("customer")
    val customer: UserDto?,

    @SerializedName("items")
    val items: List<BillItemDto>?,

    @SerializedName("subtotal")
    val subtotal: Double?,

    @SerializedName("tax")
    val tax: Double?,

    @SerializedName("discount")
    val discount: Double?,

    @SerializedName("grandTotal")
    val grandTotal: Double?,

    @SerializedName("paymentStatus")
    val paymentStatus: String?,

    @SerializedName("paymentMethod")
    val paymentMethod: String?,

    @SerializedName("createdAt")
    val createdAt: String?
) {
    fun getEffectiveId(): String = id ?: ""
    fun isPaid(): Boolean = paymentStatus.equals("PAID", ignoreCase = true)
}

data class BillsResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int,

    @SerializedName("bills")
    val bills: List<BillDto>
)

data class BillResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("bill")
    val bill: BillDto?
)

data class UpdatePaymentRequest(
    @SerializedName("paymentStatus")
    val paymentStatus: String,

    @SerializedName("paymentMethod")
    val paymentMethod: String = "UPI"
)
