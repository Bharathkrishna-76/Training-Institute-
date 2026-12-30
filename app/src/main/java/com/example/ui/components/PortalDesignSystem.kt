package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * Stylish icon container styles used across Admin, Staff, and Student models
 * so visual hierarchy is immediately scannable and never monotonous.
 */
enum class IconBadgeStyle {
  /** Smooth diagonal gradient squircle with crisp white icon — hero headers & KPIs. */
  GRADIENT_SQUIRCLE,
  /** Soft halo ring wrapping an inner tinted circle — courses, status & milestones. */
  RINGED_CIRCLE,
  /** Layered duotone pill with top specular highlight — option tiles & exam modes. */
  DUOTONE_PILL,
  /** Crisp bordered surface badge with micro accent dot — documents, logs & specs. */
  OUTLINED_GEM,
}

@Composable
fun StylishIconBadge(
  icon: ImageVector,
  contentDescription: String?,
  accentColor: Color,
  modifier: Modifier = Modifier,
  style: IconBadgeStyle = IconBadgeStyle.DUOTONE_PILL,
  size: Dp = 40.dp,
  iconSize: Dp = 20.dp,
) {
  val tokens = LocalPortalGlassTokens.current
  val shape = if (style == IconBadgeStyle.RINGED_CIRCLE) CircleShape else RoundedCornerShape(10.dp)
  val containerBg = accentColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(containerBg),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = accentColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * 1) Hero Banner Card: clean, refined solid Material 3 purple header surface without decorative rings.
 */
@Composable
fun GradientHeroBannerCard(
  accentColor: Color,
  modifier: Modifier = Modifier,
  shape: Shape? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = com.example.ui.theme.LocalPortalDesignConfig.current
  val resolvedShape = shape ?: RoundedCornerShape(designConfig.corners.largeDp)
  val startColor = if (tokens.isDark) {
    lerp(accentColor, Color(0xFF1B1F3B), 0.50f)
  } else {
    accentColor
  }
  val endColor = if (tokens.isDark) {
    lerp(designConfig.palette.darkSecondaryColor, Color(0xFF111827), 0.62f)
  } else {
    lerp(accentColor, designConfig.palette.secondaryColor, 0.42f)
  }
  val bgBrush = if (designConfig.designStyle == com.example.ui.theme.PortalDesignStyle.MODERN_FLAT) {
    Brush.linearGradient(listOf(startColor, startColor))
  } else {
    Brush.linearGradient(listOf(startColor, endColor))
  }
  val elevation = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> 6.dp
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> 4.dp
    else -> 0.dp
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = resolvedShape,
    color = Color.Transparent,
    contentColor = Color.White,
    shadowElevation = elevation,
    border = if (tokens.isDark || designConfig.designStyle == com.example.ui.theme.PortalDesignStyle.LUXURY_OUTLINED) {
      BorderStroke(1.dp, Color.White.copy(alpha = if (tokens.isDark) 0.18f else 0.28f))
    } else {
      null
    },
  ) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(bgBrush),
        content = content,
      )
    }
  }
}

/**
 * 2) Accent Rail Card adapting corner radius, glass depth, and neumorphic shadow to PortalDesignConfig.
 */
@Composable
fun AccentRailCard(
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  shape: Shape? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = com.example.ui.theme.LocalPortalDesignConfig.current
  val resolvedShape = shape ?: RoundedCornerShape(designConfig.corners.mediumDp)
  val surfaceBg = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> tokens.glassSurface
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> tokens.glassSurfaceElevated
    else -> if (tokens.isDark) {
      lerp(MaterialTheme.colorScheme.surfaceContainerHigh, accentColor, 0.05f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    }
  }
  val elevation = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> if (tokens.isDark) 6.dp else 4.dp
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> 2.dp
    else -> 0.dp
  }
  val borderStroke = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.LUXURY_OUTLINED -> BorderStroke(1.3.dp, accentColor.copy(alpha = if (tokens.isDark) 0.50f else 0.42f))
    else -> BorderStroke(1.dp, accentColor.copy(alpha = if (tokens.isDark) 0.30f else 0.22f))
  }

  val cardModifier = if (onClick != null) {
    modifier
      .fillMaxWidth()
      .clip(resolvedShape)
      .clickable(enabled = enabled, onClick = onClick)
  } else {
    modifier.fillMaxWidth()
  }

  Surface(
    modifier = cardModifier,
    shape = resolvedShape,
    color = surfaceBg,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = borderStroke,
    shadowElevation = elevation,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Min),
    ) {
      Box(
        modifier = Modifier
          .width(4.dp)
          .fillMaxHeight()
          .background(accentColor),
      )
      Column(
        modifier = Modifier.weight(1f),
        content = content,
      )
    }
  }
}

