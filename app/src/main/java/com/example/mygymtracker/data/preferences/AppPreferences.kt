package com.example.mygymtracker.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppLanguage(val code: String, val nativeLabel: String) {
    POLISH("pl", "Polski"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.find { it.code == code } ?: POLISH
    }
}

enum class AppThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.find { it.key == key } ?: SYSTEM
    }
}

enum class UnitSystem(val key: String) {
    METRIC("metric"),
    IMPERIAL("imperial");

    companion object {
        fun fromKey(key: String?): UnitSystem =
            entries.find { it.key == key } ?: METRIC
    }
}

enum class AppAccentColor(
    val key: String,
    val labelPl: String,
    val labelEn: String,
    val primaryLightHex: Long,
    val primaryDarkHex: Long,
    val secondaryLightHex: Long,
    val secondaryDarkHex: Long
) {
    GREEN(
        key = "green",
        labelPl = "Zielony",
        labelEn = "Green",
        primaryLightHex = 0xFF1B6D32,
        primaryDarkHex = 0xFF81D991,
        secondaryLightHex = 0xFF4F6352,
        secondaryDarkHex = 0xFFB6CCB8
    ),
    BLUE(
        key = "blue",
        labelPl = "Niebieski",
        labelEn = "Blue",
        primaryLightHex = 0xFF1565C0,
        primaryDarkHex = 0xFF90CAF9,
        secondaryLightHex = 0xFF4A607A,
        secondaryDarkHex = 0xFFB2C8E8
    ),
    RED(
        key = "red",
        labelPl = "Czerwony",
        labelEn = "Red",
        primaryLightHex = 0xFFC62828,
        primaryDarkHex = 0xFFEF9A9A,
        secondaryLightHex = 0xFF775656,
        secondaryDarkHex = 0xFFE7BDBB
    ),
    ORANGE(
        key = "orange",
        labelPl = "Pomarańczowy",
        labelEn = "Orange",
        primaryLightHex = 0xFFD84315,
        primaryDarkHex = 0xFFFFAB91,
        secondaryLightHex = 0xFF77574D,
        secondaryDarkHex = 0xFFE7BEAF
    ),
    PURPLE(
        key = "purple",
        labelPl = "Fioletowy",
        labelEn = "Purple",
        primaryLightHex = 0xFF6A1B9A,
        primaryDarkHex = 0xFFCE93D8,
        secondaryLightHex = 0xFF65587B,
        secondaryDarkHex = 0xFFD0C0E8
    ),
    TEAL(
        key = "teal",
        labelPl = "Turkusowy",
        labelEn = "Teal",
        primaryLightHex = 0xFF00695C,
        primaryDarkHex = 0xFF80CBC4,
        secondaryLightHex = 0xFF4A6360,
        secondaryDarkHex = 0xFFB0CCC8
    ),
    PINK(
        key = "pink",
        labelPl = "Różowy",
        labelEn = "Pink",
        primaryLightHex = 0xFFAD1457,
        primaryDarkHex = 0xFFF48FB1,
        secondaryLightHex = 0xFF755663,
        secondaryDarkHex = 0xFFE4BDCB
    );

    companion object {
        fun fromKey(key: String?): AppAccentColor =
            entries.find { it.key == key } ?: GREEN
    }
}

data class UserSettingsState(
    val language: AppLanguage = AppLanguage.POLISH,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentColor: AppAccentColor = AppAccentColor.GREEN,
    val unitSystem: UnitSystem = UnitSystem.METRIC
)

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "my_gym_tracker_settings",
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(
        UserSettingsState(
            language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)),
            themeMode = AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)),
            accentColor = AppAccentColor.fromKey(prefs.getString(KEY_ACCENT_COLOR, null)),
            unitSystem = UnitSystem.fromKey(prefs.getString(KEY_UNIT_SYSTEM, null))
        )
    )
    val state: StateFlow<UserSettingsState> = _state.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _state.update { it.copy(language = language) }
    }

    fun setThemeMode(themeMode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, themeMode.key).apply()
        _state.update { it.copy(themeMode = themeMode) }
    }

    fun setAccentColor(accentColor: AppAccentColor) {
        prefs.edit().putString(KEY_ACCENT_COLOR, accentColor.key).apply()
        _state.update { it.copy(accentColor = accentColor) }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        prefs.edit().putString(KEY_UNIT_SYSTEM, unitSystem.key).apply()
        _state.update { it.copy(unitSystem = unitSystem) }
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_UNIT_SYSTEM = "unit_system"
    }
}