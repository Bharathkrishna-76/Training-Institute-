package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AppUpdateRelease

/**
 * Extracts and normalizes an HTTPS app update URL.
 * Automatically converts Google Drive share/view links into direct APK download links
 * so Android starts downloading the APK instead of showing Drive's "No preview available" screen.
 */
object AppUpdateLinkNormalizer {

  private val httpsUrlRegex = Regex("""https://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
  private val driveFilePathRegex = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
  private val driveQueryIdRegex = Regex("""drive\.google\.com/(?:open|uc)\?[^#\s]*\bid=([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
  private val githubDirectAssetRegex = Regex(
    """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/releases/download/[^/\s]+/[^/\s]+\.apk(?:\?.*)?$""",
    RegexOption.IGNORE_CASE,
  )
  private val githubReleasePageRegex = Regex(
    """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/releases(?:/(?:latest|tag/[^/?#\s]+))?/?$""",
    RegexOption.IGNORE_CASE,
  )

  fun extractHttpsUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.startsWith("https://", ignoreCase = true) && !trimmed.any { it.isWhitespace() }) {
      return trimmed
    }
    return httpsUrlRegex.find(trimmed)?.value?.trimEnd('.', ',', ';', ')') ?: trimmed
  }

  fun extractGoogleDriveFileId(rawInput: String): String? {
    val url = extractHttpsUrl(rawInput)
    driveFilePathRegex.find(url)?.groupValues?.getOrNull(1)?.let { return it }
    driveQueryIdRegex.find(url)?.groupValues?.getOrNull(1)?.let { return it }
    return null
  }

  fun isGoogleDriveLink(rawInput: String): Boolean = extractGoogleDriveFileId(rawInput) != null

  fun extractGitHubRepoSlug(rawInput: String): String? {
    val url = extractHttpsUrl(rawInput)
    return com.example.data.repository.GitHubReleasesClient.parseRepoSlug(url)
  }

  fun isGitHubDirectApkAssetLink(rawInput: String): Boolean {
    val url = extractHttpsUrl(rawInput)
    return githubDirectAssetRegex.matches(url)
  }

  fun isGitHubReleasePageLink(rawInput: String): Boolean {
    val url = extractHttpsUrl(rawInput)
    return githubReleasePageRegex.matches(url)
  }

  fun isGitHubReleaseLink(rawInput: String): Boolean {
    val url = extractHttpsUrl(rawInput)
    return isGitHubDirectApkAssetLink(url) ||
      isGitHubReleasePageLink(url) ||
      url.contains("objects.githubusercontent.com", ignoreCase = true) ||
      url.contains("release-assets.githubusercontent.com", ignoreCase = true)
  }

  fun detectSourceLabel(rawInput: String): String {
    val url = extractHttpsUrl(rawInput)
    return when {
      isGitHubReleaseLink(url) -> "GitHub Release"
      isGoogleDriveLink(url) -> "Google Drive"
      url.contains("play.google.com", ignoreCase = true) -> "Google Play"
      else -> "Direct HTTPS"
    }
  }

  fun normalizeDownloadUrl(rawInput: String): String {
    val url = extractHttpsUrl(rawInput)
    val driveFileId = extractGoogleDriveFileId(url)
    return if (!driveFileId.isNullOrBlank()) {
      "https://drive.google.com/uc?export=download&id=$driveFileId"
    } else {
      url
    }
  }
}

/**
 * Posts high-priority Android status-bar notifications whenever Admin launches or updates a newer app build.
 * Deduplicates by (versionCode, publishedAtMillis) so users are notified immediately on each new publish
 * without duplicate notification spam on screen rotation.
 */
object AppUpdateNotificationHelper {

  const val EXTRA_OPEN_APP_UPDATE = "com.example.EXTRA_OPEN_APP_UPDATE"
  private const val CHANNEL_ID = "portal_app_updates"
  private const val CHANNEL_NAME = "App Updates & New Releases"
  private const val NOTIFICATION_ID = 4102
  private const val PREFS_NAME = "portal_app_update_notifications"
  private const val KEY_LAST_NOTIFIED_SIGNATURE = "last_notified_signature"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Instant alerts when Admin launches a new version of Institute Learning Portal"
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyUpdateAvailable(
    context: Context,
    release: AppUpdateRelease,
    force: Boolean = false,
  ): Boolean {
    val normalizedUrl = AppUpdateLinkNormalizer.normalizeDownloadUrl(release.downloadUrl)
    if (!normalizedUrl.startsWith("https://", ignoreCase = true)) return false

    val signature = "${release.versionCode}_${release.publishedAtMillis}_$normalizedUrl"
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!force && prefs.getString(KEY_LAST_NOTIFIED_SIGNATURE, null) == signature) {
      return false
    }

    ensureChannel(context)
    if (!hasNotificationPermission(context)) return false

    val openAppIntent = Intent(context, com.example.MainActivity::class.java).apply {
      action = Intent.ACTION_MAIN
      addCategory(Intent.CATEGORY_LAUNCHER)
      putExtra(EXTRA_OPEN_APP_UPDATE, true)
      addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val openAppPendingIntent = PendingIntent.getActivity(
      context,
      NOTIFICATION_ID,
      openAppIntent,
      pendingFlags,
    )

    val titlePrefix = when {
      release.isAdminPreRelease() -> "Admin Pre-Release (Test)"
      release.mandatory -> "Required App Update"
      else -> "New App Version"
    }
    val notifTitle = "$titlePrefix: v${release.versionName}"
    val headline = release.releaseTitle.ifBlank { "Institute Learning Portal v${release.versionName} is ready" }
    val expandedBody = buildString {
      append(headline)
      if (release.releaseNotes.isNotBlank()) {
        append("\n")
        append(release.releaseNotes)
      }
      append("\nTap to open app, review changes, and auto-install.")
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(notifTitle)
      .setContentText(headline)
      .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
      .setAutoCancel(true)
      .setContentIntent(openAppPendingIntent)
      .addAction(
        android.R.drawable.stat_sys_download,
        "Update Now",
        openAppPendingIntent,
      )
      .build()

    return try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
      prefs.edit().putString(KEY_LAST_NOTIFIED_SIGNATURE, signature).apply()
      true
    } catch (_: SecurityException) {
      false
    } catch (_: Exception) {
      false
    }
  }
}
