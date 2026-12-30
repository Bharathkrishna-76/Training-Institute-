package com.example.ui.theme

import android.content.Context
import com.example.data.model.ThemePreference

object ThemePreferences {
  private const val PREFS_NAME = "portal_theme_prefs"
  private const val KEY_THEME_MODE = "theme_mode"
  private const val KEY_PALETTE = "design_palette"
  private const val KEY_STYLE = "design_style"
  private const val KEY_NAV_LAYOUT = "design_nav_layout"
  private const val KEY_TYPOGRAPHY = "design_typography"
  private const val KEY_CORNERS = "design_corners"
  private const val KEY_BACKGROUND = "design_background"
  private const val KEY_DENSITY = "design_density"
  private const val KEY_ANIMATIONS = "design_animations"
  private const val KEY_READER_COMFORT = "reader_comfort_mode"
  private const val KEY_READER_AUTOHIDE = "reader_autohide_chrome"
  private const val KEY_DOC_BOOKMARK_PREFIX = "doc_bookmark_page_"

  fun loadThemePreference(context: Context): ThemePreference {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return ThemePreference.fromRaw(prefs.getString(KEY_THEME_MODE, null))
  }

  fun saveThemePreference(context: Context, preference: ThemePreference) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_THEME_MODE, preference.name).apply()
  }

  fun loadDesignConfig(context: Context): PortalDesignConfig {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return PortalDesignConfig(
      palette = PortalPalettePreset.fromRaw(prefs.getString(KEY_PALETTE, null)),
      designStyle = PortalDesignStyle.fromRaw(prefs.getString(KEY_STYLE, null)),
      navLayout = PortalNavLayoutStyle.fromRaw(prefs.getString(KEY_NAV_LAYOUT, null)),
      typography = PortalTypographyPreset.fromRaw(prefs.getString(KEY_TYPOGRAPHY, null)),
      corners = PortalCornerPreset.fromRaw(prefs.getString(KEY_CORNERS, null)),
      backgroundStyle = PortalBackgroundStyle.fromRaw(prefs.getString(KEY_BACKGROUND, null)),
      density = PortalLayoutDensity.fromRaw(prefs.getString(KEY_DENSITY, null)),
      animationsEnabled = prefs.getBoolean(KEY_ANIMATIONS, true),
      readerComfortMode = ReaderComfortMode.fromRaw(prefs.getString(KEY_READER_COMFORT, null)),
      readerAutoHideChrome = prefs.getBoolean(KEY_READER_AUTOHIDE, false),
    )
  }

  fun saveDesignConfig(context: Context, config: PortalDesignConfig) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putString(KEY_PALETTE, config.palette.name)
      .putString(KEY_STYLE, config.designStyle.name)
      .putString(KEY_NAV_LAYOUT, config.navLayout.name)
      .putString(KEY_TYPOGRAPHY, config.typography.name)
      .putString(KEY_CORNERS, config.corners.name)
      .putString(KEY_BACKGROUND, config.backgroundStyle.name)
      .putString(KEY_DENSITY, config.density.name)
      .putBoolean(KEY_ANIMATIONS, config.animationsEnabled)
      .putString(KEY_READER_COMFORT, config.readerComfortMode.name)
      .putBoolean(KEY_READER_AUTOHIDE, config.readerAutoHideChrome)
      .apply()
  }

  fun saveDocumentBookmarkPage(context: Context, materialKey: String, pageIndex: Int) {
    if (materialKey.isBlank()) return
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putInt("$KEY_DOC_BOOKMARK_PREFIX${materialKey.hashCode()}", pageIndex.coerceAtLeast(0)).apply()
  }

  fun loadDocumentBookmarkPage(context: Context, materialKey: String): Int {
    if (materialKey.isBlank()) return -1
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getInt("$KEY_DOC_BOOKMARK_PREFIX${materialKey.hashCode()}", -1)
  }

  fun clearDocumentBookmark(context: Context, materialKey: String) {
    if (materialKey.isBlank()) return
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().remove("$KEY_DOC_BOOKMARK_PREFIX${materialKey.hashCode()}").apply()
  }
}
