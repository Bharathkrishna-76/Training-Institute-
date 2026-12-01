package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 adaptive window width buckets derived from actual available container constraints.
 */
enum class PortalWindowWidthClass {
  COMPACT,
  MEDIUM,
  EXPANDED,
}

@Immutable
data class PortalLayoutMetrics(
  val widthDp: Dp = 393.dp,
  val heightDp: Dp = 800.dp,
  val fontScale: Float = 1f,
) {
  val widthClass: PortalWindowWidthClass
    get() = when {
      widthDp >= 840.dp -> PortalWindowWidthClass.EXPANDED
      widthDp >= 600.dp -> PortalWindowWidthClass.MEDIUM
      else -> PortalWindowWidthClass.COMPACT
    }

  /** Very narrow phones (e.g. 320dp width). */
  val isVeryCompactWidth: Boolean get() = widthDp < 360.dp

  /** Landscape phones or compact-height split-screen windows. */
  val isCompactHeight: Boolean get() = heightDp < 520.dp

  val isLandscape: Boolean get() = widthDp > heightDp

  /** Accessibility enlarged system font scaling. */
  val isLargeFontScale: Boolean get() = fontScale >= 1.25f

  /** Extra-large system font scaling (1.5x+). */
  val isExtraLargeFontScale: Boolean get() = fontScale >= 1.45f

  /** Prefer stacking paired buttons vertically to avoid horizontal text clipping. */
  val preferStackedActions: Boolean
    get() = isVeryCompactWidth || (widthDp < 420.dp && isLargeFontScale) || isExtraLargeFontScale

  /** Prefer wrapping dense header rows (title + trailing status pill). */
  val preferWrappedHeaders: Boolean
    get() = isVeryCompactWidth || (widthDp < 400.dp && isLargeFontScale)

  /** Adaptive horizontal screen edge padding following the 8dp / 4dp Material grid. */
  val horizontalPadding: Dp
    get() = when {
      widthDp < 360.dp -> 12.dp
      widthDp < 600.dp -> 16.dp
      widthDp < 840.dp -> 20.dp
      else -> 24.dp
    }

  /** Adaptive internal padding for cards so narrow devices keep generous readable width. */
  val cardPadding: Dp
    get() = if (widthDp < 360.dp) 12.dp else 14.dp

  /** Max readable width for list/dashboard content on tablets & foldables. */
  val contentMaxWidth: Dp
    get() = when (widthClass) {
      PortalWindowWidthClass.COMPACT -> 600.dp
      PortalWindowWidthClass.MEDIUM -> 760.dp
      PortalWindowWidthClass.EXPANDED -> 960.dp
    }

  /** Switch bottom dock to NavigationRail on medium/expanded/landscape widths. */
  val useNavigationRail: Boolean get() = widthDp >= 640.dp

  /** Dynamic dialog scrollable body height cap that remains usable on short landscape screens. */
  val dialogMaxBodyHeight: Dp
    get() = (heightDp * if (isCompactHeight) 0.52f else 0.58f).coerceIn(160.dp, 520.dp)

  /** Standard list padding with safe bottom clearance for FABs and bottom navigation. */
  fun listContentPadding(
    hasFab: Boolean = false,
    extraBottom: Dp = 12.dp,
  ): PaddingValues = PaddingValues(
    start = horizontalPadding,
    end = horizontalPadding,
    top = if (isVeryCompactWidth) 8.dp else 10.dp,
    bottom = if (hasFab) 84.dp + extraBottom else 18.dp + extraBottom,
  )
}

val LocalPortalLayoutMetrics = compositionLocalOf { PortalLayoutMetrics() }

/**
 * Returns the active [PortalLayoutMetrics], computing live container/window fallback metrics
 * when rendered inside a standalone Dialog or unit test without a root provider.
 */
@Composable
fun currentPortalLayoutMetrics(): PortalLayoutMetrics {
  val configuration = LocalConfiguration.current
  val fontScale = LocalDensity.current.fontScale
  val provided = LocalPortalLayoutMetrics.current
  // If no explicit provider has overridden the default values, adapt from current configuration.
  val configWidth = configuration.screenWidthDp.coerceAtLeast(280).dp
  val configHeight = configuration.screenHeightDp.coerceAtLeast(320).dp
  return if (provided.widthDp == 393.dp && provided.heightDp == 800.dp && provided.fontScale == 1f) {
    PortalLayoutMetrics(
      widthDp = configWidth,
      heightDp = configHeight,
      fontScale = fontScale,
    )
  } else {
    provided.copy(fontScale = fontScale)
  }
}

/**
 * Measures the actual available layout bounds via [BoxWithConstraints] and provides
 * [PortalLayoutMetrics] to the entire subtree.
 */
@Composable
fun ProvidePortalLayoutMetrics(
  modifier: Modifier = Modifier,
  content: @Composable (PortalLayoutMetrics) -> Unit,
) {
  val fontScale = LocalDensity.current.fontScale
  BoxWithConstraints(modifier = modifier) {
    val metrics = PortalLayoutMetrics(
      widthDp = maxWidth,
      heightDp = maxHeight,
      fontScale = fontScale,
    )
    CompositionLocalProvider(LocalPortalLayoutMetrics provides metrics) {
      content(metrics)
    }
  }
}

/**
 * Scrollable, IME-safe dialog body container that dynamically constrains its height
 * based on the real window height so forms never clip on small screens, landscape mode,
 * or when the soft keyboard opens.
 */
@Composable
fun ResponsiveDialogBody(
  modifier: Modifier = Modifier,
  verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
  maxHeightFraction: Float = 0.56f,
  minHeightCap: Dp = 160.dp,
  maxHeightCap: Dp = 520.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val configuration = LocalConfiguration.current
  val screenHeight = configuration.screenHeightDp.coerceAtLeast(320)
  val chromeSafeCap = (screenHeight - 240).coerceAtLeast(140)
  val dynamicMaxHeight = minOf((screenHeight * maxHeightFraction).toInt(), chromeSafeCap)
    .dp
    .coerceIn(minHeightCap.coerceAtMost(chromeSafeCap.dp), maxHeightCap)
  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(max = dynamicMaxHeight)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = verticalArrangement,
    content = content,
  )
}

/**
 * Renders two peer actions side-by-side when the viewport is wide enough, and automatically
 * stacks them vertically on narrow screens (<360dp) or enlarged system font scales so button
 * text is never clipped or truncated.
 */
@Composable
fun AdaptiveActionPair(
  modifier: Modifier = Modifier,
  spacing: Dp = 8.dp,
  forceStack: Boolean = false,
  primary: @Composable (Modifier) -> Unit,
  secondary: @Composable (Modifier) -> Unit,
) {
  val metrics = currentPortalLayoutMetrics()
  val shouldStack = forceStack || metrics.preferStackedActions
  if (shouldStack) {
    Column(
      modifier = modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
      primary(Modifier.fillMaxWidth())
      secondary(Modifier.fillMaxWidth())
    }
  } else {
    Row(
      modifier = modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(spacing),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      primary(Modifier.weight(1f))
      secondary(Modifier.weight(1f))
    }
  }
}
