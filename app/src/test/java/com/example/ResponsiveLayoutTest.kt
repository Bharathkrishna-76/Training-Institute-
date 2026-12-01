package com.example

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.PortalCategorizedDrawerSheet
import com.example.ui.components.PortalCurvedBottomNavBar
import com.example.ui.components.PortalCurvedNavItem
import com.example.ui.components.PortalDrawerCategory
import com.example.ui.components.PortalDrawerEntry
import com.example.ui.components.PortalWindowWidthClass
import com.example.ui.components.ProvidePortalLayoutMetrics
import com.example.ui.components.StudyFocusTimerDialog
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.screens.AdminActivityLogsTab
import com.example.ui.screens.AdminAnalyticsAndResultsTab
import com.example.ui.screens.AdminAnalyticsChartsTab
import com.example.ui.screens.AdminCoursesTab
import com.example.ui.screens.AdminExamsAndStaffTab
import com.example.ui.screens.AdminGoogleSheetTab
import com.example.ui.screens.AdminLogsAndSyncHubTab
import com.example.ui.screens.ExtendLicenseDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OnlineMcqExamDialog
import com.example.ui.screens.StudentCoursesTab
import com.example.ui.screens.StudentTestsTab
import com.example.ui.screens.UploadMaterialDialog
import com.example.ui.theme.LearningPortalTheme
import com.example.ui.viewmodel.ExamSessionState
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResponsiveLayoutTest {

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

  private fun setResponsiveContent(
    fontScale: Float = 1.0f,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
  ) {
    composeTestRule.setContent {
      val baseDensity = LocalDensity.current.density
      CompositionLocalProvider(
        LocalDensity provides Density(density = baseDensity, fontScale = fontScale),
      ) {
        LearningPortalTheme(darkTheme = darkTheme) {
          ProvidePortalLayoutMetrics(modifier = Modifier.fillMaxSize()) {
            content()
          }
        }
      }
    }
    composeTestRule.waitForIdle()
  }

  private fun assertFitsHorizontally(node: SemanticsNodeInteraction, maxWidthDp: Int) {
    val bounds = node.getUnclippedBoundsInRoot()
    assertTrue(
      "Expected positive width for node, got ${bounds.right - bounds.left}",
      (bounds.right - bounds.left) > 0.dp,
    )
    assertTrue(
      "Node left (${bounds.left}) should not overflow left edge",
      bounds.left >= (-2).dp,
    )
    assertTrue(
      "Node right (${bounds.right}) overflowed viewport width (${maxWidthDp}.dp)",
      bounds.right <= (maxWidthDp + 2).dp,
    )
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `layout metrics classify 320dp width as compact very-compact phone`() {
    var observedClass: PortalWindowWidthClass? = null
    var observedVeryCompact = false
    setResponsiveContent(fontScale = 1.5f) {
      val m = currentPortalLayoutMetrics()
      observedClass = m.widthClass
      observedVeryCompact = m.isVeryCompactWidth
    }
    assertEquals(PortalWindowWidthClass.COMPACT, observedClass)
    assertTrue(observedVeryCompact)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `layout metrics classify 360dp xxhdpi phone accurately`() {
    var observedClass: PortalWindowWidthClass? = null
    var observedVeryCompact = true
    setResponsiveContent(fontScale = 1.0f) {
      val m = currentPortalLayoutMetrics()
      observedClass = m.widthClass
      observedVeryCompact = m.isVeryCompactWidth
    }
    assertEquals(PortalWindowWidthClass.COMPACT, observedClass)
    assertFalse(observedVeryCompact)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w840dp-h1280dp-xhdpi")
  fun `layout metrics classify 840dp tablet as expanded with navigation rail`() {
    var observedClass: PortalWindowWidthClass? = null
    var observedRail = false
    setResponsiveContent(fontScale = 1.0f) {
      val m = currentPortalLayoutMetrics()
      observedClass = m.widthClass
      observedRail = m.useNavigationRail
    }
    assertEquals(PortalWindowWidthClass.EXPANDED, observedClass)
    assertTrue(observedRail)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `login screen adapts cleanly to 320dp small phone with 1_8x enlarged font scale`() {
    setResponsiveContent(fontScale = 1.8f, darkTheme = true) {
      LoginScreen(
        isSigningIn = false,
        errorMessage = "Please check your internet connection and retry.",
        onSignInClick = {},
        onClearError = {},
        themePreference = ThemePreference.DARK,
        onCycleTheme = {},
      )
    }
    composeTestRule.onNodeWithTag("login_app_logo").performScrollTo().assertIsDisplayed()
    val signInBtn = composeTestRule.onNodeWithTag("google_sign_in_button")
    signInBtn.performScrollTo().assertIsDisplayed().assertIsEnabled()
    assertFitsHorizontally(signInBtn, 320)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w640dp-h360dp-land-xxhdpi")
  fun `login screen adapts cleanly to compact landscape 640x360dp`() {
    setResponsiveContent(fontScale = 1.2f) {
      LoginScreen(
        isSigningIn = false,
        errorMessage = null,
        onSignInClick = {},
        onClearError = {},
        themePreference = ThemePreference.LIGHT,
        onCycleTheme = {},
      )
    }
    val signInBtn = composeTestRule.onNodeWithTag("google_sign_in_button")
    signInBtn.performScrollTo().assertIsDisplayed().assertIsEnabled()
    assertFitsHorizontally(signInBtn, 640)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `admin analytics home renders multi-surface bento metrics and category tabs at 320dp with 1_4x font`() {
    val course = Course(id = "c1", title = "Enterprise Kotlin Architecture & Cloud Systems", code = "KOT-401", category = "Mobile", instructor = "Dr. Ananya Rao", materialCount = 6)
    val student = StudentRecord(
      id = "s1",
      fullName = "Priya Subramanian",
      email = "priya.subramanian@institute.edu",
      enrollmentNumber = "CI-2026-0091",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
    )
    val result = TestResult(
      id = "r1",
      studentId = "s1",
      studentName = "Priya Subramanian",
      enrollmentNumber = "CI-2026-0091",
      courseId = "c1",
      courseCode = "KOT-401",
      courseTitle = "Enterprise Kotlin Architecture & Cloud Systems",
      testMode = TestMode.FINAL.name,
      totalQuestions = 20,
      correctAnswers = 8,
      wrongAnswers = 12,
      scorePercent = 40,
      passingScorePercent = 60,
      passed = false,
    )

    setResponsiveContent(fontScale = 1.4f, darkTheme = true) {
      AdminAnalyticsAndResultsTab(
        isSuperAdmin = true,
        actorName = "Institute Director",
        students = listOf(student),
        courses = listOf(course),
        testResultsState = UiState.Success(listOf(result)),
        onGrantReexamForStudent = {},
      )
    }
    val analyticsBtn = composeTestRule.onNodeWithTag("open_analytics_tab_button")
    analyticsBtn.assertIsDisplayed()
    assertFitsHorizontally(analyticsBtn, 320)

    composeTestRule.onNodeWithTag("admin_analytics_lazy_list")
      .performScrollToNode(hasTestTag("grant_reexam_result_r1"))
    val reexamBtn = composeTestRule.onNodeWithTag("grant_reexam_result_r1")
    reexamBtn.assertIsDisplayed()
    assertFitsHorizontally(reexamBtn, 320)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `admin exams and staff tab avoids button clipping at 360dp width with 1_5x font scale`() {
    val course = Course(id = "c1", title = "Full-Stack Android & Cloud Engineering", code = "AND-301", practiceQuestionCount = 5, finalQuestionCount = 5)
    val q1 = TestQuestion(
      id = "q1",
      courseId = "c1",
      courseCode = "AND-301",
      testMode = TestMode.PRACTICE.name,
      includeInPractice = true,
      includeInFinal = true,
      questionText = "Which Jetpack Compose layout adapts children across multiple lines when horizontal space runs out?",
      options = listOf("FlowRow", "FixedRow", "StaticBox", "AbsoluteLayout"),
      correctOptionIndex = 0,
      createdByName = "Prof. Neha Verma",
    )

    setResponsiveContent(fontScale = 1.5f) {
      AdminExamsAndStaffTab(
        isSuperAdmin = true,
        courses = listOf(course),
        staffState = UiState.Success(
          listOf(
            StaffMember(
              id = "st1",
              fullName = "Prof. Neha Verma",
              email = "neha.verma@institute.edu",
              department = "Computer Science",
              designation = "Senior Faculty",
            )
          )
        ),
        testQuestionsState = UiState.Success(listOf(q1)),
        onAddStaffClick = {},
        onToggleStaffActive = { _, _ -> },
        onDeleteStaff = {},
        onAddQuestionClick = {},
        onBulkUploadQuestionsClick = {},
        onEditQuestion = {},
        onDuplicateQuestion = {},
        onExportMcqBank = { _, _ -> },
        onDeleteQuestion = {},
        onSelectFinalQuestionsClick = {},
        onToggleQuestionFinal = { _, _ -> },
      )
    }

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("add_question_button"))
    val addBtn = composeTestRule.onNodeWithTag("add_question_button")
    addBtn.assertIsDisplayed()
    assertFitsHorizontally(addBtn, 360)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("bulk_upload_questions_button"))
    val bulkBtn = composeTestRule.onNodeWithTag("bulk_upload_questions_button")
    bulkBtn.assertIsDisplayed()
    assertFitsHorizontally(bulkBtn, 360)

    composeTestRule.onNodeWithTag("admin_exams_lazy_list")
      .performScrollToNode(hasTestTag("question_card_q1"))
    val qCard = composeTestRule.onNodeWithTag("question_card_q1")
    qCard.assertIsDisplayed()
    assertFitsHorizontally(qCard, 360)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w393dp-h851dp-440dpi")
  fun `student courses tab adapts cleanly to 393dp portrait with 1_3x font scale`() {
    val course = Course(
      id = "c1",
      title = "Applied Machine Learning & Python Studio",
      code = "ML-202",
      category = "Data Science",
      instructor = "Dr. Vikram Sen",
      materialCount = 12,
      practiceQuestionCount = 25,
      finalQuestionCount = 30,
    )
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya.patel@institute.edu",
      enrollmentNumber = "CI-501",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = true,
      finalTestEnabled = true,
      reexamEnabled = true,
    )
    val profile = UserProfile(id = "u1", uid = "u1", displayName = "Riya Patel", email = "riya.patel@institute.edu", role = UserRole.STUDENT.name)

    setResponsiveContent(fontScale = 1.3f, darkTheme = true) {
      StudentCoursesTab(
        profile = profile,
        studentRecordState = UiState.Success(student),
        coursesState = UiState.Success(listOf(course)),
        onCourseClick = {},
      )
    }
    composeTestRule.onNodeWithTag("student_courses_lazy_list")
      .performScrollToNode(hasTestTag("student_course_c1"))
    val courseCard = composeTestRule.onNodeWithTag("student_course_c1")
    courseCard.assertIsDisplayed()
    assertFitsHorizontally(courseCard, 393)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w840dp-h1280dp-xhdpi")
  fun `student tests tab adapts cleanly to 840dp tablet width`() {
    val course = Course(
      id = "c1",
      title = "Applied Machine Learning & Python Studio",
      code = "ML-202",
      category = "Data Science",
      instructor = "Dr. Vikram Sen",
      practiceQuestionCount = 25,
      finalQuestionCount = 30,
    )
    val student = StudentRecord(
      id = "s1",
      fullName = "Riya Patel",
      email = "riya.patel@institute.edu",
      enrollmentNumber = "CI-501",
      assignedCourseIds = listOf("c1"),
      licenseExpiryMillis = System.currentTimeMillis() + 30L * 86_400_000L,
      active = true,
      practiceTestEnabled = true,
      practiceAllowMultiple = true,
      finalTestEnabled = true,
      reexamEnabled = true,
    )
    setResponsiveContent(fontScale = 1.0f) {
      StudentTestsTab(
        studentRecord = student,
        courses = listOf(course),
        onStartExam = { _, _ -> },
      )
    }
    composeTestRule.onNodeWithTag("pre_exam_best_wishes_banner").assertIsDisplayed()
    val practiceBtn = composeTestRule.onNodeWithTag("start_practice_c1")
    practiceBtn.assertIsDisplayed().assertIsEnabled()
    assertFitsHorizontally(practiceBtn, 840)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `app update notification banner stays within 320dp width with 1_4x font`() {
    val release = AppUpdateRelease(
      versionCode = 6,
      versionName = "6.0",
      releaseTitle = "Major Responsive & Multi-Surface UI Release",
      releaseNotes = "Added shimmer skeletons, diverse cards, and responsive layouts across all screen sizes.",
      downloadUrl = "https://example.com/portal-v6.apk",
      mandatory = false,
      active = true,
      publishedByUid = "admin",
      publishedByName = "Super Admin",
    )

    setResponsiveContent(fontScale = 1.4f) {
      AppUpdateNotificationBanner(
        release = release,
        currentVersionName = "5.0",
        onInstallClick = {},
        onDetailsClick = {},
      )
    }
    val banner = composeTestRule.onNodeWithTag("app_update_banner")
    banner.assertIsDisplayed()
    assertFitsHorizontally(banner, 320)
    composeTestRule.onNodeWithTag("banner_install_update_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("banner_update_details_button").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h480dp-xhdpi")
  fun `extend license dialog stays accessible on small height 320x480dp screen`() {
    val student = StudentRecord(
      id = "s1",
      fullName = "Meera Nair",
      email = "meera@institute.edu",
      licenseExpiryMillis = System.currentTimeMillis(),
    )
    setResponsiveContent(fontScale = 1.4f) {
      ExtendLicenseDialog(
        student = student,
        onConfirm = {},
        onDismiss = {},
      )
    }
    composeTestRule.onNodeWithTag("license_preset_1m").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_extend_license_button").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w432dp-h960dp-xxxhdpi")
  fun `study focus timer dialog adapts cleanly to 432dp xxxhdpi display with 1_5x font`() {
    setResponsiveContent(fontScale = 1.5f, darkTheme = true) {
      StudyFocusTimerDialog(
        completedSessions = 4,
        completedMinutes = 100,
        onSessionCompleted = {},
        onDismiss = {},
      )
    }
    composeTestRule.onNodeWithTag("study_focus_timer_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("focus_timer_toggle_button").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `upload material dialog remains scrollable on compact 360dp screen`() {
    val course = Course(id = "c1", title = "Cloud Architecture", code = "CL-101")
    setResponsiveContent(fontScale = 1.25f) {
      UploadMaterialDialog(
        course = course,
        onUploadFile = { _, _, _, _ -> },
        onAddDriveLink = { _, _, _, _, _, _ -> },
        onDismiss = {},
      )
    }
    composeTestRule.onNodeWithTag("material_main_folder_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("material_sub_folder_input").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `online mcq exam dialog renders cleanly on compact 320dp portrait`() {
    val course = Course(id = "c1", code = "CS-101", title = "Data Structures & Algorithms")
    val q = RandomizedMcqQuestion(
      questionId = "q1",
      questionText = "What is the worst-case time complexity of binary search on a sorted array?",
      shuffledOptions = listOf("O(log n)", "O(n)", "O(n log n)", "O(1)"),
      correctShuffledIndex = 0,
    )
    setResponsiveContent(fontScale = 1.3f) {
      OnlineMcqExamDialog(
        examSessionState = ExamSessionState.InProgress(
          course = course,
          testMode = TestMode.PRACTICE,
          questions = listOf(q),
          currentIndex = 0,
          selectedAnswers = mapOf(0 to 0),
          startedAtMillis = System.currentTimeMillis(),
          timeLimitMinutes = 15,
        ),
        onSelectAnswer = { _, _ -> },
        onGoToQuestion = {},
        onSubmitExam = {},
        onClose = {},
      )
    }
    composeTestRule.onNodeWithTag("animated_exam_timer").assertIsDisplayed()
    composeTestRule.onNodeWithTag("submit_exam_button").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `shimmer skeleton renders for admin courses loading state`() {
    setResponsiveContent {
      AdminCoursesTab(
        isSuperAdmin = true,
        coursesState = UiState.Loading,
        onCourseClick = {},
        onDeleteCourse = {},
      )
    }
    composeTestRule.onNodeWithTag("skeleton_courses_list").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `shimmer skeleton renders for admin activity logs loading state in dark mode`() {
    setResponsiveContent(darkTheme = true) {
      AdminActivityLogsTab(activityLogsState = UiState.Loading)
    }
    composeTestRule.onNodeWithTag("skeleton_activity_logs").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w393dp-h851dp-440dpi")
  fun `shimmer skeleton renders for admin mcq bank loading state`() {
    setResponsiveContent {
      AdminExamsAndStaffTab(
        isSuperAdmin = true,
        courses = emptyList(),
        staffState = UiState.Loading,
        testQuestionsState = UiState.Loading,
        onAddStaffClick = {},
        onToggleStaffActive = { _, _ -> },
        onDeleteStaff = {},
        onAddQuestionClick = {},
        onBulkUploadQuestionsClick = {},
        onEditQuestion = {},
        onDuplicateQuestion = {},
        onExportMcqBank = { _, _ -> },
        onDeleteQuestion = {},
        onSelectFinalQuestionsClick = {},
        onToggleQuestionFinal = { _, _ -> },
      )
    }
    composeTestRule.onNodeWithTag("skeleton_mcq_list").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w393dp-h851dp-440dpi")
  fun `shimmer skeleton renders for student dashboard metrics loading state`() {
    val profile = UserProfile(id = "u1", uid = "u1", displayName = "Aarav", email = "aarav@institute.edu", role = UserRole.STUDENT.name)
    setResponsiveContent(darkTheme = true) {
      StudentCoursesTab(
        profile = profile,
        studentRecordState = UiState.Loading,
        coursesState = UiState.Loading,
        onCourseClick = {},
      )
    }
    composeTestRule.onNodeWithTag("skeleton_dashboard_metrics").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `shimmer skeleton renders for online exam session loading state`() {
    setResponsiveContent {
      OnlineMcqExamDialog(
        examSessionState = ExamSessionState.Loading(
          courseTitle = "Kotlin Architecture",
          testMode = TestMode.PRACTICE,
        ),
        onSelectAnswer = { _, _ -> },
        onGoToQuestion = {},
        onSubmitExam = {},
        onClose = {},
      )
    }
    composeTestRule.onNodeWithTag("skeleton_exam_loading").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w1024dp-h768dp-land-xhdpi")
  fun `admin logs and sync hub renders cleanly on 1024x768 tablet landscape`() {
    val logs = listOf(
      ActivityLog(
        id = "l1",
        actorName = "Priya Sharma",
        actorRole = "STUDENT",
        actorEmail = "priya@institute.edu",
        action = "SUBMIT_TEST",
        details = "Completed Final Exam with 92%",
      )
    )
    setResponsiveContent(fontScale = 1.0f) {
      AdminLogsAndSyncHubTab(
        isSuperAdmin = true,
        activityLogsState = UiState.Success(logs),
        syncedSheetUrl = "https://docs.google.com/spreadsheets/d/demo/edit",
        syncedSheetAtMillis = System.currentTimeMillis(),
        onSyncGoogleSheet = {},
        onExportCsvSheet = {},
        onOpenGoogleSheet = {},
      )
    }
    val logsList = composeTestRule.onNodeWithTag("admin_activity_logs_lazy_list")
    logsList.assertIsDisplayed()
    assertFitsHorizontally(logsList, 1024)

    composeTestRule.onNodeWithTag("admin_subtab_sheet_updates").performClick()
    composeTestRule.waitForIdle()
    val sheetBtn = composeTestRule.onNodeWithTag("sync_google_sheet_button")
    sheetBtn.assertIsDisplayed()
    assertFitsHorizontally(sheetBtn, 1024)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
  fun `admin google sheet tab fits within 360dp narrow viewport`() {
    setResponsiveContent(fontScale = 1.3f, darkTheme = true) {
      AdminGoogleSheetTab(
        isSuperAdmin = true,
        syncedSheetUrl = "https://docs.google.com/spreadsheets/d/abc/edit",
        syncedSheetAtMillis = System.currentTimeMillis(),
        onSyncGoogleSheet = {},
        onExportCsvSheet = {},
        onOpenGoogleSheet = {},
        currentVersionCode = 5,
        currentVersionName = "5.0",
        onLaunchAppUpdateClick = {},
      )
    }
    val launchBtn = composeTestRule.onNodeWithTag("launch_app_update_button")
    launchBtn.assertIsDisplayed()
    assertFitsHorizontally(launchBtn, 360)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `redesigned center fab bottom nav bar fits within 320dp viewport and dispatches clicks`() {
    var selectedTab = 0
    var centerClicked = false
    val left = listOf(
      PortalCurvedNavItem(0, "Home", Icons.Filled.Home, Icons.Outlined.Home, "Home", "dock_home"),
      PortalCurvedNavItem(1, "Notes", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "Notes", "dock_notes"),
    )
    val right = listOf(
      PortalCurvedNavItem(2, "Students", Icons.Filled.School, Icons.Outlined.School, "Students", "dock_students"),
      PortalCurvedNavItem(4, "MCQs", Icons.Filled.Quiz, Icons.Outlined.Quiz, "MCQs", "dock_mcqs"),
    )
    setResponsiveContent(fontScale = 1.2f, darkTheme = true) {
      PortalCurvedBottomNavBar(
        leftItems = left,
        rightItems = right,
        selectedIndex = selectedTab,
        onSelect = { selectedTab = it },
        centerIcon = Icons.Filled.Add,
        centerContentDescription = "Quick Actions",
        centerTag = "dock_center_fab",
        onCenterClick = { centerClicked = true },
      )
    }
    val navBar = composeTestRule.onNodeWithTag("portal_center_fab_nav_bar")
    navBar.assertIsDisplayed()
    assertFitsHorizontally(navBar, 320)

    composeTestRule.onNodeWithTag("dock_students").assertIsDisplayed().performClick()
    assertEquals(2, selectedTab)
    composeTestRule.onNodeWithTag("dock_center_fab").assertIsDisplayed().performClick()
    assertTrue(centerClicked)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `categorized sidebar drawer renders categories badges and dispatches clicks at 320dp`() {
    var clickedCourses = false
    setResponsiveContent(fontScale = 1.2f, darkTheme = true) {
      PortalCategorizedDrawerSheet(
        userName = "Bharath Krishna",
        userEmail = "bharath@institute.edu",
        roleLabel = "Staff Faculty",
        categories = listOf(
          PortalDrawerCategory(
            title = "Overview",
            items = listOf(
              PortalDrawerEntry("home", "Dashboard", Icons.Filled.Home, selected = true, testTag = "sb_home") {},
            ),
          ),
          PortalDrawerCategory(
            title = "Academics",
            items = listOf(
              PortalDrawerEntry(
                id = "courses",
                label = "Course Notes & PDFs",
                icon = Icons.Filled.MenuBook,
                badgeText = "4",
                testTag = "sb_courses",
                onClick = { clickedCourses = true },
              ),
            ),
          ),
        ),
      )
    }
    val sidebar = composeTestRule.onNodeWithTag("portal_categorized_sidebar")
    sidebar.assertIsDisplayed()
    assertFitsHorizontally(sidebar, 320)
    composeTestRule.onNodeWithTag("sidebar_cat_overview").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sidebar_cat_academics").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sb_courses").assertIsDisplayed().performClick()
    assertTrue(clickedCourses)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h568dp-hdpi")
  fun `analytics charts tab fits cleanly at 320dp width with 1_4x font scale`() {
    val now = System.currentTimeMillis()
    val course = Course(id = "c1", title = "Enterprise Kotlin & Compose", code = "KOT-401", materialCount = 6)
    val student = StudentRecord(
      id = "s1",
      fullName = "Priya Subramanian",
      email = "priya@institute.edu",
      licenseExpiryMillis = now + 25L * 86_400_000L,
      active = true,
    )
    val result = TestResult(
      id = "r1",
      studentId = "s1",
      studentName = "Priya Subramanian",
      courseId = "c1",
      courseCode = "KOT-401",
      courseTitle = "Enterprise Kotlin & Compose",
      testMode = TestMode.FINAL.name,
      scorePercent = 78,
      passed = true,
      durationSeconds = 1500L,
      submittedAtMillis = now - 600_000L,
    )
    setResponsiveContent(fontScale = 1.4f, darkTheme = true) {
      AdminAnalyticsChartsTab(
        isSuperAdmin = true,
        students = listOf(student),
        courses = listOf(course),
        testResultsState = UiState.Success(listOf(result)),
        activityLogsState = UiState.Success(emptyList()),
      )
    }
    val rangeBar = composeTestRule.onNodeWithTag("analytics_timeframe_selector")
    rangeBar.assertIsDisplayed()
    assertFitsHorizontally(rangeBar, 320)
    composeTestRule.onNodeWithTag("admin_analytics_charts_list")
      .performScrollToNode(hasTestTag("analytics_active_time_chart"))
    val activeChart = composeTestRule.onNodeWithTag("analytics_active_time_chart")
    activeChart.assertIsDisplayed()
    assertFitsHorizontally(activeChart, 320)
  }
}
