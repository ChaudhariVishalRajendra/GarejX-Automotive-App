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
    @SerializedName("problemDescription")
    val problemDescription: String? = null
)

data class CreatePaymentOrderRequest(
    @SerializedName("purpose")
    val purpose: String, // "BILL", "WALLET", "BOOKING", "GOSTORE"
    @SerializedName("referenceId")
    val referenceId: String? = null,
    @SerializedName("amount")
    val amount: Double? = null,
    @SerializedName("items")
    val items: List<StoreOrderItemPayload>? = null,
    @SerializedName("booking")
    val booking: BookingPaymentPayload? = null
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
    val amount: Long = 0, // paise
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
    val purpose: String, // "BILL", "BOOKING", "GOSTORE"
    @SerializedName("referenceId")
    val referenceId: String? = null,
    @SerializedName("items")
    val items: List<StoreOrderItemPayload>? = null,
    @SerializedName("booking")
    val booking: BookingPaymentPayload? = null
)
