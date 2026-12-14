package com.example.mygymtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.mygymtracker.data.backup.BackupManager
import com.example.mygymtracker.data.local.AppDatabase
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.ui.i18n.stringsFor
import com.example.mygymtracker.ui.navigation.AppNavigation
import com.example.mygymtracker.ui.theme.MyGymTrackerTheme
import com.example.mygymtracker.util.RestTimerManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(applicationContext)
        val repository = GymRepository(db)
        val backupManager = BackupManager(db)
        val timerManager = RestTimerManager(applicationContext)
        val appPreferences = AppPreferences(applicationContext)

        setContent {
            val settings by appPreferences.state.collectAsState()
            val strings = stringsFor(settings.language)

            CompositionLocalProvider(LocalAppStrings provides strings) {
                MyGymTrackerTheme(
                    themeMode = settings.themeMode,
                    accentColor = settings.accentColor
                ) {
                    LaunchedEffect(Unit) {
                        repository.ensureDefaultData()
                    }

                    AppNavigation(
                        repository = repository,
                        backupManager = backupManager,
                        timerManager = timerManager,
                        appPreferences = appPreferences
                    )
                }
            }
        }
    }
}