package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily

data class PortalCategoryTabItem(
  val key: String,
  val label: String,
  val icon: ImageVector,
  val badgeCount: Int? = null,
  val testTag: String? = null,
)

data class CategorizedOptionItem(
  val id: String,
  val title: String,
  val description: String = "",
  val icon: ImageVector,
  val badgeText: String? = null,
  val accentColor: Color? = null,
  val enabled: Boolean = true,
  val testTag: String? = null,
  val onClick: (() -> Unit)? = null,
)

/**
 * Compact, single-row role header strip with icon, title, and role badge pill.
 * Omits verbose explanatory subtitles for a clean, modern Material 3 layout.
 */
@Composable
fun RoleDirectoryBanner(
  roleTitle: String,
  roleSubtitle: String,
  roleIcon: ImageVector,
  badgeText: String,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalPortalGlassTokens.current.primaryAccent,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (tokens.isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, tokens.glassBorder),
    shadowElevation = 0.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (metrics.isVeryCompactWidth) 12.dp else 14.dp,
          vertical = 10.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accentColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = roleIcon,
          contentDescription = roleTitle,
          tint = accentColor,
          modifier = Modifier.size(19.dp),
        )
      }
      Text(
        text = roleTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Surface(
        color = accentColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
  }
}

/**
 * Clean, compact Material 3 segmented tab bar.
 * Evenly distributes up to 4 tabs without horizontal scrolling on standard screens,
 * and falls back gracefully to horizontal scrolling on very compact or large-font devices.
 */
