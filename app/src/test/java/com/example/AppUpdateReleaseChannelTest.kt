package com.example

import com.example.data.model.AppUpdateRelease
import com.example.data.repository.AppUpdateReleaseResolver
import com.example.data.repository.GitHubReleaseAsset
import com.example.data.repository.GitHubReleaseInfo
import com.example.data.repository.GitHubReleasesClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateReleaseChannelTest {

  private fun sampleGitHubRelease(
    id: Long,
    tagName: String,
    versionName: String,
    versionCode: Int,
    prerelease: Boolean,
    publishedAtMillis: Long = 1_700_000_000_000L,
  ): GitHubReleaseInfo = GitHubReleaseInfo(
    id = id,
    repoSlug = "org/portal",
    tagName = tagName,
    versionName = versionName,
    versionCode = versionCode,
    releaseTitle = if (prerelease) "Admin Pre-Release v$versionName" else "Portal v$versionName",
    releaseNotes = "Release notes for $tagName",
    htmlUrl = "https://github.com/org/portal/releases/tag/$tagName",
    publishedAtMillis = publishedAtMillis,
    prerelease = prerelease,
    apkAsset = GitHubReleaseAsset(
      name = "portal-$tagName-b$versionCode.apk",
      downloadUrl = "https://github.com/org/portal/releases/download/$tagName/portal-$tagName-b$versionCode.apk",
      sizeBytes = 12_000_000L,
      contentType = "application/vnd.android.package-archive",
    ),
    minimumVersionCode = if (prerelease) 5 else 0,
  )

  @Test
  fun selectBestRelease_superAdminGetsNewerPreRelease_whileStaffAndStudentsStayOnStable() {
    val stableOld = sampleGitHubRelease(
      id = 101L,
      tagName = "v5.1",
      versionName = "5.1",
      versionCode = 10,
      prerelease = false,
    )
    val adminPre = sampleGitHubRelease(
      id = 102L,
      tagName = "v5.2-admin",
      versionName = "5.2-admin",
      versionCode = 11,
      prerelease = true,
    )

    val adminChoice = GitHubReleasesClient.selectBestRelease(
      releases = listOf(stableOld, adminPre),
      includePrereleases = true,
    )
    assertNotNull(adminChoice)
    assertEquals("v5.2-admin", adminChoice?.tagName)
    assertTrue(adminChoice?.prerelease == true)

    val studentOrStaffChoice = GitHubReleasesClient.selectBestRelease(
      releases = listOf(stableOld, adminPre),
      includePrereleases = false,
    )
    assertNotNull(studentOrStaffChoice)
    assertEquals("v5.1", studentOrStaffChoice?.tagName)
    assertFalse(studentOrStaffChoice?.prerelease == true)
  }

  @Test
  fun selectBestRelease_newerStablePromotedReleaseWinsForEveryone() {
    val adminPre = sampleGitHubRelease(
      id = 102L,
      tagName = "v5.2-admin",
      versionName = "5.2-admin",
      versionCode = 11,
      prerelease = true,
    )
    val stableNew = sampleGitHubRelease(
      id = 103L,
      tagName = "v5.2",
      versionName = "5.2",
      versionCode = 12,
      prerelease = false,
    )

    val adminChoice = GitHubReleasesClient.selectBestRelease(
      releases = listOf(adminPre, stableNew),
      includePrereleases = true,
    )
    val allUsersChoice = GitHubReleasesClient.selectBestRelease(
      releases = listOf(adminPre, stableNew),
      includePrereleases = false,
    )

    assertEquals("v5.2", adminChoice?.tagName)
    assertEquals("v5.2", allUsersChoice?.tagName)
  }

  @Test
  fun resolver_isolatesAdminPreReleaseStrictlyToSuperAdmin() {
    val stableDoc = AppUpdateRelease(
      id = AppUpdateRelease.LATEST_DOC_ID,
      versionCode = 10,
      versionName = "5.1",
      releaseTitle = "Stable v5.1",
      downloadUrl = "https://github.com/org/portal/releases/download/v5.1/app.apk",
      active = true,
    )
    val adminPreDoc = AppUpdateRelease(
      id = AppUpdateRelease.ADMIN_PRERELEASE_DOC_ID,
      versionCode = 11,
      versionName = "5.2-admin",
      releaseTitle = "Admin Pre-Release v5.2-admin",
      downloadUrl = "https://github.com/org/portal/releases/download/v5.2-admin/app.apk",
      active = true,
    )
    val githubPreRelease = sampleGitHubRelease(
      id = 200L,
      tagName = "v5.2-admin.2",
      versionName = "5.2-admin.2",
      versionCode = 12,
      prerelease = true,
    ).toAppUpdateRelease(currentVersionCode = 10)

    assertTrue(githubPreRelease.isAdminPreRelease())
    assertFalse(githubPreRelease.mandatory)
    assertTrue(adminPreDoc.isAdminPreRelease())
    assertFalse(stableDoc.isAdminPreRelease())

    // Super Admin receives the highest pre-release (Build 12)
    val forAdmin = AppUpdateReleaseResolver.pickBestRelease(
      stableFirestore = stableDoc,
      adminPreReleaseFirestore = adminPreDoc,
      githubRelease = githubPreRelease,
      isSuperAdmin = true,
    )
    assertEquals(12, forAdmin?.versionCode)
    assertTrue(forAdmin?.isAdminPreRelease() == true)

    // Staff & Students NEVER receive pre-releases even if passed in
    val forStudentOrStaff = AppUpdateReleaseResolver.pickBestRelease(
      stableFirestore = stableDoc,
      adminPreReleaseFirestore = adminPreDoc,
      githubRelease = githubPreRelease,
      isSuperAdmin = false,
    )
    assertEquals(10, forStudentOrStaff?.versionCode)
    assertFalse(forStudentOrStaff?.isAdminPreRelease() == true)

    // If only a pre-release exists and no stable exists, Staff & Students receive null
    val onlyPreForStudent = AppUpdateReleaseResolver.pickBestRelease(
      stableFirestore = null,
      adminPreReleaseFirestore = adminPreDoc,
      githubRelease = githubPreRelease,
      isSuperAdmin = false,
    )
    assertNull(onlyPreForStudent)
  }
}