/**
 * 3) Tonal Inset Card adapting surface style, borders, shadows, and corners to PortalDesignConfig.
 */
@Composable
fun TonalInsetCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  accentColor: Color? = null,
  shape: Shape? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = com.example.ui.theme.LocalPortalDesignConfig.current
  val resolvedShape = shape ?: RoundedCornerShape(designConfig.corners.mediumDp)
  val bgColor = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> tokens.glassSurface
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> tokens.glassSurfaceElevated
    else -> if (tokens.isDark) {
      MaterialTheme.colorScheme.surfaceContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    }
  }
  val borderColor = if (designConfig.designStyle == com.example.ui.theme.PortalDesignStyle.LUXURY_OUTLINED && accentColor != null) {
    accentColor.copy(alpha = if (tokens.isDark) 0.44f else 0.36f)
  } else {
    tokens.glassBorder
  }
  val elevation = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> if (tokens.isDark) 5.dp else 4.dp
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> 1.5.dp
    else -> 0.dp
  }

  val interactive = if (onClick != null) {
    modifier
      .fillMaxWidth()
      .clip(resolvedShape)
      .clickable(enabled = enabled, onClick = onClick)
  } else {
    modifier.fillMaxWidth()
  }

  Surface(
    modifier = interactive,
    shape = resolvedShape,
    color = bgColor,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = elevation,
  ) {
    Column(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

/**
 * 4) Outlined Editorial Card adapting surface style, corners, and accent border to PortalDesignConfig.
 */
@Composable
fun OutlinedEditorialCard(
  modifier: Modifier = Modifier,
  accentColor: Color? = null,
  shape: Shape? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = com.example.ui.theme.LocalPortalDesignConfig.current
  val resolvedShape = shape ?: RoundedCornerShape(designConfig.corners.largeDp)
  val bgColor = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> tokens.glassSurface
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> tokens.glassSurfaceElevated
    else -> if (tokens.isDark) {
      MaterialTheme.colorScheme.surfaceContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    }
  }
  val borderColor = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.LUXURY_OUTLINED ->
      accentColor?.copy(alpha = if (tokens.isDark) 0.50f else 0.42f) ?: tokens.glassBorder
    else -> accentColor?.copy(alpha = if (tokens.isDark) 0.30f else 0.22f) ?: tokens.glassBorder
  }
  val elevation = when (designConfig.designStyle) {
    com.example.ui.theme.PortalDesignStyle.NEUMORPHISM -> if (tokens.isDark) 6.dp else 4.dp
    com.example.ui.theme.PortalDesignStyle.GLASSMORPHISM -> 2.dp
    else -> 0.dp
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = resolvedShape,
    color = bgColor,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(
      width = if (designConfig.designStyle == com.example.ui.theme.PortalDesignStyle.LUXURY_OUTLINED) 1.3.dp else 1.dp,
      color = borderColor,
    ),
    shadowElevation = elevation,
  ) {
    Column(modifier = Modifier.fillMaxWidth(), content = content)
  }
}

/**
 * 5) Vibrant Colorful Bento KPI Metric Card: soft pastel/jewel tint unique to each metric's accentColor,
 *    crisp colored border, bold JetBrains Mono numeric readout, and Outfit label.
 */
