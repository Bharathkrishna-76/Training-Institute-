package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.model.AppUpdateRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

sealed interface AppUpdateInstallState {
  data object Idle : AppUpdateInstallState
  data class Downloading(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val statusLabel: String,
  ) : AppUpdateInstallState {
    val progressFraction: Float?
      get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
  }

  data class NeedsInstallPermission(val apkFile: File) : AppUpdateInstallState
  data class ReadyToInstall(val apkFile: File) : AppUpdateInstallState
  data class Error(val message: String) : AppUpdateInstallState
}

/**
 * Downloads an APK directly inside the app (with automatic Google Drive large-file confirmation handling),
 * verifies APK integrity (ZIP structure, optional SHA-256, package name, non-downgrade version code,
 * and matching signing certificate), and launches Android's native Package Installer via FileProvider.
 */
object AppUpdateInstaller {

  private const val CONNECT_TIMEOUT_MS = 25_000
  private const val READ_TIMEOUT_MS = 60_000
  private const val MAX_REDIRECTS = 8
  internal const val MIN_VALID_APK_BYTES = 50_000L
  internal const val MAX_APK_BYTES = 200L * 1024L * 1024L
  private const val MIN_FREE_SPACE_BUFFER_BYTES = 20L * 1024L * 1024L
  private const val DEFAULT_REQUIRED_FREE_BYTES = 70L * 1024L * 1024L

  private val TRUSTED_DRIVE_HOSTS = setOf(
    "drive.google.com",
    "drive.usercontent.google.com",
    "docs.google.com",
  )

