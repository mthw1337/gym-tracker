package com.example.mygymtracker.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class RestTimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        RestTimerManager.getInstance(context).onAlarmTriggered()
    }
}