@Composable
fun PortalCategoryTabStrip(
  tabs: List<PortalCategoryTabItem>,
  selectedKey: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LocalPortalGlassTokens.current.primaryAccent,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val useEqualWidth = tabs.size in 2..4 && !metrics.isVeryCompactWidth && !metrics.isLargeFontScale
  val trackBg = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainerHigh
  } else {
    MaterialTheme.colorScheme.surfaceContainerLow
  }

  Surface(
    color = trackBg,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, tokens.glassBorder),
    shadowElevation = 0.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    val rowModifier = if (useEqualWidth) {
      Modifier
        .fillMaxWidth()
        .padding(4.dp)
    } else {
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(4.dp)
    }

    Row(
      modifier = rowModifier,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val selected = tab.key == selectedKey
        val targetBg = if (selected) {
          if (tokens.isDark) tokens.primaryAccent.copy(alpha = 0.24f) else Color.White
        } else {
          Color.Transparent
        }
        val targetFg = if (selected) {
          tokens.primaryAccent
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        }
        val bgColor by animateColorAsState(
          targetValue = targetBg,
          animationSpec = tween(180),
          label = "cat_tab_bg_${tab.key}",
        )
        val fgColor by animateColorAsState(
          targetValue = targetFg,
          animationSpec = tween(180),
          label = "cat_tab_fg_${tab.key}",
        )

        var itemModifier: Modifier = if (useEqualWidth) {
          Modifier.weight(1f)
        } else {
          Modifier
        }
        itemModifier = itemModifier
          .clip(RoundedCornerShape(9.dp))
          .clickable { onSelect(tab.key) }
        if (!tab.testTag.isNullOrBlank()) {
          itemModifier = itemModifier.testTag(tab.testTag)
        }

        Surface(
          shape = RoundedCornerShape(9.dp),
          color = bgColor,
          contentColor = fgColor,
          border = if (selected) BorderStroke(1.dp, tokens.glassBorder) else null,
          shadowElevation = 0.dp,
          modifier = itemModifier,
        ) {
          Row(
            modifier = Modifier
              .then(if (useEqualWidth) Modifier.fillMaxWidth() else Modifier)
              .padding(
                horizontal = if (useEqualWidth) 8.dp else 12.dp,
                vertical = 8.dp,
              ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = null,
              tint = fgColor,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              color = fgColor,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            if (tab.badgeCount != null) {
              Surface(
                color = if (selected) {
                  accentColor.copy(alpha = if (tokens.isDark) 0.28f else 0.14f)
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "${tab.badgeCount}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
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
 * Clean section grouping with compact medium-emphasis header and consistent 8dp item spacing.
 * Omits redundant section subtitle prose.
 */
@Composable
fun CategorizedOptionsSection(
  categoryTitle: String,
  options: List<CategorizedOptionItem>,
  modifier: Modifier = Modifier,
  categorySubtitle: String? = null,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = categoryTitle,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
    )
    options.forEach { option ->
      CategorizedOptionTile(item = option)
    }
  }
}

/**
 * Minimal, compact Material 3 feature option row:
 * [Icon Tile]  [Concise Title]  [Optional Count/Status Badge]  [→]
 * Never renders verbose explanatory descriptions underneath option titles.
 */
@Composable
fun CategorizedOptionTile(
  item: CategorizedOptionItem,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val accent = item.accentColor ?: tokens.primaryAccent
  val cardBg = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainerHigh
  } else {
    MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val shape = RoundedCornerShape(14.dp)
  val baseModifier = if (item.onClick != null) {
    modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(shape)
      .clickable(enabled = item.enabled) { item.onClick.invoke() }
  } else {
    modifier.fillMaxWidth()
  }
  val tagModifier = if (!item.testTag.isNullOrBlank()) {
    baseModifier.testTag(item.testTag)
  } else {
    baseModifier
  }

  Surface(
    shape = shape,
    color = cardBg,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(1.dp, tokens.glassBorder),
    shadowElevation = 0.dp,
    modifier = tagModifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (metrics.isVeryCompactWidth) 12.dp else 14.dp,
          vertical = 11.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = item.title,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
      }

      Text(
        text = item.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      if (!item.badgeText.isNullOrBlank()) {
        Surface(
          color = accent.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = item.badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      if (item.onClick != null) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Open ${item.title}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

data class PortalDrawerEntry(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val selected: Boolean = false,
  val badgeText: String? = null,
  val isDanger: Boolean = false,
  val accentColor: Color? = null,
  val testTag: String? = null,
  val onClick: () -> Unit,
)

data class PortalDrawerCategory(
  val title: String,
  val items: List<PortalDrawerEntry>,
  val accentColor: Color? = null,
)

/**
 * Colorful Material 3 Categorized Sidebar Navigation Drawer shared across Super Admin, Staff, and Student models.
 * Uses Playfair Display for the profile header and distinct color accents per category so every section is scannable.
 */
@Composable
fun PortalCategorizedDrawerSheet(
  userName: String,
  userEmail: String,
  roleLabel: String,
  categories: List<PortalDrawerCategory>,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val drawerContainerColor = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainer
  } else {
    MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val categoryPalette = listOf(
    tokens.primaryAccent,
    tokens.tealAccent,
    tokens.successText,
    tokens.amberAccent,
    tokens.roseAccent,
  )

  ModalDrawerSheet(
    drawerContainerColor = drawerContainerColor,
    drawerContentColor = MaterialTheme.colorScheme.onSurface,
    windowInsets = WindowInsets.safeDrawing,
    modifier = modifier
      .widthIn(max = 310.dp)
      .fillMaxHeight()
      .testTag("portal_categorized_sidebar"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 16.dp),
    ) {
      // Vibrant gradient sidebar profile header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = if (tokens.isDark) {
                listOf(Color(0xFF281A5C), Color(0xFF14424A))
              } else {
                listOf(Color(0xFF5B3CE6), Color(0xFF0D9488))
              },
            )
          )
          .padding(horizontal = 18.dp, vertical = 18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          InitialsMonogram(
            name = userName,
            size = 46.dp,
            containerColor = Color.White.copy(alpha = 0.22f),
            contentColor = Color.White,
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = userName.ifBlank { "Portal User" },
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairDisplayFontFamily),
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (userEmail.isNotBlank()) {
              Text(
                text = userEmail,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              color = Color.White.copy(alpha = 0.22f),
              shape = RoundedCornerShape(50),
              modifier = Modifier.padding(top = 2.dp),
            ) {
              Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      // Color-Coded Categorized Sections
      categories
        .filter { it.items.isNotEmpty() }
        .forEachIndexed { catIndex, category ->
          val sectionAccent = category.accentColor ?: categoryPalette[catIndex % categoryPalette.size]
          if (catIndex > 0) {
            HorizontalDivider(
              thickness = 1.dp,
              color = tokens.glassBorder,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
              .padding(horizontal = 20.dp, vertical = 6.dp)
              .testTag("sidebar_cat_${category.title.lowercase().replace(" ", "_")}"),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(50))
                .background(sectionAccent),
            )
            Text(
              text = category.title.uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
              fontWeight = FontWeight.Bold,
              color = sectionAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          category.items.forEach { entry ->
            val itemAccent = when {
              entry.isDanger -> tokens.dangerText
              entry.accentColor != null -> entry.accentColor
              else -> sectionAccent
            }
            val activeBg = itemAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
            val contentTint = when {
              entry.isDanger -> tokens.dangerText
              entry.selected -> itemAccent
              else -> MaterialTheme.colorScheme.onSurface
            }
            val iconTint = when {
              entry.isDanger -> tokens.dangerText
              entry.selected -> itemAccent
              else -> itemAccent.copy(alpha = 0.85f)
            }
            val itemModifier = if (!entry.testTag.isNullOrBlank()) {
              Modifier
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .testTag(entry.testTag)
            } else {
              Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            }

            NavigationDrawerItem(
              selected = entry.selected,
              onClick = entry.onClick,
              shape = RoundedCornerShape(14.dp),
              colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = activeBg,
                unselectedContainerColor = Color.Transparent,
                selectedIconColor = itemAccent,
                unselectedIconColor = iconTint,
                selectedTextColor = itemAccent,
                unselectedTextColor = contentTint,
              ),
              icon = {
                Icon(
                  imageVector = entry.icon,
                  contentDescription = null,
                  tint = iconTint,
                  modifier = Modifier.size(20.dp),
                )
              },
              label = {
                Text(
                  text = entry.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = NunitoFontFamily),
                  fontWeight = if (entry.selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              badge = if (!entry.badgeText.isNullOrBlank()) {
                {
                  Surface(
                    color = itemAccent.copy(alpha = if (tokens.isDark) 0.24f else 0.13f),
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = entry.badgeText,
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      fontWeight = FontWeight.Bold,
                      color = itemAccent,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
              } else {
                null
              },
              modifier = itemModifier,
            )
          }
        }
    }
  }
}
