package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppUpdateRelease
import com.example.data.repository.GitHubReleaseInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Safely opens a verified HTTPS update/install link via Android's standard ACTION_VIEW intent
 * (Play Store listing, Google Drive shared release link, or Institute portal).
 */
fun openAppUpdateLink(context: Context, rawUrl: String): Boolean {
  val clean = AppUpdateLinkNormalizer.normalizeDownloadUrl(rawUrl)
  if (!clean.startsWith("https://", ignoreCase = true)) return false
  return try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
  } catch (_: Exception) {
    false
  }
}

@Composable
fun portalDockItemColors(): NavigationBarItemColors = NavigationBarItemDefaults.colors(
  selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
  selectedTextColor = MaterialTheme.colorScheme.primary,
  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

data class PortalCurvedNavItem(
  val index: Int,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val contentDescription: String,
  val testTag: String,
)

/**
 * Clean, modern Material 3 bottom navigation bar with subtle top divider hairline,
 * soft active pill indicator, crisp labels, full navigation-bar inset support, and zero overlap.
 */
@Composable
fun PortalCleanBottomNavBar(
  items: List<PortalCurvedNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val barSurface = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainer
  } else {
    MaterialTheme.colorScheme.surfaceContainerLowest
  }

  Surface(
    color = barSurface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shadowElevation = 0.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(tokens.glassBorder),
      )
      Row(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxWidth()
          .padding(horizontal = if (metrics.isVeryCompactWidth) 4.dp else 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val isSelected = item.index == selectedIndex
          val tint by animateColorAsState(
            targetValue = if (isSelected) tokens.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(180),
            label = "clean_nav_tint_${item.index}",
          )
          val pillBg by animateColorAsState(
            targetValue = if (isSelected) {
              tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
            } else {
              Color.Transparent
            },
            animationSpec = tween(180),
            label = "clean_nav_pill_${item.index}",
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable(role = Role.Tab) { onSelect(item.index) }
              .semantics {
                selected = isSelected
                contentDescription = item.contentDescription
              }
              .padding(vertical = 3.dp, horizontal = 2.dp)
              .testTag(item.testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(pillBg)
                .padding(horizontal = 14.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
              )
            }
            if (!metrics.isExtraLargeFontScale) {
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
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

/**
 * Modern Material 3 Floating Bottom Navigation Dock with a sculpted concave center cradle
 * and an elevated rounded-squircle Center FAB shared across Super Admin, Staff, and Student models.
 */
@Composable
fun PortalCurvedBottomNavBar(
  leftItems: List<PortalCurvedNavItem>,
  rightItems: List<PortalCurvedNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  centerIcon: ImageVector,
  centerContentDescription: String,
  centerTag: String,
  onCenterClick: () -> Unit,
  centerSelected: Boolean = false,
  centerLabel: String? = null,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val barSurfaceColor = if (tokens.isDark) {
    MaterialTheme.colorScheme.surfaceContainer
  } else {
    MaterialTheme.colorScheme.surfaceContainerLowest
  }
  val borderColor = tokens.glassBorder
  val shadowColor = Color.Black.copy(alpha = if (tokens.isDark) 0.28f else 0.08f)
  val cutoutHaloColor = MaterialTheme.colorScheme.background
  val fabBg = Brush.linearGradient(
    colors = if (centerSelected) {
      listOf(tokens.primaryButtonBg, Color(0xFF7C6CF6))
    } else {
      listOf(Color(0xFF6B5CEB), tokens.primaryButtonBg)
    },
  )
  val horizontalMargin = if (metrics.isVeryCompactWidth) 8.dp else 14.dp
  val fabSize = if (metrics.isVeryCompactWidth) 50.dp else 54.dp
  val fabCorner = if (metrics.isVeryCompactWidth) 16.dp else 18.dp
  val dockHeight = if (metrics.isVeryCompactWidth) 60.dp else 64.dp
  val totalHeight = dockHeight + 18.dp

  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(Color.Transparent)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = horizontalMargin, vertical = 6.dp)
      .testTag("portal_center_fab_nav_bar"),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Box(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .height(totalHeight),
    ) {
      // Sculpted floating rounded-capsule dock with smooth concave cradle for the Center FAB
      Canvas(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(dockHeight),
      ) {
        val w = size.width
        val h = size.height
        val corner = 24.dp.toPx().coerceAtMost(h * 0.44f)
        val cx = w / 2f
        val notchHalfWidth = 44.dp.toPx().coerceAtMost(w * 0.22f)
        val notchDepth = 22.dp.toPx().coerceAtMost(h * 0.42f)

        fun buildDockPath(yOffset: Float = 0f): Path = Path().apply {
          moveTo(corner, yOffset)
          lineTo(cx - notchHalfWidth, yOffset)
          cubicTo(
            cx - notchHalfWidth * 0.62f, yOffset,
            cx - notchHalfWidth * 0.50f, yOffset + notchDepth,
            cx, yOffset + notchDepth,
          )
          cubicTo(
            cx + notchHalfWidth * 0.50f, yOffset + notchDepth,
            cx + notchHalfWidth * 0.62f, yOffset,
            cx + notchHalfWidth, yOffset,
          )
          lineTo(w - corner, yOffset)
          quadraticTo(w, yOffset, w, yOffset + corner)
          lineTo(w, h - corner + yOffset)
          quadraticTo(w, h + yOffset, w - corner, h + yOffset)
          lineTo(corner, h + yOffset)
          quadraticTo(0f, h + yOffset, 0f, h - corner + yOffset)
          lineTo(0f, yOffset + corner)
          quadraticTo(0f, yOffset, corner, yOffset)
          close()
        }

        drawPath(path = buildDockPath(yOffset = 2.dp.toPx()), color = shadowColor)
        val mainPath = buildDockPath(yOffset = 0f)
        drawPath(path = mainPath, color = barSurfaceColor)
        drawPath(path = mainPath, color = borderColor, style = Stroke(width = 1.dp.toPx()))
      }

      // Flanking navigation tabs
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(dockHeight)
          .padding(horizontal = if (metrics.isVeryCompactWidth) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          leftItems.forEach { item ->
            PortalCurvedDockTabItem(
              item = item,
              isSelected = selectedIndex == item.index,
              showLabel = !metrics.isExtraLargeFontScale,
              onClick = { onSelect(item.index) },
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Center cradle space + optional compact label / active pill below FAB
        Box(
          modifier = Modifier
            .width(fabSize + 22.dp)
            .height(dockHeight),
          contentAlignment = Alignment.BottomCenter,
        ) {
          if (centerLabel != null && !metrics.isExtraLargeFontScale) {
            Text(
              text = centerLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (centerSelected) FontWeight.SemiBold else FontWeight.Medium,
              color = if (centerSelected) tokens.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(bottom = 5.dp),
            )
          } else if (centerSelected) {
            Box(
              modifier = Modifier
                .padding(bottom = 8.dp)
                .size(width = 18.dp, height = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.primaryAccent),
            )
          }
        }

        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          rightItems.forEach { item ->
            PortalCurvedDockTabItem(
              item = item,
              isSelected = selectedIndex == item.index,
              showLabel = !metrics.isExtraLargeFontScale,
              onClick = { onSelect(item.index) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Elevated Rounded-Squircle Center FAB nestled into the concave cradle
      Surface(
        onClick = onCenterClick,
        shape = RoundedCornerShape(fabCorner),
        color = Color.Transparent,
        border = BorderStroke(3.dp, cutoutHaloColor),
        shadowElevation = 6.dp,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .offset(y = 0.dp)
          .size(fabSize)
          .minimumInteractiveComponentSize()
          .bounceClick()
          .semantics {
            contentDescription = centerContentDescription
            selected = centerSelected
          }
          .testTag(centerTag),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(fabBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = centerIcon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PortalCurvedDockTabItem(
  item: PortalCurvedNavItem,
  isSelected: Boolean,
  showLabel: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val tint by animateColorAsState(
    targetValue = if (isSelected) tokens.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
    animationSpec = tween(180),
    label = "curved_nav_tint_${item.index}",
  )
  val pillBg by animateColorAsState(
    targetValue = if (isSelected) {
      tokens.primaryAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
    } else {
      Color.Transparent
    },
    animationSpec = tween(180),
    label = "curved_nav_pill_${item.index}",
  )

  Column(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        role = Role.Tab,
        onClick = onClick,
      )
      .semantics {
        selected = isSelected
        contentDescription = item.contentDescription
      }
      .padding(vertical = 3.dp, horizontal = 2.dp)
      .testTag(item.testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .background(pillBg)
        .padding(horizontal = 12.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
    }
    if (showLabel) {
      Text(
        text = item.label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
        color = tint,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Floating Dock Style Bottom Navigation Bar with rounded glass container and theme-aware contrast.
 */
@Composable
fun PortalFloatingDock(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val dockHorizontalInset = if (metrics.isVeryCompactWidth) 6.dp else 12.dp
  val dockBorder = Brush.linearGradient(
    colors = listOf(
      tokens.neuBevelTop.copy(alpha = if (tokens.isDark) 0.72f else 0.96f),
      tokens.neuBevelBottom.copy(alpha = if (tokens.isDark) 0.88f else 0.78f),
    )
  )
  Box(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = dockHorizontalInset, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = tokens.glassSurfaceElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(1.2.dp, dockBorder),
      shadowElevation = 0.dp,
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .drawBehind {
          val corner = CornerRadius(28.dp.toPx(), 28.dp.toPx())
          val lift = 4.dp.toPx()
          drawRoundRect(
            color = tokens.neuDarkShadow.copy(alpha = if (tokens.isDark) 0.65f else 0.24f),
            topLeft = Offset(lift, lift),
            size = Size(size.width, size.height),
            cornerRadius = corner,
          )
          drawRoundRect(
            color = tokens.neuLightShadow.copy(alpha = if (tokens.isDark) 0.30f else 0.85f),
            topLeft = Offset(-lift * 0.75f, -lift * 0.75f),
            size = Size(size.width, size.height),
            cornerRadius = corner,
          )
        },
    ) {
      NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
        content = content,
      )
    }
  }
}

/**
 * Real-time in-app update banner shown to Staff and Students whenever Admin launches a newer build.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateNotificationBanner(
  release: AppUpdateRelease,
  currentVersionName: String,
  onInstallClick: () -> Unit,
  onDetailsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val isPreRelease = release.isAdminPreRelease()
  val accentColor = when {
    isPreRelease -> tokens.warningText
    release.mandatory -> tokens.dangerText
    else -> tokens.successText
  }
  val pillBg = when {
    isPreRelease -> tokens.warningBg
    release.mandatory -> tokens.dangerBg
    else -> tokens.successBg
  }
  val buttonBg = when {
    isPreRelease -> tokens.warningText
    release.mandatory -> tokens.dangerButtonBg
    else -> tokens.successButtonBg
  }
  val badgeLabel = when {
    isPreRelease -> "ADMIN PRE-RELEASE • TEST ONLY"
    release.mandatory -> "REQUIRED UPDATE"
    else -> "NEW VERSION"
  }

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
      .testTag("app_update_banner"),
    accentColor = accentColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(if (metrics.isVeryCompactWidth) 12.dp else 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.SystemUpdate,
            contentDescription = "App update available",
            tint = accentColor,
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Surface(
              color = pillBg,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = badgeLabel,
                color = accentColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = "v$currentVersionName → v${release.versionName}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = release.releaseTitle.ifBlank { "Update v${release.versionName} Available" },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (isPreRelease) {
            Text(
              text = "Visible only to Super Admin — Staff & Students remain on stable until you untick Pre-Release.",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.warningText,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          } else if (release.releaseNotes.isNotBlank()) {
            Text(
              text = release.releaseNotes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      AdaptiveActionPair(
        spacing = 8.dp,
        primary = { actionModifier ->
          Button(
            onClick = onInstallClick,
            modifier = actionModifier
              .bounceClick()
              .testTag("banner_install_update_button"),
            colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
          ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Install Update", fontWeight = FontWeight.Bold)
          }
        },
        secondary = { actionModifier ->
          OutlinedButton(
            onClick = onDetailsClick,
            modifier = actionModifier.testTag("banner_update_details_button"),
          ) {
            Text("What's New")
          }
        },
      )
    }
  }
}

/**
 * Clean, direct App Update Check section shared inside the Profile tab for Admin, Staff, and Student roles.
 * Shows current build info, live update availability, release notes, direct Download & Install, and manual re-check.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortalAppUpdateCheckSection(
  appUpdateRelease: AppUpdateRelease?,
  currentVersionCode: Int,
  currentVersionName: String,
  isChecking: Boolean = false,
  onInstallUpdate: () -> Unit,
  onCheckUpdates: () -> Unit,
  modifier: Modifier = Modifier,
  installButtonTestTag: String = "profile_install_update_button",
  checkButtonTestTag: String = "profile_check_update_button",
) {
  val tokens = LocalPortalGlassTokens.current
  val hasUpdate = appUpdateRelease?.isUpdateAvailable(currentVersionCode) == true
  val isPreRelease = hasUpdate && appUpdateRelease?.isAdminPreRelease() == true
  val isMandatory = hasUpdate && !isPreRelease && appUpdateRelease?.mandatory == true
  val accentColor = when {
    isPreRelease -> tokens.warningText
    isMandatory -> tokens.dangerText
    hasUpdate -> tokens.successText
    else -> tokens.primaryAccent
  }
  val statusPillBg = when {
    isPreRelease -> tokens.warningBg
    isMandatory -> tokens.dangerBg
    hasUpdate -> tokens.successBg
    else -> tokens.primaryAccentBg
  }
  val statusPillText = when {
    isPreRelease -> "Admin Test v${appUpdateRelease?.versionName}"
    isMandatory -> "Required v${appUpdateRelease?.versionName}"
    hasUpdate -> "v${appUpdateRelease?.versionName} Ready"
    else -> "Up to Date"
  }

  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("profile_update_check_section"),
    accentColor = accentColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StylishIconBadge(
          icon = if (hasUpdate) Icons.Filled.SystemUpdate else Icons.Filled.CheckCircle,
          contentDescription = "App update status",
          accentColor = accentColor,
          size = 44.dp,
          iconSize = 22.dp,
          style = IconBadgeStyle.GRADIENT_SQUIRCLE,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "App Update Check",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Installed: v$currentVersionName (Build $currentVersionCode)",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = statusPillBg,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = statusPillText,
            color = accentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (hasUpdate && appUpdateRelease != null) {
        TonalInsetCard(
          modifier = Modifier.fillMaxWidth(),
          accentColor = accentColor,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = appUpdateRelease.releaseTitle.ifBlank { "Version ${appUpdateRelease.versionName} Available" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Surface(
                color = when {
                  isPreRelease -> tokens.warningBg
                  isMandatory -> tokens.dangerBg
                  else -> tokens.primaryAccentBg
                },
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = when {
                    isPreRelease -> "Admin Pre-Release"
                    isMandatory -> "Mandatory"
                    else -> "Optional"
                  },
                  color = when {
                    isPreRelease -> tokens.warningText
                    isMandatory -> tokens.dangerText
                    else -> tokens.primaryAccent
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            val dateText = if (appUpdateRelease.publishedAtMillis > 0L) {
              " • ${PortalFormatters.formatDate(appUpdateRelease.publishedAtMillis)}"
            } else {
              ""
            }
            Text(
              text = "Target: v${appUpdateRelease.versionName} (Build ${appUpdateRelease.versionCode})$dateText",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = JetBrainsMonoFontFamily,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (appUpdateRelease.releaseNotes.isNotBlank()) {
              Text(
                text = appUpdateRelease.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        PortalPrimaryButton(
          onClick = onInstallUpdate,
          accentColor = if (isMandatory) tokens.dangerButtonBg else tokens.successButtonBg,
          modifier = Modifier
            .fillMaxWidth()
            .testTag(installButtonTestTag),
        ) {
          Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Download & Install v${appUpdateRelease.versionName}",
            fontWeight = FontWeight.Bold,
          )
        }
      } else {
        TonalInsetCard(
          modifier = Modifier.fillMaxWidth(),
          accentColor = tokens.primaryAccent,
        ) {
          Text(
            text = "You are on the latest version (v$currentVersionName, Build $currentVersionCode). You will automatically receive a notification whenever a new version is published.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      PortalSoftActionButton(
        onClick = onCheckUpdates,
        enabled = !isChecking,
        accentColor = tokens.primaryAccent,
        modifier = Modifier
          .fillMaxWidth()
          .testTag(checkButtonTestTag),
      ) {
        if (isChecking) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = tokens.primaryAccent,
          )
          Spacer(Modifier.width(8.dp))
          Text("Checking for Updates...")
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Check for Updates")
        }
      }

      val context = LocalContext.current
      val inviteUrl = remember(appUpdateRelease?.downloadUrl) {
        PortalExportHelper.resolveApkInviteUrl(context, appUpdateRelease)
      }
      var copiedInviteNotice by remember(inviteUrl) { mutableStateOf(false) }

      if (inviteUrl.isNotBlank()) {
        val inviteVersionLabel = appUpdateRelease?.versionName?.takeIf { it.isNotBlank() } ?: currentVersionName
        AdaptiveActionPair(
          spacing = 8.dp,
          primary = { actionModifier ->
            PortalOutlinedActionButton(
              onClick = {
                PortalExportHelper.shareAppInviteLink(
                  context = context,
                  versionName = inviteVersionLabel,
                  downloadUrl = inviteUrl,
                )
              },
              accentColor = tokens.tealAccent,
              modifier = actionModifier.testTag("share_apk_invite_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(6.dp))
              Text("Invite Share Link", fontWeight = FontWeight.SemiBold)
            }
          },
          secondary = { actionModifier ->
            PortalSoftActionButton(
              onClick = {
                if (PortalExportHelper.copyAppInviteLink(context, inviteUrl)) {
                  copiedInviteNotice = true
                }
              },
              accentColor = if (copiedInviteNotice) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = actionModifier.testTag("copy_apk_invite_button"),
            ) {
              Icon(
                imageVector = if (copiedInviteNotice) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(if (copiedInviteNotice) "Link Copied" else "Copy APK Link")
            }
          },
        )
      }
    }
  }
}

/**
 * Full-detail in-app update dialog popped automatically when Admin launches a new version.
 * Mandatory updates disable back/outside dismissal until user updates.
 */
@Composable
fun AppUpdatePromptDialog(
  release: AppUpdateRelease,
  currentVersionName: String,
  currentVersionCode: Int,
  onInstallClick: () -> Unit = {},
  onDismiss: () -> Unit,
  allowDismissEvenIfMandatory: Boolean = false,
  autoStartDownload: Boolean = false,
  useInAppInstaller: Boolean = true,
  expectedSha256: String? = null,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val tokens = LocalPortalGlassTokens.current
  val isPreRelease = release.isAdminPreRelease()
  val accentColor = when {
    isPreRelease -> tokens.warningText
    release.mandatory -> tokens.dangerText
    else -> tokens.primaryAccent
  }
  val buttonBg = when {
    isPreRelease -> tokens.warningText
    release.mandatory -> tokens.dangerButtonBg
    else -> tokens.primaryButtonBg
  }
  val sourceLabel = remember(release.downloadUrl) {
    AppUpdateLinkNormalizer.detectSourceLabel(release.downloadUrl)
  }
  val isGitHubSource = remember(release.downloadUrl) {
    AppUpdateLinkNormalizer.isGitHubReleaseLink(release.downloadUrl)
  }

  var installState by remember(release.versionCode, release.publishedAtMillis) {
    mutableStateOf<AppUpdateInstallState>(AppUpdateInstallState.Idle)
  }
  var downloadJob by remember { mutableStateOf<Job?>(null) }

  val isDownloading = installState is AppUpdateInstallState.Downloading
  val canDismiss = (!release.mandatory || allowDismissEvenIfMandatory) && !isDownloading

  fun triggerApkInstall(apkFile: java.io.File) {
    if (!AppUpdateInstaller.canRequestPackageInstalls(context)) {
      installState = AppUpdateInstallState.NeedsInstallPermission(apkFile)
      return
    }
    installState = AppUpdateInstallState.ReadyToInstall(apkFile)
    val launchResult = AppUpdateInstaller.launchSystemInstaller(context, apkFile)
    if (launchResult.isFailure) {
      installState = AppUpdateInstallState.Error(
        launchResult.exceptionOrNull()?.localizedMessage
          ?: "Unable to launch Android installer for this APK."
      )
    }
  }

  val installPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    val pendingFile = (installState as? AppUpdateInstallState.NeedsInstallPermission)?.apkFile
    if (pendingFile != null && AppUpdateInstaller.canRequestPackageInstalls(context)) {
      triggerApkInstall(pendingFile)
    }
  }

  fun startInAppDownloadAndInstall() {
    if (!useInAppInstaller) {
      onInstallClick()
      return
    }
    onInstallClick()
    downloadJob?.cancel()
    installState = AppUpdateInstallState.Downloading(
      downloadedBytes = 0L,
      totalBytes = -1L,
      statusLabel = "Starting download for v${release.versionName}...",
    )
    downloadJob = coroutineScope.launch {
      val result = AppUpdateInstaller.downloadApk(
        context = context,
        release = release,
        expectedSha256 = expectedSha256,
        onProgress = { downloaded, total, status ->
          installState = AppUpdateInstallState.Downloading(
            downloadedBytes = downloaded,
            totalBytes = total,
            statusLabel = status,
          )
        },
      )
      result.fold(
        onSuccess = { apkFile -> triggerApkInstall(apkFile) },
        onFailure = { error ->
          installState = AppUpdateInstallState.Error(
            error.localizedMessage ?: "Failed to download update APK."
          )
        },
      )
    }
  }

  LaunchedEffect(autoStartDownload, release.versionCode, release.publishedAtMillis) {
    if (autoStartDownload && useInAppInstaller && installState is AppUpdateInstallState.Idle) {
      startInAppDownloadAndInstall()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      downloadJob?.cancel()
    }
  }

  AlertDialog(
    onDismissRequest = {
      if (canDismiss) onDismiss()
    },
    properties = DialogProperties(
      dismissOnBackPress = canDismiss,
      dismissOnClickOutside = canDismiss,
    ),
    icon = {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = when (installState) {
            is AppUpdateInstallState.ReadyToInstall -> Icons.Filled.CheckCircle
            is AppUpdateInstallState.NeedsInstallPermission -> Icons.Filled.Security
            else -> Icons.Filled.NewReleases
          },
          contentDescription = "New app update",
          tint = when (installState) {
            is AppUpdateInstallState.ReadyToInstall -> tokens.successText
            is AppUpdateInstallState.NeedsInstallPermission -> tokens.warningText
            else -> accentColor
          },
          modifier = Modifier.size(28.dp),
        )
      }
    },
    title = {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
          color = accentColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = when {
              isPreRelease -> "ADMIN PRE-RELEASE (TEST ONLY)"
              release.mandatory -> "MANDATORY UPDATE"
              else -> "NEW VERSION"
            },
            color = accentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = release.releaseTitle.ifBlank { "Version ${release.versionName} Available" },
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      SecureDialogWindowFlag()
      val metrics = currentPortalLayoutMetrics()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxHeightFraction = 0.52f,
        maxHeightCap = 420.dp,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (metrics.preferWrappedHeaders) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Column {
                Text(
                  text = "Installed",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "v$currentVersionName (Build $currentVersionCode)",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Column {
                Text(
                  text = "New Version",
                  style = MaterialTheme.typography.labelSmall,
                  color = accentColor,
                )
                Text(
                  text = "v${release.versionName} (Build ${release.versionCode})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                )
              }
            }
          } else {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Installed",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "v$currentVersionName (Build $currentVersionCode)",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text = "→",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
              )
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
              ) {
                Text(
                  text = "New Version",
                  style = MaterialTheme.typography.labelSmall,
                  color = accentColor,
                )
                Text(
                  text = "v${release.versionName} (Build ${release.versionCode})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                )
              }
            }
          }
        }

        if (isPreRelease) {
          Surface(
            color = tokens.warningBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Private Admin test build: only your Super Admin account receives this update. Staff and Students stay on the current stable version until you untick Pre-Release in GitHub Actions.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = tokens.warningText,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }

        if (release.releaseNotes.isNotBlank()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "What's New",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = release.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        // Live In-App Download & Auto-Install Status Card
        when (val state = installState) {
          AppUpdateInstallState.Idle -> {
            Surface(
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Downloads v${release.versionName} directly inside the app and launches the Android installer.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primaryAccent,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          is AppUpdateInstallState.Downloading -> {
            Surface(
              color = tokens.primaryAccentBg,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_download_progress_card"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = state.statusLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = tokens.primaryAccent,
                )
                val fraction = state.progressFraction
                if (fraction != null) {
                  LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.primaryAccent,
                  )
                } else {
                  LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.primaryAccent,
                  )
                }
              }
            }
          }
          is AppUpdateInstallState.NeedsInstallPermission -> {
            Surface(
              color = tokens.warningBg,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_permission_required_card"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Download Complete — One-Time Permission Needed",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = tokens.warningText,
                )
                Text(
                  text = "Tap 'Allow & Install' to turn on 'Allow from this source'. The installer will open automatically when you return.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
          is AppUpdateInstallState.ReadyToInstall -> {
            Surface(
              color = tokens.successBg,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_ready_install_card"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "APK Verified & Ready (${AppUpdateInstaller.formatBytes(state.apkFile.length())})",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = tokens.successText,
                )
                Text(
                  text = "Android Installer launched automatically. If closed, tap 'Install Now' below.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
          is AppUpdateInstallState.Error -> {
            Surface(
              color = tokens.dangerBg,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("update_error_card"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = state.message,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = tokens.dangerText,
                )
                TextButton(
                  onClick = { openAppUpdateLink(context, release.downloadUrl) },
                  modifier = Modifier.testTag("update_fallback_browser_button"),
                ) {
                  Text("Fallback: Open Link Externally")
                }
              }
            }
          }
        }

        val cleanPublisher = release.publishedByName
          .takeUnless { it.contains("github", ignoreCase = true) }
          .orEmpty()
        val publishedLabel = buildString {
          if (cleanPublisher.isNotBlank()) append(cleanPublisher)
          if (release.publishedAtMillis > 0L) {
            if (isNotEmpty()) append(" • ")
            append(PortalFormatters.formatDate(release.publishedAtMillis))
          }
        }
        if (publishedLabel.isNotBlank()) {
          Text(
            text = publishedLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        val inviteUrl = remember(release.downloadUrl) {
          PortalExportHelper.resolveApkInviteUrl(context, release)
        }
        if (inviteUrl.isNotBlank()) {
          TextButton(
            onClick = {
              PortalExportHelper.shareAppInviteLink(
                context = context,
                versionName = release.versionName,
                downloadUrl = inviteUrl,
              )
            },
            modifier = Modifier.testTag("dialog_share_apk_invite_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Invite / Share APK Link")
          }
        }
      }
    },
    confirmButton = {
      when (val state = installState) {
        AppUpdateInstallState.Idle -> {
          Button(
            onClick = { startInAppDownloadAndInstall() },
            colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
            modifier = Modifier
              .bounceClick()
              .testTag("install_app_update_button"),
          ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Download & Install")
          }
        }
        is AppUpdateInstallState.Downloading -> {
          OutlinedButton(
            onClick = {
              downloadJob?.cancel()
              downloadJob = null
              installState = AppUpdateInstallState.Idle
            },
            modifier = Modifier.testTag("cancel_update_download_button"),
          ) {
            Text("Cancel Download")
          }
        }
        is AppUpdateInstallState.NeedsInstallPermission -> {
          Button(
            onClick = {
              installPermissionLauncher.launch(AppUpdateInstaller.buildInstallPermissionIntent(context))
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryButtonBg, contentColor = Color.White),
            modifier = Modifier
              .bounceClick()
              .testTag("allow_install_permission_button"),
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Allow & Install")
          }
        }
        is AppUpdateInstallState.ReadyToInstall -> {
          Button(
            onClick = { triggerApkInstall(state.apkFile) },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.successButtonBg, contentColor = Color.White),
            modifier = Modifier
              .bounceClick()
              .testTag("install_app_update_button"),
          ) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Install Now")
          }
        }
        is AppUpdateInstallState.Error -> {
          Button(
            onClick = { startInAppDownloadAndInstall() },
            colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
            modifier = Modifier
              .bounceClick()
              .testTag("install_app_update_button"),
          ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Retry Download")
          }
        }
      }
    },
    dismissButton = {
      if (canDismiss) {
        TextButton(
          onClick = {
            downloadJob?.cancel()
            onDismiss()
          },
          modifier = Modifier.testTag("dismiss_app_update_button"),
        ) {
          Text(if (release.mandatory) "Close" else "Later")
        }
      }
    },
  )
}

/**
 * Super Admin dialog to launch a new version release and notify all Staff & Students in real time.
 */
@Composable
fun LaunchAppUpdateDialog(
  existingRelease: AppUpdateRelease?,
  currentVersionCode: Int,
  currentVersionName: String,
  prefilledGitHubRelease: GitHubReleaseInfo? = null,
  savedGitHubRepo: String = "",
  onFetchFromGitHub: ((
    repoInput: String,
    onLoaded: (GitHubReleaseInfo) -> Unit,
    onError: (String) -> Unit,
  ) -> Unit)? = null,
  onPublish: (
    versionCode: Int,
    versionName: String,
    releaseTitle: String,
    releaseNotes: String,
    downloadUrl: String,
    mandatory: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val existingIsNewer = existingRelease != null && existingRelease.versionCode > currentVersionCode
  val suggestedCode = when {
    prefilledGitHubRelease != null -> prefilledGitHubRelease.versionCode
    existingIsNewer -> existingRelease!!.versionCode
    else -> maxOf(currentVersionCode + 1, (existingRelease?.versionCode ?: currentVersionCode) + 1)
  }
  var versionCodeText by remember(prefilledGitHubRelease?.id) { mutableStateOf(suggestedCode.toString()) }
  var versionName by remember(prefilledGitHubRelease?.id) {
    mutableStateOf(
      when {
        prefilledGitHubRelease != null -> prefilledGitHubRelease.versionName
        existingIsNewer && !existingRelease?.versionName.isNullOrBlank() -> existingRelease!!.versionName
        else -> "$suggestedCode.0"
      }
    )
  }
  var releaseTitle by remember(prefilledGitHubRelease?.id) {
    mutableStateOf(
      when {
        prefilledGitHubRelease != null -> prefilledGitHubRelease.releaseTitle
        existingIsNewer && !existingRelease?.releaseTitle.isNullOrBlank() -> existingRelease!!.releaseTitle
        else -> "Institute Learning Portal v$suggestedCode.0"
      }
    )
  }
  var releaseNotes by remember(prefilledGitHubRelease?.id) {
    mutableStateOf(
      when {
        prefilledGitHubRelease != null && prefilledGitHubRelease.releaseNotes.isNotBlank() ->
          prefilledGitHubRelease.releaseNotes
        !existingRelease?.releaseNotes.isNullOrBlank() -> existingRelease!!.releaseNotes
        else -> "• Latest app improvements and bug fixes"
      }
    )
  }
  var downloadUrl by remember(prefilledGitHubRelease?.id) {
    mutableStateOf(
      prefilledGitHubRelease?.apkAsset?.downloadUrl
        ?: prefilledGitHubRelease?.htmlUrl
        ?: existingRelease?.downloadUrl.orEmpty()
    )
  }
  var mandatory by remember { mutableStateOf(existingRelease?.mandatory ?: false) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var githubRepoInput by remember(savedGitHubRepo) {
    mutableStateOf(
      prefilledGitHubRelease?.repoSlug
        ?: savedGitHubRepo.ifBlank {
          AppUpdateLinkNormalizer.extractGitHubRepoSlug(existingRelease?.downloadUrl.orEmpty()).orEmpty()
        }
    )
  }
  var isFetchingGitHub by remember { mutableStateOf(false) }
  var githubImportStatus by remember { mutableStateOf<String?>(null) }

  val tokens = LocalPortalGlassTokens.current
  val enteredCode = versionCodeText.toIntOrNull()
  val isDriveLink = AppUpdateLinkNormalizer.isGoogleDriveLink(downloadUrl)
  val isGitHubLink = AppUpdateLinkNormalizer.isGitHubReleaseLink(downloadUrl)
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.RocketLaunch,
        contentDescription = "Launch new version",
        tint = tokens.primaryAccent,
      )
    },
    title = {
      Text(
        text = "Launch New App Version",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      SecureDialogWindowFlag()
      val metrics = currentPortalLayoutMetrics()
      ResponsiveDialogBody(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxHeightFraction = 0.58f,
        maxHeightCap = 480.dp,
      ) {
        val isHigherThanInstalled = enteredCode != null && enteredCode > currentVersionCode
        Surface(
          color = if (isHigherThanInstalled) tokens.successBg else tokens.warningBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = if (isHigherThanInstalled) {
              "Installed: v$currentVersionName (Build $currentVersionCode) • Publishing Build $enteredCode will notify all devices below Build $enteredCode immediately."
            } else {
              "Installed: v$currentVersionName (Build $currentVersionCode) • Tip: Set Build Code higher than devices' installed build (e.g. ${currentVersionCode + 1})."
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isHigherThanInstalled) tokens.successText else tokens.warningText,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(10.dp),
          )
        }

        // Quick GitHub Release Auto-Fill Bar
        if (onFetchFromGitHub != null) {
          Surface(
            color = tokens.tealBg.copy(alpha = if (tokens.isDark) 0.55f else 0.72f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Import from GitHub Releases",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.tealAccent,
              )
              OutlinedTextField(
                value = githubRepoInput,
                onValueChange = {
                  githubRepoInput = it
                  githubImportStatus = null
                },
                label = { Text("GitHub Repo (owner/repo)") },
                placeholder = { Text("username/institute-portal") },
                singleLine = true,
                enabled = !isFetchingGitHub,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("dialog_github_repo_input"),
              )
              OutlinedButton(
                onClick = {
                  isFetchingGitHub = true
                  githubImportStatus = null
                  validationError = null
                  onFetchFromGitHub(
                    githubRepoInput,
                    { release ->
                      isFetchingGitHub = false
                      versionCodeText = release.versionCode.toString()
                      versionName = release.versionName
                      releaseTitle = release.releaseTitle
                      if (release.releaseNotes.isNotBlank()) {
                        releaseNotes = release.releaseNotes
                      }
                      downloadUrl = release.apkAsset?.downloadUrl ?: release.htmlUrl
                      githubImportStatus = if (release.apkAsset != null) {
                        "Imported ${release.tagName} (${release.apkAsset.name})"
                      } else {
                        "Imported ${release.tagName} (no .apk asset found — attach APK in GitHub)"
                      }
                    },
                    { errorMsg ->
                      isFetchingGitHub = false
                      githubImportStatus = errorMsg
                    },
                  )
                },
                enabled = !isFetchingGitHub && githubRepoInput.trim().isNotEmpty(),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("dialog_fetch_github_release_button"),
              ) {
                Text(if (isFetchingGitHub) "Fetching Latest Release..." else "Auto-Fill Latest GitHub Release")
              }
              if (githubImportStatus != null) {
                Text(
                  text = githubImportStatus!!,
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.tealAccent,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        val versionNameField: @Composable (Modifier) -> Unit = { fieldModifier ->
          OutlinedTextField(
            value = versionName,
            onValueChange = {
              versionName = it
              validationError = null
            },
            label = { Text("Version Name") },
            placeholder = { Text("$suggestedCode.0") },
            singleLine = true,
            modifier = fieldModifier.testTag("update_version_name_input"),
          )
        }
        val buildCodeField: @Composable (Modifier) -> Unit = { fieldModifier ->
          OutlinedTextField(
            value = versionCodeText,
            onValueChange = { raw ->
              versionCodeText = raw.filter { it.isDigit() }
              validationError = null
            },
            label = { Text("Build Code") },
            placeholder = { Text("$suggestedCode") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = fieldModifier.testTag("update_version_code_input"),
          )
        }

        if (metrics.preferStackedActions) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            versionNameField(Modifier.fillMaxWidth())
            buildCodeField(Modifier.fillMaxWidth())
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            versionNameField(Modifier.weight(1f))
            buildCodeField(Modifier.weight(1f))
          }
        }

        OutlinedTextField(
          value = releaseTitle,
          onValueChange = {
            releaseTitle = it
            validationError = null
          },
          label = { Text("Release Headline") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("update_release_title_input"),
        )

        OutlinedTextField(
          value = downloadUrl,
          onValueChange = {
            downloadUrl = it
            validationError = null
          },
          label = { Text("APK Download Link (GitHub / Drive / HTTPS)") },
          placeholder = { Text("https://github.com/owner/repo/releases/download/v6.0/app.apk") },
          supportingText = {
            Text(
              text = when {
                isGitHubLink -> "GitHub Release APK detected — downloads directly in-app with SHA-256 verification."
                isDriveLink -> "Google Drive APK link detected — auto-converts to direct download (set sharing to Anyone with link)."
                else -> "Paste a GitHub Releases APK link, release URL, Google Drive link, or direct HTTPS URL."
              },
              color = when {
                isGitHubLink -> tokens.tealAccent
                isDriveLink -> tokens.successText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("update_download_url_input"),
        )

        OutlinedTextField(
          value = releaseNotes,
          onValueChange = {
            releaseNotes = it
            validationError = null
          },
          label = { Text("What's New / Release Notes") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("update_release_notes_input"),
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Mandatory Update",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Require Staff & Students to install before dismissing",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = mandatory,
              onCheckedChange = { mandatory = it },
              modifier = Modifier.testTag("update_mandatory_switch"),
            )
          }
        }

        if (validationError != null) {
          Text(
            text = validationError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedCode = versionCodeText.toIntOrNull()
          val cleanUrl = AppUpdateLinkNormalizer.normalizeDownloadUrl(downloadUrl)
          when {
            parsedCode == null || parsedCode < 1 -> {
              validationError = "Enter a valid numeric Build Code (e.g. ${currentVersionCode + 1})."
            }
            versionName.trim().isEmpty() -> {
              validationError = "Enter a Version Name (e.g. $suggestedCode.0)."
            }
            releaseTitle.trim().length < 2 -> {
              validationError = "Enter a release title (at least 2 characters)."
            }
            !cleanUrl.startsWith("https://", ignoreCase = true) || cleanUrl.length < 10 -> {
              validationError = "Enter a valid HTTPS link starting with https://"
            }
            else -> {
              onPublish(
                parsedCode,
                versionName.trim(),
                releaseTitle.trim(),
                releaseNotes.trim(),
                cleanUrl,
                mandatory,
              )
            }
          }
        },
        modifier = Modifier
          .bounceClick()
          .testTag("publish_app_update_confirm_button"),
      ) {
        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Launch & Notify All")
      }
    },
    dismissButton = {
      FilledTonalButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
