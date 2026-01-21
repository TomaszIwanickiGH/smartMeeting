package com.example.myapplication.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object NotificationUtils {

    private const val CHANNEL_ID = "smart_meeting_channel"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.let {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Smart Meeting",
                    NotificationManager.IMPORTANCE_LOW
                )
                it.createNotificationChannel(channel)
            }
        }
    }

    fun buildForegroundNotification(context: Context): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("SmartMeeting aktywny")
            .setContentText("Monitoruję położenie telefonu")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .build()
    }
}
