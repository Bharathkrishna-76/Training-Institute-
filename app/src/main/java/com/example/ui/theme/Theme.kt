package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class PortalGlassTokens(
  val isDark: Boolean,
  val glassSurface: Color,
  val glassSurfaceElevated: Color,
  val glassBorder: Color,
  val glassHighlight: Color,
  val neuLightShadow: Color,
  val neuDarkShadow: Color,
  val neuBevelTop: Color,
  val neuBevelBottom: Color,
  val primaryAccent: Color,
  val primaryAccentBg: Color,
  val tealAccent: Color,
  val tealBg: Color,
  val roseAccent: Color,
  val roseBg: Color,
  val amberAccent: Color,
  val amberBg: Color,
  val cyanAccent: Color,
  val cyanBg: Color,
  val fuchsiaAccent: Color,
  val fuchsiaBg: Color,
  val successText: Color,
  val successBg: Color,
  val warningText: Color,
  val warningBg: Color,
  val dangerText: Color,
  val dangerBg: Color,
  val primaryButtonBg: Color,
  val successButtonBg: Color,
  val dangerButtonBg: Color,
  val auroraStart: Color,
  val auroraMid: Color,
  val auroraEnd: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
)

private fun buildLightTokens(config: PortalDesignConfig): PortalGlassTokens {
  val p = config.palette.primaryScale
  val style = config.designStyle
  val bgBase = when (config.backgroundStyle) {
    PortalBackgroundStyle.SOLID -> Color(0xFFF8F9FC)
    PortalBackgroundStyle.GRADIENT_MESH -> lerp(Color(0xFFF8F9FC), p.s50, 0.72f)
    PortalBackgroundStyle.SOFT_TINT -> lerp(Color(0xFFF7F8FC), p.s100, 0.52f)
  }
  val cardSurface = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> Color(0xFFFFFFFF).copy(alpha = 0.78f)
    PortalDesignStyle.NEUMORPHISM -> lerp(bgBase, Color.White, 0.56f)
    PortalDesignStyle.MODERN_FLAT -> Color(0xFFFFFFFF)
    PortalDesignStyle.BENTO_EDITORIAL -> Color(0xFFFFFFFF)
    PortalDesignStyle.LUXURY_OUTLINED -> Color(0xFFFDFDFF)
  }
  val elevatedSurface = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> Color(0xFFFFFFFF).copy(alpha = 0.88f)
    PortalDesignStyle.NEUMORPHISM -> lerp(bgBase, Color.White, 0.72f)
    else -> Color(0xFFFFFFFF)
  }
  val borderColor = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> p.s200.copy(alpha = 0.78f)
    PortalDesignStyle.NEUMORPHISM -> Color.White.copy(alpha = 0.85f)
    PortalDesignStyle.LUXURY_OUTLINED -> p.s300.copy(alpha = 0.75f)
    PortalDesignStyle.BENTO_EDITORIAL -> lerp(Color(0xFFE5E7EB), p.s200, 0.45f)
    PortalDesignStyle.MODERN_FLAT -> Color(0xFFE2E8F0)
  }
  return PortalGlassTokens(
    isDark = false,
    glassSurface = cardSurface,
    glassSurfaceElevated = elevatedSurface,
    glassBorder = borderColor,
    glassHighlight = p.s500.copy(alpha = if (style == PortalDesignStyle.GLASSMORPHISM) 0.14f else 0.08f),
    neuLightShadow = if (style == PortalDesignStyle.NEUMORPHISM) Color.White else Color.Transparent,
    neuDarkShadow = when (style) {
      PortalDesignStyle.NEUMORPHISM -> Color(0x281E293B)
      PortalDesignStyle.GLASSMORPHISM -> p.s900.copy(alpha = 0.08f)
      else -> Color(0x14161626)
    },
    neuBevelTop = if (style == PortalDesignStyle.GLASSMORPHISM) Color.White.copy(alpha = 0.9f) else borderColor,
    neuBevelBottom = borderColor,
    primaryAccent = p.s600,
    primaryAccentBg = p.s50,
    tealAccent = LightTealAccent,
    tealBg = LightTealBg,
    roseAccent = LightRoseAccent,
    roseBg = LightRoseBg,
    amberAccent = LightAmberAccent,
    amberBg = LightAmberBg,
    cyanAccent = LightCyanAccent,
    cyanBg = LightCyanBg,
    fuchsiaAccent = LightFuchsiaAccent,
    fuchsiaBg = LightFuchsiaBg,
    successText = StatusActiveEmerald,
    successBg = StatusActiveBg,
    warningText = StatusWarningAmber,
    warningBg = StatusWarningBg,
    dangerText = StatusExpiredCrimson,
    dangerBg = StatusExpiredBg,
    primaryButtonBg = p.s600,
    successButtonBg = Color(0xFF059669),
    dangerButtonBg = Color(0xFFE11D48),
    auroraStart = bgBase,
    auroraMid = if (config.backgroundStyle == PortalBackgroundStyle.SOLID) bgBase else lerp(bgBase, p.s50, 0.9f),
    auroraEnd = if (config.backgroundStyle == PortalBackgroundStyle.SOLID) bgBase else lerp(bgBase, config.palette.secondaryColor, 0.07f),
    orbPrimary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) p.s300.copy(alpha = 0.24f) else Color.Transparent,
    orbSecondary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) config.palette.secondaryColor.copy(alpha = 0.14f) else Color.Transparent,
    orbTertiary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) config.palette.tertiaryColor.copy(alpha = 0.11f) else Color.Transparent,
  )
}

