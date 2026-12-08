package com.scet.garagex_application.ui.bills

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.local.OfflineCache
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.BillDto
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderRequest
import com.scet.garagex_application.data.remote.dto.UpdatePaymentRequest
import com.scet.garagex_application.data.remote.dto.VerifyPaymentRequest
import com.scet.garagex_application.data.remote.dto.WalletPayRequest
import com.scet.garagex_application.ui.utils.RazorpayPaymentBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class BillsUiState(
    val isLoading: Boolean = false,
    val isProcessingPayment: Boolean = false,
    val bills: List<BillDto> = emptyList(),
    val currentBill: BillDto? = null,
    val isDetailLoading: Boolean = false,
    val errorMessage: String? = null,
    val paymentSuccess: Boolean = false,
    val paymentMessage: String? = null
)

class BillsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BillsUiState())
    val uiState: StateFlow<BillsUiState> = _uiState.asStateFlow()

    fun loadBills(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.getBills()
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.bills
                    OfflineCache.saveBills(context, list)
                    _uiState.update { it.copy(isLoading = false, bills = list) }
                } else {
                    val cached = OfflineCache.loadBills(context)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bills = cached,
                            errorMessage = if (cached.isEmpty()) "Failed to load invoices" else null
                        )
                    }
                }
            } catch (e: Exception) {
                val cached = OfflineCache.loadBills(context)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        bills = cached,
                        errorMessage = if (cached.isEmpty()) "Could not connect to server" else null
                    )
                }
            }
        }
    }

    fun loadBillDetail(context: Context, billId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDetailLoading = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.getBill(billId)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.update { it.copy(isDetailLoading = false, currentBill = response.body()!!.bill) }
                } else {
                    _uiState.update { it.copy(isDetailLoading = false, errorMessage = "Failed to load invoice detail") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isDetailLoading = false, errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    fun startRazorpayBillPayment(activity: Activity, bill: BillDto) {
        val billId = bill.getEffectiveId()
        val amount = bill.grandTotal ?: 0.0
        if (billId.isBlank() || amount <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Invalid bill amount for online payment") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true, errorMessage = null, paymentMessage = null) }
            try {
                val api = RetrofitClient.getApiService(activity)
                val orderRes = api.createPaymentOrder(
                    CreatePaymentOrderRequest(purpose = "BILL", referenceId = billId, amount = amount)
                )
                if (orderRes.isSuccessful && orderRes.body()?.success == true) {
                    val order = orderRes.body()!!
                    val keyId = order.keyId.orEmpty()
                    val orderId = order.orderId.orEmpty()
                    val paymentId = order.paymentId
                    if (keyId.isBlank() || orderId.isBlank()) {
                        _uiState.update { it.copy(isProcessingPayment = false, errorMessage = "Razorpay order details missing") }
                        return@launch
                    }

                    RazorpayPaymentBridge.startCheckout(
                        activity = activity,
                        keyId = keyId,
                        orderId = orderId,
                        amountInPaise = order.amount,
                        description = "GarejX Invoice #${billId.takeLast(6).uppercase()}",
                        email = bill.customer?.email,
                        phone = bill.customer?.phone,
                        onSuccess = { rzpOrderId, rzpPaymentId, rzpSig ->
                            verifyBillPayment(activity, billId, rzpOrderId, rzpPaymentId, rzpSig, paymentId)
                        },
                        onError = { err ->
                            _uiState.update { it.copy(isProcessingPayment = false, errorMessage = err) }
                        }
                    )
                } else {
                    val msg = extractError(orderRes.errorBody()?.string(), "Unable to start Razorpay checkout")
                    _uiState.update { it.copy(isProcessingPayment = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessingPayment = false, errorMessage = e.localizedMessage ?: "Payment init failed") }
            }
        }
    }

    private fun verifyBillPayment(
        context: Context,
        billId: String,
        orderId: String,
        paymentId: String,
        signature: String,
        dbPaymentId: String?
    ) {
        viewModelScope.launch {
            try {
                val api = RetrofitClient.getApiService(context)
                val verifyRes = api.verifyPayment(
                    VerifyPaymentRequest(
                        razorpayOrderId = orderId,
                        razorpayPaymentId = paymentId,
                        razorpaySignature = signature,
                        paymentId = dbPaymentId
                    )
                )
                if (verifyRes.isSuccessful && verifyRes.body()?.success == true) {
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            paymentSuccess = true,
                            paymentMessage = "Payment verified! Invoice marked as PAID."
                        )
                    }
                    loadBillDetail(context, billId)
                    loadBills(context)
                } else {
                    val msg = extractError(verifyRes.errorBody()?.string(), "Payment verification failed")
                    _uiState.update { it.copy(isProcessingPayment = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessingPayment = false, errorMessage = e.localizedMessage ?: "Verification error") }
            }
        }
    }

    fun payBillWithWallet(context: Context, billId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true, errorMessage = null, paymentMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val res = api.payWithWallet(WalletPayRequest(purpose = "BILL", referenceId = billId))
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.update {
                        it.copy(
                            isProcessingPayment = false,
                            paymentSuccess = true,
                            paymentMessage = "Paid using GarejX Money Wallet!"
                        )
                    }
                    loadBillDetail(context, billId)
                    loadBills(context)
                } else {
                    val msg = extractError(res.errorBody()?.string(), "Wallet payment failed")
                    _uiState.update { it.copy(isProcessingPayment = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessingPayment = false, errorMessage = e.localizedMessage ?: "Wallet payment error") }
            }
        }
    }

    fun markBillPaid(context: Context, billId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true, errorMessage = null) }
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.updatePayment(billId, UpdatePaymentRequest(paymentStatus = "PAID", paymentMethod = "CASH"))
                if (response.isSuccessful) {
                    _uiState.update {
                        it.copy(isProcessingPayment = false, paymentSuccess = true, paymentMessage = "Bill marked as PAID (Cash)!")
                    }
                    loadBillDetail(context, billId)
                    loadBills(context)
                } else {
                    val msg = extractError(response.errorBody()?.string(), "Unable to confirm payment (${response.code()})")
                    _uiState.update { it.copy(isProcessingPayment = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessingPayment = false, errorMessage = e.localizedMessage ?: "Network error") }
            }
        }
    }

    private fun extractError(rawBody: String?, fallback: String): String {
        return try {
            if (!rawBody.isNullOrEmpty()) JSONObject(rawBody).optString("message", fallback) else fallback
        } catch (_: Exception) {
            fallback
        }
    }
}
