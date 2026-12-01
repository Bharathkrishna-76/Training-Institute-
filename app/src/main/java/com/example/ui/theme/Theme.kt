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

private val LightGlassTokens = PortalGlassTokens(
  isDark = false,
  glassSurface = Color(0xFFFFFFFF),
  glassSurfaceElevated = Color(0xFFFFFFFF),
  glassBorder = Color(0xFFE5E4F1),
  glassHighlight = CobaltPrimary.copy(alpha = 0.08f),
  neuLightShadow = Color.Transparent,
  neuDarkShadow = Color(0x14161626),
  neuBevelTop = Color(0xFFE5E4F1),
  neuBevelBottom = Color(0xFFE5E4F1),
  primaryAccent = CobaltPrimary,
  primaryAccentBg = CobaltContainer,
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
  primaryButtonBg = Color(0xFF6346F2),
  successButtonBg = Color(0xFF059669),
  dangerButtonBg = Color(0xFFE11D48),
  auroraStart = AuroraLightTop,
  auroraMid = AuroraLightMid,
  auroraEnd = AuroraLightBottom,
  orbPrimary = Color.Transparent,
  orbSecondary = Color.Transparent,
  orbTertiary = Color.Transparent,
)

private val DarkGlassTokens = PortalGlassTokens(
  isDark = true,
  glassSurface = Color(0xFF161925),
  glassSurfaceElevated = Color(0xFF1C2032),
  glassBorder = Color(0xFF2B3046),
  glassHighlight = DarkPrimary.copy(alpha = 0.14f),
  neuLightShadow = Color.Transparent,
  neuDarkShadow = Color(0x33000000),
  neuBevelTop = Color(0xFF2B3046),
  neuBevelBottom = Color(0xFF2B3046),
  primaryAccent = DarkCobaltAccent,
  primaryAccentBg = DarkCobaltBg,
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
  primaryButtonBg = Color(0xFF7C5DFA),
  successButtonBg = Color(0xFF10B981),
  dangerButtonBg = Color(0xFFE11D48),
  auroraStart = AuroraDarkTop,
  auroraMid = AuroraDarkMid,
  auroraEnd = AuroraDarkBottom,
  orbPrimary = Color.Transparent,
  orbSecondary = Color.Transparent,
  orbTertiary = Color.Transparent,
)

val LocalPortalGlassTokens = staticCompositionLocalOf { LightGlassTokens }

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnPrimary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSecondaryContainer,
  tertiary = DarkTertiary,
  onTertiary = DarkOnPrimary,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = DarkOnTertiaryContainer,
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  surfaceContainerLowest = Color(0xFF0E1019),
  surfaceContainerLow = Color(0xFF131622),
  surfaceContainer = Color(0xFF161925),
  surfaceContainerHigh = Color(0xFF1E2235),
  surfaceContainerHighest = Color(0xFF272C42),
  outline = DarkOutline,
  outlineVariant = Color(0xFF2B3046),
  error = DarkError,
  onError = DarkOnError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
)

private val LightColorScheme = lightColorScheme(
  primary = CobaltPrimary,
  onPrimary = Color.White,
  primaryContainer = CobaltContainer,
  onPrimaryContainer = OnCobaltContainer,
  secondary = SkySecondary,
  onSecondary = Color.White,
  secondaryContainer = SkyContainer,
  onSecondaryContainer = OnSkyContainer,
  tertiary = AmberTertiary,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainer,
  onTertiaryContainer = OnAmberContainer,
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFFAFAFE),
  surfaceContainer = Color(0xFFF3F2FA),
  surfaceContainerHigh = Color(0xFFECEAF6),
  surfaceContainerHighest = Color(0xFFE4E2F2),
  outline = LightOutline,
  outlineVariant = Color(0xFFE5E4F1),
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

@Composable
fun LearningPortalTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

  CompositionLocalProvider(
    LocalPortalGlassTokens provides glassTokens,
    LocalContentColor provides colorScheme.onBackground,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PortalTypography,
      shapes = PortalShapes,
      content = {
        CompositionLocalProvider(
          LocalContentColor provides colorScheme.onBackground,
          content = content,
        )
      },
    )
  }
}
