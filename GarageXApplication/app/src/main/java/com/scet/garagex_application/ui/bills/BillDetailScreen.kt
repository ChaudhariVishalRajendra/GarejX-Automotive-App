package com.scet.garagex_application.ui.bills

import androidx.compose.ui.graphics.Color
import android.widget.Toast
import androidx.compose.foundation.background
import com.scet.garagex_application.ui.utils.findActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import com.scet.garagex_application.ui.utils.InvoicePdfGenerator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import com.scet.garagex_application.ui.notifications.GarejXNotificationHelper
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scet.garagex_application.data.remote.dto.BillDto
import com.scet.garagex_application.ui.theme.DeepBurgundy
import com.scet.garagex_application.ui.theme.MutedSageGrey
import com.scet.garagex_application.ui.theme.StatusCompleted
import com.scet.garagex_application.ui.theme.StatusPending
import com.scet.garagex_application.ui.theme.WarmCreamBeige

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailScreen(
    billId: String,
    viewModel: BillsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(billId) {
        viewModel.loadBillDetail(context, billId)
    }

    LaunchedEffect(uiState.paymentSuccess) {
        if (uiState.paymentSuccess) {
            GarejXNotificationHelper.syncAndNotify(context)
        }
    }

    val bill = uiState.currentBill

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Itemized Receipt",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepBurgundy
                )
            )
        },
        containerColor = WarmCreamBeige
    ) { innerPadding ->
        if (uiState.isDetailLoading || bill == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DeepBurgundy)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "GarejX Workshop",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepBurgundy
                                    )
                                    Text(
                                        text = "Automotive Care & Diagnostics",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageGrey
                                    )
                                }

                                Surface(
                                    color = if (bill.isPaid()) StatusCompleted.copy(alpha = 0.15f) else StatusPending.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (bill.isPaid()) "PAID" else "PENDING",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bill.isPaid()) StatusCompleted else StatusPending
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Invoice Number:", color = MutedSageGrey, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "#INV-${bill.getEffectiveId().takeLast(8).uppercase()}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Date:", color = MutedSageGrey, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    bill.createdAt?.take(10) ?: "Today",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Spare Parts & Labor Breakdown",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = DeepBurgundy
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Item", fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall)
                                Text("Qty", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text("Price", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text("Total", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))

                            bill.items?.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.name, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall)
                                    Text("${item.quantity}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    Text("₹${item.price.toInt()}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    Text("₹${(item.total ?: (item.quantity * item.price)).toInt()}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal:", color = MutedSageGrey)
                                Text("₹${bill.subtotal?.toInt() ?: 0}", fontWeight = FontWeight.Medium)
                            }
                            if ((bill.tax ?: 0.0) > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tax (GST):", color = MutedSageGrey)
                                    Text("+₹${bill.tax?.toInt() ?: 0}", fontWeight = FontWeight.Medium)
                                }
                            }
                            if ((bill.discount ?: 0.0) > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Discount:", color = MutedSageGrey)
                                    Text("-₹${bill.discount?.toInt() ?: 0}", color = StatusCompleted, fontWeight = FontWeight.Medium)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = DeepBurgundy, thickness = 2.dp)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Grand Total",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepBurgundy
                                )
                                Text(
                                    text = "₹${bill.grandTotal?.toInt() ?: 0}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepBurgundy
                                )
                            }
                        }
                    }
                }

                if (uiState.errorMessage != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.errorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (uiState.paymentMessage != null) {
                    item {
                        Surface(
                            color = StatusCompleted.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.paymentMessage ?: "",
                                color = StatusCompleted,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (!bill.isPaid()) {
                    item {
                        val activity = context.findActivity()
                        Button(
                            onClick = {
                                if (activity != null) {
                                    viewModel.startRazorpayBillPayment(activity, bill)
                                } else {
                                    Toast.makeText(context, "Unable to open checkout screen.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !uiState.isProcessingPayment,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepBurgundy,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Payment, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isProcessingPayment) "Processing Payment..." else "Pay Online (Razorpay / UPI / Card)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { viewModel.payBillWithWallet(context, bill.getEffectiveId()) },
                            enabled = !uiState.isProcessingPayment,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = DeepBurgundy)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pay with GarejX Money Wallet", color = DeepBurgundy, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    item {
                        TextButton(
                            onClick = { viewModel.markBillPaid(context, bill.getEffectiveId()) },
                            enabled = !uiState.isProcessingPayment,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Mark Cash Paid at Workshop", color = MutedSageGrey)
                        }
                    }
                } else {
                    item {
                        Surface(
                            color = StatusCompleted.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusCompleted
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "This bill has been fully settled.",
                                    color = StatusCompleted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            InvoicePdfGenerator.generateAndShareInvoice(context, bill)
                                .onFailure {
                                    Toast.makeText(context, "Unable to generate PDF receipt", Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = DeepBurgundy)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download / Share PDF Invoice", color = DeepBurgundy, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
