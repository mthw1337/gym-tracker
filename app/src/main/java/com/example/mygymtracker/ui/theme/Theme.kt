package com.example.mygymtracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.mygymtracker.data.preferences.AppAccentColor
import com.example.mygymtracker.data.preferences.AppThemeMode

@Composable
fun MyGymTrackerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentColor: AppAccentColor = AppAccentColor.GREEN,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) {
        val primary = Color(accentColor.primaryDarkHex)
        val secondary = Color(accentColor.secondaryDarkHex)
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF0A1F10),
            primaryContainer = Color(accentColor.primaryLightHex).copy(alpha = 0.45f),
            onPrimaryContainer = Color(0xFFF0F4F1),
            secondary = secondary,
            onSecondary = Color(0xFF141E17),
            secondaryContainer = Color(accentColor.secondaryLightHex).copy(alpha = 0.45f),
            onSecondaryContainer = Color(0xFFE6ECE8),
            background = Color(0xFF111412),
            surface = Color(0xFF181C19),
            surfaceVariant = Color(0xFF262B28)
        )
    } else {
        val primary = Color(accentColor.primaryLightHex)
        val secondary = Color(accentColor.secondaryLightHex)
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF101812),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF151D17),
            background = Color(0xFFF6F8F6),
            surface = Color.White,
            surfaceVariant = Color(0xFFEAEFEA)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}