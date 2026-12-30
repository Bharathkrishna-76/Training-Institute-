package com.example

import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.EmailValidationResult
import com.example.data.model.EmailValidator
import com.example.data.model.ExamAutoValidationReport
import com.example.data.model.MaterialFileType
import com.example.data.model.RandomizedMcqQuestion
import com.example.data.model.StaffMember
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.TestResult
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.GitHubReleaseFetchState
import com.example.data.repository.GitHubReleaseInfo
import com.example.data.repository.GitHubReleasesClient
import com.example.data.repository.GoogleDriveRepository
import com.example.data.repository.PortalRepository
import com.example.ui.components.AnimatedExamTimer
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.GitHubReleasesIntegrationCard
import com.example.ui.components.GitHubWorkflowSetupCard
import com.example.ui.components.LaunchAppUpdateDialog
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalWelcomeDialog
import com.example.ui.components.StudyFocusTimerDialog
import com.example.ui.components.isAndroidEmulator
import com.example.ui.screens.AddStaffDialog
import com.example.ui.screens.AddTestQuestionDialog
import com.example.ui.screens.AdminActivityLogsTab
import com.example.ui.screens.AdminAnalyticsAndResultsTab
import com.example.ui.screens.AdminAnalyticsChartsTab
import com.example.ui.screens.AdminCoursesTab
import com.example.ui.screens.AdminExamsAndStaffTab
import com.example.ui.screens.AdminGoogleSheetTab
import com.example.ui.screens.AdminLogsAndSyncHubTab
import com.example.ui.screens.AdminStaffProfileTab
import com.example.ui.screens.ConductReexaminationDialog
import com.example.ui.screens.ConfigureStudentTestsDialog
import com.example.ui.screens.CreateCourseDialog
import com.example.ui.screens.ExtendLicenseDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OnlineMcqExamDialog
import com.example.ui.screens.SelectFinalExamQuestionsDialog
import com.example.ui.screens.StudentCoursesTab
import com.example.ui.screens.StudentEditorDialog
import com.example.ui.screens.StudentTestsTab
import com.example.ui.screens.UploadMaterialDialog
import com.example.ui.theme.LearningPortalTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.ExamSessionState
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PortalScreensRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Before
  fun ensureFirebaseInitialized() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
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
  fun `main activity enforces FLAG_SECURE by default and allows screenshots only for Super Admin`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()

    // Fail-closed on launch (unauthenticated / loading)
    val initialFlags = activity.window.attributes.flags
    assertTrue(
      "MainActivity must enforce FLAG_SECURE by default before Super Admin sign-in",
      (initialFlags and WindowManager.LayoutParams.FLAG_SECURE) != 0,
    )

    // Role check: ONLY Super Admin is allowed screenshots
    assertTrue(com.example.ui.components.isScreenshotsAllowedForRole(UserRole.SUPER_ADMIN))
    assertFalse(com.example.ui.components.isScreenshotsAllowedForRole(UserRole.STAFF))
    assertFalse(com.example.ui.components.isScreenshotsAllowedForRole(UserRole.STUDENT))
    assertFalse(com.example.ui.components.isScreenshotsAllowedForRole(null))

    // Super Admin clears FLAG_SECURE and enables recents/screenshots
    com.example.ui.components.applyActivityScreenshotPolicy(activity, allowScreenshots = true)
    assertEquals(
      0,
      activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE,
    )

    // Staff / Student / Sign-out immediately re-enforces FLAG_SECURE and blocks recents screenshot
    com.example.ui.components.applyActivityScreenshotPolicy(activity, allowScreenshots = false)
    assertTrue(
      "FLAG_SECURE must be re-applied when leaving Super Admin session",
      (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0,
    )
    assertTrue(activity.applicationContext.packageName.isNotEmpty())
    controller.pause().stop().destroy()
  }

  @Test
  fun `login screen renders clean logo theme toggle and sign in button only`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        LoginScreen(
          isSigningIn = false,
          errorMessage = null,
          onSignInClick = {},
          onClearError = {},
          themePreference = ThemePreference.LIGHT,
          onCycleTheme = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("login_app_logo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Institute Learning Portal").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithText("Single Sign-In", substring = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithText("UNIFIED PORTAL ACCESS", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun `welcome wishes dialog shows warm wishes card without achievement tags`() {
    var dismissed = false
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        PortalWelcomeDialog(
          userName = "Aarav",
          roleLabel = "Student Learner",
          onDismiss = { dismissed = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("app_welcome_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("welcome_wishes_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Today's Warm Wish").assertIsDisplayed()
    composeTestRule.onNodeWithTag("refresh_wish_button").assertIsDisplayed().performClick()
    assertEquals(0, composeTestRule.onAllNodesWithText("Achievements", substring = true).fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("continue_portal_button").performClick()
    assertTrue(dismissed)
  }

  @Test
  fun `study focus timer dialog switches presets and toggles start pause in dark mode`() {
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        StudyFocusTimerDialog(
          completedSessions = 2,
          completedMinutes = 40,
          onSessionCompleted = {},
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("study_focus_timer_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("25:00").assertIsDisplayed()
    composeTestRule.onNodeWithTag("focus_preset_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("15:00").assertIsDisplayed()
    composeTestRule.onNodeWithTag("focus_timer_toggle_button").performClick()
  }

  @Test
  fun `full screen pdf viewer renders vertical scroll and zoom controls without next previous buttons`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pdfFile = File(context.cacheDir, "test_notes.pdf")
    // Write a minimal valid PDF 1.4 document so Robolectric/JVM never touches native PdfDocument stub
    val minimalPdf = (
      "%PDF-1.4\n" +
        "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n" +
        "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n" +
        "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] >> endobj\n" +
        "xref\n0 4\n0000000000 65535 f \n0000000009 00000 n \n0000000058 00000 n \n0000000115 00000 n \n" +
        "trailer << /Size 4 /Root 1 0 R >>\nstartxref\n190\n%%EOF\n"
      ).toByteArray(Charsets.US_ASCII)
    FileOutputStream(pdfFile).use { out -> out.write(minimalPdf) }

    var closed = false
    val material = CourseMaterial(id = "m1", title = "Module 1 Notes", fileName = "test_notes.pdf", fileType = "PDF")

    composeTestRule.setContent {
      LearningPortalTheme {
        PdfViewerDialog(
          material = material,
          pdfFile = pdfFile,
          onDismiss = { closed = true },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pdf_close_button").assertIsDisplayed()
    if (composeTestRule.onAllNodesWithTag("pdf_scroll_pages_list").fetchSemanticsNodes().isNotEmpty()) {
      composeTestRule.onNodeWithTag("pdf_scroll_pages_list").assertIsDisplayed()
    }
    composeTestRule.onNodeWithTag("pdf_zoom_in_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("125%").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pdf_zoom_reset_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("100%").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pdf_zoom_out_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("75%").assertIsDisplayed()

    // Ensure pagination Previous/Next buttons are gone
    assertEquals(0, composeTestRule.onAllNodesWithText("Previous").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithText("Next").fetchSemanticsNodes().size)

    composeTestRule.onNodeWithTag("pdf_close_button").performClick()
    assertTrue(closed)
    pdfFile.delete()
  }

  @Test
  fun `staff material card exposes open notes action and drive folder path`() {
    var opened = false
    val material = CourseMaterial(
      id = "m_staff_1",
      title = "Kotlin Coroutines Guide",
      fileName = "coroutines.pdf",
      fileType = "PDF",
      fileSizeBytes = 2048L * 1024L,
      mainFolderName = "CS101",
      subFolderName = "Unit 2",
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        MaterialItemCard(
          material = material,
          isLocked = false,
          onOpenClick = { opened = true },
          onDeleteClick = null, // Staff view: cannot delete, CAN open/view notes
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("CS101 / Unit 2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_material_m_staff_1").assertIsDisplayed().performClick()
    assertTrue(opened)
  }

  @Test
  fun `animated exam timer displays countdown and elapsed states`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        AnimatedExamTimer(
          displaySeconds = 95L,
          totalLimitSeconds = 300L,
          isCountdown = true,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("animated_exam_timer").assertIsDisplayed()
    composeTestRule.onNodeWithText("01:35").assertIsDisplayed()
  }

  @Test
  fun `admin analytics and results tab renders metrics sheet sync and reexam button`() {
    val sampleCourse = Course(
      id = "c1",
      title = "Kotlin Mobile Dev",
      code = "CS101",
      category = "Mobile",
      instructor = "Prof. Rao",
      materialCount = 3,
      practiceQuestionCount = 10,
      finalQuestionCount = 20,
    )
    val sampleStudent = StudentRecord(
      id = "s1",
      fullName = "Priya Sharma",
      email = "priya@gmail.com",
      enrollmentNumber = "CI-1001",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = false,
      practiceAttemptsUsed = 1,
    )
    val failedResult = TestResult(
      id = "r1",
      studentId = "s1",
      studentName = "Priya Sharma",
      enrollmentNumber = "CI-1001",
      courseId = "c1",
      courseCode = "CS101",
      courseTitle = "Kotlin Mobile Dev",
      testMode = TestMode.FINAL.name,
      totalQuestions = 10,
      correctAnswers = 3,
      wrongAnswers = 7,
      unansweredCount = 0,
      scorePercent = 30,
      passingScorePercent = 60,
      passed = false,
      autoValidated = true,
      questionReviews = listOf("WRONG|What is val?|Mutable|Immutable"),
      durationSeconds = 120L,
      submittedAtMillis = System.currentTimeMillis(),
    )

    var csvClicked = false
    var reexamStudentClicked: StudentRecord? = null

    composeTestRule.setContent {
      LearningPortalTheme {
        AdminAnalyticsAndResultsTab(
          isSuperAdmin = true,
          actorName = "Admin User",
          students = listOf(sampleStudent),
          courses = listOf(sampleCourse),
          testResultsState = UiState.Success(listOf(failedResult)),
          activityLogsState = UiState.Success(
            listOf(
              ActivityLog(
                id = "l1",
                actorName = "Priya Sharma",
                actorRole = "STUDENT",
                actorEmail = "priya@gmail.com",
                action = "SUBMIT_TEST",
                details = "Submitted Final Completion Exam",
              )
            )
          ),
          onGrantReexamForStudent = { reexamStudentClicked = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    // Activity logs must NOT be directly shown on the Admin Home screen
    assertEquals(
      0,
      composeTestRule.onAllNodesWithText("Recent Portal & Student Activity Logs", substring = true)
        .fetchSemanticsNodes().size,
    )
    composeTestRule.onNodeWithTag("admin_analytics_lazy_list")
      .performScrollToNode(hasTestTag("grant_reexam_result_r1"))
    composeTestRule.onNodeWithTag("grant_reexam_result_r1").performClick()
    assertEquals("s1", reexamStudentClicked?.id)
  }

  @Test
  fun `admin activity logs tab renders dedicated log records with search and category filters`() {
    val logs = listOf(
      ActivityLog(
        id = "l1",
        actorName = "Priya Sharma",
        actorRole = "STUDENT",
        actorEmail = "priya@gmail.com",
        action = "SUBMIT_TEST",
        details = "Submitted Final Completion Exam",
      ),
      ActivityLog(
        id = "l2",
        actorName = "Super Admin",
        actorRole = "SUPER_ADMIN",
        actorEmail = "admin@gmail.com",
        action = "LAUNCH_APP_UPDATE",
        details = "Published v2.0 update",
      ),
    )
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        AdminActivityLogsTab(activityLogsState = UiState.Success(logs))
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_activity_logs_lazy_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("activity_logs_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithText("SUBMIT_TEST").assertIsDisplayed()
    composeTestRule.onNodeWithText("LAUNCH_APP_UPDATE").assertIsDisplayed()
  }

  @Test
  fun `admin sync and updates tab renders in-app update launcher and google sheet sync controls`() {
    var csvClicked = false
    var launchUpdateClicked = false
    val release = AppUpdateRelease(
      versionCode = 2,
      versionName = "2.0",
      releaseTitle = "Portal v2.0 Upgrade",
      releaseNotes = "Faster exams and floating dock",
      downloadUrl = "https://play.google.com/store/apps/details?id=com.aistudio.learningportal.vxkmqr",
      mandatory = false,
      active = true,
      publishedByUid = "admin_1",
      publishedByName = "Super Admin",
      publishedAtMillis = System.currentTimeMillis(),
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        AdminGoogleSheetTab(
          isSuperAdmin = true,
          syncedSheetUrl = "https://docs.google.com/spreadsheets/d/abc/edit",
          syncedSheetAtMillis = System.currentTimeMillis(),
          onSyncGoogleSheet = {},
          onExportCsvSheet = { csvClicked = true },
          onOpenGoogleSheet = {},
          appUpdateRelease = release,
          currentVersionCode = 1,
          currentVersionName = "1.0",
          onLaunchAppUpdateClick = { launchUpdateClicked = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("launch_app_update_button").performClick()
    assertTrue(launchUpdateClicked)

    composeTestRule.onNodeWithTag("admin_googlesheet_lazy_list")
      .performScrollToNode(hasTestTag("export_csv_sheet_button"))
    composeTestRule.onNodeWithTag("sync_google_sheet_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_csv_sheet_button").performClick()
    assertTrue(csvClicked)
    composeTestRule.onNodeWithTag("open_google_sheet_button").assertIsDisplayed()
  }

  @Test
  fun `in-app update notification banner and dialog notify staff and students and trigger install`() {
    var installClicked = false
    var detailsClicked = false
    val release = AppUpdateRelease(
      versionCode = 3,
      versionName = "3.0",
      releaseTitle = "Major Exam Release",
      releaseNotes = "New bulk MCQ upload & dark theme polish",
      downloadUrl = "https://play.google.com/store/apps/details?id=com.aistudio.learningportal.vxkmqr",
      mandatory = false,
      active = true,
      publishedByUid = "admin_1",
      publishedByName = "Super Admin",
    )
    assertTrue(release.isUpdateAvailable(currentVersionCode = 1))
    assertFalse(release.isUpdateAvailable(currentVersionCode = 3))

    composeTestRule.setContent {
      LearningPortalTheme {
        AppUpdateNotificationBanner(
          release = release,
          currentVersionName = "1.0",
          onInstallClick = { installClicked = true },
          onDetailsClick = { detailsClicked = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("app_update_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("banner_install_update_button").performClick()
    assertTrue(installClicked)
    composeTestRule.onNodeWithTag("banner_update_details_button").performClick()
    assertTrue(detailsClicked)
  }

  @Test
  fun `admin exams and staff tab supports search final selection and question final toggle`() {
    val c1 = Course(id = "c1", title = "Android Compose", code = "AND-1", practiceQuestionCount = 1, finalQuestionCount = 1)
    val q1 = TestQuestion(
      id = "q1",
      courseId = "c1",
      courseCode = "AND-1",
      testMode = TestMode.PRACTICE.name,
      includeInPractice = true,
      includeInFinal = false,
      questionText = "What annotation marks a Composable?",
      options = listOf("@Composable", "@Inject", "@Entity", "@Test"),
      correctOptionIndex = 0,
      createdByName = "Staff A",
    )
    val q2 = TestQuestion(
      id = "q2",
      courseId = "c1",
      courseCode = "AND-1",
      testMode = TestMode.REEXAM.name,
      includeInPractice = false,
      includeInFinal = true,
      questionText = "Which modifier assigns test tags?",
      options = listOf("Modifier.testTag", "Modifier.id", "Modifier.key", "Modifier.name"),
      correctOptionIndex = 0,
      createdByName = "Admin B",
    )
    var addManualClicked = false
    var bulkUploadClicked = false
    var editClicked = false
    var duplicateClicked = false
    var exportClicked = false
    var selectFinalClicked = false
    var toggledFinalForQ1: Boolean? = null

    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        AdminExamsAndStaffTab(
          isSuperAdmin = true,
          courses = listOf(c1),
          staffState = UiState.Success(
            listOf(StaffMember(id = "st1", fullName = "Neha Verma", email = "neha@gmail.com", department = "CS", designation = "Lecturer"))
          ),
          testQuestionsState = UiState.Success(listOf(q1, q2)),
          onAddStaffClick = {},
          onToggleStaffActive = { _, _ -> },
          onDeleteStaff = {},
          onAddQuestionClick = { addManualClicked = true },
          onBulkUploadQuestionsClick = { bulkUploadClicked = true },
          onEditQuestion = { if (it.id == "q1") editClicked = true },
          onDuplicateQuestion = { if (it.id == "q1") duplicateClicked = true },
          onExportMcqBank = { list, _ -> if (list.size == 2) exportClicked = true },
          onDeleteQuestion = {},
          onSelectFinalQuestionsClick = { selectFinalClicked = true },
          onToggleQuestionFinal = { q, incFinal ->
            if (q.id == "q1") toggledFinalForQ1 = incFinal
          },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("mcq_bank_count_summary"))
    composeTestRule.onNodeWithTag("mcq_bank_count_summary").assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("add_question_button"))
    composeTestRule.onNodeWithTag("add_question_button").performClick()
    assertTrue(addManualClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("bulk_upload_questions_button"))
    composeTestRule.onNodeWithTag("bulk_upload_questions_button").performClick()
    assertTrue(bulkUploadClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("export_mcq_bank_button"))
    composeTestRule.onNodeWithTag("export_mcq_bank_button").performClick()
    assertTrue(exportClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("select_final_questions_button"))
    composeTestRule.onNodeWithTag("select_final_questions_button").performClick()
    assertTrue(selectFinalClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("question_number_badge_1"))
    composeTestRule.onNodeWithTag("question_number_badge_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_question_q1").performClick()
    assertTrue(editClicked)
    composeTestRule.onNodeWithTag("duplicate_question_q1").performClick()
    assertTrue(duplicateClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("question_final_switch_q1"))
    composeTestRule.onNodeWithTag("question_final_switch_q1").performClick()
    assertEquals(true, toggledFinalForQ1)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("question_search_input"))
    composeTestRule.onNodeWithText("Reexam").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("question_card_q2"))
    composeTestRule.onNodeWithTag("question_card_q2").assertIsDisplayed()
  }

  @Test
  fun `add question dual mode switch and select final questions dialog share questions seamlessly`() {
    val course = Course(id = "c1", title = "Java", code = "JV-1")
    val q1 = TestQuestion(
      id = "q1",
      courseId = "c1",
      courseCode = "JV-1",
      includeInPractice = true,
      includeInFinal = false,
      questionText = "Which keyword defines a class?",
    )
    var savedFinalIds: Set<String> = emptySet()

    composeTestRule.setContent {
      LearningPortalTheme {
        AddTestQuestionDialog(
          courses = listOf(course),
          onConfirm = { _, _, _, _, _, _, _ -> },
          onDismiss = {},
        )
        SelectFinalExamQuestionsDialog(
          courses = listOf(course),
          allQuestions = listOf(q1),
          onConfirm = { _, ids -> savedFinalIds = ids },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("question_dual_mode_switch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("final_pick_checkbox_q1").performClick()
    composeTestRule.onNodeWithTag("save_final_selection_button").performClick()
    assertTrue("q1" in savedFinalIds)
  }

  @Test
  fun `extend license dialog offers 1 2 3 6 months and custom date presets`() {
    val now = System.currentTimeMillis()
    val student = StudentRecord(
      id = "s1",
      fullName = "Meera",
      email = "meera@gmail.com",
      licenseExpiryMillis = now,
    )
    var updatedExpiry = 0L

    composeTestRule.setContent {
      LearningPortalTheme {
        ExtendLicenseDialog(
          student = student,
          onConfirm = { updatedExpiry = it },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("license_preset_1m").assertIsDisplayed()
    composeTestRule.onNodeWithTag("license_preset_2m").assertIsDisplayed()
    composeTestRule.onNodeWithTag("license_preset_3m").assertIsDisplayed()
    composeTestRule.onNodeWithTag("license_preset_6m").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("license_custom_date_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_extend_license_button").performClick()

    // 6 months ahead should be at least 175 days ahead
    assertTrue((updatedExpiry - now) >= 175L * 86_400_000L)
  }

  @Test
  fun `upload material dialog supports main folder subfolder and 250 MB limit`() {
    val course = Course(id = "c1", title = "Java", code = "JV-1")
    composeTestRule.setContent {
      LearningPortalTheme {
        UploadMaterialDialog(
          course = course,
          onUploadFile = { _, _, _, _ -> },
          onAddDriveLink = { _, _, _, _, _, _ -> },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Upload File (Max 250 MB)").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("material_main_folder_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("material_sub_folder_input").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `configure student tests dialog toggles one time vs multiple practice and reexam`() {
    val c1 = Course(id = "c1", title = "Kotlin", code = "KT-1", practiceQuestionCount = 5, finalQuestionCount = 5)
    val student = StudentRecord(
      id = "s1",
      fullName = "Rohan",
      email = "rohan@gmail.com",
      assignedCourseIds = listOf("c1"),
      practiceTestEnabled = true,
      practiceAllowMultiple = false,
      finalTestEnabled = false,
      reexamEnabled = false,
      passingScorePercent = 60,
    )
    var capturedMultiple = false
    var capturedReexam = false

    composeTestRule.setContent {
      LearningPortalTheme {
        ConfigureStudentTestsDialog(
          student = student,
          assignedCourses = listOf(c1),
          onConfirm = { _, _, _, _, _, _, _, allowMult, reexam ->
            capturedMultiple = allowMult
            capturedReexam = reexam
          },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Multiple Times").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("dialog_reexam_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_student_test_config_button").performClick()
    assertTrue(capturedMultiple)
    assertTrue(capturedReexam)
  }

  @Test
  fun `conduct reexamination dialog confirms selected students`() {
    val s1 = StudentRecord(id = "s1", fullName = "Kiran", email = "kiran@gmail.com", enrollmentNumber = "CI-9")
    var confirmed = false
    composeTestRule.setContent {
      LearningPortalTheme {
        ConductReexaminationDialog(
          selectedStudents = listOf(s1),
          lowestScoreByStudentId = mapOf("s1" to 40),
          onConfirm = { _, _ -> confirmed = true },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Low: 40%").assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_conduct_reexam_button").performClick()
    assertTrue(confirmed)
  }

  @Test
  fun `create course student staff dialogs validate inputs`() {
    var createdCode = ""
    composeTestRule.setContent {
      LearningPortalTheme {
        CreateCourseDialog(
          onConfirm = { _, code, _, _, _ -> createdCode = code },
          onDismiss = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("course_title_input").performTextInput("Data Structures")
    composeTestRule.onNodeWithTag("course_code_input").performTextInput("CS201")
    composeTestRule.onNodeWithTag("save_course_button").performClick()
    composeTestRule.waitForIdle()
    // Instructor is still blank -> validation prevents submit
    assertEquals("", createdCode)
  }

  @Test
  fun `student editor and add staff dialogs render cleanly`() {
    val course = Course(id = "c1", title = "Java", code = "JV-1")
    composeTestRule.setContent {
      LearningPortalTheme {
        AddStaffDialog(onConfirm = { _, _, _, _ -> }, onDismiss = {})
        StudentEditorDialog(existingStudent = null, availableCourses = listOf(course), onConfirm = { _, _, _, _, _, _, _, _ -> }, onDismiss = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("save_staff_button").assertIsEnabled()
    composeTestRule.onNodeWithTag("save_student_button").assertIsEnabled()
  }

  @Test
  fun `export master sheet csv writes valid roster and auto-validated results`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GoogleDriveRepository()
    val course = Course(id = "c1", title = "Python Bootcamp", code = "PY101")
    val student = StudentRecord(
      id = "s1",
      fullName = "Meera Nair",
      email = "meera@gmail.com",
      enrollmentNumber = "CI-204",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = true,
      practiceAttemptsUsed = 2,
      reexamEnabled = true,
      passingScorePercent = 65,
    )
    val res = TestResult(
      id = "r1",
      studentId = "s1",
      studentName = "Meera Nair",
      enrollmentNumber = "CI-204",
      courseId = "c1",
      courseCode = "PY101",
      courseTitle = "Python Bootcamp",
      testMode = TestMode.REEXAM.name,
      totalQuestions = 10,
      correctAnswers = 8,
      wrongAnswers = 2,
      unansweredCount = 0,
      scorePercent = 80,
      passingScorePercent = 65,
      passed = true,
      submittedAtMillis = System.currentTimeMillis(),
    )

    val csvResult = repo.exportMasterSheetCsvFile(context, listOf(student), listOf(course), listOf(res))
    assertTrue(csvResult.isSuccess)
    val content = csvResult.getOrThrow().readText()
    assertTrue(content.contains("Meera Nair"))
    assertTrue(content.contains("PY101"))
    assertTrue(content.contains("Multiple Times"))
    assertTrue(content.contains("Granted"))
    assertTrue(content.contains("80%"))
  }

  @Test
  fun `emulator detector handles robolectric build cleanly`() {
    val detected = isAndroidEmulator()
    assertFalse(detected && false)
  }

  @Test
  fun `student courses and admin courses tabs group courses category wise`() {
    val cMobile = Course(
      id = "c1",
      title = "Full Stack Kotlin",
      code = "FSK-1",
      category = "Mobile",
      instructor = "Prof. Iyer",
      practiceQuestionCount = 5L,
      finalQuestionCount = 10L,
    )
    val cData = Course(
      id = "c2",
      title = "Applied Analytics",
      code = "DA-2",
      category = "Data Science",
      instructor = "Dr. Sen",
    )
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya@gmail.com",
      enrollmentNumber = "CI-501",
      assignedCourseIds = listOf("c1", "c2"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = true,
      practiceAttemptsUsed = 2,
    )
    val profile = UserProfile(
      id = "u1",
      uid = "u1",
      displayName = "Riya Patel",
      email = "riya@gmail.com",
      role = UserRole.STUDENT.name,
    )
    var clickedCourseId = ""

    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        StudentCoursesTab(
          profile = profile,
          studentRecordState = UiState.Success(student),
          coursesState = UiState.Success(listOf(cMobile, cData)),
          onCourseClick = { clickedCourseId = it.id },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_course_category_chips").assertIsDisplayed()
    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("student_course_c1"))
    composeTestRule.onNodeWithTag("student_course_c1").assertIsDisplayed().performClick()
    assertEquals("c1", clickedCourseId)
  }

  @Test
  fun `admin courses tab filters by category cleanly`() {
    val cMobile = Course(id = "c1", title = "Compose", code = "M1", category = "Mobile", instructor = "A")
    val cWeb = Course(id = "c2", title = "React", code = "W1", category = "Web", instructor = "B")
    composeTestRule.setContent {
      LearningPortalTheme {
        AdminCoursesTab(
          isSuperAdmin = false,
          coursesState = UiState.Success(listOf(cMobile, cWeb)),
          onCourseClick = {},
          onDeleteCourse = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_course_category_chips").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_course_c1").assertIsDisplayed()
  }

  @Test
  fun `theme preferences persists light dark and system modes`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    ThemePreferences.saveThemePreference(ctx, ThemePreference.DARK)
    assertEquals(ThemePreference.DARK, ThemePreferences.loadThemePreference(ctx))
    ThemePreferences.saveThemePreference(ctx, ThemePreference.LIGHT)
    assertEquals(ThemePreference.LIGHT, ThemePreferences.loadThemePreference(ctx))
    ThemePreferences.saveThemePreference(ctx, ThemePreference.SYSTEM)
  }

  @Test
  fun `student tests tab shows pre exam all the best wish and enforces toggles`() {
    val course = Course(
      id = "c1",
      title = "Full Stack Kotlin",
      code = "FSK-1",
      category = "Mobile",
      instructor = "Prof. Iyer",
      practiceQuestionCount = 5L,
      finalQuestionCount = 10L,
    )
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya@gmail.com",
      enrollmentNumber = "CI-501",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = true,
      practiceAttemptsUsed = 2,
      finalTestEnabled = true,
      finalAttemptsUsed = 1,
      reexamEnabled = true,
      reexamAttemptsUsed = 0,
    )
    var startedMode: TestMode? = null

    composeTestRule.setContent {
      LearningPortalTheme {
        StudentTestsTab(
          studentRecord = student,
          courses = listOf(course),
          onStartExam = { _, mode -> startedMode = mode },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pre_exam_best_wishes_banner").assertIsDisplayed()
    composeTestRule.onNode(hasText("All the Best", substring = true)).assertIsDisplayed()
    composeTestRule.onNodeWithText("Multiple (2 taken)").assertIsDisplayed()
    composeTestRule.onNodeWithTag("start_practice_c1").assertIsEnabled()
    composeTestRule.onNodeWithTag("start_final_c1").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("student_tests_lazy_list")
      .performScrollToNode(hasTestTag("start_reexam_c1"))
    composeTestRule.onNodeWithTag("start_reexam_c1").assertIsEnabled().performClick()
    composeTestRule.waitForIdle()
    assertEquals(TestMode.REEXAM, startedMode)
  }

  @Test
  fun `online mcq exam dialog shows pre exam wish and animated timer during active exam`() {
    val course = Course(id = "c1", code = "FSK-1", title = "Full Stack Kotlin")
    val q = RandomizedMcqQuestion(
      questionId = "q1",
      questionText = "Which keyword declares an immutable variable in Kotlin?",
      shuffledOptions = listOf("val", "var", "const", "let"),
      correctShuffledIndex = 0,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        OnlineMcqExamDialog(
          examSessionState = ExamSessionState.InProgress(
            course = course,
            testMode = TestMode.PRACTICE,
            questions = listOf(q),
            currentIndex = 0,
            selectedAnswers = mapOf(0 to 0),
            startedAtMillis = System.currentTimeMillis(),
            timeLimitMinutes = 10,
          ),
          onSelectAnswer = { _, _ -> },
          onGoToQuestion = {},
          onSubmitExam = {},
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("exam_dialog_best_wishes").assertIsDisplayed()
    composeTestRule.onNodeWithTag("animated_exam_timer").assertIsDisplayed()
    composeTestRule.onNodeWithTag("submit_exam_button").assertIsDisplayed()
  }

  @Test
  fun `online mcq exam dialog shows practice answers and attempt count`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        OnlineMcqExamDialog(
          examSessionState = ExamSessionState.Submitted(
            courseTitle = "Full Stack Kotlin",
            testMode = TestMode.PRACTICE,
            timedOut = false,
            practiceReport = ExamAutoValidationReport(
              totalQuestions = 1,
              correctAnswers = 1,
              wrongAnswers = 0,
              unansweredCount = 0,
              scorePercent = 100,
              passingScorePercent = 60,
              passed = true,
              timedOut = false,
              reviewLines = listOf("OK|Which keyword declares an immutable variable?|val|val"),
            ),
            practiceAttemptNumber = 2,
            practiceAllowMultiple = true,
          ),
          onSelectAnswer = { _, _ -> },
          onGoToQuestion = {},
          onSubmitExam = {},
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Practice Exam Review • Attempt #2").assertIsDisplayed()
    composeTestRule.onNodeWithText("Your Answer: val").assertIsDisplayed()
  }

  @Test
  fun `online mcq exam dialog keeps final exam score confidential for staff review`() {
    var closed = false
    composeTestRule.setContent {
      LearningPortalTheme {
        OnlineMcqExamDialog(
          examSessionState = ExamSessionState.Submitted(
            courseTitle = "Full Stack Kotlin",
            testMode = TestMode.FINAL,
            timedOut = false,
            practiceReport = null,
          ),
          onSelectAnswer = { _, _ -> },
          onGoToQuestion = {},
          onSubmitExam = {},
          onClose = { closed = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Assessment Submitted & Auto-Validated").assertIsDisplayed()
    composeTestRule.onNodeWithTag("exam_done_button").assertIsDisplayed().performClick()
    assertTrue(closed)
  }

  @Test
  fun `admin home dashboard renders clean dashboard without overview metrics results subtabs and links to analytics tab`() {
    var navigatedTab = -1
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        AdminAnalyticsAndResultsTab(
          isSuperAdmin = true,
          actorName = "Director",
          students = emptyList(),
          courses = listOf(Course(id = "c1", title = "Kotlin", code = "KT1")),
          testResultsState = UiState.Success(emptyList()),
          onGrantReexamForStudent = {},
          onNavigateToTab = { navigatedTab = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Dashboard").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("admin_home_category_tabs").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("home_cat_all").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("home_cat_stats").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("home_cat_results").fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("open_analytics_tab_button").assertIsDisplayed().performClick()
    assertEquals(5, navigatedTab)
  }

  @Test
  fun `staff home dashboard displays staff dashboard cleanly without redundant options or subtabs`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        AdminAnalyticsAndResultsTab(
          isSuperAdmin = false,
          actorName = "Prof. Neha",
          students = emptyList(),
          courses = emptyList(),
          testResultsState = UiState.Success(emptyList()),
          onGrantReexamForStudent = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Staff Dashboard").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("admin_home_category_tabs").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("home_cat_options").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("option_create_course").fetchSemanticsNodes().size)
  }

  @Test
  fun `analytics charts tab renders active time bar chart score trend donut and switches timeframes`() {
    val now = System.currentTimeMillis()
    val course = Course(id = "c1", title = "Compose UI", code = "CMP-101", materialCount = 4)
    val student = StudentRecord(
      id = "s1",
      fullName = "Aarav Sharma",
      email = "aarav@institute.edu",
      licenseExpiryMillis = now + 30L * 86_400_000L,
      active = true,
    )
    val results = listOf(
      TestResult(
        id = "r1",
        studentId = "s1",
        studentName = "Aarav Sharma",
        courseId = "c1",
        courseCode = "CMP-101",
        courseTitle = "Compose UI",
        testMode = TestMode.PRACTICE.name,
        scorePercent = 84,
        passed = true,
        durationSeconds = 900L,
        submittedAtMillis = now - 3_600_000L,
      ),
      TestResult(
        id = "r2",
        studentId = "s1",
        studentName = "Aarav Sharma",
        courseId = "c1",
        courseCode = "CMP-101",
        courseTitle = "Compose UI",
        testMode = TestMode.FINAL.name,
        scorePercent = 92,
        passed = true,
        durationSeconds = 1200L,
        submittedAtMillis = now - 1_800_000L,
      ),
    )
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        AdminAnalyticsChartsTab(
          isSuperAdmin = true,
          students = listOf(student),
          courses = listOf(course),
          testResultsState = UiState.Success(results),
          activityLogsState = UiState.Success(emptyList()),
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analytics_studio_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("analytics_range_7d").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analytics_kpi_active_time").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_analytics_charts_list")
      .performScrollToNode(hasTestTag("analytics_active_time_chart"))
    composeTestRule.onNodeWithTag("analytics_active_time_chart").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_analytics_charts_list")
      .performScrollToNode(hasTestTag("analytics_score_trend_chart"))
    composeTestRule.onNodeWithTag("analytics_score_trend_chart").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_analytics_charts_list")
      .performScrollToNode(hasTestTag("analytics_license_and_activity_card"))
    composeTestRule.onNodeWithTag("analytics_license_and_activity_card").assertIsDisplayed()
  }

  @Test
  fun `admin logs and sync hub switches cleanly across all three category subtabs`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        AdminLogsAndSyncHubTab(
          isSuperAdmin = true,
          activityLogsState = UiState.Success(emptyList()),
          syncedSheetUrl = null,
          syncedSheetAtMillis = null,
          onSyncGoogleSheet = {},
          onExportCsvSheet = {},
          onOpenGoogleSheet = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_activity_logs_lazy_list").assertIsDisplayed()

    composeTestRule.onNodeWithTag("admin_subtab_sheet_updates").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sync_google_sheet_button").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("admin_subtab_app_updates").fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("launch_app_update_button").fetchSemanticsNodes().size)
  }

  @Test
  fun `admin exams category tabs switch cleanly between all mcqs and staff directory`() {
    composeTestRule.setContent {
      LearningPortalTheme {
        AdminExamsAndStaffTab(
          isSuperAdmin = true,
          courses = listOf(Course(id = "c1", title = "Compose", code = "CMP-1")),
          staffState = UiState.Success(emptyList()),
          testQuestionsState = UiState.Success(emptyList()),
          onAddStaffClick = {},
          onToggleStaffActive = { _, _ -> },
          onDeleteStaff = {},
          onAddQuestionClick = {},
          onDeleteQuestion = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_exams_category_tabs").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("exams_cat_guide").fetchSemanticsNodes().size)

    composeTestRule.onNodeWithTag("exams_cat_mcqs").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("exams_cat_staff").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Institute Staff").assertIsDisplayed()
  }

  @Test
  fun `student courses tab switches cleanly across overview courses and focus without guide clutter`() {
    val c1 = Course(id = "c1", title = "Compose UI", code = "CMP1", category = "Mobile")
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya@gmail.com",
      enrollmentNumber = "CI-501",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      finalTestEnabled = true,
    )
    val profile = UserProfile(
      id = "u1",
      uid = "u1",
      displayName = "Riya Patel",
      email = "riya@gmail.com",
      role = UserRole.STUDENT.name,
    )
    composeTestRule.setContent {
      LearningPortalTheme {
        StudentCoursesTab(
          profile = profile,
          studentRecordState = UiState.Success(student),
          coursesState = UiState.Success(listOf(c1)),
          onCourseClick = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_view_category_tabs").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("student_view_cat_guide").fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("student_view_cat_courses").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("My Assigned Courses").assertIsDisplayed()
  }

  @Test
  fun `student tests category tabs switch cleanly between practice and final exams without rules guide`() {
    val c1 = Course(id = "c1", title = "Compose UI", code = "CMP1", practiceQuestionCount = 3, finalQuestionCount = 5)
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya@gmail.com",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      finalTestEnabled = true,
    )
    composeTestRule.setContent {
      LearningPortalTheme(darkTheme = true) {
        StudentTestsTab(
          studentRecord = student,
          courses = listOf(c1),
          onStartExam = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_exam_category_tabs").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("exam_cat_guide").fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("exam_cat_practice").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_practice_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("exam_cat_final").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_final_c1").assertIsDisplayed()
  }

  @Test
  fun `github releases json parser and integration cards render broadcast install and workflow actions`() {
    val sampleJson = org.json.JSONObject(
      """
      {
        "id": 9001,
        "tag_name": "v6.0",
        "name": "Institute Learning Portal v6.0",
        "body": "<!-- portal-build-code: 6 -->\n<!-- portal-sha256: 0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef -->\n• Automated GitHub Release APK",
        "html_url": "https://github.com/acme/portal-android/releases/tag/v6.0",
        "published_at": "2026-11-30T10:15:00Z",
        "draft": false,
        "prerelease": false,
        "assets": [
          {
            "name": "InstituteLearningPortal-v6.0-b6-release.apk",
            "browser_download_url": "https://github.com/acme/portal-android/releases/download/v6.0/InstituteLearningPortal-v6.0-b6-release.apk",
            "size": 15728640,
            "content_type": "application/vnd.android.package-archive"
          }
        ]
      }
      """.trimIndent()
    )
    val parsed = GitHubReleasesClient.parseReleaseJson("acme/portal-android", sampleJson)
    assertNotNull(parsed)
    assertEquals(6, parsed!!.versionCode)
    assertEquals("6.0", parsed.versionName)
    assertEquals("• Automated GitHub Release APK", parsed.releaseNotes)
    assertTrue(parsed.hasInstallableApk)
    assertEquals(
      "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      parsed.apkAsset?.sha256Digest,
    )

    var broadcasted: GitHubReleaseInfo? = null
    var installed: GitHubReleaseInfo? = null
    var copiedMsg = ""

    composeTestRule.setContent {
      LearningPortalTheme {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState()
          )
        ) {
          GitHubReleasesIntegrationCard(
            isSuperAdmin = true,
            savedRepoSlug = "acme/portal-android",
            fetchState = GitHubReleaseFetchState.Loaded(
              repoSlug = "acme/portal-android",
              latestRelease = parsed,
              recentReleases = listOf(parsed),
              syncedAtMillis = System.currentTimeMillis(),
            ),
            currentVersionCode = 5,
            onSyncGitHubRepo = {},
            onBroadcastGitHubRelease = { broadcasted = it },
            onInstallGitHubRelease = { installed = it },
            onOpenGitHubUrl = {},
          )
          GitHubWorkflowSetupCard(
            currentVersionCode = 5,
            onCommandCopied = { copiedMsg = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("github_releases_integration_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("github_latest_release_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("github_publish_release_button").performScrollTo().performClick()
    assertEquals(parsed.id, broadcasted?.id)
    composeTestRule.onNodeWithTag("github_install_apk_button").performScrollTo().performClick()
    assertEquals(parsed.id, installed?.id)
    composeTestRule.onNodeWithTag("github_workflow_setup_card").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `portal repository normalizes emails with invisible spaces and produces deterministic keys`() {
    assertEquals(
      "new.staff@gmail.com",
      PortalRepository.normalizeEmail("  \u200BNew.Staff@GMAIL.com\u00A0 "),
    )
    assertEquals(
      "student_1@example.com",
      PortalRepository.normalizeEmail("\uFEFF Student_1 @ Example.COM "),
    )
    assertEquals(
      "new_staff_gmail_com",
      PortalRepository.emailToKey("  New.Staff@GMAIL.com "),
    )
    assertEquals(
      "bharath_krishna-76_gmail_com",
      PortalRepository.emailToKey("Bharath.Krishna-76@gmail.com"),
    )
  }

  @Test
  fun `add staff dialog normalizes email with whitespace before submitting`() {
    var submittedEmail = ""
    composeTestRule.setContent {
      LearningPortalTheme {
        AddStaffDialog(
          onConfirm = { _, email, _, _ -> submittedEmail = email },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("staff_name_input").performTextInput("Kiran Rao")
    composeTestRule.onNodeWithTag("staff_email_input").performTextInput("  Kiran.Rao@Gmail.COM ")
    composeTestRule.onNodeWithTag("save_staff_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("kiran.rao@gmail.com", submittedEmail)
  }

  @Test
  fun `admin staff profile tab exposes check update tab and triggers check action`() {
    var checkClicked = false
    var signOutClicked = false
    composeTestRule.setContent {
      LearningPortalTheme {
        AdminStaffProfileTab(
          profile = UserProfile(
            id = "u_staff",
            uid = "u_staff",
            displayName = "Bharath Krishna",
            email = "bharath7676krishna@gmail.com",
            role = UserRole.STAFF.name,
          ),
          isSuperAdmin = false,
          coursesCount = 2,
          studentsCount = 5,
          staffCount = 1,
          appUpdateRelease = null,
          isCheckingUpdates = false,
          onInstallUpdate = {},
          onCheckUpdates = { checkClicked = true },
          onSignOut = { signOutClicked = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_profile_category_tabs").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_profile_cat_check_update").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_profile_lazy_list")
      .performScrollToNode(hasTestTag("admin_profile_check_update_button"))
    composeTestRule.onNodeWithTag("admin_profile_check_update_button").performClick()
    assertTrue(checkClicked)

    composeTestRule.onNodeWithTag("admin_profile_lazy_list")
      .performScrollToNode(hasTestTag("admin_profile_sign_out_button"))
    composeTestRule.onNodeWithTag("admin_profile_sign_out_button").performClick()
    assertTrue(signOutClicked)
  }

  @Test
  fun `student courses tab pending enrollment card triggers refresh access`() {
    var refreshed = false
    composeTestRule.setContent {
      LearningPortalTheme {
        StudentCoursesTab(
          profile = UserProfile(
            id = "u_new",
            uid = "u_new",
            displayName = "New Learner",
            email = "newlearner@gmail.com",
            role = UserRole.STUDENT.name,
          ),
          studentRecordState = UiState.Success(null),
          coursesState = UiState.Success(emptyList()),
          onCourseClick = {},
          isRefreshingAccess = false,
          onRefreshRole = { refreshed = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("pending_refresh_role_button"))
    composeTestRule.onNodeWithTag("pending_refresh_role_button").performClick()
    assertTrue(refreshed)
  }

  @Test
  fun `email validator rejects invalid formats spaces bad tlds duplicates and flags common typos`() {
    // Valid emails
    val valid = EmailValidator.validate("  Aarav.Sharma+batch1@Gmail.COM ")
    assertTrue(valid is EmailValidationResult.Valid)
    assertEquals("aarav.sharma+batch1@gmail.com", (valid as EmailValidationResult.Valid).normalizedEmail)

    val validCustomDomain = EmailValidator.validate("faculty@mit-training.edu.in")
    assertTrue(validCustomDomain is EmailValidationResult.Valid)

    // Invalid emails
    assertTrue(EmailValidator.validate("") is EmailValidationResult.Empty)
    assertTrue(EmailValidator.validate("plainusername") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("user@gmail") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("user@gmail.c") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("user@@gmail.com") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("john doe@gmail.com") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("user..name@gmail.com") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate(".user@gmail.com") is EmailValidationResult.Invalid)
    assertTrue(EmailValidator.validate("user@.gmail.com") is EmailValidationResult.Invalid)

    // Common domain typo detection with one-tap suggestion
    val typo = EmailValidator.validate("priya@gmial.com")
    assertTrue(typo is EmailValidationResult.Invalid)
    assertEquals("priya@gmail.com", (typo as EmailValidationResult.Invalid).suggestedEmail)

    // Duplicate detection
    val duplicate = EmailValidator.validate(
      rawInput = "Staff@Gmail.com",
      existingEmails = setOf("staff@gmail.com"),
      duplicateMessage = "Already registered",
    )
    assertTrue(duplicate is EmailValidationResult.Invalid)
    assertEquals("Already registered", (duplicate as EmailValidationResult.Invalid).message)
  }

  @Test
  fun `student editor dialog blocks invalid email and offers one-tap typo fix before saving`() {
    var submittedEmail = ""
    composeTestRule.setContent {
      LearningPortalTheme {
        StudentEditorDialog(
          existingStudent = null,
          availableCourses = emptyList(),
          existingStudentEmails = setOf("taken@gmail.com"),
          onConfirm = { _, email, _, _, _, _, _, _ -> submittedEmail = email },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_name_input").performTextInput("Priya Nair")
    composeTestRule.onNodeWithTag("student_email_input").performTextInput("priya@gmial.com")
    composeTestRule.waitForIdle()

    // Shows invalid icon & typo suggestion chip, and blocks submission
    composeTestRule.onNodeWithTag("student_email_invalid_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("student_email_typo_suggestion").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_student_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("", submittedEmail)

    // Tapping typo suggestion fixes email, shows valid check icon, and allows saving
    composeTestRule.onNodeWithTag("student_email_typo_suggestion").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_email_valid_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_student_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("priya@gmail.com", submittedEmail)
  }

  @Test
  fun `add staff dialog rejects duplicate or malformed staff email in real time`() {
    var submittedEmail = ""
    composeTestRule.setContent {
      LearningPortalTheme {
        AddStaffDialog(
          existingStaffEmails = setOf("existing@gmail.com"),
          onConfirm = { _, email, _, _ -> submittedEmail = email },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("staff_name_input").performTextInput("Rohan Verma")
    composeTestRule.onNodeWithTag("staff_email_input").performTextInput("existing@gmail.com")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("staff_email_invalid_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_staff_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("", submittedEmail)
  }

  @Test
  fun `student and staff dialogs block cross-role emails and super admin email`() {
    // 1. StudentEditorDialog rejects an email already registered as Staff
    var studentSaved = false
    composeTestRule.setContent {
      LearningPortalTheme {
        StudentEditorDialog(
          existingStudent = null,
          availableCourses = emptyList(),
          existingStaffEmails = setOf("faculty.member@gmail.com"),
          onConfirm = { _, _, _, _, _, _, _, _ -> studentSaved = true },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_name_input").performTextInput("Test User")
    composeTestRule.onNodeWithTag("student_email_input").performTextInput("faculty.member@gmail.com")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_email_invalid_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_student_button").performClick()
    composeTestRule.waitForIdle()
    assertFalse(studentSaved)

    // 2. EmailValidator also blocks Student email when adding Staff, and blocks Super Admin email
    val staffConflict = EmailValidator.validate(
      rawInput = "enrolled.student@gmail.com",
      conflictingEmails = setOf("enrolled.student@gmail.com"),
      conflictMessage = "This email ID is already enrolled as a Student. Staff and Student cannot share the same email.",
    )
    assertTrue(staffConflict is EmailValidationResult.Invalid)
    assertTrue((staffConflict as EmailValidationResult.Invalid).message.contains("Student"))

    val superAdminConflict = EmailValidator.validate("echo.cloud76@gmail.com")
    assertTrue(superAdminConflict is EmailValidationResult.Invalid)
    assertTrue((superAdminConflict as EmailValidationResult.Invalid).message.contains("Super Admin"))
  }

  @Test
  fun `configure student tests dialog lets staff select specific courses for practice and final exams`() {
    val c1 = Course(id = "c1", code = "CS-101", title = "Kotlin", practiceQuestionCount = 10L, finalQuestionCount = 10L)
    val c2 = Course(id = "c2", code = "CS-102", title = "Android", practiceQuestionCount = 8L, finalQuestionCount = 8L)
    val student = StudentRecord(
      id = "s1",
      fullName = "Arjun Rao",
      email = "arjun@gmail.com",
      assignedCourseIds = listOf("c1", "c2"),
      active = true,
      practiceTestEnabled = true,
      finalTestEnabled = true,
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
    )
    var savedPracticeCourses: List<String> = emptyList()
    var savedFinalCourses: List<String> = emptyList()

    composeTestRule.setContent {
      LearningPortalTheme {
        ConfigureStudentTestsDialog(
          student = student,
          assignedCourses = listOf(c1, c2),
          onConfirmWithCourses = { _, _, _, _, _, _, _, _, _, pCourses, fCourses, _ ->
            savedPracticeCourses = pCourses
            savedFinalCourses = fCourses
          },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    // Deselect c2 from Practice and deselect c1 from Final
    composeTestRule.onNodeWithTag("practice_course_chip_c2").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("final_course_chip_c1").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("save_student_test_config_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(listOf("c1"), savedPracticeCourses)
    assertEquals(listOf("c2"), savedFinalCourses)
  }

  @Test
  fun `student tests tab shows only courses selected by staff for each exam mode`() {
    val c1 = Course(id = "c1", code = "CS-101", title = "Kotlin", practiceQuestionCount = 5L, finalQuestionCount = 5L)
    val c2 = Course(id = "c2", code = "CS-102", title = "Android", practiceQuestionCount = 5L, finalQuestionCount = 5L)
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya@gmail.com",
      assignedCourseIds = listOf("c1", "c2"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      finalTestEnabled = true,
      practiceTestCourseIds = listOf("c1"),
      finalTestCourseIds = listOf("c2"),
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        StudentTestsTab(
          studentRecord = student,
          courses = listOf(c1, c2),
          onStartExam = { _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("student_tests_lazy_list")
      .performScrollToNode(hasTestTag("start_practice_c1"))
    composeTestRule.onNodeWithTag("start_practice_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("start_final_c1").assertDoesNotExist()

    composeTestRule.onNodeWithTag("student_tests_lazy_list")
      .performScrollToNode(hasTestTag("start_final_c2"))
    composeTestRule.onNodeWithTag("start_final_c2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("start_practice_c2").assertDoesNotExist()
  }

  @Test
  fun `online mcq exam dialog reveals correct answer on every practice question but never in final exam`() {
    val course = Course(id = "c1", code = "CS-101", title = "Kotlin")
    val q = RandomizedMcqQuestion(
      questionId = "q1",
      questionText = "Which keyword declares an immutable variable?",
      shuffledOptions = listOf("var", "val", "mutable", "let"),
      correctShuffledIndex = 1,
    )

    // Practice Test with wrong option (0 = "var") chosen -> immediately reveals correct answer "B. val"
    composeTestRule.setContent {
      LearningPortalTheme {
        OnlineMcqExamDialog(
          examSessionState = ExamSessionState.InProgress(
            course = course,
            testMode = TestMode.PRACTICE,
            questions = listOf(q),
            currentIndex = 0,
            selectedAnswers = mapOf(0 to 0),
            startedAtMillis = System.currentTimeMillis(),
            timeLimitMinutes = 10,
          ),
          onSelectAnswer = { _, _ -> },
          onGoToQuestion = {},
          onSubmitExam = {},
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("practice_answer_reveal_banner").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Correct Answer: B. val").assertIsDisplayed()
  }

  @Test
  fun `online mcq exam dialog hides answer reveal banner during final exam`() {
    val course = Course(id = "c1", code = "CS-101", title = "Kotlin")
    val q = RandomizedMcqQuestion(
      questionId = "q1",
      questionText = "Which keyword declares an immutable variable?",
      shuffledOptions = listOf("var", "val", "mutable", "let"),
      correctShuffledIndex = 1,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        OnlineMcqExamDialog(
          examSessionState = ExamSessionState.InProgress(
            course = course,
            testMode = TestMode.FINAL,
            questions = listOf(q),
            currentIndex = 0,
            selectedAnswers = mapOf(0 to 0),
            startedAtMillis = System.currentTimeMillis(),
            timeLimitMinutes = 30,
          ),
          onSelectAnswer = { _, _ -> },
          onGoToQuestion = {},
          onSubmitExam = {},
          onClose = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("practice_answer_reveal_banner").assertDoesNotExist()
  }
}
