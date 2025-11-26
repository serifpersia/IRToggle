package com.example.irtoggle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class IRBlasterService : Service() {

    private var irJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val NOTIFICATION_ID = 1
    private val CHANNEL_ID = "IRBlasterServiceChannel"

    override fun onCreate() {
        super.onCreate()
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IRToggle::PartialWakeLock")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)

        Log.d("IRBlasterService", "Service starting.")
        startIrTransmission()

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("IRBlasterService", "Service stopping.")
        stopIrTransmission()
    }

    private fun startIrTransmission() {
        if (irJob?.isActive == true) {
            Log.d("IRBlasterService", "Transmission job already active.")
            return
        }

        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire(3600*1000) // Acquire with a timeout, e.g., 1 hour
            Log.d("IRBlasterService", "WakeLock acquired.")
        }

        val irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        if (irManager?.hasIrEmitter() != true) {
            Log.e("IRBlasterService", "No IR Emitter found.")
            stopSelf() // Stop the service if there's no hardware
            return
        }

        val frequency = 38000
        val pattern = intArrayOf(1_500_000, 1)

        irJob = CoroutineScope(Dispatchers.Default).launch {
            Log.d("IRBlasterService", "Coroutine started.")
            while (isActive) {
                try {
                    irManager.transmit(frequency, pattern)
                } catch (e: Exception) {
                    Log.e("IRBlasterService", "Error in transmission loop", e)
                    break
                }
            }
        }
    }

    private fun stopIrTransmission() {
        irJob?.cancel()
        irJob = null
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
            Log.d("IRBlasterService", "WakeLock released.")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "IR Blaster Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("IR Blaster Active")
            .setContentText("Transmitting IR signal for head tracking.")
            // Using a built-in Android icon because adaptive icons like ic_launcher_foreground are not allowed here.
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
    }


    override fun onBind(intent: Intent?): IBinder? {
        return null // We don't provide binding, so return null
    }
}