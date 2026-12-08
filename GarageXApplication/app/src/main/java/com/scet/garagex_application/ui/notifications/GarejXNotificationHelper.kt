package com.scet.garagex_application.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.scet.garagex_application.MainActivity
import com.scet.garagex_application.R
import com.scet.garagex_application.data.local.OfflineCache
import com.scet.garagex_application.data.local.TokenManager
import com.scet.garagex_application.data.remote.RetrofitClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GarejXNotificationHelper {

    const val CHANNEL_ID = "garejx_service_updates"
    private const val CHANNEL_NAME = "Service & Booking Updates"
    private const val CHANNEL_DESC = "Notifications for bookings, mechanic progress, invoices, and payments"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun showSystemNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
    ) {
        val tokenManager = TokenManager(context.applicationContext)
        if (!tokenManager.getNotificationsEnabledSync()) return
        if (!hasNotificationPermission(context)) return

        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            pendingFlags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    suspend fun syncAndNotify(context: Context): Int {
        val appCtx = context.applicationContext
        val tokenManager = TokenManager(appCtx)
        val token = tokenManager.getStoredToken()
        if (token.isNullOrBlank()) return 0

        val notificationsAllowed = tokenManager.getNotificationsEnabledSync()
        checkLocalVehicleReminders(appCtx, tokenManager, notificationsAllowed)

        return try {
            val res = RetrofitClient.getApiService(appCtx).getPendingNotifications(markDelivered = true)
            if (res.isSuccessful && res.body()?.success == true) {
                val body = res.body()!!
                if (notificationsAllowed && hasNotificationPermission(appCtx)) {
                    for ((index, item) in body.notifications.withIndex()) {
                        val notifId = if (item.id.isNotBlank()) {
                            item.id.hashCode()
                        } else {
                            ((System.currentTimeMillis() + index) and 0x7FFFFFFF).toInt()
                        }
                        showSystemNotification(
                            context = appCtx,
                            title = item.title,
                            message = item.message,
                            notificationId = notifId
                        )
                    }
                }
                body.unreadCount
            } else {
                0
            }
        } catch (_: Exception) {
            0
        }
    }

    private suspend fun checkLocalVehicleReminders(
        context: Context,
        tokenManager: TokenManager,
        allowed: Boolean
    ) {
        if (!allowed || !hasNotificationPermission(context)) return
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ist }
        val todayStr = dayFmt.format(Date())
        if (tokenManager.getLastReminderDay() == todayStr) return

        val vehicles = OfflineCache.loadVehicles(context)
        if (vehicles.isEmpty()) return

        val nowMs = System.currentTimeMillis()
        val sevenDaysMs = 7L * 24 * 60 * 60 * 1000
        var notifiedAny = false

        for (v in vehicles) {
            val reminders = listOf(
                "Insurance" to v.insuranceExpiryDate,
                "PUC" to v.pucExpiryDate,
                "Next Service" to v.nextServiceDate
            )
            for ((label, iso) in reminders) {
                if (iso.isNullOrBlank()) continue
                val dateStr = iso.take(10)
                val targetMs = runCatching { dayFmt.parse(dateStr)?.time }.getOrNull() ?: continue
                if (targetMs <= nowMs + sevenDaysMs) {
                    val statusWord = if (targetMs < nowMs) "expired/overdue ($dateStr)" else "due on $dateStr"
                    showSystemNotification(
                        context = context,
                        title = "${v.vehicleNumber}: $label Reminder",
                        message = "Your ${v.brand} ${v.model} $label is $statusWord.",
                        notificationId = "${v.getEffectiveId()}_$label".hashCode()
                    )
                    notifiedAny = true
                }
            }
        }
        if (notifiedAny) {
            tokenManager.setLastReminderDay(todayStr)
        }
    }
}
