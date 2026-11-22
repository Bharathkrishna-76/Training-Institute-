package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
  // Neumorphic dual-shadow & specular bevel tokens
  val neuLightShadow: Color,
  val neuDarkShadow: Color,
  val neuBevelTop: Color,
  val neuBevelBottom: Color,
  // Theme-adaptive semantic text & pill container tokens (always high contrast in Light & Dark)
  val primaryAccent: Color,
  val primaryAccentBg: Color,
  val successText: Color,
  val successBg: Color,
  val warningText: Color,
  val warningBg: Color,
  val dangerText: Color,
  val dangerBg: Color,
  val primaryButtonBg: Color,
  val successButtonBg: Color,
  val dangerButtonBg: Color,
  // Aurora canvas backdrop tokens
  val auroraStart: Color,
  val auroraMid: Color,
  val auroraEnd: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
)

private val LightGlassTokens = PortalGlassTokens(
  isDark = false,
  glassSurface = Color(0xFFF1F5FC),
  glassSurfaceElevated = Color(0xFFF7FAFF),
  glassBorder = Color(0xFFD6E2F2),
  glassHighlight = CobaltPrimary.copy(alpha = 0.14f),
  neuLightShadow = Color(0xFFFFFFFF),
  neuDarkShadow = Color(0xFFAABBD4),
  neuBevelTop = Color(0xFFFFFFFF),
  neuBevelBottom = Color(0xFFC5D5EB),
  primaryAccent = CobaltPrimary,
  primaryAccentBg = CobaltContainer,
  successText = StatusActiveEmerald,
  successBg = StatusActiveBg,
  warningText = StatusWarningAmber,
  warningBg = StatusWarningBg,
  dangerText = StatusExpiredCrimson,
  dangerBg = StatusExpiredBg,
  primaryButtonBg = Color(0xFF2563EB),
  successButtonBg = Color(0xFF059669),
  dangerButtonBg = Color(0xFFDC2626),
  auroraStart = AuroraLightTop,
  auroraMid = AuroraLightMid,
  auroraEnd = AuroraLightBottom,
  orbPrimary = AuroraLightOrbOne.copy(alpha = 0.16f),
  orbSecondary = AuroraLightOrbTwo.copy(alpha = 0.14f),
  orbTertiary = AuroraLightOrbThree.copy(alpha = 0.14f),
)

private val DarkGlassTokens = PortalGlassTokens(
  isDark = true,
  glassSurface = Color(0xFF16223A),
  glassSurfaceElevated = Color(0xFF1D2C4A),
  glassBorder = Color(0xFF324870),
  glassHighlight = DarkPrimary.copy(alpha = 0.24f),
  neuLightShadow = Color(0xFF2B416B),
  neuDarkShadow = Color(0xFF050A14),
  neuBevelTop = Color(0xFF395385),
  neuBevelBottom = Color(0xFF0B1222),
  primaryAccent = DarkCobaltAccent,
  primaryAccentBg = DarkCobaltBg,
  successText = DarkStatusActiveEmerald,
  successBg = DarkStatusActiveBg,
  warningText = DarkStatusWarningAmber,
  warningBg = DarkStatusWarningBg,
  dangerText = DarkStatusExpiredCrimson,
  dangerBg = DarkStatusExpiredBg,
  primaryButtonBg = Color(0xFF2563EB),
  successButtonBg = Color(0xFF059669),
  dangerButtonBg = Color(0xFFDC2626),
  auroraStart = AuroraDarkTop,
  auroraMid = AuroraDarkMid,
  auroraEnd = AuroraDarkBottom,
  orbPrimary = AuroraDarkOrbOne.copy(alpha = 0.18f),
  orbSecondary = AuroraDarkOrbTwo.copy(alpha = 0.16f),
  orbTertiary = AuroraDarkOrbThree.copy(alpha = 0.14f),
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
  surfaceContainerLowest = Color(0xFF0D1424),
  surfaceContainerLow = Color(0xFF141F35),
  surfaceContainer = Color(0xFF192640),
  surfaceContainerHigh = Color(0xFF1E2D4C),
  surfaceContainerHighest = Color(0xFF26385C),
  outline = DarkOutline,
  outlineVariant = Color(0xFF354A73),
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
  surfaceContainerLow = Color(0xFFF4F8FE),
  surfaceContainer = Color(0xFFEDF3FB),
  surfaceContainerHigh = Color(0xFFE7EFFA),
  surfaceContainerHighest = Color(0xFFDFE9F7),
  outline = LightOutline,
  outlineVariant = Color(0xFFCBD8EB),
  error = LightError,
  onError = LightOnError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
)

val PortalShapes = Shapes(
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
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

  CompositionLocalProvider(LocalPortalGlassTokens provides glassTokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PortalTypography,
      shapes = PortalShapes,
      content = content,
    )
  }
}
