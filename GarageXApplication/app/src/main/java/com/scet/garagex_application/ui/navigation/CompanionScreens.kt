package com.scet.garagex_application.ui.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.CreatePaymentOrderRequest
import com.scet.garagex_application.data.remote.dto.StoreOrderDto
import com.scet.garagex_application.data.remote.dto.StoreOrderItemPayload
import com.scet.garagex_application.data.remote.dto.VerifyPaymentRequest
import com.scet.garagex_application.data.remote.dto.WalletPayRequest
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import com.scet.garagex_application.ui.theme.*
import com.scet.garagex_application.ui.utils.RazorpayPaymentBridge
import com.scet.garagex_application.ui.utils.findActivity
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen() {
    val context = LocalContext.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Help & Support", fontWeight = FontWeight.Bold, color = DeepBurgundyPrimary) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmCreamSurface)
            )
        },
        containerColor = WarmCreamBackground
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = WarmCreamSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "24x7 Customer Helpline",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Call us for repair estimates, slot rescheduling, or warranty queries.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+919876543210"))
                                runCatching { context.startActivity(dialIntent) }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            "Unable to open phone dialer",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Call +91 98765 43210")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Frequently Asked Questions",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            val faqs = listOf(
                "How does the ₹1,500 GarejX Money work?" to "Your welcome credits can be applied at checkout for any service booking, invoice, or GoStore order.",
                "Is there warranty on spare parts?" to "Yes, all OEM and OES spare parts fitted by GarejX workshops carry a 1-year / 10,000 km warranty.",
                "How do I track my vehicle live?" to "Once the mechanic begins work, the live stepped progress tracker updates your status in real-time."
            )

            items(faqs.size) { idx ->
                val (q, a) = faqs[idx]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = WarmCreamSurface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = q, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DeepBurgundyPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = a, fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

data class StoreProduct(
    val name: String,
    val category: String,
    val price: String,
    val priceValue: Double,
    val rating: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoStoreScreen() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()

    val storeItems = remember {
        listOf(
            StoreProduct("Castrol EDGE 5W-40 Synthetic Oil (4L)", "Engine Oil", "₹ 2,850", 2850.0, "4.8 ★", Icons.Default.Build),
            StoreProduct("Bosch Clear Advantage Wiper Set", "Wipers", "₹ 849", 849.0, "4.7 ★", Icons.Default.DirectionsCar),
            StoreProduct("70mai Dash Cam 1S FHD 1080P", "Electronics", "₹ 3,999", 3999.0, "4.9 ★", Icons.Default.Videocam),
            StoreProduct("Qubo Smart Tyre Inflator (150 PSI)", "Emergency", "₹ 2,699", 2699.0, "4.8 ★", Icons.Default.Speed),
            StoreProduct("Ambi Pur Car Fragrance Gel (Aqua)", "Fragrance", "₹ 299", 299.0, "4.6 ★", Icons.Default.Spa),
            StoreProduct("3M Microfiber Detailing Cloth (4-Pack)", "Car Care", "₹ 449", 449.0, "4.9 ★", Icons.Default.CleaningServices),
            StoreProduct("Portronics 15W Car Mobile Mount", "Accessories", "₹ 1,199", 1199.0, "4.7 ★", Icons.Default.PhoneAndroid),
            StoreProduct("Wipro High-Power Car Vacuum Cleaner", "Car Care", "₹ 1,599", 1599.0, "4.6 ★", Icons.Default.ElectricalServices)
        )
    }

    val cart = remember { mutableStateMapOf<String, Int>() }
    var isCheckingOut by remember { mutableStateOf(false) }
    var orderBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var showOrdersSheet by remember { mutableStateOf(false) }
    var couponCodeInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<String?>(null) }
    var couponDiscount by remember { mutableStateOf(0.0) }
    var couponStatusMsg by remember { mutableStateOf<String?>(null) }

    val totalItemsCount = cart.values.sum()
    val rawTotalAmount = storeItems.sumOf { item -> (cart[item.name] ?: 0) * item.priceValue }
    val totalAmount = (rawTotalAmount - couponDiscount).coerceAtLeast(1.0)

    fun buildPayloadItems(): List<StoreOrderItemPayload> {
        return storeItems.mapNotNull { item ->
            val qty = cart[item.name] ?: 0
            if (qty > 0) StoreOrderItemPayload(name = item.name, category = item.category, price = item.priceValue, quantity = qty)
            else null
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("GoStore Car Accessories", fontWeight = FontWeight.Bold, color = DeepBurgundyPrimary, fontSize = 18.sp)
                        Text("100% Genuine Auto Parts & Care", fontSize = 11.sp, color = TextSecondary)
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                actions = {
                    TextButton(onClick = { showOrdersSheet = true }) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = DeepBurgundyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("My Orders", color = DeepBurgundyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmCreamSurface)
            )
        },
        bottomBar = {
            if (totalItemsCount > 0) {
                Surface(
                    color = WarmCreamSurface,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = couponCodeInput,
                                onValueChange = { couponCodeInput = it.uppercase().take(24); couponStatusMsg = null },
                                placeholder = { Text("Enter promo code", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val code = couponCodeInput.trim()
                                    if (code.isBlank()) return@TextButton
                                    scope.launch {
                                        val res = runCatching { RetrofitClient.apiService.validateCoupon(code, rawTotalAmount) }.getOrNull()
                                        if (res?.isSuccessful == true && res.body()?.success == true) {
                                            val b = res.body()!!
                                            appliedCoupon = b.code
                                            couponDiscount = b.discount
                                            couponStatusMsg = b.message
                                        } else {
                                            appliedCoupon = null
                                            couponDiscount = 0.0
                                            couponStatusMsg = "Invalid or ineligible coupon"
                                        }
                                    }
                                }
                            ) {
                                Text("Apply", color = DeepBurgundyPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        if (!couponStatusMsg.isNullOrBlank()) {
                            Text(
                                text = couponStatusMsg!!,
                                fontSize = 11.sp,
                                color = if (couponDiscount > 0) EmeraldBadgeGreen else MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$totalItemsCount item(s) in cart",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Total: ₹ ${totalAmount.toInt()}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepBurgundyPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isCheckingOut,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val items = buildPayloadItems()
                                    if (items.isEmpty()) return@OutlinedButton
                                    scope.launch {
                                        isCheckingOut = true
                                        errorBanner = null
                                        try {
                                            val res = RetrofitClient.apiService.payWithWallet(
                                                WalletPayRequest(purpose = "GOSTORE", items = items, couponCode = appliedCoupon)
                                            )
                                            if (res.isSuccessful && res.body()?.success == true) {
                                                val oid = res.body()?.storeOrderId?.takeLast(6)?.uppercase() ?: "OK"
                                                cart.clear()
                                                appliedCoupon = null
                                                couponDiscount = 0.0
                                                couponCodeInput = ""
                                                orderBanner = "✓ Order #$oid placed via GarejX Wallet!"
                                                GarejXNotificationHelper.syncAndNotify(context)
                                            } else {
                                                val raw = res.errorBody()?.string()
                                                errorBanner = try {
                                                    if (!raw.isNullOrEmpty()) JSONObject(raw).optString("message", "Wallet checkout failed") else "Wallet checkout failed"
                                                } catch (_: Exception) { "Wallet checkout failed" }
                                            }
                                        } catch (e: Exception) {
                                            errorBanner = e.localizedMessage ?: "Network error"
                                        } finally {
                                            isCheckingOut = false
                                        }
                                    }
                                }
                            ) {
                                Text("Pay Wallet", fontSize = 12.sp, color = DeepBurgundyPrimary)
                            }
                            Button(
                                enabled = !isCheckingOut,
                                modifier = Modifier.weight(1.3f),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary),
                                onClick = {
                                    val items = buildPayloadItems()
                                    if (items.isEmpty()) return@Button
                                    if (activity == null) {
                                        Toast.makeText(context, "Unable to launch Razorpay", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    scope.launch {
                                        isCheckingOut = true
                                        errorBanner = null
                                        try {
                                            val orderRes = RetrofitClient.apiService.createPaymentOrder(
                                                CreatePaymentOrderRequest(purpose = "GOSTORE", items = items, couponCode = appliedCoupon)
                                            )
                                            if (orderRes.isSuccessful && orderRes.body()?.success == true) {
                                                val order = orderRes.body()!!
                                                RazorpayPaymentBridge.startCheckout(
                                                    activity = activity,
                                                    keyId = order.keyId.orEmpty(),
                                                    orderId = order.orderId.orEmpty(),
                                                    amountInPaise = order.amount,
                                                    description = "GoStore Accessories ($totalItemsCount items)",
                                                    onSuccess = { rzpOrderId, rzpPaymentId, rzpSig ->
                                                        scope.launch {
                                                            try {
                                                                val vRes = RetrofitClient.apiService.verifyPayment(
                                                                    VerifyPaymentRequest(
                                                                        razorpayOrderId = rzpOrderId,
                                                                        razorpayPaymentId = rzpPaymentId,
                                                                        razorpaySignature = rzpSig,
                                                                        paymentId = order.paymentId
                                                                    )
                                                                )
                                                                if (vRes.isSuccessful && vRes.body()?.success == true) {
                                                                    val oid = vRes.body()?.storeOrderId?.takeLast(6)?.uppercase() ?: "OK"
                                                                    cart.clear()
                                                                    orderBanner = "✓ Order #$oid confirmed via Razorpay!"
                                                                    GarejXNotificationHelper.syncAndNotify(context)
                                                                } else {
                                                                    errorBanner = "Payment verification failed."
                                                                }
                                                            } catch (e: Exception) {
                                                                errorBanner = e.localizedMessage ?: "Verification error"
                                                            } finally {
                                                                isCheckingOut = false
                                                            }
                                                        }
                                                    },
                                                    onError = { err ->
                                                        isCheckingOut = false
                                                        errorBanner = err
                                                    }
                                                )
                                            } else {
                                                isCheckingOut = false
                                                val raw = orderRes.errorBody()?.string()
                                                errorBanner = try {
                                                    if (!raw.isNullOrEmpty()) JSONObject(raw).optString("message", "Unable to start payment") else "Unable to start payment"
                                                } catch (_: Exception) { "Unable to start payment" }
                                            }
                                        } catch (e: Exception) {
                                            isCheckingOut = false
                                            errorBanner = e.localizedMessage ?: "Network error"
                                        }
                                    }
                                }
                            ) {
                                Text(if (isCheckingOut) "Processing..." else "Pay Razorpay", fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        },
        containerColor = WarmCreamBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(14.dp)
        ) {
            if (orderBanner != null) {
                Surface(
                    color = BadgeContainerGreen,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = orderBanner ?: "",
                        color = EmeraldBadgeGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            if (errorBanner != null) {
                Surface(
                    color = StatusErrorRed.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = errorBanner ?: "",
                        color = StatusErrorRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(storeItems) { item ->
                    val qty = cart[item.name] ?: 0
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = WarmCreamSurface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .background(WarmCreamSurfaceVariant, shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.name,
                                    tint = DeepBurgundyPrimary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Surface(
                                    color = WarmCreamSurface.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = item.rating,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = item.category.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                                letterSpacing = 0.5.sp
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = item.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 2,
                                minLines = 2
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.price,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepBurgundyPrimary
                                )
                                if (qty == 0) {
                                    Button(
                                        onClick = {
                                            orderBanner = null
                                            cart[item.name] = 1
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepBurgundyPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(28.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Add", fontSize = 11.sp, color = DeepBurgundyOnPrimary)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = WarmCreamSurfaceVariant
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        if (qty <= 1) cart.remove(item.name) else cart[item.name] = qty - 1
                                                    },
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Less", modifier = Modifier.size(14.dp))
                                                }
                                                Text(
                                                    text = "$qty",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                )
                                                IconButton(
                                                    onClick = { cart[item.name] = qty + 1 },
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "More", modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOrdersSheet) {
        StoreOrdersModalSheet(onDismiss = { showOrdersSheet = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreOrdersModalSheet(onDismiss: () -> Unit) {
    var orders by remember { mutableStateOf<List<StoreOrderDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        runCatching {
            val res = RetrofitClient.apiService.getStoreOrders()
            if (res.isSuccessful && res.body()?.success == true) {
                orders = res.body()!!.orders
            }
        }
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WarmCreamBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "My GoStore Orders",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DeepBurgundyPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeepBurgundyPrimary)
                }
            } else if (orders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No GoStore orders placed yet", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(orders.size) { idx ->
                        val o = orders[idx]
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = WarmCreamSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Order #${o.id.takeLast(6).uppercase()}",
                                        fontWeight = FontWeight.Bold,
                                        color = DeepBurgundyPrimary
                                    )
                                    Surface(
                                        color = if (o.status == "DELIVERED") BadgeContainerGreen else WarmCreamSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = o.status,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (o.status == "DELIVERED") EmeraldBadgeGreen else DeepBurgundyPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = o.items.joinToString(", ") { "${it.name} x${it.quantity}" },
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${o.paymentMethod} • ${o.createdAt?.take(10) ?: ""}",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "₹${o.totalAmount.toInt()}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
