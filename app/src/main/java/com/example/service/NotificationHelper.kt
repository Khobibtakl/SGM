package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object NotificationHelper {
    private const val CHANNEL_ID = "spin_ghar_alerts_channel"
    private const val CHANNEL_NAME = "Spin Ghar Mobile Alerts"

    fun initNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for Spin Ghar Mobile items, debts, and ledger updates"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showItemAddedNotification(context: Context, itemName: String, customerName: String, price: Double, time: String) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val priceStr = if (price > 0) "$price AFN" else "Registered"
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Spin Ghar Mobile • $itemName")
                .setContentText("Added for $customerName: $priceStr at $time")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Item '$itemName' ($priceStr) recorded for customer '$customerName' at $time."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

            manager.notify((System.currentTimeMillis() % 100000).toInt(), notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun showDebtNotification(context: Context, customerName: String, amount: Double, reason: String) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Spin Ghar Mobile • Debt Alert")
                .setContentText("Debt of $amount AFN recorded for $customerName")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Debtor: $customerName\nAmount: $amount AFN\nReason: $reason"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

            manager.notify((System.currentTimeMillis() % 100000).toInt(), notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