  fun canRequestPackageInstalls(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun buildInstallPermissionIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      )
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
  }

  fun launchSystemInstaller(context: Context, apkFile: File): Result<Unit> {
    return runCatching {
      require(apkFile.exists() && apkFile.length() >= MIN_VALID_APK_BYTES && apkFile.length() <= MAX_APK_BYTES) {
        "Downloaded APK file is missing, incomplete, or exceeds the allowed size limit."
      }
      verifyApkMetadata(context, apkFile).getOrThrow()
      val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile,
      )
      val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(installIntent)
    }
  }

  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
      String.format(Locale.US, "%.1f MB", mb)
    } else {
      val kb = bytes.toDouble() / 1024.0
      String.format(Locale.US, "%.0f KB", kb)
    }
  }

  /**
   * Validates that an update download/redirect URL uses HTTPS and targets a public host
   * (blocking cleartext HTTP, localhost, loopback, link-local, and private RFC-1918 networks).
   */
  internal fun isSafeDownloadUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    if (!clean.startsWith("https://", ignoreCase = true) || clean.length > 2048) return false
    val parsed = runCatching { URL(clean) }.getOrNull() ?: return false
    if (!parsed.protocol.equals("https", ignoreCase = true)) return false
    if (!parsed.userInfo.isNullOrBlank()) return false
    val host = parsed.host?.trim()?.lowercase(Locale.US).orEmpty().trim('[', ']')
    if (host.isBlank() || !host.contains('.') && host != "localhost") return false
    if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) {
      return false
    }
    if (host == "::1" || host == "0:0:0:0:0:0:0:1" || host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) {
      return false
    }
    val ipv4Parts = host.split('.')
    if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
      val a = ipv4Parts[0].toInt()
      val b = ipv4Parts[1].toInt()
      if (a == 0 || a == 10 || a == 127) return false
      if (a == 169 && b == 254) return false
      if (a == 192 && b == 168) return false
      if (a == 172 && b in 16..31) return false
      if (a == 100 && b in 64..127) return false
    }
    return true
  }

  internal fun isTrustedGoogleDriveHost(rawUrl: String): Boolean {
    if (!isSafeDownloadUrl(rawUrl)) return false
    val host = runCatching { URL(rawUrl).host?.lowercase(Locale.US) }.getOrNull().orEmpty()
    return host in TRUSTED_DRIVE_HOSTS
  }

  /**
   * Builds the optimal direct download URL for in-app streaming.
   * For Google Drive links, uses drive.usercontent.google.com with confirm=t to bypass the virus-scan prompt.
   */
  internal fun buildDirectDownloadUrl(rawUrl: String): String {
    val driveId = AppUpdateLinkNormalizer.extractGoogleDriveFileId(rawUrl)
    return if (!driveId.isNullOrBlank()) {
      "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t"
    } else {
      AppUpdateLinkNormalizer.normalizeDownloadUrl(rawUrl)
    }
  }

  /**
   * Parses Google Drive's large-file virus-scan HTML warning page to extract the real confirmed download URL.
   * Strictly rejects form actions pointing outside trusted Google Drive hosts.
   */
  internal fun extractDriveConfirmationUrl(html: String, fallbackFileId: String?): String? {
    val formActionRegex = Regex(
      """<form[^>]*id=["']download-form["'][^>]*action=["']([^"']+)["']""",
      RegexOption.IGNORE_CASE,
    )
    val formAction = formActionRegex.find(html)?.groupValues?.getOrNull(1)
      ?.replace("&amp;", "&")
      ?.trim()
    if (!formAction.isNullOrBlank() && isTrustedGoogleDriveHost(formAction)) {
      val inputRegex = Regex(
        """<input[^>]*type=["']hidden["'][^>]*name=["']([^"']+)["'][^>]*value=["']([^"']*)["']""",
        RegexOption.IGNORE_CASE,
      )
      val params = inputRegex.findAll(html).map { match ->
        val name = URLEncoder.encode(match.groupValues[1], "UTF-8")
        val value = URLEncoder.encode(match.groupValues[2], "UTF-8")
        "$name=$value"
      }.toList()
      if (params.isNotEmpty()) {
        val separator = if (formAction.contains("?")) "&" else "?"
        val candidate = formAction + separator + params.joinToString("&")
        if (isTrustedGoogleDriveHost(candidate)) {
          return candidate
        }
      }
    }

    val confirmMatch = Regex("""confirm=([0-9A-Za-z_\-]+)""").find(html)?.groupValues?.getOrNull(1)
    val uuidMatch = Regex("""uuid=([0-9A-Za-z_\-]+)""").find(html)?.groupValues?.getOrNull(1)
    if (!fallbackFileId.isNullOrBlank() && (!confirmMatch.isNullOrBlank() || !uuidMatch.isNullOrBlank())) {
      return buildString {
        append("https://drive.usercontent.google.com/download?id=")
        append(fallbackFileId)
        append("&export=download&confirm=")
        append(confirmMatch ?: "t")
        if (!uuidMatch.isNullOrBlank()) {
          append("&uuid=")
          append(uuidMatch)
        }
      }
    }
    return null
  }

  /**
   * Pure verification logic for APK archive identity, anti-rollback version check, and signing certificate match.
   */
  internal fun validateArchiveMetadata(
    expectedPackageName: String,
    installedVersionCode: Long,
    installedSigningCerts: Set<String>,
    archivePackageName: String?,
    archiveVersionCode: Long,
    archiveSigningCerts: Set<String>,
  ): Result<Unit> {
    if (archivePackageName.isNullOrBlank()) {
      return Result.failure(IOException("Downloaded APK package metadata is missing or unreadable."))
    }
    if (archivePackageName != expectedPackageName) {
      return Result.failure(
        SecurityException(
          "Blocked update: APK package '$archivePackageName' does not match installed app '$expectedPackageName'."
        )
      )
    }
    if (installedVersionCode > 0L && archiveVersionCode < installedVersionCode) {
      return Result.failure(
        SecurityException(
          "Blocked downgrade: APK build $archiveVersionCode is older than installed build $installedVersionCode."
        )
      )
    }
    if (installedSigningCerts.isNotEmpty()) {
      if (archiveSigningCerts.isEmpty() || archiveSigningCerts.none { it in installedSigningCerts }) {
        return Result.failure(
          SecurityException(
            "Blocked untrusted APK: signing certificate does not match the installed Institute Learning Portal app."
          )
        )
      }
    }
    return Result.success(Unit)
  }

  internal fun verifyApkMetadata(context: Context, apkFile: File): Result<Unit> {
    val pm = context.packageManager
    val archiveInfo = loadArchivePackageInfo(pm, apkFile.absolutePath)
      ?: return Result.failure(
        IOException("Downloaded file could not be verified as a valid Android APK package.")
      )
    val installedInfo = loadInstalledPackageInfo(pm, context.packageName)
    val installedVersionCode = installedInfo?.let(::extractVersionCode) ?: 0L
    val archiveVersionCode = extractVersionCode(archiveInfo)
    val installedCerts = installedInfo?.let(::extractSigningCertSha256s).orEmpty()
    val archiveCerts = extractSigningCertSha256s(archiveInfo)
    return validateArchiveMetadata(
      expectedPackageName = context.packageName,
      installedVersionCode = installedVersionCode,
      installedSigningCerts = installedCerts,
      archivePackageName = archiveInfo.packageName,
      archiveVersionCode = archiveVersionCode,
      archiveSigningCerts = archiveCerts,
    )
  }

  @Suppress("DEPRECATION")
  private fun loadArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageArchiveInfo(
          apkPath,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
      }
    }.getOrNull()
  }

  @Suppress("DEPRECATION")
  private fun loadInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(
          packageName,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
      }
    }.getOrNull()
  }

  @Suppress("DEPRECATION")
  private fun extractVersionCode(info: PackageInfo): Long {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      info.longVersionCode
    } else {
      info.versionCode.toLong()
    }
  }

  @Suppress("DEPRECATION")
  private fun extractSigningCertSha256s(info: PackageInfo): Set<String> {
    val rawSigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val signingInfo = info.signingInfo
      when {
        signingInfo == null -> emptyList()
        signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners?.toList().orEmpty()
        else -> signingInfo.signingCertificateHistory?.toList().orEmpty()
      }
    } else {
      info.signatures?.toList().orEmpty()
    }
    return rawSigs.mapNotNull { sig ->
      runCatching {
        val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
        digest.joinToString("") { "%02x".format(it) }
      }.getOrNull()
    }.toSet()
  }

  suspend fun downloadApk(
    context: Context,
    release: AppUpdateRelease,
    expectedSha256: String? = null,
    onProgress: (downloadedBytes: Long, totalBytes: Long, statusLabel: String) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val targetFile = File(updatesDir, "portal_update_v${release.versionCode}_${release.publishedAtMillis}.apk")
    val partFile = File(updatesDir, "portal_update_v${release.versionCode}.apk.part")

    try {
      // Reuse already-downloaded valid & integrity-verified APK for this exact release if present
      if (
        targetFile.exists() &&
        isValidApkZipFile(targetFile) &&
        matchesOptionalSha256(targetFile, expectedSha256) &&
        verifyApkMetadata(context, targetFile).isSuccess
      ) {
        onProgress(targetFile.length(), targetFile.length(), "Ready to install")
        return@withContext Result.success(targetFile)
      } else if (targetFile.exists()) {
        targetFile.delete()
      }

      if (partFile.exists()) partFile.delete()

      if (updatesDir.usableSpace in 1L until DEFAULT_REQUIRED_FREE_BYTES) {
        return@withContext Result.failure(
          IOException("Insufficient storage space to download update. Free up at least 70 MB and try again.")
        )
      }

      val driveFileId = AppUpdateLinkNormalizer.extractGoogleDriveFileId(release.downloadUrl)
      var resolvedSha256 = expectedSha256?.trim()?.lowercase(Locale.US)?.takeIf { it.length == 64 }
      val initialUrl = if (AppUpdateLinkNormalizer.isGitHubReleasePageLink(release.downloadUrl)) {
        onProgress(0L, -1L, "Resolving APK asset from GitHub Releases...")
        val resolved = com.example.data.repository.GitHubReleasesClient
          .resolveApkDownloadUrlFromReleaseUrl(release.downloadUrl)
          .getOrElse { return@withContext Result.failure(it) }
        if (resolvedSha256 == null && !resolved.second.isNullOrBlank()) {
          resolvedSha256 = resolved.second
        }
        resolved.first
      } else {
        buildDirectDownloadUrl(release.downloadUrl)
      }

      if (!isSafeDownloadUrl(initialUrl)) {
        return@withContext Result.failure(IllegalArgumentException("Invalid or restricted HTTPS update link."))
      }

      val isGitHubDownload = AppUpdateLinkNormalizer.isGitHubReleaseLink(initialUrl)
      onProgress(
        0L,
        -1L,
        if (isGitHubDownload) "Connecting to GitHub Releases..." else "Connecting to download server...",
      )
      val cookiesByHost = LinkedHashMap<String, MutableMap<String, String>>()
      var connection = openWithRedirects(initialUrl, cookiesByHost)

      try {
        val contentType = connection.contentType.orEmpty().lowercase(Locale.US)
        if (contentType.contains("text/html")) {
          if (driveFileId != null) {
            onProgress(0L, -1L, "Confirming Google Drive download...")
            val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
              val buf = CharArray(65_536)
              val count = reader.read(buf)
              if (count > 0) String(buf, 0, count) else ""
            }
            connection.disconnect()

            val confirmUrl = extractDriveConfirmationUrl(html, driveFileId)
              ?: return@withContext Result.failure(
                IOException(
                  "Google Drive returned a webpage instead of the APK. Please make sure the APK file is shared as 'Anyone with the link (Viewer)' in Google Drive."
                )
              )
            connection = openWithRedirects(confirmUrl, cookiesByHost)
            val secondType = connection.contentType.orEmpty().lowercase(Locale.US)
            if (secondType.contains("text/html")) {
              connection.disconnect()
              return@withContext Result.failure(
                IOException(
                  "Google Drive blocked direct APK download (access may be restricted or quota exceeded). Check sharing settings ('Anyone with the link') or use Open Link Externally."
                )
              )
            }
          } else {
            connection.disconnect()
            return@withContext Result.failure(
              IOException(
                if (isGitHubDownload) {
                  "GitHub returned a webpage instead of an .apk asset. Ensure the GitHub Release includes an attached .apk file and is public."
                } else {
                  "The update link returned a webpage instead of a direct .apk file."
                }
              )
            )
          }
        }

        val totalBytes = connection.contentLengthLong
        if (totalBytes > MAX_APK_BYTES) {
          return@withContext Result.failure(
            IOException("Update APK exceeds maximum permitted size (${formatBytes(MAX_APK_BYTES)}).")
          )
        }
        if (totalBytes > 0L && updatesDir.usableSpace in 1L until (totalBytes + MIN_FREE_SPACE_BUFFER_BYTES)) {
          return@withContext Result.failure(
            IOException("Not enough storage space for this update (${formatBytes(totalBytes)} required).")
          )
        }
        onProgress(0L, totalBytes, "Downloading v${release.versionName}...")

        BufferedInputStream(connection.inputStream).use { input ->
          FileOutputStream(partFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastEmitBytes = 0L
            while (true) {
              currentCoroutineContext().ensureActive()
              val read = input.read(buffer)
              if (read == -1) break
              downloaded += read
              if (downloaded > MAX_APK_BYTES) {
                throw IOException("Download aborted: APK exceeded maximum permitted size (${formatBytes(MAX_APK_BYTES)}).")
              }
              output.write(buffer, 0, read)
              if (downloaded - lastEmitBytes >= 64 * 1024 || downloaded == totalBytes) {
                lastEmitBytes = downloaded
                val label = if (totalBytes > 0L) {
                  val pct = ((downloaded * 100L) / totalBytes).coerceIn(0L, 100L)
                  "Downloading v${release.versionName} • $pct% (${formatBytes(downloaded)} / ${formatBytes(totalBytes)})"
                } else {
                  "Downloading v${release.versionName} • ${formatBytes(downloaded)}"
                }
                onProgress(downloaded, totalBytes, label)
              }
            }
            output.flush()
          }
        }
      } finally {
        connection.disconnect()
      }

      if (!isValidApkZipFile(partFile)) {
        partFile.delete()
        return@withContext Result.failure(
          IOException(
            if (isGitHubDownload) {
              "Downloaded file from GitHub Releases is not a valid Android APK. Verify the attached .apk asset in the release."
            } else {
              "Downloaded file is not a valid Android APK. Verify the update link points directly to the .apk file."
            }
          )
        )
      }

      if (!matchesOptionalSha256(partFile, resolvedSha256)) {
        partFile.delete()
        return@withContext Result.failure(
          IOException("APK checksum verification failed (SHA-256 mismatch). Download aborted for your safety.")
        )
      }

      onProgress(partFile.length(), partFile.length(), "Verifying APK package & signature...")
      val metadataCheck = verifyApkMetadata(context, partFile)
      if (metadataCheck.isFailure) {
        partFile.delete()
        return@withContext Result.failure(
          metadataCheck.exceptionOrNull()
            ?: SecurityException("APK security verification failed. Download aborted.")
        )
      }

      // Clean up stale cached update APKs before finalizing
      updatesDir.listFiles()?.forEach { existing ->
        if (existing != partFile && existing.name.endsWith(".apk")) {
          existing.delete()
        }
      }
      if (targetFile.exists()) targetFile.delete()
      if (!partFile.renameTo(targetFile)) {
        partFile.copyTo(targetFile, overwrite = true)
        partFile.delete()
      }

      onProgress(targetFile.length(), targetFile.length(), "Download complete! Opening installer...")
      Result.success(targetFile)
    } catch (e: CancellationException) {
      partFile.delete()
      throw e
    } catch (e: Exception) {
      partFile.delete()
      Result.failure(e)
    }
  }

  private fun openWithRedirects(
    startUrl: String,
    cookiesByHost: MutableMap<String, MutableMap<String, String>>,
  ): HttpURLConnection {
    var currentUrl = startUrl
    repeat(MAX_REDIRECTS) {
      if (!isSafeDownloadUrl(currentUrl)) {
        throw IOException("Blocked insecure or restricted update URL.")
      }
      val parsedUrl = URL(currentUrl)
      val hostKey = parsedUrl.host.lowercase(Locale.US)
      val hostCookies = cookiesByHost[hostKey]

      val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        requestMethod = "GET"
        setRequestProperty("User-Agent", "InstituteLearningPortal-Android-Updater/5.0")
        setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
        if (!hostCookies.isNullOrEmpty()) {
          val cookieHeader = hostCookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
          setRequestProperty("Cookie", cookieHeader)
        }
      }

      val code = conn.responseCode
      conn.headerFields["Set-Cookie"]?.forEach { rawCookie ->
        val pair = rawCookie.substringBefore(';').trim()
        val eq = pair.indexOf('=')
        if (eq > 0) {
          val bucket = cookiesByHost.getOrPut(hostKey) { LinkedHashMap() }
          bucket[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
        }
      }

      if (code in 300..399) {
        val location = conn.getHeaderField("Location")
        conn.disconnect()
        if (location.isNullOrBlank()) {
          throw IOException("Redirect response missing Location header (HTTP $code).")
        }
        val nextUrl = URL(parsedUrl, location).toString()
        if (!isSafeDownloadUrl(nextUrl)) {
          throw IOException("Blocked redirect to insecure or private update URL.")
        }
        currentUrl = nextUrl
      } else if (code in 200..299) {
        return conn
      } else {
        conn.disconnect()
        throw IOException("Server returned HTTP $code while downloading update.")
      }
    }
    throw IOException("Too many redirects while downloading APK.")
  }

  internal fun matchesOptionalSha256(file: File, expectedSha256: String?): Boolean {
    val cleanExpected = expectedSha256?.trim()?.lowercase(Locale.US)
    if (cleanExpected.isNullOrBlank()) return true
    val actual = computeSha256(file) ?: return false
    return actual.equals(cleanExpected, ignoreCase = true)
  }

  internal fun computeSha256(file: File): String? {
    return runCatching {
      val digest = MessageDigest.getInstance("SHA-256")
      file.inputStream().use { input ->
        val buf = ByteArray(16 * 1024)
        while (true) {
          val read = input.read(buf)
          if (read <= 0) break
          digest.update(buf, 0, read)
        }
      }
      digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
  }

  internal fun isValidApkZipFile(file: File): Boolean {
    if (!file.exists() || file.length() < MIN_VALID_APK_BYTES || file.length() > MAX_APK_BYTES) return false
    return runCatching {
      val header = ByteArray(4)
      file.inputStream().use { input ->
        val read = input.read(header)
        read >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
      }
    }.getOrDefault(false)
  }
}
