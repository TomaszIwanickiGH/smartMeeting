package com.example.myapplication.sensors

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.myapplication.data.MeetingDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class SensorForegroundService : Service(), SensorEventListener {

    private val channelId = "smartmeeting_channel"
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null

    private val coroutineScope = CoroutineScope(Dispatchers.IO)
    private lateinit var db: MeetingDatabase
    private var isSilent = false

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var isFlat = false
    private var isCovered = false

    private val handler = Handler(Looper.getMainLooper())
    private val checkMeetingRunnable = object : Runnable {
        override fun run() {
            checkMeetingStatus()
            handler.postDelayed(this, 5000) // sprawdzaj co 5s
        }
    }

    // Shake detection
    private var shakeThreshold = 15f
    private var lastShakeTime = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundServiceNotification()

        db = MeetingDatabase.getDatabase(applicationContext)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        proximitySensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }

        handler.post(checkMeetingRunnable)
    }

    private fun startForegroundServiceNotification() {
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("SmartMeeting")
            .setContentText("Monitoring telefonu aktywny")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
        startForeground(1, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "SmartMeeting", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> handleAccelerometer(event)
            Sensor.TYPE_PROXIMITY -> handleProximity(event)
        }
    }

    private fun handleAccelerometer(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        isFlat = z > 9f
        checkFlatOrCovered()

        // Shake
        val acceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val now = System.currentTimeMillis()
        if (acceleration > shakeThreshold && now - lastShakeTime > 2000) {
            lastShakeTime = now
            toggleSilentByShake()
        }

        lastX = x
        lastY = y
        lastZ = z
    }

    private fun handleProximity(event: SensorEvent) {
        isCovered = event.values[0] < (proximitySensor?.maximumRange ?: 5f)
        checkFlatOrCovered()
    }

    private fun checkFlatOrCovered() {
        if ((isFlat || isCovered) && isSilent) {
            // tylko dodatkowy trigger, nic nie zmieniamy jeśli tryb już aktywny
            Log.d("SmartMeeting", "Telefon płasko/zakryty, tryb silent już aktywny")
        }
    }

    private fun toggleSilentByShake() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val newMode = if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL)
            AudioManager.RINGER_MODE_VIBRATE
        else
            AudioManager.RINGER_MODE_NORMAL

        audioManager.ringerMode = newMode
        isSilent = newMode == AudioManager.RINGER_MODE_VIBRATE
        Log.d("SmartMeeting", "TRYB PRZEŁĄCZONY GESTEM: ${if (isSilent) "WIBRACJE" else "NORMALNY"}")
    }

    private fun checkMeetingStatus() {
        coroutineScope.launch {
            val now = System.currentTimeMillis()
            val meetings = db.meetingDao().getAllMeetingsFlow()
            meetings.collect { list ->
                val ongoing = list.filter { it.startTime <= now && it.endTime >= now }
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

                if (ongoing.isNotEmpty() && !isSilent) {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    isSilent = true
                    Log.d("SmartMeeting", "Tryb cichy/wibracja WŁĄCZONY (spotkanie rozpoczęte)")
                } else if (ongoing.isEmpty() && isSilent) {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    isSilent = false
                    Log.d("SmartMeeting", "Tryb cichy/wibracja WYŁĄCZONY (spotkanie zakończone)")
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkMeetingRunnable)
        sensorManager.unregisterListener(this)
    }
}
