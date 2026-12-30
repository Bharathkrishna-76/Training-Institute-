package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Full Material / Tailwind-grade 50–950 shade scale supporting every central palette color.
 */
@Immutable
data class ColorShadeScale(
  val s50: Color,
  val s100: Color,
  val s200: Color,
  val s300: Color,
  val s400: Color,
  val s500: Color,
  val s600: Color,
  val s700: Color,
  val s800: Color,
  val s900: Color,
  val s950: Color,
) {
  val allShades: List<Pair<String, Color>>
    get() = listOf(
      "50" to s50,
      "100" to s100,
      "200" to s200,
      "300" to s300,
      "400" to s400,
      "500" to s500,
      "600" to s600,
      "700" to s700,
      "800" to s800,
      "900" to s900,
      "950" to s950,
    )
}

enum class PortalPalettePreset(
  val label: String,
  val tagline: String,
) {
  ROYAL_INDIGO("Royal Indigo", "Violet • Teal • Rose"),
  OCEAN_SKY("Ocean Sky", "Cobalt • Cyan • Amber"),
  EMERALD_MINT("Emerald Mint", "Emerald • Teal • Gold"),
  SUNSET_AMBER("Sunset Amber", "Amber • Orange • Indigo"),
  CRIMSON_ROSE("Crimson Rose", "Rose • Violet • Sky"),
  SLATE_LUXURY("Slate Luxury", "Navy • Gold • Emerald");

  val primaryScale: ColorShadeScale
    get() = when (this) {
      ROYAL_INDIGO -> RoyalIndigoShades
      OCEAN_SKY -> OceanSkyShades
      EMERALD_MINT -> EmeraldMintShades
      SUNSET_AMBER -> SunsetAmberShades
      CRIMSON_ROSE -> CrimsonRoseShades
      SLATE_LUXURY -> SlateLuxuryShades
    }

  val secondaryColor: Color
    get() = when (this) {
      ROYAL_INDIGO -> LightTealAccent
      OCEAN_SKY -> LightCyanAccent
      EMERALD_MINT -> Color(0xFF0D9488)
      SUNSET_AMBER -> Color(0xFF4F46E5)
      CRIMSON_ROSE -> Color(0xFF7C3AED)
      SLATE_LUXURY -> Color(0xFFD97706)
    }

  val tertiaryColor: Color
    get() = when (this) {
      ROYAL_INDIGO -> LightRoseAccent
      OCEAN_SKY -> LightAmberAccent
      EMERALD_MINT -> Color(0xFFD97706)
      SUNSET_AMBER -> Color(0xFFE11D48)
      CRIMSON_ROSE -> Color(0xFF0284C7)
      SLATE_LUXURY -> Color(0xFF059669)
    }

  val darkSecondaryColor: Color
    get() = when (this) {
      ROYAL_INDIGO -> DarkTealAccent
      OCEAN_SKY -> DarkCyanAccent
      EMERALD_MINT -> Color(0xFF2DD4BF)
      SUNSET_AMBER -> Color(0xFF818CF8)
      CRIMSON_ROSE -> Color(0xFFA78BFA)
      SLATE_LUXURY -> Color(0xFFFBBF24)
    }

  val darkTertiaryColor: Color
    get() = when (this) {
      ROYAL_INDIGO -> DarkRoseAccent
      OCEAN_SKY -> DarkAmberAccent
      EMERALD_MINT -> Color(0xFFFCD34D)
      SUNSET_AMBER -> Color(0xFFFB7185)
      CRIMSON_ROSE -> Color(0xFF38BDF8)
      SLATE_LUXURY -> Color(0xFF34D399)
    }

  companion object {
    fun fromRaw(raw: String?): PortalPalettePreset =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROYAL_INDIGO
  }
}

enum class PortalDesignStyle(
  val label: String,
  val subtitle: String,
) {
  MODERN_FLAT("Modern Flat", "Crisp Swiss hairlines"),
  GLASSMORPHISM("Glassmorphism", "Translucent luminous depth"),
  NEUMORPHISM("Neumorphism", "Soft tactile dual-shadows"),
  BENTO_EDITORIAL("Bento Grid", "Layered tonal contrast"),
  LUXURY_OUTLINED("Luxury Outlined", "Refined accent borders");

  companion object {
    fun fromRaw(raw: String?): PortalDesignStyle =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BENTO_EDITORIAL
  }
}