private fun buildDarkTokens(config: PortalDesignConfig): PortalGlassTokens {
  val p = config.palette.primaryScale
  val style = config.designStyle
  val bgBase = when (config.backgroundStyle) {
    PortalBackgroundStyle.SOLID -> Color(0xFF0C0F17)
    PortalBackgroundStyle.GRADIENT_MESH -> lerp(Color(0xFF0B0E18), p.s950, 0.42f)
    PortalBackgroundStyle.SOFT_TINT -> lerp(Color(0xFF0D101B), p.s950, 0.56f)
  }
  val cardSurface = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> Color(0xFF1A1F33).copy(alpha = 0.72f)
    PortalDesignStyle.NEUMORPHISM -> lerp(bgBase, Color(0xFF242B42), 0.56f)
    PortalDesignStyle.MODERN_FLAT -> Color(0xFF141824)
    PortalDesignStyle.BENTO_EDITORIAL -> Color(0xFF161A28)
    PortalDesignStyle.LUXURY_OUTLINED -> Color(0xFF121622)
  }
  val elevatedSurface = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> Color(0xFF212740).copy(alpha = 0.84f)
    PortalDesignStyle.NEUMORPHISM -> lerp(bgBase, Color(0xFF2A324D), 0.65f)
    else -> Color(0xFF1C2134)
  }
  val borderColor = when (style) {
    PortalDesignStyle.GLASSMORPHISM -> p.s400.copy(alpha = 0.24f)
    PortalDesignStyle.NEUMORPHISM -> Color(0xFF333B59)
    PortalDesignStyle.LUXURY_OUTLINED -> p.s400.copy(alpha = 0.36f)
    PortalDesignStyle.BENTO_EDITORIAL -> Color(0xFF2B314A)
    PortalDesignStyle.MODERN_FLAT -> Color(0xFF262B3D)
  }
  return PortalGlassTokens(
    isDark = true,
    glassSurface = cardSurface,
    glassSurfaceElevated = elevatedSurface,
    glassBorder = borderColor,
    glassHighlight = p.s400.copy(alpha = 0.16f),
    neuLightShadow = if (style == PortalDesignStyle.NEUMORPHISM) Color(0x28475569) else Color.Transparent,
    neuDarkShadow = if (style == PortalDesignStyle.NEUMORPHISM) Color(0x88000000) else Color(0x33000000),
    neuBevelTop = borderColor,
    neuBevelBottom = Color(0xFF0A0D15),
    primaryAccent = p.s300,
    primaryAccentBg = p.s950.copy(alpha = 0.88f),
    tealAccent = DarkTealAccent,
    tealBg = DarkTealBg,
    roseAccent = DarkRoseAccent,
    roseBg = DarkRoseBg,
    amberAccent = DarkAmberAccent,
    amberBg = DarkAmberBg,
    cyanAccent = DarkCyanAccent,
    cyanBg = DarkCyanBg,
    fuchsiaAccent = DarkFuchsiaAccent,
    fuchsiaBg = DarkFuchsiaBg,
    successText = DarkStatusActiveEmerald,
    successBg = DarkStatusActiveBg,
    warningText = DarkStatusWarningAmber,
    warningBg = DarkStatusWarningBg,
    dangerText = DarkStatusExpiredCrimson,
    dangerBg = DarkStatusExpiredBg,
    primaryButtonBg = p.s500,
    successButtonBg = Color(0xFF10B981),
    dangerButtonBg = Color(0xFFE11D48),
    auroraStart = bgBase,
    auroraMid = if (config.backgroundStyle == PortalBackgroundStyle.SOLID) bgBase else lerp(bgBase, p.s950, 0.4f),
    auroraEnd = if (config.backgroundStyle == PortalBackgroundStyle.SOLID) bgBase else lerp(bgBase, config.palette.darkSecondaryColor, 0.08f),
    orbPrimary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) p.s600.copy(alpha = 0.22f) else Color.Transparent,
    orbSecondary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) config.palette.darkSecondaryColor.copy(alpha = 0.14f) else Color.Transparent,
    orbTertiary = if (config.backgroundStyle == PortalBackgroundStyle.GRADIENT_MESH) config.palette.darkTertiaryColor.copy(alpha = 0.11f) else Color.Transparent,
  )
}

private val LightGlassTokens = buildLightTokens(PortalDesignConfig.Default)

val LocalPortalGlassTokens = staticCompositionLocalOf { LightGlassTokens }

