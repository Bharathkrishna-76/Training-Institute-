package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// 1) Editorial Serif — Hero Greetings & Highlight Banners
val PlayfairDisplayFontFamily = FontFamily(
  Font(R.font.playfair_display, FontWeight.Normal),
  Font(R.font.playfair_display, FontWeight.Medium),
  Font(R.font.playfair_display, FontWeight.SemiBold),
  Font(R.font.playfair_display, FontWeight.Bold),
)

// 2) Geometric Display — Analytics Chart Titles, Dashboard Section Headers & Big Numbers
val OutfitFontFamily = FontFamily(
  Font(R.font.outfit, FontWeight.Normal),
  Font(R.font.outfit, FontWeight.Medium),
  Font(R.font.outfit, FontWeight.SemiBold),
  Font(R.font.outfit, FontWeight.Bold),
)

// 3) Friendly Rounded Sans — Courses, Student Cards, Interactive Pills
val NunitoFontFamily = FontFamily(
  Font(R.font.nunito, FontWeight.Normal),
  Font(R.font.nunito, FontWeight.Medium),
  Font(R.font.nunito, FontWeight.SemiBold),
  Font(R.font.nunito, FontWeight.Bold),
)

// 4) Structural Grotesk — TopAppBar & Navigation Rail
val SpaceGroteskFontFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
  Font(R.font.space_grotesk, FontWeight.Bold),
)

// 5) Crisp Body Sans — Paragraphs, Forms & Dialogs
val PlusJakartaSansFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

// 6) Tabular Monospace — Scores, Active Time, Course Codes, Roll Numbers & Chart Axes
val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

// 7) Precision UI Sans — Clean SaaS Dashboard & Controls
val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
)

// 8) Geometric Corporate Sans — Modern Executive Hierarchy
val ManropeFontFamily = FontFamily(
  Font(R.font.manrope, FontWeight.Normal),
  Font(R.font.manrope, FontWeight.Medium),
  Font(R.font.manrope, FontWeight.SemiBold),
  Font(R.font.manrope, FontWeight.Bold),
)

fun buildPortalTypography(preset: PortalTypographyPreset): Typography {
  val displayFamily = when (preset) {
    PortalTypographyPreset.EDITORIAL -> PlayfairDisplayFontFamily
    PortalTypographyPreset.MODERN_INTER -> SpaceGroteskFontFamily
    PortalTypographyPreset.FRIENDLY_NUNITO -> OutfitFontFamily
    PortalTypographyPreset.EXECUTIVE_MANROPE -> ManropeFontFamily
  }
  val headlineFamily = when (preset) {
    PortalTypographyPreset.EDITORIAL -> OutfitFontFamily
    PortalTypographyPreset.MODERN_INTER -> InterFontFamily
    PortalTypographyPreset.FRIENDLY_NUNITO -> OutfitFontFamily
    PortalTypographyPreset.EXECUTIVE_MANROPE -> ManropeFontFamily
  }
  val titleFamily = when (preset) {
    PortalTypographyPreset.EDITORIAL -> NunitoFontFamily
    PortalTypographyPreset.MODERN_INTER -> InterFontFamily
    PortalTypographyPreset.FRIENDLY_NUNITO -> NunitoFontFamily
    PortalTypographyPreset.EXECUTIVE_MANROPE -> ManropeFontFamily
  }
  val bodyFamily = when (preset) {
    PortalTypographyPreset.EDITORIAL -> PlusJakartaSansFontFamily
    PortalTypographyPreset.MODERN_INTER -> InterFontFamily
    PortalTypographyPreset.FRIENDLY_NUNITO -> NunitoFontFamily
    PortalTypographyPreset.EXECUTIVE_MANROPE -> ManropeFontFamily
  }

  return Typography(
    displaySmall = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 27.sp,
      lineHeight = 33.sp,
      letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = headlineFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 23.sp,
      lineHeight = 29.sp,
      letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = headlineFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
      lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
      lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = titleFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 15.5.sp,
      lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
      fontFamily = titleFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = headlineFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
      lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = titleFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 10.5.sp,
      lineHeight = 14.sp,
      letterSpacing = 0.2.sp,
    ),
  )
}

val PortalTypography = buildPortalTypography(PortalTypographyPreset.EDITORIAL)