enum class PortalNavLayoutStyle(
  val label: String,
  val subtitle: String,
) {
  CURVED_DOCK("Curved Dock", "Center FAB cradle"),
  FLOATING_PILL("Floating Pill", "Compact capsule bar"),
  CLASSIC_BAR("Classic Bar", "Full-width bottom bar"),
  TOP_TABS("Top Tabs", "Tabs below header");

  companion object {
    fun fromRaw(raw: String?): PortalNavLayoutStyle =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CURVED_DOCK
  }
}

enum class PortalTypographyPreset(
  val label: String,
  val subtitle: String,
) {
  EDITORIAL("Editorial", "Playfair • Outfit • Jakarta"),
  MODERN_INTER("Modern Inter", "Inter • Space Grotesk"),
  FRIENDLY_NUNITO("Friendly Rounded", "Nunito • Outfit"),
  EXECUTIVE_MANROPE("Executive", "Manrope • JetBrains Mono");

  companion object {
    fun fromRaw(raw: String?): PortalTypographyPreset =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERN_INTER
  }
}

enum class PortalCornerPreset(
  val label: String,
  val smallDp: Dp,
  val mediumDp: Dp,
  val largeDp: Dp,
  val buttonDp: Dp,
) {
  COMPACT("Sharp (8dp)", 6.dp, 8.dp, 12.dp, 8.dp),
  BALANCED("Balanced (16dp)", 10.dp, 16.dp, 22.dp, 12.dp),
  SOFT_PILL("Soft Pill (24dp)", 14.dp, 22.dp, 28.dp, 24.dp);

  companion object {
    fun fromRaw(raw: String?): PortalCornerPreset =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
  }
}

enum class PortalBackgroundStyle(
  val label: String,
  val subtitle: String,
) {
  SOLID("Solid Clean", "Minimal crisp canvas"),
  GRADIENT_MESH("Gradient Mesh", "Soft ambient glow"),
  SOFT_TINT("Pastel Wash", "Tinted palette depth");

  companion object {
    fun fromRaw(raw: String?): PortalBackgroundStyle =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRADIENT_MESH
  }
}

enum class PortalLayoutDensity(
  val label: String,
  val cardPaddingDp: Dp,
  val sectionSpacingDp: Dp,
) {
  COMFORTABLE("Comfortable", 16.dp, 14.dp),
  COMPACT("Compact", 12.dp, 9.dp);

  companion object {
    fun fromRaw(raw: String?): PortalLayoutDensity =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
  }
}

enum class ReaderComfortMode(
  val label: String,
  val shortLabel: String,
) {
  DAYLIGHT("Daylight", "Light"),
  WARM_SEPIA("Warm Sepia", "Sepia"),
  NIGHT_EYECARE("Night Care", "Night");

  companion object {
    fun fromRaw(raw: String?): ReaderComfortMode =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAYLIGHT
  }
}

@Immutable
data class PortalDesignConfig(
  val palette: PortalPalettePreset = PortalPalettePreset.ROYAL_INDIGO,
  val designStyle: PortalDesignStyle = PortalDesignStyle.BENTO_EDITORIAL,
  val navLayout: PortalNavLayoutStyle = PortalNavLayoutStyle.FLOATING_PILL,
  val typography: PortalTypographyPreset = PortalTypographyPreset.MODERN_INTER,
  val corners: PortalCornerPreset = PortalCornerPreset.BALANCED,
  val backgroundStyle: PortalBackgroundStyle = PortalBackgroundStyle.GRADIENT_MESH,
  val density: PortalLayoutDensity = PortalLayoutDensity.COMFORTABLE,
  val animationsEnabled: Boolean = true,
  val readerComfortMode: ReaderComfortMode = ReaderComfortMode.DAYLIGHT,
  val readerAutoHideChrome: Boolean = false,
) {
  companion object {
    val Default = PortalDesignConfig()
    val CuratedBest = PortalDesignConfig(
      palette = PortalPalettePreset.ROYAL_INDIGO,
      designStyle = PortalDesignStyle.BENTO_EDITORIAL,
      navLayout = PortalNavLayoutStyle.FLOATING_PILL,
      typography = PortalTypographyPreset.MODERN_INTER,
      corners = PortalCornerPreset.BALANCED,
      backgroundStyle = PortalBackgroundStyle.GRADIENT_MESH,
      density = PortalLayoutDensity.COMFORTABLE,
      animationsEnabled = true,
      readerComfortMode = ReaderComfortMode.DAYLIGHT,
      readerAutoHideChrome = false,
    )
  }
}

val LocalPortalDesignConfig = staticCompositionLocalOf { PortalDesignConfig.CuratedBest }
