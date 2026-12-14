package com.example.mygymtracker

import android.app.Application
import com.example.mygymtracker.data.backup.BackupManager
import com.example.mygymtracker.data.local.AppDatabase
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.util.RestTimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyGymTrackerApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: GymRepository by lazy { GymRepository(database) }
    val backupManager: BackupManager by lazy { BackupManager(database) }
    val timerManager: RestTimerManager by lazy { RestTimerManager(this) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            database.ensureSeeded()
        }
    }
}