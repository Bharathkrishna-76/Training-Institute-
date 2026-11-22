package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppUpdateRelease
import com.example.ui.theme.LocalPortalGlassTokens

/**
 * Safely opens a verified HTTPS update/install link via Android's standard ACTION_VIEW intent
 * (Play Store listing, Google Drive shared release link, or Institute portal).
 */
fun openAppUpdateLink(context: Context, rawUrl: String): Boolean {
  val clean = rawUrl.trim()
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

/**
 * Floating Dock Style Bottom Navigation Bar with rounded glass container and theme-aware contrast.
 */
@Composable
fun PortalFloatingDock(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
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
      .padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = tokens.glassSurfaceElevated,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(1.2.dp, dockBorder),
      shadowElevation = 0.dp,
      modifier = Modifier
        .fillMaxWidth()
        .drawBehind {
          val corner = CornerRadius(28.dp.toPx(), 28.dp.toPx())
          val lift = 4.dp.toPx()
          drawRoundRect(
            color = tokens.neuDarkShadow.copy(alpha = if (tokens.isDark) 0.65f else 0.36f),
            topLeft = Offset(lift, lift),
            size = Size(size.width, size.height),
            cornerRadius = corner,
          )
          drawRoundRect(
            color = tokens.neuLightShadow.copy(alpha = if (tokens.isDark) 0.38f else 0.85f),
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
@Composable
fun AppUpdateNotificationBanner(
  release: AppUpdateRelease,
  currentVersionName: String,
  onInstallClick: () -> Unit,
  onDetailsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val accentColor = if (release.mandatory) tokens.dangerText else tokens.successText
  val pillBg = if (release.mandatory) tokens.dangerBg else tokens.successBg
  val buttonBg = if (release.mandatory) tokens.dangerButtonBg else tokens.successButtonBg
  val infiniteTransition = rememberInfiniteTransition(label = "update_badge_pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.92f,
    targetValue = 1.12f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_scale",
  )

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp)
      .testTag("app_update_banner"),
    accentColor = accentColor,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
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
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.25f), tokens.primaryAccent.copy(alpha = 0.25f))
              )
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.SystemUpdate,
            contentDescription = "App update available",
            tint = accentColor,
            modifier = Modifier
              .size(22.dp)
              .scale(pulseScale),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = pillBg,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = if (release.mandatory) "REQUIRED UPDATE" else "NEW VERSION",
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (release.releaseNotes.isNotBlank()) {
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onInstallClick,
          modifier = Modifier
            .weight(1f)
            .bounceClick()
            .testTag("banner_install_update_button"),
          colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
        ) {
          Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Install Update", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onDetailsClick,
          modifier = Modifier.testTag("banner_update_details_button"),
        ) {
          Text("What's New")
        }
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
  onInstallClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalPortalGlassTokens.current
  val accentColor = if (release.mandatory) tokens.dangerText else tokens.primaryAccent
  val buttonBg = if (release.mandatory) tokens.dangerButtonBg else tokens.primaryButtonBg

  AlertDialog(
    onDismissRequest = {
      if (!release.mandatory) onDismiss()
    },
    properties = DialogProperties(
      dismissOnBackPress = !release.mandatory,
      dismissOnClickOutside = !release.mandatory,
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
          imageVector = Icons.Filled.NewReleases,
          contentDescription = "New app update",
          tint = accentColor,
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
            text = if (release.mandatory) "MANDATORY UPDATE" else "NEW VERSION LAUNCHED",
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
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 320.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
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
            Text(
              text = "→",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = accentColor,
            )
            Column(horizontalAlignment = Alignment.End) {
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

        val publishedLabel = buildString {
          if (release.publishedByName.isNotBlank()) append("Launched by ${release.publishedByName}")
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
      }
    },
    confirmButton = {
      Button(
        onClick = onInstallClick,
        colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
        modifier = Modifier
          .bounceClick()
          .testTag("install_app_update_button"),
      ) {
        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Download & Install")
      }
    },
    dismissButton = {
      if (!release.mandatory) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("dismiss_app_update_button"),
        ) {
          Text("Later")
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
  val suggestedCode = maxOf(currentVersionCode + 1, existingRelease?.versionCode ?: (currentVersionCode + 1))
  var versionCodeText by remember { mutableStateOf(suggestedCode.toString()) }
  var versionName by remember {
    mutableStateOf(
      existingRelease?.versionName?.takeIf { it.isNotBlank() } ?: "$suggestedCode.0"
    )
  }
  var releaseTitle by remember {
    mutableStateOf(
      existingRelease?.releaseTitle?.takeIf { it.isNotBlank() }
        ?: "Institute Learning Portal v$suggestedCode.0"
    )
  }
  var releaseNotes by remember {
    mutableStateOf(
      existingRelease?.releaseNotes?.takeIf { it.isNotBlank() }
        ?: "• Performance improvements & smoother exams\n• Latest study notes viewer upgrades\n• Security & theme enhancements"
    )
  }
  var downloadUrl by remember {
    mutableStateOf(existingRelease?.downloadUrl.orEmpty())
  }
  var mandatory by remember { mutableStateOf(existingRelease?.mandatory ?: false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val tokens = LocalPortalGlassTokens.current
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
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 430.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Current Installed App: v$currentVersionName (Build $currentVersionCode). Setting a higher Build Code immediately notifies all Staff & Students.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = versionName,
            onValueChange = {
              versionName = it
              validationError = null
            },
            label = { Text("Version Name") },
            placeholder = { Text("2.0") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("update_version_name_input"),
          )
          OutlinedTextField(
            value = versionCodeText,
            onValueChange = { raw ->
              versionCodeText = raw.filter { it.isDigit() }
              validationError = null
            },
            label = { Text("Build Code") },
            placeholder = { Text("2") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .weight(1f)
              .testTag("update_version_code_input"),
          )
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
          label = { Text("Install / Download Link (HTTPS)") },
          placeholder = { Text("https://play.google.com/... or Drive link") },
          supportingText = {
            Text("Paste Play Store URL, Google Drive shared link, or official portal HTTPS link.")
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
          val cleanUrl = downloadUrl.trim()
          when {
            parsedCode == null || parsedCode < 1 -> {
              validationError = "Enter a valid numeric Build Code (e.g. ${currentVersionCode + 1})."
            }
            versionName.trim().isEmpty() -> {
              validationError = "Enter a Version Name (e.g. 2.0)."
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
