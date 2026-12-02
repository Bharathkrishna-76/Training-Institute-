package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StudyPreferences
import com.example.data.model.ActivityLog
import com.example.data.model.AppUpdateRelease
import com.example.data.model.Course
import com.example.data.model.CourseMaterial
import com.example.data.model.EmailValidationResult
import com.example.data.model.EmailValidator
import com.example.data.model.ExamValidationEngine
import com.example.data.model.McqBulkParserEngine
import com.example.data.model.StudentRecord
import com.example.data.model.TestMode
import com.example.data.model.TestQuestion
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.GoogleDriveRepository
import com.example.data.repository.PortalRepository
import com.example.ui.components.AppUpdateInstaller
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.PortalAppUpdateCheckSection
import com.example.ui.components.PortalExportHelper
import com.example.ui.components.PortalFormatters
import com.example.ui.components.isAllowedInAppPreviewNavigationUrl
import com.example.ui.components.normalizeInAppPreviewUrl
import com.example.ui.screens.StudentCoursesTab
import com.example.ui.screens.StudentTestsTab
import com.example.ui.theme.LearningPortalTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h851dp-440dpi")
class SecurityAndStressAuditTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setupContext() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("portal_study_tools_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    if (FirebaseApp.getApps(context).isEmpty()) {
      val initialized = FirebaseApp.initializeApp(context)
      if (initialized == null) {
        FirebaseApp.initializeApp(
          context,
          FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:testapp")
            .setApiKey("test-api-key")
            .setProjectId("test-project")
            .build(),
        )
      }
    }
  }

  // --- 1. APK UPDATE INTEGRITY & NETWORK SECURITY ---

  @Test
  fun `update installer blocks cleartext private networks userinfo and oversized URLs`() {
    val unsafeUrls = listOf(
      "http://github.com/org/repo/releases/download/v1/app.apk",
      "https://localhost/app.apk",
      "https://127.0.0.1/app.apk",
      "https://10.0.0.1/app.apk",
      "https://192.168.1.5/app.apk",
      "https://169.254.169.254/latest/meta-data",
      "https://172.16.0.10/app.apk",
      "https://100.64.0.1/app.apk",
      "https://[::1]/app.apk",
      "https://portal.internal/app.apk",
      "https://user:pass@github.com/app.apk",
      "https://intranet/app.apk",
      "https://example.com/" + "a".repeat(2050),
    )
    unsafeUrls.forEach { url ->
      assertFalse("Expected unsafe URL blocked: $url", AppUpdateInstaller.isSafeDownloadUrl(url))
    }

    val safeUrls = listOf(
      "https://github.com/owner/repo/releases/download/v6.3/app.apk",
      "https://objects.githubusercontent.com/github-production-release-asset/app.apk",
      "https://drive.usercontent.google.com/download?id=abc123&export=download&confirm=t",
    )
    safeUrls.forEach { url ->
      assertTrue("Expected safe URL allowed: $url", AppUpdateInstaller.isSafeDownloadUrl(url))
    }
  }

  @Test
  fun `drive confirmation HTML parser rejects untrusted external formAction hosts`() {
    val maliciousHtml = """
      <html><body>
        <form id="download-form" action="https://evil-phishing.example.com/payload.apk" method="get">
          <input type="hidden" name="id" value="123" />
          <input type="hidden" name="confirm" value="t" />
        </form>
      </body></html>
    """.trimIndent()
    assertNull(AppUpdateInstaller.extractDriveConfirmationUrl(maliciousHtml, fallbackFileId = null))

    val validDriveHtml = """
      <html><body>
        <form id="download-form" action="https://drive.usercontent.google.com/download" method="get">
          <input type="hidden" name="id" value="driveFile123" />
          <input type="hidden" name="export" value="download" />
          <input type="hidden" name="confirm" value="t" />
        </form>
      </body></html>
    """.trimIndent()
    val extracted = AppUpdateInstaller.extractDriveConfirmationUrl(validDriveHtml, fallbackFileId = "driveFile123")
    assertNotNull(extracted)
    assertTrue(extracted!!.startsWith("https://drive.usercontent.google.com/download?"))
    assertTrue(AppUpdateInstaller.isTrustedGoogleDriveHost(extracted))
  }

  @Test
  fun `archive metadata validation blocks package mismatch downgrade and signing cert spoofing`() {
    val validCert = "a".repeat(64)
    val rogueCert = "f".repeat(64)
    val pkg = "com.aistudio.learningportal.vxkmqr"

    // Package name mismatch blocked
    val wrongPkg = AppUpdateInstaller.validateArchiveMetadata(
      expectedPackageName = pkg,
      installedVersionCode = 9L,
      installedSigningCerts = setOf(validCert),
      archivePackageName = "com.evil.trojan",
      archiveVersionCode = 10L,
      archiveSigningCerts = setOf(validCert),
    )
    assertTrue(wrongPkg.isFailure)

    // Rollback downgrade blocked
    val downgrade = AppUpdateInstaller.validateArchiveMetadata(
      expectedPackageName = pkg,
      installedVersionCode = 9L,
      installedSigningCerts = setOf(validCert),
      archivePackageName = pkg,
      archiveVersionCode = 8L,
      archiveSigningCerts = setOf(validCert),
    )
    assertTrue(downgrade.isFailure)

    // Signing certificate mismatch blocked
    val rogueSig = AppUpdateInstaller.validateArchiveMetadata(
      expectedPackageName = pkg,
      installedVersionCode = 9L,
      installedSigningCerts = setOf(validCert),
      archivePackageName = pkg,
      archiveVersionCode = 10L,
      archiveSigningCerts = setOf(rogueCert),
    )
    assertTrue(rogueSig.isFailure)

    // Legitimate upgrade with matching package and signing cert succeeds
    val validUpgrade = AppUpdateInstaller.validateArchiveMetadata(
      expectedPackageName = pkg,
      installedVersionCode = 9L,
      installedSigningCerts = setOf(validCert),
      archivePackageName = pkg,
      archiveVersionCode = 10L,
      archiveSigningCerts = setOf(validCert),
    )
    assertTrue(validUpgrade.isSuccess)
  }

  @Test
  fun `apk zip magic check and sha256 verification reject tampered payloads`() {
    val dir = File(context.cacheDir, "audit_test_apks").apply { mkdirs() }
    val validPayload = File(dir, "valid_test.apk")
    val bytes = ByteArray(AppUpdateInstaller.MIN_VALID_APK_BYTES.toInt() + 64) { 0x41 }
    bytes[0] = 0x50 // 'P'
    bytes[1] = 0x4B // 'K'
    bytes[2] = 0x03
    bytes[3] = 0x04
    validPayload.writeBytes(bytes)

    val expectedSha = MessageDigest.getInstance("SHA-256")
      .digest(bytes)
      .joinToString("") { "%02x".format(it) }

    assertTrue(AppUpdateInstaller.isValidApkZipFile(validPayload))
    assertTrue(AppUpdateInstaller.matchesOptionalSha256(validPayload, expectedSha))
    assertFalse(AppUpdateInstaller.matchesOptionalSha256(validPayload, "0".repeat(64)))

    val htmlPayload = File(dir, "fake.apk")
    htmlPayload.writeText("<html><body>Fake</body></html>".repeat(3000))
    assertFalse(AppUpdateInstaller.isValidApkZipFile(htmlPayload))

    dir.deleteRecursively()
  }

  // --- 2. AUTHORIZATION, PATH TRAVERSAL & CSV FORMULA INJECTION ---

  @Test
  fun `course scope log merge strictly ignores student spoofed scope logs and honors staff or admin`() {
    val student = StudentRecord(
      id = "stu_alice",
      email = "alice@institute.edu",
      assignedCourseIds = listOf("c1", "c2"),
      practiceTestEnabled = true,
      finalTestEnabled = true,
      practiceTestCourseIds = listOf("c1"),
      finalTestCourseIds = emptyList(),
      updatedAt = Timestamp(1000L, 0),
    )

    val spoofedStudentLog = ActivityLog(
      actorRole = UserRole.STUDENT.name,
      action = StudentRecord.COURSE_SCOPE_LOG_ACTION,
      details = "P:c1,c2|F:c1,c2|R:c1,c2",
      createdAt = Timestamp(2000L, 0),
    )
    assertFalse(PortalRepository.isTrustedScopeActorRole(spoofedStudentLog.actorRole))
    val afterSpoof = PortalRepository.mergeTrustedCourseScopeFromLog(student, spoofedStudentLog)
    assertEquals(listOf("c1"), afterSpoof.practiceTestCourseIds)
    assertEquals(emptyList<String>(), afterSpoof.finalTestCourseIds)

    val validStaffLog = ActivityLog(
      actorRole = UserRole.STAFF.name,
      action = StudentRecord.COURSE_SCOPE_LOG_ACTION,
      details = "P:c1,c2|F:c2|R:*",
      createdAt = Timestamp(2000L, 0),
    )
    val afterStaff = PortalRepository.mergeTrustedCourseScopeFromLog(student, validStaffLog)
    assertEquals(listOf("c1", "c2"), afterStaff.practiceTestCourseIds)
    assertEquals(listOf("c2"), afterStaff.finalTestCourseIds)
  }

  @Test
  fun `material cache path resolver blocks traversal sequences outside cache root`() {
    val driveRepo = GoogleDriveRepository()
    val materialsDir = File(context.cacheDir, "materials_audit").apply { mkdirs() }
    val resolved = driveRepo.resolveSafeMaterialCacheFile(
      materialsDir = materialsDir,
      materialId = "../../etc/passwd",
      fileName = "../../../../secret.sh",
    )
    assertNotNull(resolved)
    val canonicalDir = materialsDir.canonicalPath
    val canonicalTarget = resolved!!.canonicalPath
    assertTrue(
      "Resolved path must remain inside materialsDir: $canonicalTarget",
      canonicalTarget.startsWith(canonicalDir + File.separator),
    )
    assertFalse(resolved.name.contains(".."))
    assertFalse(resolved.name.contains("/"))
    materialsDir.deleteRecursively()
  }

  @Test
  fun `csv export neutralizes spreadsheet formula injection payloads`() {
    val dangerous = listOf(
      "=HYPERLINK(\"https://evil.com\",\"Click\")",
      "+cmd|' /C calc'!A0",
      "-1+1+cmd|' /C calc'!A0",
      "@SUM(1+1)*cmd|' /C calc'!A0",
      "\t=1+1",
      "\r=1+1",
    )
    dangerous.forEach { payload ->
      val escaped = PortalExportHelper.csvCell(payload)
      assertTrue("Formula payload must be single-quote prefixed inside CSV quotes: $escaped", escaped.startsWith("\"'"))
    }
    assertEquals("\"Normal Course Title\"", PortalExportHelper.csvCell("Normal Course Title"))
  }

  // --- 3. INPUT VALIDATION, BULK PARSER & THREAD-SAFETY STRESS ---

  @Test
  fun `email validator stress handles edge cases injections unicode and large payloads cleanly`() {
    val invalidInputs = listOf(
      "",
      "   \u200B\uFEFF  ",
      "plainaddress",
      "a@@b.com",
      ".leadingdot@gmail.com",
      "trailingdot.@gmail.com",
      "two..dots@gmail.com",
      "user@domain",
      "user@-bad.com",
      "user@bad-.com",
      "user@domain.123",
      "<script>alert(1)</script>@gmail.com",
      "' OR 1=1 --@gmail.com",
      "a".repeat(160) + "@gmail.com",
      "user@gmial.com", // typo suggestion branch
    )
    invalidInputs.forEach { input ->
      val res = EmailValidator.validate(input)
      assertTrue(
        "Expected Empty or Invalid for '$input', got $res",
        res is EmailValidationResult.Empty || res is EmailValidationResult.Invalid,
      )
    }

    val typo = EmailValidator.validate("student@gmial.com") as EmailValidationResult.Invalid
    assertEquals("student@gmail.com", typo.suggestedEmail)

    // Reserved Super Admin and role conflict checks
    assertTrue(EmailValidator.validate(EmailValidator.SUPER_ADMIN_EMAIL) is EmailValidationResult.Invalid)
    assertTrue(
      EmailValidator.validate(
        "staff@institute.edu",
        conflictingEmails = setOf("staff@institute.edu"),
      ) is EmailValidationResult.Invalid
    )
  }

  @Test
  fun `bulk mcq parser and exam validation stress handle malformed huge and 200-question batches`() {
    // Malformed / adversarial inputs must never crash
    assertTrue(McqBulkParserEngine.parse("").questions.isEmpty())
    assertTrue(McqBulkParserEngine.parse("{not: valid json [}").questions.isEmpty())
    assertTrue(McqBulkParserEngine.parse("A".repeat(15_000)).questions.isEmpty())
    assertTrue(McqBulkParserEngine.parse("🚀🔥\n💀\nA) 1\nB) 2").questions.isEmpty())

    // Stress batch: 200 valid JSON MCQs
    val jsonItems = (1..200).joinToString(",") { idx ->
      """{"question":"Stress Question #$idx about Kotlin & Android?","options":["Opt A $idx","Opt B $idx","Opt C $idx","Opt D $idx"],"answer":"B"}"""
    }
    val batchResult = McqBulkParserEngine.parse("[$jsonItems]")
    assertEquals(200, batchResult.questions.size)
    assertTrue(batchResult.skippedErrors.isEmpty())

    // Build randomized exam across 200 questions and grade under stress
    val rawQuestions = batchResult.questions.mapIndexed { idx, p ->
      TestQuestion(
        id = "q_$idx",
        courseId = "c1",
        courseCode = "CS-101",
        testMode = TestMode.PRACTICE.name,
        includeInPractice = true,
        includeInFinal = true,
        questionText = p.questionText,
        options = p.options,
        correctOptionIndex = p.correctOptionIndex,
      )
    }
    val examA = ExamValidationEngine.buildRandomizedExam(rawQuestions, maxQty = 50, studentEntropyKey = "stuA")
    val examB = ExamValidationEngine.buildRandomizedExam(rawQuestions, maxQty = 50, studentEntropyKey = "stuB")
    assertEquals(50, examA.size)
    assertEquals(50, examB.size)
    assertNotEquals(examA.map { it.questionId }, examB.map { it.questionId })

    val answers = examA.mapIndexed { idx, q -> idx to q.correctShuffledIndex }.toMap()
    val report = ExamValidationEngine.gradeExamAttempt(
      questions = examA,
      selectedAnswers = answers,
      passingScorePercent = 60,
      timedOut = false,
    )
    assertEquals(50, report.correctAnswers)
    assertEquals(100, report.scorePercent)
    assertTrue(report.passed)
  }

  @Test
  fun `portal date formatter is thread safe under concurrent stress`() {
    val pool = Executors.newFixedThreadPool(8)
    val baseMillis = 1_764_500_000_000L
    val expectedFirst = PortalFormatters.formatDate(baseMillis)
    val tasks = (0 until 8).map { threadIdx ->
      Callable {
        var count = 0
        repeat(200) { iter ->
          val ts = baseMillis + ((threadIdx * 200 + iter) % 5) * 86_400_000L
          val formatted = PortalFormatters.formatDate(ts)
          assertTrue(formatted.isNotBlank() && formatted != "Not set")
          if (ts == baseMillis) {
            assertEquals(expectedFirst, formatted)
          }
          count++
        }
        count
      }
    }
    val futures = pool.invokeAll(tasks, 15, TimeUnit.SECONDS)
    pool.shutdown()
    assertEquals(1600, futures.sumOf { it.get() })
  }

  // --- 4. ROBOLECTRIC UI RAPID INTERACTION & LARGE LIST STRESS ---

  @Test
  fun `robolectric rapid tab switching large course list and rapid taps remain crash free`() {
    var activeTab by mutableIntStateOf(0)
    var checkInTaps by mutableIntStateOf(0)
    var startExamTaps by mutableIntStateOf(0)
    var checkUpdateTaps by mutableIntStateOf(0)

    val manyCourses = (1..100).map { idx ->
      Course(
        id = "c_$idx",
        code = "CS-$idx",
        title = "Engineering Module $idx with Extended Syllabus Details",
        category = if (idx % 2 == 0) "Core" else "Elective",
        instructor = "Faculty $idx",
        materialCount = 12L,
        practiceQuestionCount = 25L,
        finalQuestionCount = 30L,
      )
    }
    val student = StudentRecord(
      id = "stu_stress",
      fullName = "Stress Test Student",
      email = "stress@institute.edu",
      assignedCourseIds = manyCourses.map { it.id },
      licenseExpiryMillis = System.currentTimeMillis() + 30 * 86_400_000L,
      active = true,
      profileCompleted = true,
      practiceTestEnabled = true,
      finalTestEnabled = true,
      practiceAllowMultiple = true,
    )
    val profile = UserProfile(
      id = "u_stress",
      uid = "u_stress",
      displayName = "Stress Test Student",
      email = "stress@institute.edu",
      role = UserRole.STUDENT.name,
    )
    val release = AppUpdateRelease(
      versionCode = 99,
      versionName = "99.0",
      releaseTitle = "Portal Stress Update",
      releaseNotes = "Stability release",
      downloadUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/latest",
      mandatory = false,
      active = true,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        when (activeTab) {
          0 -> StudentCoursesTab(
            profile = profile,
            studentRecordState = UiState.Success(student),
            coursesState = UiState.Success(manyCourses),
            onCourseClick = {},
            onRecordCheckIn = { checkInTaps++ },
          )
          1 -> StudentTestsTab(
            studentRecord = student,
            courses = manyCourses,
            onStartExam = { _, _ -> startExamTaps++ },
          )
          else -> Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            PortalAppUpdateCheckSection(
              appUpdateRelease = release,
              currentVersionCode = 9,
              currentVersionName = "6.3",
              isChecking = false,
              onInstallUpdate = {},
              onCheckUpdates = { checkUpdateTaps++ },
            )
          }
        }
      }
    }

    // Rapidly switch between Courses (100 items), Tests (100 items), and Update Check 15 times
    repeat(15) { cycle ->
      activeTab = cycle % 3
      composeTestRule.waitForIdle()
    }

    // Verify Courses tab still renders cleanly and handles check-in tap
    activeTab = 0
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("student_courses_lazy_list").assertIsDisplayed()

    // Verify Update Check section handles rapid check-update clicks without crashing
    activeTab = 2
    composeTestRule.waitForIdle()
    repeat(5) {
      composeTestRule.onNodeWithTag("profile_check_update_button").performClick()
    }
    composeTestRule.waitForIdle()
    assertEquals(5, checkUpdateTaps)
  }

  @Test
  fun `update prompt dialog handles repeated open close cycles without state leak`() {
    var showDialog by mutableStateOf(true)
    val release = AppUpdateRelease(
      versionCode = 99,
      versionName = "99.0",
      releaseTitle = "Portal v99.0",
      releaseNotes = "• Security patches\n• Stability improvements",
      downloadUrl = "https://github.com/Bharathkrishna-76/Training-Institute-/releases/latest",
      mandatory = false,
      active = true,
    )

    composeTestRule.setContent {
      LearningPortalTheme {
        if (showDialog) {
          AppUpdatePromptDialog(
            release = release,
            currentVersionName = "6.3",
            currentVersionCode = 9,
            onInstallClick = {},
            onDismiss = { showDialog = false },
            useInAppInstaller = false,
          )
        }
      }
    }

    repeat(10) {
      showDialog = true
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("dismiss_app_update_button").assertIsDisplayed().performClick()
      composeTestRule.waitForIdle()
      assertFalse(showDialog)
    }
  }

  @Test
  fun `in-app document preview blocks download share and external links while allowing view-only preview`() {
    assertTrue(
      isAllowedInAppPreviewNavigationUrl("https://drive.google.com/file/d/abc123XYZ/preview")
    )
    assertTrue(
      isAllowedInAppPreviewNavigationUrl("https://docs.google.com/presentation/d/abc123XYZ/preview")
    )
    assertFalse(
      isAllowedInAppPreviewNavigationUrl("https://drive.google.com/file/d/abc123XYZ/view")
    )
    assertFalse(
      isAllowedInAppPreviewNavigationUrl("https://drive.google.com/uc?export=download&id=abc123XYZ")
    )
    assertFalse(
      isAllowedInAppPreviewNavigationUrl("https://drive.google.com/file/d/abc123XYZ/preview?usp=sharing")
    )
    assertFalse(
      isAllowedInAppPreviewNavigationUrl("https://evil.example.com/file/d/abc123XYZ/preview")
    )
    assertFalse(
      isAllowedInAppPreviewNavigationUrl("http://drive.google.com/file/d/abc123XYZ/preview")
    )

    assertEquals(
      "https://drive.google.com/file/d/abc123XYZ/preview",
      normalizeInAppPreviewUrl("https://drive.google.com/file/d/abc123XYZ/view?usp=sharing"),
    )
    assertEquals(
      "https://drive.google.com/file/d/abc123XYZ/preview",
      normalizeInAppPreviewUrl("https://drive.google.com/uc?export=download&id=abc123XYZ"),
    )
  }

  @Test
  fun `protected materials directory stays outside shared cacheDir`() {
    val driveRepo = GoogleDriveRepository()
    val protectedDir = driveRepo.protectedMaterialsDir(context)
    assertEquals("protected_materials", protectedDir.name)
    assertTrue(protectedDir.canonicalPath.startsWith(context.noBackupFilesDir.canonicalPath))
    assertFalse(protectedDir.canonicalPath.startsWith(File(context.cacheDir, "materials").canonicalPath))
  }

  @Test
  fun `study preferences caches course materials locally with signature to avoid redundant reads`() {
    val mats = listOf(
      CourseMaterial(
        id = "mat_1",
        courseId = "course_kt",
        title = "Module 1 Protected Notes",
        fileName = "module1.pdf",
        fileType = "PDF",
        mimeType = "application/pdf",
        fileSizeBytes = 2048L,
        driveFileId = "drive_file_1",
        mainFolderName = "KT101",
        subFolderName = "Unit 1",
        uploadedBy = "Prof. Rao",
        createdAt = Timestamp(1700000000L, 0),
      )
    )
    StudyPreferences.saveCachedCourseMaterials(
      context = context,
      userKey = "student.cache@institute.edu",
      courseId = "course_kt",
      signature = "1_1700000000",
      materials = mats,
    )

    val loaded = StudyPreferences.loadCachedCourseMaterials(
      context = context,
      userKey = "student.cache@institute.edu",
      courseId = "course_kt",
    )
    assertNotNull(loaded)
    assertEquals("1_1700000000", loaded!!.signature)
    assertEquals(1, loaded.materials.size)
    assertEquals("mat_1", loaded.materials.first().id)
    assertEquals("Module 1 Protected Notes", loaded.materials.first().title)
    assertEquals("Unit 1", loaded.materials.first().subFolderName)
  }
}
