package com.example.mygymtracker.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class RestTimerState(
    val totalSeconds: Int = 180,
    val remainingSeconds: Int = 180,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isCollapsed: Boolean = false,
    val isSoundEnabled: Boolean = false,
    val isVibrationEnabled: Boolean = true,
    val endEpochMillis: Long? = null
)

class RestTimerManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private var endRealtimeMillis: Long = 0L
    private var wakeLock: PowerManager.WakeLock? = null

    init {
        if (INSTANCE == null) {
            INSTANCE = this
        }
    }

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    val remainingSeconds: StateFlow<Int> = _state
        .map { it.remainingSeconds }
        .stateIn(scope, SharingStarted.Eagerly, _state.value.remainingSeconds)

    val isRunning: StateFlow<Boolean> = _state
        .map { it.isRunning }
        .stateIn(scope, SharingStarted.Eagerly, _state.value.isRunning)

    fun startPreset(seconds: Int) {
        pauseInternal(cancelAlarm = true, releaseLock = false)
        _state.update {
            it.copy(
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isFinished = false
            )
        }
        start()
    }

    fun setPreset(seconds: Int) {
        val wasRunning = _state.value.isRunning
        if (wasRunning) {
            pauseInternal(cancelAlarm = true, releaseLock = false)
        }
        _state.update {
            it.copy(
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isFinished = false,
                endEpochMillis = null
            )
        }
        if (wasRunning) {
            start()
        }
    }

    fun addSeconds(delta: Int) {
        val current = _state.value
        val baseRemaining = if (current.isRunning && endRealtimeMillis > 0L) {
            calculateRemainingSeconds(endRealtimeMillis)
        } else {
            current.remainingSeconds
        }
        val nextRemaining = (baseRemaining + delta).coerceAtLeast(0)
        val newTotal = if (nextRemaining > current.totalSeconds) nextRemaining else current.totalSeconds

        if (current.isRunning) {
            if (nextRemaining == 0) {
                completeTimer()
                return
            }
            val nowRealtime = SystemClock.elapsedRealtime()
            val nowEpoch = System.currentTimeMillis()
            endRealtimeMillis = nowRealtime + nextRemaining * 1000L
            val endEpoch = nowEpoch + nextRemaining * 1000L

            _state.update {
                it.copy(
                    totalSeconds = newTotal,
                    remainingSeconds = nextRemaining,
                    isFinished = false,
                    endEpochMillis = endEpoch
                )
            }
            scheduleExactAlarm(endRealtimeMillis)
            RestTimerService.startOrUpdate(appContext)
        } else {
            _state.update {
                it.copy(
                    totalSeconds = newTotal,
                    remainingSeconds = nextRemaining,
                    isFinished = false
                )
            }
        }
    }

    fun toggleCollapsed() {
        _state.update { it.copy(isCollapsed = !it.isCollapsed) }
    }

    fun toggleSound() {
        _state.update { it.copy(isSoundEnabled = !it.isSoundEnabled) }
    }

    fun toggleVibration() {
        _state.update { it.copy(isVibrationEnabled = !it.isVibrationEnabled) }
    }

    fun start() {
        val current = _state.value
        if (current.isRunning) return

        val startSeconds = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
        val nowRealtime = SystemClock.elapsedRealtime()
        val nowEpoch = System.currentTimeMillis()

        endRealtimeMillis = nowRealtime + startSeconds * 1000L
        val endEpoch = nowEpoch + startSeconds * 1000L

        _state.update {
            it.copy(
                remainingSeconds = startSeconds,
                isRunning = true,
                isFinished = false,
                endEpochMillis = endEpoch
            )
        }

        acquireWakeLock(startSeconds * 1000L + 5000L)
        scheduleExactAlarm(endRealtimeMillis)
        RestTimerService.startOrUpdate(appContext)
        startTickerLoop()
    }

    fun pause() {
        if (!_state.value.isRunning) return
        val remaining = if (endRealtimeMillis > 0L) {
            calculateRemainingSeconds(endRealtimeMillis)
        } else {
            _state.value.remainingSeconds
        }
        pauseInternal(cancelAlarm = true, releaseLock = true)
        _state.update {
            it.copy(
                remainingSeconds = remaining,
                isRunning = false,
                endEpochMillis = null
            )
        }
        RestTimerService.startOrUpdate(appContext)
    }

    fun reset() {
        pauseInternal(cancelAlarm = true, releaseLock = true)
        endRealtimeMillis = 0L
        _state.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                isFinished = false,
                endEpochMillis = null
            )
        }
        RestTimerService.stop(appContext)
    }

    fun syncNow() {
        val current = _state.value
        if (!current.isRunning || endRealtimeMillis <= 0L) return

        val remaining = calculateRemainingSeconds(endRealtimeMillis)
        if (remaining <= 0) {
            completeTimer()
        } else if (remaining != current.remainingSeconds) {
            _state.update { it.copy(remainingSeconds = remaining) }
        }
    }

    internal fun onAlarmTriggered() {
        if (_state.value.isRunning) {
            completeTimer()
        }
    }

    private fun startTickerLoop() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_state.value.isRunning) {
                val remainingMs = endRealtimeMillis - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    completeTimer()
                    break
                }

                val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
                if (_state.value.remainingSeconds != remainingSec) {
                    _state.update { it.copy(remainingSeconds = remainingSec) }
                }

                // Wybudzamy się dokładnie na kolejną pełną sekundę
                val delayToNextSecond = (remainingMs % 1000L).let { if (it == 0L) 250L else it.coerceAtMost(500L) }
                delay(delayToNextSecond)
            }
        }
    }

    private fun completeTimer() {
        if (!_state.value.isRunning && _state.value.isFinished) return

        timerJob?.cancel()
        cancelExactAlarm()
        endRealtimeMillis = 0L

        _state.update {
            it.copy(
                remainingSeconds = 0,
                isRunning = false,
                isFinished = true,
                endEpochMillis = null
            )
        }

        triggerFeedback()
        RestTimerService.notifyFinished(appContext)
        releaseWakeLock()
    }

    private fun pauseInternal(cancelAlarm: Boolean, releaseLock: Boolean) {
        timerJob?.cancel()
        if (cancelAlarm) cancelExactAlarm()
        if (releaseLock) releaseWakeLock()
    }

    private fun calculateRemainingSeconds(targetRealtimeMillis: Long): Int {
        val diffMs = targetRealtimeMillis - SystemClock.elapsedRealtime()
        return if (diffMs <= 0L) 0 else ceil(diffMs / 1000.0).toInt()
    }

    private fun scheduleExactAlarm(triggerAtRealtimeMillis: Long) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAtRealtimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAtRealtimeMillis,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtRealtimeMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtRealtimeMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtRealtimeMillis,
                pendingIntent
            )
        }
    }

    private fun cancelExactAlarm() {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent())
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(appContext, RestTimerAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        releaseWakeLock()
        try {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "MyGymTracker::RestTimerWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(timeoutMs.coerceAtMost(30 * 60 * 1000L))
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun triggerFeedback() {
        val current = _state.value

        if (current.isVibrationEnabled) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }

                val pattern = longArrayOf(0, 450, 200, 450, 200, 600)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(pattern, -1)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val attrs = android.os.VibrationAttributes.Builder()
                            .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                            .build()
                        vibrator.vibrate(effect, attrs)
                    } else {
                        @Suppress("DEPRECATION")
                        val audioAttrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        vibrator.vibrate(effect, audioAttrs)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            } catch (_: Exception) {
            }
        }

        if (current.isSoundEnabled) {
            try {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val ringtone = RingtoneManager.getRingtone(appContext, alarmUri)
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    }
                    ringtone.play()
                } else {
                    playFallbackTone()
                }
            } catch (_: Exception) {
                playFallbackTone()
            }
        }
    }

    private fun playFallbackTone() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 95)
            toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
            scope.launch {
                delay(1000L)
                toneGen.release()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val ALARM_REQUEST_CODE = 4401

        @Volatile
        private var INSTANCE: RestTimerManager? = null

        fun getInstance(context: Context): RestTimerManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RestTimerManager(context).also { INSTANCE = it }
            }
        }
    }
}