@Composable
fun BentoMetricCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val bgColor = if (tokens.isDark) {
    lerp(MaterialTheme.colorScheme.surfaceContainerHigh, accentColor, 0.14f)
  } else {
    lerp(Color.White, accentColor, 0.08f)
  }
  val shape = RoundedCornerShape(18.dp)

  Surface(
    modifier = modifier,
    shape = shape,
    color = bgColor,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = if (tokens.isDark) 0.36f else 0.24f)),
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(if (metrics.isVeryCompactWidth) 11.dp else 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(if (metrics.isVeryCompactWidth) 34.dp else 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(19.dp),
          )
        }
        if (!subtitle.isNullOrBlank()) {
          Surface(
            color = accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.15f),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = accentColor,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = value,
          style = (if (metrics.isVeryCompactWidth) {
            MaterialTheme.typography.titleLarge
          } else {
            MaterialTheme.typography.headlineSmall
          }).copy(fontFamily = JetBrainsMonoFontFamily),
          fontWeight = FontWeight.ExtraBold,
          color = accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/**
 * Clean Material 3 Primary Filled Button.
 */
@Composable
fun PortalPrimaryButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  accentColor: Color = LocalPortalGlassTokens.current.primaryButtonBg,
  shape: Shape = RoundedCornerShape(12.dp),
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    colors = ButtonDefaults.buttonColors(
      containerColor = accentColor,
      contentColor = Color.White,
      disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
      disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    contentPadding = contentPadding,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 44.dp),
    content = content,
  )
}

/**
 * Clean Material 3 Soft Tonal Button.
 */
@Composable
fun PortalSoftActionButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  accentColor: Color = LocalPortalGlassTokens.current.primaryAccent,
  shape: Shape = RoundedCornerShape(12.dp),
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val bg = if (enabled) {
    accentColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant
  }
  val fg = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

  Button(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    colors = ButtonDefaults.buttonColors(
      containerColor = bg,
      contentColor = fg,
      disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
      disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    contentPadding = contentPadding,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 44.dp),
    content = content,
  )
}

/**
 * Clean Material 3 Outlined Button.
 */
@Composable
fun PortalOutlinedActionButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  accentColor: Color = MaterialTheme.colorScheme.onSurface,
  shape: Shape = RoundedCornerShape(12.dp),
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    border = BorderStroke(
      width = 1.dp,
      color = if (enabled) tokens.glassBorder else MaterialTheme.colorScheme.outlineVariant,
    ),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = Color.Transparent,
      contentColor = accentColor,
    ),
    contentPadding = contentPadding,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 44.dp),
    content = content,
  )
}

/**
 * Compact Clean Icon Action Button guaranteeing 48dp touch accessibility.
 */
@Composable
fun PortalActionIconPill(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  tint: Color,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val tokens = LocalPortalGlassTokens.current
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(10.dp),
    color = tint.copy(alpha = if (tokens.isDark) 0.16f else 0.09f),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Box(
      modifier = Modifier.padding(9.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/* ============================================================================
 * ANIMATED SHIMMER SKELETON LAYOUTS (Replacing generic loading spinners)
 * ============================================================================ */

@Composable
fun rememberPortalShimmerBrush(): Brush {
  val tokens = LocalPortalGlassTokens.current
  val baseColor = if (tokens.isDark) Color(0xFF1F2F4D) else Color(0xFFE2EBF7)
  val highlightColor = if (tokens.isDark) Color(0xFF334C78) else Color(0xFFF8FBFF)

  val transition = rememberInfiniteTransition(label = "portal_shimmer_transition")
  val translateAnim by transition.animateFloat(
    initialValue = -300f,
    targetValue = 1100f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1250, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "portal_shimmer_offset",
  )

  return Brush.linearGradient(
    colors = listOf(baseColor, highlightColor, baseColor),
    start = Offset(translateAnim - 240f, 0f),
    end = Offset(translateAnim, 240f),
  )
}

@Composable
fun SkeletonBox(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(8.dp),
  brush: Brush = rememberPortalShimmerBrush(),
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(brush),
  )
}

@Composable
fun CourseListSkeleton(
  count: Int = 3,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_courses_list"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SkeletonBox(modifier = Modifier.size(10.dp), shape = CircleShape, brush = shimmer)
      SkeletonBox(modifier = Modifier.width(110.dp).height(14.dp), brush = shimmer)
    }
    repeat(count) {
      TonalInsetCard {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SkeletonBox(modifier = Modifier.size(48.dp), shape = CircleShape, brush = shimmer)
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SkeletonBox(modifier = Modifier.width(54.dp).height(16.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
              SkeletonBox(modifier = Modifier.width(76.dp).height(16.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
            }
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.85f).height(16.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.58f).height(12.dp), brush = shimmer)
          }
        }
      }
    }
  }
}

