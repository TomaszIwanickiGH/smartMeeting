package com.example.myapplication.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.MeetingDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MeetingNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Spotkanie"
        val text = intent.getStringExtra("text") ?: ""
        val removeAfterEnd = intent.getBooleanExtra("removeAfterEnd", false)
        val meetingId = intent.getIntExtra("meetingId", 0)

        val builder = NotificationCompat.Builder(context, "meeting_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(meetingId, builder.build())

        // Usunięcie spotkania po zakończeniu
        if (removeAfterEnd) {
            val db = MeetingDatabase.getDatabase(context)
            CoroutineScope(Dispatchers.IO).launch {
                val meeting = db.meetingDao().getById(meetingId)
                meeting?.let { db.meetingDao().delete(it) }
            }
        }
    }
}

