package com.example.mygymtracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.mygymtracker.data.backup.BackupManager
import com.example.mygymtracker.data.local.AppDatabase
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.ui.i18n.stringsFor
import com.example.mygymtracker.ui.navigation.AppNavigation
import com.example.mygymtracker.ui.theme.MyGymTrackerTheme
import com.example.mygymtracker.util.RestTimerManager
import com.example.mygymtracker.util.RestTimerService

class MainActivity : ComponentActivity() {

    private var openTimerEventCounter by mutableIntStateOf(0)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationsPermissionIfNeeded()
        handleTimerIntent(intent)

        val db = AppDatabase.getInstance(applicationContext)
        val repository = GymRepository(db)
        val backupManager = BackupManager(db)
        val timerManager = RestTimerManager.getInstance(applicationContext)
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
                        appPreferences = appPreferences,
                        openTimerTrigger = openTimerEventCounter
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTimerIntent(intent)
    }

    private fun handleTimerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(RestTimerService.EXTRA_OPEN_TIMER, false) == true) {
            openTimerEventCounter++
            intent.removeExtra(RestTimerService.EXTRA_OPEN_TIMER)
        }
    }

    private fun requestNotificationsPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        RestTimerManager.getInstance(applicationContext).syncNow()
    }
}