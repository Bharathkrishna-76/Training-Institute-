package com.example.ui.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.model.ThemePreference
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.PortalBackgroundStyle
import com.example.ui.theme.PortalCornerPreset
import com.example.ui.theme.PortalDesignConfig
import com.example.ui.theme.PortalDesignStyle
import com.example.ui.theme.PortalLayoutDensity
import com.example.ui.theme.PortalNavLayoutStyle
import com.example.ui.theme.PortalPalettePreset
import com.example.ui.theme.PortalTypographyPreset
import com.example.ui.theme.ReaderComfortMode
import java.io.File

/**
 * Compact palette/layout studio trigger icon button for TopAppBars across all roles.
 */
@Composable
fun DesignStudioTopBarButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  IconButton(
    onClick = onClick,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .testTag("design_studio_topbar_button"),
  ) {
    Icon(
      imageVector = Icons.Filled.Palette,
      contentDescription = "Customize UI Theme & Layout",
      tint = tokens.primaryAccent,
    )
  }
}

/**
 * Full-width floating pill capsule navigation bar with spring-animated active pill indicators.
 */
@Composable
fun PortalFloatingPillNavBar(
  items: List<PortalCurvedNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current
  val metrics = currentPortalLayoutMetrics()
  val barCorner = (designConfig.corners.largeDp + 8.dp).coerceIn(20.dp, 34.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = if (metrics.isVeryCompactWidth) 8.dp else 14.dp, vertical = 8.dp)
      .testTag("portal_floating_pill_nav_bar"),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(barCorner),
      color = tokens.glassSurfaceElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(
        width = if (designConfig.designStyle == PortalDesignStyle.LUXURY_OUTLINED) 1.3.dp else 1.dp,
        color = tokens.glassBorder,
      ),
      shadowElevation = if (tokens.isDark) 8.dp else 6.dp,
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val isSelected = selectedIndex == item.index
          val bgColor by animateColorAsState(
            targetValue = if (isSelected) tokens.primaryAccent else Color.Transparent,
            animationSpec = tween(if (designConfig.animationsEnabled) 220 else 0),
            label = "pill_nav_bg_${item.index}",
          )
          val fgColor by animateColorAsState(
            targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(if (designConfig.animationsEnabled) 220 else 0),
            label = "pill_nav_fg_${item.index}",
          )
          val scale by animateFloatAsState(
            targetValue = if (isSelected && designConfig.animationsEnabled) 1.03f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "pill_nav_scale_${item.index}",
          )
          val hPad by animateDpAsState(
            targetValue = if (isSelected) 14.dp else 10.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "pill_nav_pad_${item.index}",
          )

          Surface(
            onClick = { onSelect(item.index) },
            shape = RoundedCornerShape(50),
            color = bgColor,
            contentColor = fgColor,
            modifier = Modifier
              .weight(1f)
              .scale(scale)
              .minimumInteractiveComponentSize()
              .semantics {
                selected = isSelected
                contentDescription = item.contentDescription
              }
              .testTag(item.testTag),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            ) {
              Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(19.dp),
              )
              if (isSelected || items.size <= 4 && !metrics.isVeryCompactWidth) {
                Text(
                  text = item.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = fgColor,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Clean full-width Material 3 Classic Bottom Navigation Bar.
 */
@Composable
fun PortalClassicBottomBar(
  items: List<PortalCurvedNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  Column(modifier = modifier.fillMaxWidth().testTag("portal_classic_bottom_nav_bar")) {
    HorizontalDivider(thickness = 1.dp, color = tokens.glassBorder)
    NavigationBar(
      containerColor = tokens.glassSurfaceElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      tonalElevation = 0.dp,
      windowInsets = WindowInsets.navigationBars,
    ) {
      val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = tokens.primaryAccent,
        selectedTextColor = tokens.primaryAccent,
        indicatorColor = tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      items.forEach { item ->
        val isSelected = selectedIndex == item.index
        NavigationBarItem(
          selected = isSelected,
          onClick = { onSelect(item.index) },
          colors = colors,
          icon = {
            Icon(
              imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
              contentDescription = item.contentDescription,
            )
          },
          label = {
            Text(
              text = item.label,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          modifier = Modifier.testTag(item.testTag),
        )
      }
    }
  }
}

/**
 * Sleek scrollable Top Pill Tab Strip mounted beneath the TopAppBar for `TOP_TABS` layout mode,
 * freeing up the entire bottom viewport for distraction-free reading and dashboards.
 */
@Composable
fun PortalTopTabBar(
  items: List<PortalCurvedNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current
  Surface(
    color = tokens.glassSurfaceElevated,
    contentColor = MaterialTheme.colorScheme.onSurface,
    modifier = modifier
      .fillMaxWidth()
      .testTag("portal_top_tabs_nav_bar"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val isSelected = selectedIndex == item.index
          val bgColor by animateColorAsState(
            targetValue = if (isSelected) tokens.primaryAccent else MaterialTheme.colorScheme.surfaceContainer,
            animationSpec = tween(if (designConfig.animationsEnabled) 180 else 0),
            label = "top_tab_bg_${item.index}",
          )
          val fgColor by animateColorAsState(
            targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(if (designConfig.animationsEnabled) 180 else 0),
            label = "top_tab_fg_${item.index}",
          )
          Surface(
            onClick = { onSelect(item.index) },
            shape = RoundedCornerShape(designConfig.corners.buttonDp),
            color = bgColor,
            contentColor = fgColor,
            border = if (!isSelected) BorderStroke(1.dp, tokens.glassBorder) else null,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .semantics {
                selected = isSelected
                contentDescription = item.contentDescription
              }
              .testTag(item.testTag),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
      HorizontalDivider(thickness = 1.dp, color = tokens.glassBorder)
    }
  }
}

/**
 * Full-screen interactive Design & Layout Studio dialog accessible from TopAppBar & Sidebar across all roles.
 */
@Composable
fun PortalDesignStudioDialog(
  themePreference: ThemePreference,
  designConfig: PortalDesignConfig,
  onSelectThemePreference: (ThemePreference) -> Unit,
  onUpdateDesignConfig: (PortalDesignConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      securePolicy = currentDialogSecurePolicy(),
    ),
  ) {
    SecureDialogWindowFlag()
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 12.dp, vertical = 12.dp)
        .widthIn(max = 580.dp)
        .testTag("design_studio_dialog"),
      shape = RoundedCornerShape(designConfig.corners.largeDp),
      color = MaterialTheme.colorScheme.background,
      contentColor = MaterialTheme.colorScheme.onBackground,
      border = BorderStroke(1.dp, tokens.glassBorder),
      shadowElevation = 12.dp,
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Surface(
          color = tokens.glassSurfaceElevated,
          border = BorderStroke(0.dp, Color.Transparent),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            StylishIconBadge(
              icon = Icons.Filled.Palette,
              contentDescription = "Appearance Studio",
              accentColor = tokens.primaryAccent,
              size = 40.dp,
              iconSize = 20.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Appearance & Layout Studio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${designConfig.designStyle.label} • ${designConfig.navLayout.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            TextButton(
              onClick = { onUpdateDesignConfig(PortalDesignConfig.Default) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("design_studio_reset_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.RestartAlt,
                contentDescription = "Reset appearance defaults",
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("Reset")
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("design_studio_close_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close appearance studio")
            }
          }
        }
        HorizontalDivider(thickness = 1.dp, color = tokens.glassBorder)

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          PortalDesignStudioSection(
            themePreference = themePreference,
            designConfig = designConfig,
            onSelectThemePreference = onSelectThemePreference,
            onUpdateDesignConfig = onUpdateDesignConfig,
          )
        }

        HorizontalDivider(thickness = 1.dp, color = tokens.glassBorder)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(tokens.glassSurfaceElevated)
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(designConfig.corners.buttonDp),
            colors = ButtonDefaults.buttonColors(
              containerColor = tokens.primaryButtonBg,
              contentColor = Color.White,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("design_studio_done_button"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Apply & Close", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

/**
 * Reusable inline Design & Layout Studio panel embedded in both the Dialog and Profile > Appearance tab.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortalDesignStudioSection(
  themePreference: ThemePreference,
  designConfig: PortalDesignConfig,
  onSelectThemePreference: (ThemePreference) -> Unit,
  onUpdateDesignConfig: (PortalDesignConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val corner = designConfig.corners.mediumDp
  val btnCorner = designConfig.corners.buttonDp

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("portal_design_studio_section"),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Live Preview Card + 50-950 Color Shade Strip
    OutlinedEditorialCard(accentColor = tokens.primaryAccent) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(designConfig.density.cardPaddingDp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(designConfig.corners.smallDp))
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    designConfig.palette.primaryScale.s500,
                    designConfig.palette.secondaryColor,
                  ),
                )
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Live System Preview",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${designConfig.palette.label} • ${designConfig.typography.label}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            color = tokens.primaryAccentBg,
            shape = RoundedCornerShape(btnCorner),
          ) {
            Text(
              text = designConfig.corners.label.substringBefore(" "),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = tokens.primaryAccent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        // Complete 50–950 Shade Scale Swatch Bar
        Text(
          text = "Shade Scale (50 – 950)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp)),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          designConfig.palette.primaryScale.allShades.forEach { (shadeName, shadeColor) ->
            Box(
              modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .background(shadeColor),
              contentAlignment = Alignment.Center,
            ) {
              if (shadeName == "50" || shadeName == "500" || shadeName == "950") {
                Text(
                  text = shadeName,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (shadeName == "50") Color(0xFF0F172A) else Color.White,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // 2. Theme Mode (System / Light / Dark)
    StudioGroupCard(
      icon = Icons.Filled.DarkMode,
      title = "Theme Mode",
      subtitle = "Light, Dark, or follow device",
      accentColor = tokens.primaryAccent,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          Triple(ThemePreference.SYSTEM, "System", Icons.Filled.BrightnessAuto),
          Triple(ThemePreference.LIGHT, "Light", Icons.Filled.LightMode),
          Triple(ThemePreference.DARK, "Dark", Icons.Filled.DarkMode),
        ).forEach { (mode, label, icon) ->
          val active = themePreference == mode
          Surface(
            onClick = { onSelectThemePreference(mode) },
            shape = RoundedCornerShape(btnCorner),
            color = if (active) tokens.primaryAccent else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
            border = if (!active) BorderStroke(1.dp, tokens.glassBorder) else null,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("studio_theme_${mode.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            ) {
              Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // 3. Color Palette Preset (6 Palettes with 50-950 shades)
    StudioGroupCard(
      icon = Icons.Filled.Palette,
      title = "Color Palette",
      subtitle = "Applies full 50–950 shade system",
      accentColor = tokens.primaryAccent,
    ) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PortalPalettePreset.entries.forEach { preset ->
          val active = designConfig.palette == preset
          Surface(
            onClick = { onUpdateDesignConfig(designConfig.copy(palette = preset)) },
            shape = RoundedCornerShape(btnCorner),
            color = if (active) preset.primaryScale.s600.copy(alpha = if (tokens.isDark) 0.28f else 0.12f)
            else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
              width = if (active) 2.dp else 1.dp,
              color = if (active) preset.primaryScale.s500 else tokens.glassBorder,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("studio_palette_${preset.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(preset.primaryScale.s500, preset.secondaryColor),
                    )
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (active) {
                  Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp),
                  )
                }
              }
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // 4. Navigation Layout Mode (Transforms Tabs Across All Roles!)
    StudioGroupCard(
      icon = Icons.Filled.SpaceDashboard,
      title = "Navigation Layout",
      subtitle = "Changes tabs & dock across all roles",
      accentColor = tokens.tealAccent,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PortalNavLayoutStyle.entries.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pair.forEach { layout ->
              val active = designConfig.navLayout == layout
              StudioOptionTile(
                label = layout.label,
                subtitle = layout.subtitle,
                active = active,
                accentColor = tokens.tealAccent,
                cornerDp = btnCorner,
                onClick = { onUpdateDesignConfig(designConfig.copy(navLayout = layout)) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("studio_nav_${layout.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // 5. Design System Style (Modern Flat, Glassmorphism, Neumorphism, Bento, Luxury Outlined)
    StudioGroupCard(
      icon = Icons.Filled.Layers,
      title = "Surface Design Style",
      subtitle = "Controls card depth, borders & glass",
      accentColor = tokens.roseAccent,
    ) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PortalDesignStyle.entries.forEach { style ->
          val active = designConfig.designStyle == style
          Surface(
            onClick = { onUpdateDesignConfig(designConfig.copy(designStyle = style)) },
            shape = RoundedCornerShape(btnCorner),
            color = if (active) tokens.roseAccent.copy(alpha = if (tokens.isDark) 0.25f else 0.12f)
            else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
              width = if (active) 1.8.dp else 1.dp,
              color = if (active) tokens.roseAccent else tokens.glassBorder,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("studio_style_${style.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text(
                text = style.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) tokens.roseAccent else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = style.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 6. Typography Preset
    StudioGroupCard(
      icon = Icons.Filled.FormatSize,
      title = "Typography Pairing",
      subtitle = "Bundled offline Google Fonts",
      accentColor = tokens.cyanAccent,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PortalTypographyPreset.entries.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pair.forEach { typo ->
              StudioOptionTile(
                label = typo.label,
                subtitle = typo.subtitle,
                active = designConfig.typography == typo,
                accentColor = tokens.cyanAccent,
                cornerDp = btnCorner,
                onClick = { onUpdateDesignConfig(designConfig.copy(typography = typo)) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("studio_typo_${typo.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // 7. Corner Shape, Background Style & Density
    StudioGroupCard(
      icon = Icons.Filled.RoundedCorner,
      title = "Corners & Background",
      subtitle = "Button/card radius and canvas style",
      accentColor = tokens.amberAccent,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PortalCornerPreset.entries.forEach { preset ->
            val active = designConfig.corners == preset
            Surface(
              onClick = { onUpdateDesignConfig(designConfig.copy(corners = preset)) },
              shape = RoundedCornerShape(preset.buttonDp),
              color = if (active) tokens.amberAccent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
              else MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(
                width = if (active) 1.8.dp else 1.dp,
                color = if (active) tokens.amberAccent else tokens.glassBorder,
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("studio_corner_${preset.name.lowercase()}"),
            ) {
              Text(
                text = preset.label.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) tokens.amberAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PortalBackgroundStyle.entries.forEach { bg ->
            val active = designConfig.backgroundStyle == bg
            Surface(
              onClick = { onUpdateDesignConfig(designConfig.copy(backgroundStyle = bg)) },
              shape = RoundedCornerShape(btnCorner),
              color = if (active) tokens.primaryAccentBg else MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(
                width = if (active) 1.8.dp else 1.dp,
                color = if (active) tokens.primaryAccent else tokens.glassBorder,
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("studio_bg_${bg.name.lowercase()}"),
            ) {
              Text(
                text = bg.label.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) tokens.primaryAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              )
            }
          }
        }
      }
    }

    // 8. Experience Switches (Compact Density, Smooth Animations, Reading Mode, Auto-Hide Chrome)
    StudioGroupCard(
      icon = Icons.Filled.Tune,
      title = "Layout & Reading Preferences",
      subtitle = "Motion, density & document comfort",
      accentColor = tokens.successText,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioToggleRow(
          icon = Icons.Filled.ViewCompact,
          title = "Compact List Density",
          subtitle = "Fit more cards on screen",
          checked = designConfig.density == PortalLayoutDensity.COMPACT,
          onCheckedChange = { compact ->
            onUpdateDesignConfig(
              designConfig.copy(
                density = if (compact) PortalLayoutDensity.COMPACT else PortalLayoutDensity.COMFORTABLE
              )
            )
          },
          testTag = "studio_toggle_compact_density",
        )
        HorizontalDivider(color = tokens.glassBorder)
        StudioToggleRow(
          icon = Icons.Filled.Animation,
          title = "Smooth UI Animations",
          subtitle = "Spring tabs, zoom & transitions",
          checked = designConfig.animationsEnabled,
          onCheckedChange = { enabled ->
            onUpdateDesignConfig(designConfig.copy(animationsEnabled = enabled))
          },
          testTag = "studio_toggle_animations",
        )
        HorizontalDivider(color = tokens.glassBorder)
        StudioToggleRow(
          icon = Icons.Filled.MenuBook,
          title = "Reader Focus Auto-Hide",
          subtitle = "Open PDFs with minimal toolbar",
          checked = designConfig.readerAutoHideChrome,
          onCheckedChange = { autoHide ->
            onUpdateDesignConfig(designConfig.copy(readerAutoHideChrome = autoHide))
          },
          testTag = "studio_toggle_reader_autohide",
        )
        HorizontalDivider(color = tokens.glassBorder)
        Text(
          text = "Default PDF Eye-Care Mode",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(top = 2.dp),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReaderComfortMode.entries.forEach { mode ->
            val active = designConfig.readerComfortMode == mode
            Surface(
              onClick = { onUpdateDesignConfig(designConfig.copy(readerComfortMode = mode)) },
              shape = RoundedCornerShape(btnCorner),
              color = if (active) tokens.successBg else MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) tokens.successText else tokens.glassBorder,
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("studio_reader_mode_${mode.name.lowercase()}"),
            ) {
              Text(
                text = mode.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) tokens.successText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Useful App Diagnostics, Active Security Status & Document Cache Utility Card.
 * Shared across Super Admin, Staff, and Student profile panels.
 */
@Composable
fun PortalAppDiagnosticsCard(
  roleLabel: String,
  onOpenDesignStudio: (() -> Unit)? = null,
  onCacheCleared: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current
  val screenshotsAllowed = LocalScreenshotsAllowed.current
  var cacheBytes by remember { mutableLongStateOf(measureLocalCacheBytes(context)) }

  OutlinedEditorialCard(
    accentColor = tokens.cyanAccent,
    modifier = modifier.testTag("portal_diagnostics_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(designConfig.density.cardPaddingDp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StylishIconBadge(
          icon = Icons.Filled.ViewQuilt,
          contentDescription = "Session & Utilities",
          accentColor = tokens.cyanAccent,
          size = 38.dp,
          iconSize = 19.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "App Utilities & Diagnostics",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • $roleLabel",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = if (screenshotsAllowed) tokens.warningBg else tokens.successBg,
          shape = RoundedCornerShape(designConfig.corners.smallDp),
          modifier = Modifier.weight(1f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Security,
              contentDescription = null,
              tint = if (screenshotsAllowed) tokens.warningText else tokens.successText,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (screenshotsAllowed) "Admin Capture On" else "Screenshots Blocked",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (screenshotsAllowed) tokens.warningText else tokens.successText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          color = tokens.primaryAccentBg,
          shape = RoundedCornerShape(designConfig.corners.smallDp),
        ) {
          Text(
            text = "Cache: ${formatCacheSize(cacheBytes)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.primaryAccent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (onOpenDesignStudio != null) {
          PortalSoftActionButton(
            onClick = onOpenDesignStudio,
            accentColor = tokens.primaryAccent,
            modifier = Modifier
              .weight(1f)
              .testTag("diagnostics_open_studio_button"),
          ) {
            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("UI Studio", maxLines = 1)
          }
        }
        PortalOutlinedActionButton(
          onClick = {
            val freed = clearLocalDocCache(context)
            cacheBytes = measureLocalCacheBytes(context)
            onCacheCleared(
              if (freed > 0L) "Cleared ${formatCacheSize(freed)} cached files"
              else "Cache is already clean"
            )
          },
          accentColor = tokens.cyanAccent,
          modifier = Modifier
            .weight(1f)
            .testTag("diagnostics_clear_cache_button"),
        ) {
          Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Clear Cache", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun StudioGroupCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accentColor: Color,
  content: @Composable () -> Unit,
) {
  val designConfig = LocalPortalDesignConfig.current
  TonalInsetCard {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(designConfig.density.cardPaddingDp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StylishIconBadge(
          icon = icon,
          contentDescription = title,
          accentColor = accentColor,
          size = 34.dp,
          iconSize = 18.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      content()
    }
  }
}

@Composable
private fun StudioOptionTile(
  label: String,
  subtitle: String,
  active: Boolean,
  accentColor: Color,
  cornerDp: androidx.compose.ui.unit.Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(cornerDp),
    color = if (active) accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.12f)
    else MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(
      width = if (active) 1.8.dp else 1.dp,
      color = if (active) accentColor else tokens.glassBorder,
    ),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
          color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (active) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(14.dp),
          )
        }
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun StudioToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

private fun measureLocalCacheBytes(context: Context): Long {
  return runCatching {
    val cacheRoot = context.applicationContext.cacheDir ?: return 0L
    cacheRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }
  }.getOrDefault(0L)
}

private fun clearLocalDocCache(context: Context): Long {
  return runCatching {
    val cacheRoot = context.applicationContext.cacheDir ?: return 0L
    var freed = 0L
    cacheRoot.listFiles()?.forEach { child ->
      if (child.name.endsWith(".pdf", ignoreCase = true) ||
        child.name.contains("drive", ignoreCase = true) ||
        child.name.contains("portal", ignoreCase = true) ||
        child.isDirectory && child.name != "WebView"
      ) {
        val size = child.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        if (child.deleteRecursively()) {
          freed += size
        }
      }
    }
    freed
  }.getOrDefault(0L)
}

private fun formatCacheSize(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format("%.0f KB", kb)
  val mb = kb / 1024.0
  return String.format("%.1f MB", mb)
}
