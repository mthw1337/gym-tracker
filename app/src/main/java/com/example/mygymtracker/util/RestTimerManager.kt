package com.example.mygymtracker.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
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

data class RestTimerState(
    val totalSeconds: Int = 180,
    val remainingSeconds: Int = 180,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isCollapsed: Boolean = false,
    val isSoundEnabled: Boolean = false,
    val isVibrationEnabled: Boolean = true
)

class RestTimerManager (context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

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
        _state.update {
            it.copy(
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isFinished = false
            )
        }
        if (_state.value.isRunning) {
            RestTimerService.startOrUpdate(appContext)
        }
    }

    fun addSeconds(delta: Int) {
        _state.update {
            val next = (it.remainingSeconds + delta).coerceAtLeast(0)
            val newTotal = if (next > it.totalSeconds) next else it.totalSeconds
            it.copy(
                totalSeconds = newTotal,
                remainingSeconds = next,
                isFinished = false
            )
        }
        if (_state.value.isRunning) {
            RestTimerService.startOrUpdate(appContext)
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
        _state.update {
            it.copy(
                remainingSeconds = startSeconds,
                isRunning = true,
                isFinished = false
            )
        }
        RestTimerService.startOrUpdate(appContext)

        timerJob?.cancel()
        timerJob = scope.launch {
            while (_state.value.isRunning && _state.value.remainingSeconds > 0) {
                delay(1000L)
                if (!_state.value.isRunning) break
                val next = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                if (next == 0) {
                    _state.update {
                        it.copy(
                            remainingSeconds = 0,
                            isRunning = false,
                            isFinished = true
                        )
                    }
                    onTimerFinished()
                    RestTimerService.stop(appContext)
                } else {
                    _state.update { it.copy(remainingSeconds = next) }
                }
            }
        }
    }

    fun pause() {
        _state.update { it.copy(isRunning = false) }
        timerJob?.cancel()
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
        RestTimerService.stop(appContext)
    }

    private fun onTimerFinished() {
        val current = _state.value
        if (current.isVibrationEnabled) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(600)
            }
        }
        if (current.isSoundEnabled) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: RestTimerManager? = null

        fun getInstance(context: Context): RestTimerManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RestTimerManager(context).also { INSTANCE = it }
            }
        }
    }
}