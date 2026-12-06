package com.scet.garagex_application.ui.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.razorpay.Checkout
import com.razorpay.PaymentData
import org.json.JSONObject

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object RazorpayPaymentBridge {
    private var onSuccessCallback: ((orderId: String, paymentId: String, signature: String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    fun startCheckout(
        activity: Activity,
        keyId: String,
        orderId: String,
        amountInPaise: Long,
        description: String,
        email: String? = null,
        phone: String? = null,
        onSuccess: (orderId: String, paymentId: String, signature: String) -> Unit,
        onError: (String) -> Unit
    ) {
        onSuccessCallback = onSuccess
        onErrorCallback = onError

        try {
            val checkout = Checkout()
            checkout.setKeyID(keyId)

            val options = JSONObject().apply {
                put("name", "GarejX Automotive")
                put("description", description)
                put("currency", "INR")
                put("amount", amountInPaise)
                put("order_id", orderId)
                put("theme", JSONObject().apply { put("color", "#6B1D2F") })
                val prefill = JSONObject()
                if (!email.isNullOrBlank()) prefill.put("email", email)
                if (!phone.isNullOrBlank()) prefill.put("contact", phone)
                put("prefill", prefill)
            }
            checkout.open(activity, options)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Failed to launch Razorpay checkout"
            clearCallbacks()
            onError(msg)
        }
    }

    fun handlePaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val cb = onSuccessCallback
        val errCb = onErrorCallback
        clearCallbacks()

        val data = paymentData?.data
        val orderId = data?.optString("razorpay_order_id", "") ?: paymentData?.orderId ?: ""
        val paymentId = data?.optString("razorpay_payment_id", "") ?: razorpayPaymentId ?: paymentData?.paymentId ?: ""
        val signature = data?.optString("razorpay_signature", "") ?: paymentData?.signature ?: ""

        if (orderId.isNotBlank() && paymentId.isNotBlank() && signature.isNotBlank()) {
            cb?.invoke(orderId, paymentId, signature)
        } else {
            errCb?.invoke("Payment succeeded but verification fields were incomplete.")
        }
    }

    fun handlePaymentError(code: Int, response: String?) {
        val errCb = onErrorCallback
        clearCallbacks()
        val cleanMsg = try {
            if (!response.isNullOrBlank() && response.trim().startsWith("{")) {
                JSONObject(response).optJSONObject("error")?.optString("description")
                    ?: "Payment cancelled or failed ($code)"
            } else {
                response ?: "Payment cancelled"
            }
        } catch (_: Exception) {
            "Payment cancelled ($code)"
        }
        errCb?.invoke(cleanMsg)
    }

    private fun clearCallbacks() {
        onSuccessCallback = null
        onErrorCallback = null
    }
}