@Composable
fun MaterialListSkeleton(
  count: Int = 4,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_materials_list"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    SkeletonBox(modifier = Modifier.width(140.dp).height(14.dp), brush = shimmer)
    repeat(count) {
      TonalInsetCard {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SkeletonBox(modifier = Modifier.size(width = 58.dp, height = 34.dp), shape = RoundedCornerShape(10.dp), brush = shimmer)
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.78f).height(15.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.52f).height(12.dp), brush = shimmer)
          }
          SkeletonBox(modifier = Modifier.size(34.dp), shape = RoundedCornerShape(10.dp), brush = shimmer)
        }
      }
    }
  }
}

@Composable
fun StudentListSkeleton(
  count: Int = 3,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_students_list"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    repeat(count) {
      OutlinedEditorialCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SkeletonBox(modifier = Modifier.size(44.dp), shape = CircleShape, brush = shimmer)
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SkeletonBox(modifier = Modifier.fillMaxWidth(0.62f).height(16.dp), brush = shimmer)
              SkeletonBox(modifier = Modifier.fillMaxWidth(0.84f).height(12.dp), brush = shimmer)
            }
            SkeletonBox(modifier = Modifier.width(68.dp).height(24.dp), shape = RoundedCornerShape(50), brush = shimmer)
          }
          SkeletonBox(modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), brush = shimmer)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBox(modifier = Modifier.width(78.dp).height(32.dp), shape = RoundedCornerShape(10.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.width(86.dp).height(32.dp), shape = RoundedCornerShape(10.dp), brush = shimmer)
          }
        }
      }
    }
  }
}

@Composable
fun McqQuestionListSkeleton(
  count: Int = 3,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_mcq_list"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    repeat(count) {
      OutlinedEditorialCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(modifier = Modifier.width(38.dp).height(20.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.width(64.dp).height(20.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.width(56.dp).height(20.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
          }
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.92f).height(16.dp), brush = shimmer)
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.68f).height(14.dp), brush = shimmer)
          repeat(2) {
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(30.dp), shape = RoundedCornerShape(8.dp), brush = shimmer)
          }
        }
      }
    }
  }
}

@Composable
fun ActivityLogSkeleton(
  count: Int = 4,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_activity_logs"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    repeat(count) {
      TonalInsetCard {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            SkeletonBox(modifier = Modifier.width(104.dp).height(20.dp), shape = RoundedCornerShape(6.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.width(64.dp).height(14.dp), brush = shimmer)
          }
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.88f).height(14.dp), brush = shimmer)
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.54f).height(12.dp), brush = shimmer)
        }
      }
    }
  }
}

@Composable
fun StaffListSkeleton(
  count: Int = 2,
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_staff_list"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    repeat(count) {
      OutlinedEditorialCard {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SkeletonBox(modifier = Modifier.size(44.dp), shape = CircleShape, brush = shimmer)
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(15.dp), brush = shimmer)
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp), brush = shimmer)
          }
          SkeletonBox(modifier = Modifier.width(42.dp).height(24.dp), shape = RoundedCornerShape(50), brush = shimmer)
        }
      }
    }
  }
}

@Composable
fun DashboardMetricsSkeleton(
  modifier: Modifier = Modifier,
) {
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_dashboard_metrics"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    TonalInsetCard {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SkeletonBox(modifier = Modifier.size(44.dp), shape = CircleShape, brush = shimmer)
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(16.dp), brush = shimmer)
          SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp), brush = shimmer)
        }
        SkeletonBox(modifier = Modifier.width(72.dp).height(26.dp), shape = RoundedCornerShape(50), brush = shimmer)
      }
    }
  }
}

@Composable
fun ExamSessionSkeleton(
  title: String,
  wishText: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val shimmer = rememberPortalShimmerBrush()
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(20.dp)
      .testTag("skeleton_exam_loading"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = wishText,
        style = MaterialTheme.typography.bodySmall,
        color = tokens.successText,
        fontWeight = FontWeight.SemiBold,
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      repeat(5) {
        SkeletonBox(modifier = Modifier.size(36.dp), shape = RoundedCornerShape(8.dp), brush = shimmer)
      }
    }
    SkeletonBox(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(14.dp), brush = shimmer)
    repeat(4) {
      SkeletonBox(modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), brush = shimmer)
    }
  }
}