private fun buildDarkColorScheme(config: PortalDesignConfig) = darkColorScheme(
  primary = config.palette.primaryScale.s300,
  onPrimary = config.palette.primaryScale.s950,
  primaryContainer = config.palette.primaryScale.s900,
  onPrimaryContainer = config.palette.primaryScale.s100,
  secondary = config.palette.darkSecondaryColor,
  onSecondary = Color(0xFF0A1416),
  secondaryContainer = lerp(Color(0xFF141824), config.palette.darkSecondaryColor, 0.20f),
  onSecondaryContainer = lerp(Color.White, config.palette.darkSecondaryColor, 0.35f),
  tertiary = config.palette.darkTertiaryColor,
  onTertiary = Color(0xFF1E0B12),
  tertiaryContainer = lerp(Color(0xFF141824), config.palette.darkTertiaryColor, 0.20f),
  onTertiaryContainer = lerp(Color.White, config.palette.darkTertiaryColor, 0.35f),
  background = when (config.backgroundStyle) {
    PortalBackgroundStyle.SOLID -> Color(0xFF0C0F17)
    PortalBackgroundStyle.GRADIENT_MESH -> lerp(Color(0xFF0B0E18), config.palette.primaryScale.s950, 0.42f)
    PortalBackgroundStyle.SOFT_TINT -> lerp(Color(0xFF0D101B), config.palette.primaryScale.s950, 0.56f)
  },
  onBackground = DarkTextPrimary,
  surface = Color(0xFF161A28),
  onSurface = DarkTextPrimary,
  surfaceVariant = Color(0xFF21263B),
  onSurfaceVariant = DarkTextSecondary,
  surfaceContainerLowest = Color(0xFF0D1019),
  surfaceContainerLow = Color(0xFF121623),
  surfaceContainer = Color(0xFF161A28),
  surfaceContainerHigh = Color(0xFF1E2336),
  surfaceContainerHighest = Color(0xFF282E46),
  outline = DarkOutline,
  outlineVariant = Color(0xFF2B314A),
  error = DarkError,
  onError = DarkOnError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
)

private fun buildLightColorScheme(config: PortalDesignConfig) = lightColorScheme(
  primary = config.palette.primaryScale.s600,
  onPrimary = Color.White,
  primaryContainer = config.palette.primaryScale.s100,
  onPrimaryContainer = config.palette.primaryScale.s900,
  secondary = config.palette.secondaryColor,
  onSecondary = Color.White,
  secondaryContainer = lerp(Color.White, config.palette.secondaryColor, 0.14f),
  onSecondaryContainer = lerp(Color(0xFF0F172A), config.palette.secondaryColor, 0.55f),
  tertiary = config.palette.tertiaryColor,
  onTertiary = Color.White,
  tertiaryContainer = lerp(Color.White, config.palette.tertiaryColor, 0.14f),
  onTertiaryContainer = lerp(Color(0xFF0F172A), config.palette.tertiaryColor, 0.55f),
  background = when (config.backgroundStyle) {
    PortalBackgroundStyle.SOLID -> Color(0xFFF8F9FC)
    PortalBackgroundStyle.GRADIENT_MESH -> lerp(Color(0xFFF8F9FC), config.palette.primaryScale.s50, 0.72f)
    PortalBackgroundStyle.SOFT_TINT -> lerp(Color(0xFFF7F8FC), config.palette.primaryScale.s100, 0.52f)
  },
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = lerp(LightSurfaceVariant, config.palette.primaryScale.s50, 0.6f),
  onSurfaceVariant = LightTextSecondary,
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFFAFAFE),
  surfaceContainer = lerp(Color(0xFFF3F4F8), config.palette.primaryScale.s50, 0.5f),
  surfaceContainerHigh = lerp(Color(0xFFECEEF5), config.palette.primaryScale.s100, 0.4f),
  surfaceContainerHighest = lerp(Color(0xFFE2E5F0), config.palette.primaryScale.s100, 0.6f),
  outline = LightOutline,
  outlineVariant = lerp(Color(0xFFE2E8F0), config.palette.primaryScale.s200, 0.35f),
  error = LightError,
  onError = LightOnError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
)

val PortalShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

private fun buildPortalShapes(corners: PortalCornerPreset) = Shapes(
  small = RoundedCornerShape(corners.smallDp),
  medium = RoundedCornerShape(corners.mediumDp),
  large = RoundedCornerShape(corners.largeDp),
)

@Composable
fun LearningPortalTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  designConfig: PortalDesignConfig = PortalDesignConfig.Default,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> buildDarkColorScheme(designConfig)
      else -> buildLightColorScheme(designConfig)
    }

  val glassTokens = if (darkTheme) buildDarkTokens(designConfig) else buildLightTokens(designConfig)
  val portalTypography = buildPortalTypography(designConfig.typography)
  val portalShapes = buildPortalShapes(designConfig.corners)

  CompositionLocalProvider(
    LocalPortalGlassTokens provides glassTokens,
    LocalPortalDesignConfig provides designConfig,
    LocalContentColor provides colorScheme.onBackground,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = portalTypography,
      shapes = portalShapes,
      content = {
        CompositionLocalProvider(
          LocalContentColor provides colorScheme.onBackground,
          content = content,
        )
      },
    )
  }
}
