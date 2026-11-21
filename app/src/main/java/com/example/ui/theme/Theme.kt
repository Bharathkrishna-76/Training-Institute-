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
  val auroraStart: Color,
  val auroraMid: Color,
  val auroraEnd: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
)

private val LightGlassTokens = PortalGlassTokens(
  isDark = false,
  glassSurface = Color.White.copy(alpha = 0.78f),
  glassSurfaceElevated = Color.White.copy(alpha = 0.90f),
  glassBorder = Color.White.copy(alpha = 0.85f),
  glassHighlight = CobaltPrimary.copy(alpha = 0.14f),
  auroraStart = AuroraLightTop,
  auroraMid = AuroraLightMid,
  auroraEnd = AuroraLightBottom,
  orbPrimary = AuroraLightOrbOne.copy(alpha = 0.24f),
  orbSecondary = AuroraLightOrbTwo.copy(alpha = 0.20f),
  orbTertiary = AuroraLightOrbThree.copy(alpha = 0.20f),
)

private val DarkGlassTokens = PortalGlassTokens(
  isDark = true,
  glassSurface = Color(0xFF111B33).copy(alpha = 0.76f),
  glassSurfaceElevated = Color(0xFF172544).copy(alpha = 0.88f),
  glassBorder = Color.White.copy(alpha = 0.14f),
  glassHighlight = DarkPrimary.copy(alpha = 0.22f),
  auroraStart = AuroraDarkTop,
  auroraMid = AuroraDarkMid,
  auroraEnd = AuroraDarkBottom,
  orbPrimary = AuroraDarkOrbOne.copy(alpha = 0.28f),
  orbSecondary = AuroraDarkOrbTwo.copy(alpha = 0.24f),
  orbTertiary = AuroraDarkOrbThree.copy(alpha = 0.22f),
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
  outline = DarkOutline,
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
  outline = LightOutline,
)

val PortalShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(26.dp),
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
