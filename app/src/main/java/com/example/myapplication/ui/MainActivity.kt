package com.example.myapplication.ui

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.Meeting
import com.example.myapplication.data.MeetingDatabase
import com.example.myapplication.notifications.MeetingNotificationReceiver
import com.example.myapplication.sensors.SensorForegroundService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    private lateinit var db: MeetingDatabase
    private val channelId = "meeting_channel"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createNotificationChannel()
        startService(Intent(this, SensorForegroundService::class.java))
        db = MeetingDatabase.getDatabase(applicationContext)

        // --- Automatyczne usuwanie przeszłych spotkań przy starcie ---
        lifecycleScope.launch {
            db.meetingDao().deletePastMeetings(System.currentTimeMillis())
        }

        setContent {
            val meetings = remember { mutableStateListOf<Meeting>() }

            LaunchedEffect(Unit) {
                // Pobieranie spotkań i czyszczenie przeszłych przy każdym odświeżeniu
                db.meetingDao().getAllMeetingsFlow().collect { list ->
                    // Usuń przeszłe spotkania
                    val now = System.currentTimeMillis()
                    list.filter { it.endTime <= now }.forEach { db.meetingDao().delete(it) }

                    meetings.clear()
                    meetings.addAll(list.filter { it.endTime > now })
                }
            }

            MainScreen(
                meetings = meetings,
                onAddMeeting = { meeting ->
                    lifecycleScope.launch {
                        val newId = db.meetingDao().insert(meeting)
                        val savedMeeting = meeting.copy(id = newId.toInt())
                        scheduleNotifications(savedMeeting)
                    }
                },
                onUpdateMeeting = { meeting ->
                    lifecycleScope.launch { db.meetingDao().update(meeting) }
                },
                onDeleteMeeting = { meeting ->
                    lifecycleScope.launch { db.meetingDao().delete(meeting) }
                }
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Spotkania",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun scheduleNotifications(meeting: Meeting) {
        val alarm = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // --- START Notification ---
        val startIntent = Intent(this, MeetingNotificationReceiver::class.java).apply {
            putExtra("title", meeting.title)
            putExtra("text", "Spotkanie właśnie się zaczyna!")
            putExtra("meetingId", meeting.id)
        }

        val startPending = PendingIntent.getBroadcast(
            this,
            meeting.id ?: 0,
            startIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarm.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            meeting.startTime,
            startPending
        )

        // --- END Notification ---
        val endIntent = Intent(this, MeetingNotificationReceiver::class.java).apply {
            putExtra("title", meeting.title)
            putExtra("text", "Spotkanie zakończone!")
            putExtra("meetingId", meeting.id)
            putExtra("removeAfterEnd", true) // aby usunąć po zakończeniu
        }

        val endPending = PendingIntent.getBroadcast(
            this,
            (meeting.id ?: 0) + 1000000,
            endIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarm.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            meeting.endTime,
            endPending
        )
    }
}
