package com.example.ui.theme

import android.content.Context
import com.example.data.model.ThemePreference

object ThemePreferences {
  private const val PREFS_NAME = "portal_theme_prefs"
  private const val KEY_THEME_MODE = "theme_mode"

  fun loadThemePreference(context: Context): ThemePreference {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return ThemePreference.fromRaw(prefs.getString(KEY_THEME_MODE, null))
  }

  fun saveThemePreference(context: Context, preference: ThemePreference) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_THEME_MODE, preference.name).apply()
  }
}
