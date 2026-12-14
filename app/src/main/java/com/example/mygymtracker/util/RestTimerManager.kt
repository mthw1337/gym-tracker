package com.example.mygymtracker.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RestTimerState(
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val isCollapsed: Boolean = false
)

class RestTimerManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        RestTimerState(
            totalSeconds = prefs.getInt("default_seconds", 90),
            remainingSeconds = prefs.getInt("default_seconds", 90),
            isSoundEnabled = prefs.getBoolean("sound_enabled", true),
            isVibrationEnabled = prefs.getBoolean("vibration_enabled", true),
            isCollapsed = prefs.getBoolean("timer_collapsed", false)
        )
    )
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var targetElapsedRealtime: Long = 0L

    fun start(seconds: Int = _state.value.remainingSeconds.takeIf { it > 0 } ?: _state.value.totalSeconds) {
        timerJob?.cancel()
        val duration = seconds.coerceAtLeast(1)
        targetElapsedRealtime = SystemClock.elapsedRealtime() + duration * 1000L

        _state.update {
            it.copy(
                totalSeconds = if (!it.isRunning && it.remainingSeconds == it.totalSeconds) duration else it.totalSeconds,
                remainingSeconds = duration,
                isRunning = true,
                isFinished = false
            )
        }

        timerJob = scope.launch {
            while (true) {
                val leftMillis = targetElapsedRealtime - SystemClock.elapsedRealtime()
                if (leftMillis <= 0L) {
                    _state.update {
                        it.copy(remainingSeconds = 0, isRunning = false, isFinished = true)
                    }
                    triggerAlert()
                    break
                }
                val leftSec = ((leftMillis + 999L) / 1000L).toInt()
                _state.update { it.copy(remainingSeconds = leftSec) }
                delay(200L)
            }
        }
    }

    fun startPreset(seconds: Int) {
        prefs.edit().putInt("default_seconds", seconds).apply()
        _state.update {
            it.copy(totalSeconds = seconds, remainingSeconds = seconds, isRunning = false, isFinished = false)
        }
        start(seconds)
    }

    fun addSeconds(delta: Int) {
        val current = _state.value
        if (current.isRunning) {
            val newLeft = ((targetElapsedRealtime - SystemClock.elapsedRealtime()) / 1000L).toInt() + delta
            if (newLeft <= 0) {
                reset()
            } else {
                start(newLeft)
            }
        } else {
            val newVal = (current.remainingSeconds + delta).coerceAtLeast(5)
            _state.update {
                it.copy(totalSeconds = newVal, remainingSeconds = newVal, isFinished = false)
            }
        }
    }

    fun pause() {
        timerJob?.cancel()
        _state.update { it.copy(isRunning = false) }
    }

    fun reset() {
        timerJob?.cancel()
        _state.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                isFinished = false
            )
        }
    }

    fun toggleSound() {
        val next = !_state.value.isSoundEnabled
        prefs.edit().putBoolean("sound_enabled", next).apply()
        _state.update { it.copy(isSoundEnabled = next) }
    }

    fun toggleVibration() {
        val next = !_state.value.isVibrationEnabled
        prefs.edit().putBoolean("vibration_enabled", next).apply()
        _state.update { it.copy(isVibrationEnabled = next) }
    }

    fun toggleCollapsed() {
        val next = !_state.value.isCollapsed
        prefs.edit().putBoolean("timer_collapsed", next).apply()
        _state.update { it.copy(isCollapsed = next) }
    }

    private fun triggerAlert() {
        val current = _state.value
        if (current.isSoundEnabled) {
            runCatching {
                val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
                scope.launch {
                    delay(700L)
                    toneGen.release()
                }
            }
        }
        if (current.isVibrationEnabled) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (vibrator.hasVibrator()) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1)
                    )
                }
            }
        }
    }
}