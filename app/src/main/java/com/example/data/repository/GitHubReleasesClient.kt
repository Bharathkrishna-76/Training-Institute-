package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.AppUpdateRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GitHubReleaseAsset(
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long,
  val contentType: String,
  val sha256Digest: String? = null,
)

data class GitHubReleaseInfo(
  val id: Long,
  val repoSlug: String,
  val tagName: String,
  val versionName: String,
  val versionCode: Int,
  val releaseTitle: String,
  val releaseNotes: String,
  val htmlUrl: String,
  val publishedAtMillis: Long,
  val prerelease: Boolean,
  val apkAsset: GitHubReleaseAsset?,
  val minimumVersionCode: Int = 0,
) {
  val hasInstallableApk: Boolean
    get() = apkAsset != null && apkAsset.downloadUrl.startsWith("https://", ignoreCase = true)

  fun toAppUpdateRelease(
    mandatory: Boolean = false,
    currentVersionCode: Int = 0,
    publishedByName: String = "Institute Learning Portal",
  ): AppUpdateRelease {
    val enforcedByMinimum = !prerelease && minimumVersionCode > 0 && currentVersionCode in 1 until minimumVersionCode
    val releaseDocId = if (prerelease) {
      "${AppUpdateRelease.GITHUB_PRERELEASE_ID_PREFIX}$id"
    } else {
      "github_$id"
    }
    return AppUpdateRelease(
      id = releaseDocId,
      versionCode = versionCode,
      versionName = versionName,
      releaseTitle = releaseTitle.ifBlank {
        if (prerelease) "Admin Pre-Release v$versionName" else "Version $versionName"
      },
      releaseNotes = releaseNotes,
      downloadUrl = apkAsset?.downloadUrl ?: htmlUrl,
      mandatory = if (prerelease) false else (mandatory || enforcedByMinimum),
      active = true,
      publishedByUid = "github_releases",
      publishedByName = if (prerelease) "GitHub Admin Pre-Release" else publishedByName,
      publishedAtMillis = if (publishedAtMillis > 0L) publishedAtMillis else System.currentTimeMillis(),
    )
  }
}

/**
 * Pure role-aware release resolver ensuring Staff and Students NEVER receive Admin-only pre-releases,
 * while Super Admin automatically sees whichever active build (stable or admin pre-release) has the highest versionCode.
 */
object AppUpdateReleaseResolver {

  fun pickBestRelease(
    stableFirestore: AppUpdateRelease?,
    adminPreReleaseFirestore: AppUpdateRelease?,
    githubRelease: AppUpdateRelease?,
    isSuperAdmin: Boolean,
  ): AppUpdateRelease? {
    val candidates = buildList {
      stableFirestore?.let { add(it) }
      if (isSuperAdmin) {
        adminPreReleaseFirestore?.let { add(it) }
      }
      githubRelease?.let { add(it) }
    }.filter { candidate ->
      candidate.active &&
        candidate.downloadUrl.trim().startsWith("https://", ignoreCase = true) &&
        (isSuperAdmin || !candidate.isAdminPreRelease())
    }

    if (candidates.isEmpty()) return null

    return candidates.maxWithOrNull(
      compareBy<AppUpdateRelease> { it.versionCode }
        // On identical build number, prefer the stable release over a pre-release
        .thenBy { if (it.isAdminPreRelease()) 0 else 1 }
        .thenBy { it.publishedAtMillis }
    )
  }
}

sealed interface GitHubReleaseFetchState {
  data object Idle : GitHubReleaseFetchState
  data object Loading : GitHubReleaseFetchState
  data class Loaded(
    val repoSlug: String,
    val latestRelease: GitHubReleaseInfo?,
    val recentReleases: List<GitHubReleaseInfo>,
    val syncedAtMillis: Long,
  ) : GitHubReleaseFetchState

  data class Error(val message: String) : GitHubReleaseFetchState
}

object GitHubReleaseConfigStore {
  private const val PREFS_NAME = "portal_github_releases_config"
  private const val KEY_REPO_SLUG = "repo_slug"

