package com.scet.garagex_application.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PaymentConfigResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("configured")
    val configured: Boolean,
    @SerializedName("keyId")
    val keyId: String? = null
)

data class StoreOrderItemPayload(
    @SerializedName("name")
    val name: String,
    @SerializedName("category")
    val category: String = "Accessories",
    @SerializedName("price")
    val price: Double,
    @SerializedName("quantity")
    val quantity: Int = 1
)

data class BookingPaymentPayload(
    @SerializedName("vehicle")
    val vehicle: String,
    @SerializedName("service")
    val service: String,
    @SerializedName("appointmentDate")
    val appointmentDate: String,
    @SerializedName("timeSlot")
    val timeSlot: String = "09:00 AM - 11:00 AM",
    @SerializedName("problemDescription")
    val problemDescription: String? = null
)

data class CreatePaymentOrderRequest(
    @SerializedName("purpose")
    val purpose: String,
    @SerializedName("referenceId")
    val referenceId: String? = null,
    @SerializedName("amount")
    val amount: Double? = null,
    @SerializedName("items")
    val items: List<StoreOrderItemPayload>? = null,
    @SerializedName("booking")
    val booking: BookingPaymentPayload? = null,
    @SerializedName("couponCode")
    val couponCode: String? = null
)

data class CreatePaymentOrderResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("keyId")
    val keyId: String? = null,
    @SerializedName("orderId")
    val orderId: String? = null,
    @SerializedName("amount")
    val amount: Long = 0,
    @SerializedName("amountInRupees")
    val amountInRupees: Double = 0.0,
    @SerializedName("currency")
    val currency: String = "INR",
    @SerializedName("paymentId")
    val paymentId: String? = null
)

data class VerifyPaymentRequest(
    @SerializedName("razorpay_order_id")
    val razorpayOrderId: String,
    @SerializedName("razorpay_payment_id")
    val razorpayPaymentId: String,
    @SerializedName("razorpay_signature")
    val razorpaySignature: String,
    @SerializedName("paymentId")
    val paymentId: String? = null
)

data class VerifyPaymentResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("walletBalance")
    val walletBalance: Double? = null,
    @SerializedName("appointmentId")
    val appointmentId: String? = null,
    @SerializedName("storeOrderId")
    val storeOrderId: String? = null
)

data class WalletPayRequest(
    @SerializedName("purpose")
    val purpose: String,
    @SerializedName("referenceId")
    val referenceId: String? = null,
    @SerializedName("items")
    val items: List<StoreOrderItemPayload>? = null,
    @SerializedName("booking")
    val booking: BookingPaymentPayload? = null,
    @SerializedName("couponCode")
    val couponCode: String? = null
)

data class ValidateCouponResponse(
    @SerializedName("success")
    val success: Boolean = false,
    @SerializedName("code")
    val code: String = "",
    @SerializedName("discount")
    val discount: Double = 0.0,
    @SerializedName("finalAmount")
    val finalAmount: Double = 0.0,
    @SerializedName("message")
    val message: String? = null
)

data class StoreOrderItemDto(
    @SerializedName("name")
    val name: String = "",
    @SerializedName("category")
    val category: String = "",
    @SerializedName("price")
    val price: Double = 0.0,
    @SerializedName("quantity")
    val quantity: Int = 1,
    @SerializedName("total")
    val total: Double = 0.0
)

data class StoreOrderDto(
    @SerializedName("_id")
    val id: String = "",
    @SerializedName("items")
    val items: List<StoreOrderItemDto> = emptyList(),
    @SerializedName("totalAmount")
    val totalAmount: Double = 0.0,
    @SerializedName("paymentMethod")
    val paymentMethod: String = "RAZORPAY",
    @SerializedName("paymentStatus")
    val paymentStatus: String = "PAID",
    @SerializedName("status")
    val status: String = "PLACED",
    @SerializedName("createdAt")
    val createdAt: String? = null
)

data class StoreOrdersResponse(
    @SerializedName("success")
    val success: Boolean = false,
    @SerializedName("count")
    val count: Int = 0,
    @SerializedName("orders")
    val orders: List<StoreOrderDto> = emptyList()
)
