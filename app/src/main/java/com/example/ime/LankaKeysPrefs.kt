package com.example.ime

import android.content.Context
import android.content.SharedPreferences

data class KeyboardSettings(
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.SINHALA,
    val hapticFeedbackEnabled: Boolean = true,
    val keyPopupEnabled: Boolean = true,
    val showNumberRow: Boolean = false,
    val showPillamBar: Boolean = true,
    val hasBackgroundPhoto: Boolean = false,
    val backgroundDimAlpha: Float = 0.65f
)

class LankaKeysPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardSettings {
        val langName = prefs.getString(KEY_LANGUAGE, KeyboardLanguage.SINHALA.name)
        val language = runCatching { KeyboardLanguage.valueOf(langName ?: KeyboardLanguage.SINHALA.name) }
            .getOrDefault(KeyboardLanguage.SINHALA)
        return KeyboardSettings(
            activeLanguage = language,
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC, true),
            keyPopupEnabled = prefs.getBoolean(KEY_POPUP, true),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false),
            showPillamBar = prefs.getBoolean(KEY_PILLAM_BAR, true),
            hasBackgroundPhoto = prefs.getBoolean(KEY_HAS_BG_PHOTO, false),
            backgroundDimAlpha = prefs.getFloat(KEY_BG_DIM_ALPHA, 0.65f).coerceIn(0.25f, 0.9f)
        )
    }

    fun setLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun setKeyPopup(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_POPUP, enabled).apply()
    }

    fun setShowNumberRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
    }

    fun setShowPillamBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PILLAM_BAR, enabled).apply()
    }

    fun setHasBackgroundPhoto(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_BG_PHOTO, enabled).apply()
    }

    fun setBackgroundDimAlpha(alpha: Float) {
        prefs.edit().putFloat(KEY_BG_DIM_ALPHA, alpha.coerceIn(0.25f, 0.9f)).apply()
    }

    companion object {
        private const val PREFS_NAME = "lankakeys_prefs"
        private const val KEY_LANGUAGE = "active_language"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_POPUP = "key_popup"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_PILLAM_BAR = "show_pillam_bar"
        private const val KEY_HAS_BG_PHOTO = "has_bg_photo"
        private const val KEY_BG_DIM_ALPHA = "bg_dim_alpha"
    }
}
