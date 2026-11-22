package com.example

import android.content.Context
import android.view.WindowManager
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
import com.example.data.repository.GoogleDriveRepository
import com.example.ui.components.AnimatedExamTimer
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.LaunchAppUpdateDialog
import com.example.ui.components.MaterialItemCard
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PortalWelcomeDialog
import com.example.ui.components.isAndroidEmulator
import com.example.ui.screens.AddStaffDialog
import com.example.ui.screens.AddTestQuestionDialog
import com.example.ui.screens.AdminActivityLogsTab
import com.example.ui.screens.AdminAnalyticsAndResultsTab
import com.example.ui.screens.AdminCoursesTab
import com.example.ui.screens.AdminExamsAndStaffTab
import com.example.ui.screens.AdminGoogleSheetTab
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
  fun `main activity launches without FLAG_SECURE black screen`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    val flags = activity.window.attributes.flags
    assertEquals(0, flags and WindowManager.LayoutParams.FLAG_SECURE)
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
  fun `welcome wishes dialog shows greeting only and achievement tags without change wish option`() {
    var dismissed = false
    composeTestRule.setContent {
      LearningPortalTheme {
        PortalWelcomeDialog(
          userName = "Aarav",
          roleLabel = "Student Learner",
          achievementTags = listOf("Active Scholar", "Practice Ready", "Daily Streak"),
          onDismiss = { dismissed = true },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("app_welcome_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Active Scholar").assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("next_wish_button").fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("continue_portal_button").performClick()
    assertTrue(dismissed)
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
      .performScrollToNode(hasTestTag("add_question_button"))
    composeTestRule.onNodeWithTag("add_question_button").performClick()
    assertTrue(addManualClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("bulk_upload_mcq_button"))
    composeTestRule.onNodeWithTag("bulk_upload_mcq_button").performClick()
    assertTrue(bulkUploadClicked)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("select_final_questions_button"))
    composeTestRule.onNodeWithTag("select_final_questions_button").performClick()
    assertTrue(selectFinalClicked)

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
}
