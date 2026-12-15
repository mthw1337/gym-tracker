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
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.mygymtracker.MainActivity
import com.example.mygymtracker.R
import java.util.Locale

class RestTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = RestTimerManager.getInstance(applicationContext)

        when (intent?.action) {
            ACTION_PAUSE -> {
                manager.pause()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                manager.start()
                return START_NOT_STICKY
            }
            ACTION_ADD_30 -> {
                manager.addSeconds(30)
                return START_NOT_STICKY
            }
            ACTION_RESET, ACTION_DISMISS_FINISHED -> {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(FINISHED_NOTIFICATION_ID)
                manager.reset()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_NOTIFY_FINISHED -> {
                showFinishedNotification()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val state = manager.state.value
                val notification = buildOngoingNotification(state)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceCompat.startForeground(
                        this,
                        ONGOING_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(ONGOING_NOTIFICATION_ID, notification)
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun stopForegroundAndSelf() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun buildOngoingNotification(state: RestTimerState): Notification {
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

        val mins = state.remainingSeconds / 60
        val secs = state.remainingSeconds % 60
        val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

        val builder = NotificationCompat.Builder(this, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (state.isRunning) "Przerwa treningowa" else "Przerwa wstrzymana ($formattedTime)")
            .setContentText(if (state.isRunning) "Pozostały czas odpoczynku" else "Dotknij, aby wznowić")
            .setContentIntent(contentPendingIntent)
            .setOngoing(state.isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (state.isRunning && state.endEpochMillis != null) {
            builder
                .setWhen(state.endEpochMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)

            val pausePi = serviceActionPendingIntent(ACTION_PAUSE, 101)
            val add30Pi = serviceActionPendingIntent(ACTION_ADD_30, 102)
            val resetPi = serviceActionPendingIntent(ACTION_RESET, 103)

            builder
                .addAction(0, "Pauza", pausePi)
                .addAction(0, "+30s", add30Pi)
                .addAction(0, "Reset", resetPi)
        } else {
            builder.setShowWhen(false)
            val resumePi = serviceActionPendingIntent(ACTION_RESUME, 104)
            val resetPi = serviceActionPendingIntent(ACTION_RESET, 105)
            builder
                .addAction(0, "Wznów", resumePi)
                .addAction(0, "Reset", resetPi)
        }

        return builder.build()
    }

    private fun showFinishedNotification() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TIMER, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            200,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPi = serviceActionPendingIntent(ACTION_DISMISS_FINISHED, 201)

        val notification = NotificationCompat.Builder(this, CHANNEL_FINISHED_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Koniec przerwy!")
            .setContentText("Czas na kolejną serię 💪")
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "OK", dismissPi)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(FINISHED_NOTIFICATION_ID, notification)
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, RestTimerService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val ongoingChannel = NotificationChannel(
                CHANNEL_ONGOING_ID,
                "Aktywny stoper przerw",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Wyświetla odliczanie przerwy między seriami"
                setShowBadge(false)
            }

            val finishedChannel = NotificationChannel(
                CHANNEL_FINISHED_ID,
                "Koniec przerwy treningowej",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Powiadomienie o zakończeniu odliczania przerwy"
                enableVibration(false) // Wibrację obsługuje RestTimerManager zgodnie z ustawieniem użytkownika
                setSound(null, null)   // Dźwięk obsługuje RestTimerManager zgodnie z ustawieniem użytkownika
            }

            nm.createNotificationChannel(ongoingChannel)
            nm.createNotificationChannel(finishedChannel)
        }
    }

    companion object {
        const val EXTRA_OPEN_TIMER = "extra_open_timer"

        private const val CHANNEL_ONGOING_ID = "rest_timer_ongoing_channel"
        private const val CHANNEL_FINISHED_ID = "rest_timer_finished_channel"
        private const val ONGOING_NOTIFICATION_ID = 3001
        private const val FINISHED_NOTIFICATION_ID = 3002

        private const val ACTION_START_OR_UPDATE = "com.example.mygymtracker.action.TIMER_UPDATE"
        private const val ACTION_NOTIFY_FINISHED = "com.example.mygymtracker.action.TIMER_FINISHED"
        private const val ACTION_PAUSE = "com.example.mygymtracker.action.TIMER_PAUSE"
        private const val ACTION_RESUME = "com.example.mygymtracker.action.TIMER_RESUME"
        private const val ACTION_ADD_30 = "com.example.mygymtracker.action.TIMER_ADD_30"
        private const val ACTION_RESET = "com.example.mygymtracker.action.TIMER_RESET"
        private const val ACTION_DISMISS_FINISHED = "com.example.mygymtracker.action.TIMER_DISMISS"

        fun startOrUpdate(context: Context) {
            val appCtx = context.applicationContext
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(FINISHED_NOTIFICATION_ID)

            val intent = Intent(appCtx, RestTimerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Exception) {
            }
        }

        fun notifyFinished(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, RestTimerService::class.java).apply {
                action = ACTION_NOTIFY_FINISHED
            }
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(FINISHED_NOTIFICATION_ID)
            appCtx.stopService(Intent(appCtx, RestTimerService::class.java))
        }
    }
}