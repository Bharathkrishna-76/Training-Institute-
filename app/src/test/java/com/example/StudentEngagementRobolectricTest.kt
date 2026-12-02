package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseCatalogEntry
import com.example.data.model.CourseRequestRecord
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.GitHubReleaseAsset
import com.example.data.repository.GitHubReleaseFetchState
import com.example.data.repository.GitHubReleaseInfo
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.GitHubReleasesIntegrationCard
import com.example.ui.components.PortalAppUpdateCheckSection
import com.example.ui.components.StudentCourseRequestsAdminCard
import com.example.ui.screens.AdminGoogleSheetTab
import com.example.ui.screens.StudentCoursesTab
import com.example.ui.theme.LearningPortalTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h851dp-440dpi")
class StudentEngagementRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun ensureFirebaseAndCleanPrefs() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    ctx.getSharedPreferences("portal_study_tools_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    if (FirebaseApp.getApps(ctx).isEmpty()) {
      val initialized = FirebaseApp.initializeApp(ctx)
      if (initialized == null) {
        FirebaseApp.initializeApp(
          ctx,
          FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:testapp")
            .setApiKey("test-api-key")
            .setProjectId("test-project")
            .build(),
        )
      }
    }
  }

  @Test
  fun `student courses tab displays login strike card active badges and records daily check in`() {
    var checkInCount = 0
    val profile = UserProfile(
      id = "stu_u1",
      uid = "stu_u1",
      displayName = "Ananya Rao",
      email = "ananya.streak@gmail.com",
      role = UserRole.STUDENT.name,
    )
    val student = StudentRecord(
      id = "s1",
      fullName = "Ananya Rao",
      email = "ananya.streak@gmail.com",
      assignedCourseIds = listOf("c1"),
      practiceTestEnabled = true,
      practiceAttemptsUsed = 0,
    )
    val enrolled = listOf(
      Course(id = "c1", code = "KOT-101", title = "Kotlin Core", category = "Mobile"),
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        StudentCoursesTab(
          profile = profile,
          studentRecordState = UiState.Success(student),
          coursesState = UiState.Success(enrolled),
          onCourseClick = {},
          onRecordCheckIn = { checkInCount++ },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("student_login_streak_card"))
    composeTestRule.onNodeWithTag("student_login_streak_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("student_active_badges_row").assertIsDisplayed()
    composeTestRule.onNodeWithTag("student_improvement_tips_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("student_daily_checkin_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    assertEquals(1, checkInCount)
    composeTestRule.onNodeWithTag("student_streak_counter_pill").assertTextContains("1d Strike")
  }

  @Test
  fun `student can choose suggested course with note and card updates to requested`() {
    var requestedCourseId = ""
    var requestedNote = ""
    val profile = UserProfile(
      id = "stu_u2",
      uid = "stu_u2",
      displayName = "Kabir Mehta",
      email = "kabir.suggest@gmail.com",
      role = UserRole.STUDENT.name,
    )
    val catalog = listOf(
      CourseCatalogEntry(
        id = "cat_compose",
        courseId = "cat_compose",
        code = "MOB-202",
        title = "Jetpack Compose Pro",
        category = "Mobile",
        materialCount = 5L,
        practiceQuestionCount = 10L,
      ),
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        StudentCoursesTab(
          profile = profile,
          studentRecordState = UiState.Success(
            StudentRecord(id = "s2", fullName = "Kabir Mehta", email = "kabir.suggest@gmail.com"),
          ),
          coursesState = UiState.Success(emptyList()),
          courseCatalog = catalog,
          onCourseClick = {},
          onRequestSuggestedCourse = { suggestion, note, cb ->
            requestedCourseId = suggestion.courseId
            requestedNote = note
            cb(true, "Requested ${suggestion.title}")
          },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("suggested_courses_section"))
    composeTestRule.onNodeWithTag("suggested_courses_section").assertIsDisplayed()

    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("suggest_course_choose_cat_compose"))
    composeTestRule.onNodeWithTag("suggest_course_choose_cat_compose").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("choose_course_note_input").performTextInput("Evening batch")
    composeTestRule.onNodeWithTag("confirm_choose_course_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("cat_compose", requestedCourseId)
    assertEquals("Evening batch", requestedNote)
    composeTestRule.onNodeWithTag("suggested_course_requested_cat_compose").assertIsDisplayed()
  }

  @Test
  fun `admin student course requests card shows pending request and assigns on tap`() {
    var assignedPair: Pair<String, String>? = null
    val student = StudentRecord(id = "stu_1", fullName = "Meera Iyer", email = "meera@gmail.com")
    val request = CourseRequestRecord(
      id = "req_1",
      studentId = "stu_1",
      studentEmail = "meera@gmail.com",
      studentName = "Meera Iyer",
      courseId = "c_cloud",
      courseCode = "CLD-201",
      courseTitle = "Firebase Security",
      note = "Weekend batch",
      createdAtMillis = 1_700_000_000_000L,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        StudentCourseRequestsAdminCard(
          requests = listOf(request),
          students = listOf(student),
          isSuperAdmin = true,
          catalogCourseIds = setOf("c_cloud"),
          onApproveAssign = { stu, req -> assignedPair = stu.id to req.courseId },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_course_requests_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("approve_course_request_req_1").assertIsDisplayed().performClick()
    assertEquals("stu_1" to "c_cloud", assignedPair)
  }

  @Test
  fun `profile update check section shows invite share link and copies apk url to clipboard`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val apkUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/download/v6.5/portal.apk"
    val release = AppUpdateRelease(
      versionCode = 99,
      versionName = "6.5",
      releaseTitle = "Portal v6.5",
      releaseNotes = "Added student strike badges",
      downloadUrl = apkUrl,
      mandatory = false,
      active = true,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        PortalAppUpdateCheckSection(
          appUpdateRelease = release,
          currentVersionCode = 5,
          currentVersionName = "5.0",
          onInstallUpdate = {},
          onCheckUpdates = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("share_apk_invite_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("copy_apk_invite_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    assertEquals(apkUrl, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    composeTestRule.onNodeWithText("Link Copied").assertIsDisplayed()
  }

  @Test
  fun `app update prompt dialog displays invite share apk link button`() {
    val release = AppUpdateRelease(
      versionCode = 99,
      versionName = "6.5",
      releaseTitle = "Portal v6.5",
      releaseNotes = "Added student strike badges",
      downloadUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/download/v6.5/portal.apk",
      mandatory = false,
      active = true,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        AppUpdatePromptDialog(
          release = release,
          currentVersionName = "5.0",
          currentVersionCode = 5,
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_share_apk_invite_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `github releases card displays share apk invite link button`() {
    val apkUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/download/v6.5/portal.apk"
    val ghRelease = GitHubReleaseInfo(
      id = 65L,
      repoSlug = "Bharathkrishna-76/Training-Institute-",
      tagName = "v6.5",
      releaseTitle = "Portal v6.5",
      versionName = "6.5",
      versionCode = 99,
      releaseNotes = "Bug fixes",
      htmlUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/tag/v6.5",
      publishedAtMillis = 1_700_000_000_000L,
      prerelease = false,
      apkAsset = GitHubReleaseAsset(
        name = "portal-v6.5.apk",
        downloadUrl = apkUrl,
        sizeBytes = 12_000_000L,
        contentType = "application/vnd.android.package-archive",
        sha256Digest = "abc123",
      ),
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        androidx.compose.foundation.layout.Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
          GitHubReleasesIntegrationCard(
            savedRepoSlug = "Bharathkrishna-76/Training-Institute-",
            currentVersionCode = 5,
            isSuperAdmin = true,
            fetchState = GitHubReleaseFetchState.Loaded(
              repoSlug = "Bharathkrishna-76/Training-Institute-",
              latestRelease = ghRelease,
              recentReleases = listOf(ghRelease),
              syncedAtMillis = 1_700_000_000_000L,
            ),
            onSyncGitHubRepo = {},
            onBroadcastGitHubRelease = {},
            onInstallGitHubRelease = {},
            onOpenGitHubUrl = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("github_share_apk_invite_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `admin updates tab displays apk invite share and copy link actions`() {
    val release = AppUpdateRelease(
      versionCode = 99,
      versionName = "6.5",
      releaseTitle = "Portal v6.5",
      releaseNotes = "Added student strike badges",
      downloadUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/download/v6.5/portal.apk",
      mandatory = false,
      active = true,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        AdminGoogleSheetTab(
          isSuperAdmin = true,
          syncedSheetUrl = "",
          syncedSheetAtMillis = 0L,
          appUpdateRelease = release,
          currentVersionCode = 5,
          currentVersionName = "5.0",
          onSyncGoogleSheet = {},
          onExportCsvSheet = {},
          onOpenGoogleSheet = {},
          onLaunchAppUpdateClick = {},
          onToggleAppUpdateActive = {},
          onInstallAppUpdate = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_googlesheet_lazy_list")
      .performScrollToNode(hasTestTag("admin_share_apk_invite_button"))
    composeTestRule.onNodeWithTag("admin_share_apk_invite_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_copy_apk_invite_button").assertIsDisplayed()
  }
}
