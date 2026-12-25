package com.draxilmotion.liftarm.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.draxilmotion.liftarm.util.NetworkConnectivityObserver
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("mocai_settings", Context.MODE_PRIVATE)

    var isDarkMode by mutableStateOf(prefs.getBoolean("is_dark_mode", true))
        private set

    var fontSizeMultiplier by mutableFloatStateOf(prefs.getFloat("font_size_multiplier", 0.9f))
        private set

    var isOfflineModeEnabled by mutableStateOf(prefs.getBoolean("is_offline_mode", false))
        private set

    var isKeepScreenOn by mutableStateOf(prefs.getBoolean("keep_screen_on", true))
        private set

    var isVibrationEnabled by mutableStateOf(prefs.getBoolean("sound_effects", true))
        private set

    var isMobileDataDownloads by mutableStateOf(prefs.getBoolean(com.draxilmotion.liftarm.util.CatalogManager.PREF_MOBILE_DATA, false))
        private set

    val isOnline: StateFlow<Boolean> = NetworkConnectivityObserver(application)
        .isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    fun toggleDarkMode(enabled: Boolean) {
        isDarkMode = enabled
        prefs.edit().putBoolean("is_dark_mode", enabled).apply()
    }

    fun setFontSize(multiplier: Float) {
        fontSizeMultiplier = multiplier
        prefs.edit().putFloat("font_size_multiplier", multiplier).apply()
    }

    fun toggleKeepScreenOn(enabled: Boolean) {
        isKeepScreenOn = enabled
        prefs.edit().putBoolean("keep_screen_on", enabled).apply()
    }

    fun toggleVibration(enabled: Boolean) {
        isVibrationEnabled = enabled
        prefs.edit().putBoolean("sound_effects", enabled).apply()
    }

    fun toggleMobileDataDownloads(enabled: Boolean) {
        isMobileDataDownloads = enabled
        prefs.edit().putBoolean(com.draxilmotion.liftarm.util.CatalogManager.PREF_MOBILE_DATA, enabled).apply()
    }

    fun setOfflineMode(enabled: Boolean) {
        isOfflineModeEnabled = enabled
        prefs.edit().putBoolean("is_offline_mode", enabled).apply()
    }
}
