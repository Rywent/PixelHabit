package com.rywent.pixelhabit.ui.theme

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode(val label: String) {
    System("System default"),
    Light("Light"),
    Dark("Dark");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }

    companion object {
        fun fromPreference(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: System
    }
}

data class HomeHeaderOptions(
    val personalGreeting: Boolean = true,
    val showDate: Boolean = true,
    val timedGreeting: Boolean = true
)

@Singleton
class AppearancePreferences @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(ThemeMode.fromPreference(preferences.getString("theme_mode", null)))
    val themeMode = _themeMode.asStateFlow()

    private val _homeHeader = MutableStateFlow(
        HomeHeaderOptions(
            personalGreeting = preferences.getBoolean("personal_greeting", true),
            showDate = preferences.getBoolean("show_home_date", true),
            timedGreeting = preferences.getBoolean("timed_greeting", true)
        )
    )
    val homeHeader = _homeHeader.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }

    fun setHomeHeader(options: HomeHeaderOptions) {
        preferences.edit()
            .putBoolean("personal_greeting", options.personalGreeting)
            .putBoolean("show_home_date", options.showDate)
            .putBoolean("timed_greeting", options.timedGreeting)
            .apply()
        _homeHeader.value = options
    }
}