/**
 * Icon-and-symbol designer button: communicates action visually through a sculpted icon tile
 * and optional compact numeric badge — zero verbose button prose, full 48dp touch accessibility.
 */
@Composable
fun DesignerSymbolButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalPortalGlassTokens.current.primaryButtonBg,
  filled: Boolean = false,
  enabled: Boolean = true,
  badgeText: String? = null,
) {
  val tokens = LocalPortalGlassTokens.current
  val shape = RoundedCornerShape(12.dp)
  val bgColor = when {
    !enabled -> MaterialTheme.colorScheme.surfaceVariant
    filled -> accentColor
    tokens.isDark -> accentColor.copy(alpha = 0.16f)
    else -> accentColor.copy(alpha = 0.10f)
  }
  val iconTint = when {
    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    filled -> Color.White
    else -> accentColor
  }

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    color = bgColor,
    contentColor = iconTint,
    shadowElevation = 0.dp,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 44.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (badgeText != null) 12.dp else 13.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = iconTint,
        modifier = Modifier.size(20.dp),
      )
      if (!badgeText.isNullOrBlank()) {
        Spacer(Modifier.width(5.dp))
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (filled) Color.White else accentColor,
          maxLines = 1,
        )
      }
    }
  }
}

/**
 * Compact Circular Progress Ring indicator (matching the StudyZen list card right-side rings).
 */
@Composable
fun CircularPercentRing(
  percent: Int,
  accentColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  centerText: String = "${percent.coerceIn(0, 100)}%",
) {
  val tokens = LocalPortalGlassTokens.current
  val clamped = (percent.coerceIn(0, 100) / 100f)
  val trackColor = accentColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size)) {
      val strokePx = 3.5.dp.toPx()
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = androidx.compose.ui.graphics.StrokeCap.Round),
      )
      if (clamped > 0f) {
        drawArc(
          color = accentColor,
          startAngle = -90f,
          sweepAngle = 360f * clamped,
          useCenter = false,
          style = Stroke(width = strokePx, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
      }
    }
    Text(
      text = centerText,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

data class RingBreakdownSlice(
  val label: String,
  val valueLabel: String,
  val weight: Float,
  val color: Color,
)

/**
 * StudyZen-style Segmented Radial Tick Donut Chart with centered total readout and legend bars.
 */
@Composable
fun SegmentedRadialRingChart(
  centerValue: String,
  centerCaption: String,
  slices: List<RingBreakdownSlice>,
  modifier: Modifier = Modifier,
  ringSize: Dp = 148.dp,
) {
  val tokens = LocalPortalGlassTokens.current
  val totalWeight = slices.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
  val totalTicks = 54
  val emptyTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (tokens.isDark) 0.45f else 0.6f)

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier.size(ringSize),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(ringSize)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension / 2f - 4.dp.toPx()
        val innerR = outerR - 16.dp.toPx()
        val strokeW = 2.6.dp.toPx()

        for (i in 0 until totalTicks) {
          val fraction = i.toFloat() / totalTicks.toFloat()
          var acc = 0f
          var tickColor = emptyTrackColor
          if (slices.isNotEmpty() && slices.any { it.weight > 0f }) {
            for (slice in slices) {
              val nextAcc = acc + (slice.weight / totalWeight)
              if (fraction < nextAcc) {
                tickColor = slice.color
                break
              }
              acc = nextAcc
            }
          }
          val angleRad = Math.toRadians((i * (360.0 / totalTicks)) - 90.0)
          val cosA = kotlin.math.cos(angleRad).toFloat()
          val sinA = kotlin.math.sin(angleRad).toFloat()
          drawLine(
            color = tickColor,
            start = Offset(cx + innerR * cosA, cy + innerR * sinA),
            end = Offset(cx + outerR * cosA, cy + outerR * sinA),
            strokeWidth = strokeW,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
          )
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = centerValue,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = centerCaption,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (slices.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        slices.take(3).forEach { slice ->
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .width(4.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(50))
                .background(slice.color),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = slice.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = slice.valueLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