  fun defaultRepoSlug(): String =
    GitHubReleasesClient.parseRepoSlug(BuildConfig.GITHUB_RELEASE_REPO).orEmpty()

  fun loadRepoSlug(context: Context): String {
    val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_REPO_SLUG, "")
      .orEmpty()
      .trim()
    return saved.ifBlank { defaultRepoSlug() }
  }

  fun saveRepoSlug(context: Context, repoSlug: String) {
    val clean = repoSlug.trim()
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_REPO_SLUG, clean)
      .apply()
  }
}

/**
 * Queries GitHub's public Releases REST API (v2022-11-28) to fetch APK release metadata,
 * version codes, release notes, and direct `.apk` asset download URLs with strict host validation.
 */
object GitHubReleasesClient {

  private val validRepoSlugRegex = Regex("""^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$""")
  private val githubRepoUrlRegex = Regex(
    """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)(?:/.*)?$""",
    RegexOption.IGNORE_CASE,
  )
  private val githubApiRepoUrlRegex = Regex(
    """^https://api\.github\.com/repos/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)(?:/.*)?$""",
    RegexOption.IGNORE_CASE,
  )
  private val githubReleaseTagUrlRegex = Regex(
    """^https://(?:www\.)?github\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)/releases/tag/([^/?#]+)""",
    RegexOption.IGNORE_CASE,
  )
  private val buildCodeCommentRegex = Regex("""portal-build-code\s*:\s*(\d{1,6})""", RegexOption.IGNORE_CASE)
  private val minVersionCodeCommentRegex = Regex("""portal-min-version-code\s*:\s*(\d{1,6})""", RegexOption.IGNORE_CASE)
  private val sha256CommentRegex = Regex("""portal-sha256\s*:\s*([0-9a-fA-F]{64})""", RegexOption.IGNORE_CASE)
  private val buildCodeTextRegex = Regex("""\bbuild(?:\s*code)?\s*[:#-]?\s*(\d{1,6})\b""", RegexOption.IGNORE_CASE)
  private val tagBuildSuffixRegex = Regex("""(?:\+|[-_]b)(\d{1,6})$""", RegexOption.IGNORE_CASE)
  private val assetBuildRegex = Regex("""[-_]b(\d{1,6})(?:[-_.]|\b)""", RegexOption.IGNORE_CASE)
  private val htmlCommentRegex = Regex("""<!--.*?-->""", setOf(RegexOption.DOT_MATCHES_ALL))

  private val allowedAssetHosts = setOf(
    "github.com",
    "www.github.com",
    "api.github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
    "uploads.github.com",
  )

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  /**
   * Accepts `owner/repo`, `https://github.com/owner/repo`, `https://github.com/owner/repo/releases/...`,
   * or `https://api.github.com/repos/owner/repo/...` and returns a strictly validated `owner/repo` slug.
   */
  fun parseRepoSlug(rawInput: String): String? {
    val trimmed = rawInput.trim().removeSuffix(".git").trimEnd('/')
    if (trimmed.isEmpty()) return null

    val candidate = when {
      githubRepoUrlRegex.matches(trimmed) -> {
        val m = githubRepoUrlRegex.find(trimmed) ?: return null
        "${m.groupValues[1]}/${m.groupValues[2].removeSuffix(".git")}"
      }
      githubApiRepoUrlRegex.matches(trimmed) -> {
        val m = githubApiRepoUrlRegex.find(trimmed) ?: return null
        "${m.groupValues[1]}/${m.groupValues[2].removeSuffix(".git")}"
      }
      else -> trimmed
    }

    if (!validRepoSlugRegex.matches(candidate)) return null
    val parts = candidate.split("/")
    if (parts.size != 2) return null
    if (parts.any { it == "." || it == ".." || it.contains("..") }) return null
    return candidate
  }

  fun isAllowedGitHubAssetUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    if (!clean.startsWith("https://", ignoreCase = true)) return false
    return runCatching {
      val uri = URI(clean)
      val host = uri.host?.lowercase(Locale.US) ?: return false
      uri.scheme.equals("https", ignoreCase = true) && host in allowedAssetHosts
    }.getOrDefault(false)
  }

  fun parseVersionName(tagName: String): String {
    val cleaned = tagName.trim()
      .removePrefix("v")
      .removePrefix("V")
      .substringBefore('+')
      .trim()
    return cleaned.ifBlank { tagName.trim().ifBlank { "1.0" } }.take(40)
  }

  fun parseVersionCode(tagName: String, body: String, assetName: String? = null): Int {
    buildCodeCommentRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
      ?.takeIf { it in 1..100000 }?.let { return it }

    tagBuildSuffixRegex.find(tagName.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
      ?.takeIf { it in 1..100000 }?.let { return it }

    if (!assetName.isNullOrBlank()) {
      assetBuildRegex.find(assetName)?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?.takeIf { it in 1..100000 }?.let { return it }
    }

    buildCodeTextRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
      ?.takeIf { it in 1..100000 }?.let { return it }

    val numericParts = Regex("""\d+""").findAll(parseVersionName(tagName))
      .mapNotNull { it.value.toIntOrNull() }
      .toList()
    if (numericParts.isEmpty()) return 1

    // Match the app's existing scheme (e.g., v5.0 -> 5, v6.0 -> 6) when minor/patch are zero,
    // and compute a monotonic integer when minor/patch are non-zero (e.g., v6.1 -> 61 or v6.1.2 -> 60102).
    return when {
      numericParts.size == 1 -> numericParts[0].coerceIn(1, 100000)
      numericParts.drop(1).all { it == 0 } -> numericParts[0].coerceIn(1, 100000)
      numericParts.size == 2 -> (numericParts[0] * 100 + numericParts[1]).coerceIn(1, 100000)
      else -> (numericParts[0] * 1000 + numericParts[1] * 10 + numericParts[2]).coerceIn(1, 100000)
    }
  }

  fun stripInternalMarkers(body: String): String {
    val withoutComments = htmlCommentRegex.replace(body, "")
      .replace("\r\n", "\n")
    val withoutMetadata = withoutComments
      .substringBefore("**Build Metadata**")
      .trim()
    return withoutMetadata.take(2000)
  }

  fun parseIso8601UtcMillis(raw: String?): Long {
    if (raw.isNullOrBlank()) return 0L
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    for (pattern in patterns) {
      val parsed = runCatching {
        SimpleDateFormat(pattern, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }.parse(raw.trim())?.time
      }.getOrNull()
      if (parsed != null && parsed > 0L) return parsed
    }
    return 0L
  }

  internal fun parseReleaseJson(repoSlug: String, json: JSONObject): GitHubReleaseInfo? {
    if (json.optBoolean("draft", false)) return null
    val id = json.optLong("id", 0L)
    val tagName = json.optString("tag_name", "").trim()
    if (tagName.isBlank()) return null

    val rawBody = json.optString("body", "")
    val bodySha256 = sha256CommentRegex.find(rawBody)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
    val minimumVersionCode = minVersionCodeCommentRegex.find(rawBody)
      ?.groupValues
      ?.getOrNull(1)
      ?.toIntOrNull()
      ?.takeIf { it in 1..100000 }
      ?: 0
    val htmlUrl = json.optString("html_url", "").trim().takeIf { isAllowedGitHubAssetUrl(it) }.orEmpty()
    val publishedAtMillis = parseIso8601UtcMillis(
      json.optString("published_at", "").ifBlank { json.optString("created_at", "") }
    )
    val prerelease = json.optBoolean("prerelease", false)

    val assetsArray = json.optJSONArray("assets") ?: JSONArray()
    val apkAssets = buildList {
      for (i in 0 until assetsArray.length()) {
        val assetObj = assetsArray.optJSONObject(i) ?: continue
        val assetName = assetObj.optString("name", "").trim()
        val downloadUrl = assetObj.optString("browser_download_url", "").trim()
        val contentType = assetObj.optString("content_type", "").trim()
        val sizeBytes = assetObj.optLong("size", 0L)
        val rawDigest = assetObj.optString("digest", "").trim()
        val apiSha256 = rawDigest
          .takeIf { it.startsWith("sha256:", ignoreCase = true) }
          ?.substringAfter(':')
          ?.lowercase(Locale.US)
          ?.takeIf { Regex("""^[0-9a-f]{64}$""").matches(it) }

        val looksLikeApk = assetName.endsWith(".apk", ignoreCase = true) ||
          contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
        if (looksLikeApk && isAllowedGitHubAssetUrl(downloadUrl)) {
          add(
            GitHubReleaseAsset(
              name = assetName,
              downloadUrl = downloadUrl,
              sizeBytes = sizeBytes,
              contentType = contentType,
              sha256Digest = apiSha256 ?: bodySha256,
            )
          )
        }
      }
    }

    // Prefer release/universal APK over debug if multiple APK assets are attached
    val chosenApk = apkAssets.firstOrNull { it.name.contains("release", ignoreCase = true) }
      ?: apkAssets.firstOrNull()

    val versionName = parseVersionName(tagName)
    val versionCode = parseVersionCode(tagName, rawBody, chosenApk?.name)
    val releaseTitle = json.optString("name", "").trim()
      .ifBlank { "Institute Learning Portal v$versionName" }
      .take(120)
    val cleanNotes = stripInternalMarkers(rawBody)

    return GitHubReleaseInfo(
      id = id,
      repoSlug = repoSlug,
      tagName = tagName,
      versionName = versionName,
      versionCode = versionCode,
      releaseTitle = releaseTitle,
      releaseNotes = cleanNotes,
      htmlUrl = htmlUrl,
      publishedAtMillis = publishedAtMillis,
      prerelease = prerelease,
      apkAsset = chosenApk,
      minimumVersionCode = minimumVersionCode,
    )
  }

  /**
   * Pure release selection helper:
   * - When [includePrereleases] is false (Students & Staff), strictly excludes all pre-releases.
   * - When [includePrereleases] is true (Super Admin), considers both stable and pre-releases and
   *   picks the highest [GitHubReleaseInfo.versionCode] with an installable APK.
   */
  fun selectBestRelease(
    releases: List<GitHubReleaseInfo>,
    includePrereleases: Boolean,
  ): GitHubReleaseInfo? {
    val eligible = if (includePrereleases) releases else releases.filter { !it.prerelease }
    if (eligible.isEmpty()) return null
    val comparator = compareBy<GitHubReleaseInfo> { it.versionCode }
      .thenBy { if (it.prerelease) 0 else 1 }
      .thenBy { it.publishedAtMillis }
    val installable = eligible.filter { it.hasInstallableApk }
    return installable.maxWithOrNull(comparator) ?: eligible.maxWithOrNull(comparator)
  }

  suspend fun fetchLatestRelease(
    repoInput: String,
    includePrereleases: Boolean = false,
  ): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
    val slug = parseRepoSlug(repoInput)
      ?: return@withContext Result.failure(
        IllegalArgumentException("Enter a valid GitHub repository (e.g. username/repo-name).")
      )

    try {
      // For Super Admin (includePrereleases = true), inspect /releases FIRST because GitHub's
      // /releases/latest endpoint excludes pre-releases and would otherwise hide a newer admin pre-release.
      if (includePrereleases) {
        val listResult = fetchRecentReleases(slug, limit = 15)
        if (listResult.isSuccess) {
          val best = selectBestRelease(listResult.getOrThrow(), includePrereleases = true)
          if (best != null) {
            return@withContext Result.success(best)
          }
        }
      }

      val latestResponse = executeGitHubApiGet("https://api.github.com/repos/$slug/releases/latest")
      if (latestResponse.isSuccess) {
        val parsed = parseReleaseJson(slug, JSONObject(latestResponse.getOrThrow()))
        if (parsed != null && (!parsed.prerelease || includePrereleases)) {
          return@withContext Result.success(parsed)
        }
      }

      // Fallback to /releases list (strictly filtering out pre-releases unless explicitly requested)
      val listResult = fetchRecentReleases(slug, limit = 10)
      listResult.fold(
        onSuccess = { releases ->
          val best = selectBestRelease(releases, includePrereleases = includePrereleases)
          if (best != null) {
            Result.success(best)
          } else {
            Result.failure(
              IOException("No stable GitHub Releases found in $slug yet. Run the release workflow first.")
            )
          }
        },
        onFailure = { Result.failure(it) },
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun fetchRecentReleases(
    repoInput: String,
    limit: Int = 8,
  ): Result<List<GitHubReleaseInfo>> = withContext(Dispatchers.IO) {
    val slug = parseRepoSlug(repoInput)
      ?: return@withContext Result.failure(
        IllegalArgumentException("Enter a valid GitHub repository (e.g. username/repo-name).")
      )

    val safeLimit = limit.coerceIn(1, 20)
    val apiResult = executeGitHubApiGet("https://api.github.com/repos/$slug/releases?per_page=$safeLimit")
    apiResult.fold(
      onSuccess = { rawBody ->
        runCatching {
          val array = JSONArray(rawBody)
          buildList {
            for (i in 0 until array.length()) {
              val obj = array.optJSONObject(i) ?: continue
              parseReleaseJson(slug, obj)?.let { add(it) }
            }
          }
        }
      },
      onFailure = { Result.failure(it) },
    )
  }

  /**
   * Resolves a GitHub Release webpage URL (`/releases/latest` or `/releases/tag/<tag>`)
   * into its direct `.apk` asset download URL and optional SHA-256 digest.
   */
  suspend fun resolveApkDownloadUrlFromReleaseUrl(
    releaseUrl: String,
  ): Result<Pair<String, String?>> = withContext(Dispatchers.IO) {
    val cleanUrl = releaseUrl.trim()
    val slug = parseRepoSlug(cleanUrl)
      ?: return@withContext Result.failure(IllegalArgumentException("Invalid GitHub release link."))

    val tagMatch = githubReleaseTagUrlRegex.find(cleanUrl)
    val releaseResult = if (tagMatch != null) {
      val tag = tagMatch.groupValues[3]
      if (!Regex("""^[A-Za-z0-9._+-]{1,128}$""").matches(tag) || tag.contains("..")) {
        return@withContext Result.failure(IllegalArgumentException("Invalid GitHub release tag format."))
      }
      val apiResp = executeGitHubApiGet("https://api.github.com/repos/$slug/releases/tags/$tag")
      apiResp.mapCatching { body ->
        parseReleaseJson(slug, JSONObject(body))
          ?: throw IOException("GitHub release tag '$tag' could not be parsed.")
      }
    } else {
      fetchLatestRelease(slug)
    }

    releaseResult.fold(
      onSuccess = { info ->
        val asset = info.apkAsset
        if (asset != null) {
          Result.success(asset.downloadUrl to asset.sha256Digest)
        } else {
          Result.failure(
            IOException("GitHub release ${info.tagName} has no .apk asset attached. Make sure the workflow uploaded the APK.")
          )
        }
      },
      onFailure = { Result.failure(it) },
    )
  }

  private fun executeGitHubApiGet(apiUrl: String): Result<String> {
    if (!apiUrl.startsWith("https://api.github.com/repos/", ignoreCase = true)) {
      return Result.failure(IllegalArgumentException("Blocked unexpected GitHub API endpoint."))
    }
    return try {
      val request = Request.Builder()
        .url(apiUrl)
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")
        .header("Cache-Control", "no-cache")
        .header("User-Agent", "InstituteLearningPortal-Android-Updater")
        .get()
        .build()

      httpClient.newCall(request).execute().use { response ->
        val body = response.body?.string().orEmpty()
        when (response.code) {
          in 200..299 -> Result.success(body)
          404 -> Result.failure(
            IOException("Repository or release not found (HTTP 404). Make sure the GitHub repo is public and has at least one published release.")
          )
          403 -> Result.failure(
            IOException("GitHub API rate limit reached or repository is private (HTTP 403). Try again shortly or verify public release visibility.")
          )
          else -> Result.failure(
            IOException("GitHub Releases API returned HTTP ${response.code}.")
          )
        }
      }
    } catch (e: Exception) {
      Result.failure(IOException("Unable to reach GitHub Releases: ${e.localizedMessage ?: "Network error"}", e))
    }
  }
}
