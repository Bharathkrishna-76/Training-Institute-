package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.GitHubReleaseFetchState
import com.example.data.repository.GitHubReleaseInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * GitHub Releases integration card for syncing, inspecting, installing, and broadcasting
 * APK releases directly from a GitHub repository.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubReleasesIntegrationCard(
  isSuperAdmin: Boolean,
  savedRepoSlug: String,
  fetchState: GitHubReleaseFetchState,
  currentVersionCode: Int,
  onSyncGitHubRepo: (String) -> Unit,
  onBroadcastGitHubRelease: (GitHubReleaseInfo) -> Unit,
  onInstallGitHubRelease: (GitHubReleaseInfo) -> Unit,
  onOpenGitHubUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  var repoInput by remember(savedRepoSlug) { mutableStateOf(savedRepoSlug) }
  var showHistory by remember { mutableStateOf(false) }

  val isLoading = fetchState is GitHubReleaseFetchState.Loading
  val loadedState = fetchState as? GitHubReleaseFetchState.Loaded
  val latestRelease = loadedState?.latestRelease

  val statusBadgeText = when (fetchState) {
    GitHubReleaseFetchState.Idle -> if (savedRepoSlug.isBlank()) "Setup Needed" else "Ready"
    GitHubReleaseFetchState.Loading -> "Syncing..."
    is GitHubReleaseFetchState.Loaded -> {
      if (latestRelease != null) latestRelease.tagName else "No Releases"
    }
    is GitHubReleaseFetchState.Error -> "Check Repo"
  }
  val statusBadgeBg = when (fetchState) {
    is GitHubReleaseFetchState.Loaded -> if (latestRelease?.hasInstallableApk == true) tokens.tealBg else tokens.warningBg
    is GitHubReleaseFetchState.Error -> tokens.dangerBg
    GitHubReleaseFetchState.Loading -> tokens.cyanBg
    GitHubReleaseFetchState.Idle -> if (savedRepoSlug.isBlank()) tokens.amberBg else tokens.tealBg
  }
  val statusBadgeFg = when (fetchState) {
    is GitHubReleaseFetchState.Loaded -> if (latestRelease?.hasInstallableApk == true) tokens.tealAccent else tokens.warningText
    is GitHubReleaseFetchState.Error -> tokens.dangerText
    GitHubReleaseFetchState.Loading -> tokens.cyanAccent
    GitHubReleaseFetchState.Idle -> if (savedRepoSlug.isBlank()) tokens.amberAccent else tokens.tealAccent
  }

  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("github_releases_integration_card"),
    accentColor = tokens.tealAccent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = metrics.cardPadding,
          vertical = if (metrics.isVeryCompactWidth) 12.dp else 14.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StylishIconBadge(
          icon = Icons.Filled.Code,
          contentDescription = "GitHub Releases",
          accentColor = tokens.tealAccent,
          style = IconBadgeStyle.GRADIENT_SQUIRCLE,
          size = 40.dp,
          iconSize = 20.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "GitHub Releases Sync",
            style = MaterialTheme.typography.titleMedium,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = savedRepoSlug.ifBlank { "owner/repository" },
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = tokens.tealAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(color = statusBadgeBg, shape = RoundedCornerShape(10.dp)) {
          Text(
            text = statusBadgeText,
            color = statusBadgeFg,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      // Repo input & Fetch trigger
      OutlinedTextField(
        value = repoInput,
        onValueChange = { repoInput = it },
        label = { Text("GitHub Repository") },
        placeholder = { Text("username/institute-portal") },
        singleLine = true,
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("github_repo_input"),
      )

      PortalPrimaryButton(
        onClick = { onSyncGitHubRepo(repoInput) },
        enabled = !isLoading && repoInput.trim().isNotEmpty(),
        accentColor = tokens.tealAccent,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("github_fetch_releases_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
        } else {
          Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (isLoading) "Fetching Releases..." else "Sync Latest Release",
          fontFamily = OutfitFontFamily,
          fontWeight = FontWeight.Bold,
        )
      }

      // Error feedback
      if (fetchState is GitHubReleaseFetchState.Error) {
        Surface(
          color = tokens.dangerBg,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("github_releases_error_banner"),
        ) {
          Text(
            text = fetchState.message,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.dangerText,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      // Loaded Latest Release preview
      if (loadedState != null && latestRelease != null) {
        val isNewerThanDevice = latestRelease.versionCode > currentVersionCode
        val apkAsset = latestRelease.apkAsset

        Surface(
          color = if (tokens.isDark) {
            tokens.tealAccent.copy(alpha = 0.12f)
          } else {
            tokens.tealBg.copy(alpha = 0.72f)
          },
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, tokens.tealAccent.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("github_latest_release_card"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = latestRelease.releaseTitle,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(Modifier.width(8.dp))
              Surface(
                color = if (isNewerThanDevice) tokens.successBg else tokens.primaryAccentBg,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = if (isNewerThanDevice) "NEW • B${latestRelease.versionCode}" else "B${latestRelease.versionCode}",
                  color = if (isNewerThanDevice) tokens.successText else tokens.primaryAccent,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GitHubMetaPill(
                label = latestRelease.tagName,
                bg = tokens.primaryAccentBg,
                fg = tokens.primaryAccent,
              )
              GitHubMetaPill(
                label = if (latestRelease.prerelease) "Pre-Release • Admin Only" else "Stable • All Accounts",
                bg = if (latestRelease.prerelease) tokens.warningBg else tokens.successBg,
                fg = if (latestRelease.prerelease) tokens.warningText else tokens.successText,
              )
              if (apkAsset != null) {
                GitHubMetaPill(
                  label = "${apkAsset.name} • ${AppUpdateInstaller.formatBytes(apkAsset.sizeBytes)}",
                  bg = tokens.successBg,
                  fg = tokens.successText,
                )
                if (!apkAsset.sha256Digest.isNullOrBlank()) {
                  GitHubMetaPill(
                    label = "SHA-256 Verified",
                    bg = tokens.cyanBg,
                    fg = tokens.cyanAccent,
                  )
                }
              } else {
                GitHubMetaPill(
                  label = "No .apk asset attached",
                  bg = tokens.warningBg,
                  fg = tokens.warningText,
                )
              }
              if (latestRelease.publishedAtMillis > 0L) {
                GitHubMetaPill(
                  label = PortalFormatters.formatDate(latestRelease.publishedAtMillis),
                  bg = MaterialTheme.colorScheme.surfaceVariant,
                  fg = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (latestRelease.releaseNotes.isNotBlank()) {
              Text(
                text = latestRelease.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (isSuperAdmin && latestRelease.hasInstallableApk) {
              AdaptiveActionPair(
                spacing = 8.dp,
                primary = { actionModifier ->
                  PortalPrimaryButton(
                    onClick = { onBroadcastGitHubRelease(latestRelease) },
                    accentColor = tokens.primaryButtonBg,
                    modifier = actionModifier.testTag("github_publish_release_button"),
                  ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (latestRelease.prerelease) "Release to All" else "Broadcast APK",
                      fontWeight = FontWeight.Bold,
                    )
                  }
                },
                secondary = { actionModifier ->
                  PortalSoftActionButton(
                    onClick = { onInstallGitHubRelease(latestRelease) },
                    accentColor = if (latestRelease.prerelease) tokens.warningText else tokens.tealAccent,
                    modifier = actionModifier.testTag("github_install_apk_button"),
                  ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (latestRelease.prerelease) "Test APK" else "Install APK")
                  }
                },
              )
            } else if (latestRelease.hasInstallableApk) {
              PortalPrimaryButton(
                onClick = { onInstallGitHubRelease(latestRelease) },
                accentColor = tokens.successButtonBg,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("github_install_apk_button"),
              ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download & Install ${latestRelease.tagName}", fontWeight = FontWeight.Bold)
              }
            }

            if (latestRelease.htmlUrl.startsWith("https://", ignoreCase = true)) {
              PortalOutlinedActionButton(
                onClick = { onOpenGitHubUrl(latestRelease.htmlUrl) },
                accentColor = tokens.tealAccent,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("github_open_release_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Release on GitHub")
              }
            }

            val shareContext = androidx.compose.ui.platform.LocalContext.current
            val inviteLinkUrl = apkAsset?.downloadUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
              ?: latestRelease.htmlUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
              ?: "https://github.com/${loadedState.repoSlug}/releases/latest"
            PortalSoftActionButton(
              onClick = {
                PortalExportHelper.shareAppInviteLink(
                  context = shareContext,
                  versionName = latestRelease.versionName,
                  downloadUrl = inviteLinkUrl,
                )
              },
              accentColor = tokens.primaryAccent,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("github_share_apk_invite_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Share APK Invite Link", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        // Recent Releases History Toggle
        if (loadedState.recentReleases.size > 1) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showHistory = !showHistory }
              .testTag("github_release_history_toggle"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Release History (${loadedState.recentReleases.size})",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Icon(
                imageVector = if (showHistory) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (showHistory) "Collapse release history" else "Expand release history",
                tint = tokens.tealAccent,
              )
            }
          }

          AnimatedVisibility(visible = showHistory) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              loadedState.recentReleases.drop(1).take(5).forEach { item ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      val channelBadge = if (item.prerelease) " • Admin Pre-Release" else ""
                      Text(
                        text = "${item.tagName} • Build ${item.versionCode}$channelBadge",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (item.prerelease) tokens.warningText else MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = item.apkAsset?.name ?: "No APK attached",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (isSuperAdmin && item.hasInstallableApk) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PortalSoftActionButton(
                          onClick = { onInstallGitHubRelease(item) },
                          accentColor = if (item.prerelease) tokens.warningText else tokens.tealAccent,
                          modifier = Modifier.testTag("github_history_install_${item.tagName}"),
                        ) {
                          Text(if (item.prerelease) "Test" else "Install", style = MaterialTheme.typography.labelMedium)
                        }
                        PortalSoftActionButton(
                          onClick = { onBroadcastGitHubRelease(item) },
                          accentColor = tokens.primaryAccent,
                          modifier = Modifier.testTag("github_history_select_${item.tagName}"),
                        ) {
                          Text("Use", style = MaterialTheme.typography.labelMedium)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Compact CI/CD Workflow Setup Guide for `.github/workflows/android-release.yml`
 * with one-tap copyable git tag release command and signing secret chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubWorkflowSetupCard(
  currentVersionCode: Int,
  onCommandCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalPortalGlassTokens.current
  val metrics = currentPortalLayoutMetrics()
  val clipboardManager = LocalClipboardManager.current
  var expanded by remember { mutableStateOf(false) }

  val nextVersion = currentVersionCode + 1
  val tagCommand = "git tag v$nextVersion.0 && git push origin v$nextVersion.0"

  OutlinedEditorialCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("github_workflow_setup_card"),
    accentColor = tokens.amberAccent,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = metrics.cardPadding,
          vertical = if (metrics.isVeryCompactWidth) 10.dp else 14.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .clickable { expanded = !expanded }
          .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StylishIconBadge(
          icon = Icons.Filled.Build,
          contentDescription = "APK Release Workflow",
          accentColor = tokens.amberAccent,
          style = IconBadgeStyle.DUOTONE_PILL,
          size = 38.dp,
          iconSize = 19.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "APK Release Workflow",
            style = MaterialTheme.typography.titleMedium,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = ".github/workflows/android-release.yml",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = tokens.amberAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (expanded) "Hide workflow setup" else "Show workflow setup",
          tint = tokens.amberAccent,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          WorkflowStepRow(
            stepNumber = "1",
            title = "Push project to GitHub",
            accentColor = tokens.primaryAccent,
            bgColor = tokens.primaryAccentBg,
          )
          WorkflowStepRow(
            stepNumber = "2",
            title = "Push tag v$nextVersion.0 or run Actions workflow",
            accentColor = tokens.tealAccent,
            bgColor = tokens.tealBg,
          )
          WorkflowStepRow(
            stepNumber = "3",
            title = "Tap Sync Latest Release & Broadcast APK",
            accentColor = tokens.roseAccent,
            bgColor = tokens.roseBg,
          )

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Terminal,
                contentDescription = null,
                tint = tokens.amberAccent,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = tagCommand,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              Surface(
                color = tokens.amberBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    clipboardManager.setText(AnnotatedString(tagCommand))
                    onCommandCopied("Copied tag command: $tagCommand")
                  }
                  .minimumInteractiveComponentSize()
                  .testTag("copy_github_tag_command_button"),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy tag command",
                    tint = tokens.amberAccent,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = tokens.successText,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "Optional Release Signing Secrets",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf("KEYSTORE_BASE64", "STORE_PASSWORD", "KEY_PASSWORD").forEach { secretName ->
                GitHubMetaPill(
                  label = secretName,
                  bg = tokens.primaryAccentBg,
                  fg = tokens.primaryAccent,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WorkflowStepRow(
  stepNumber: String,
  title: String,
  accentColor: Color,
  bgColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(bgColor),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = stepNumber,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        color = accentColor,
      )
    }
    Text(
      text = title,
      style = MaterialTheme.typography.bodySmall,
      fontFamily = NunitoFontFamily,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    Icon(
      imageVector = Icons.Filled.CheckCircle,
      contentDescription = null,
      tint = accentColor.copy(alpha = 0.7f),
      modifier = Modifier.size(15.dp),
    )
  }
}

@Composable
private fun GitHubMetaPill(
  label: String,
  bg: Color,
  fg: Color,
) {
  Surface(
    color = bg,
    shape = RoundedCornerShape(8.dp),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}
