package com.example.mygymtracker.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.mygymtracker.MainActivity
import com.example.mygymtracker.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class RestTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = RestTimerManager.getInstance(applicationContext)

        when (intent?.action) {
            ACTION_PAUSE -> {
                manager.pause()
                updateNotification(manager.remainingSeconds.value, isRunning = false)
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                manager.start()
            }
            ACTION_RESET -> {
                manager.reset()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val notification = buildNotification(
            remainingSec = manager.remainingSeconds.value,
            isRunning = manager.isRunning.value
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        observerJob?.cancel()
        observerJob = serviceScope.launch {
            manager.remainingSeconds.collectLatest { sec ->
                val running = manager.isRunning.value
                if (sec <= 0 && !running) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    updateNotification(sec, running)
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun updateNotification(remainingSec: Int, isRunning: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(remainingSec, isRunning))
    }

    private fun buildNotification(remainingSec: Int, isRunning: Boolean): Notification {
        val minutes = remainingSec / 60
        val seconds = remainingSec % 60
        val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TIMER, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = Intent(this, RestTimerService::class.java).apply {
            action = if (isRunning) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            101,
            toggleActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetActionIntent = Intent(this, RestTimerService::class.java).apply {
            action = ACTION_RESET
        }
        val resetPendingIntent = PendingIntent.getService(
            this,
            102,
            resetActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusLabel = if (isRunning) "Przerwa / Rest: $formattedTime" else "Pauza / Paused: $formattedTime"
        val toggleLabel = if (isRunning) "Pauza / Pause" else "Start"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("MyGymTracker")
            .setContentText(statusLabel)
            .setOnlyAlertOnce(true)
            .setOngoing(isRunning)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(0, toggleLabel, togglePendingIntent)
            .addAction(0, "Reset", resetPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Stoper przerwy / Rest Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Odliczanie czasu przerwy między seriami"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "rest_timer_channel"
        const val NOTIFICATION_ID = 4012
        const val EXTRA_OPEN_TIMER = "extra_open_timer"

        const val ACTION_START = "com.example.mygymtracker.TIMER_START"
        const val ACTION_PAUSE = "com.example.mygymtracker.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.mygymtracker.TIMER_RESUME"
        const val ACTION_RESET = "com.example.mygymtracker.TIMER_RESET"
        const val ACTION_STOP_SERVICE = "com.example.mygymtracker.TIMER_STOP_SERVICE"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }
    }
}