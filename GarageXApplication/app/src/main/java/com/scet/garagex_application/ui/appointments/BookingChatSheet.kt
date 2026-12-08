package com.scet.garagex_application.ui.appointments

import com.scet.garagex_application.ui.theme.WarmCreamSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.BookingMessageDto
import com.scet.garagex_application.data.remote.dto.SendMessageRequest
import com.scet.garagex_application.ui.components.drawLazyVerticalScrollbar
import com.scet.garagex_application.ui.theme.DeepBurgundyPrimary
import com.scet.garagex_application.ui.theme.TextPrimary
import com.scet.garagex_application.ui.theme.TextSecondary
import com.scet.garagex_application.ui.theme.WarmCreamBackground
import com.scet.garagex_application.ui.theme.WarmCreamOutline
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingChatSheet(
    appointmentId: String,
    currentUserRole: String,
    partnerTitle: String,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    var messages by remember { mutableStateOf<List<BookingMessageDto>>(emptyList()) }
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }

    suspend fun fetchMessages() {
        runCatching {
            val res = RetrofitClient.apiService.getBookingMessages(appointmentId)
            if (res.isSuccessful && res.body()?.success == true) {
                messages = res.body()!!.messages
            }
        }
        isLoading = false
    }

    LaunchedEffect(appointmentId, lifecycleOwner) {
        fetchMessages()
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(8_000L)
                fetchMessages()
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WarmCreamBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = null,
                    tint = DeepBurgundyPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Chat with $partnerTitle",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepBurgundyPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeepBurgundyPrimary)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 340.dp)
                        .drawLazyVerticalScrollbar(listState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No messages yet. Say hello!", color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderRole.equals(currentUserRole, ignoreCase = true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMine) DeepBurgundyPrimary else Color.White,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.widthIn(max = 260.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = if (isMine) "You" else msg.senderName,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMine) Color.White.copy(alpha = 0.8f) else DeepBurgundyPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = msg.text,
                                            fontSize = 13.sp,
                                            color = if (isMine) Color.White else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(500) },
                    placeholder = { Text("Type a message...", fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = WarmCreamSurface,
                        unfocusedContainerColor = WarmCreamSurface,
                        focusedBorderColor = DeepBurgundyPrimary,
                        unfocusedBorderColor = WarmCreamOutline
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    enabled = !isSending && inputText.trim().isNotEmpty(),
                    onClick = {
                        val txt = inputText.trim()
                        if (txt.isEmpty()) return@IconButton
                        coroutineScope.launch {
                            isSending = true
                            val res = runCatching {
                                RetrofitClient.apiService.sendBookingMessage(
                                    appointmentId,
                                    SendMessageRequest(txt)
                                )
                            }.getOrNull()
                            if (res?.isSuccessful == true && res.body()?.message != null) {
                                inputText = ""
                                messages = messages + res.body()!!.message!!
                            }
                            isSending = false
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(DeepBurgundyPrimary, RoundedCornerShape(23.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
