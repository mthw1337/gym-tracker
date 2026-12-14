package com.example.mygymtracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mygymtracker.data.backup.BackupManager
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.ui.i18n.AppStrings
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.ui.screens.manage.ManageScreen
import com.example.mygymtracker.ui.screens.manage.ManageViewModel
import com.example.mygymtracker.ui.screens.measurements.MeasurementsScreen
import com.example.mygymtracker.ui.screens.measurements.MeasurementsViewModel
import com.example.mygymtracker.ui.screens.stats.StatsScreen
import com.example.mygymtracker.ui.screens.stats.StatsViewModel
import com.example.mygymtracker.ui.screens.workout.WorkoutScreen
import com.example.mygymtracker.ui.screens.workout.WorkoutViewModel
import com.example.mygymtracker.util.RestTimerManager

sealed class BottomNavItem(val route: String, val icon: ImageVector) {
    data object Workout : BottomNavItem("workout", Icons.Default.FitnessCenter)
    data object Measurements : BottomNavItem("measurements", Icons.Default.MonitorWeight)
    data object Stats : BottomNavItem("stats", Icons.AutoMirrored.Filled.ShowChart)
    data object Manage : BottomNavItem("manage", Icons.Default.Storage)

    fun label(strings: AppStrings): String = when (this) {
        Workout -> strings.navWorkout
        Measurements -> strings.navMeasurements
        Stats -> strings.navProgress
        Manage -> strings.navDatabase
    }
}

@Composable
fun AppNavigation(
    repository: GymRepository,
    backupManager: BackupManager,
    timerManager: RestTimerManager,
    appPreferences: AppPreferences,
    openTimerTrigger: Int = 0
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val items = listOf(
        BottomNavItem.Workout,
        BottomNavItem.Measurements,
        BottomNavItem.Stats,
        BottomNavItem.Manage
    )

    LaunchedEffect(openTimerTrigger) {
        if (openTimerTrigger > 0) {
            navController.navigate(BottomNavItem.Workout.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { item ->
                    val labelText = item.label(strings)
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = labelText) },
                        label = { Text(labelText) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Workout.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavItem.Workout.route) {
                val vm: WorkoutViewModel = viewModel(factory = WorkoutViewModel.Factory(repository))
                WorkoutScreen(
                    viewModel = vm,
                    timerManager = timerManager,
                    appPreferences = appPreferences,
                    scrollToTimerTrigger = openTimerTrigger
                )
            }
            composable(BottomNavItem.Measurements.route) {
                val vm: MeasurementsViewModel = viewModel(factory = MeasurementsViewModel.Factory(repository))
                MeasurementsScreen(
                    viewModel = vm,
                    appPreferences = appPreferences
                )
            }
            composable(BottomNavItem.Stats.route) {
                val vm: StatsViewModel = viewModel(factory = StatsViewModel.Factory(repository))
                StatsScreen(
                    viewModel = vm,
                    appPreferences = appPreferences
                )
            }
            composable(BottomNavItem.Manage.route) {
                val vm: ManageViewModel = viewModel(
                    factory = ManageViewModel.Factory(repository, backupManager)
                )
                ManageScreen(
                    viewModel = vm,
                    appPreferences = appPreferences
                )
            }
        }
    }
}